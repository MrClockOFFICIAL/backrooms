package net.lal.backrooms.lodger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.facility.DuctBlock;
import net.lal.backrooms.facility.GrateBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** The ways through ventilation ducts, for the one creature that uses them. A grate that's still screwed on keeps it in, or out. */
final class LodgerDucts {
    private LodgerDucts() {}

    private static final int NEAR = 7, UP = 5, MOST = 600;

    static boolean duct(Level l, BlockPos p) { return l.getBlockState(p).getBlock() instanceof DuctBlock; }

    /** Whether it can get in or out of this duct on that side. */
    private static boolean way(Level l, BlockPos p, Direction d) {
        if (!l.getBlockState(p).getValue(DuctBlock.OPEN.get(d))) return false;
        BlockState n = l.getBlockState(p.relative(d));
        if (n.getBlock() instanceof DuctBlock) return false;
        if (n.getBlock() instanceof GrateBlock) return n.getValue(GrateBlock.SCREWS) == 0 || n.getValue(BlockStateProperties.OPEN);
        return n.getCollisionShape(l, p.relative(d)).isEmpty();
    }

    private static boolean mouth(Level l, BlockPos p) { for (Direction d : Direction.values()) if (way(l, p, d)) return true; return false; }

    /** Cells from a mouth near it to the one nearest somebody (or to where they are, if they're in there too). Empty: there's no way that gets it nearer. */
    static List<BlockPos> route(Level l, Vec3 from, Vec3 to) {
        BlockPos a = BlockPos.containing(from), in = null, goal = BlockPos.containing(to);
        double best = 1e9;
        for (BlockPos p : BlockPos.betweenClosed(a.offset(-NEAR, -UP, -NEAR), a.offset(NEAR, UP, NEAR))) {
            double d = p.distToCenterSqr(from);
            if (d < best && duct(l, p) && mouth(l, p)) { best = d; in = p.immutable(); }
        }
        if (in == null) return List.of();
        Map<BlockPos, BlockPos> back = new HashMap<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        back.put(in, in);
        q.add(in);
        BlockPos out = null;
        boolean inside = duct(l, goal);
        best = from.distanceTo(to) - 1.5;
        while (!q.isEmpty() && back.size() < MOST) {
            BlockPos p = q.poll();
            double d = Math.sqrt(p.distToCenterSqr(to));
            if (inside ? p.equals(goal) : d < best && mouth(l, p)) { best = d; out = p; if (inside) break; }
            for (Direction s : Direction.values()) {
                BlockPos n = p.relative(s);
                if (l.getBlockState(p).getValue(DuctBlock.OPEN.get(s)) && duct(l, n) && back.putIfAbsent(n, p) == null) q.add(n);
            }
        }
        if (out == null) return List.of();
        List<BlockPos> r = new ArrayList<>();
        for (BlockPos p = out; ; p = back.get(p)) { r.add(p); if (p.equals(in)) break; }
        Collections.reverse(r);
        return r;
    }
}
