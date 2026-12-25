package net.lal.backrooms.pools;

import net.lal.backrooms.pools.Stack.Feature;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The stairs between floors, in blocks. */
final class StairShapes {
    private StairShapes() {}

    static final BlockState AIR = Blocks.AIR.defaultBlockState(), WATER = Blocks.WATER.defaultBlockState();

    static BlockState tile() {
        return PoolStyle.TILE.defaultBlockState();
    }

    static BlockState step(Direction d) {
        return PoolStyle.stairs(PoolStyle.TILE).defaultBlockState().setValue(StairBlock.FACING, d);
    }

    static BlockState lamp(int kind, Direction d) {
        return PoolStyle.SKY.get(kind).defaultBlockState().setValue(PoolStyle.FACE, d);
    }

    /** The rooms at the two ends of a stairwell, round the well: the walkway, its floor, its ceiling with a few lamps; null: solid. */
    private static BlockState landing(Feature f, int u, int v, int y, boolean well) {
        for (int w : new int[]{f.hi, f.lo}) {
            if (y < w - 1 || y > w + 5) continue;
            if (y == w - 1) return well && w == f.hi ? AIR : tile();
            if (y == w + 5 && well && w == f.lo) return AIR;
            if (y == w + 5) return (u == 1 || u == f.wide - 2) && (v == 1 || v == f.deep - 2) ? lamp(3, Direction.DOWN) : tile();
            return AIR;
        }
        return well && y >= f.lo && y < f.hi ? AIR : null;
    }

    /** Whether a column stands at the edge of the well on the upper floor, where a low wall runs. */
    private static BlockState rail(Feature f, int y) {
        return y == f.hi ? PoolStyle.slab(PoolStyle.COPING).defaultBlockState() : null;
    }

    interface At {
        BlockState at(Feature f, int u, int v, int y);
    }

    private static void each(Canvas c, At s) {
        for (int y = c.lo; y <= c.hi; y++) for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) c.set(u, y, v, s.at(c.f, u, v, y));
    }

    static void square(Canvas c) {
        each(c, StairShapes::square);
    }

    static void spiral(Canvas c) {
        each(c, StairShapes::spiral);
    }

    static BlockState square(Feature f, int u, int v, int y) {
        int x = u - 2, z = v - 2;
        boolean well = x >= 0 && z >= 0 && x < 8 && z < 8;
        if (!well) {
            boolean lip = x >= -1 && z >= -1 && x <= 8 && z <= 8 && !(x <= 1 && z <= 1);           // (open where the top landing is)
            BlockState r = lip ? rail(f, y) : null;
            return r != null ? r : landing(f, u, v, y, false);
        }
        if (x >= 2 && z >= 2 && x < 6 && z < 6) {                                                  // the core, a lamp on each face every half turn
            if (y >= f.hi + 5 || y < f.lo) return null;
            int k = Math.floorMod(y - f.lo, 8);
            if (k == 6 && y < f.hi) {
                if (z == 2 && (x == 3 || x == 4)) return lamp(2, Direction.NORTH);
                if (z == 5 && (x == 3 || x == 4)) return lamp(2, Direction.SOUTH);
                if (x == 2 && (z == 3 || z == 4)) return lamp(2, Direction.WEST);
                if (x == 5 && (z == 3 || z == 4)) return lamp(2, Direction.EAST);
            }
            return y >= f.hi + 1 ? landing(f, u, v, y, true) : tile();
        }
        // where along a turn this column is: 0 to 3 the steps east along the north side, 4 the corner, and so on round
        int side, k;
        Direction d;
        if (z < 2 && x >= 2 && x < 6) { side = 0; k = x - 2; d = Direction.EAST; }
        else if (x >= 6 && z >= 2 && z < 6) { side = 1; k = z - 2; d = Direction.SOUTH; }
        else if (z >= 6 && x >= 2 && x < 6) { side = 2; k = 5 - x; d = Direction.WEST; }
        else if (x < 2 && z >= 2 && z < 6) { side = 3; k = 5 - z; d = Direction.NORTH; }
        else { side = x < 2 ? z < 2 ? 0 : 3 : z < 2 ? 1 : 2; k = -1; d = null; }
        int h = y - f.lo - side * 4;                                                              // over the walking height at the foot of this side, on the first turn
        if (y >= f.lo - 1 && y < f.hi + (d == null && side == 0 ? 0 : -1) + 1) {
            int t = Math.floorMod(h + 1, 16) - 1;                                                  // -1: the block under that height
            if (d == null) {
                if (t == -1) return tile();
            } else if (y >= f.lo) {
                if (t == k) return step(d);
                if (t == k - 1 && y < f.hi) return tile();
            }
        }
        if (d != null && y == f.lo - 1) return tile();
        return landing(f, u, v, y, true);
    }

    static BlockState spiral(Feature f, int u, int v, int y) {
        int x = u - 2, z = v - 2;
        boolean well = x >= 0 && z >= 0 && x < 7 && z < 7;
        int s = RoundStair.step(Math.clamp(x, 0, 6), Math.clamp(z, 0, 6));
        boolean old = RoundStair.OLD.get();
        if (!well) {
            boolean lip = x >= -1 && z >= -1 && x <= 7 && z <= 7 && s > 2;
            BlockState r = lip ? rail(f, y) : null;
            return r != null ? r : landing(f, u, v, y, false);
        }
        if (x >= 2 && x <= 4 && z >= 2 && z <= 4) {
            if (y < f.lo || y > f.hi) return landing(f, u, v, y, true);
            return Math.floorMod(y - f.lo, 8) == 5 && (x == 3 || z == 3) && y < f.hi ? PoolBlocks.TILE_GLOW.defaultBlockState() : tile();
        }
        if (y == f.lo - 1) return tile();
        if (s <= 2 && y == f.hi - 1) return tile();                                              // the top landing
        if (!old && y == f.hi && x == 1 && z < 2) return rail(f, y);                              // a low wall at its edge, over the drop
        if (y >= f.lo && y < f.hi) {
            int t = Math.floorMod(y - f.lo - s, 16);
            if (t == 0) return RoundStair.tread(x, z, true);
            if (t == 15 && y > f.lo) return tile();
            if (!old && RoundStair.outer(x, z)) return RoundStair.round(PoolStyle.Plan.CURVE_IN, x, z, 0);         // the well is round
        }
        return landing(f, u, v, y, true);
    }
}
