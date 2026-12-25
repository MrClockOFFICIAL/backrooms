package net.lal.backrooms.fun;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * What one 64 x 64 area of Level Fun is, from the seed alone. Nothing here touches the world, so the plans can be checked and drawn by themselves.
 *
 * <p>An area is 16 x 16 nodes of 4 x 4 blocks: a wall one block thick on a node's west and north, three blocks of floor. Rooms are put down first; then halls join everything (a
 * maze with one way between any two places, so nothing is ever cut off), then a few more ways are added for loops. Barricades only ever stand in those. Three ways lead to each
 * neighbour, at the same nodes on both sides.
 */
public final class FunPlan {
    public static final int N = 16, C = 4, S = N * C, CELL = 32;
    /** Areas from one Entrance Room to the next, and the nodes with a way to the area next door. */
    public static final int APART = 64;
    public static final int[] GATES = {2, 7, 12};
    public static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
    /** How far in each step ends, in blocks from the nearest Entrance Room [the plan the author approved, 24 Dec]. */
    public static final int[] STEPS = {96, 224, 416, 700};

    public enum Kind { HALL, PARTY, LONG, LONELY, DARK, MURAL, MUSIC, KITCHEN, PLAY, BLACKLIGHT, SEALED, ENTRANCE, FOYER, CAMP }

    /** A room: the nodes it covers. Its walls are on x0, z0, x1, z1 (in blocks). */
    public static final class Room {
        public final Kind kind;
        public final int a0, b0, a1, b1, x0, z0, x1, z1, step, high;
        public final long roll;
        Room(Kind kind, int a0, int b0, int a1, int b1, int step, int high, long roll) {
            this.kind = kind; this.a0 = a0; this.b0 = b0; this.a1 = a1; this.b1 = b1; this.step = step; this.high = high; this.roll = roll;
            x0 = a0 * C; z0 = b0 * C; x1 = (a1 + 1) * C; z1 = (b1 + 1) * C;
        }
        public int w() { return x1 - x0 - 1; }
        public int d() { return z1 - z0 - 1; }
        boolean has(int a, int b) { return a >= a0 && a <= a1 && b >= b0 && b <= b1; }
    }

    /** OPEN three wide, NARROW one wide, DOOR with a door in it, BLOCKED by a barricade, CRAWL a gap at the floor, GAP a slot to look through, DOUBLE the Entrance Room's doors. */
    public enum Way { OPEN, NARROW, DOOR, BLOCKED, CRAWL, GAP, DOUBLE }

    /** A way through a wall: its middle cell, and whether you walk north or south through it. */
    public record Door(int x, int z, boolean ns, Way way) {}

    /** A door that says EXIT: the wall cell, the way you'd walk into it, and whether it is one. */
    public record Exit(int x, int z, int f, boolean real) {}

    /** One in so many (0: never), or how many of a kind there are to an area on average. */
    public static volatile int EXIT_IN = 150, FAKES = 12, CAMP_IN = 250, PLAY_IN = 5, LONG_IN = 3, LONELY_IN = 2, MUSIC_IN = 5, BLACKLIGHT_IN = 5, DARK_IN = 4, KITCHEN_IN = 12, SEALED_IN = 3;

    public final long seed;
    public final int i, j;
    /** The room each node is in, -1 for a hall, -2 for solid ground. */
    public final int[][] node = new int[N][N];
    public final List<Room> rooms = new ArrayList<>();
    public final List<Door> doors = new ArrayList<>();
    public final List<Exit> exits = new ArrayList<>();
    /** Which of a node's four sides (north, east, south, west) lead on, as bits; and those with a barricade in them. */
    public final int[][] open = new int[N][N], shut = new int[N][N];
    /** True where a block can't be: walls and solid ground, at floor level. */
    public final boolean[][] wall = new boolean[S][S];
    /** Nothing may stand here: in front of ways through, and in the middle of halls. */
    public final boolean[][] keep = new boolean[S][S];
    private final Random r;

    static long mix(long... v) {
        long h = 0x9E3779B97F4A7C15L;
        for (long a : v) { h ^= a + 0x9E3779B97F4A7C15L + (h << 6) + (h >>> 2); h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; h *= 0x94D049BB133111EBL; h ^= h >>> 32; }
        return h;
    }

