package net.lal.backrooms.level0;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsGenerator;

/**
 * The Open style's walls [BRIEF 28 Dec]: one endless space with walls standing about in it, thick in some places and nearly none in others.
 *
 * <p>They run across the edges between sections as if there were none. So that both sides of an edge get the same ones, the ground is done in pieces that belong to
 * nobody: first a square round every corner where four sections meet, from that corner's own dice; then the strip along each edge, between two corners, from the
 * edge's; and last the middle of the section, which is its own business. Each is done looking only at what is there already.
 */
public final class L0Open {
    private L0Open() {}

    private static final int TILE = BackroomsGenerator.TILE;
    /** How far to either side of an edge its strip goes. */
    static final int PAD = 24;
    static final int FREE = 0, WALL = 1, HALF = 2, LINTEL = 3;

    /** Whether a column (counted from the section's corner; it can be outside) is part of the open space. */
    interface Mask { boolean open(int x, int z); }

    /** A piece of ground being filled: x, z from (ox, oz). */
    static final class Canvas {
        final int ox, oz, w, d;
        final byte[][] b;
        /** Not part of the open space / the wall round it / nothing may be put here / walls along x (1) or along z (2) may not. */
        final boolean[][] shut, skin, keep;
        final byte[][] way;

        Canvas(int ox, int oz, int w, int d, Mask m) {
            this.ox = ox;
            this.oz = oz;
            this.w = w;
            this.d = d;
            b = new byte[w][d];
            shut = new boolean[w][d];
            skin = new boolean[w][d];
            keep = new boolean[w][d];
            way = new byte[w][d];
            boolean[][] open = new boolean[w + 2][d + 2];                    // (each column asked about once: it's the slow part)
            for (int x = 0; x < w + 2; x++) for (int z = 0; z < d + 2; z++) open[x][z] = m.open(ox + x - 1, oz + z - 1);
            for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) shut[x][z] = !open[x + 1][z + 1];
            for (int x = 0; x < w; x++)
                for (int z = 0; z < d; z++)
                    if (!shut[x][z])
                        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (!open[x + 1 + i][z + 1 + j]) skin[x][z] = true;
        }

        boolean in(int x, int z) { return x >= 0 && z >= 0 && x < w && z < d; }

        /** A wall of some kind, whoever's. */
        boolean solid(int x, int z) { return in(x, z) && (shut[x][z] || skin[x][z] || b[x][z] == WALL || b[x][z] == HALF); }

        boolean free(int x, int z) { return in(x, z) && !solid(x, z); }

        void take(Canvas o) {
            for (int x = 0; x < o.w; x++) for (int z = 0; z < o.d; z++) {
                int a = o.ox + x - ox, c = o.oz + z - oz;
                if (in(a, c)) b[a][c] = o.b[x][z];
            }
        }

