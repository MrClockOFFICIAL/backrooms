package net.lal.backrooms.maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * A maze of rooms and turning passages, worked out a region (128 x 128 blocks) at a time from the seed alone: what the Studio and the Poolrooms share. No blocks and no game
 * code here.
 *
 * <p>A region is a grid of 32 x 32 nodes, four blocks apart: a node is three blocks of floor, and the block between two nodes is the wall (or the way through it).
 * Rooms are rectangles of nodes; what is left over is filled with a branching passage maze, everything is joined into one tree (rooms take only as many exits as they may),
 * the passages that go nowhere are cut back to the wanted share of dead ends, and a few extra links make loops. Neighbouring regions agree on two or three openings in
 * the wall between them, so they can be built in any order. What the rooms are, and in which order the steps run, is the subclass's.
 */
public abstract class MazeGrid<S extends MazeGrid.Room> {
    public static final int N = 32, STEP = 4, REGION = N * STEP, CELL_NODES = 8;
    /** What is between two nodes. DOORWAY: a one-wide gap; OPEN: the full three; DOOR: something you cannot see through. */
    public static final byte WALL = 0, OPEN = 1, DOORWAY = 2, DOOR = 3;
    /** What a node is, if it is not a room's (rooms are 0 and up). */
    public static final int SOLID = -1, HALL = -2, OLD = -3;

    /** What shapes every plan. */
    public static class Shape {
        public int maxExits = 3, sight = 24;
        public double deadEnds = 0.25, loops = 0.15;
    }

    /** A room: its rectangle of nodes, how many exits it may have, and has. */
    public static class Room {
        public final int id, a, b, w, d;
        public final long salt;
        public int cap, degree;

        protected Room(int id, int a, int b, int w, int d, long salt) {
            this.id = id;
            this.a = a;
            this.b = b;
            this.w = w;
            this.d = d;
            this.salt = salt;
        }

        /** Blocks across, inside the walls. */
        public int wide() {
            return w * STEP - 1;
        }

        public int deep() {
            return d * STEP - 1;
        }
    }

    /** A dead end: the last node, which way its only link lies (0 -x, 1 +x, 2 -z, 3 +z), and how it ends. */
    public record End(int a, int b, int back, int kind) {}

    public static final int[] DX = {-1, 1, 0, 0}, DZ = {0, 0, -1, 1};

    public final int rx, rz;
    public final long seed;
    /** Per node: SOLID, HALL, OLD or the room's index. */
    public final int[][] owner = new int[N][N];
    /** The way through the wall on the low-x side of a node (its own region's west wall for a = 0), and on its low-z side. Index N: the next region's wall. */
    public final byte[][] west = new byte[N + 1][N], north = new byte[N][N + 1];
    public final List<S> spaces = new ArrayList<>();
    public final List<End> ends = new ArrayList<>();
    /** Back corridors: narrower and greyer (the Studio), or whatever the last stretch before a dead end is. */
    public final boolean[][] back = new boolean[N][N];
    /** Unlit passage. */
    public final boolean[][] dark = new boolean[N][N];
    /** For tests. */
    public int links, extra, deadBranches, branches, longestSight;

    protected final Shape shape;
    protected final Random r;
    protected final boolean[][] old;
    protected final int[] comp = new int[N * N];
    /** The ways out of the region: {node a, node b, side}. */
    protected final List<int[]> gates = new ArrayList<>();

    /** @param old which cells of 32 blocks were built before (they are left alone and planned round): 6 x 6, the region's own 4 x 4 with one more all round; or null */
    protected MazeGrid(long seed, int rx, int rz, Shape shape, boolean[][] old, long salt) {
        this.seed = seed;
        this.rx = rx;
        this.rz = rz;
        this.shape = shape;
        this.old = old;
        r = new Random(mix(seed, rx, rz, salt));
        for (int[] o : owner) Arrays.fill(o, SOLID);
        for (int c = 0; c < 16; c++) if (old != null && old[c / 4 + 1][c % 4 + 1]) fill(c / 4 * CELL_NODES, c % 4 * CELL_NODES, CELL_NODES, CELL_NODES, OLD);
    }

