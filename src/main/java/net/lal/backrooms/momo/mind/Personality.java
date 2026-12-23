package net.lal.backrooms.momo.mind;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.util.RandomSource;

/**
 * Momo's disposition during an encounter: never shown, but it colours every choice she makes. It starts from what she knows of the
 * player and shifts with what happens (hurt, she turns aggressive; stared at too long, deceptive or detached; lost them,
 * investigative), quietly and not always.
 */
public final class Personality {
    public enum Disposition { WATCHFUL, CURIOUS, DECEPTIVE, AGGRESSIVE, PATIENT, DETACHED, INVESTIGATIVE }

    /** How much each disposition favours each tactic (1 = neutral). */
    static final Map<Disposition, Map<Tactic, Double>> AFFINITY = new EnumMap<>(Disposition.class);

    static void aff(Disposition d, Object... kv) {
        Map<Tactic, Double> m = new EnumMap<>(Tactic.class);
        for (int i = 0; i < kv.length; i += 2) m.put((Tactic) kv[i], (Double) kv[i + 1]);
        AFFINITY.put(d, m);
    }

    static {
        aff(Disposition.WATCHFUL, Tactic.HOLD, 2.2, Tactic.WATCH_ELSE, 1.2, Tactic.VANISH, 1.0, Tactic.STEP_TOWARD, 0.5, Tactic.HUNT, 0.6, Tactic.STAND_STILL, 1.6);
        aff(Disposition.CURIOUS, Tactic.STEP_TOWARD, 2.4, Tactic.WATCH_ELSE, 2.0, Tactic.HOLD, 1.3, Tactic.VANISH, 0.6, Tactic.INVESTIGATE, 1.5);
        aff(Disposition.DECEPTIVE, Tactic.WALK_OFF, 2.2, Tactic.TURN_AWAY, 1.8, Tactic.VANISH, 1.4, Tactic.TURN_AROUND, 2.0, Tactic.HOLD, 0.7);
        aff(Disposition.AGGRESSIVE, Tactic.HUNT, 2.6, Tactic.STEP_TOWARD, 1.6, Tactic.CONTINUE, 2.0, Tactic.VANISH, 0.5, Tactic.WALK_OFF, 0.4);
        aff(Disposition.PATIENT, Tactic.HOLD, 1.8, Tactic.STAND_STILL, 2.2, Tactic.WALK_OFF, 1.3, Tactic.HUNT, 0.5, Tactic.CONTINUE, 0.8);
        aff(Disposition.DETACHED, Tactic.TURN_AWAY, 2.4, Tactic.WATCH_ELSE, 2.4, Tactic.WALK_OFF, 1.6, Tactic.HUNT, 0.3, Tactic.STEP_TOWARD, 0.5);
        aff(Disposition.INVESTIGATIVE, Tactic.INVESTIGATE, 3.0, Tactic.WATCH_ELSE, 1.4, Tactic.STEP_TOWARD, 1.3, Tactic.CONTINUE, 1.2);
    }

    public Disposition now;
    /** Test and debug: what it has been this encounter. */
    public final java.util.List<Disposition> history = new java.util.ArrayList<>();

    public Personality(Disposition start) {
        now = start;
        history.add(start);
    }

    public double affinity(Tactic t) {
        return AFFINITY.get(now).getOrDefault(t, 1.0);
    }

    /** Something happened that might change her mood: a nudge toward one of these, maybe. */
    public void nudge(RandomSource r, Disposition... toward) {
        if (toward.length == 0 || r.nextDouble() >= MindConfig.get().personalitySwitching) return;
        Disposition d = toward[r.nextInt(toward.length)];
        if (d == now) return;
        now = d;
        history.add(d);
    }

    /** The disposition she arrives in: from what she knows of this player (habits seen, how used to her they are). */
    public static Disposition opening(BehavioralMemory mem, java.util.UUID player, long now, int encounters, RandomSource r, Bonds.Type bond) {
        Map<Disposition, Double> w = new EnumMap<>(Disposition.class);
        for (Disposition d : Disposition.values()) w.put(d, 1.0);
        if (encounters < 3) { w.merge(Disposition.WATCHFUL, 2.0, Double::sum); w.merge(Disposition.CURIOUS, 1.0, Double::sum); }
        if (mem.habit(player, now) != null) w.merge(Disposition.INVESTIGATIVE, 2.0, Double::sum);
        double used = 0;
        for (Tactic t : Tactic.values()) used += mem.expectation(player, "approached:" + t.name(), now);
        if (used > 4) { w.merge(Disposition.DECEPTIVE, 1.5, Double::sum); w.merge(Disposition.DETACHED, 1.0, Double::sum); }
        if (encounters > 8) w.merge(Disposition.AGGRESSIVE, 0.6, Double::sum);
        Bonds.moods(bond).forEach((d, v) -> w.merge(d, v, Double::sum));
        double sum = 0;
        for (double v : w.values()) sum += v;
        double x = r.nextDouble() * sum;
        for (var e : w.entrySet()) {
            x -= e.getValue();
            if (x < 0) return e.getKey();
        }
        return Disposition.WATCHFUL;
    }
}