    static int dice(int in, long... v) { return in <= 0 ? -1 : (int) Math.floorMod(mix(v) >>> 7, (long) in); }

    // ------------------------------------------------------------------ how far in a place is

    /** The area the nearest Entrance Room to an area is in. */
    public static int anchor(int i) { return Math.floorDiv(i + APART / 2, APART) * APART; }

    public static boolean entrance(int i, int j) { return anchor(i) == i && anchor(j) == j; }

    /** Blocks from the middle of the nearest Entrance Room. */
    public static double far(double x, double z) {
        double A = APART * S;
        double dx = x - S / 2. - Math.rint((x - S / 2.) / A) * A, dz = z - S / 2. - Math.rint((z - S / 2.) / A) * A;
        return Math.hypot(dx, dz);
    }

    /** 1 near the Entrance Room, to 5. */
    public static int step(double x, double z) {
        double d = far(x, z);
        for (int k = 0; k < STEPS.length; k++) if (d < STEPS[k]) return k + 1;
        return 5;
    }

    // ------------------------------------------------------------------ the plan

    private static final Map<List<Long>, FunPlan> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(64, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<List<Long>, FunPlan> e) { return size() > 220; }
    });

    public static FunPlan of(long seed, int i, int j) {
        List<Long> k = List.of(seed, (long) i, (long) j);
        FunPlan p = CACHE.get(k);
        if (p == null) CACHE.put(k, p = new FunPlan(seed, i, j));
        return p;
    }

    public static void forget() { CACHE.clear(); }

    private FunPlan(long seed, int i, int j) {
        this.seed = seed; this.i = i; this.j = j;
        r = new Random(mix(seed, i, j, 0xF0F0));
        for (int[] c : node) Arrays.fill(c, -1);
        rooms();
        halls();
        walls();
        exits();
    }

    private int stepAt(int a0, int b0, int a1, int b1) { return step(i * S + (a0 + a1 + 1) * 2., j * S + (b0 + b1 + 1) * 2.); }

    private static boolean gate(int a, int b) {
        for (int g : GATES) if ((a == 0 || a == N - 1) && b == g || (b == 0 || b == N - 1) && a == g) return true;
        return false;
    }

    private Room put(Kind k, int a, int b, int w, int d, int high) {
        if (a < 0 || b < 0 || a + w > N || b + d > N) return null;
        for (int x = a; x < a + w; x++) for (int z = b; z < b + d; z++) if (node[x][z] != -1 || gate(x, z)) return null;
        Room m = new Room(k, a, b, a + w - 1, b + d - 1, stepAt(a, b, a + w - 1, b + d - 1), high, r.nextLong());
        for (int x = a; x < a + w; x++) for (int z = b; z < b + d; z++) node[x][z] = rooms.size();
        rooms.add(m);
        return m;
    }

    private Room place(Kind k, int w, int d, int high) {
        for (int t = 0; t < 40; t++) {
            boolean turn = r.nextBoolean();
            int p = turn ? d : w, q = turn ? w : d;
            Room m = put(k, r.nextInt(N - p + 1), r.nextInt(N - q + 1), p, q, high);
            if (m != null) return m;
        }
        return null;
    }

    private boolean one(int in, int salt) { return dice(in, seed, i, j, salt) == 0; }

    private void rooms() {
        int here = stepAt(0, 0, N - 1, N - 1);
        if (entrance(i, j)) {
            put(Kind.ENTRANCE, 5, 8, 6, 4, 5);
            put(Kind.FOYER, 6, 4, 4, 4, 5);
        }
        // the camps, so that they are where the dice say
        for (int c = 0; c < 4; c++) if (!entrance(i, j) && dice(CAMP_IN, seed, i, j, c, 0xCA3B) == 0)
            for (int t = 0; t < 60; t++) if (put(Kind.CAMP, c % 2 * 8 + r.nextInt(7), c / 2 * 8 + r.nextInt(7), 2, 2, 4) != null) break;
        if (one(PLAY_IN, 1) && !entrance(i, j)) place(Kind.PLAY, 8 + r.nextInt(3), 8 + r.nextInt(2), 12 + r.nextInt(13));
        if (one(LONG_IN, 2)) place(Kind.LONG, 2, 8 + r.nextInt(4), 5);
        if (here >= 4 && one(KITCHEN_IN, 3)) place(Kind.KITCHEN, 5, 4, 4);
        if (one(MUSIC_IN, 4)) place(Kind.MUSIC, 4, 3, 4);
        if (one(BLACKLIGHT_IN, 5)) place(Kind.BLACKLIGHT, 3 + r.nextInt(2), 3 + r.nextInt(2), 4);
        if (one(LONELY_IN, 6)) place(Kind.LONELY, 3 + r.nextInt(2), 3 + r.nextInt(2), 4);
        for (int n = here >= 4 ? 2 + r.nextInt(2) : one(DARK_IN, 7) ? 1 : 0; n > 0; n--) place(Kind.DARK, 2 + r.nextInt(2), 2 + r.nextInt(2), 4);
        for (int n = 3 + r.nextInt(3); n > 0; n--) place(r.nextInt(3) == 0 ? Kind.MURAL : Kind.PARTY, 2 + r.nextInt(3), 2 + r.nextInt(2), 4);
        if (one(SEALED_IN, 8)) place(Kind.SEALED, 2, 2, 4);
    }

    private int root(int[] up, int v) { while (up[v] != v) v = up[v] = up[up[v]]; return v; }

    private int unit(int a, int b) { return node[a][b] >= 0 ? N * N + node[a][b] : a * N + b; }

    private boolean closed(int a, int b) { return node[a][b] >= 0 && (rooms.get(node[a][b]).kind == Kind.SEALED || rooms.get(node[a][b]).kind == Kind.ENTRANCE); }

    private record Edge(int a, int b, int f, double w) {}

    private void join(int a, int b, int f) { open[a][b] |= 1 << f; open[a + DX[f]][b + DZ[f]] |= 1 << (f ^ 2); }

    private void halls() {
        List<Edge> edges = new ArrayList<>();
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) for (int f = 1; f <= 2; f++) {
            int c = a + DX[f], d = b + DZ[f];
            if (c >= N || d >= N || unit(a, b) == unit(c, d) || closed(a, b) || closed(c, d)) continue;
            int in = (node[a][b] >= 0 ? 1 : 0) + (node[c][d] >= 0 ? 1 : 0);
            Room m = rooms.isEmpty() ? null : node[a][b] >= 0 ? rooms.get(node[a][b]) : node[c][d] >= 0 ? rooms.get(node[c][d]) : null;
            double end = 0;                                                               // a long hall is walked into from its ends
            if (m != null && (m.kind == Kind.LONG || m.kind == Kind.FOYER)) end = (f == 1) == (m.a1 - m.a0 > m.b1 - m.b0) ? -.3 : .5;
            edges.add(new Edge(a, b, f, r.nextDouble() + in * .55 + end));
        }
        edges.sort(java.util.Comparator.comparingDouble(Edge::w));
        int[] up = new int[N * N + rooms.size()], ways = new int[rooms.size()];
        for (int v = 0; v < up.length; v++) up[v] = v;
        List<Edge> spare = new ArrayList<>();
        for (Edge e : edges) {
            int c = e.a + DX[e.f], d = e.b + DZ[e.f], u = root(up, unit(e.a, e.b)), v = root(up, unit(c, d));
            // a camp has one way in, and is on the way to nowhere
            if (u == v || full(e.a, e.b, ways) || full(c, d, ways)) { spare.add(e); continue; }
            up[u] = v;
            join(e.a, e.b, e.f);
            if (node[e.a][e.b] >= 0) ways[node[e.a][e.b]]++;
            if (node[c][d] >= 0) ways[node[c][d]]++;
        }
        for (Edge e : spare) {
            int c = e.a + DX[e.f], d = e.b + DZ[e.f], p = node[e.a][e.b], q = node[c][d];
            if (full(e.a, e.b, ways) || full(c, d, ways)) continue;
            Room m = p >= 0 ? rooms.get(p) : q >= 0 ? rooms.get(q) : null;
            if (m != null && ways[rooms.indexOf(m)] >= (m.kind == Kind.PLAY ? 5 : m.kind == Kind.LONG ? 4 : m.w() * m.d() > 90 ? 3 : 2)) continue;
            if (r.nextDouble() >= (m == null ? .07 : m.kind == Kind.LONG || m.kind == Kind.PLAY ? .3 : .2)) continue;
            join(e.a, e.b, e.f);
            if (p >= 0) ways[p]++;
            if (q >= 0) ways[q]++;
            if (p < 0 && q < 0 && r.nextInt(3) == 0) { shut[e.a][e.b] |= 1 << e.f; shut[c][d] |= 1 << (e.f ^ 2); }
        }
        for (int g : GATES) { open[0][g] |= 8; open[N - 1][g] |= 2; open[g][0] |= 1; open[g][N - 1] |= 4; }
        // blind alleys go, most of them, from the end back
        boolean[][] stay = new boolean[N][N];
        for (boolean more = true; more; ) {
            more = false;
            for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) {
                if (node[a][b] != -1 || stay[a][b] || gate(a, b) || Integer.bitCount(open[a][b]) > 1) continue;
                if (open[a][b] != 0 && (shut[a][b] != 0 || r.nextInt(9) == 0)) { stay[a][b] = true; continue; }
                node[a][b] = -2;
                for (int f = 0; f < 4; f++) if ((open[a][b] >> f & 1) != 0) { open[a + DX[f]][b + DZ[f]] &= ~(1 << (f ^ 2)); shut[a + DX[f]][b + DZ[f]] &= ~(1 << (f ^ 2)); }
                open[a][b] = shut[a][b] = 0;
                more = true;
            }
        }
    }

    private boolean full(int a, int b, int[] ways) { return node[a][b] >= 0 && rooms.get(node[a][b]).kind == Kind.CAMP && ways[node[a][b]] > 0; }

    private void walls() {
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) wall[x][z] = x % C == 0 || z % C == 0 || node[x / C][z / C] == -2;
        for (Room m : rooms) for (int x = m.x0 + 1; x < m.x1; x++) for (int z = m.z0 + 1; z < m.z1; z++) wall[x][z] = false;
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) for (int f = 0; f < 4; f++) {
            if ((open[a][b] >> f & 1) == 0) continue;
            int c = a + DX[f], d = b + DZ[f];
            boolean out = c < 0 || d < 0 || c >= N || d >= N;
            if ((f == 1 || f == 2) || out && (c >= N || d >= N)) continue;                 // each wall is done from its south or east; the far ones are the neighbours'
            boolean ns = f == 0;
            int x = ns ? a * C + 2 : a * C, z = ns ? b * C : b * C + 2;
            Room m = node[a][b] >= 0 ? rooms.get(node[a][b]) : !out && node[c][d] >= 0 ? rooms.get(node[c][d]) : null;
            Room o = !out && node[a][b] >= 0 && node[c][d] >= 0 ? rooms.get(node[c][d]) : null;
            int q = dice(100, seed, i, j, x, z, 0xD0);
            Way w = (shut[a][b] >> f & 1) != 0 ? Way.BLOCKED : m == null ? Way.OPEN : m.kind == Kind.CAMP || o != null && o.kind == Kind.CAMP ? Way.CRAWL
                    : m.kind == Kind.KITCHEN || o != null && o.kind == Kind.KITCHEN ? Way.DOOR : m.kind == Kind.PLAY || m.kind == Kind.LONG || m.kind == Kind.FOYER ? Way.OPEN
                    : q < 35 ? Way.DOOR : q < 65 ? Way.NARROW : Way.OPEN;
            if (w == Way.DOOR && ns) { }
            way(new Door(x, z, ns, w));
        }
        // posts nothing leans on any more
        for (int x = 0; x < S; x += C) for (int z = 0; z < S; z += C) if (x > 0 && z > 0 && !wall[x - 1][z] && !wall[x + 1 < S ? x + 1 : x][z] && !wall[x][z - 1] && !wall[x][z + 1 < S ? z + 1 : z]) wall[x][z] = false;
        // the outer corner of a bend is filled in, so halls curve
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) {
            int o = open[a][b];
            if (node[a][b] != -1 || shut[a][b] != 0 || Integer.bitCount(o) != 2 || o == 5 || o == 10) continue;
            wall[a * C + ((o & 2) != 0 ? 1 : 3)][b * C + ((o & 4) != 0 ? 1 : 3)] = true;
        }
        for (Room m : rooms) {
            if (m.kind == Kind.ENTRANCE) way(new Door(32, m.z0, true, Way.DOUBLE));
            if (m.kind == Kind.SEALED) gap(m);
        }
    }

    /** A room with no way in has a slot in one wall, if there is a hall to look in from. */
    private void gap(Room m) {
        List<Door> can = new ArrayList<>();
        for (int a = m.a0; a <= m.a1; a++) { if (m.b0 > 0 && node[a][m.b0 - 1] == -1) can.add(new Door(a * C + 2, m.z0, true, Way.GAP)); if (m.b1 < N - 1 && node[a][m.b1 + 1] == -1) can.add(new Door(a * C + 2, m.z1, true, Way.GAP)); }
        for (int b = m.b0; b <= m.b1; b++) { if (m.a0 > 0 && node[m.a0 - 1][b] == -1) can.add(new Door(m.x0, b * C + 2, false, Way.GAP)); if (m.a1 < N - 1 && node[m.a1 + 1][b] == -1) can.add(new Door(m.x1, b * C + 2, false, Way.GAP)); }
        if (!can.isEmpty()) doors.add(can.get(r.nextInt(can.size())));
    }

    private void way(Door d) {
        doors.add(d);
        int from = d.way == Way.OPEN || d.way == Way.BLOCKED || d.way == Way.DOUBLE ? -1 : 0, to = d.way == Way.DOUBLE ? 0 : -from;
        for (int q = from; q <= to; q++) {
            int x = d.ns ? d.x + q : d.x, z = d.ns ? d.z : d.z + q;
            wall[x][z] = d.way == Way.BLOCKED;
            for (int s = -2; s <= 2; s++) { int kx = d.ns ? x : x + s, kz = d.ns ? z + s : z; if (kx >= 0 && kz >= 0 && kx < S && kz < S) keep[kx][kz] = true; }
        }
    }

    // ------------------------------------------------------------------ the doors that say EXIT

    private void exits() {
        if (entrance(i, j)) return;
        for (int c = 0; c < 4; c++) {
            int d = dice(EXIT_IN, seed, i, j, c, 0xE817);
            if (d < 0 || d > FAKES) continue;
            Exit e = spot(c, d == 0);
            if (e != null) exits.add(e);
        }
    }

    /** A blank bit of hall wall in one quarter of the area, solid behind, with no way through near it. */
    private Exit spot(int c, boolean real) {
        List<Exit> can = new ArrayList<>();
        for (int a = c % 2 * 8; a < c % 2 * 8 + 8; a++) for (int b = c / 2 * 8; b < c / 2 * 8 + 8; b++) {
            if (node[a][b] != -1) continue;
            for (int f = 0; f < 4; f++) {
                if ((open[a][b] >> f & 1) != 0) continue;
                int na = a + DX[f], nb = b + DZ[f];
                if (na < 0 || nb < 0 || na >= N || nb >= N || node[na][nb] != -2) continue;    // (what is behind it has to be this area's own solid ground)
                can.add(new Exit(a * C + 2 + 2 * DX[f], b * C + 2 + 2 * DZ[f], f, real));
            }
        }
        return can.isEmpty() ? null : can.get(Math.floorMod(mix(seed, i, j, c, 0xE818), can.size()));
    }

    // ------------------------------------------------------------------ for whoever wants to know

    /** The room at a cell, or null in a hall (or in a wall). */
    public Room at(int x, int z) { int n = node[Math.floorMod(x, S) / C][Math.floorMod(z, S) / C]; return n >= 0 ? rooms.get(n) : null; }

    /** The cells that can be walked from one, as far as this area goes. */
    public boolean[][] reach(int x, int z) {
        boolean[][] seen = new boolean[S][S];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        if (!wall[x][z]) { seen[x][z] = true; q.add(new int[]{x, z}); }
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int f = 0; f < 4; f++) {
                int a = c[0] + DX[f], b = c[1] + DZ[f];
                if (a >= 0 && b >= 0 && a < S && b < S && !wall[a][b] && !seen[a][b]) { seen[a][b] = true; q.add(new int[]{a, b}); }
            }
        }
        return seen;
    }

    /** One letter a cell, for looking at. */
    public String draw() {
        StringBuilder s = new StringBuilder();
        for (int z = 0; z < S; z++) { for (int x = 0; x < S; x++) { Room m = at(x, z); s.append(wall[x][z] ? '#' : m == null ? '.' : "hPLlDmMKPBSEFC".charAt(m.kind.ordinal())); } s.append('\n'); }
        return s.toString();
    }
}
