package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.function.IntPredicate;

import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** {@link PoolWalk} for all the floors of a region at once: one region of the Poolrooms as a player gets about in it, from its real blocks: walking, stepping up, crouching, swimming, climbing, falling, and doors that open from one side. */
final class StackWalk {
    static final int D = PoolBuilder.WALK[PoolBuilder.MAIN], Y0 = 24, H = 252, R = 128;
    private static final byte FREE = 1, WATER = 2, LADDER = 4, HALF = 8, UPPER = 16, LOW = 32;
    private final byte[] cell = new byte[R * R * H];
    private final byte[] door = new byte[R * R * H];
    final int x0, z0;

    StackWalk(ServerLevel L, int rx, int rz) {
        x0 = rx * R;
        z0 = rz * R;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < R; x++) for (int z = 0; z < R; z++) for (int y = 0; y < H; y++) {
            BlockState s = L.getBlockState(p.set(x0 + x, Y0 + y, z0 + z));
            byte b = 0;
            if (s.getBlock() instanceof DoorBlock) {
                b = FREE;
                if (s.is(PoolProps.DOOR_ONEWAY)) door[id(x, y, z)] = (byte) (1 + s.getValue(DoorBlock.FACING).get2DDataValue());
            } else if (s.getBlock() instanceof LadderBlock) b = FREE | LADDER;
            else {
                VoxelShape c = s.getCollisionShape(L, p);
                if (c.isEmpty()) b = FREE;
                else if (s.getBlock() instanceof net.minecraft.world.level.block.StairBlock || c.max(Direction.Axis.Y) <= 0.72) b = FREE | HALF;
                else if (c.min(Direction.Axis.Y) >= 0.5 && c.min(Direction.Axis.Y) < 0.6) b = UPPER;
                else if (c.max(Direction.Axis.Y) < 1.01 && c.bounds().getXsize() < 0.99 && c.bounds().getZsize() < 0.99 && c.bounds().getXsize() * c.bounds().getZsize() < 0.3) b = LOW;
            }
            if (!s.getFluidState().isEmpty() && b != 0) b |= WATER;
            cell[id(x, y, z)] = b;
        }
    }

    static int id(int x, int y, int z) {
        return (x * R + z) * H + y;
    }

    private boolean is(int x, int y, int z, int f) {
        return x >= 0 && z >= 0 && y >= 0 && x < R && z < R && y < H && (cell[id(x, y, z)] & f) != 0;
    }

    /** Whether a body fits with its feet here: upright, crouched under a slab, or swimming in one block. */
    boolean fits(int x, int y, int z) {
        return is(x, y, z, FREE) && (is(x, y + 1, z, FREE) || is(x, y + 1, z, UPPER) || is(x, y, z, WATER));
    }

    private boolean held(int x, int y, int z) {
        return is(x, y, z, WATER | LADDER | HALF) || y > 0 && !is(x, y - 1, z, FREE) || is(x, y - 1, z, HALF | LADDER);
    }

    private boolean shut(int x, int y, int z, int nx, int nz) {
        for (int k = 0; k < 2; k++) {
            int f = y + k < H ? door[id(nx, y + k, nz)] : 0;
            if (f == 0) continue;
            Direction d = Direction.from2DDataValue(f - 1);
            if (nx - x == -d.getStepX() && nz - z == -d.getStepZ()) return true;                 // coming at it from the side it faces
        }
        return false;
    }

    /** Whether you can go from one spot to the one next to it (or above, or below). */
    boolean step(int x, int y, int z, int nx, int ny, int nz) {
        if (!fits(nx, ny, nz) || !fits(x, y, z)) return false;
        if (nx == x && nz == z) return ny < y || is(x, y, z, WATER | LADDER) && (is(x, ny, z, WATER | LADDER) || is(x, y, z, LADDER));
        if (!held(x, y, z)) return false;
        if (ny > y) return fits(x, ny, z) && !shut(x, ny, z, nx, nz) && held(nx, ny, nz);
        return !shut(x, y, z, nx, nz);
    }

    /** Everywhere that can be reached from here (or, in reverse, from where here can be reached), among the columns allowed. */
    BitSet flood(int start, boolean reverse, IntPredicate column) {
        BitSet seen = new BitSet(cell.length);
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(start);
        seen.set(start);
        while (!q.isEmpty()) {
            int i = q.poll(), y = i % H, z = i / H % R, x = i / H / R;
            for (int k = 0; k < 14; k++) {
                int d = k < 12 ? k % 4 : 4, nx = x + (d == 0 ? -1 : d == 1 ? 1 : 0), nz = z + (d == 2 ? -1 : d == 3 ? 1 : 0), ny = k < 12 ? y + k / 4 - 1 : k == 12 ? y - 1 : y + 1;
                if (nx < 0 || nz < 0 || ny < 0 || nx >= R || nz >= R || ny >= H || !column.test(nx * R + nz)) continue;
                int j = id(nx, ny, nz);
                if (seen.get(j)) continue;
                boolean ok = reverse ? k < 12 && ny < y ? step(nx, ny, nz, x, y, z) : k < 12 && ny > y ? false : step(nx, ny, nz, x, y, z)
                        : k < 12 && ny < y ? false : step(x, y, z, nx, ny, nz);
                if (!ok) continue;
                seen.set(j);
                q.add(j);
            }
        }
        return seen;
    }

    BitSet flood(int start, boolean reverse) {
        return flood(start, reverse, c -> true);
    }

    /** The first place to stand in a column at about the walking height, or -1. */
    int stand(int x, int z, int D) {
        for (int k = 0; k < 14; k++) {
            int y = D - Y0 + (k % 2 == 0 ? k / 2 : -k / 2 - 1);
            if (fits(x, y, z) && held(x, y, z)) return id(x, y, z);
        }
        return -1;
    }

    static boolean any(BitSet s, int x, int z) {
        int i = id(x, 0, z), n = s.nextSetBit(i);
        return n >= 0 && n < i + H;
    }

    boolean air(int x, int y, int z) {
        return is(x, y - Y0, z, FREE) && !is(x, y - Y0, z, WATER);
    }

    /** The way from one spot to another among the columns allowed, as spots, or null. */
    java.util.List<Integer> path(int from, int to, IntPredicate column) {
        java.util.Map<Integer, Integer> came = new java.util.HashMap<>();
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(from);
        came.put(from, -1);
        while (!q.isEmpty() && !came.containsKey(to)) {
            int i = q.poll(), y = i % H, z = i / H % R, x = i / H / R;
            for (int k = 0; k < 10; k++) {
                int d = k < 8 ? k % 4 : 4, nx = x + (d == 0 ? -1 : d == 1 ? 1 : 0), nz = z + (d == 2 ? -1 : d == 3 ? 1 : 0), ny = k < 4 ? y : k < 8 ? y + 1 : k == 8 ? y - 1 : y + 1;
                if (nx < 0 || nz < 0 || ny < 0 || nx >= R || nz >= R || ny >= H || !column.test(nx * R + nz)) continue;
                int j = id(nx, ny, nz);
                if (came.containsKey(j) || !step(x, y, z, nx, ny, nz)) continue;
                came.put(j, i);
                q.add(j);
            }
        }
        if (!came.containsKey(to)) return null;
        java.util.LinkedList<Integer> out = new java.util.LinkedList<>();
        for (int i = to; i >= 0; i = came.get(i)) out.addFirst(i);
        return out;
    }

    boolean water(int i) {
        return (cell[i] & WATER) != 0;
    }

    boolean low(int i) {
        return i % H + 1 < H && (cell[i + 1] & UPPER) != 0;
    }
}
