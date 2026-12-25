package net.lal.backrooms.pipes;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pipe Dreams' maze, worked out from the seed alone: stretches of 48 x 48 blocks on each of six depths. A stretch has nine crossings joined by a tree (so nothing is ever cut off)
 * and about a third of the other links besides, which makes the loops; one or two tunnels lead on to each of its four neighbours. Every stretch knows its neighbours' half of that,
 * so any of them can be built first. No blocks in here: {@link PipeDreams#at} makes those out of it.
 */
public final class Maze {
    public static final int S = 48, DEPTHS = 6, PITCH = 14, BASE = 12;

    private Maze() {}

    /** What a tunnel is like: how far it goes to either side of its line, and how high it is. */
    public enum Kind {
        STEAM(2, 4), DARK(1, 3), WARM(1, 3), SQUEEZE(1, 3), DIG(4, 7), GARAGE(5, 4);

        public final int half, high;

        Kind(int half, int high) { this.half = half; this.high = high; }

        public boolean special() { return this == DIG || this == GARAGE; }
    }

    /** A straight piece of tunnel, from one crossing (or bend) to the next, in world blocks. */
    public record Seg(Kind kind, boolean alongX, int line, int from, int to, long id) {}

    /** Where tunnels meet, turn or end. */
    public static final class Node {
        public final int x, z;
        public int half = 1, high = 3;
        public Kind kind;
        /** The tunnels that leave it (towards -x, +x, -z and +z), or null. */
        public Seg west, east, north, south;

        Node(int x, int z) { this.x = x; this.z = z; }
    }

    /** A way from depth {@code d} down to the next: a shaft beside a tunnel that both depths have. {@code side} is the way in from the tunnel's line, along z. */
    public record Way(int d, int x, int line, int side, boolean stairs) {
        /** Across the shaft (-1 to 1), or 9 if not in it. */
        public int u(int wx) { return Math.abs(wx - x) <= 1 ? wx - x : 9; }

        /** Into the shaft: 0 to 2 in it, -1 the way in, anything else outside. */
        public int v(int wz) { return (wz - line) * side - 3; }
    }

    // ------------------------------------------------------------------ dice

    public static long mix(long... a) {
        long n = 0x51A7E5D0C3B2F491L;
        for (long v : a) { n = (n ^ v) * 0x9E3779B97F4A7C15L; n ^= n >>> 29; n *= 0xBF58476D1CE4E5B9L; n ^= n >>> 32; }
        return n;
    }

    public static double unit(long... a) { return (mix(a) >>> 11) * 0x1.0p-53; }

    public static int dice(int n, long... a) { return (int) Math.floorMod(mix(a) >>> 5, (long) n); }

    // ------------------------------------------------------------------ depths

    /** The height you stand at on a depth (0 is the top one). */
    public static int floorY(int d) { return BASE + PITCH * (DEPTHS - 1 - d); }

    /** The depth a height belongs to: from seven below its floor to six above. */
    public static int depthAt(int y) { return Math.max(0, Math.min(DEPTHS - 1, DEPTHS - 1 - Math.floorDiv(y - BASE + 7, PITCH))); }

    // ------------------------------------------------------------------ one stretch

    /** The dig or the flooded garage, if this stretch is built round one. */
    public static Kind special(long seed, int i, int j, int d) {
        PipeConfig c = PipeConfig.get();
        if (i == 0 && j == 0) return null;                                                                     // (never where you come in)
        double v = unit(seed, i, j, d, 50);
        return v < c.dig ? Kind.DIG : v < c.dig + c.garage ? Kind.GARAGE : null;
    }

    /** Where a stretch's three lines run, from its edge; kept over three stretches, so some tunnels are very long. The same on every depth. */
    private static int line(long seed, int i, int j, boolean x, int k, boolean special) {
        int o = (dice(3, seed, x ? i : Math.floorDiv(i, 3), x ? Math.floorDiv(j, 3) : j, x ? 1 : 2, k) - 1) * 3;
        if (special && !x) o = k == 1 ? 0 : k == 0 ? Math.min(o, 0) : Math.max(o, 0);
        return 9 + 15 * k + o;
    }

    private static double noise(long seed, double u, double v, long salt) {
        long i = (long) Math.floor(u), j = (long) Math.floor(v);
        double a = u - i, b = v - j;
        a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b);
        return (unit(seed, i, j, salt) * (1 - a) + unit(seed, i + 1, j, salt) * a) * (1 - b) + (unit(seed, i, j + 1, salt) * (1 - a) + unit(seed, i + 1, j + 1, salt) * a) * b;
    }

    /** Which of the four narrow kinds it is about here. It changes slowly; the deeper, the more of it is dark. */
    static Kind kind(long seed, double x, double z, int d) {
        double v = (noise(seed, x / 85, z / 85, 300 + d) + .5 * noise(seed, x / 37, z / 37, 310 + d)) / 1.5, dark = .36 + .012 * d;
        return v < dark ? Kind.DARK : v < .49 ? Kind.WARM : v < .635 ? Kind.STEAM : Kind.SQUEEZE;
    }

    /** Which rows a stretch's tunnels to the next one along an axis leave by. */
    private static int gates(long seed, int i, int j, int d, int axis) {
        int k = dice(3, seed, i, j, d, 20 + axis), m = 1 << k;
        return unit(seed, i, j, d, 22 + axis) < .45 ? m | 1 << (k + 1) % 3 : m;
    }

    /** The way down from depth {@code d} here, or null. Even depths and odd ones keep to different sides, so that a way down never lands in another. */
    public static Way way(long seed, int i, int j, int d) {
        if (d < 0 || d >= DEPTHS - 1 || unit(seed, i, j, d, 60) >= PipeConfig.get().waysDown) return null;
        if (special(seed, i, j, d) != null || special(seed, i, j, d + 1) != null) return null;
        boolean mid = dice(2, seed, i, j, d, 61) == 0, even = d % 2 == 0;
        int row = mid ? 1 : even ? 0 : 2, side = even == mid ? -1 : 1;
        int a = wideLink(seed, i, j), x = (line(seed, i, j, true, a, false) + line(seed, i, j, true, a + 1, false)) / 2;
        return new Way(d, i * S + x, j * S + line(seed, i, j, false, row, false), side, dice(100, seed, i, j, d, 62) < 40);
    }

    private static int wideLink(long seed, int i, int j) {
        int a = line(seed, i, j, true, 0, false), b = line(seed, i, j, true, 1, false), c = line(seed, i, j, true, 2, false);
        return b - a >= c - b ? 0 : 1;
    }

    private static final int[][] LINKS = {{0, 1}, {1, 2}, {3, 4}, {4, 5}, {6, 7}, {7, 8}, {0, 3}, {1, 4}, {2, 5}, {3, 6}, {4, 7}, {5, 8}};       // crossing = column + 3 * row

    private static boolean[] inner(long seed, int i, int j, int d, Kind sp) {
        boolean[] on = new boolean[12];
        int[] of = {0, 1, 2, 3, 4, 5, 6, 7, 8};
        for (int t = 0; t < 2; t++) {                                                                           // what has to be there: the special's own row, and the ways up and down
            Way w = way(seed, i, j, d - t);
            if (w != null) for (int row = 0; row < 3; row++) if (w.line == j * S + line(seed, i, j, false, row, false)) on[row * 2 + wideLink(seed, i, j)] = true;
        }
        if (sp != null) on[2] = on[3] = true;
        for (int e = 0; e < 12; e++) if (on[e]) join(of, LINKS[e]);
        List<Integer> order = new ArrayList<>();
        for (int e = 0; e < 12; e++) order.add(e);
        order.sort(java.util.Comparator.comparingLong(e -> mix(seed, i, j, d, 7, e)));
        for (int e : order) if (!on[e]) on[e] = join(of, LINKS[e]) || unit(seed, i, j, d, 8, e) < .34;
        return on;
    }

    private static boolean join(int[] of, int[] e) {
        int a = of[e[0]], b = of[e[1]];
        if (a == b) return false;
        for (int k = 0; k < 9; k++) if (of[k] == a) of[k] = b;
        return true;
    }

    /** One stretch at one depth. {@link #at}: 0 rock, n &gt; 0 in tunnel n - 1, n &lt; 0 in crossing -n - 1; {@link #wall}: the same for rock beside an open cell. */
    public static final class Plan {
        public final long seed;
        public final int i, j, d;
        public final Kind special;
        public final List<Seg> segs = new ArrayList<>();
        public final List<Node> nodes = new ArrayList<>();
        /** The way down from here, and the way that comes down to here; either may be null. */
        public final Way down, up;
        /** The rooms off its tunnels. */
        public final List<Rooms.Room> rooms;
        private final short[] cell = new short[50 * 50], beside = new short[50 * 50];

        Plan(long seed, int i, int j, int d) {
            this.seed = seed; this.i = i; this.j = j; this.d = d;
            special = Maze.special(seed, i, j, d);
            down = way(seed, i, j, d); up = way(seed, i, j, d - 1);
            int x0 = i * S, z0 = j * S;
            int[] X = lines(i, j, true), Z = lines(i, j, false);
            boolean[] on = inner(seed, i, j, d, special);
            for (int e = 0; e < 12; e++) {
                if (!on[e] || special != null && (e == 2 || e == 3)) continue;
                int a = LINKS[e][0], b = LINKS[e][1];
                run(x0 + X[a % 3], z0 + Z[a / 3], x0 + X[b % 3], z0 + Z[b / 3], null);
            }
            gate(i - 1, j, true); gate(i, j, true); gate(i, j - 1, false); gate(i, j, false);
            if (special != null) segs.add(new Seg(special, true, z0 + Z[1], x0 + X[0], x0 + X[2], mix(seed, i, j, d, 51)));
            for (Node o : nodes) for (Seg s : segs) {
                if (s.kind.special()) continue;
                if (s.alongX && s.line == o.z) { if (s.to == o.x) o.west = s; else if (s.from == o.x) o.east = s; }
                if (!s.alongX && s.line == o.x) { if (s.to == o.z) o.north = s; else if (s.from == o.z) o.south = s; }
            }
            for (int n = 0; n < nodes.size(); n++) { Node o = nodes.get(n); fill(o.x - o.half, o.z - o.half, o.x + o.half, o.z + o.half, -n - 1, false); }
            for (int n = 0; n < segs.size(); n++) {
                Seg s = segs.get(n);
                int h = s.kind.half;
                if (s.alongX) fill(s.from, s.line - h, s.to, s.line + h, n + 1, s.kind.special()); else fill(s.line - h, s.from, s.line + h, s.to, n + 1, false);
            }
            for (int z = 0; z < 50; z++) for (int x = 0; x < 50; x++) {
                if (cell[z * 50 + x] != 0) continue;
                for (int k = 0; k < 8 && beside[z * 50 + x] == 0; k++) {
                    int a = x + (k < 4 ? k == 0 ? 1 : k == 1 ? -1 : 0 : k % 2 * 2 - 1), b = z + (k < 4 ? k == 2 ? 1 : k == 3 ? -1 : 0 : k / 2 % 2 * 2 - 1);
                    if (a >= 0 && b >= 0 && a < 50 && b < 50) beside[z * 50 + x] = cell[b * 50 + a];
                }
            }
            rooms = Rooms.find(this);
        }

        private int[] lines(int i, int j, boolean x) {
            boolean sp = Maze.special(seed, i, j, d) != null;
            return new int[]{line(seed, i, j, x, 0, sp), line(seed, i, j, x, 1, sp), line(seed, i, j, x, 2, sp)};
        }

        /** The tunnels from a stretch to the next one along x or z: straight, or with a bend on the border. */
        private void gate(int i, int j, boolean x) {
            int m = gates(seed, i, j, d, x ? 0 : 1);
            int[] X = lines(i, j, true), Z = lines(i, j, false), A = lines(x ? i + 1 : i, x ? j : j + 1, true), B = lines(x ? i + 1 : i, x ? j : j + 1, false);
            for (int k = 0; k < 3; k++) {
                if ((m >> k & 1) == 0) continue;
                int p = x ? j * S + Z[k] : i * S + X[k], q = x ? j * S + B[k] : i * S + A[k], a = x ? i * S + X[2] : j * S + Z[2], b = x ? (i + 1) * S + A[0] : (j + 1) * S + B[0];
                int e = ((x ? i : j) + 1) * S;
                Kind t = kind(seed, x ? e : p, x ? p : e, d);
                if (p == q) { go(x, p, a, b, t); continue; }
                go(x, p, a, e, t); go(!x, e, Math.min(p, q), Math.max(p, q), t); go(x, q, e, b, t);
            }
        }

        private void go(boolean x, int line, int a, int b, Kind t) { if (x) run(a, line, b, line, t); else run(line, a, line, b, t); }

        private void run(int x, int z, int X, int Z, Kind t) {
            if (t == null) t = kind(seed, (x + X) / 2., (z + Z) / 2., d);
            segs.add(new Seg(t, z == Z, z == Z ? z : x, z == Z ? x : z, z == Z ? X : Z, mix(seed, x, z, X, Z, d)));
            node(x, z, t); node(X, Z, t);
        }

        private void node(int x, int z, Kind t) {
            Node n = null;
            for (Node o : nodes) if (o.x == x && o.z == z) n = o;
            if (n == null) { nodes.add(n = new Node(x, z)); n.kind = t; }
            if (t.half > n.half) n.kind = t;
            n.half = Math.max(n.half, t.half); n.high = Math.max(n.high, t.high);
        }

        private void fill(int x, int z, int X, int Z, int v, boolean over) {
            for (int b = Math.max(z, j * S - 1); b <= Math.min(Z, j * S + S); b++) for (int a = Math.max(x, i * S - 1); a <= Math.min(X, i * S + S); a++) {
                int k = (b - j * S + 1) * 50 + a - i * S + 1;
                if (over || cell[k] == 0) cell[k] = (short) v;
            }
        }

        /** What opens off a tunnel: a way up or down, or a room's door (as if it were one). Null for none. */
        public Way opening(Seg s) {
            for (Rooms.Room r : rooms) if (r.off().equals(s)) return new Way(d, r.x(), s.line, r.side(), false);
            return wayOff(s);
        }

        /** The way up or down that opens off a tunnel, or null. */
        public Way wayOff(Seg s) {
            for (Way w : new Way[]{down, up}) if (w != null && s.alongX && s.line == w.line && s.from < w.x && w.x < s.to) return w;
            return null;
        }

        /** Which side of a tunnel (-1 or 1, across) its bigger things are on. The same all along a line, unless a way up or down is there. */
        public int side(Seg s) {
            Way w = opening(s);
            return w != null ? -w.side : dice(2, seed, s.line, s.alongX ? 1 : 0, d, 70) * 2 - 1;
        }

        /** What's at a column, in world blocks (this stretch, or one block outside it). */
        public int at(int x, int z) { return cell[(z - j * S + 1) * 50 + x - i * S + 1]; }

        public int wall(int x, int z) { return beside[(z - j * S + 1) * 50 + x - i * S + 1]; }

        public Seg seg(int v) { return segs.get(v - 1); }

        public Node node(int v) { return nodes.get(-v - 1); }

        public Kind kindOf(int v) { return v > 0 ? seg(v).kind : node(v).kind; }

        public int highOf(int v) { return v > 0 ? seg(v).kind.high : node(v).high; }
    }

    private record Key(long seed, int i, int j, int d) {}

    private static final ConcurrentHashMap<Key, Plan> PLANS = new ConcurrentHashMap<>();

    public static Plan of(long seed, int i, int j, int d) {
        Key k = new Key(seed, i, j, d);
        Plan p = PLANS.get(k);
        if (p != null) return p;
        if (PLANS.size() > 3000) PLANS.clear();
        PLANS.put(k, p = new Plan(seed, i, j, d));
        return p;
    }

    public static Plan at(long seed, int x, int z, int d) { return of(seed, Math.floorDiv(x, S), Math.floorDiv(z, S), d); }

    public static void clear() { PLANS.clear(); }
}
