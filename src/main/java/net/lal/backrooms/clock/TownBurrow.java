package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.lal.backrooms.clock.TownWorks.Col;
import net.lal.backrooms.dreamworld.DreamCanvas;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The tunnels, eight layers of them [ANSWERS 30 Dec]: three of concrete, two where the concrete gives way to brick, three of brick and brass, the
 * last level with the floors of the Works. The first is under every avenue and three rings, the second under the half hours and three rings
 * between; from the third down nobody planned them: they bend, branch and stop. Square stairs lead from each to the next, each somewhere else.
 */
public final class TownBurrow {
    /** Where your feet are, by layer (1 to 8). */
    static final int[] FEET = {0, TownWorks.TUNNEL, 122, 115, 108, 101, 94, 75, TownWorks.FLOOR};
    static final int[] RINGS2 = {260, 460, 540};
    private static final int[] DOWN1 = {260, 460, 540}, DOWN2 = {200, 350, 500};
    /** Kinds of air, over what {@link TownWorks} has: a tunnel, a room, a stair (each plus the layer). */
    static final int WAY = 16, ROOM = 32, STAIR = 48;

    /** What a room is: 0 boiler, 1 valves, 2 stores, 3 an office, 4 a workshop, 5 a cistern, 6 stopped clocks, 7 wheels, 8 nothing any more. */
    record Room(int layer, int x, int z, int hx, int hz, int high, int kind) {}
    record Stair(int layer, int x, int z) { int top() { return FEET[layer]; } int bottom() { return FEET[layer + 1]; } }
    /** A straight piece of tunnel: along x or z, {@code at} on the other axis, {@code half} wide each side of it. */
    record Run(int layer, boolean alongX, int at, int lo, int hi, int half, int id) {}
    private record Box(int x0, int y0, int z0, int x1, int y1, int z1, byte kind) {}

    final TownPlan p;
    final TownWorks.Deep deep;
    final List<Room> rooms = new ArrayList<>();
    final List<Stair> stairs = new ArrayList<>();
    final List<Run> runs = new ArrayList<>();
    /** The meeting points of each layer from the third down. */
    @SuppressWarnings("unchecked")
    final List<int[]>[] nodes = new List[9];
    private final Map<Long, List<Box>> boxes = new HashMap<>();
    private final Map<Long, List<Run>> runsIn = new HashMap<>();
    private final Map<Long, List<Room>> roomsIn = new HashMap<>();
    private final Map<Long, List<Stair>> stairsIn = new HashMap<>();

    private static final Map<Long, TownBurrow> ALL = new ConcurrentHashMap<>();
    static TownBurrow of(TownPlan p) { return ALL.computeIfAbsent(p.seed, k -> new TownBurrow(p)); }

    // ------------------------------------------------------------------ laying it out

    private static final int[] STEP = {0, 0, 0, 27, 24, 22, 23, 25, 27};
    private static final double[] LOOPS = {0, 0, 0, .42, .33, .25, .17, .11, .08};

    private TownBurrow(TownPlan p) {
        this.p = p;
        deep = TownWorks.deep(p);
        for (int l = 3; l <= 8; l++) maze(l);
        // from the first to the second, off the avenues; from the second to the third, off the half hours
        for (int k = 0; k < 12; k++) for (int i = 0; i < 3; i++) {
            down(1, k, DOWN1[i], 15);
            down(2, k + .5, DOWN2[i], 15);
        }
        for (int l = 3; l <= 7; l++) for (int i = -5; i < 5; i++) for (int j = -5; j < 5; j++) for (int t = 0; t < 14; t++) {
            int x = i * 124 + (int) (p.unit(i * 31L + t, j * 17L + l, 400) * 124), z = j * 124 + (int) (p.unit(i * 31L + t, j * 17L + l, 401) * 124);
            if (free(l, x, z, 7) && free(l + 1, x, z, 7) && stair(l, x, z)) break;
        }
        for (int k = 0; k < 12; k++) for (int r : TownWorks.HALLS) toHall(k, r);
        for (int l = 3; l <= 8; l++) rooms(l);
        for (Room r : rooms) { box(r.x - r.hx, FEET[r.layer], r.z - r.hz, r.x + r.hx, FEET[r.layer] + r.high - 1, r.z + r.hz, ROOM + r.layer); index(roomsIn, r, r.x - r.hx, r.z - r.hz, r.x + r.hx, r.z + r.hz); }
        for (Stair s : stairs) {
            box(s.x - 5, s.top(), s.z - 5, s.x + 5, s.top() + 3, s.z + 5, ROOM + s.layer);
            box(s.x - 5, s.bottom(), s.z - 5, s.x + 5, s.bottom() + 3, s.z + 5, ROOM + s.layer + 1);
            box(s.x - 3, s.bottom(), s.z - 3, s.x + 3, s.top() + 3, s.z + 3, STAIR + s.layer);
            index(stairsIn, s, s.x - 6, s.z - 6, s.x + 6, s.z + 6);
        }
    }

    /** Whether there's nothing else in the ground there, this far round. */
    private boolean free(int l, int x, int z, int m) {
        Col c = new Col(x, z);
        if (c.f < 36 + m || c.f > 596 - m) return false;
        for (int r : TownWorks.HALLS) {
            if (l >= 5 && Math.hypot(c.a - r, c.b) < 21.8 + m) return false;
            if (l < 5) { BlockPos q = TownWorks.edge(c.k, r, 1, TownWorks.HALL); if (Math.max(Math.abs(q.getX() - x), Math.abs(q.getZ() - z)) < 3 + m) return false; }
        }
        if (l == 7 && m > 5 && Math.abs(c.b) < 4 + m) return false;                                        // a stair or a tall room comes up beside the galleries, not through them
        BlockPos b = deep.base();
        return b == null || l > 4 || x < b.getX() - 30 - m || x > b.getX() + 55 + m || Math.abs(z - b.getZ()) > 17 + m;
    }

