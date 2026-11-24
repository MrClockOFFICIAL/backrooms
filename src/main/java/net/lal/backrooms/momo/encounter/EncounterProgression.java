package net.lal.backrooms.momo.encounter;

import java.util.List;

import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.util.RandomSource;

/**
 * Turns a player's encounter history into decisions. The stage (from the encounter
 * count) sets the base odds; recent history nudges them: players who keep charging
 * at her make her bolder, and after a hunt she tends to come back stalking. Nothing
 * here guarantees an attack.
 */
public final class EncounterProgression {
    private EncounterProgression() {}

    public static MomoConfig.Stage stage(EncounterTracker.Record r) {
        return MomoConfig.get().stage(r.encounters());
    }

    private static int recent(List<String> history, String outcome, int lastN) {
        int n = 0;
        for (int i = Math.max(0, history.size() - lastN); i < history.size(); i++) if (history.get(i).startsWith(outcome)) n++;
        return n;
    }

    /** Whether she may hunt this player at all yet (never in the first five encounters). */
    public static boolean mayHunt(EncounterTracker.Record r) {
        return stage(r).huntMultiplier > 0;
    }

    /** Boldness bonus from how the player has been treating her. */
    public static double boldness(EncounterTracker.Record r) {
        return 0.1 * recent(r.history(), "approached", 3) + 0.05 * recent(r.history(), "hurt", 3);
    }

    /** How a new encounter opens. */
    public static MomoState openingState(EncounterTracker.Record r, RandomSource random) {
        MomoConfig.Stage s = stage(r);
        double hunt = s.huntMultiplier > 0 ? s.openWithHuntChance + boldness(r) * 0.5 : 0;
        double stalk = s.openWithStalkChance + boldness(r) + (recent(r.history(), "hunt", 1) > 0 ? 0.15 : 0);
        if (s.observeThenStalkChance <= 0) stalk = 0;   // the first stage only ever watches
        double roll = random.nextDouble();
        if (roll < hunt) return MomoState.HUNTING;
        if (roll < hunt + stalk) return MomoState.STALKING;
        return MomoState.OBSERVING;
    }

    /** After watching for a while: start following, or leave? */
    public static boolean observeThenStalk(EncounterTracker.Record r, RandomSource random) {
        MomoConfig.Stage s = stage(r);
        if (s.observeThenStalkChance <= 0) return false;
        return random.nextDouble() < Math.min(0.95, s.observeThenStalkChance + boldness(r));
    }

    /** Whether this stalk will, at some point, turn into a hunt. */
    public static boolean stalkEscalates(EncounterTracker.Record r, RandomSource random) {
        MomoConfig.Stage s = stage(r);
        if (s.huntMultiplier <= 0) return false;
        double p = MomoConfig.get().huntProbability * s.huntMultiplier + boldness(r);
        return random.nextDouble() < Math.min(0.9, p);
    }

    /** Walked up to while she watches: does she lunge instead of vanishing? */
    public static boolean huntWhenApproached(EncounterTracker.Record r, RandomSource random) {
        MomoConfig.Stage s = stage(r);
        if (s.huntMultiplier <= 0) return false;
        return random.nextDouble() < Math.min(0.85, 0.3 * s.huntMultiplier + boldness(r));
    }

    /** Stared down while stalking: does she snap and hunt instead of vanishing? */
    public static boolean huntWhenStaredDown(EncounterTracker.Record r, RandomSource random) {
        MomoConfig.Stage s = stage(r);
        if (s.huntMultiplier <= 0) return false;
        return random.nextDouble() < MomoConfig.get().huntProbability * 0.5 * s.huntMultiplier + boldness(r);
    }
}
