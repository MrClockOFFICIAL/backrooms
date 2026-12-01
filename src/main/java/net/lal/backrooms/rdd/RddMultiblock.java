package net.lal.backrooms.rdd;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.lal.backrooms.rdd.Rdd.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Checking a machine is built right, from its computer. The frame is an upright ring 9 across (its bottom set into the floor as a
 * threshold): ring casing all round, a displacement coil at each of the four diagonals and the reality core at the crown, round an
 * opening about 7 across. The power regulator touches the ring; the control assembly and the computer are within 4 blocks of it;
 * a generator feeds the regulator through cable.
 */
public final class RddMultiblock {
    private RddMultiblock() {}

    public static final int W = 9, H = 9, REACH = 4;
    /** How far out from the ring's sides an electromagnetic tower may stand. */
    public static final int TOWER_REACH = 3;
    /** The ring: cells this far from the middle are ring, nearer are the opening, further are nothing to do with it. */
    public static final double INNER = 3.3, OUTER = 4.7;
    /** Where the coils and the core go (column, row from the bottom-left of the 9 x 9 square). */
    public static final int[][] COILS = {{1, 1}, {7, 1}, {1, 7}, {7, 7}};
    public static final int[] CORE = {4, 8};

    /** What was found: whether it's whole, its tier, what's wrong (if anything), and where its pieces are. */
    public static final class Frame {
        public boolean valid;
        public int tier, lowest = 3, highest = 1;
        public final List<Component> problems = new ArrayList<>();
        public BlockPos origin;                         // bottom-left corner of the ring's 9 x 9 square (lowest x or z)
        public Direction.Axis axis;                     // the ring stands across this axis (it runs along it)
        public BlockPos regulator, control, generator;
        public final List<BlockPos> worn = new ArrayList<>();
        public final List<BlockPos> frame = new ArrayList<>();
        /** The two electromagnetic towers (left, right), and every tower the wiring reaches. */
        public final List<BlockPos> towers = new ArrayList<>(), wiredTowers = new ArrayList<>();
        /** The cradle (optional): where its eight frame blocks go, and which are missing. */
        public final List<BlockPos> cradle = new ArrayList<>(), cradleMissing = new ArrayList<>();

        /** The cradle is whole: all eight of its frame blocks in. */
        public boolean cradled() {
            return !cradle.isEmpty() && cradleMissing.isEmpty();
        }

        public BlockPos at(int i, int j) {
            return at(origin, axis, i, j);
        }

        public static BlockPos at(BlockPos origin, Direction.Axis axis, int i, int j) {
            return axis == Direction.Axis.X ? origin.offset(i, j, 0) : origin.offset(0, j, i);
        }

        /** The opening's blocks. */
        public List<BlockPos> opening() {
            return openingCells(origin, axis);
        }

        /** The middle of the ring. */
        public net.minecraft.world.phys.Vec3 centre() {
            return net.minecraft.world.phys.Vec3.atCenterOf(at(4, 4));
        }

        /** The floor of the opening, in the middle (where you stand to walk through). */
        public BlockPos floor() {
            return at(4, 1);
        }

        void count(int t) {
            lowest = Math.min(lowest, t);
            highest = Math.max(highest, t);
        }
    }

    /** Where the cradle's frame blocks go: either face of the ring, on the floor, under its lower curve (columns 1, 2, 6 and 7). */
    public static final int[] CRADLE_COLUMNS = {1, 2, 6, 7};

    public static List<BlockPos> cradleCells(BlockPos origin, Direction.Axis axis) {
        List<BlockPos> out = new ArrayList<>();
        for (int side : new int[]{-1, 1})
            for (int i : CRADLE_COLUMNS) {
                BlockPos q = Frame.at(origin, axis, i, 1);
                out.add(axis == Direction.Axis.X ? q.offset(0, 0, side) : q.offset(side, 0, 0));
            }
        return out;
    }