    // ------------------------------------------------------------------ what a subclass decides

    /** The way into a room (one of them null), or between two. */
    protected abstract byte opening(S s, S t);

    /** Whether a side of a node of this room may have no way through it unless something would be cut off. */
    protected boolean blocked(S s, int a, int b, int side) {
        return false;
    }

    /** A way through that must never be shut off from view. */
    protected boolean keepOpen(int a, int b, int side) {
        return false;
    }

    /** A room you may see further across than the limit. */
    protected boolean mayBeLong(S s) {
        return false;
    }

    /** Ways that must be there, made before any other. */
    protected void firstLinks() {}

    /** How the n-th dead end ends. */
    protected abstract int endKind(int n);

    /** Whether the passage to a dead end of this kind is a back corridor. */
    protected boolean backWay(int kind) {
        return false;
    }

    protected abstract char letter(S s);

    // ------------------------------------------------------------------ the grid

    public static long mix(long a, long b, long c, long d) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L ^ d * 0x27D4EB2F165667C5L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    /** Whether a cell (0..3, or -1 and 4 for the ones just outside) was built before the redesign. */
    public boolean oldCell(int i, int j) {
        return old != null && old[i + 1][j + 1];
    }

    protected void fill(int a, int b, int w, int d, int v) {
        for (int x = a; x < a + w; x++) for (int z = b; z < b + d; z++) owner[x][z] = v;
    }

    protected boolean free(int a, int b, int w, int d) {
        if (a < 0 || b < 0 || a + w > N || b + d > N) return false;
        for (int x = a; x < a + w; x++) for (int z = b; z < b + d; z++) if (owner[x][z] != SOLID) return false;
        return true;
    }

    public byte get(int a, int b, int side) {
        return switch (side) { case 0 -> west[a][b]; case 1 -> west[a + 1][b]; case 2 -> north[a][b]; default -> north[a][b + 1]; };
    }

    protected void set(int a, int b, int side, byte v) {
        switch (side) {
            case 0 -> west[a][b] = v;
            case 1 -> west[a + 1][b] = v;
            case 2 -> north[a][b] = v;
            default -> north[a][b + 1] = v;
        }
    }

    protected static boolean in(int a, int b) {
        return a >= 0 && b >= 0 && a < N && b < N;
    }

    protected int ways(int a, int b) {
        int n = 0;
        for (int k = 0; k < 4; k++) if (get(a, b, k) != WALL) n++;
        return n;
    }

    protected S space(int a, int b) {
        return in(a, b) && owner[a][b] >= 0 ? spaces.get(owner[a][b]) : null;
    }

    /** Whether you can walk from a node to the next one. */
    public boolean passes(int a, int b, int side) {
        int p = a + DX[side], q = b + DZ[side];
        return in(p, q) && (get(a, b, side) != WALL || (owner[a][b] >= 0 && owner[a][b] == owner[p][q]));
    }

    // ------------------------------------------------------------------ the borders

    /** The openings (nodes along the wall) in the west wall (side 0) or the north wall (side 1) of a region. */
    protected static int[] openings(long seed, int rx, int rz, int side) {
        Random q = new Random(mix(seed, rx, rz, 0x70AD0L + side));
        int n = 2 + q.nextInt(2);
        int[] out = new int[n];
        for (int k = 0; k < n; k++) out[k] = 1 + k * (N - 2) / n + q.nextInt((N - 2) / n - 1);
        return out;
    }

    protected void gate(int a, int b, int side) {
        if (owner[a][b] == OLD) return;
        owner[a][b] = HALL;
        gates.add(new int[]{a, b, side});
        set(a, b, side, DOOR);
    }

    protected void borders(boolean[][] old, List<int[]> mouths) {
        for (int k : openings(seed, rx, rz, 0)) if (old == null || !old[0][k / CELL_NODES + 1]) gate(0, k, 0);
        for (int k : openings(seed, rx + 1, rz, 0)) if (old == null || !old[5][k / CELL_NODES + 1]) gate(N - 1, k, 1);
        for (int k : openings(seed, rx, rz, 1)) if (old == null || !old[k / CELL_NODES + 1][0]) gate(k, 0, 2);
        for (int k : openings(seed, rx, rz + 1, 1)) if (old == null || !old[k / CELL_NODES + 1][5]) gate(k, N - 1, 3);
        if (mouths != null) for (int[] m : mouths) gate(m[0], m[1], m[2]);
    }

