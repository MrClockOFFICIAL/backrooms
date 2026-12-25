package net.lal.backrooms.test;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import net.lal.backrooms.pools.FloorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** The leak checker [BRIEF 23 Dec, 2f]: finds water that could get out of where it belongs, or drip through a floor, in a box of a built poolrooms. */
final class Leaks {
    /** What was wrong, how often, and where first. */
    final Map<String, Integer> found = new TreeMap<>();
    final Map<String, BlockPos> first = new HashMap<>();
    long water;

    private void add(String what, BlockPos p) {
        found.merge(what, 1, Integer::sum);
        first.putIfAbsent(what, p.immutable());
    }

    static String id(BlockState s) {
        return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
    }

    /** Looks at every block of water with x0 <= x < x1, z0 <= z < z1, y0 <= y <= y1. */
    Leaks scan(ServerLevel L, int x0, int z0, int x1, int z1, int y0, int y1) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) for (int y = y0; y <= y1; y++) {
            BlockState s = L.getBlockState(p.set(x, y, z));
            FluidState f = s.getFluidState();
            if (f.isEmpty()) continue;
            water++;
            if (!f.isSource()) add("flowing water (" + id(s) + ")", p);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState n = L.getBlockState(q.setWithOffset(p, d));
                if (n.isAir()) add("beside air", p);
            }
            BlockState under = L.getBlockState(q.set(x, y - 1, z));
            if (!under.getFluidState().isEmpty()) continue;
            if (!under.isCollisionShapeFullBlock(L, q) || under.is(FloorBlocks.FALL)) add("over a block that is not full (" + id(under) + ")", p);
            BlockState seal = L.getBlockState(q.set(x, y - 2, z)), ceiling = L.getBlockState(q.set(x, y - 3, z));
            if (under.is(net.lal.backrooms.pools.PoolStyle.GLASS)) continue;                              // (a designed glass floor)
            if (!seal.isCollisionShapeFullBlock(L, q.set(x, y - 2, z)) || !ceiling.isCollisionShapeFullBlock(L, q.set(x, y - 3, z))) add("fewer than two solid blocks under the pool's bottom", p);
        }
        return this;
    }

    @Override
    public String toString() {
        StringBuilder b = new StringBuilder(water + " blocks of water");
        for (var e : found.entrySet()) b.append("; ").append(e.getValue()).append(" x ").append(e.getKey()).append(", first at ").append(first.get(e.getKey()).toShortString());
        return b.toString();
    }

    void check(String where) {
        if (!found.isEmpty()) throw new AssertionError("leaks in " + where + ": " + this);
    }

    /** What the water of a box is now; {@link #changed} says how much of it is different later. */
    static Map<BlockPos, FluidState> remember(ServerLevel L, BlockPos a, BlockPos b, boolean poke) {
        Map<BlockPos, FluidState> m = new HashMap<>();
        for (BlockPos p : BlockPos.betweenClosed(a, b)) {
            FluidState f = L.getBlockState(p).getFluidState();
            m.put(p.immutable(), f);
            if (poke && !f.isEmpty()) L.scheduleTick(p.immutable(), Fluids.WATER, 1);
        }
        return m;
    }

    static String changed(ServerLevel L, Map<BlockPos, FluidState> was) {
        int n = 0;
        StringBuilder b = new StringBuilder();
        for (var e : was.entrySet()) {
            BlockState now = L.getBlockState(e.getKey());
            if (!now.getFluidState().equals(e.getValue()) && n++ < 5) b.append(" ").append(e.getKey().toShortString()).append(" ").append(id(now));
        }
        return n == 0 ? null : n + " blocks of water changed:" + b;
    }
}