    private boolean way(int l, int x0, int z0, int x1, int z1) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int i = 0; i <= n; i += 2) if (!free(l, x0 + Integer.signum(x1 - x0) * i, z0 + Integer.signum(z1 - z0) * i, 2)) return false;
        return free(l, x1, z1, 2);
    }

    /** 0 no way round, 1 along x first, 2 along z first. */
    private int bend(int l, int x0, int z0, int x1, int z1) {
        boolean first = p.unit(x0 * 7L + x1, z0 * 5L + z1, 402) < .5;
        for (int t = 0; t < 2; t++) {
            boolean x = first ^ t == 1;
            if (x ? way(l, x0, z0, x1, z0) && way(l, x1, z0, x1, z1) : way(l, x0, z0, x0, z1) && way(l, x0, z1, x1, z1)) return x ? 1 : 2;
        }
        return 0;
    }

    private void dig(int l, int x0, int z0, int x1, int z1, int how) {
        int half = l >= 4 && p.unit(x0 + z1, z0 + x1, 403) < .14 ? 2 : 1;
        if (how == 1) { run(l, true, z0, x0, x1, half); run(l, false, x1, z0, z1, half); }
        else { run(l, false, x0, z0, z1, half); run(l, true, z1, x0, x1, half); }
    }

    private void run(int l, boolean x, int at, int a, int b, int half) {
        if (a == b) return;
        Run r = new Run(l, x, at, Math.min(a, b) - half, Math.max(a, b) + half, half, runs.size());
        runs.add(r);
        int x0 = x ? r.lo : at - half, x1 = x ? r.hi : at + half, z0 = x ? at - half : r.lo, z1 = x ? at + half : r.hi;
        box(x0, FEET[l], z0, x1, FEET[l] + 3, z1, WAY + l);
        index(runsIn, r, x0, z0, x1, z1);
    }

    private void box(int x0, int y0, int z0, int x1, int y1, int z1, int kind) { index(boxes, new Box(x0, y0, z0, x1, y1, z1, (byte) kind), x0, z0, x1, z1); }

    private static <T> void index(Map<Long, List<T>> m, T t, int x0, int z0, int x1, int z1) {
        for (int i = x0 - 2 >> 4; i <= x1 + 2 >> 4; i++) for (int j = z0 - 2 >> 4; j <= z1 + 2 >> 4; j++) m.computeIfAbsent(key(i, j), k -> new ArrayList<>()).add(t);
    }

    private static long key(int cx, int cz) { return (long) cx << 32 | cz & 0xFFFFFFFFL; }

    private void maze(int l) {
        int s = STEP[l], n = 600 / s + 1, w = 2 * n + 1;
        int[][] at = new int[w * w][];
        for (int i = 0; i < w; i++) for (int j = 0; j < w; j++) {
            if (p.unit(i * 97L + l, j, 404) < .07 + .025 * (l - 3)) continue;
            int x = (i - n) * s + (int) (p.unit(i * 97L + l, j, 405) * 13) - 6 + l * 5, z = (j - n) * s + (int) (p.unit(i * 97L + l, j, 406) * 13) - 6 - l * 7;
            if (free(l, x, z, 4)) at[i * w + j] = new int[]{x, z, 0};
        }
        List<int[]> ways = new ArrayList<>();
        for (int i = 0; i < w; i++) for (int j = 0; j < w; j++) {
            int[] a = at[i * w + j];
            if (a == null) continue;
            for (int o = 0; o < 2; o++) {
                int q = o == 0 ? (i + 1) * w + j : i * w + j + 1;
                if (o == 0 ? i + 1 >= w : j + 1 >= w) continue;
                int[] b = at[q];
                int how = b == null ? 0 : bend(l, a[0], a[1], b[0], b[1]);
                if (how != 0) ways.add(new int[]{i * w + j, q, how, (int) (p.unit(i * 97L + l, j * 2L + o, 407) * (1 << 24))});
            }
        }
        ways.sort(java.util.Comparator.comparingInt((int[] e) -> e[3]).thenComparingInt(e -> e[0]).thenComparingInt(e -> e[1]));
        int[] up = new int[w * w];
        for (int i = 0; i < up.length; i++) up[i] = i;
        List<int[]> used = new ArrayList<>(), left = new ArrayList<>();
        for (int[] e : ways) { int a = root(up, e[0]), b = root(up, e[1]); if (a == b) { left.add(e); continue; } up[a] = b; used.add(e); }
        for (int[] e : left) if (p.unit(e[0], e[1] * 9L + l, 408) < LOOPS[l]) used.add(e);
        Map<Integer, Integer> size = new HashMap<>();
        for (int i = 0; i < up.length; i++) if (at[i] != null) size.merge(root(up, i), 1, Integer::sum);
        int best = size.entrySet().stream().max(Map.Entry.<Integer, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey())).orElseThrow().getKey();
        nodes[l] = new ArrayList<>();
        for (int i = 0; i < up.length; i++) if (at[i] != null && root(up, i) == best) nodes[l].add(at[i]);
        for (int[] e : used) {
            if (root(up, e[0]) != best) continue;
            int[] a = at[e[0]], b = at[e[1]];
            a[2]++;
            b[2]++;
            dig(l, a[0], a[1], b[0], b[1], e[2]);
        }
    }

    private static int root(int[] up, int i) { while (up[i] != i) i = up[i] = up[up[i]]; return i; }

    /** The nearest meeting point of a layer you can get to from here: {x, z, which way round}. */
    private int[] join(int l, int x, int z) {
        List<int[]> near = new ArrayList<>();
        for (int[] n : nodes[l]) if (Math.abs(n[0] - x) + Math.abs(n[1] - z) < 90) near.add(n);
        near.sort(java.util.Comparator.comparingInt((int[] n) -> Math.abs(n[0] - x) + Math.abs(n[1] - z)).thenComparingInt(n -> n[0]).thenComparingInt(n -> n[1]));
        for (int[] n : near) { int how = bend(l, x, z, n[0], n[1]); if (how != 0) return new int[]{n[0], n[1], how}; }
        return null;
    }

    private boolean stair(int l, int x, int z) {
        for (Stair s : stairs) if (Math.abs(s.layer - l) <= 1 && Math.max(Math.abs(s.x - x), Math.abs(s.z - z)) < 26) return false;
        int[] a = l >= 3 ? join(l, x, z) : null, b = l >= 2 ? join(l + 1, x, z) : null;
        if (l >= 3 && a == null || l >= 2 && b == null) return false;
        if (a != null) dig(l, x, z, a[0], a[1], a[2]);
        if (b != null) dig(l + 1, x, z, b[0], b[1], b[2]);
        stairs.add(new Stair(l, x, z));
        return true;
    }

    /** A stair beside one of the straight tunnels of the first two layers ({@code k} which, in hours), on whichever side there's room, and the way into it. */
    private void down(int l, double k, int r, int off) {
        int s = p.unit((long) (k * 2), r, 409) < .5 ? 1 : -1;
        for (int t = 0; t < 2; t++, s = -s) {
            double g = Math.toRadians(k * 30);
            int x = (int) Math.floor(r * Math.sin(g) + s * off * Math.cos(g)), z = (int) Math.floor(-r * Math.cos(g) + s * off * Math.sin(g));
            boolean ok = true;
            for (int[] q : deep.dug()) if (x > q[0] - 9 && x < q[3] + 9 && z > q[2] - 9 && z < q[5] + 9) ok = false;
            BlockPos b = deep.base();
            if (b != null && x > b.getX() - 38 && x < b.getX() + 62 && Math.abs(z - b.getZ()) < 26) ok = false;
            for (int q : TownWorks.HALLS) { BlockPos c = TownWorks.edge(TownPlan.hour(x, z), q, 1, TownWorks.HALL); if (Math.max(Math.abs(c.getX() - x), Math.abs(c.getZ() - z)) < 9) ok = false; }
            if (!ok || l == 2 && !free(3, x, z, 7) || !stair(l, x, z)) continue;
            // straight along the grid, back to the middle of the tunnel it is beside
            boolean alongX = Math.abs(Math.cos(g)) > Math.abs(Math.sin(g)) - 1e-6;
            double line = alongX ? -(z + .5) * Math.tan(g) : -(x + .5) / Math.tan(g);
            run(l, alongX, alongX ? z : x, alongX ? x : z, (int) Math.floor(line), 1);
            return;
        }
    }

    /** From the lowest layer onto the floor of a gear hall. */
    private void toHall(int k, int r) {
        BlockPos m = TownWorks.at(k, r, 0, 0);
        int x = m.getX(), z = m.getZ();
        List<int[]> near = new ArrayList<>(nodes[8]);
        near.sort(java.util.Comparator.comparingInt((int[] n) -> Math.abs(n[0] - x) + Math.abs(n[1] - z)).thenComparingInt(n -> n[0]));
        for (int i = 0; i < 60 && i < near.size(); i++) for (int how = 1; how <= 2; how++) {
            int[] n = near.get(i);
            int ex = how == 1 ? n[0] : x, ez = how == 1 ? z : n[1];                                        // where it bends, coming from the hall
            if (!out(x, z, x, z, ex, ez) || !out(x, z, ex, ez, n[0], n[1])) continue;
            dig(8, x, z, n[0], n[1], how);
            return;
        }
    }

    private boolean out(int cx, int cz, int x0, int z0, int x1, int z1) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        for (int i = 0; i <= n; i++) {
            int x = x0 + Integer.signum(x1 - x0) * i, z = z0 + Integer.signum(z1 - z0) * i;
            if (Math.hypot(x - cx, z - cz) >= 25 && !free(8, x, z, 2)) return false;
        }
        return true;
    }

    private void rooms(int l) {
        for (int[] n : nodes[l]) {
            double u = p.unit(n[0], n[1] * 9L + l, 410);
            if (u > (n[2] <= 1 ? .85 : .15)) continue;
            int hx = 4 + (int) (p.unit(n[0], n[1] * 9L + l, 411) * 4), hz = 4 + (int) (p.unit(n[0], n[1] * 9L + l, 412) * 4);
            int kind = kind(l, p.unit(n[0], n[1] * 9L + l, 413));
            int high = l >= 7 ? 5 + (int) (p.unit(n[0], n[1] * 9L + l, 414) * 5) : 4 + (int) (p.unit(n[0], n[1] * 9L + l, 414) * 2);
            if (kind == 7) { hx = Math.max(hx, 6); hz = Math.max(hz, 6); high = 9; }
            if (l >= 7 && !free(7, n[0], n[1], Math.max(hx, hz) + 4)) high = 4;
            if (kind == 7 && (high < 9 || l < 7)) { kind = 1; high = Math.min(high, 5); }                     // (one layer's roof is the next one's floor)
            if (l < 7) high = Math.min(high, 5);
            boolean ok = free(l, n[0], n[1], Math.min(5, Math.max(hx, hz) - 2) + (l < 5 ? 3 : 0));
            for (Stair s : stairs) if ((s.layer == l || s.layer == l - 1) && Math.abs(s.x - n[0]) < hx + 8 && Math.abs(s.z - n[1]) < hz + 8) ok = false;
            if (ok) rooms.add(new Room(l, n[0], n[1], hx, hz, high, kind));
        }
    }

    private static int kind(int l, double u) {
        int[] of = l == 3 ? new int[]{0, 1, 2, 2, 3, 4, 8} : l <= 5 ? new int[]{0, 1, 2, 5, 5, 3, 6, 8} : new int[]{0, 1, 5, 6, 6, 7, 7, 8};
        return of[(int) (u * of.length)];
    }

    // ------------------------------------------------------------------ into the chunks

    private static BlockState B(String n) { return TownCanvas.B(n); }
    private static BlockState on(String n, Direction f) { return B(n).setValue(BlockStateProperties.HORIZONTAL_FACING, f); }
    private static final Direction N = Direction.NORTH, E = Direction.EAST, S = Direction.SOUTH, W = Direction.WEST;

    /** Air for {@link TownWorks#draw}'s grid: {@code w} columns a side from (x0, z0), upward from {@code lo}. */
    boolean dig(byte[][] v, int w, int x0, int z0, int lo) {
        boolean any = false;
        for (Box b : boxes.getOrDefault(key(x0 + 2 >> 4, z0 + 2 >> 4), List.of()))
            for (int x = Math.max(b.x0, x0); x <= Math.min(b.x1, x0 + w - 1); x++) for (int z = Math.max(b.z0, z0); z <= Math.min(b.z1, z0 + w - 1); z++) {
                byte[] c = v[(x - x0) * w + z - z0];
                for (int y = b.y0; y <= b.y1; y++) if (c[y - lo] == 0 || c[y - lo] >= WAY && c[y - lo] < b.kind) { c[y - lo] = b.kind; any = true; }
            }
        return any;
    }

    /** The second layer's own ways: three rings and the half hours. */
    static boolean second(Col c) {
        if (c.f < 124 || c.f > 598) return false;
        for (int r : RINGS2) if (Math.abs(c.f - r) < 1.9) return true;
        return Math.abs(half(c)) < 1.9;
    }

    /** How far to the right of the nearest half hour's line. */
    private static double half(Col c) {
        double h = Math.floor(TownPlan.dial(c.x + .5, c.z + .5)) + .5, t = Math.toRadians(h * 30);
        return (c.x + .5) * Math.cos(t) + (c.z + .5) * Math.sin(t);
    }

    static int layer(int y) { for (int l = 1; l < 8; l++) if (y >= FEET[l] - 2) return l; return 8; }

    /** Smooth, 0 to 1: where one stuff gives way to the next. */
    private double blob(int x, int z, int s, int salt) {
        int i = Math.floorDiv(x, s), j = Math.floorDiv(z, s);
        double a = (double) Math.floorMod(x, s) / s, b = (double) Math.floorMod(z, s) / s;
        a = a * a * (3 - 2 * a);
        b = b * b * (3 - 2 * b);
        return (p.unit(i, j, salt) * (1 - a) + p.unit(i + 1, j, salt) * a) * (1 - b) + (p.unit(i, j + 1, salt) * (1 - a) + p.unit(i + 1, j + 1, salt) * a) * b;
    }

    BlockState floor(int x, int y, int z) {
        int l = layer(y + 1);
        double u = p.unit(x, z * 9L + l, 420), n = blob(x, z, 9, 421 + l);
        return B(switch (l) {
            case 1 -> u < .05 ? "duct_floor_wet" : u < .065 ? "duct_grate" : "duct_floor";
            case 2 -> n > .68 ? "duct_floor_wet" : u < .02 ? "duct_grate" : "duct_floor";
            case 3 -> n > .45 ? "duct_floor_wet" : u < .04 ? "duct_grate" : "duct_floor";
            case 4 -> n + u * .2 > .62 ? "duct_herring" : n < .3 ? "duct_floor_wet" : "duct_floor";
            case 5 -> n + u * .2 > .3 ? "duct_herring" : "duct_floor_wet";
            case 6 -> u < .03 ? "duct_grate" : "duct_herring";
            case 7 -> n > .72 ? "duct_brass_floor" : u < .04 ? "duct_grate" : "duct_herring";
            default -> n > .5 ? "duct_brass_floor" : u < .05 ? "duct_grate" : "duct_deep";
        });
    }

    BlockState wall(int x, int y, int z) {
        int l = layer(y), h = y - FEET[l], rib = Math.floorMod(x + z, 8);
        double u = p.unit(x * 7L + y, z, 203), n = blob(x, z, 11, 431 + l);
        if (h == 1 && Math.floorMod(x + z, 31) == 9 && p.unit(x, z, 432) < .6) return B("duct_level_" + l);
        return B(switch (l) {
            case 1, 2 -> h == 1 ? u < .05 ? "duct_crack" : "duct_band" : u < .06 ? "duct_crack" : u < (l == 1 ? .13 : .22) ? "duct_stain" : l == 2 && h == 0 && n > .6 ? "duct_wet" : "duct_concrete";
            case 3 -> u < .1 ? "duct_stain" : u < .18 ? "duct_crack" : u < .32 && h >= 2 ? "duct_lime" : n > .4 ? "duct_wet" : "duct_concrete";
            case 4 -> { double k = n + u * .3 - h * .07; yield k < .42 ? u < .2 ? "duct_crack" : "duct_wet" : k < .62 ? "duct_patch" : k < .82 ? "duct_patch_more" : "duct_brick"; }
            case 5 -> { double k = n + u * .3 - h * .05; yield k < .24 ? "duct_patch" : k < .4 ? "duct_patch_more" : u < .14 ? "duct_worn" : n > .66 ? "duct_damp" : "duct_brick"; }
            case 6 -> rib == 0 ? "duct_rib" : n > .62 ? "duct_damp" : u < .1 ? "duct_worn" : "duct_brick";
            case 7 -> rib == 0 ? "duct_rib" : n > .6 ? "duct_deep_damp" : u < .05 ? "duct_worn" : "duct_deep";
            default -> h == 0 && n > .35 ? "duct_brass" : Math.floorMod(x + z, 6) == 0 ? "duct_rib" : n > .7 ? "duct_deep_damp" : "duct_deep";
        });
    }

    BlockState ceiling(int x, int y, int z) {
        int l = layer(y - 1);
        double u = p.unit(x, z * 5L + l, 440);
        return B(switch (l) { case 1, 2 -> u < .08 ? "duct_crack" : "duct_concrete"; case 3 -> u < .3 ? "duct_lime" : "duct_wet"; case 4 -> u < .3 ? "duct_patch" : "duct_wet"; case 5 -> u < .3 ? "duct_patch_more" : "duct_brick"; case 6 -> "duct_brick"; default -> "duct_deep"; });
    }

    private static String vault(int l) { return l >= 7 ? "duct_deep_stairs" : "duct_brick_stairs"; }
    private static final int[] LAMPS = {0, 9, 11, 14, 16, 18, 19, 22, 25};
    private static final double[] DEAD = {0, .06, .12, .22, .28, .32, .3, .36, .4};

    static BlockState lamp(int l, boolean dead, Direction f) { return on((l >= 6 ? "duct_gas" : "duct_lamp") + (dead ? "_dead" : ""), f); }

    /** What is fixed to the walls, the pipes, the vaults, the stairs and the rooms: after the ground is dug. */
    void fit(TownCanvas d, byte[][] v, int w, int x0, int z0, int lo) {
        long key = key(x0 + 2 >> 4, z0 + 2 >> 4);
        // the second layer's lamps: along the half hours, and round the rings between them
        for (int k = 0; k < 12; k++) for (int i = 0, a = 128; a < 596; a += 9, i++) {
            double g = Math.toRadians(k * 30 + 15), s = i % 2 == 0 ? 1 : -1;
            BlockPos q = BlockPos.containing(a * Math.sin(g) + s * Math.cos(g), FEET[2] + 2, -a * Math.cos(g) + s * Math.sin(g));
            if (d.in(q.getX(), q.getZ())) { Direction f = Direction.getApproximateNearest(-s * Math.cos(g), 0, -s * Math.sin(g)); TownWorks.lampAt(d, q, f, lamp(2, p.unit(k, a, 444) < DEAD[2], f)); }
        }
        for (int r : RINGS2) for (int i = 0, n = r * 2 / 3; i < n; i++) {
            BlockPos q = BlockPos.containing(TownPlan.px(i * 12.0 / n, r), FEET[2] + 2, TownPlan.pz(i * 12.0 / n, r));
            if (!d.in(q.getX(), q.getZ())) continue;
            Direction f = Direction.getApproximateNearest(q.getX(), 0, q.getZ());
            if (i % 2 == 0) f = f.getOpposite();
            TownWorks.lampAt(d, q, f, lamp(2, p.unit(r, i, 445) < DEAD[2], f));
        }
        for (Run r : runsIn.getOrDefault(key, List.of())) pipes(d, v, w, x0, z0, lo, r);
        for (int i = 1; i < w - 1; i++) for (int j = 1; j < w - 1; j++) {
            int x = x0 + i, z = z0 + j, q = i * w + j;
            if (!d.in(x, z)) continue;
            for (int l = 2; l <= 8; l++) {
                if (v[q][FEET[l] + 2 - lo] != WAY + l) continue;
                int y = FEET[l] + 2;
                Direction to = null;
                int walls = 0;
                for (Direction o : Direction.Plane.HORIZONTAL) if (v[q + o.getStepX() * w + o.getStepZ()][y - lo] == 0) { walls++; to = o; }
                if (walls == 0) continue;
                int at = to.getAxis() == Direction.Axis.X ? z : x;
                double u = p.unit(x * 3L + l, z, 441);
                if (l >= 5 && d.get(x, y + 1, z).isAir()) d.put(x, y + 1, z, DreamCanvas.stairs(TownBlocks.get(vault(l)), to, true));
                boolean lit = l > 2 && Math.floorMod(at + l * 5, LAMPS[l]) == (to == N || to == W ? 0 : LAMPS[l] / 2);
                if (lit) { d.put(x, y, z, lamp(l, u < DEAD[l], to.getOpposite())); continue; }
                Direction f = to.getOpposite();
                if (u < .010) d.put(x, y - 1, z, on(l >= 6 ? "duct_valve_brass" : "duct_valve", f));
                else if (u < .018) d.put(x, y - 1, z, on("duct_gauge", f));
                else if (u < .024 && l < 6) d.put(x, y - 1, z, on("duct_box", f));
                else if (l >= 3 && u < .032) d.put(x, y - 1, z, on("duct_vent", f));
                else if (l >= 7 && u < .042) d.put(x, y - 1, z, on("duct_gear", f).setValue(Gear.SIZE, 0));
                else if (l <= 5 && u < .036 && d.get(x, y - 2, z).isAir()) d.put(x, y - 2, z, ClockBlocks.tunnel("crate").defaultBlockState());
                else if (u > .996 && d.get(x, y - 2, z).isAir()) d.put(x, y - 2, z, ClockBlocks.PAPER.defaultBlockState());
            }
        }
        for (Stair s : stairsIn.getOrDefault(key, List.of())) steps(d, s);
        for (Room r : roomsIn.getOrDefault(key, List.of())) furnish(d, r);
    }

    private void pipes(TownCanvas d, byte[][] v, int w, int x0, int z0, int lo, Run r) {
        double u = p.unit(r.id, r.at, 442);
        if (r.layer < 3 || u > .62) return;
        int side = p.unit(r.id, r.lo, 443) < .5 ? r.half : -r.half, y = FEET[r.layer] + 3, kind = WAY + r.layer;
        BlockState s = B(r.layer >= 6 ? u < .3 ? "duct_brass_pipe" : "duct_brass_pipes" : u < .3 ? "duct_pipe" : "duct_pipes").setValue(ClockBlocks.PipeBlock.AXIS, r.alongX ? Direction.Axis.X : Direction.Axis.Z);
        BlockState end = B(r.layer >= 6 ? "duct_brass" : "gate_steel");
        for (int i = r.lo; i <= r.hi; i++) {
            int x = r.alongX ? i : r.at + side, z = r.alongX ? r.at + side : i;
            if (x <= x0 || z <= z0 || x >= x0 + w - 1 || z >= z0 + w - 1 || !d.in(x, z)) continue;
            int q = (x - x0) * w + z - z0, o = r.alongX ? w : 1;
            if (v[q][y - lo] != kind) continue;
            BlockState was = d.get(x, y, z);
            boolean open = (i == r.lo || v[q - o][y - lo] != kind) && v[q - o][y - lo] != 0 || (i == r.hi || v[q + o][y - lo] != kind) && v[q + o][y - lo] != 0;      // it turns up into the roof rather than stop in the air
            if (was.isAir()) d.put(x, y, z, open ? end : s);
            else if (was.getBlock() instanceof ClockBlocks.PipeBlock && !was.is(end.getBlock()) && was.getValue(ClockBlocks.PipeBlock.AXIS) != s.getValue(ClockBlocks.PipeBlock.AXIS)) d.put(x, y, z, end);
        }
    }

    /** Round a square post, half a block at a time: sixteen halves to a turn. {@code n} is the column's place in the turn: a corner, three, a corner, three. */
    static int turn(int u, int v) {
        if (Math.max(Math.abs(u), Math.abs(v)) < 2) return -1;
        boolean w = u <= -2, e = u >= 2, n = v <= -2, s = v >= 2;
        if (n && w) return 0;
        if (n && e) return 4;
        if (s && e) return 8;
        if (s && w) return 12;
        return n ? u + 2 : e ? v + 6 : s ? 10 - u : 14 - v;
    }

    private void steps(TownCanvas d, Stair s) {
        int top = s.top(), bottom = s.bottom(), all = (top - bottom) * 2;
        String stuff = s.layer < 3 ? "duct_concrete" : s.layer < 6 ? "duct_brick" : "duct_deep";
        BlockState rail = B("railing");
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            int x = s.x + u, z = s.z + v;
            if (!d.in(x, z)) continue;
            int far = Math.max(Math.abs(u), Math.abs(v)), t = turn(u, v);
            if (far == 4) {                                                                             // a rail round the hole, but not where the stair starts
                if (Math.abs(u) == 4 && Math.abs(v) == 4) continue;
                Direction o = u == -4 ? E : u == 4 ? W : v == -4 ? S : N;
                if (!((u == -4 && v <= -2) || (v == -4 && u <= -1))) d.put(x, top, z, rail.setValue(BlockStateProperties.HORIZONTAL_FACING, o.getOpposite()));
                continue;
            }
            if (far < 2) { for (int y = bottom; y < top + 4; y++) d.put(x, y, z, far == 1 && Math.abs(u) + Math.abs(v) == 2 && s.layer >= 5 ? B("duct_brass") : wall(x, y, z)); continue; }
            for (int i = t; i <= all; i += 16) {
                int half = all - i;                                                                    // halves over the lower floor
                if (half <= 0) continue;
                int y = bottom + half / 2;
                if (half % 2 == 0) d.put(x, y - 1, z, B(stuff)); else d.put(x, y, z, TownCanvas.slab(stuff, false));
            }
            if (t == 0 && v == -2) d.put(x, top, z, rail.setValue(BlockStateProperties.HORIZONTAL_FACING, N));
        }
        for (Direction o : Direction.Plane.HORIZONTAL) for (int y : new int[]{top + 2, bottom + 2}) {
            int x = s.x + o.getStepX() * 5 + o.getStepZ() * 4, z = s.z + o.getStepZ() * 5 + o.getStepX() * 4, l = y == top + 2 ? s.layer : s.layer + 1;
            if (d.in(x, z) && !open(l, x + o.getStepX(), z + o.getStepZ()) && d.get(x, y, z).isAir()) d.put(x, y, z, lamp(l, false, o.getOpposite()));
        }
    }

    /** Whether a tunnel or a stair's room is there. */
    boolean open(int l, int x, int z) {
        Col c = new Col(x, z);
        if (l == 1 && (Math.abs(c.b) < 2.5 || Math.min(Math.abs(c.f - 150), Math.min(Math.abs(c.f - 338), Math.abs(c.f - 526))) < 2.5) || l == 2 && second(c)) return true;
        for (Run r : runsIn.getOrDefault(key(x >> 4, z >> 4), List.of())) if (r.layer == l && (r.alongX ? x >= r.lo && x <= r.hi && Math.abs(z - r.at) <= r.half : z >= r.lo && z <= r.hi && Math.abs(x - r.at) <= r.half)) return true;
        for (Room r : roomsIn.getOrDefault(key(x >> 4, z >> 4), List.of())) if (r.layer == l && Math.abs(x - r.x) <= r.hx && Math.abs(z - r.z) <= r.hz) return true;
        return false;
    }

    private boolean ways(int l, int x, int z) {
        for (Run r : runsIn.getOrDefault(key(x >> 4, z >> 4), List.of())) if (r.layer == l && (r.alongX ? x >= r.lo - 1 && x <= r.hi + 1 && Math.abs(z - r.at) <= r.half + 1 : z >= r.lo - 1 && z <= r.hi + 1 && Math.abs(x - r.at) <= r.half + 1)) return true;
        return false;
    }

    /** Something against a wall or in a corner, if it isn't in anybody's way. */
    private void set(TownCanvas d, Room r, int x, int dy, int z, BlockState s) { if (d.in(x, z) && !ways(r.layer, x, z) && d.get(x, FEET[r.layer] + dy, z).isAir()) d.put(x, FEET[r.layer] + dy, z, s); }

    private void furnish(TownCanvas d, Room r) {
        int x0 = r.x - r.hx, x1 = r.x + r.hx, z0 = r.z - r.hz, z1 = r.z + r.hz, y = FEET[r.layer];
        boolean deep = r.layer >= 6;
        BlockState crate = ClockBlocks.tunnel("crate").defaultBlockState(), metal = B(deep ? "duct_brass" : "gate_steel");
        // a lamp or two, high up
        for (int i = 0; i < 4; i++) {
            Direction o = Direction.from2DDataValue(i);
            int x = o == E ? x1 : o == W ? x0 : r.x + (i % 2 == 0 ? 3 : -3), z = o == S ? z1 : o == N ? z0 : r.z + (i % 2 == 0 ? -3 : 3);
            if (p.unit(r.x + i, r.z, 450) < .75 && !open(r.layer, x + o.getStepX(), z + o.getStepZ())) set(d, r, x, 2, z, lamp(r.layer, p.unit(r.x + i, r.z, 451) < DEAD[r.layer], o.getOpposite()));
        }
        // corners
        int sx = p.unit(r.x, r.z, 452) < .5 ? 1 : -1, sz = p.unit(r.x, r.z, 453) < .5 ? 1 : -1;
        switch (r.kind) {
            case 0 -> {                                                                                 // a boiler in one corner, warm yet
                int cx = r.x + sx * (r.hx - 2), cz = r.z + sz * (r.hz - 2);
                for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) for (int k = 0; k < 3; k++) set(d, r, cx + u, k, cz + v, k == 1 && Math.abs(u) + Math.abs(v) == 1 ? B(deep ? "duct_brass" : "gate_coil") : u * v != 0 && k == 1 ? B("iron") : metal);
                for (int k = 3; k < r.high; k++) set(d, r, cx, k, cz, metal);
                set(d, r, cx - sx * 2, 1, cz, on("duct_gauge", sx > 0 ? W : E));
                set(d, r, cx, 1, cz - sz * 2, on("duct_vent", sz > 0 ? N : S));
                set(d, r, r.x - sx * r.hx, 0, r.z + sz * r.hz, crate);
            }
            case 1 -> {                                                                                 // valves, all along two walls
                for (int x = x0; x <= x1; x++) for (int s : new int[]{-1, 1}) {
                    int z = s > 0 ? z1 : z0;
                    if (open(r.layer, x, z + s) || Math.floorMod(x, 2) == 1) continue;
                    double u = p.unit(x, z, 454);
                    set(d, r, x, 1, z, on(u < .6 ? deep ? "duct_valve_brass" : "duct_valve" : u < .85 ? "duct_gauge" : "duct_vent", s > 0 ? N : S));
                }
                for (int x = x0; x <= x1; x++) for (int s : new int[]{-1, 1}) if (r.high <= 5) set(d, r, x, r.high - 1, r.z + s * r.hz, B(deep ? "duct_brass_pipes" : "duct_pipes").setValue(ClockBlocks.PipeBlock.AXIS, Direction.Axis.X));
            }
            case 2 -> { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if ((x - x0) % 3 < 1 && (z - z0) % 4 < 3) for (int k = 0; k < 1 + (int) (p.unit(x, z, 455) * 3); k++) if (p.unit(x, z, 456) < .7) set(d, r, x, k, z, crate); }
            case 3 -> {
                set(d, r, r.x + sx * (r.hx - 1), 0, r.z + sz * (r.hz - 1), any("dream_desk", sx > 0 ? W : E));
                set(d, r, r.x + sx * (r.hx - 2), 0, r.z + sz * (r.hz - 1), any("dream_chair", sx > 0 ? E : W));
                for (int i = 0; i < 4; i++) set(d, r, r.x - sx * r.hx, 0, r.z + sz * (r.hz - i), any("of_locker", sx > 0 ? E : W));
                set(d, r, r.x + sx * r.hx, 2, r.z + sz * (r.hz - 1), on("clock", sx > 0 ? W : E));
                set(d, r, r.x + sx * (r.hx - 1), 0, r.z + sz * (r.hz - 2), ClockBlocks.PAPER.defaultBlockState());
            }
            case 4 -> {
                for (int i = 0; i < r.hx; i++) set(d, r, r.x + sx * (r.hx - i), 0, r.z + sz * r.hz, any("fisher_mill_workbench", sz > 0 ? N : S));
                for (int i = 0; i < r.hx; i += 2) set(d, r, r.x + sx * (r.hx - i), 2, r.z + sz * r.hz, on("wall_gear", sz > 0 ? N : S));
                set(d, r, r.x - sx * r.hx, 0, r.z - sz * r.hz, TownWorks.CRATE.defaultBlockState());
            }
            case 5 -> {                                                                                 // black water, and a way round it
                for (int x = x0 + 2; x <= x1 - 2; x++) for (int z = z0 + 2; z <= z1 - 2; z++) if (d.in(x, z)) {
                    d.put(x, y - 1, z, Blocks.WATER.defaultBlockState());
                    d.put(x, y - 2, z, B("duct_deep_damp"));
                }
                if (r.hx >= 5 && r.hz >= 5) for (int u : new int[]{-1, 1}) for (int v : new int[]{-1, 1}) for (int k = -1; k < r.high; k++) {
                    int x = r.x + u * (r.hx - 3), z = r.z + v * (r.hz - 3);
                    if (d.in(x, z)) d.put(x, y + k, z, B(deep ? "duct_deep" : "duct_brick"));
                }
            }
            case 6 -> {                                                                                 // clocks, all of them stopped, facing in
                for (int x = x0; x <= x1; x++) for (int s : new int[]{-1, 1}) if (Math.floorMod(x, 2) == 0 && !open(r.layer, x, r.z + s * (r.hz + 1))) for (int k = 1; k < 3; k++) if (p.unit(x, r.z * 3L + k + s, 457) < .75) set(d, r, x, k, r.z + s * r.hz, on("clock", s > 0 ? N : S));
                for (int z = z0 + 1; z < z1; z++) for (int s : new int[]{-1, 1}) if (Math.floorMod(z, 2) == 0 && !open(r.layer, r.x + s * (r.hx + 1), z)) for (int k = 1; k < 3; k++) if (p.unit(z, r.x * 3L + k + s, 458) < .75) set(d, r, r.x + s * r.hx, k, z, on("clock", s > 0 ? W : E));
                set(d, r, r.x + sx * (r.hx - 2), 0, r.z + sz * (r.hz - 2), any("dream_chair", sz > 0 ? N : S));
            }
            case 7 -> {                                                                                 // great wheels on the walls, going round for something further down
                for (int i = 0; i < 4; i++) {
                    Direction o = Direction.from2DDataValue(i);
                    boolean ax = o.getAxis() == Direction.Axis.X;
                    int along = ax ? r.hz : r.hx, size = i == 0 || along >= 7 && i == 2 ? 3 : 2;
                    int c = (int) (p.unit(r.x + i, r.z, 459) * 3) - 1;
                    int x = ax ? r.x + o.getStepX() * r.hx : r.x + c, z = ax ? r.z + c : r.z + o.getStepZ() * r.hz;
                    if (!open(r.layer, x + o.getStepX(), z + o.getStepZ())) { if (d.in(x, z) && d.get(x, y + 4, z).isAir()) d.put(x, y + 4, z, on("duct_gear", o.getOpposite()).setValue(Gear.SIZE, size)); }
                }
                for (int u : new int[]{-1, 1}) for (int v : new int[]{-1, 1}) for (int k = 0; k < r.high; k++) set(d, r, r.x + u * (r.hx - 2), k, r.z + v * (r.hz - 2), B(k == 0 || k == r.high - 1 ? "duct_brass" : "iron"));
            }
            default -> {                                                                                // somebody has been and gone
                if (p.unit(r.x, r.z, 460) < .5) set(d, r, r.x + sx * (r.hx - 1), 0, r.z + sz * (r.hz - 1), ClockBlocks.PAPER.defaultBlockState());
                if (p.unit(r.x, r.z, 461) < .3) set(d, r, r.x - sx * r.hx, 0, r.z + sz * (r.hz - 1), any("dream_chair", sx > 0 ? W : E));
            }
        }
    }

    private static BlockState any(String n, Direction f) {
        BlockState s = TownBlocks.any(n).defaultBlockState();
        return s.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? s.setValue(BlockStateProperties.HORIZONTAL_FACING, f) : s;
    }

    /** Everywhere on the lower layers there's a reason to go, for {@link TownCheck}. */
    void places(Map<String, BlockPos> m) {
        for (Stair s : stairs) {
            m.put("stair " + s.layer + " top " + s.x + "/" + s.z, new BlockPos(s.x + 5, s.top(), s.z + 5));
            m.put("stair " + s.layer + " foot " + s.x + "/" + s.z, new BlockPos(s.x + 5, s.bottom(), s.z - 5));
        }
        for (Room r : rooms) m.put("deep room " + r.layer + " kind " + r.kind + " " + r.x + "/" + r.z, new BlockPos(r.x, FEET[r.layer] - (r.kind == 5 ? 1 : 0), r.z));          // (you stand on a cistern's bed)
        for (int l = 3; l <= 8; l++) for (int[] n : nodes[l]) {
            boolean wet = false, hole = false;                                                  // (a stair may go down just where ways meet)
            for (Room r : roomsIn.getOrDefault(key(n[0] >> 4, n[1] >> 4), List.of())) wet |= r.layer == l && r.kind == 5 && Math.abs(r.x - n[0]) <= r.hx && Math.abs(r.z - n[1]) <= r.hz;
            for (Stair s : stairsIn.getOrDefault(key(n[0] >> 4, n[1] >> 4), List.of())) hole |= (s.layer == l || s.layer == l - 1) && Math.abs(s.x - n[0]) < 5 && Math.abs(s.z - n[1]) < 5;
            if (!hole) m.put("tunnel " + l + " " + n[0] + "/" + n[1], new BlockPos(n[0], FEET[l] - (wet ? 1 : 0), n[1]));
        }
        for (int k = 0; k < 12; k++) for (int r : DOWN2) m.put("second " + k + " " + r, BlockPos.containing(TownPlan.px(k + .5, r), FEET[2], TownPlan.pz(k + .5, r)));
        for (int l = 1; l < 8; l++) { int n = 0; for (Stair s : stairs) if (s.layer == l) n++; if (n < 6) m.put("NO stairs from layer " + l + " (" + n + ")", BlockPos.ZERO); }
    }

    /** The nearest stair down from a layer to a place. */
    static BlockPos nearest(TownPlan p, int l, BlockPos to) {
        return of(p).stairs.stream().filter(s -> s.layer == l).map(s -> new BlockPos(s.x - 5, s.top(), s.z - 5)).min(java.util.Comparator.comparingDouble(q -> q.distSqr(to.atY(q.getY())))).orElse(null);
    }

    /** For a look at it: a room of this kind on this layer, or null. */
    static BlockPos room(TownPlan p, int layer, int kind) { for (Room r : of(p).rooms) if (r.layer == layer && r.kind == kind) return new BlockPos(r.x, FEET[layer], r.z); return null; }

    // ------------------------------------------------------------------ what it does

    /** Steam that lets go now and then: a second or two of it, and it's hot. */
    static class Vent extends DecorBlock.Ghost {
        Vent(Properties p) { super(p, 2, 3, 13, 14, 16, 16); }

        static boolean blowing(long time, BlockPos p) { return Math.floorMod(time + p.hashCode() * 31L, 190) < 38; }

        @Override
        public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            Direction f = s.getValue(FACING);
            boolean on = blowing(l.getGameTime(), p);
            double x = p.getX() + .5 - f.getStepX() * .3, y = p.getY() + .45, z = p.getZ() + .5 - f.getStepZ() * .3;
            for (int i = 0; i < (on ? 7 : r.nextInt(6) == 0 ? 1 : 0); i++) l.addParticle(on ? ParticleTypes.CLOUD : ParticleTypes.WHITE_SMOKE, x + (r.nextDouble() - .5) * .5 * Math.abs(f.getStepZ()), y + r.nextDouble() * .2, z + (r.nextDouble() - .5) * .5 * Math.abs(f.getStepX()),
                    f.getStepX() * (on ? .16 + r.nextDouble() * .1 : .01), .02, f.getStepZ() * (on ? .16 + r.nextDouble() * .1 : .01));
            if (on && r.nextInt(3) == 0) l.playLocalSound(p.getX() + .5, y, p.getZ() + .5, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .22f, .7f + r.nextFloat() * .3f, false);
        }
    }

    /** The end of an axle: the client puts a wheel on it, as big as {@link #SIZE} says, and turns it by the town's time. */
    public static class Gear extends DecorBlock.Ghost implements net.minecraft.world.level.block.EntityBlock {
        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new ClockBlocks.Drawn(p, s); }
        public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 3);
        Gear(Properties p) { super(p, 4, 4, 9, 12, 12, 16); registerDefaultState(defaultBlockState().setValue(SIZE, 1)); }
        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, SIZE); }
    }

    private static final Map<java.util.UUID, Long> burnt = new HashMap<>();

    static void stop() { burnt.clear(); }

    static void tick(ServerLevel L, ServerPlayer q) {
        long now = L.getGameTime();
        if (now % 5 == 0 && !q.isCreative() && now - burnt.getOrDefault(q.getUUID(), -99L) > 30) for (BlockPos b : BlockPos.betweenClosed(q.blockPosition().offset(-1, 0, -1), q.blockPosition().offset(1, 1, 1))) {
            BlockState s = L.getBlockState(b);
            if (!(s.getBlock() instanceof Vent) || !Vent.blowing(now, b)) continue;
            burnt.put(q.getUUID(), now);
            q.hurtServer(L, L.damageSources().hotFloor(), ClockConfig.get().steamDamage);
            break;
        }
        int l = layer(q.blockPosition().getY());
        if (l < 4 || now % 20 != 9 || L.getRandom().nextInt(l < 6 ? 14 : 11) != 0) return;                       // something, somewhere further in
        double a = L.getRandom().nextDouble() * Math.PI * 2, r = 9 + L.getRandom().nextDouble() * 9;
        BlockPos at = BlockPos.containing(q.getX() + Math.cos(a) * r, q.getY(), q.getZ() + Math.sin(a) * r);
        int k = L.getRandom().nextInt(l < 6 ? 4 : 6);
        float pitch = .5f + L.getRandom().nextFloat() * .3f;
        switch (k) {
            case 0, 1 -> L.playSound(null, at, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.AMBIENT, 1.4f, .8f + L.getRandom().nextFloat() * .4f);
            case 2 -> L.playSound(null, at, SoundEvents.COPPER_HIT, SoundSource.AMBIENT, .9f, pitch);
            case 3 -> L.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.AMBIENT, .35f, pitch);
            case 4 -> L.playSound(null, at, ClockMen.TICK, SoundSource.AMBIENT, .8f, pitch);
            default -> L.playSound(null, at, ClockAudio.GEARS, SoundSource.AMBIENT, .5f, pitch + .2f);
        }
    }
}
