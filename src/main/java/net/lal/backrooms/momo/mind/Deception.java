package net.lal.backrooms.momo.mind;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/**
 * The Behavioral Deception System: how Momo decides what to do at a moment of choice so that, over dozens of hours, players can't
 * learn her. Each open option is scored from:
 * <ul>
 * <li>the moment itself (what makes sense: she won't step toward someone already at arm's length);</li>
 * <li>her disposition right now;</li>
 * <li>what this player expects of her: what they've actually seen her do at this kind of moment before (it fades with time). The
 *     more used to something they are, the less she does it: <i>surprise</i>;</li>
 * <li>what she's done to them lately (she doesn't repeat herself);</li>
 * </ul>
 * and one is drawn by weight (never a flat random pick). Now and then she does something with no apparent purpose at all. Every
 * decision is logged (for /momo debug).
 */
public final class Deception {
    private Deception() {}

    /** The moments she decides at. */
    public enum Moment { APPROACHED, STARED_DOWN, HUNTING, IDLE, LOST }

    /** A decision, for the debug panel: when, the moment, the chosen tactic and the scores it was chosen from. */
    public record Decision(long at, Moment moment, Tactic chosen, String why) {}

    static final List<Decision> LOG = new ArrayList<>();

    public static List<Decision> log() {
        return List.copyOf(LOG);
    }

    static String key(Moment m, Tactic t) {
        return m.name().toLowerCase(java.util.Locale.ROOT) + ":" + t.name();
    }

    /** Context weights: what makes sense here, before anything else. */
    static double base(Moment m, Tactic t, MomoEntity momo, ServerPlayer target, boolean mayHunt) {
        double d = momo.distanceTo(target);
        return switch (t) {
            case VANISH -> m == Moment.HUNTING ? 0.25 : 1.0;
            case HOLD -> m == Moment.HUNTING ? 0 : d < 2.5 ? 0.2 : 1.0;
            case STEP_TOWARD -> m == Moment.HUNTING || m == Moment.LOST ? 0 : d < 4 ? 0.05 : 0.7;
            case TURN_AWAY -> m == Moment.HUNTING || m == Moment.LOST ? 0 : 0.6;
            case WALK_OFF -> m == Moment.LOST ? 0 : 0.6;
            case WATCH_ELSE -> m == Moment.IDLE ? 1.0 : m == Moment.APPROACHED || m == Moment.STARED_DOWN ? 0.3 : 0;
            case HUNT -> mayHunt && (m == Moment.APPROACHED || m == Moment.STARED_DOWN) ? 0.8 : 0;
            case CONTINUE -> m == Moment.HUNTING ? 12 : m == Moment.IDLE ? 3 : 0;
            case STAND_STILL -> m == Moment.HUNTING ? 0.6 : 0;
            case TURN_AROUND -> m == Moment.HUNTING ? 0.5 : 0;
            case INVESTIGATE -> m == Moment.LOST ? 1.2 : 0;
            case RING_OUT, SILENCE_IT -> 0;
        };
    }

    /**
     * Decides at this moment. {@code mayHunt}: her encounter progression allows a hunt (her first encounters never hunt).
     * Returns the chosen tactic; records what she did (and, if the player could see her, that they witnessed it).
     */
    public static Tactic decide(Moment m, MomoEntity momo, ServerPlayer target, boolean mayHunt) {
        if (legacy) return (m == Moment.APPROACHED || m == Moment.STARED_DOWN) ? (mayHunt ? Tactic.HUNT : Tactic.VANISH) : Tactic.CONTINUE;
        RandomSource r = momo.getRandom();
        long now = momo.level().getGameTime();
        BehavioralMemory mem = BehavioralMemory.get(momo.level().getServer());
        Personality pers = momo.personality();
        Bonds.Type bond = Bonds.type(target);
        Map<Tactic, Double> scores = new EnumMap<>(Tactic.class);
        double sum = 0;
        for (Tactic t : Tactic.values()) {
            double b = base(m, t, momo, target, mayHunt);
            if (b <= 0) continue;
            double surprise = 1 / (1 + 0.7 * mem.expectation(target.getUUID(), key(m, t), now));
            double repeat = Math.pow(0.35, mem.recentCount(target.getUUID(), key(m, t), 4));
            double s = b * pers.affinity(t) * surprise * repeat * Bonds.tactic(bond, t);
            scores.put(t, s);
            sum += s;
        }
        Tactic chosen = Tactic.CONTINUE;
        String why;
        if (m != Moment.HUNTING && m != Moment.LOST && r.nextDouble() < MindConfig.get().purposelessChance) {
            // something with no apparent purpose
            Tactic[] odd = {Tactic.TURN_AWAY, Tactic.WATCH_ELSE, Tactic.STEP_TOWARD, Tactic.HOLD};
            chosen = odd[r.nextInt(odd.length)];
            if (!scores.containsKey(chosen)) chosen = scores.keySet().stream().findFirst().orElse(Tactic.VANISH);
            why = "purposeless";
        } else {
            double x = r.nextDouble() * sum;
            for (var e : scores.entrySet()) {
                x -= e.getValue();
                if (x < 0) { chosen = e.getKey(); break; }
            }
            StringBuilder sb = new StringBuilder(pers.now.name().toLowerCase(java.util.Locale.ROOT));
            scores.forEach((t, v) -> sb.append(' ').append(t.name().toLowerCase(java.util.Locale.ROOT)).append('=').append(String.format(java.util.Locale.ROOT, "%.2f", v)));
            why = sb.toString();
        }
        if (chosen != Tactic.CONTINUE) {
            mem.did(target.getUUID(), key(m, chosen));
            if (PlayerObservation.couldSee(target, momo.getEyePosition(), 64)) mem.witnessed(target.getUUID(), key(m, chosen), now);
        }
        LOG.add(new Decision(now, m, chosen, why));
        while (LOG.size() > 40) LOG.removeFirst();
        decisions++;
        return chosen;
    }

    /** Test hook: her old, predictable answers (approached or stared down: vanish, or hunt if her progression says so). */
    public static boolean legacy = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("backrooms-test");

    /** Test hook: decisions made. */
    public static int decisions;

    public static void clear() {
        LOG.clear();
    }
}
