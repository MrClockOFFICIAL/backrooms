package net.lal.backrooms.pools;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The steps of every round stair in the poolrooms: a turn of sixteen in seven columns by seven, two wide, about a core of three by three [ANSWER 24 Dec]. Each step is level all the way
 * across; the four corners are flat turns with their outer edge rounded. (They used to take their height from each column's own angle, so neighbours differed: {@link #was}, kept so that
 * those can be found and mended.)
 */
final class RoundStair {
    private RoundStair() {}

    /** Set while something is painted the old way, to compare. */
    static final ThreadLocal<Boolean> OLD = ThreadLocal.withInitial(() -> false);

    /** Which of a turn's sixteen steps a column is, from the west side round by the north. */
    static int step(int x, int z) {
        if (OLD.get()) return was(x, z);
        if (x < 2 && z < 2) return 2;
        if (x > 4 && z < 2) return 6;
        if (x > 4 && z > 4) return 10;
        if (x < 2 && z > 4) return 14;
        if (z < 2) return x + 1;
        if (x > 4) return z + 5;
        if (z > 4) return 15 - x;
        return z == 4 ? 15 : z == 3 ? 0 : 1;
    }

    static int was(int x, int z) {
        return (int) Math.floor((Math.atan2(z + 0.5 - 3.5, x + 0.5 - 3.5) + Math.PI) / (2 * Math.PI) * 16) & 15;
    }

    static boolean core(int x, int z) {
        return x >= 2 && x <= 4 && z >= 2 && z <= 4;
    }

    /** The outermost column of a corner. */
    static boolean outer(int x, int z) {
        return (x == 0 || x == 6) && (z == 0 || z == 6);
    }

    /** What you stand on at a column's step. */
    static BlockState tread(int x, int z, boolean walled) {
        int s = step(x, z);
        if (OLD.get()) return StairShapes.step(PoolBuilder.tangent((s + 0.5) / 16 * 2 * Math.PI - Math.PI));
        if ((s & 3) == 2) {                                                                          // a corner: you come on to it by two stairs side by side, and turn on the flat
            if (outer(x, z)) return walled ? StairShapes.tile() : round(PoolStyle.Plan.CURVE_OUT, x, z, 2);
            if (s == 2 && z == 0 || s == 6 && x == 6 || s == 10 && z == 6 || s == 14 && x == 0) return StairShapes.tile();
        }
        return StairShapes.step(s <= 2 || s == 15 ? Direction.NORTH : s <= 6 ? Direction.EAST : s <= 10 ? Direction.SOUTH : Direction.WEST);
    }

    /** A rounded piece in a corner column: its solid side to the outside, or (turned by two) to the inside. */
    static BlockState round(PoolStyle.Plan plan, int x, int z, int turn) {
        int k = (x == 0 ? z == 0 ? 0 : 3 : z == 0 ? 1 : 2) + turn & 3;
        return PoolStyle.plan(plan).defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}[k]);
    }

    /** A stair standing free: what is at a height over its foot, of so many steps in all, with two blocks of thickness under each tread from the second turn on; null: nothing. */
    static BlockState free(int x, int z, int h, int rise) {
        if (core(x, z) || h < 0 || h >= rise) return null;
        int t = Math.floorMod(h - step(x, z), 16);
        if (t == 0) return tread(x, z, false);
        int over = h + 16 - t;
        return t >= 14 && over >= 16 && over < rise ? BackroomsMod.POOL_TILE.defaultBlockState() : null;
    }
}