        void keep(int x0, int z0, int x1, int z1) {
            for (int x = Math.max(0, x0 - ox); x <= Math.min(w - 1, x1 - ox); x++) for (int z = Math.max(0, z0 - oz); z <= Math.min(d - 1, z1 - oz); z++) keep[x][z] = true;
        }
    }

    /** Drops walls into one rectangle of a canvas. {@code gx, gz}: the canvas's corner in the world, for the noise that says how many. */
    static void scatter(Canvas c, int x0, int z0, int x1, int z1, long seed, long gx, long gz, Random r, double amount) {
        int tries = (int) ((x1 - x0 + 1.0) * (z1 - z0 + 1) * 0.13 * amount);
        List<int[]> cells = new ArrayList<>();
        if (tries > 1500 && r.nextInt(Math.max(1, L0Config.get().openSlant)) == 0) slant(c, x0, z0, x1, z1, r);
        for (int t = 0; t < tries; t++) {
            int x = x0 + r.nextInt(x1 - x0 + 1), z = z0 + r.nextInt(z1 - z0 + 1);
            double roll = r.nextDouble();
            boolean alongX = r.nextBoolean(), join = r.nextInt(100) < 62, low = r.nextInt(20) == 0, slot = r.nextInt(30) == 0;
            double k = r.nextDouble();
            int len = k < 0.2 ? 2 + r.nextInt(4) : k < 0.82 ? 6 + r.nextInt(11) : 17 + r.nextInt(25), gap = r.nextInt(100), kind = r.nextInt(100);
            double where = 0.28 + 0.44 * r.nextDouble();
            if (!c.free(x, z) || c.keep[x][z]) continue;
            double thick = L0Style.even(seed, 44, (gx + x) / 42.0, (gz + z) / 42.0);
            if (roll > 0.05 + 0.95 * Math.pow(thick, 2.6)) continue;
            int dx = alongX ? 1 : 0, dz = 1 - dx;
            cells.clear();
            boolean meets = false;
            for (int i = 0; i < 60; i++) {
                int a = x + dx * i, b = z + dz * i;
                if (a > x1 || b > z1) break;
                if (c.solid(a, b)) { meets = true; break; }
                if (c.keep[a][b] || (c.way[a][b] & (alongX ? 1 : 2)) != 0 || beside(c, a, b, dx, dz, slot ? 1 : 3)) break;
                if (i >= len && !join) break;
                if (i >= len + 14) { while (cells.size() > len) cells.removeLast(); break; }
                cells.add(new int[]{a, b});
            }
            if (cells.size() < 2) continue;
            if (!meets) {                                                     // it meets something, or stops well short of it
                int[] e = cells.getLast();
                for (int s = 1; s < 4; s++)
                    if (c.solid(e[0] + dx * s, e[1] + dz * s)) { for (int n = 4 - s; n > 0 && !cells.isEmpty(); n--) cells.removeLast(); break; }
            }
            if (cells.size() < 2) continue;
            if (!c.solid(x - dx, z - dz)) {
                int near = 0;
                for (int s = 2; s < 5 && near == 0; s++) if (c.solid(x - dx * s, z - dz * s)) near = s;
                if (near > 0) for (int n = 4 - near + 1; n > 0 && !cells.isEmpty(); n--) cells.removeFirst();
            }
            if (cells.size() < 2 || bad(c, cells.getFirst(), dx, dz) || bad(c, cells.getLast(), dx, dz)) continue;
            boolean stepped = false, brink = false;                            // (nothing but whole walls over a step in the floor, and no frame over the edge of a section)
            for (int[] p : cells) {
                stepped |= c.way[p[0]][p[1]] != 0;
                brink |= Math.floorMod(c.ox + p[0] + 2, TILE) < 4 || Math.floorMod(c.oz + p[1] + 2, TILE) < 4;
            }
            low &= cells.size() < 14 && !stepped;
            for (int[] p : cells) c.b[p[0]][p[1]] = (byte) (low ? HALF : WALL);
            if (cells.size() >= 9 && !low && gap < 75) {                      // a way through, a little off the middle
                int w = gap < 9 ? 1 : gap < 57 ? 2 : 3, m = (int) (cells.size() * where);
                boolean lintel = w < 3 && kind < 25 && !stepped && !brink;
                for (int i = m; i < m + w && i < cells.size() - 2; i++) c.b[cells.get(i)[0]][cells.get(i)[1]] = (byte) (lintel ? LINTEL : FREE);
            }
        }
    }

    /** Very rarely, a wall that runs at a slant across everything, standing by itself. */
    private static void slant(Canvas c, int x0, int z0, int x1, int z1, Random r) {
        next:
        for (int t = 0; t < 200; t++) {
            int n = 8 + r.nextInt(9), dz = r.nextBoolean() ? 1 : -1, x = x0 + 4 + r.nextInt(Math.max(1, x1 - x0 - n - 8)), z = z0 + 4 + r.nextInt(Math.max(1, z1 - z0 - 8));
            for (int i = 0; i < n; i++) for (int a = -3; a <= 4; a++) for (int b = -3; b <= 3; b++) {
                int p = x + i + a, q = z + dz * i + b;
                if (p < x0 || p > x1 || q < z0 || q > z1 || !c.free(p, q) || c.keep[p][q] || c.way[p][q] != 0
                        || Math.floorMod(c.ox + p + 6, TILE) < 12 || Math.floorMod(c.oz + q + 6, TILE) < 12) continue next;
            }
            for (int i = 0; i < n; i++) c.b[x + i][z + dz * i] = c.b[x + i + 1][z + dz * i] = WALL;
            return;
        }
    }

    /** Another wall right alongside, nearer than {@code room} (now and then a slot a block wide is left between two; never none). */
    private static boolean beside(Canvas c, int x, int z, int dx, int dz, int room) {
        for (int s = 1; s <= room; s++) if (c.solid(x + dz * s, z + dx * s) || c.solid(x - dz * s, z - dx * s)) return true;
        return false;
    }

    /** An end that would stand on a step in the floor. */
    private static boolean bad(Canvas c, int[] p, int dx, int dz) {
        return c.way[p[0]][p[1]] != 0;
    }

    /** Makes sure everything free in a canvas can be walked to from everything else, by opening walls inside the rectangle (never the ones round the open space); and takes away single posts in it. */
    static void join(Canvas c, Random r, int x0, int z0, int x1, int z1) {
        for (int guard = 0; guard < 400; guard++) {
            int[][] id = new int[c.w][c.d];
            List<Integer> size = new ArrayList<>();
            for (int x = 0; x < c.w; x++) for (int z = 0; z < c.d; z++) if (id[x][z] == 0 && c.free(x, z)) size.add(flood(c, id, x, z, size.size() + 1));
            if (size.size() < 2) break;
            List<int[]> best = null;
            double score = 0;
            for (int x = Math.max(1, x0); x <= Math.min(c.w - 2, x1); x++)
                for (int z = Math.max(1, z0); z <= Math.min(c.d - 2, z1); z++) {
                    if (c.b[x][z] != WALL && c.b[x][z] != HALF) continue;
                    for (int axis = 0; axis < 2; axis++) {
                        int ux = axis, uz = 1 - axis;                         // through it
                        int a = id[x - ux][z - uz], b = id[x + ux][z + uz];
                        if (a == 0 || b == 0 || a == b) continue;
                        int small = Math.min(size.get(a - 1), size.get(b - 1));
                        double s = 1e6 - small * 10 + r.nextDouble() * 5;
                        List<int[]> cut = new ArrayList<>();
                        cut.add(new int[]{x, z});
                        int nx = x + uz, nz = z + ux;                         // two wide if it can be
                        if (nx <= x1 && nz <= z1 && c.in(nx, nz) && c.b[nx][nz] == c.b[x][z] && c.free(nx - ux, nz - uz) && c.free(nx + ux, nz + uz)) { cut.add(new int[]{nx, nz}); s += 20; }
                        if (best == null || s > score) { best = cut; score = s; }
                    }
                }
            if (best == null) break;
            for (int[] p : best) c.b[p[0]][p[1]] = FREE;
        }
        tidy(c, x0, z0, x1, z1);
    }

    /** Takes away single posts, and lintels with nothing to hold them. */
    static void tidy(Canvas c, int x0, int z0, int x1, int z1) {
        for (int pass = 0; pass < 2; pass++)
            for (int x = Math.max(1, x0); x <= Math.min(c.w - 2, x1); x++)
                for (int z = Math.max(1, z0); z <= Math.min(c.d - 2, z1); z++)
                    if ((c.b[x][z] == WALL || c.b[x][z] == HALF) && !c.solid(x - 1, z) && !c.solid(x + 1, z) && !c.solid(x, z - 1) && !c.solid(x, z + 1)) c.b[x][z] = FREE;
        for (int x = x0; x <= x1; x++)                                        // a lintel needs a wall at each end of it
            for (int z = z0; z <= z1; z++)
                if (c.b[x][z] == LINTEL && !held(c, x, z, 1, 0) && !held(c, x, z, 0, 1)) c.b[x][z] = FREE;
    }

    private static boolean held(Canvas c, int x, int z, int dx, int dz) {
        int a = 1, b = 1;
        while (c.in(x + dx * a, z + dz * a) && c.b[x + dx * a][z + dz * a] == LINTEL) a++;
        while (c.in(x - dx * b, z - dz * b) && c.b[x - dx * b][z - dz * b] == LINTEL) b++;
        return a + b <= 3 && c.in(x + dx * a, z + dz * a) && c.in(x - dx * b, z - dz * b) && c.b[x + dx * a][z + dz * a] == WALL && c.b[x - dx * b][z - dz * b] == WALL
                && c.free(x + dz, z + dx) && c.free(x - dz, z - dx);
    }

    private static int flood(Canvas c, int[][] id, int x0, int z0, int n) {
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x0, z0});
        id[x0][z0] = n;
        int size = 0;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            size++;
            for (int[] e : DIRS) {
                int x = p[0] + e[0], z = p[1] + e[1];
                if (c.free(x, z) && id[x][z] == 0) { id[x][z] = n; q.add(new int[]{x, z}); }
            }
        }
        return size;
    }

    static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    /** The open space as every section round this one knows it. */
    private static Mask world(long seed, L0Style style, L0Style.Section s) {
        L0Style.Section[] near = new L0Style.Section[9];
        near[4] = s;
        return (x, z) -> {
            int a = Math.floorDiv(x, TILE), b = Math.floorDiv(z, TILE), at = a * 3 + b + 4;
            L0Style.Section o = near[at];
            if (o == null) o = near[at] = L0Style.section(seed, style, s.tx + a, s.tz + b, s.k);
            return o.open(x - a * TILE, z - b * TILE);
        };
    }

    /** Nothing where a stairwell to the Studio comes up. */
    private static Canvas shafts(long seed, L0Style style, L0Style.Section s, Canvas c) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            int[] h = L0Style.section(seed, style, s.tx + a, s.tz + b, s.k).shaft;
            if (h != null) c.keep(a * TILE + h[0] - 8, b * TILE + h[1] - 8, a * TILE + h[0] + 8, b * TILE + h[1] + 8);
        }
        return c;
    }

    /** The square round a corner of the section: (i, j) is 0 or 1 each way. */
    private static Canvas corner(long seed, L0Style style, L0Style.Section s, int i, int j) {
        Canvas c = shafts(seed, style, s, new Canvas(i * TILE - PAD, j * TILE - PAD, 2 * PAD, 2 * PAD, world(seed, style, s)));
        Random r = new Random(L0Tower.hash(seed, s.tx + i, s.tz + j, 62000 + s.k));
        scatter(c, 0, 0, c.w - 1, c.d - 1, seed, (long) s.tx * TILE + c.ox, (long) s.tz * TILE + c.oz, r, 1);
        join(c, r, 0, 0, c.w - 1, c.d - 1);
        return c;
    }

    /** The strip along an edge, with the squares at both its ends. Side 0 west, 1 east, 2 north, 3 south. */
    private static Canvas edge(long seed, L0Style style, L0Style.Section s, int side, List<int[]> keep, Canvas[] corners) {
        boolean alongZ = side < 2;
        int line = side == 1 || side == 3 ? TILE : 0;
        Canvas c = alongZ ? new Canvas(line - PAD, -PAD, 2 * PAD, TILE + 2 * PAD, world(seed, style, s)) : new Canvas(-PAD, line - PAD, TILE + 2 * PAD, 2 * PAD, world(seed, style, s));
        shafts(seed, style, s, c);
        for (int e = 0; e < 2; e++) {
            int i = alongZ ? line / TILE : e, j = alongZ ? e : line / TILE;
            if (corners[i * 2 + j] == null) corners[i * 2 + j] = corner(seed, style, s, i, j);
            c.take(corners[i * 2 + j]);
        }
        for (L0Style.Gate g : L0Style.gates(seed, style, s, side))             // room to walk through the doorways
            if (alongZ) c.keep(line - 5, g.at() - 1, line + 4, g.at() + g.wide()); else c.keep(g.at() - 1, line - 5, g.at() + g.wide(), line + 4);
        for (int[] k : keep) c.keep(k[0], k[1], k[2], k[3]);
        Random r = new Random(L0Tower.hash(seed, 2L * s.tx + (side == 0 ? -1 : side == 1 ? 1 : 0), 2L * s.tz + (side == 2 ? -1 : side == 3 ? 1 : 0), 63000 + s.k));
        int x0 = alongZ ? 0 : 2 * PAD, z0 = alongZ ? 2 * PAD : 0, x1 = alongZ ? c.w - 1 : TILE - 1, z1 = alongZ ? TILE - 1 : c.d - 1;
        scatter(c, x0, z0, x1, z1, seed, (long) s.tx * TILE + c.ox, (long) s.tz * TILE + c.oz, r, 1);
        join(c, r, x0, z0, x1, z1);
        return c;
    }

    /** What stands in a section's own column along one of its edges, where it's open on both sides; -1 where it isn't. */
    static byte[] line(long seed, L0Style style, L0Style.Section s, int side) {
        Canvas c = edge(seed, style, s, side, List.of(), new Canvas[4]);
        byte[] out = new byte[TILE];
        for (int p = 0; p < TILE; p++) {
            int x = (side == 0 ? 0 : side == 1 ? TILE - 1 : p) - c.ox, z = (side == 2 ? 0 : side == 3 ? TILE - 1 : p) - c.oz;
            out[p] = c.shut[x][z] || c.skin[x][z] ? -1 : c.b[x][z];
        }
        return out;
    }

    /** What the section's open space is filled with. */
    static final class Field {
        final byte[][] b = new byte[TILE][TILE];
        final boolean[][] skin = new boolean[TILE][TILE];
        /** Patches of floor up or down: {x0, z0, x1, z1, half-blocks (up or down), how deep each step is, 1 if the ceiling goes up with it}. */
        final List<int[]> steps = new ArrayList<>();
        /** Layouts that turn up again elsewhere: {x0, z0, which}. */
        final List<int[]> repeats = new ArrayList<>();
    }

    /**
     * Fills the open space of a section.
     *
     * @param mine what of the section is open space (the world's own answer, less whatever stands in it)
     * @param over what is over each edge: a section made some other way gets a whole wall
     * @param keep rectangles nothing may be put in: {x0, z0, x1, z1}
     * @param edgeKeep the same, for the strips along the section's edges (only by an older section, which shares nothing with this one)
     */
    static Field field(long seed, L0Style style, L0Style.Section s, Mask mine, int[] over, List<int[]> keep, List<int[]> edgeKeep, Random r) {
        Mask w = world(seed, style, s);
        Canvas c = new Canvas(-PAD, -PAD, TILE + 2 * PAD, TILE + 2 * PAD, (x, z) -> {
            if (x >= 0 && z >= 0 && x < TILE && z < TILE) return mine.open(x, z);
            if (x < 0 && over[0] == L0Plan.OTHER || x >= TILE && over[1] == L0Plan.OTHER || z < 0 && over[2] == L0Plan.OTHER || z >= TILE && over[3] == L0Plan.OTHER) return false;
            return w.open(x, z);
        });
        shafts(seed, style, s, c);
        Canvas[] corners = new Canvas[4];
        for (int side = 0; side < 4; side++) c.take(edge(seed, style, s, side, over[side] == L0Plan.OTHER ? edgeKeep : List.of(), corners));
        for (int[] k : keep) c.keep(k[0], k[1], k[2], k[3]);
        Field f = new Field();
        int a = 2 * PAD, b = TILE - 1;                                       // the middle, in the canvas
        long gx = (long) s.tx * TILE - PAD, gz = (long) s.tz * TILE - PAD;
        // the floors that go up or down a block: first, so that the walls can take notice of the steps
        double open = s.share() * TILE * TILE * L0Config.get().openSplit, got = 0;
        for (int t = 0; t < 2500 && got < open; t++) {
            int size = t < 300 ? 34 : t < 900 ? 22 : 10, pw = 9 + r.nextInt(size), pd = 9 + r.nextInt(size), x0 = a + 2 + r.nextInt(b - a - 2 - pw), z0 = a + 2 + r.nextInt(b - a - 2 - pd), up = s.k > 0 || r.nextInt(5) < 3 ? 1 : -1;
            boolean ok = true;
            for (int x = x0 - 3; x <= x0 + pw + 3 && ok; x++)
                for (int z = z0 - 3; z <= z0 + pd + 3 && ok; z++) ok = !c.in(x, z) || !(c.shut[x][z] || c.skin[x][z] || c.keep[x][z] || c.b[x][z] != FREE);
            for (int[] o : f.steps) ok &= x0 - PAD > o[2] + 5 || x0 + pw - PAD < o[0] - 5 || z0 - PAD > o[3] + 5 || z0 + pd - PAD < o[1] - 5;
            if (!ok) continue;
            int k = r.nextInt(20), high = k < 4 ? 1 : k < 17 || Math.min(pw, pd) < 14 ? 2 : 3, tread = high == 2 && Math.min(pw, pd) >= 16 && r.nextInt(8) == 0 ? 3 : 1, deep = high * tread;
            f.steps.add(new int[]{x0 - PAD, z0 - PAD, x0 + pw - PAD, z0 + pd - PAD, up * high, tread, up > 0 && r.nextInt(5) == 0 ? 1 : 0});
            got += (double) pw * pd;
            for (int x = x0 - 2; x <= x0 + pw + 2; x++)
                for (int z = z0 - 2; z <= z0 + pd + 2; z++) {
                    int ax = Math.min(x - x0, x0 + pw - x), az = Math.min(z - z0, z0 + pd - z);
                    boolean nx = ax <= deep + 1, nz = az <= deep + 1;
                    c.way[x][z] |= (byte) ((nz ? 1 : 0) | (nx ? 2 : 0));       // no wall along a step: only across it
                }
        }
        // now and then, a layout you have been through before [ANSWER 28 Dec: about 1 patch in 15]
        int every = L0Config.get().openRepeat, m = 24;
        if (every > 0)
            for (int x = a; x + m - 1 <= b; x += m)
                for (int z = a; z + m - 1 <= b; z += m) {
                    if (r.nextInt(every) != 0) continue;
                    int which = r.nextInt(4), x0 = x + r.nextInt(3), z0 = z + r.nextInt(3);
                    if (x0 + m - 1 > b || z0 + m - 1 > b) continue;
                    boolean ok = true;
                    for (int i = -3; i < m + 3 && ok; i++) for (int j = -3; j < m + 3 && ok; j++)
                        ok = !c.in(x0 + i, z0 + j) || c.free(x0 + i, z0 + j) && !c.keep[x0 + i][z0 + j] && c.way[x0 + i][z0 + j] == 0;
                    if (!ok) continue;
                    Canvas p = motif(seed, Math.floorDiv(s.tx, 5), Math.floorDiv(s.tz, 5), which);
                    for (int i = 0; i < m; i++) for (int j = 0; j < m; j++) c.b[x0 + i][z0 + j] = p.b[i][j];
                    f.repeats.add(new int[]{x0 - PAD, z0 - PAD, which});
                }
        for (int[] o : f.repeats) c.keep(o[0], o[1], o[0] + m - 1, o[1] + m - 1);
        scatter(c, a, a, b, b, seed, gx, gz, r, 1);
        join(c, r, a, a, b, b);
        tidy(c, PAD + 3, PAD + 3, PAD + TILE - 4, PAD + TILE - 4);
        for (int[] o : f.steps)                                               // where the floor changes, a wall is a wall: no lintels, and no half walls
            for (int x = Math.max(1, o[0] + PAD - 1); x <= o[2] + PAD + 1; x++) for (int z = Math.max(1, o[1] + PAD - 1); z <= o[3] + PAD + 1; z++)
                if (c.b[x][z] == LINTEL || c.b[x][z] == HALF && c.way[x][z] != 0) c.b[x][z] = FREE;
        tidy(c, PAD + 3, PAD + 3, PAD + TILE - 4, PAD + TILE - 4);
        for (int x = 0; x < TILE; x++) for (int z = 0; z < TILE; z++) {
            f.b[x][z] = c.shut[x + PAD][z + PAD] ? FREE : c.b[x + PAD][z + PAD];
            f.skin[x][z] = c.skin[x + PAD][z + PAD];
        }
        return f;
    }

    /** One of the four small layouts that five by five sections share. */
    static Canvas motif(long seed, int bx, int bz, int which) {
        Canvas p = new Canvas(0, 0, 24, 24, (x, z) -> true);
        for (int t = 0; t < 8; t++) {
            Random r = new Random(L0Tower.hash(seed, bx, bz, 64000 + which * 10L + t));
            for (byte[] row : p.b) java.util.Arrays.fill(row, (byte) FREE);
            for (int n = 0; n < 60; n++) scatter(p, 0, 0, 23, 23, seed, bx * 991L + which * 57 + n * 13, bz * 877L + n * 29, r, 0.4);
            join(p, r, 0, 0, 23, 23);
            int n = 0;
            for (byte[] row : p.b) for (byte v : row) if (v == WALL) n++;
            if (n >= 60) break;
        }
        return p;
    }

    // ------------------------------------------------------------------ its lights

    /** The panel over a column (0 none, 1 lit, 2 flickering, 3 missing): one grid over the whole of Level 0, laid without looking at what stands under it; {@code wall}: something does. */
    static int light(long seed, long wx, long wz, int k, boolean wall) {
        if (Math.floorMod(wx, 5) > 1 || Math.floorMod(wz, 4) != 1) return 0;
        double dark = L0Style.even(seed, 45 + 10 * k, wx / 52.0, wz / 52.0), share = L0Config.get().openDark;
        long d = Math.floorMod(L0Tower.hash(seed, Math.floorDiv(wx, 5L), wz, 65000 + k), 1000L);
        if (dark < share) return 0;
        if (dark < share + 0.03) return d < 350 ? 2 : d < 600 ? 0 : 1;         // round the edge of the dark they are going
        // a few next to each other going together, not one here and one there
        if (Math.floorMod(L0Tower.hash(seed, Math.floorDiv(wx, 15L), Math.floorDiv(wz, 12L), 65100 + k), 100L) < 3 && d >= 250) return 2;
        return d < 35 ? 0 : d < 38 ? 2 : d < 42 && !wall ? 3 : 1;
    }

    static boolean dark(long seed, long wx, long wz, int k) {
        return L0Style.even(seed, 45 + 10 * k, wx / 52.0, wz / 52.0) < L0Config.get().openDark;
    }
}
