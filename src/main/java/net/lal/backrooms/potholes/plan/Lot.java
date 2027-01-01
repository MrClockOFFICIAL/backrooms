package net.lal.backrooms.potholes.plan;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Potholes, worked out from the world's seed alone: one endless lot, and what's under it. Any chunk can be asked for by itself, in any
 * order, and joins its neighbours exactly. Nothing here knows about Minecraft, so it can be checked outside the game.
 *
 * <p>From the top: the roof, fifty blocks of dark, the road ({@link #ROAD}) with its holes; the storm drains and caves ({@link #DRAIN}), one
 * joined network of nodes 64 apart; the older road ({@link #OLD}); and the feet of the obelisks, lower than anything.
 */
public final class Lot {
    public static final int H = 256, ROAD = 136, ROOF = 187, DRAIN = 96, OLD = 64, FOOT = 8;
    public static final int AREA = 256, NODE = 64, ROW = 512;
    static final int HOLE = 14, PILLAR = 20, POST = 23;
    /** How high the street lamps' heads are over the road. */
    public static final int TALL = 7;
    /** Every this many 1,024-block squares each way there's a place to arrive. */
    static final int APART = 4;
    /** One chunk in this many has the concrete stair-shaft that goes down out of here. */
    static final int SHAFTS = 900;
    /** Blocks the giant sinkholes' ledge drops in one turn, and how much narrower each turn is. */
    static final double TURN = 12, STEP = .075;

    public enum Kind { OPEN, WORKS, FLOOD, FIELD }
    /** A place where drains and caves meet. */
    public record Node(int x, int z, Up up) {}
    /** How a node is joined to the road: not at all, by a ladder to a cover, or by a hole that broke through. */
    public enum Up { NONE, LADDER, HOLE }
    public record Edge(Node a, Node b, boolean cave, boolean bend, long h) {}
    public record Sink(int x, int z, int r, long h) {}
    public record Hole(int x, int z, double r, int depth, double steep, int water, long h) {}
    public record Obelisk(int x0, int z0, int w, int d, int h, boolean hollow, int door, Shape shape) {
        /** How far each side has come in, {west, east, north, south}, at a height over the road; null: nothing of it is that high. */
        int[] in(int y) {
            if (y <= 0) return new int[4];
            int thin = Math.min(w, d), half = (thin - 1) / 2, cap = (thin + 1) / 2;
            if (y > h) return null;
            int top = Math.min(half, Math.max(0, y - (h - cap)));
            return switch (shape) {
                case PLAIN -> new int[]{top, top, top, top};
                case TAPER -> { int k = Math.max(top, y * half / h); yield new int[]{k, k, k, k}; }
                case STEPPED -> { int k = Math.min(half, Math.max(top, y * 20 > h * 15 ? 2 : y * 20 > h * 8 ? 1 : 0)); yield new int[]{k, k, k, k}; }
                case LEANING -> { int lean = Math.min(3, w / 2), k = y * lean / h; yield new int[]{k, lean - k, 0, 0}; }
                case BROKEN, SPLIT -> new int[4];
            };
        }
    }
    /** Some come to a point, some narrow all the way up, some are stepped, some lean, some have lost their tops, and some have a gap down the middle. */
    public enum Shape { PLAIN, TAPER, STEPPED, LEANING, BROKEN, SPLIT }

    /** Somewhere the ground is kept whole: a place to arrive (with its manhole), one of the rare manholes, or a stair-shaft. */
    public record Spot(int x, int z, int r, What what) {}
    public enum What { ARRIVE, MANHOLE, SHAFT }
    /** A street lamp: which way it leans out (0 north, 1 east, 2 south, 3 west), and whether it died long ago. */
    public record Lamp(int x, int z, int dir, boolean dead) {
        /** Where it lights the air: {x, z, level}, two over the road; a wide pool of it. */
        public int[][] pool() { return new int[][]{{gx(), gz(), 14}, {gx() + 6, gz(), 13}, {gx() - 6, gz(), 13}, {gx(), gz() + 6, 13}, {gx(), gz() - 6, 13}}; }
        public int gx() { return x + (dir == 1 ? 1 : dir == 3 ? -1 : 0); }
        public int gz() { return z + (dir == 2 ? 1 : dir == 0 ? -1 : 0); }
    }

    /** Something that stands (or fell) somewhere. {@code dir}: the way its front points. */
    public record Thing(int x, int y, int z, What2 what, int dir, int pose) {}
    /** The kinds of thing: how wide, high and long. A wreck's {@code pose}: 0 on its wheels, 1 on its roof, 2 standing on its nose; a post's: whether it's still lit. */
    public enum What2 {
        DIGGER(3, 3, 7), ROLLER(2, 3, 4), LIGHT_TOWER(1, 4, 1), SKIP(2, 2, 3), PIPES(2, 2, 3), DRUM(1, 2, 2), TOILET(1, 2, 1), CONE(1, 1, 1), CONE_DOWN(1, 1, 1), BARRIER(1, 1, 1), FENCE(1, 2, 1),
        SIGN_DIG(1, 2, 1), SIGN_WAY(1, 2, 1), ROAD_SIGN(1, 3, 1), WRECK(2, 1, 4), POST(1, 1, 8);

        public final int w, h, l;
        What2(int w, int h, int l) { this.w = w; this.h = h; this.l = l; }
    }
    /** The roadworks of an area: its middle, and whether they run along z instead of x. */
    public record Site(int x, int z, boolean turned) {}
    static final int SITE_U = 32, SITE_V = 20;

    public final long seed;
    private final Map<Long, java.util.Optional<Site>> sites = new ConcurrentHashMap<>();
    private final Map<Long, List<Thing>> siteThings = new ConcurrentHashMap<>(), sinkThings = new ConcurrentHashMap<>();
    private final Map<Long, List<Spot>> spots = new ConcurrentHashMap<>();
    private final Map<Long, java.util.Optional<Lamp>> lamps = new ConcurrentHashMap<>();
    private final Map<Long, List<Edge>> edges = new ConcurrentHashMap<>();
    private final Map<Long, List<Hole>> holes = new ConcurrentHashMap<>();

    public Lot(long seed) { this.seed = seed; }

    // ---------------------------------------------------------------- numbers out of places

    static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public long hash(int x, int z, int salt) { return mix(mix(seed + salt * 0x632BE59BD9B4E019L) ^ mix(x * 0x9E3779B97F4A7C15L + z * 0xC2B2AE3D27D4EB4FL)); }
    static double unit(long h) { return (h >>> 11) / (double) (1L << 53); }
    double unit(int x, int z, int salt) { return unit(hash(x, z, salt)); }
    static int in(long h, int lo, int hi) { return lo + (int) Long.remainderUnsigned(h, hi - lo + 1); }
    private static long key(int a, int b) { return (long) a << 32 | b & 0xffffffffL; }
    static int div(int a, int b) { return Math.floorDiv(a, b); }

    double noise(int x, int z, int scale, int salt) {
        double fx = x / (double) scale, fz = z / (double) scale;
        int i = (int) Math.floor(fx), j = (int) Math.floor(fz);
        double u = fx - i, v = fz - j;
        u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v);
        return (unit(i, j, salt) * (1 - u) + unit(i + 1, j, salt) * u) * (1 - v) + (unit(i, j + 1, salt) * (1 - u) + unit(i + 1, j + 1, salt) * u) * v;
    }

    // ---------------------------------------------------------------- areas

    private Kind raw(int ax, int az) {
        double u = unit(ax, az, 1);
        return u < .36 ? Kind.OPEN : u < .58 ? Kind.WORKS : u < .79 ? Kind.FLOOD : Kind.FIELD;
    }

    /** What an area is: about half are the open lot, and no two of the others alike lie side by side. */
    public Kind kind(int ax, int az) {
        Kind k = raw(ax, az);
        return k != Kind.OPEN && (raw(ax - 1, az) == k || raw(ax, az - 1) == k) ? Kind.OPEN : k;
    }

    /** Whether the road is under water here: well inside its area, with a ragged shore. */
    public boolean flooded(int x, int z) {
        int ax = div(x, AREA), az = div(z, AREA);
        if (kind(ax, az) != Kind.FLOOD) return false;
        int a = x - ax * AREA, b = z - az * AREA, in = Math.min(Math.min(a, AREA - 1 - a), Math.min(b, AREA - 1 - b));
        if (in < 14 + 22 * noise(x, z, 24, 2)) return false;
        Node n = node(div(x, NODE), div(z, NODE));                                            // (covers stand on dry islands)
        return n == null || n.up != Up.LADDER || Math.max(Math.abs(x - n.x), Math.abs(z - n.z)) > 3;
    }

    private boolean floodedAll(int x, int z, int r) {
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) if (a * a + b * b <= r * r && !flooded(x + a, z + b)) return false;
        return true;
    }

    /** The older road's middle, in row {@code row} of them. */
    public int oldRoad(int row, int x) { return row * ROW + 128 + (int) Math.round(40 * (2 * noise(x, row, 160, 3) - 1)); }

    /** The giant sinkhole of an area, or null: about one area in eight, always over the older road. */
    public Sink sink(int ax, int az) {
        if ((az & 1) != 0 || kind(ax, az) == Kind.FLOOD) return null;
        long h = hash(ax, az, 4);
        if (unit(h) >= .3) return null;
        int x = ax * AREA + 128 + in(hash(ax, az, 5), -20, 20);
        return new Sink(x, oldRoad(az / 2, x), in(hash(ax, az, 6), 30, 50), h);
    }

    static double turn(double dx, double dz) { double t = Math.atan2(dz, dx) / (2 * Math.PI); return t < 0 ? t + 1 : t; }

    /** How far out a sinkhole goes at a height, on a side: a ledge winds down it all the way, twelve blocks a turn. */
    static double reach(Sink s, double t, int y) {
        double a = t * 2 * Math.PI, w = 1 + .06 * Math.sin(2 * a + (s.h & 7)) + .04 * Math.sin(5 * a + (s.h >> 3 & 7));
        double k = Math.floor((ROAD - y) / TURN - t) + t + 1;
        return s.r * w * (1 - STEP * Math.max(0, k));
    }

    // ---------------------------------------------------------------- the network below

    /** The meeting place of a 64-block square, or null where a giant sinkhole has taken it. */
    public Node node(int i, int j) {
        int ax = div(i, 4), az = div(j, 4), a = i - ax * 4, b = j - az * 4;
        boolean sunk = sink(ax, az) != null;
        if (sunk && a % 3 != 0 && b % 3 != 0) return null;
        int jit = sunk ? 4 : 13;
        long h = hash(i, j, 7);
        int x = i * NODE + 32 + in(h, -jit, jit), z = j * NODE + 32 + in(hash(i, j, 8), -jit, jit);
        double u = unit(i, j, 9);
        // one certain way up in every area, at one of the corners (those are always there)
        int sure = (int) (hash(ax, az, 10) & 3);
        Up up = a == (sure & 1) * 3 && b == (sure >> 1) * 3 || u < .3 ? Up.LADDER : u < .5 && !sunk && kind(ax, az) != Kind.FLOOD ? Up.HOLE : Up.NONE;
        return new Node(x, z, up);
    }

    /** The passages of an area: a tree that takes in all its nodes, a few more, and those to the next area east and south. */
    public List<Edge> edges(int ax, int az) {
        return edges.computeIfAbsent(key(ax, az), k -> {
            List<Edge> out = new ArrayList<>();
            boolean sunk = sink(ax, az) != null;
            boolean[] in = new boolean[16];
            in[0] = true;                                                                    // (a corner)
            for (int n = 1; ; n++) {
                long best = Long.MAX_VALUE; int from = -1, to = -1;
                for (int p = 0; p < 16; p++) for (int d = 0; d < 4 && in[p]; d++) {
                    int q = step(p, d);
                    if (q < 0 || in[q] || at(ax, az, q) == null) continue;
                    long w = weight(ax, az, p, q);
                    if (w < best) { best = w; from = p; to = q; }
                }
                if (from < 0) break;
                in[to] = true;
                out.add(edge(at(ax, az, from), at(ax, az, to), best, sunk));
            }
            for (int p = 0; p < 16; p++) for (int d = 1; d <= 2; d++) {                       // loops
                int q = step(p, d);
                Node a = at(ax, az, p), b = q < 0 ? null : at(ax, az, q);
                if (a == null || b == null) continue;
                long w = weight(ax, az, p, q);
                if ((w >> 40 & 3) != 0 || out.stream().anyMatch(e -> e.a.equals(a) && e.b.equals(b) || e.a.equals(b) && e.b.equals(a))) continue;
                out.add(edge(a, b, w, sunk));
            }
            for (int side = 0; side < 2; side++) {                                           // into the next areas
                long w = hash(ax * 2 + side, az, 11);
                boolean s = sunk || sink(ax + 1 - side, az + side) != null;
                int one = (int) (w & 3), two = (int) (w >> 2 & 3);
                for (int g = 0; g < 4; g++) {
                    if (g != one && g != two) continue;
                    Node a = side == 0 ? node(ax * 4 + 3, az * 4 + g) : node(ax * 4 + g, az * 4 + 3), b = side == 0 ? node(ax * 4 + 4, az * 4 + g) : node(ax * 4 + g, az * 4 + 4);
                    out.add(edge(a, b, mix(w + g), s));
                }
            }
            return List.copyOf(out);
        });
    }

    private Node at(int ax, int az, int p) { return node(ax * 4 + (p & 3), az * 4 + (p >> 2)); }
    private static int step(int p, int d) {
        int a = (p & 3) + (d == 1 ? 1 : d == 3 ? -1 : 0), b = (p >> 2) + (d == 2 ? 1 : d == 0 ? -1 : 0);
        return a < 0 || b < 0 || a > 3 || b > 3 ? -1 : b * 4 + a;
    }
    private long weight(int ax, int az, int p, int q) { return hash(ax * 16 + Math.min(p, q), az * 16 + Math.max(p, q), 12) >>> 1; }
    /** Beside a giant sinkhole there are only drains: a cave might run into it. */
    private static Edge edge(Node a, Node b, long h, boolean sunk) { return new Edge(a, b, !sunk && (h >> 20 & 7) < 3, (h >> 30 & 1) != 0, h); }

    private List<Edge> near(int x0, int z0, int x1, int z1) {
        List<Edge> out = new ArrayList<>();
        for (int ax = div(x0, AREA) - 1; ax <= div(x1, AREA); ax++) for (int az = div(z0, AREA) - 1; az <= div(z1, AREA); az++)
            for (Edge e : edges(ax, az))
                if (Math.max(e.a.x, e.b.x) + 9 >= x0 && Math.min(e.a.x, e.b.x) - 9 <= x1 && Math.max(e.a.z, e.b.z) + 9 >= z0 && Math.min(e.a.z, e.b.z) - 9 <= z1) out.add(e);
        return out;
    }

    /** Down from the drains to the older road, where there's no giant sinkhole to do it: {ladder x, ladder z, the road's middle}, or null. */
    public int[] link(int ax, int az) {
        if ((az & 1) != 0 || sink(ax, az) != null) return null;
        Node n = node(ax * 4 + 1 + (int) (hash(ax, az, 13) & 1), az * 4 + 1);
        return new int[]{n.x + 3, n.z + 3, oldRoad(az / 2, n.x + 3)};
    }

    // ---------------------------------------------------------------- what stands on the road, and the holes in it

    /** Whether something to do with what's below comes up here, so nothing else may stand or be dug within {@code m}. */
    boolean taken(int x0, int z0, int x1, int z1, int m) {
        for (int i = div(x0 - m - 8, 1024); i <= div(x1 + m + 8, 1024); i++) for (int j = div(z0 - m - 8, 1024); j <= div(z1 + m + 8, 1024); j++)
            for (Spot s : spots(i, j)) if (s.x + s.r + m >= x0 && s.x - s.r - m <= x1 && s.z + s.r + m >= z0 && s.z - s.r - m <= z1) return true;
        for (int ax = div(x0 - m, AREA); ax <= div(x1 + m, AREA); ax++) for (int az = div(z0 - m, AREA); az <= div(z1 + m, AREA); az++) {
            Site s = site(ax, az);
            int a = s == null ? 0 : s.turned ? SITE_V : SITE_U, b = s == null ? 0 : s.turned ? SITE_U : SITE_V;
            if (s != null && s.x + a + m >= x0 && s.x - a - m <= x1 && s.z + b + m >= z0 && s.z - b - m <= z1) return true;
        }
        return below(x0, z0, x1, z1, m);
    }

    private boolean below(int x0, int z0, int x1, int z1, int m) {
        for (int i = div(x0 - m - 12, NODE); i <= div(x1 + m + 12, NODE); i++) for (int j = div(z0 - m - 12, NODE); j <= div(z1 + m + 12, NODE); j++) {
            Node n = node(i, j);
            int r = n == null || n.up == Up.NONE ? -99 : n.up == Up.LADDER ? 1 : 10;
            if (n != null && n.x + r + m >= x0 && n.x - r - m <= x1 && n.z + r + m >= z0 && n.z - r - m <= z1) return true;
        }
        for (int ax = div(x0, AREA); ax <= div(x1, AREA); ax++) for (int az = div(z0, AREA); az <= div(z1, AREA); az++) {
            Sink s = sink(ax, az);
            if (s != null && Math.hypot(Math.max(0, Math.max(x0 - s.x, s.x - x1)), Math.max(0, Math.max(z0 - s.z, s.z - z1))) < s.r * 1.1 + m) return true;
        }
        return false;
    }

    /** The obelisk of a cell, or null. In an obelisk field the cells are small and nearly all of them have one. */
    Obelisk obelisk(int i, int j, int cell) {
        boolean field = cell == 12;
        long h = hash(i, j, field ? 15 : 14);
        if (unit(h) > (field ? .8 : .75)) return null;
        double u = unit(mix(h + 1)), t = unit(mix(h + 2));
        boolean hollow = unit(mix(h + 3)) < .1;
        int w = hollow ? field ? 9 : 2 * in(mix(h + 4), 4, 6) + 1 : u < .25 ? in(mix(h + 4), 1, 2) : u < .7 ? in(mix(h + 4), 3, 4) : in(mix(h + 4), 5, 7);
        int d = hollow || (h & 7) > 1 ? w : w + 1;
        int tall = hollow ? in(mix(h + 5), 20, 44) : Math.max(w + 3, t < .35 ? in(mix(h + 5), 5, 12) : t < .8 ? in(mix(h + 5), 13, 28) : in(mix(h + 5), 29, 46));
        int x0 = i * cell + 1 + in(mix(h + 6), 0, cell - 2 - w), z0 = j * cell + 1 + in(mix(h + 7), 0, Math.max(0, cell - 2 - d));
        if ((kind(div(x0, AREA), div(z0, AREA)) == Kind.FIELD) != field || (kind(div(x0 + w, AREA), div(z0 + d, AREA)) == Kind.FIELD) != field) return null;
        if (taken(x0, z0, x0 + w - 1, z0 + d - 1, 3)) return null;
        // its foot goes down through everything: never into the way below
        for (Edge e : near(x0 - 4, z0 - 4, x0 + w + 4, z0 + d + 4)) for (int[] s : legs(e)) if (gap(x0, z0, x0 + w - 1, z0 + d - 1, s) < 3) return null;
        int row = div(z0, ROW);
        for (int x = x0 - 1; x <= x0 + w; x++) { int m = oldRoad(row, x); if (z0 + d + 2 >= m && z0 - 3 <= m) return null; }
        int[] l = link(div(x0, AREA), div(z0, AREA));
        if (l != null && x0 - 3 <= l[0] && x0 + w + 2 >= l[0] && z0 - 3 <= Math.max(l[1], l[2]) && z0 + d + 2 >= Math.min(l[1], l[2])) return null;
        double q = unit(mix(h + 8));
        Shape shape = hollow || q < .3 ? Shape.PLAIN : q < .5 ? Shape.TAPER : q < .64 ? w > 2 ? Shape.STEPPED : Shape.TAPER : q < .76 ? w > 2 ? Shape.LEANING : Shape.PLAIN
                : q < .9 || w < 5 ? Shape.BROKEN : Shape.SPLIT;
        return new Obelisk(x0, z0, w, d, tall, hollow, (int) (h >> 8 & 3), shape);
    }

    public List<Obelisk> obelisks(int x0, int z0, int x1, int z1) {
        List<Obelisk> out = new ArrayList<>();
        for (int cell = 12; cell <= 36; cell += 24)
            for (int i = div(x0, cell); i <= div(x1, cell); i++) for (int j = div(z0, cell); j <= div(z1, cell); j++) {
                Obelisk o = obelisk(i, j, cell);
                if (o != null && o.x0 <= x1 && o.x0 + o.w > x0 && o.z0 <= z1 && o.z0 + o.d > z0) out.add(o);
            }
        return out;
    }

    /** {x0, z0} of a cell's pillar, or null. */
    int[] pillar(int i, int j) {
        long h = hash(i, j, 16);
        int x = i * PILLAR + 8 + in(h, -3, 3), z = j * PILLAR + 8 + in(mix(h), -3, 3);
        if (taken(x, z, x + 3, z + 3, 2)) return null;
        return obelisks(x - 3, z - 3, x + 6, z + 6).isEmpty() ? new int[]{x, z} : null;
    }

    /** Ordinary holes: they never break through (those that do are the nodes' own). */
    List<Hole> holes(int i, int j) {
        return holes.computeIfAbsent(key(i, j), k -> {
            List<Hole> out = new ArrayList<>();
            for (int n = 0; n < 2; n++) {
                long h = hash(i * 2 + n, j, 17);
                if (unit(h) > (n == 0 ? .8 : .3)) continue;
                int x = i * HOLE + in(mix(h + 1), 0, HOLE - 1), z = j * HOLE + in(mix(h + 2), 0, HOLE - 1);
                boolean wet = kind(div(x, AREA), div(z, AREA)) == Kind.FLOOD;
                if (kind(div(x, AREA), div(z, AREA)) == Kind.FIELD && unit(mix(h + 9)) < .5) continue;   // (no room for so many)
                double r = 1 + 9 * Math.pow(unit(mix(h + 3)), 2.3);
                int depth = (int) Math.min(16, 1 + r * (.5 + 1.4 * unit(mix(h + 4)))), out1 = (int) Math.ceil(r * 1.25) + 2;
                if (taken(x, z, x, z, out1)) continue;
                if (wet ? !floodedAll(x, z, out1) : near(x, z, out1)) continue;
                out.add(new Hole(x, z, r, depth, unit(mix(h + 5)) < .25 ? 6 : 1.4 + 2 * unit(mix(h + 6)), !wet && depth > 3 && unit(mix(h + 7)) < .3 ? 1 + (int) (h >> 5 & 1) : 0, h));
            }
            return List.copyOf(out);
        });
    }

    /** Whether a hole runs into no other (one that does would lose its water into it). */
    private boolean alone(Hole h) {
        for (int i = div(h.x - 26, HOLE); i <= div(h.x + 26, HOLE); i++) for (int j = div(h.z - 26, HOLE); j <= div(h.z + 26, HOLE); j++)
            for (Hole o : holes(i, j)) if (!o.equals(h) && Math.hypot(o.x - h.x, o.z - h.z) < (o.r + h.r) * 1.25 + 1) return false;
        return true;
    }

    /** Whether water is that near. */
    private boolean near(int x, int z, int r) {
        if (kind(div(x - r, AREA), div(z, AREA)) == Kind.FLOOD || kind(div(x + r, AREA), div(z, AREA)) == Kind.FLOOD) return true;
        return kind(div(x, AREA), div(z - r, AREA)) == Kind.FLOOD || kind(div(x, AREA), div(z + r, AREA)) == Kind.FLOOD;
    }

    /** The spots of a 1,024-block square: always one rare manhole, now and then a place to arrive, and four or five stair-shafts. */
    public List<Spot> spots(int i, int j) {
        List<Spot> have = spots.get(key(i, j));
        if (have != null) return have;
        List<Spot> out = new ArrayList<>();
        if (Math.floorMod(i, APART) == 0 && Math.floorMod(j, APART) == 0) out.add(spot(i, j, 7, What.ARRIVE, out));
        out.add(spot(i, j, 2, What.MANHOLE, out));
        double many = 4096.0 / SHAFTS;
        for (int n = (int) many + (unit(i, j, 40) < many % 1 ? 1 : 0); n > 0; n--) out.add(spot(i, j, 3, What.SHAFT, out));
        out = List.copyOf(out);
        spots.put(key(i, j), out);
        return out;
    }

    private Spot spot(int i, int j, int r, What what, List<Spot> others) {
        next:
        for (int n = 0; ; n++) {
            long h = hash(i, j, 100 + n * 7 + what.ordinal() + others.size() * 5000);
            int x = i * 1024 + in(h, 12, 1011), z = j * 1024 + in(mix(h), 12, 1011);
            Kind k = kind(div(x, AREA), div(z, AREA));
            if (k == Kind.FLOOD || what == What.ARRIVE && k != Kind.OPEN || below(x - r, z - r, x + r, z + r, 5)) continue;
            for (Spot o : others) if (Math.max(Math.abs(o.x - x), Math.abs(o.z - z)) < 40) continue next;
            return new Spot(x, z, r, what);
        }
    }

    /** Where the {@code n}th way in comes out: each has a place of its own, further and further out in a ring. */
    public Spot arrival(int n) {
        int a = 0, b = 0, da = 1, db = 0, run = 1;
        for (int left = n, k = 0; left > 0; ) {
            for (int s = 0; s < run && left > 0; s++, left--) { a += da; b += db; }
            int t = da; da = -db; db = t;
            if (++k % 2 == 0) run++;
        }
        return spots(a * APART, b * APART).get(0);
    }

    /** The site of an area where the road was being mended, or null. */
    public Site site(int ax, int az) {
        if (kind(ax, az) != Kind.WORKS) return null;
        java.util.Optional<Site> have = sites.get(key(ax, az));
        if (have != null) return have.orElse(null);
        Site got = null;
        for (int n = 0; n < 60 && got == null; n++) {
            long h = hash(ax, az, 700 + n);
            boolean turned = (h & 1) != 0;
            int a = turned ? SITE_V : SITE_U, b = turned ? SITE_U : SITE_V, x = ax * AREA + in(mix(h + 1), a + 2, AREA - a - 3), z = az * AREA + in(mix(h + 2), b + 2, AREA - b - 3);
            boolean clear = !below(x - a, z - b, x + a, z + b, 2);
            for (int i = div(x - a - 8, 1024); i <= div(x + a + 8, 1024) && clear; i++) for (int j = div(z - b - 8, 1024); j <= div(z + b + 8, 1024); j++)
                for (Spot s : spots(i, j)) if (Math.abs(s.x - x) < a + s.r + 2 && Math.abs(s.z - z) < b + s.r + 2) clear = false;
            if (clear) got = new Site(x, z, turned);
        }
        sites.put(key(ax, az), java.util.Optional.ofNullable(got));
        return got;
    }

    /** Whether a drain or a cave runs right under here. */
    public boolean overTunnel(int x, int z) {
        for (Edge e : near(x - 2, z - 2, x + 2, z + 2)) for (int[] s : legs(e)) if (gap(x, z, x, z, s) <= 1) return true;
        return false;
    }

    private static final int[] TURNED = {3, 2, 1, 0};
    private static Thing on(Site s, int u, int v, What2 w, int dir, int pose) { return s.turned ? new Thing(s.x + v, ROAD + 1, s.z + u, w, TURNED[dir], pose) : new Thing(s.x + u, ROAD + 1, s.z + v, w, dir, pose); }

    /** What was left behind at a site: whoever was mending this stopped one day. The trench runs down the middle of it. */
    private List<Thing> left(int ax, int az) {
        return siteThings.computeIfAbsent(key(ax, az), k -> {
            Site s = site(ax, az);
            List<Thing> out = new ArrayList<>();
            if (s == null) return out;
            long h = hash(ax, az, 60);
            out.add(on(s, 27, -1, What2.DIGGER, 3, 0));                                       // (its bucket over the trench's end)
            out.add(on(s, in(mix(h + 1), -24, -14), -13, What2.ROLLER, (h & 1) == 0 ? 1 : 3, 0));
            out.add(on(s, in(mix(h + 2), -4, 4), -14, What2.SKIP, 1, 0));
            out.add(on(s, in(mix(h + 3), 12, 18), -13, What2.PIPES, 1, 0));
            out.add(on(s, in(mix(h + 4), 22, 25), -15, What2.DRUM, (int) (h >> 2 & 3), 0));
            if ((h & 24) != 0) out.add(on(s, 28, 16, What2.TOILET, 3, 0));
            out.add(on(s, -27, 14, What2.LIGHT_TOWER, 1, 0));
            out.add(on(s, 14, 15, What2.LIGHT_TOWER, 0, 0));
            out.add(on(s, 8, -17, What2.LIGHT_TOWER, 2, 0));
            out.add(on(s, -SITE_U + 1, -5, What2.SIGN_DIG, 3, 0));
            out.add(on(s, SITE_U - 1, 6, What2.SIGN_WAY, 1, 0));
            for (int u = -18; u <= 18; u++) for (int side = -1; side <= 1; side += 2) {       // along the trench: barriers, some gone
                double f = unit(s.x + u, s.z + side, 61);
                if (Math.floorMod(u, 12) < 2 && Math.abs(u) < 14) continue;                    // (the boards across it)
                if (f < .6) out.add(on(s, u, side * 5, What2.BARRIER, side < 0 ? 0 : 2, 0));
                else if (f < .75) out.add(on(s, u, side * 5, f < .69 ? What2.CONE : What2.CONE_DOWN, (int) (f * 1000) & 3, 0));
            }
            for (int u = -SITE_U; u <= SITE_U; u++) for (int side = -1; side <= 1; side += 2)
                if (unit(div(u, 3) + s.x, s.z + side, 62) < .72) out.add(on(s, u, side * SITE_V, What2.FENCE, 0, 0));
            for (int v = -SITE_V + 1; v < SITE_V; v++) for (int side = -1; side <= 1; side += 2)
                if (Math.abs(v) > 6 && unit(s.x + side, div(v, 3) + s.z, 63) < .72) out.add(on(s, side * SITE_U, v, What2.FENCE, 1, 0));
            for (int n = 0; n < 9; n++) {
                int u = in(hash(s.x, n, 64), -30, 30), v = in(hash(s.z, n, 65), 6, 8) * ((n & 1) == 0 ? -1 : 1);
                out.add(on(s, u, v, n % 3 == 0 ? What2.CONE_DOWN : What2.CONE, n & 3, 0));
            }
            return List.copyOf(out);
        });
    }

    /** What went down with a hole, if anything did. */
    private List<Thing> fell(Hole h) {
        List<Thing> out = new ArrayList<>();
        long q = mix(h.h + 71);
        double u = unit(q);
        int d = depth(h.x, h.z), dir = (int) (q & 3);
        if (h.r >= 3.6 && d >= 3 && u < .5) {
            int pose = u < .2 ? 0 : u < .35 ? 1 : d >= 5 ? 2 : 1;
            out.add(new Thing(h.x, ROAD + 1 - d - (pose == 2 ? 1 : 0), h.z, What2.WRECK, dir, pose | (int) (q >> 4 & 3) << 2));
        } else if (h.r >= 4 && d >= 3 && u < .72) out.add(new Thing(h.x, ROAD + 1 - d, h.z, What2.POST, dir, unit(mix(q)) < .45 ? 1 : 0));
        else if (h.r >= 2 && d >= 2 && u < .86) out.add(new Thing(h.x, ROAD + 1 - d, h.z, u < .8 ? What2.CONE_DOWN : What2.ROAD_SIGN, dir, 0));
        // cones round the edge, where somebody meant to mend it
        if (kind(div(h.x, AREA), div(h.z, AREA)) == Kind.WORKS && h.r > 2 && unit(mix(q + 1)) < .6) for (int n = 0; n < 8; n++) {
            double a = n * Math.PI / 4 + (q & 7) * .1;
            int x = h.x + (int) Math.round(Math.cos(a) * (h.r * 1.25 + 1.6)), z = h.z + (int) Math.round(Math.sin(a) * (h.r * 1.25 + 1.6));
            if (unit(x, z, 66) < .62 && depth(x, z) == 0 && !taken(x, z, x, z, 0)) out.add(new Thing(x, ROAD + 1, z, unit(x, z, 67) < .3 ? What2.CONE_DOWN : (h.h & 3) == 0 ? What2.BARRIER : What2.CONE, n & 3, 0));
        }
        return out;
    }

    /** What lies at the bottom of a giant sinkhole. */
    private List<Thing> fell(int ax, int az) {
        return sinkThings.computeIfAbsent(key(ax, az), k -> {
            Sink s = sink(ax, az);
            List<Thing> out = new ArrayList<>();
            if (s == null) return out;
            for (int n = 0; n < 13; n++) {
                long q = hash(s.x, s.z + n, 72);
                double a = n * 2.4 + unit(q), d = s.r * (.14 + .34 * unit(mix(q + 1)));
                int x = s.x + (int) (Math.cos(a) * d), z = s.z + (int) (Math.sin(a) * d);
                if (Math.abs(z - oldRoad(az / 2, x)) < 3) continue;                              // (the older road can still be walked)
                if (n < 7) out.add(new Thing(x, OLD + 1, z, What2.WRECK, (int) (q & 3), (int) (q >> 2 & 3) % 3 | (int) (q >> 4 & 3) << 2));
                else if (n < 11) out.add(new Thing(x, OLD + 1, z, What2.POST, (int) (q & 3), (n & 1)));
                else out.add(new Thing(x, OLD + 1, z, What2.ROAD_SIGN, (int) (q & 3), 0));
            }
            return List.copyOf(out);
        });
    }

    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    /** The blocks a thing is in: {x, y, z, part}. */
    public static List<int[]> cells(Thing t) {
        int f = t.dir, r = f + 1 & 3, w = t.what.w, l = t.what.l, h = t.what.h;
        List<int[]> out = new ArrayList<>(w * l * h);
        int pose = t.what == What2.WRECK ? t.pose & 3 : 0, deep = pose == 2 ? 0 : l / 2;
        for (int y = 0; y < h; y++) for (int j = 0; j < l; j++) for (int i = 0; i < w; i++) {
            int a = i - w / 2, b = pose == 1 ? j - deep : deep - j;                             // (on its roof it's the other way round; on its nose, it goes up)
            out.add(new int[]{t.x + DX[r] * a + DX[f] * (pose == 2 ? 0 : b), t.y + y + (pose == 2 ? j : 0), t.z + DZ[r] * a + DZ[f] * (pose == 2 ? 0 : b), (y * l + j) * w + i});
        }
        return out;
    }

    /** Every thing that may reach into a box. */
    public List<Thing> things(int x0, int z0, int x1, int z1) {
        List<Thing> out = new ArrayList<>();
        for (int ax = div(x0 - 8, AREA); ax <= div(x1 + 8, AREA); ax++) for (int az = div(z0 - 8, AREA); az <= div(z1 + 8, AREA); az++) { out.addAll(left(ax, az)); out.addAll(fell(ax, az)); }
        for (int i = div(x0 - 24, HOLE); i <= div(x1 + 24, HOLE); i++) for (int j = div(z0 - 24, HOLE); j <= div(z1 + 24, HOLE); j++) for (Hole h : holes(i, j)) out.addAll(fell(h));
        out.removeIf(t -> t.x + 8 < x0 || t.x - 8 > x1 || t.z + 8 < z0 || t.z - 8 > z1);
        return out;
    }

    /** The street lamp of a cell, or null. */
    public Lamp lamp(int i, int j) {
        return lamps.computeIfAbsent(key(i, j), k -> {
            long h = hash(i, j, 41);
            if (unit(h) > .8) return java.util.Optional.empty();
            int x = i * POST + in(mix(h + 1), 3, POST - 4), z = j * POST + in(mix(h + 2), 3, POST - 4);
            if (taken(x - 1, z - 1, x + 1, z + 1, 1) || depth(x, z) > 0 || !obelisks(x - 2, z - 2, x + 2, z + 2).isEmpty()) return java.util.Optional.empty();
            for (int a = div(x - 14, PILLAR); a <= div(x + 2, PILLAR); a++) for (int b = div(z - 14, PILLAR); b <= div(z + 2, PILLAR); b++) {
                int[] q = pillar(a, b);
                if (q != null && x + 2 >= q[0] && x - 2 < q[0] + 4 && z + 2 >= q[1] && z - 2 < q[1] + 4) return java.util.Optional.empty();
            }
            return java.util.Optional.of(new Lamp(x, z, (int) (h & 3), unit(mix(h + 3)) < .14));
        }).orElse(null);
    }

    /** The lamps of a box. */
    public List<Lamp> lamps(int x0, int z0, int x1, int z1) {
        List<Lamp> out = new ArrayList<>();
        for (int i = div(x0, POST); i <= div(x1, POST); i++) for (int j = div(z0, POST); j <= div(z1, POST); j++) {
            Lamp l = lamp(i, j);
            if (l != null && l.x >= x0 && l.x <= x1 && l.z >= z0 && l.z <= z1) out.add(l);
        }
        return out;
    }

    /** How far down an ordinary hole has gone at a place (0: the road's whole there). */
    public int depth(int x, int z) {
        int depth = 0;
        for (int i = div(x - 14, HOLE); i <= div(x + 14, HOLE); i++) for (int j = div(z - 14, HOLE); j <= div(z + 14, HOLE); j++) for (Hole h : holes(i, j)) depth = Math.max(depth, depth(h, x, z));
        return depth;
    }

    private static int depth(Hole h, int x, int z) {
        double dx = x - h.x, dz = z - h.z, dist = Math.hypot(dx, dz), R = edge(h, dx, dz);
        return dist >= R ? 0 : (int) Math.ceil(h.depth * (1 - Math.pow(dist / R, h.steep)));
    }

    private static double edge(Hole h, double dx, double dz) {
        double a = Math.atan2(dz, dx);
        return h.r * (1 + .15 * Math.sin(a + (h.h & 7)) + .1 * Math.sin(3 * a + (h.h >> 3 & 7)));
    }

    // ---------------------------------------------------------------- a passage's shape

    /** A passage's straight lengths: {x, z, x, z}. */
    static List<int[]> legs(Edge e) {
        int mx = e.bend ? e.b.x : e.a.x, mz = e.bend ? e.a.z : e.b.z;
        return List.of(new int[]{e.a.x, e.a.z, mx, mz}, new int[]{mx, mz, e.b.x, e.b.z});
    }

    /** How far (the longer way, not slantwise) a box is from a length. */
    static int gap(int x0, int z0, int x1, int z1, int[] s) {
        int dx = Math.max(0, Math.max(Math.min(s[0], s[2]) - x1, x0 - Math.max(s[0], s[2]))), dz = Math.max(0, Math.max(Math.min(s[1], s[3]) - z1, z0 - Math.max(s[1], s[3])));
        return Math.max(dx, dz);
    }

    // ---------------------------------------------------------------- the blocks

    /** A chunk-sized (or any other) piece of the lot. */
    public final class Piece {
        public final int x0, z0, X, Z;
        final short[] v;

        Piece(int x0, int z0, int X, int Z) { this.x0 = x0; this.z0 = z0; this.X = X; this.Z = Z; v = new short[X * Z * H]; }

        int at(int x, int y, int z) { return ((x - x0) * Z + z - z0) * H + y; }
        public boolean has(int x, int y, int z) { return x >= x0 && z >= z0 && x < x0 + X && z < z0 + Z && y >= 0 && y < H; }
        public short get(int x, int y, int z) { return v[at(x, y, z)]; }
        void set(int x, int y, int z, short c) { if (has(x, y, z)) v[at(x, y, z)] = c; }
        public LMat mat(int x, int y, int z) { return LMat.of(get(x, y, z)); }
        /** Opens a place, unless an obelisk is in it. */
        void open(int x, int y, int z) { if (has(x, y, z) && mat(x, y, z) != LMat.OBELISK) v[at(x, y, z)] = 0; }
        /** Lines rock nobody has touched. */
        void line(int x, int y, int z, LMat m) { if (has(x, y, z) && mat(x, y, z) == LMat.EARTH) v[at(x, y, z)] = m.code(); }
    }

    public Piece piece(int x0, int z0, int X, int Z) {
        Piece p = new Piece(x0, z0, X, Z);
        ground(p);
        works(p);
        standing(p);
        old(p);
        for (Edge e : near(x0 - 1, z0 - 1, x0 + X, z0 + Z)) passage(p, e);
        nodes(p);
        sinks(p);
        ruins(p);
        for (Thing t : things(x0, z0, x0 + X - 1, z0 + Z - 1)) for (int[] c : cells(t)) if (p.has(c[0], c[1], c[2]) && p.mat(c[0], c[1], c[2]) != LMat.OBELISK) p.set(c[0], c[1], c[2], LMat.THING.code());
        return p;
    }

    LMat top(int x, int z, boolean rim) {
        double f = unit(x, z, 20);
        if (noise(x, z, 34, 21) > .68) return rim || f < .12 ? LMat.SLAB_CRACKED : noise(x, z, 9, 22) > .72 ? LMat.SLAB_STAINED : LMat.SLAB;
        if (rim) return f < .55 ? LMat.GATOR : LMat.CRACKED;
        // lines: some 128-block squares have a dashed one through them
        int i = div(x, 128), j = div(z, 128);
        long h = hash(i, j, 23);
        int a = (h & 1) == 0 ? x - i * 128 : z - j * 128, b = (h & 1) == 0 ? z - j * 128 : x - i * 128;
        if ((h & 6) != 0 && a == in(h >> 8, 6, 121) && b % 7 < 4) return LMat.LINE;
        if (unit(div(x, 5), div(z, 6), 24) < .04) return LMat.PATCHED;
        double v = noise(x, z, 11, 25);
        return v > .76 ? LMat.GATOR : v < .2 ? LMat.WORN : f < .12 ? LMat.CRACKED : LMat.ASPHALT;
    }

    private void ground(Piece p) {
        List<Hole> hs = new ArrayList<>();
        for (int i = div(p.x0 - 16, HOLE); i <= div(p.x0 + p.X + 16, HOLE); i++) for (int j = div(p.z0 - 16, HOLE); j <= div(p.z0 + p.Z + 16, HOLE); j++)
            for (Hole h : holes(i, j)) hs.add(h.water > 0 && !alone(h) ? new Hole(h.x, h.z, h.r, h.depth, h.steep, 0, h.h) : h);
        for (int x = p.x0; x < p.x0 + p.X; x++) for (int z = p.z0; z < p.z0 + p.Z; z++) {
            int depth = 0, water = 99;
            boolean rim = false;
            for (Hole h : hs) {
                double dx = x - h.x, dz = z - h.z, dist = Math.hypot(dx, dz);
                if (dist > h.r * 1.25 + 2) continue;
                double R = edge(h, dx, dz);
                if (dist < R + 2) rim = true;
                if (dist >= R) continue;
                int d = (int) Math.ceil(h.depth * (1 - Math.pow(dist / R, h.steep)));
                depth = Math.max(depth, d);
                if (h.water > 0) water = Math.min(water, h.depth - h.water);
            }
            boolean wet = flooded(x, z);
            LMat t = top(x, z, rim);
            for (int y = 0; y < ROAD - depth; y++) p.set(x, y, z, LMat.EARTH.code());
            for (int k = depth; k < 8; k++) p.set(x, ROAD - k, z, (depth > 0 && k == depth ? LMat.RUBBLE : k == 0 ? t : k < 3 ? LMat.ASPHALT : k < 6 ? LMat.GRAVEL : LMat.SUBBASE).code());
            if (depth >= 8) p.set(x, ROAD - depth, z, LMat.RUBBLE.code());
            if (wet) {
                if (depth == 0) p.set(x, ROAD, z, LMat.WET_ROAD.code());
                for (int k = 0; k < depth; k++) p.set(x, ROAD - k, z, LMat.WATER.code());
            } else for (int k = water; k < depth; k++) p.set(x, ROAD - k, z, LMat.WATER.code());
            boolean lit = Math.floorMod(x, 16) == 8 && Math.floorMod(z, 16) == 8;
            p.set(x, ROOF, z, (lit ? LMat.LAMP : LMat.ROOF).code());
            p.set(x, ROOF + 1, z, LMat.ROOF.code());
        }
    }

    /** The trench down the middle of a site, the boards over it, and what came out of it, in a heap. */
    private void works(Piece p) {
        for (int ax = div(p.x0, AREA); ax <= div(p.x0 + p.X - 1, AREA); ax++) for (int az = div(p.z0, AREA); az <= div(p.z0 + p.Z - 1, AREA); az++) {
            Site s = site(ax, az);
            if (s == null) continue;
            for (int x = p.x0; x < p.x0 + p.X; x++) for (int z = p.z0; z < p.z0 + p.Z; z++) {
                int u = s.turned ? z - s.z : x - s.x, v = s.turned ? x - s.x : z - s.z;
                if (Math.abs(u) > SITE_U || Math.abs(v) > SITE_V) continue;
                if (Math.abs(v) <= 4 && u >= -26 && u <= 20) {
                    int deep = Math.min(5, u + 27);                                            // (stepped down at one end, so there's a way out)
                    if (Math.abs(v) <= 3) {
                        for (int y = 0; y < deep; y++) p.set(x, ROAD - y, z, (short) 0);
                        p.set(x, ROAD - deep, z, (noise(x, z, 5, 68) > .5 ? LMat.GRAVEL : LMat.EARTH).code());
                        if (Math.floorMod(u, 12) < 2 && Math.abs(u) < 14) p.set(x, ROAD, z, LMat.BOARD.code());
                    } else for (int y = 1; y < deep; y++) p.set(x, ROAD - y, z, (Math.floorMod(u, 5) == 0 ? LMat.SUBBASE : LMat.BOARD).code());
                } else {
                    double d = Math.hypot((u + 9) / 15.0, (v - 12) / 4.6);
                    int high = (int) Math.round(4.2 * (1 - d * d) + 1.4 * noise(x, z, 4, 69) - .5);
                    for (int y = 1; y <= high && d < 1; y++) p.set(x, ROAD + y, z, (noise(x, z, 6, 70) > .55 ? LMat.GRAVEL : LMat.EARTH).code());
                }
            }
            for (Thing t : left(ax, az)) if (t.what == What2.LIGHT_TOWER) p.set(t.x + 3 * DX[t.dir], ROAD + 2, t.z + 3 * DZ[t.dir], LMat.GLOW.code(13));
        }
    }

    /** Pieces of buildings, down in the giant sinkholes: a corner of brick wall with its windows, broken off at the top. */
    private void ruins(Piece p) {
        for (int ax = div(p.x0, AREA); ax <= div(p.x0 + p.X - 1, AREA); ax++) for (int az = div(p.z0, AREA); az <= div(p.z0 + p.Z - 1, AREA); az++) {
            Sink s = sink(ax, az);
            if (s == null) continue;
            for (int n = 0; n < 2; n++) {
                long q = hash(s.x, s.z + n, 73);
                int side = n * 2 - 1, x0 = s.x + in(q, -s.r / 3, s.r / 8), z0 = s.z + side * in(mix(q), 9, 12), W = in(mix(q + 1), 7, 10), D = 5;
                for (int a = 0; a < W; a++) for (int c = 0; c < D; c++) {
                    if (a > 0 && c > 0) { p.set(x0 + a, OLD, z0 + side * c, LMat.SLAB_CRACKED.code()); continue; }
                    int high = 3 + (int) (6 * noise(x0 + a * 3 + c * 3, z0, 7, 74)) - (a == W - 1 || c == D - 1 ? 2 : 0), along = a + c;
                    for (int y = 1; y <= high; y++) if (!(along % 4 == 2 && y % 5 >= 2 && y % 5 <= 3)) p.set(x0 + a, OLD + y, z0 + side * c, LMat.BRICK.code());
                }
            }
            for (int n = 0; n < 4; n++) {                                                       // some light down there: lamps that came down upright
                double a = n * Math.PI / 2 + .8;
                int x = s.x + (int) (Math.cos(a) * s.r * .42), z = s.z + (int) (Math.sin(a) * s.r * .42);
                if (!p.has(x, OLD + 1, z) || p.mat(x, OLD + 1, z).solid) continue;
                for (int y = 1; y < TALL; y++) p.set(x, OLD + y, z, LMat.POST.code(y == 1 ? 1 : 0));
                p.set(x, OLD + TALL, z, LMat.POST_LAMP.code(n));
            }
        }
    }

    private void standing(Piece p) {
        for (int i = div(p.x0 - 14, PILLAR); i <= div(p.x0 + p.X, PILLAR); i++) for (int j = div(p.z0 - 14, PILLAR); j <= div(p.z0 + p.Z, PILLAR); j++) {
            int[] q = pillar(i, j);
            if (q == null) continue;
            for (int x = q[0]; x < q[0] + 4; x++) for (int z = q[1]; z < q[1] + 4; z++) for (int y = ROAD - 18; y < ROOF; y++) p.set(x, y, z, LMat.PILLAR.code());
        }
        for (Obelisk o : obelisks(p.x0, p.z0, p.x0 + p.X - 1, p.z0 + p.Z - 1)) {
            for (int y = FOOT; y <= ROAD + o.h; y++) {
                int[] in = o.in(y - ROAD);
                for (int x = o.x0 + in[0]; x < o.x0 + o.w - in[1]; x++) for (int z = o.z0 + in[2]; z < o.z0 + o.d - in[3]; z++) {
                    int up = y - ROAD;
                    if (o.shape == Shape.BROKEN && up > o.h - (int) (7 * noise(x * 3, z * 3, 5, 80)) - 1) continue;
                    if (o.shape == Shape.SPLIT && up > o.h * 2 / 5 && Math.abs(2 * (x - o.x0) + 1 - o.w) < 2) continue;
                    p.set(x, y, z, LMat.OBELISK.code());
                }
            }
        }
        for (Lamp l : lamps(p.x0 - 9, p.z0 - 9, p.x0 + p.X + 8, p.z0 + p.Z + 8)) {
            if (flooded(l.x, l.z)) p.set(l.x, ROAD, l.z, LMat.SLAB.code());                   // (out of the water, on a block)
            for (int y = 1; y < TALL; y++) p.set(l.x, ROAD + y, l.z, LMat.POST.code(y == 1 ? 1 : 0));
            p.set(l.x, ROAD + TALL, l.z, LMat.POST_LAMP.code(l.dir | (l.dead ? 4 : 0)));
            if (!l.dead) for (int[] g : l.pool()) if (p.has(g[0], ROAD + 2, g[1]) && p.mat(g[0], ROAD + 2, g[1]) == LMat.AIR) p.set(g[0], ROAD + 2, g[1], LMat.GLOW.code(g[2]));
        }
        for (int i = div(p.x0 - 3, 1024); i <= div(p.x0 + p.X + 2, 1024); i++) for (int j = div(p.z0 - 3, 1024); j <= div(p.z0 + p.Z + 2, 1024); j++)
            for (Spot s : spots(i, j)) {
                int mx = s.what == What.ARRIVE ? s.x + 3 : s.x;
                if (mx + 3 < p.x0 || mx - 3 >= p.x0 + p.X || s.z + 3 < p.z0 || s.z - 3 >= p.z0 + p.Z) continue;
                int R = s.what == What.SHAFT ? 2 : 1;
                for (int x = mx - R; x <= mx + R; x++) for (int z = s.z - R; z <= s.z + R; z++) {
                    p.set(x, ROAD, z, LMat.SLAB.code());
                    if (s.what == What.SHAFT) for (int y = 1; y <= 4; y++) {
                        boolean shell = Math.max(Math.abs(x - mx), Math.abs(z - s.z)) == 2 || y == 4, door = z == s.z - 2 && x == mx && y <= 2;
                        p.set(x, ROAD + y, z, shell && !door ? LMat.SHAFT_WALL.code() : 0);
                    }
                }
                p.set(mx, ROAD + 1, s.z, (s.what == What.SHAFT ? LMat.SHAFT : LMat.WAY_OUT).code());
                if (s.what == What.SHAFT) p.set(mx, ROAD + 3, s.z, LMat.SHAFT_BULB.code());
            }
    }

    /** The older road: a street with its lamps lit, and earth where its sky was. */
    private void old(Piece p) {
        for (int x = p.x0; x < p.x0 + p.X; x++) for (int row = div(p.z0 - 40, ROW); row <= div(p.z0 + p.Z + 40, ROW); row++) {
            int m = oldRoad(row, x);
            Sink over = sink(div(x, AREA), row * 2);
            boolean low = over != null && Math.abs(x - over.x) < over.r;                       // (its ledge passes over the road there)
            for (int z = Math.max(p.z0, m - 9); z <= Math.min(p.z0 + p.Z - 1, m + 9); z++) {
                int d = Math.abs(z - m), high = (low ? 6 : 11) - Math.max(0, d - 4) / 2 - (low ? 0 : (int) (2 * noise(x, z, 5, 30)));
                for (int y = OLD + 1; y <= OLD + high && d <= 8; y++) p.open(x, y, z);
                p.line(x, OLD, z, d > 5 ? LMat.OLD_WALL : d == 0 && Math.floorMod(x, 9) < 5 ? LMat.OLD_LINE : LMat.OLD_ROAD);
            }
            for (int side = -1; side <= 1; side += 2) if (Math.floorMod(x + side * 12, 48) == 0 && has(p, x, m + side * 7)) {
                if (p.mat(x, OLD + 1, m + side * 7) != LMat.AIR) continue;
                for (int y = OLD + 1; y <= OLD + 5; y++) p.set(x, y, m + side * 7, LMat.OLD_POST.code(y == OLD + 1 ? 1 : 0));
                p.set(x, OLD + 6, m + side * 7, LMat.OLD_LAMP.code());
            }
        }
        for (int ax = div(p.x0 - 4, AREA); ax <= div(p.x0 + p.X + 4, AREA); ax++) for (int az = div(p.z0 - 4, AREA); az <= div(p.z0 + p.Z + 4, AREA); az++) {
            int[] l = link(ax, az);
            if (l == null) continue;
            for (int x = l[0] - 1; x <= l[0] + 1; x++) for (int z = Math.min(l[1], l[2]) - 1; z <= Math.max(l[1], l[2]) + 1; z++) for (int y = OLD + 1; y <= OLD + 4; y++) p.open(x, y, z);
        }
    }

    private static boolean has(Piece p, int x, int z) { return p.has(x, 0, z); }

    private void passage(Piece p, Edge e) {
        for (int[] s : legs(e)) {
            int wide = e.cave ? 7 : 4;
            for (int x = Math.max(p.x0, Math.min(s[0], s[2]) - wide); x <= Math.min(p.x0 + p.X - 1, Math.max(s[0], s[2]) + wide); x++)
                for (int z = Math.max(p.z0, Math.min(s[1], s[3]) - wide); z <= Math.min(p.z0 + p.Z - 1, Math.max(s[1], s[3]) + wide); z++) {
                    int d = gap(x, z, x, z, s);
                    if (e.cave) {
                        double r = 2.2 + 4 * noise(x, z, 9, 31), dd = Math.hypot(Math.max(0, Math.max(Math.min(s[0], s[2]) - x, x - Math.max(s[0], s[2]))), Math.max(0, Math.max(Math.min(s[1], s[3]) - z, z - Math.max(s[1], s[3]))));
                        int high = (int) (2.6 + 7 * noise(x, z, 13, 32) * Math.sqrt(Math.max(0, 1 - dd * dd / (r * r + .01))));
                        if (dd < r) { for (int y = 1; y <= high; y++) p.open(x, DRAIN + y, z); p.line(x, DRAIN, z, LMat.CAVE); }
                        else for (int y = -1; y <= 9; y++) if (dd < r + 1.5) p.line(x, DRAIN + y, z, LMat.CAVE);
                    } else {
                        int high = d < 2 ? 6 : d == 2 ? 5 : 4;
                        for (int y = 0; y <= 7; y++) {
                            if (d <= 3 && y >= 1 && y <= high) p.open(x, DRAIN + y, z);
                            else p.line(x, DRAIN + y, z, y == 0 ? LMat.DRAIN_FLOOR : LMat.DRAIN_WALL);
                        }
                        p.line(x, DRAIN - 1, z, LMat.DRAIN_FLOOR);
                        // the channel down the middle, kept back from the meeting places
                        if (d == 0 && Math.max(Math.abs(x - e.a.x), Math.abs(z - e.a.z)) > 8 && Math.max(Math.abs(x - e.b.x), Math.abs(z - e.b.z)) > 8
                                && p.mat(x, DRAIN, z) == LMat.DRAIN_FLOOR) p.set(x, DRAIN, z, LMat.WATER.code());
                    }
                }
        }
    }

    private void nodes(Piece p) {
        for (int i = div(p.x0 - 14, NODE); i <= div(p.x0 + p.X + 14, NODE); i++) for (int j = div(p.z0 - 14, NODE); j <= div(p.z0 + p.Z + 14, NODE); j++) {
            Node n = node(i, j);
            if (n == null) continue;
            for (int x = n.x - 7; x <= n.x + 7; x++) for (int z = n.z - 7; z <= n.z + 7; z++) {
                double d = Math.hypot(x - n.x, z - n.z);
                for (int y = -4; y <= 9; y++) {
                    if (d < 6 && y >= 1 && y <= 8 - (int) (d / 3)) p.open(x, DRAIN + y, z);
                    else if (d < 7) p.line(x, DRAIN + y, z, y <= 0 ? LMat.DRAIN_FLOOR : LMat.DRAIN_WALL);
                }
                if (n.up == Up.HOLE && d < 4.5) for (int y = -2; y <= 0; y++) p.set(x, DRAIN + y, z, LMat.WATER.code());   // deep enough to fall into
            }
            if (n.up == Up.HOLE) for (int y = DRAIN + 6; y <= ROAD; y++) for (int x = n.x - 9; x <= n.x + 9; x++) for (int z = n.z - 9; z <= n.z + 9; z++) {
                double a = Math.atan2(z - n.z, x - n.x), r = (3 + 4.5 * Math.pow((y - DRAIN) / 40.0, 2)) * (1 + .12 * Math.sin(3 * a + (n.x & 7))), d = Math.hypot(x - n.x, z - n.z);
                if (d < r) p.open(x, y, z);
                else if (d < r + 1) p.line(x, y, z, LMat.RUBBLE);
            }
            if (n.up != Up.HOLE && (hash(i, j, 33) & 3) != 0) p.set(n.x + 3, DRAIN + 8, n.z + 1, LMat.LAMP.code());
            if (n.up == Up.LADDER) {                                                         // off to one side, against the wall of its own shaft
                for (int y = DRAIN + 1; y <= ROAD; y++) for (int x = n.x - 1; x <= n.x + 1; x++) for (int z = n.z - 1; z <= n.z + 1; z++)
                    if (x != n.x || z != n.z) { if (y > DRAIN + 7 || z == n.z + 1 && x == n.x) p.set(x, y, z, LMat.DRAIN_WALL.code()); }
                for (int y = DRAIN + 1; y < ROAD; y++) p.set(n.x, y, n.z, LMat.LADDER.code(0));
                p.set(n.x, ROAD, n.z, LMat.COVER.code());
            }
        }
        for (int ax = div(p.x0 - 4, AREA); ax <= div(p.x0 + p.X + 4, AREA); ax++) for (int az = div(p.z0 - 4, AREA); az <= div(p.z0 + p.Z + 4, AREA); az++) {
            int[] l = link(ax, az);
            if (l == null) continue;
            for (int y = OLD + 1; y <= DRAIN + 1; y++) for (int x = l[0] - 1; x <= l[0] + 1; x++) for (int z = l[1] - 1; z <= l[1] + 1; z++) {
                boolean mid = x == l[0] && z == l[1], back = x == l[0] && z == l[1] + 1;
                if (mid) p.set(x, y, z, LMat.LADDER.code(0));
                else if (back || y > OLD + 4 && y < DRAIN) p.set(x, y, z, LMat.DRAIN_WALL.code());
                else if (y == DRAIN) p.set(x, y, z, LMat.DRAIN_FLOOR.code());
            }
        }
    }

    private void sinks(Piece p) {
        for (int ax = div(p.x0, AREA); ax <= div(p.x0 + p.X - 1, AREA); ax++) for (int az = div(p.z0, AREA); az <= div(p.z0 + p.Z - 1, AREA); az++) {
            Sink s = sink(ax, az);
            if (s == null) continue;
            int R = (int) (s.r * 1.12) + 2;
            for (int x = Math.max(p.x0, s.x - R); x <= Math.min(p.x0 + p.X - 1, s.x + R); x++) for (int z = Math.max(p.z0, s.z - R); z <= Math.min(p.z0 + p.Z - 1, s.z + R); z++) {
                double d = Math.hypot(x - s.x, z - s.z), t = turn(x - s.x, z - s.z);
                for (int y = OLD + 1; y <= ROAD; y++) {
                    double r = reach(s, t, y);
                    if (d < r) p.open(x, y, z);
                    else if (d < r + 1.6) p.line(x, y, z, LMat.RUBBLE);
                }
                if (d < s.r * .6) p.line(x, OLD, z, LMat.RUBBLE);
            }
            // the older road cuts the ledge's last turn: a heap of what fell goes the rest of the way down
            int hz = s.z + (int) reach(s, .25, OLD + 10) - 1;
            for (int x = Math.max(p.x0, s.x - 10); x <= Math.min(p.x0 + p.X - 1, s.x + 10); x++) for (int z = Math.max(p.z0, hz - 10); z <= Math.min(p.z0 + p.Z - 1, hz + 10); z++)
                for (int y = OLD + 1, top = OLD + 9 - (int) Math.hypot(x - s.x, z - hz); y <= top; y++) if (p.mat(x, y, z) == LMat.AIR) p.set(x, y, z, LMat.RUBBLE.code());
            // from the ledge into the drains, where it passes them
            Node n = node(ax * 4 + 1, az * 4 + 3);
            int in = (int) (s.z + reach(s, .25, DRAIN + 2)) - 1;
            Edge way = new Edge(new Node(s.x, in, Up.NONE), n, false, false, 0);
            for (int[] g : legs(way)) for (int x = Math.min(g[0], g[2]) - 2; x <= Math.max(g[0], g[2]) + 2; x++) for (int z = Math.min(g[1], g[3]) - 2; z <= Math.max(g[1], g[3]) + 2; z++) {
                if (z < in) continue;
                boolean open = gap(x, z, x, z, g) <= 1;
                for (int y = 0; y <= 4; y++) if (open && y >= 1 && y <= 3) p.open(x, DRAIN + y, z); else p.line(x, DRAIN + y, z, y == 0 ? LMat.DRAIN_FLOOR : LMat.DRAIN_WALL);
            }
        }
    }
}
