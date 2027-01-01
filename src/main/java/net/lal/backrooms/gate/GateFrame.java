package net.lal.backrooms.gate;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.lal.backrooms.gate.GateBlocks.Kind;
import net.lal.backrooms.gate.GateBlocks.Piece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What a computer is joined to (by conduit, or touching), and what's still missing. The ring is 9 across, whatever the tier [ANSWER 30 Dec]. */
public final class GateFrame {
    static final int REACH = 32, MOST = 900;

    public final List<Component> problems = new ArrayList<>();
    public final List<BlockPos> ring = new ArrayList<>(), lamps = new ArrayList<>(), burnt = new ArrayList<>(), towers = new ArrayList<>();
    public BlockPos origin, pump, generator;
    public Direction.Axis axis = Direction.Axis.X;
    /** The weakest piece it can't do without decides. */
    public int tier = 3;
    /** Every piece is in place (some may be burnt out); and that nothing's burnt either. */
    public boolean whole;

    /** A coil tower stands each side of the ring, joined on: the field drifts more slowly [ANSWER 31 Dec]. */
    public boolean steadied;

    public boolean ready() { return whole && burnt.isEmpty(); }

    public BlockPos at(int i, int j) { return GateRingShape.at(origin, axis, i, j); }

    public List<BlockPos> opening() { return origin == null ? List.of() : GateRingShape.openingCells(origin, axis); }

    static Kind want(int i, int j) {
        for (int[] c : GateRingShape.COILS) if (c[0] == i && c[1] == j) return Kind.MAGNET;
        return i == GateRingShape.CORE[0] && j == GateRingShape.CORE[1] ? Kind.CORE : Kind.RING;
    }

