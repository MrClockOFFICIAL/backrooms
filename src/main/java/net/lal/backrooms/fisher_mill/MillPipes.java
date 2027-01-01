package net.lal.backrooms.fisher_mill;

import static net.lal.backrooms.fisher_mill.MillBlocks.*;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The last thing done to the pipework: no pipe, duct or spout just stops. An end that would hang in the air loops round into the one beside it, or
 * bends into the nearest ceiling, floor or wall, or runs on until it reaches something. {@link #open} finds any that still do (tests use it).
 */
public final class MillPipes {
    private final FisherMillGenerator g;
    /** Every cell with a pipe, slanting spout or ceiling run in it, in the order they were laid. */
    final Set<BlockPos> laid = new LinkedHashSet<>();
    private final Map<BlockPos, EnumSet<Direction>> to = new LinkedHashMap<>();
    /** Ends there was nothing at all for: they stop in a closed fitting. */
    int blind;

    MillPipes(FisherMillGenerator g) { this.g = g; }

    private static BlockPos step(BlockPos p, Direction d) { return p.relative(d); }
    private BlockState at(BlockPos p) { return g.get(p.getX(), p.getY(), p.getZ()); }
    private void put(BlockPos p, BlockState s) { g.set(p.getX(), p.getY(), p.getZ(), s); }
    private boolean air(BlockPos p) { return at(p).isAir(); }

    /** Something a pipe going {@code d} can disappear into. */
    private static boolean wall(BlockGetter level, BlockPos p, BlockState s, Direction d) {
        if (s.isSolidRender() || (s.is(COLUMN) || s.is(OCTAGON) || s.is(ROUND)) && (s.getValue(PART) == 2 || d.getAxis().isVertical())) return true;
        if (s.getBlock() instanceof MillPlant.Giant || s.is(MillPlant.STEAM_JOINT) && d.getAxis().isVertical()) return true;
        return !(s.getBlock() instanceof JointedPipe) && s.isFaceSturdy(level, p, d.getOpposite());
    }

    private boolean wall(BlockPos p, Direction d) { return wall(g.level, g.at(p.getX(), p.getY(), p.getZ()), at(p), d); }

    /** What a pipe may stand on or come down into: a machine, a vat. */
    private static boolean takes(BlockState s, Direction d) { return d.getAxis().isVertical() && (s.getBlock() instanceof MachineBlock || s.is(VAT) || s.is(TIMBER) || s.is(GRAIN) || s.is(CONVEYOR)); }

    void fit() {
        for (BlockPos p : List.copyOf(laid)) if (at(p).getBlock() instanceof JointedPipe) {
            Direction.Axis a = at(p).getValue(RotatedPillarBlock.AXIS);
            to.put(p, EnumSet.of(Direction.fromAxisAndDirection(a, Direction.AxisDirection.NEGATIVE), Direction.fromAxisAndDirection(a, Direction.AxisDirection.POSITIVE)));
        }
        Set<BlockPos> plain = new LinkedHashSet<>(to.keySet());
        for (BlockPos p : List.copyOf(laid)) if (at(p).is(SPOUT) || at(p).is(CREAM_SPOUT) || at(p).is(SLOPING_DUCT)) slope(p);
        for (BlockPos p : List.copyOf(to.keySet())) for (Direction d : List.copyOf(to.get(p))) if (end(p, d)) close(p, d);
        to.forEach((p, sides) -> {
            BlockState s = at(p);
            if (!(plain.contains(p) && sides.size() == 2 && sides.stream().allMatch(d -> d.getAxis() == s.getValue(RotatedPillarBlock.AXIS)))) put(p, JointedPipe.going(s, sides));
        });
        for (BlockPos p : laid) if (at(p).is(FIXTURE)) ceiling(p);
    }

    /** Whether the pipe at p ends in the open on this side. If it only runs up against another pipe, that one gets a branch to it. */
    private boolean end(BlockPos p, Direction d) {
        BlockPos n = step(p, d);
        if (to.containsKey(n)) { to.get(n).add(d.getOpposite()); return false; }
        return !wall(n, d) && !takes(at(n), d) && !slopeMeets(at(n), d.getOpposite());
    }

    private void bend(BlockPos p, Direction from, Direction into) {
        to.get(p).remove(from);
        to.get(p).add(into);
    }

    /** Runs the pipe on from p, n cells along d. */
    private void run(BlockPos p, Direction d, int n) {
        BlockState s = at(p).getBlock().defaultBlockState().setValue(RotatedPillarBlock.AXIS, d.getAxis());
        for (int k = 1; k <= n; k++) {
            BlockPos q = p.relative(d, k);
            put(q, s);
            to.put(q, EnumSet.of(d, d.getOpposite()));
        }
    }

    /** How many clear cells there are from p along d before something to end in, or -1. */
    private int clear(BlockPos p, Direction d, int most) {
        for (int k = 1; k <= most + 1; k++) {
            BlockPos q = p.relative(d, k);
            if (to.containsKey(q) || wall(q, d) || takes(at(q), d)) return k - 1;
            if (!air(q)) return -1;
        }
        return -1;
    }

    private void arrive(BlockPos p, Direction d) { end(p, d); }

    private void close(BlockPos p, Direction d) {
        Direction[] order = d.getAxis().isVertical() ? new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}
                : new Direction[]{Direction.UP, Direction.DOWN, d.getClockWise(), d.getCounterClockWise()};
        Block kind = at(p).getBlock();
        for (Direction e : order) {                                             // round into the one beside it
            BlockPos q = step(p, e);
            if (to.containsKey(q) && at(q).is(kind) && to.get(q).size() == 2 && to.get(q).contains(d) && to.get(q).contains(d.getOpposite()) && end(q, d)) {
                bend(p, d, e);
                bend(q, d, e.getOpposite());
                return;
            }
        }
        for (Direction e : order) if (!to.get(p).contains(e) && wall(step(p, e), e)) { bend(p, d, e); return; }
        for (Direction e : order) if (!to.get(p).contains(e) && to.containsKey(step(p, e))) { bend(p, d, e); arrive(p, e); return; }
        if (d == Direction.UP) for (Direction e : order) {                      // up, over and down again
            int n = clear(step(p, e), Direction.DOWN, 5);
            BlockPos q = step(p, e), foot = q.relative(Direction.DOWN, Math.max(n, 0));
            if (n < 0 || !air(q) || foot.getY() != p.getY() - n || !g.clearFor(foot)) continue;
            bend(p, d, e);
            run(p, e, 1);
            to.put(q, EnumSet.of(e.getOpposite(), Direction.DOWN));
            run(q, Direction.DOWN, n);
            arrive(foot, Direction.DOWN);
            return;
        }
        int on = clear(p, d, 4);
        if (on > 0) { run(p, d, on); arrive(p.relative(d, on), d); return; }
        for (Direction e : order) {
            int n = to.get(p).contains(e) ? -1 : clear(p, e, 5);
            if (n <= 0) continue;
            bend(p, d, e);
            run(p, e, n);
            arrive(p.relative(e, n), e);
            return;
        }
        to.get(p).remove(d);                                                    // nowhere to go: a closed fitting
        blind++;
    }

    /** The two ends of a slanting spout: low in front, high at the back. */
    private void slope(BlockPos p) {
        BlockState s = at(p);
        Direction f = s.getValue(FACING);
        BlockState low = at(p.relative(f).below()), high = at(p.relative(f.getOpposite()).above());
        if (!(low.is(s.getBlock()) && low.getValue(FACING) == f)) put(p, s = s.setValue(FOOT, turn(p, s, f, Direction.DOWN, f)));
        if (!(high.is(s.getBlock()) && high.getValue(FACING) == f)) s = s.setValue(HEAD, turn(p, s, f, Direction.UP, f.getOpposite()));
        put(p, s);
    }

    /** Which way a spout's end bends: 1 straight down (or up), 2 left, 3 right, 4 on into what's ahead. */
    private int turn(BlockPos p, BlockState s, Direction f, Direction v, Direction ahead) {
        Direction[] way = {v, f.getCounterClockWise(), f.getClockWise(), ahead};
        for (int k : new int[]{0, 3, 1, 2}) if (wall(step(p, way[k]), way[k])) return k + 1;
        for (int k : new int[]{0, 1, 2, 3}) if (to.containsKey(step(p, way[k]))) { to.get(step(p, way[k])).add(way[k].getOpposite()); return k + 1; }
        int n = clear(p, v, 5);
        if (n > 0) {
            BlockState pipe = (s.is(SPOUT) ? SPOUT_PIPE : s.is(CREAM_SPOUT) ? CREAM_PIPE : DUCT).defaultBlockState();
            for (int k = 1; k <= n; k++) { put(p.relative(v, k), pipe); to.put(p.relative(v, k), EnumSet.of(v, v.getOpposite())); }
            arrive(p.relative(v, n), v);
        } else if (n < 0) blind++;
        return 1;
    }

    /** The red main and the conduits turn up into the ceiling where they stop. */
    private void ceiling(BlockPos p) {
        BlockState s = at(p);
        int kind = s.getValue(MillFixture.KIND);
        if (kind > MillFixture.RED_MAIN) return;
        Direction f = s.getValue(FACING);
        boolean a = stops(p, s, f), b = stops(p, s, f.getOpposite());
        int end = kind == MillFixture.RED_MAIN ? MillFixture.RED_MAIN_END : MillFixture.CONDUIT_END;
        if (a && b) put(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        else if (a || b) put(p, s.setValue(MillFixture.KIND, a ? end : end + 1));
    }

    private boolean stops(BlockPos p, BlockState s, Direction d) {
        BlockPos n = step(p, d);
        return !wall(n, d) && !run(s, at(n));
    }

    private static boolean run(BlockState s, BlockState o) {
        if (!o.is(FIXTURE) || o.getValue(FACING) != s.getValue(FACING)) return false;
        return red(s.getValue(MillFixture.KIND)) == red(o.getValue(MillFixture.KIND)) && red(o.getValue(MillFixture.KIND)) >= 0;
    }

    private static int red(int kind) { return kind == MillFixture.RED_MAIN || kind == MillFixture.RED_MAIN_END || kind == MillFixture.RED_MAIN_END + 1 ? 1 : kind < MillFixture.RED_MAIN || kind == MillFixture.CONDUIT_END || kind == MillFixture.CONDUIT_END + 1 ? 0 : -1; }

    /** Whether what's at p (in a finished mill) has an end you could look into. */
    public static boolean open(BlockGetter level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.getBlock() instanceof JointedPipe) {
            for (Direction d : Direction.values()) {
                if (!JointedPipe.goes(s, d)) continue;
                BlockState n = level.getBlockState(p.relative(d));
                boolean meets = n.getBlock() instanceof JointedPipe && JointedPipe.goes(n, d.getOpposite()) || slopeMeets(n, d.getOpposite());
                if (!meets && !wall(level, p.relative(d), n, d) && !takes(n, d)) return true;
            }
            return false;
        }
        if (s.is(SPOUT) || s.is(CREAM_SPOUT) || s.is(SLOPING_DUCT)) {
            Direction f = s.getValue(FACING);
            BlockState low = level.getBlockState(p.relative(f).below()), high = level.getBlockState(p.relative(f.getOpposite()).above());
            return s.getValue(FOOT) == 0 && !low.is(s.getBlock()) || s.getValue(HEAD) == 0 && !high.is(s.getBlock());
        }
        if (!s.is(FIXTURE) || s.getValue(MillFixture.KIND) > MillFixture.RED_MAIN) return false;
        for (Direction d : new Direction[]{s.getValue(FACING), s.getValue(FACING).getOpposite()})
            if (!wall(level, p.relative(d), level.getBlockState(p.relative(d)), d) && !run(s, level.getBlockState(p.relative(d)))) return true;
        return false;
    }

    private static boolean slopeMeets(BlockState s, Direction side) {
        if (!(s.is(SPOUT) || s.is(CREAM_SPOUT) || s.is(SLOPING_DUCT))) return false;
        Direction f = s.getValue(FACING);
        int foot = s.getValue(FOOT), head = s.getValue(HEAD), turn = side == f.getCounterClockWise() ? 2 : side == f.getClockWise() ? 3 : -1;
        return side == Direction.DOWN && foot == 1 || side == Direction.UP && head == 1 || turn > 0 && (foot == turn || head == turn) || side == f && foot == 4 || side == f.getOpposite() && head == 4;
    }
}