    // ------------------------------------------------------------------ passages

    protected void passages() {
        // everything not a room becomes passage, a depth-first maze in each open patch; turns are preferred to going straight on
        for (int[] o : owner) for (int z = 0; z < N; z++) if (o[z] == SOLID) o[z] = HALL;
        boolean[][] seen = new boolean[N][N];
        List<int[]> starts = new ArrayList<>();
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (owner[a][b] == HALL) starts.add(new int[]{a, b});
        Collections.shuffle(starts, r);
        for (int[] s : starts) {
            if (seen[s[0]][s[1]]) continue;
            seen[s[0]][s[1]] = true;
            ArrayDeque<int[]> stack = new ArrayDeque<>();
            stack.push(new int[]{s[0], s[1], -1, 0});
            while (!stack.isEmpty()) {
                int[] c = stack.peek();
                List<Integer> go = new ArrayList<>();
                for (int k = 0; k < 4; k++) {
                    int p = c[0] + DX[k], q = c[1] + DZ[k];
                    if (in(p, q) && owner[p][q] == HALL && !seen[p][q]) go.add(k);
                }
                if (go.isEmpty()) {
                    stack.pop();
                    continue;
                }
                int k = go.get(r.nextInt(go.size()));
                if (k == c[2] && c[3] >= 2 + r.nextInt(3) && go.size() > 1) { go.remove((Integer) k); k = go.get(r.nextInt(go.size())); }
                else if (c[3] < 2 && go.contains(c[2]) && r.nextInt(3) > 0) k = c[2];
                int p = c[0] + DX[k], q = c[1] + DZ[k];
                seen[p][q] = true;
                set(c[0], c[1], k, OPEN);
                stack.push(new int[]{p, q, k, k == c[2] ? c[3] + 1 : 1});
            }
        }
    }

    protected int find(int i) {
        while (comp[i] != i) i = comp[i] = comp[comp[i]];
        return i;
    }

    protected int root(int a, int b) {
        return find(a * N + b);
    }

    protected void link(int a, int b, int side, byte how) {
        set(a, b, side, how);
        S s = space(a, b), t = space(a + DX[side], b + DZ[side]);
        if (s != null) s.degree++;
        if (t != null) t.degree++;
        comp[root(a, b)] = root(a + DX[side], b + DZ[side]);
    }

