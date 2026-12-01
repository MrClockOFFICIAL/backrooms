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
 * Checking a machine is built right, from its computer. The frame stands upright, 7 wide and 9 tall, around a 5 x 7 opening: a
 * displacement coil in each corner, the reality core in the middle of the top bar, casing for the rest. The power regulator touches
 * the frame; the control assembly and the computer are within 4 blocks of it; a generator feeds the regulator through cable.
 */
public final class RddMultiblock {
    private RddMultiblock() {}

    public static final int W = 7, H = 9, REACH = 4;

    /** What was found: whether it's whole, its tier, what's wrong (if anything), and where its pieces are. */
    public static final class Frame {
        public boolean valid;
        public int tier, lowest = 3, highest = 1;
        public final List<Component> problems = new ArrayList<>();
        public BlockPos origin;                         // bottom-left corner (lowest x or z)
        public Direction.Axis axis;                     // the frame runs along this axis
        public BlockPos regulator, control, generator;
        public final List<BlockPos> worn = new ArrayList<>();
        public final List<BlockPos> frame = new ArrayList<>();

        /** The opening's block at column i (0-4), row j (0-6). */
        public BlockPos opening(int i, int j) {
            return at(i + 1, j + 1);
        }

        public BlockPos at(int i, int j) {
            return axis == Direction.Axis.X ? origin.offset(i, j, 0) : origin.offset(0, j, i);
        }

        public net.minecraft.world.phys.Vec3 centre() {
            return net.minecraft.world.phys.Vec3.atBottomCenterOf(opening(2, 0));
        }

        void count(int t) {
            lowest = Math.min(lowest, t);
            highest = Math.max(highest, t);
        }
    }

    static Part want(int i, int j) {
        boolean corner = (i == 0 || i == W - 1) && (j == 0 || j == H - 1);
        if (corner) return Part.COIL;
        if (j == H - 1 && i == W / 2) return Part.CORE;
        if (i == 0 || i == W - 1 || j == 0 || j == H - 1) return Part.CASING;
        return null;                                    // the opening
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
            for (Direction.Axis ax : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
                Frame f = new Frame();
                f.origin = p.immutable();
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
        // the frame itself, and an empty opening
        for (int i = 0; i < W; i++)
            for (int j = 0; j < H; j++) {
                BlockPos q = f.at(i, j);
                Part want = want(i, j);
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
            while (!q.isEmpty() && seen.size() < 512 && f.generator == null) {
                BlockPos c = q.poll();
                for (Direction d : Direction.values()) {
                    BlockPos n = c.relative(d).immutable();
                    if (!seen.add(n)) continue;
                    RddBlocks.PartOf po = partAt(level, n);
                    if (po == null) continue;
                    if (po.part() == Part.GENERATOR) {
                        f.generator = n;
                        break;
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
                if (want == null) continue;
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