    public static List<BlockPos> openingCells(BlockPos origin, Direction.Axis axis) {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < W; i++) for (int j = 0; j < H; j++) if (opening(i, j)) out.add(Frame.at(origin, axis, i, j));
        return out;
    }

    public static boolean opening(int i, int j) {
        return Math.hypot(i - 4, j - 4) < INNER;
    }

    public static boolean ring(int i, int j) {
        double d = Math.hypot(i - 4, j - 4);
        return d >= INNER && d < OUTER;
    }

    /** What belongs at (i, j): a part, null for the opening (must be clear), or CABLE as a stand-in for "nothing to do with it". */
    static Part want(int i, int j) {
        if (opening(i, j)) return null;
        if (!ring(i, j)) return Part.CABLE;
        for (int[] c : COILS) if (c[0] == i && c[1] == j) return Part.COIL;
        if (i == CORE[0] && j == CORE[1]) return Part.CORE;
        return Part.CASING;
    }

    static Component name(Part p) {
        return Component.translatable("rdd.backrooms.part." + p.name().toLowerCase(java.util.Locale.ROOT));
    }

    static RddBlocks.PartOf partAt(Level l, BlockPos p) {
        return l.getBlockState(p).getBlock() instanceof RddBlocks.PartOf po ? po : null;
    }

    public static Frame check(Level level, BlockPos computer) {
        Frame best = null;
        int bestScore = -1;
        int r = W + REACH + 1;
        for (BlockPos p : BlockPos.betweenClosed(computer.offset(-r, -H - REACH, -r), computer.offset(r, REACH + 1, r))) {
            RddBlocks.PartOf po = partAt(level, p);
            if (po == null || po.part() != Part.COIL) continue;
            for (Direction.Axis ax : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z})
                for (int[] c : COILS) {
                    Frame f = new Frame();
                    f.origin = (ax == Direction.Axis.X ? p.offset(-c[0], -c[1], 0) : p.offset(0, -c[1], -c[0])).immutable();
                    f.axis = ax;
                    int score = frameScore(level, f);
                    if (score > bestScore) {
                        bestScore = score;
                        best = f;
                    }
                }
        }
        if (best == null || bestScore < 6) {
            Frame f = new Frame();
            f.problems.add(Component.translatable("rdd.backrooms.err.no_frame", W, H, REACH));
            return f;
        }
        Frame f = best;
        f.problems.clear();
        f.lowest = 3;
        f.highest = 1;
        f.worn.clear();
        f.frame.clear();
        f.towers.clear();
        f.wiredTowers.clear();
        f.cradle.clear();
        f.cradleMissing.clear();
        // the frame itself, and an empty opening
        for (int i = 0; i < W; i++)
            for (int j = 0; j < H; j++) {
                BlockPos q = f.at(i, j);
                Part want = want(i, j);
                if (want == Part.CABLE) continue;
                BlockState st = level.getBlockState(q);
                if (want == null) {
                    if (!st.isAir() && !st.is(Rdd.RIFT) && f.problems.size() < 6) f.problems.add(Component.translatable("rdd.backrooms.err.blocked", q.getX(), q.getY(), q.getZ()));
                    continue;
                }
                f.frame.add(q.immutable());
                RddBlocks.PartOf po = partAt(level, q);
                if (po == null || po.part() != want) {
                    if (f.problems.size() < 6) f.problems.add(Component.translatable("rdd.backrooms.err.missing", name(want), q.getX(), q.getY(), q.getZ()));
                    continue;
                }
                f.count(po.tier());
                wear(level, q, st, f);
            }
        // the cradle (optional): frame blocks on the floor in front of and behind the ring's lower curve, clear of the walkway
        for (BlockPos q : cradleCells(f.origin, f.axis)) {
            f.cradle.add(q);
            if (!level.getBlockState(q).is(RddInstall.RING_FRAME)) f.cradleMissing.add(q);
        }
        // the computer near enough
        if (!near(f, computer, REACH)) f.problems.add(Component.translatable("rdd.backrooms.err.too_far", name(Part.COMPUTER), REACH));
        RddBlocks.PartOf comp = partAt(level, computer);
        if (comp != null) f.count(comp.tier());
        // the regulator against the frame
        for (BlockPos q : f.frame) {
            for (Direction d : Direction.values()) {
                BlockPos n = q.relative(d);
                RddBlocks.PartOf po = partAt(level, n);
                if (po != null && po.part() == Part.REGULATOR && (f.regulator == null || po.tier() > partAt(level, f.regulator).tier())) f.regulator = n.immutable();
            }
        }
        if (f.regulator == null) f.problems.add(Component.translatable("rdd.backrooms.err.no_regulator"));
        else {
            f.count(partAt(level, f.regulator).tier());
            wear(level, f.regulator, level.getBlockState(f.regulator), f);
        }
        // a control assembly within reach
        BlockPos a = f.at(0, 0), b = f.at(W - 1, H - 1);
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.min(a, b).offset(-REACH, -REACH, -REACH), BlockPos.max(a, b).offset(REACH, REACH, REACH))) {
            RddBlocks.PartOf po = partAt(level, q);
            if (po != null && po.part() == Part.CONTROL && near(f, q, REACH) && (f.control == null || po.tier() > partAt(level, f.control).tier())) f.control = q.immutable();
        }
        if (f.control == null) f.problems.add(Component.translatable("rdd.backrooms.err.too_far", name(Part.CONTROL), REACH));
        else f.count(partAt(level, f.control).tier());
        // a generator, through cable, to the regulator
        if (f.regulator != null) {
            Set<BlockPos> seen = new HashSet<>();
            ArrayDeque<BlockPos> q = new ArrayDeque<>();
            q.add(f.regulator);
            seen.add(f.regulator);
            int cableLow = 3;
            boolean anyCable = false;
            // the whole network: cable and floor wire from the regulator, to a generator and the towers
            while (!q.isEmpty() && seen.size() < 2048) {
                BlockPos c = q.poll();
                for (Direction d : Direction.values()) {
                    BlockPos n = c.relative(d).immutable();
                    if (!seen.add(n)) continue;
                    BlockState ns = level.getBlockState(n);
                    if (ns.getBlock() instanceof RddInstall.Tower) {
                        BlockPos base = RddInstall.Tower.base(ns, n);
                        if (!f.wiredTowers.contains(base)) f.wiredTowers.add(base);
                        continue;
                    }
                    if (ns.getBlock() instanceof RddInstall.Wire) {
                        q.add(n);
                        continue;
                    }
                    RddBlocks.PartOf po = partAt(level, n);
                    if (po == null) continue;
                    if (po.part() == Part.GENERATOR) {
                        if (f.generator == null) f.generator = n;
                        continue;
                    }
                    if (po.part() == Part.CABLE) {
                        anyCable = true;
                        cableLow = Math.min(cableLow, po.tier());
                        q.add(n);
                    }
                }
            }
            if (f.generator == null) f.problems.add(Component.translatable("rdd.backrooms.err.no_generator"));
            else {
                f.count(partAt(level, f.generator).tier());
                if (anyCable) f.count(cableLow);
            }
        }
        // an electromagnetic tower each side of the ring, wired in
        for (int side = 0; side < 2; side++) {
            BlockPos found = null;
            for (int di = 1; di <= TOWER_REACH && found == null; di++)
                for (int off = -TOWER_REACH; off <= TOWER_REACH && found == null; off++)
                    for (int j = -1; j <= 2 && found == null; j++) {
                        int i = side == 0 ? -di : W - 1 + di;
                        BlockPos q = f.at(i, j);
                        q = f.axis == Direction.Axis.X ? q.offset(0, 0, off) : q.offset(off, 0, 0);
                        BlockState st = level.getBlockState(q);
                        if (st.getBlock() instanceof RddInstall.Tower && st.getValue(RddInstall.Tower.PART) == 0) found = q.immutable();
                    }
            String sideName = Component.translatable("rdd.backrooms.side." + side).getString();
            if (found == null) f.problems.add(Component.translatable("rdd.backrooms.err.no_tower", sideName, TOWER_REACH));
            else {
                f.towers.add(found);
                if (f.regulator != null && !f.wiredTowers.contains(found))
                    f.problems.add(Component.translatable("rdd.backrooms.err.tower_unwired", sideName, found.getX(), found.getY(), found.getZ()));
            }
        }
        if (f.highest - f.lowest >= 2) f.problems.add(Component.translatable("rdd.backrooms.err.mixed"));
        f.tier = f.lowest;
        f.valid = f.problems.isEmpty();
        return f;
    }

    private static void wear(Level level, BlockPos q, BlockState st, Frame f) {
        if (!st.hasProperty(RddBlocks.Worn.WEAR)) return;
        f.worn.add(q.immutable());
        if (st.getValue(RddBlocks.Worn.WEAR) >= 3 && f.problems.size() < 8)
            f.problems.add(Component.translatable("rdd.backrooms.err.burnt", st.getBlock().getName(), q.getX(), q.getY(), q.getZ()));
    }

    /** How many of the frame's places hold the right part (any tier). */
    private static int frameScore(Level level, Frame f) {
        int n = 0;
        for (int i = 0; i < W; i++)
            for (int j = 0; j < H; j++) {
                Part want = want(i, j);
                if (want == null || want == Part.CABLE) continue;
                RddBlocks.PartOf po = partAt(level, f.at(i, j));
                if (po != null && po.part() == want) n++;
            }
        return n;
    }

    /** Whether p is within reach blocks of any of the frame (by the biggest of the three distances). */
    static boolean near(Frame f, BlockPos p, int reach) {
        BlockPos a = f.at(0, 0), b = f.at(W - 1, H - 1);
        BlockPos lo = BlockPos.min(a, b), hi = BlockPos.max(a, b);
        int dx = Math.max(0, Math.max(lo.getX() - p.getX(), p.getX() - hi.getX()));
        int dy = Math.max(0, Math.max(lo.getY() - p.getY(), p.getY() - hi.getY()));
        int dz = Math.max(0, Math.max(lo.getZ() - p.getZ(), p.getZ() - hi.getZ()));
        return Math.max(dx, Math.max(dy, dz)) <= reach;
    }
}