    /** All the walls between two things that could be opened, shuffled: {a, b, side}. */
    protected List<int[]> walls() {
        List<int[]> out = new ArrayList<>();
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) for (int side = 1; side < 4; side += 2) {
            int p = a + DX[side], q = b + DZ[side];
            if (!in(p, q) || get(a, b, side) != WALL) continue;
            int o = owner[a][b], u = owner[p][q];
            if (o == SOLID || u == SOLID || o == OLD || u == OLD || (o >= 0 && o == u)) continue;
            out.add(new int[]{a, b, side});
        }
        Collections.shuffle(out, r);
        return out;
    }

    /** Whether a room gets one way too many before it gets one in a place it can't be walked into. (Not in plans from before 23 Dec: they must come out as they were.) */
    protected boolean careful() {
        return false;
    }

    protected void join() {
        for (int i = 0; i < comp.length; i++) comp[i] = i;
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) for (int side = 1; side < 4; side += 2) {
            int p = a + DX[side], q = b + DZ[side];
            if (in(p, q) && (get(a, b, side) != WALL || (owner[a][b] >= 0 && owner[a][b] == owner[p][q]))) comp[root(a, b)] = root(p, q);
        }
        firstLinks();
        List<int[]> walls = walls();
        for (int pass = 0; pass < (careful() ? 4 : 3); pass++)                                               // rooms first look for a passage; caps give way only if something would be cut off
            for (int[] w : walls) {
                int p = w[0] + DX[w[2]], q = w[1] + DZ[w[2]];
                S s = space(w[0], w[1]), t = space(p, q);
                if (get(w[0], w[1], w[2]) != WALL || root(w[0], w[1]) == root(p, q)) continue;
                if (pass == 0 && s != null && t != null && r.nextInt(5) > 0) continue;
                if (pass < 2 && ((s != null && s.degree >= s.cap) || (t != null && t.degree >= t.cap))) continue;
                if (pass < (careful() ? 3 : 2) && (blocked(s, w[0], w[1], w[2]) || blocked(t, p, q, w[2] ^ 1))) continue;
                link(w[0], w[1], w[2], opening(s, t));
            }
    }

    protected int[] distances(int a, int b, int limit) {
        int[] dist = new int[N * N];
        Arrays.fill(dist, -1);
        ArrayDeque<Integer> q = new ArrayDeque<>();
        dist[a * N + b] = 0;
        q.add(a * N + b);
        while (!q.isEmpty()) {
            int c = q.poll(), x = c / N, z = c % N;
            if (dist[c] >= limit) continue;
            for (int k = 0; k < 4; k++) {
                int p = x + DX[k], u = z + DZ[k];
                if (!in(p, u) || dist[p * N + u] >= 0 || !passes(x, z, k)) continue;
                dist[p * N + u] = dist[c] + 1;
                q.add(p * N + u);
            }
        }
        return dist;
    }

    protected void loops() {
        // passages first cut back all the way, so a loop joins places that will still be there
        List<int[]> walls = walls();
        int have = spaces.size() + gates.size();
        int want = (int) Math.round(have * shape.loops / Math.max(0.01, 1 - shape.loops) * 3.4);
        for (int[] w : walls) {
            if (extra >= want) break;
            int p = w[0] + DX[w[2]], q = w[1] + DZ[w[2]];
            S s = space(w[0], w[1]), t = space(p, q);
            if ((s != null && s.degree >= s.cap) || (t != null && t.degree >= t.cap)) continue;
            if (blocked(s, w[0], w[1], w[2]) || blocked(t, p, q, w[2] ^ 1)) continue;
            int[] far = distances(w[0], w[1], 18);
            if (far[p * N + q] >= 0) continue;                                              // too close: that would be a hole in a wall, not a way round
            link(w[0], w[1], w[2], opening(s, t));
            extra++;
        }
    }

    // ------------------------------------------------------------------ dead ends

    /** Cuts a dead end back to the last place where the passage branches or meets something. */
    protected void cut(int a, int b) {
        while (owner[a][b] == HALL && ways(a, b) <= 1) {
            int go = -1;
            for (int k = 0; k < 4; k++) if (get(a, b, k) != WALL) go = k;
            owner[a][b] = SOLID;
            if (go < 0) return;
            set(a, b, go, WALL);
            a += DX[go];
            b += DZ[go];
            if (!in(a, b)) return;
            if (owner[a][b] >= 0) { spaces.get(owner[a][b]).degree--; return; }
        }
    }

    protected int chain(int a, int b) {
        int n = 1, from = -1;
        for (; n < 40; n++) {
            int go = -1;
            for (int k = 0; k < 4; k++) if (k != from && get(a, b, k) != WALL) { if (go >= 0) return n - 1; go = k; }
            if (go < 0) return n;
            a += DX[go];
            b += DZ[go];
            from = go ^ 1;
            if (!in(a, b) || owner[a][b] != HALL) return n;
        }
        return n;
    }

    protected void prune(int doors) {
        // a patch of passage that nothing leads to (walled in by old cells) goes altogether
        boolean[] ok = new boolean[N * N];
        for (int[] g : gates) ok[root(g[0], g[1])] = true;
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (owner[a][b] != OLD && !ok[root(a, b)]) {
            for (int k = 0; k < 4; k++) set(a, b, k, WALL);
            owner[a][b] = SOLID;
        }
        List<int[]> leaves = new ArrayList<>();
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (owner[a][b] == HALL && ways(a, b) == 1) leaves.add(new int[]{a, b, chain(a, b)});
        Collections.shuffle(leaves, r);
        leaves.sort((p, q) -> Boolean.compare(q[2] >= 3 && q[2] <= 12, p[2] >= 3 && p[2] <= 12));    // the ones worth walking down are kept first
        int keep = Math.min(leaves.size(), doors);
        while (keep < leaves.size()) {                                                      // how many to keep for the wanted share: try, count, one more
            int[] c = share(leaves.subList(0, keep + 1));
            if (c[0] > shape.deadEnds * c[1] && keep >= doors) break;
            keep++;
        }
        for (int k = keep; k < leaves.size(); k++) cut(leaves.get(k)[0], leaves.get(k)[1]);
        int n = 0;
        for (int k = 0; k < keep; k++) {
            int a = leaves.get(k)[0], b = leaves.get(k)[1];
            if (owner[a][b] != HALL || ways(a, b) != 1) continue;
            int way = 0;
            for (int s = 0; s < 4; s++) if (get(a, b, s) != WALL) way = s;
            int kind = endKind(n);
            n++;
            ends.add(new End(a, b, way, kind));
            if (backWay(kind)) backWay(a, b, way);
        }
    }

    /** The passage back from a dead end to its first branch is a back corridor. */
    protected void backWay(int a, int b, int way) {
        int from = -1;
        for (int n = 0; n < 14; n++) {
            back[a][b] = true;
            int go = -1;
            for (int k = 0; k < 4; k++) if (k != from && get(a, b, k) != WALL) { if (go >= 0) return; go = k; }
            if (go < 0) return;
            a += DX[go];
            b += DZ[go];
            from = go ^ 1;
            if (!in(a, b) || owner[a][b] != HALL || ways(a, b) != 2) return;
        }
    }

    /** With only these dead ends kept: how many stretches of passage end nowhere, and how many there are. */
    protected int[] share(List<int[]> kept) {
        // cut a copy
        int[][] o = new int[N][];
        for (int a = 0; a < N; a++) o[a] = owner[a].clone();
        int[][] deg = new int[N][N];
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (o[a][b] == HALL) deg[a][b] = ways(a, b);
        boolean[][] hold = new boolean[N][N];
        for (int[] k : kept) hold[k[0]][k[1]] = true;
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (o[a][b] == HALL && deg[a][b] <= 1 && !hold[a][b]) q.add(new int[]{a, b});
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (o[c[0]][c[1]] != HALL) continue;
            o[c[0]][c[1]] = SOLID;
            for (int k = 0; k < 4; k++) {
                int p = c[0] + DX[k], u = c[1] + DZ[k];
                if (get(c[0], c[1], k) == WALL || !in(p, u) || o[p][u] != HALL) continue;
                if (--deg[p][u] <= 1 && !hold[p][u]) q.add(new int[]{p, u});
            }
        }
        int halfEnds = 0, dead = 0;
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) {
            if (o[a][b] != HALL) continue;
            if (deg[a][b] == 1) { dead++; halfEnds++; }
            else if (deg[a][b] > 2) halfEnds += deg[a][b];
            for (int k = 0; k < 4; k++) if (get(a, b, k) != WALL && (!in(a + DX[k], b + DZ[k]) || o[a + DX[k]][b + DZ[k]] >= 0)) halfEnds++;
        }
        return new int[]{dead, Math.max(1, halfEnds / 2)};
    }

    // ------------------------------------------------------------------ sightlines

    protected boolean see(int a, int b, int side) {
        int p = a + DX[side], q = b + DZ[side];
        if (!in(p, q)) return false;
        byte g = get(a, b, side);
        return g == OPEN || g == DOORWAY || (owner[a][b] >= 0 && owner[a][b] == owner[p][q]);
    }

    /** Doors are hung where you could otherwise see too far (long halls apart). */
    protected void sightlines() {
        int most = Math.max(2, shape.sight / STEP);
        for (int pass = 0; pass < 2; pass++)
            for (int line = 0; line < N; line++)
                for (int s = 0; s < N; ) {
                    int e = s;
                    while (e < N - 1 && see(pass == 0 ? e : line, pass == 0 ? line : e, pass == 0 ? 1 : 3)) e++;
                    int len = e - s + 1, cutAt = -1;
                    if (len > most) {
                        double best = 1e9;
                        for (int k = s; k < e; k++) {
                            int a = pass == 0 ? k : line, b = pass == 0 ? line : k, side = pass == 0 ? 1 : 3;
                            if (get(a, b, side) == WALL) continue;                          // inside a room
                            double score = Math.abs(k - (s + Math.min(most, len / 2.0) - 1));
                            if (score < best) { best = score; cutAt = k; }
                        }
                    }
                    if (cutAt >= 0 && !(keepOpen(pass == 0 ? cutAt : line, pass == 0 ? line : cutAt, pass == 0 ? 1 : 3))) {
                        set(pass == 0 ? cutAt : line, pass == 0 ? line : cutAt, pass == 0 ? 1 : 3, DOOR);
                        continue;                                                            // look at the first part again
                    }
                    boolean hall = false;
                    int within = 0, run = 1;
                    for (int k = s; k <= e; k++) {
                        S q = space(pass == 0 ? k : line, pass == 0 ? line : k);
                        hall |= q != null && mayBeLong(q);
                        run = q != null && k > s && q == space(pass == 0 ? k - 1 : line, pass == 0 ? line : k - 1) ? run + 1 : 1;
                        within = Math.max(within, run);
                    }
                    if (!hall && len > within) longestSight = Math.max(longestSight, len * STEP);
                    s = e + 1;
                }
    }

    // ------------------------------------------------------------------ for tests

    protected void count() {
        int[] c = share(allLeaves());
        deadBranches = c[0];
        branches = c[1];
        // the graph with every plain stretch of passage counted as one link: its links beyond a tree are the loops
        int v = 0, e2 = 0;
        for (S s : spaces) if (owner[s.a][s.b] == s.id) { v++; }
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) {
            if (owner[a][b] == HALL && ways(a, b) != 2) { v++; e2 += ways(a, b); }
            if (owner[a][b] >= 0) for (int k = 0; k < 4; k++) if (get(a, b, k) != WALL) e2++;
        }
        for (int[] g : gates) if (owner[g[0]][g[1]] == HALL) { v++; e2++; }
        links = e2 / 2;
        extra = Math.max(0, links - (v - 1));
    }

    protected List<int[]> allLeaves() {
        List<int[]> out = new ArrayList<>();
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if (owner[a][b] == HALL && ways(a, b) <= 1) out.add(new int[]{a, b});
        return out;
    }

    /** Whether every room and passage can be walked to from every other (within this region, the ways in from outside aside). */
    public boolean connected() {
        int sa = -1, sb = 0;
        for (int a = 0; a < N && sa < 0; a++) for (int b = 0; b < N && sa < 0; b++) if (owner[a][b] == HALL || owner[a][b] >= 0) { sa = a; sb = b; }
        if (sa < 0) return true;
        int[] dist = distances(sa, sb, 1 << 20);
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) if ((owner[a][b] == HALL || owner[a][b] >= 0) && dist[a * N + b] < 0) return false;
        return true;
    }

    /** A picture in letters, for looking at. */
    public String map() {
        StringBuilder s = new StringBuilder();
        for (int b = 0; b <= N; b++) {
            for (int a = 0; a < N; a++) {
                boolean same = b > 0 && b < N && owner[a][b] >= 0 && owner[a][b] == owner[a][b - 1];
                s.append('#').append(same ? ' ' : switch (north[a][b]) { case WALL -> '#'; case DOOR -> '-'; case DOORWAY -> '.'; default -> ' '; });
            }
            s.append("#\n");
            if (b == N) break;
            for (int a = 0; a <= N; a++) {
                boolean same = a > 0 && a < N && owner[a][b] >= 0 && owner[a][b] == owner[a - 1][b];
                s.append(same ? ' ' : switch (west[a][b]) { case WALL -> '#'; case DOOR -> '|'; case DOORWAY -> '.'; default -> ' '; });
                if (a < N) s.append(owner[a][b] == SOLID ? '#' : owner[a][b] == HALL ? (dark[a][b] ? ':' : back[a][b] ? ',' : ' ') : owner[a][b] == OLD ? 'o' : letter(spaces.get(owner[a][b])));
            }
            s.append('\n');
        }
        return s.toString();
    }
}