    public static GateFrame look(Level l, BlockPos computer) {
        GateFrame f = new GateFrame();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(computer);
        seen.add(computer);
        while (!q.isEmpty() && seen.size() < MOST) {
            BlockPos p = q.poll();
            if (!(l.getBlockState(p).getBlock() instanceof Piece b)) continue;
            switch (b.kind) {
                case RING, MAGNET, CORE -> f.ring.add(p);
                case LAMP -> f.lamps.add(p);
                case PUMP -> { if (f.pump == null) { f.pump = GateBlocks.Tank.main(l.getBlockState(p), p); f.tier = Math.min(f.tier, b.tier); } }
                case GENERATOR -> { if (f.generator == null) { f.generator = GateBlocks.Tank.main(l.getBlockState(p), p); f.tier = Math.min(f.tier, b.tier); } }
                case TOWER -> { if (l.getBlockState(p).getValue(GateBlocks.PART) == 0) f.towers.add(p); }
                case COMPUTER -> { if (p.equals(computer)) f.tier = Math.min(f.tier, b.tier); else continue; }
                default -> {}
            }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (n.distManhattan(computer) <= REACH && l.isLoaded(n) && l.getBlockState(n).getBlock() instanceof Piece && seen.add(n)) q.add(n);
            }
        }
        if (f.ring.isEmpty()) f.say("no_ring");
        else f.measure(l);
        if (f.pump == null) f.say("no_pump");
        if (f.generator == null) f.say("no_generator");
        if (f.lamps.isEmpty()) f.say("no_lamp");
        for (BlockPos t : new BlockPos[]{f.pump, f.generator}) if (t != null && !whole(l, t)) f.problems.add(Component.translatable("gate.backrooms.need.half", l.getBlockState(t).getBlock().getName()));
        f.whole = f.problems.isEmpty();
        for (BlockPos b : f.burnt) f.problems.add(Component.translatable("gate.backrooms.need.burnt", l.getBlockState(b).getBlock().getName(), b.getX(), b.getY(), b.getZ()));
        return f;
    }

    private static boolean whole(Level l, BlockPos t) { return l.getBlockState(t).getBlock() instanceof GateBlocks.Tank && GateBlocks.Tank.pair(l.getBlockState(t), l.getBlockState(GateBlocks.Tank.other(l.getBlockState(t), t))); }

    /** Where the scaffolding goes: a column eight high each side, a block clear of the ring. */
    public static List<BlockPos> columns(BlockPos o, Direction.Axis a) {
        List<BlockPos> out = new ArrayList<>();
        for (int i : new int[]{-2, 10}) for (int j = 0; j < 8; j++) out.add(GateRingShape.at(o, a, i, j));
        return out;
    }

    /** And the feet: before and behind each column, and before and behind the ring either side of the way in. */
    public static List<BlockPos> feet(BlockPos o, Direction.Axis a) {
        List<BlockPos> out = new ArrayList<>();
        for (int i : new int[]{-2, 2, 6, 10}) for (int d = -1; d <= 1; d += 2) out.add(GateRingShape.at(o, a, i, 0).relative(a == Direction.Axis.X ? Direction.SOUTH : Direction.EAST, d));
        return out;
    }

    private void bolted(Level l, List<BlockPos> at, Kind k) {
        int n = 0;
        BlockPos first = null;
        for (BlockPos p : at) if (!(l.getBlockState(p).getBlock() instanceof Piece b && b.kind == k)) { n++; if (first == null) first = p; }
        if (n > 0) say(k.name().toLowerCase(java.util.Locale.ROOT), n, first.getX(), first.getY(), first.getZ());
    }

    private void say(String k, Object... a) { problems.add(Component.translatable("gate.backrooms.need." + k, a)); }

    private void measure(Level l) {
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, z1 = x1;
        for (BlockPos p : ring) {
            x0 = Math.min(x0, p.getX());
            y0 = Math.min(y0, p.getY());
            z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX());
            z1 = Math.max(z1, p.getZ());
        }
        axis = x1 - x0 >= z1 - z0 ? Direction.Axis.X : Direction.Axis.Z;
        if ((axis == Direction.Axis.X ? z1 - z0 : x1 - x0) > 0) { say("bent"); return; }
        BlockPos corner = new BlockPos(x0, y0, z0);
        // part of a ring reaches only so far: try every square that covers what's there, and keep the one with least left to do
        int best = Integer.MAX_VALUE, w = axis == Direction.Axis.X ? x1 - x0 : z1 - z0;
        for (int s = 0; s <= Math.max(0, 8 - w); s++) for (int dy = 0; dy <= (w >= 8 ? 4 : 0); dy++) {
            BlockPos o = axis == Direction.Axis.X ? corner.offset(-s, -dy, 0) : corner.offset(0, -dy, -s);
            int n = 0;
            for (int i = 0; i < 9; i++) for (int j = 0; j < 9; j++) if (GateRingShape.ring(i, j) && !(l.getBlockState(GateRingShape.at(o, axis, i, j)).getBlock() instanceof Piece b && b.kind == want(i, j))) n++;
            if (n < best) { best = n; origin = o; }
        }
        int[] missing = new int[3];
        BlockPos[] first = new BlockPos[3];
        for (int i = 0; i < 9; i++) for (int j = 0; j < 9; j++) {
            BlockPos p = at(i, j);
            BlockState s = l.getBlockState(p);
            if (GateRingShape.opening(i, j)) {
                if (!s.canBeReplaced() && s.isSolid()) say("blocked", p.getX(), p.getY(), p.getZ());
            } else if (GateRingShape.ring(i, j)) {
                Kind k = want(i, j);
                if (s.getBlock() instanceof Piece b && b.kind == k) {
                    tier = Math.min(tier, b.tier);
                    if (s.hasProperty(GateBlocks.BURNT) && s.getValue(GateBlocks.BURNT)) burnt.add(p);
                } else {
                    if (missing[k.ordinal()]++ == 0) first[k.ordinal()] = p;
                }
            }
        }
        for (Kind k : new Kind[]{Kind.RING, Kind.MAGNET, Kind.CORE}) if (missing[k.ordinal()] > 0) {
            BlockPos p = first[k.ordinal()];
            say(k.name().toLowerCase(java.util.Locale.ROOT), missing[k.ordinal()], p.getX(), p.getY(), p.getZ());
        }
        bolted(l, columns(origin, axis), Kind.FRAME);
        bolted(l, feet(origin, axis), Kind.FOOT);
        boolean left = false, right = false;
        for (BlockPos p : towers) {
            boolean x = axis == Direction.Axis.X;
            int along = x ? p.getX() - origin.getX() : p.getZ() - origin.getZ(), off = x ? p.getZ() - origin.getZ() : p.getX() - origin.getX();
            if (Math.abs(off) > 3 || Math.abs(p.getY() - origin.getY()) > 3) continue;
            left |= along < 0 && along >= -10;
            right |= along > 8 && along <= 18;
        }
        steadied = left && right;
    }
}
