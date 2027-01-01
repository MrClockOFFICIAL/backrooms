package net.lal.backrooms.level0;

import java.util.Random;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.UpperFloors;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/**
 * Level 0's dice, rolled from the world's seed and the place [ANSWER 31 Dec: same odds as before]: what's under a section, what's over it, and which of its walls flicker
 * are the same whenever somebody gets there, so the admin panel's map can say so beforehand.
 */
public final class L0Dice {
    private L0Dice() {}

    public static Random at(long seed, int tx, int tz, int salt) { return new Random(L0Tower.hash(seed, tx, tz, salt)); }

    private static float roll(long seed, int tx, int tz, int salt) { return at(seed, tx, tz, salt).nextFloat(); }

    /** For whatever's put into a floor that has been built. */
    public static Random in(long seed, BlockPos origin, int salt) { return at(seed ^ origin.getY() * 0x9E3779B97F4A7C15L, origin.getX(), origin.getZ(), salt); }

    public static RandomSource source(long seed, int tx, int tz, int salt) { return RandomSource.create(L0Tower.hash(seed, tx, tz, salt)); }

    /** A basement under it. (Never under The Photo or The End Is Near: whoever asks looks for those.) */
    public static boolean basement(long seed, int tx, int tz) {
        return !Level0Basement.never && (Level0Basement.force || roll(seed, tx, tz, 81001) < Level0Basement.CHANCE);
    }

    /** A stairwell down to the Parking Lot. */
    public static boolean lot(long seed, int tx, int tz) {
        return !basement(seed, tx, tz) && !Level0Basement.never && (Level0Basement.forceLevel1 || roll(seed, tx, tz, 81002) < Level0Basement.LEVEL1_CHANCE);
    }

    /** Stairs from floor {@code k} up to another, that go up with it. */
    public static boolean up(long seed, int tx, int tz, int k) {
        if (k >= UpperFloors.TOP || BackroomsGenerator.noStairs && k == 0 && !BackroomsGenerator.forceStairs) return false;
        if (k == 0) return BackroomsGenerator.forceStairs || roll(seed, tx, tz, 81003) < BackroomsGenerator.V3_UPPER_CHANCE;
        return roll(seed, tx, tz, 81003 + k) < BackroomsGenerator.V3_MORE_FLOORS;
    }

    public static boolean atrium(long seed, int tx, int tz, int k) {
        return BackroomsGenerator.forceAtrium || roll(seed, tx, tz, 81020 + k) < BackroomsGenerator.V3_ATRIUM_CHANCE;
    }

    /** Which floors have a patch of flickering wallpaper, and an odd door. */
    public static boolean flicker(long seed, int tx, int tz, int k) { return at(seed, tx, tz, 81040 + k).nextInt(BackroomsGenerator.FLICKER_RARITY) == 0; }

    public static boolean odd(long seed, int tx, int tz, int k) {
        return BackroomsGenerator.forceOddDoor || at(seed, tx, tz, 81060 + k).nextInt(BackroomsGenerator.ODD_DOOR_RARITY) == 0;
    }

    /** The Exit: 1 a real one, 2 one that isn't, 0 none. */
    public static int exit(long seed, BlockPos origin) {
        if (ExitDoors.force != 0) return ExitDoors.force;
        L0Config cfg = L0Config.get();
        double d = exitDice(seed, origin).nextDouble(), real = 1.0 / Math.max(1, cfg.exitReal);
        return d < real ? 1 : d < real + 1.0 / Math.max(1, cfg.exitFake) ? 2 : 0;
    }

    /** (The dice the Exit has always had.) */
    static Random exitDice(long seed, BlockPos origin) { return new Random(seed ^ (origin.asLong() * 0x9E3779B97F4A7C15L)); }
}
