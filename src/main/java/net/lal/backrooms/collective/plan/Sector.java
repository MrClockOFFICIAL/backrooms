package net.lal.backrooms.collective.plan;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/**
 * One sector: 256 blocks square, one kind of area, all three layers. Its main level hangs on a grid of lines 16 apart, which run on
 * from sector to sector, so a way across an edge always meets one. Streets come in by a gate on each side and meet in the middle.
 */
final class Sector {
    static final int N = Gen.LINES, UNDER = Gen.UNDER, MAIN = Gen.MAIN, UPPER = Gen.UPPER, TOP = Vox.HIGH - 1;
    private static final int[] DX = Gen.DX, DZ = Gen.DZ;

    /** A piece of it, and the ground it touches: only the pieces that reach a cell are drawn for it. Earlier ones first. */
    private record Piece(int order, int x0, int z0, int x1, int z1, Consumer<Vox> draw) {}

    final Gen g;
    final int sx, sz, ox, oz;
    final Gen.Area area;
    final boolean unsafe;
    private final List<Piece> pieces = new ArrayList<>();
    /** Main-level crossings of the lines that are in use, and the ways from each to the next one east and south: 0 none, 1 a corridor, 2 the street. */
    final boolean[][] taken = new boolean[N][N];
    private final int[][] east = new int[N][N], south = new int[N][N];
    /** Where the well is (its first line each way), or -1. */
    int wi = -1, wj = -1;
    int[] camp, exit, loop, cylinders, doors, first;
    /** The middle of its great space, for the pictures and the commands: a wall of rooms, a court, a machine hall, an auditorium. */
    int[] great;
    /** Blocks between the lines that are spoken for. */
    private final boolean[][] kept = new boolean[N][N];

    Sector(Gen g, int sx, int sz) {
        this.g = g; this.sx = sx; this.sz = sz;
        ox = sx * Gen.SECTOR; oz = sz * Gen.SECTOR;
        area = g.area(sx, sz);
        unsafe = Gen.unit(Gen.hash(g.seed, sx, sz, 55)) < g.unsafe;
        Random r = rnd(1);
        boolean round = area == Gen.Area.PLAZA && Gen.unit(Gen.hash(g.seed, sx, sz, 77)) < g.landmarks * 2.5;
        if (round) cylinders = new int[]{ox + 128, oz + 128};
        else if (area != Gen.Area.VOID && area != Gen.Area.HALL && Gen.unit(Gen.hash(g.seed, sx, sz, 57)) < g.wells) well(r);
        if (area == Gen.Area.VOID) theVoid(r);
        else {
            tunnels(rnd(2));
            switch (area) {
                case HALL -> hall(r);
                case PLAZA -> { if (round) cylinders(); else plaza(r); lattice(r, Look.CORRIDOR); }
                case CISTERN -> { cistern(r); lattice(r, Look.DAMP); }
                case DARK -> lattice(r, Look.DARK);
                case WARD -> lattice(r, Look.WARD);
                case INSTITUTION -> lattice(r, Look.INSTITUTION);
                case COPIES -> lattice(r, Look.COPY);
                case HOUSING -> lattice(r, Look.FLATS);
                case MACHINES -> lattice(r, Look.WORKS);
                case ARCHIVE -> lattice(r, Look.ARCHIVE);
                default -> lattice(r, Look.CORRIDOR);
            }
        }
        since();
        pieces.sort(java.util.Comparator.comparingInt(Piece::order));
    }

    Random rnd(int salt) { return new Random(Gen.hash(g.seed, sx, sz, 9000 + salt)); }

    void draw(Vox v) {
        v.clip(ox, oz, ox + 255, oz + 255);
        if (v.ax > v.bx || v.az > v.bz) return;
        for (Piece p : pieces) if (p.x0 <= v.bx && p.x1 >= v.ax && p.z0 <= v.bz && p.z1 >= v.az) p.draw.accept(v);
        v.clip(v.x0, v.z0, v.x0 + v.X - 1, v.z0 + v.Z - 1);
    }

    void piece(int order, int x0, int z0, int x1, int z1, Consumer<Vox> d) { pieces.add(new Piece(order, x0, z0, x1, z1, d)); }

    /** Daylight over a stretch of ground, a point of it every so often. */
    void glow(int y, int step, int level, int x0, int z0, int x1, int z1) {
        piece(50, x0, z0, x1, z1, v -> { for (int x = x0 + step / 2 - (x1 - x0 < step ? step / 2 : 0); x <= x1; x += step) for (int z = z0 + (z1 - z0 < step ? 0 : step / 2); z <= z1; z += step) v.put(x, y, z, Mat.GLOW, level); });
    }

    /** Where a line runs, in the world. */
    int lx(int i) { return ox + 8 + 16 * i; }

    int lz(int j) { return oz + 8 + 16 * j; }

    private static int opp(int d) { return d + 2 & 3; }

    // ---------------------------------------------------------------- the main level: corridors, streets, rooms

    enum Look {
        CORRIDOR(Pal.CORRIDOR, 3, 4, .62), DAMP(Pal.DAMP, 3, 5, .35), DARK(Pal.DARK, 2, 6, .45), WARD(Pal.WARD, 5, 6, .55), INSTITUTION(Pal.INSTITUTION, 4, 5, .85),
        COPY(Pal.COPY, 3, 4, .93), FLATS(Pal.FLATS, 3, 4, .3), WORKS(Pal.WORKS, 4, 6, .4), ARCHIVE(Pal.ARCHIVE, 3, 5, .85);

        final Pal pal;
        final int wide, high;
        final double rooms;

        Look(Pal p, int w, int h, double r) { pal = p; wide = w; high = h; rooms = r; }
    }

    void take(int i0, int j0, int i1, int j1) { for (int i = i0; i <= i1; i++) for (int j = j0; j <= j1; j++) if (i >= 0 && j >= 0 && i < N && j < N) taken[i][j] = true; }

    private boolean free(int i0, int j0, int i1, int j1) {
        for (int i = i0; i <= i1; i++) for (int j = j0; j <= j1; j++) if (i < 0 || j < 0 || i >= N || j >= N || taken[i][j]) return false;
        return true;
    }

    /** Free, and the crossings left over would still all hang together without it. */
    boolean spare(int i0, int j0, int i1, int j1) {
        if (!free(i0, j0, i1, j1)) return false;
        boolean[][] gone = new boolean[N][N];
        int left = 0, si = -1, sj = -1;
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            gone[i][j] = taken[i][j] || i >= i0 && i <= i1 && j >= j0 && j <= j1;
            if (!gone[i][j]) { left++; si = i; sj = j; }
        }
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{si, sj});
        gone[si][sj] = true;
        for (; !q.isEmpty(); left--) {
            int[] c = q.poll();
            for (int d = 0; d < 4; d++) {
                int a = c[0] + DX[d], e = c[1] + DZ[d];
                if (a < 0 || e < 0 || a >= N || e >= N || gone[a][e]) continue;
                gone[a][e] = true;
                q.add(new int[]{a, e});
            }
        }
        return left == 0;
    }

    /** Whether a street runs through any of these crossings. */
    boolean street(int i0, int j0, int i1, int j1) {
        for (int i = i0; i <= i1; i++) for (int j = j0; j <= j1; j++) if (onStreet(i, j)) return true;
        return false;
    }

    private boolean onStreet(int i, int j) {
        int gn = g.gate(sx, sz, 0), ge = g.gate(sx, sz, 1), gs = g.gate(sx, sz, 2), gw = g.gate(sx, sz, 3);
        return i == gn && j <= 7 || i == gs && j >= 7 || j == gw && i <= 7 || j == ge && i >= 7                 // straight in from the gates
                || j == 7 && i >= Math.min(7, Math.min(gn, gs)) && i <= Math.max(7, Math.max(gn, gs))              // and along the two middle lines
                || i == 7 && j >= Math.min(7, Math.min(gw, ge)) && j <= Math.max(7, Math.max(gw, ge));
    }

    private void lattice(Random r, Look k) {
        look = k;
        stairs(r, k);
        wayOut(rnd(3), k);
        noTop(rnd(4), k);
        if (k == Look.CORRIDOR && area == Gen.Area.CORRIDORS && Gen.unit(Gen.hash(g.seed, sx, sz, 77)) < g.landmarks) hallOfDoors(rnd(5));
        if (area.ordinal() >= Gen.Area.COPIES.ordinal()) new Places(this).all(r, k);
        else chambers(r, k);
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            if (taken[i][j]) continue;
            if (i + 1 < N && !taken[i + 1][j] && onStreet(i, j) && onStreet(i + 1, j) && (j == 7 || j == g.gate(sx, sz, 3) && i < 7 || j == g.gate(sx, sz, 1) && i >= 7)) east[i][j] = 2;
            if (j + 1 < N && !taken[i][j + 1] && onStreet(i, j) && onStreet(i, j + 1) && (i == 7 || i == g.gate(sx, sz, 0) && j < 7 || i == g.gate(sx, sz, 2) && j >= 7)) south[i][j] = 2;
        }
        grow(r, k);
        int a = (k.wide - 1) / 2, b = k.wide / 2;
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            if (east[i][j] != 0) way(lx(i), lz(j), lx(i + 1), lz(j), east[i][j] == 2, k);
            if (south[i][j] != 0) way(lx(i), lz(j), lx(i), lz(j + 1), south[i][j] == 2, k);
        }
        edges(k);
        chalk(rnd(6), k);
        firstRoom(rnd(12));
        camp(rnd(7), k);
        rooms(r, k, a, b);
    }

    private Look look;
    /** From each crossing, the way the chalk points (-1 none), once it's been drawn. */
    private int[][] to;

    /** What was built later on. It goes in last, and nothing already there is worked out any differently for it. */
    private void since() {
        for (int[] c : g.changes(sx, sz)) {
            int i = c[1], j = c[2], x = lx(i), z = lz(j), a = (look.wide - 1) / 2, b = look.wide / 2;
            boolean e = c[3] == 1;
            switch (c[0]) {
                case Gen.OPEN -> { (e ? east : south)[i][j] = 1; way(x, z, e ? lx(i + 1) : x, e ? z : lz(j + 1), false, look); }
                case Gen.CLOSE -> {
                    (e ? east : south)[i][j] = 0;
                    if (e) piece(45, x + 7, z - a, x + 9, z + b, v -> v.rock(x + 7, MAIN + 1, z - a, x + 9, MAIN + look.high, z + b));
                    else piece(45, x - a, z + 7, x + b, z + 9, v -> v.rock(x - a, MAIN + 1, z + 7, x + b, MAIN + look.high, z + 9));
                }
                default -> { kept[i][j] = true; new Places(this).copied(x + 4, z + 4, MAIN, c[3], 9, 9, Gen.hash(g.seed, x, z, 88), 8); }
            }
        }
    }

    List<int[]> could(int i, int j) {
        List<int[]> out = new ArrayList<>();
        if (look == null || first != null || i < 0 || j < 0 || i >= N - 1 || j >= N - 1 || taken[i][j]) return out;
        Vox v = g.vox(lx(i) - 2, lz(j) - 2, lx(i) + 18, lz(j) + 18);
        for (int way = 1; way <= 2; way++) {
            int a = way == 1 ? i + 1 : i, b = way == 1 ? j : j + 1, now = (way == 1 ? east : south)[i][j];
            if (taken[a][b]) continue;
            if (now == 0) {
                boolean rock = true;
                for (int t = 6; t <= 10 && rock; t++) for (int q = -2; q <= 3 && rock; q++) for (int y = MAIN; y <= MAIN + look.high + 1; y++) if (v.isOpen(lx(i) + (way == 1 ? t : q), y, lz(j) + (way == 1 ? q : t))) { rock = false; break; }
                if (rock) out.add(new int[]{Gen.OPEN, i, j, way});
            } else if (now == 1 && to[i][j] != (way == 1 ? 1 : 2) && to[a][b] != (way == 1 ? 3 : 0) && round(i, j, a, b)) {
                boolean plain = true;                                                      // no doorway where the wall would go
                for (int t = 6; t <= 10; t++) for (int q : new int[]{-(look.wide - 1) / 2 - 1, look.wide / 2 + 1}) plain &= !v.isOpen(lx(i) + (way == 1 ? t : q), MAIN + 1, lz(j) + (way == 1 ? q : t));
                if (plain) out.add(new int[]{Gen.CLOSE, i, j, way});
            }
        }
        if (!kept[i][j] && !taken[i + 1][j] && !taken[i][j + 1] && !taken[i + 1][j + 1]) {
            boolean rock = true;
            for (int x = 3; x <= 13 && rock; x++) for (int z = 3; z <= 13 && rock; z++) for (int y = MAIN; y <= MAIN + 5; y++) if (v.isOpen(lx(i) + x, y, lz(j) + z)) { rock = false; break; }
            int[] sides = {east[i][j], south[i + 1][j], east[i][j + 1], south[i][j]};
            if (rock) for (int d = 0; d < 4; d++) if (sides[d] == 1) out.add(new int[]{Gen.ROOM, i, j, d});
        }
        return out;
    }

    /** Whether there's another way round between two neighbouring crossings. */
    private boolean round(int i, int j, int a, int b) {
        boolean[][] seen = new boolean[N][N];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        q.add(new int[]{i, j});
        seen[i][j] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            if (c[0] == a && c[1] == b) return true;
            for (int d = 0; d < 4; d++) {
                int x = c[0] + DX[d], z = c[1] + DZ[d];
                if (x < 0 || z < 0 || x >= N || z >= N || seen[x][z] || at(c[0], c[1], d) == 0 || c[0] == i && c[1] == j && x == a && z == b) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        return false;
    }

    /** Joins every free crossing to the rest: a spanning tree that likes long straight runs, and some loops so it isn't all dead ends. */
    private void grow(Random r, Look k) {
        int[] root = new int[N * N];
        for (int i = 0; i < root.length; i++) root[i] = i;
        double[] rowLike = new double[N], colLike = new double[N];
        for (int i = 0; i < N; i++) { rowLike[i] = .35 + r.nextDouble(); colLike[i] = .35 + r.nextDouble(); }
        record E(double w, int i, int j, boolean e) {}
        List<E> all = new ArrayList<>();
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            if (taken[i][j]) continue;
            if (i + 1 < N && !taken[i + 1][j]) all.add(new E(east[i][j] == 2 ? -1 : r.nextDouble() * rowLike[j], i, j, true));
            if (j + 1 < N && !taken[i][j + 1]) all.add(new E(south[i][j] == 2 ? -1 : r.nextDouble() * colLike[i], i, j, false));
        }
        all.sort(java.util.Comparator.comparingDouble(E::w));
        for (E e : all) {
            int p = find(root, e.i * N + e.j), q = find(root, e.e ? (e.i + 1) * N + e.j : e.i * N + e.j + 1);
            boolean join = p != q;
            if (join) root[p] = q;
            if (!join && r.nextDouble() > .13) continue;
            int[][] w = e.e ? east : south;
            if (w[e.i][e.j] == 0) w[e.i][e.j] = 1;
        }
    }

    private static int find(int[] root, int i) {
        while (root[i] != i) i = root[i] = root[root[i]];
        return i;
    }

    private void way(int x0, int z0, int x1, int z1, boolean street, Look k) {
        int w = street ? 9 : k.wide, h = street ? 12 : k.high, a = (w - 1) / 2, b = w / 2;
        boolean alongX = z0 == z1;
        Pal p = street ? Pal.STREET : k.pal;
        if (street) piece(12, x0 - a, z0 - a, x1 + b, z1 + b, v -> v.open(x0 - a, MAIN + 1, z0 - a, x1 + b, MAIN + h, z1 + b, p));
        else piece(11, x0 - a, z0 - a, x1 + b, z1 + b, v -> v.dig(x0 - a, MAIN + 1, z0 - a, x1 + b, MAIN + h, z1 + b, p));
        if (street) streetFittings(x0, z0, x1, z1, alongX);
        else lights(x0, z0, x1, z1, alongX, k);
    }

    private void lights(int x0, int z0, int x1, int z1, boolean alongX, Look k) {
        long ph = Gen.hash(g.seed, x0 * 2 + (alongX ? 1 : 0), z0, 79);
        if (k != Look.DAMP && Gen.unit(ph) < .42 / g.photoMain) {
            boolean one = (ph & 1) == 0;
            int side = alongX ? one ? 0 : 2 : one ? 3 : 1, out = one ? (k.wide - 1) / 2 : k.wide / 2, t = 5 + (int) (ph >> 1 & 3) * 2;
            photo(alongX ? x0 + t : x0 + DX[side] * out, MAIN + 2, alongX ? z0 + DZ[side] * out : z0 + t, side, ph);
        }
        Random r = new Random(Gen.hash(g.seed, x0, z0, alongX ? 71 : 72));
        double u = r.nextDouble();
        boolean on = switch (k) { case DARK -> u < .16; case DAMP -> u < .5; case CORRIDOR, COPY, FLATS -> u < .8; case WORKS -> u < .7; default -> u < .92; };
        if (!on) return;
        int fail = r.nextInt(unsafe ? 3 : 9) == 0 ? 1 : 0, mx = (x0 + x1) / 2, mz = (z0 + z1) / 2, y = MAIN + k.high;
        int ex = alongX ? 1 : 0, ez = alongX ? 0 : 1;
        piece(40, x0, z0, x1, z1, v -> {
            switch (k) {
                case CORRIDOR, DAMP, DARK, COPY, FLATS -> { for (int d : k == Look.CORRIDOR || k == Look.COPY ? new int[]{-4, 4} : new int[]{0}) under(v, mx + ex * d, y, mz + ez * d, Mat.BULB, fail); }
                case WARD, WORKS, ARCHIVE -> { for (int d = -1; d <= 1; d++) under(v, mx + ex * d, y, mz + ez * d, Mat.STRIP, fail | (alongX ? 0 : 2)); }
                case INSTITUTION -> { for (int d : new int[]{-4, 4}) if (v.isOpen(mx + ex * d, y, mz + ez * d) && !v.isOpen(mx + ex * d, y + 1, mz + ez * d)) v.set(mx + ex * d, y + 1, mz + ez * d, Mat.FLUORESCENT, fail); }
            }
        });
    }

    /** Only where there's a ceiling right above. */
    static void under(Vox v, int x, int y, int z, Mat m, int data) { if (!v.isOpen(x, y + 1, z)) v.put(x, y, z, m, data); }

    /** The wide streets: fins up their walls, a ledge, lamps under it, and pipes and ducts overhead. */
    private void streetFittings(int x0, int z0, int x1, int z1, boolean alongX) {
        int ex = alongX ? 1 : 0, ez = alongX ? 0 : 1, len = 16;
        long h = Gen.hash(g.seed, x0, z0, 73);
        boolean duct = (h & 7) < 3, pipes = (h >> 3 & 3) == 0, lit = (h >> 5 & 7) != 0;
        int l = alongX ? 0 : 3, rr = alongX ? 2 : 1;                                     // the sides: north and south, or west and east
        piece(41, x0 - 4, z0 - 4, x1 + 4, z1 + 4, v -> {
            for (int t = 5; t <= len - 5; t++) {
                int x = x0 + ex * t, z = z0 + ez * t;
                for (int side : new int[]{l, rr}) {
                    int wx = x + DX[side] * 4, wz = z + DZ[side] * 4;
                    if (!v.wall(wx, MAIN + 2, wz, side)) continue;
                    if (v.wall(wx, MAIN + 8, wz, side)) v.put(wx, MAIN + 8, wz, Mat.LEDGE, side);
                    if (t == 5 || t == len - 5) for (int y = MAIN + 1; y < MAIN + 8; y++) v.put(wx, y, wz, Mat.FIN, side);
                    if (t == 8 && lit) v.put(wx, MAIN + 6, wz, Mat.BULKHEAD, side);
                    if (pipes && side == rr && t != 5 && t != len - 5) v.put(wx, MAIN + 7, wz, Mat.PIPES, side);
                }
            }
            if (duct) for (int t = 0; t < len; t++) v.put(x0 + ex * t + (alongX ? 0 : -2), MAIN + 12, z0 + ez * t + (alongX ? -2 : 0), Mat.DUCT, alongX ? 0 : 1);
            if (lit) for (int t = 7; t <= 9; t++) under(v, x0 + ex * t, MAIN + 12, z0 + ez * t, Mat.STRIP, alongX ? 0 : 2);
            // what the tubes give, brought down to where you walk: twelve high, none of it would get there
            if (lit && area == Gen.Area.DARK) for (int t = 4; t <= 12; t += 8) v.put(x0 + ex * t, MAIN + 7, z0 + ez * t, Mat.GLOW, 13);
            else if (lit) { for (int t = 2; t <= 14; t += 4) v.put(x0 + ex * t, MAIN + 5, z0 + ez * t, Mat.GLOW, 14); v.put(x0 + ex * 8, MAIN + 10, z0 + ez * 8, Mat.GLOW, 14); }
        });
        // where it isn't safe, now and then the floor has gone: a barrier either side of it, room to get by, and rungs up out of it
        if (unsafe && (h >>> 11) % 6 == 0) piece(44, x0 - 4, z0 - 4, x1 + 4, z1 + 4, v -> {
            v.open(x0 + 6 * ex - ez, MAIN - 8, z0 + 6 * ez - ex, x0 + 10 * ex + ez, MAIN, z0 + 10 * ez + ex, Pal.TUNNEL);
            for (int y = MAIN - 8; y <= MAIN; y++) v.put(x0 + 6 * ex, y, z0 + 6 * ez, Mat.LADDER, l == 0 ? 3 : 0);
            v.put(x0 + 8 * ex, MAIN - 8, z0 + 8 * ez, Mat.PUDDLE, 0);
            v.put(x0 + 9 * ex + ez, MAIN - 8, z0 + 9 * ez + ex, Mat.DEBRIS, 0);
            for (int t = 4; t <= 12; t += 8) v.put(x0 + t * ex, MAIN + 1, z0 + t * ez, Mat.BARRIER, alongX ? 1 : 0);
        });
    }

    /** The ways across the edges: the street's gate, some smaller ones. Each side builds up to the edge; the next one meets it on the same line. */
    private void edges(Look k) {
        for (int d = 0; d < 4; d++) for (int i = 0; i < N; i++) {
            boolean gate = i == g.gate(sx, sz, d);
            if (!gate && !g.way(sx, sz, d, i)) continue;
            int a = d == 0 || d == 2 ? i : d == 3 ? 0 : N - 1, b = d == 1 || d == 3 ? i : d == 0 ? 0 : N - 1;
            if (taken[a][b]) continue;
            way(lx(a), lz(b), lx(a) + DX[d] * 8, lz(b) + DZ[d] * 8, gate, k, d);
        }
    }

    private void way(int x, int z, int x1, int z1, boolean street, Look k, int d) {
        int w = street ? 9 : 3, h = street ? 12 : 4, a = (w - 1) / 2, b = w / 2;
        int xa = Math.min(x, x1) - (DX[d] == 0 ? a : 0), xb = Math.max(x, x1) + (DX[d] == 0 ? b : 0), za = Math.min(z, z1) - (DZ[d] == 0 ? a : 0), zb = Math.max(z, z1) + (DZ[d] == 0 ? b : 0);
        Pal p = street ? Pal.STREET : k.pal;
        sign(x1, z1, d, a + 1);
        piece(12, xa, za, xb, zb, v -> { if (street) v.open(xa, MAIN + 1, za, xb, MAIN + h, zb, p); else v.dig(xa, MAIN + 1, za, xb, MAIN + h, zb, p); });
    }

    /** Rooms in the blocks between the corridors, each with a doorway onto one that's really there. */
    private void rooms(Random r, Look k, int a, int b) {
        for (int i = 0; i < N - 1; i++) for (int j = 0; j < N - 1; j++) {
            if (r.nextDouble() > k.rooms || kept[i][j]) continue;
            if (taken[i][j] || taken[i + 1][j] || taken[i][j + 1] || taken[i + 1][j + 1]) continue;
            int[] sides = {east[i][j], south[i + 1][j], east[i][j + 1], south[i][j]};         // the corridor on the room's north, east, south and west
            int d = r.nextInt(4);
            for (int t = 0; t < 4 && sides[d] == 0; t++) d = d + 1 & 3;
            if (sides[d] == 0) continue;
            int[] m = new int[4];                                                              // how far in from each line the room may start
            for (int q = 0; q < 4; q++) m[q] = (sides[q] == 2 || onStreet(i, j) || onStreet(i + 1, j) || onStreet(i, j + 1) || onStreet(i + 1, j + 1) ? 5 : (q == 0 || q == 3 ? b : a) + 1) + 1;
            int x0 = lx(i) + m[3], x1 = lx(i + 1) - m[1], z0 = lz(j) + m[0], z1 = lz(j + 1) - m[2];
            if (x1 - x0 < 3 || z1 - z0 < 3) continue;
            if (x1 - x0 > 5 && r.nextInt(3) == 0) x1 -= 1 + r.nextInt(3);
            if (z1 - z0 > 5 && r.nextInt(3) == 0) z1 -= 1 + r.nextInt(3);
            if (k == Look.COPY || k == Look.ARCHIVE) {
                boolean small = m[0] > 4 || m[1] > 4 || m[2] > 4 || m[3] > 4;
                if (small || r.nextInt(12) == 0) continue;
                if (k == Look.COPY) new Places(this).copied(lx(i) + 4, lz(j) + 4, MAIN, d, 9, 9, r.nextLong(), 8);
                else new Places(this).stackRoom(lx(i) + 4, lz(j) + 4, d, r.nextLong());
                continue;
            }
            room(r, k, x0, z0, x1, z1, d, lx(i), lz(j));
        }
    }

    private void room(Random r, Look k, int x0, int z0, int x1, int z1, int d, int cx, int cz) {
        int h = switch (k) { case CORRIDOR -> r.nextInt(7) == 0 ? 9 + r.nextInt(8) : 4; case WARD -> 5; case INSTITUTION -> 5; default -> 4; };
        int at = d == 0 || d == 2 ? x0 + 1 + r.nextInt(x1 - x0 - 1) : z0 + 1 + r.nextInt(z1 - z0 - 1);
        boolean lit = r.nextInt(k == Look.DARK ? 6 : 3) != 0;
        int fail = r.nextInt(6) == 0 ? 1 : 0;
        piece(20, cx, cz, cx + 16, cz + 16, v -> {
            v.dig(x0, MAIN + 1, z0, x1, MAIN + h, z1, k.pal);
            int dx0 = d == 1 ? x1 + 1 : d == 3 ? cx : at, dx1 = d == 1 ? cx + 16 : d == 3 ? x0 - 1 : at, dz0 = d == 2 ? z1 + 1 : d == 0 ? cz : at, dz1 = d == 2 ? cz + 16 : d == 0 ? z0 - 1 : at;
            v.dig(dx0, MAIN + 1, dz0, dx1, MAIN + 2, dz1, k.pal);
        });
        if (lit) piece(40, x0, z0, x1, z1, v -> v.put((x0 + x1) / 2, MAIN + h, (z0 + z1) / 2, k == Look.WARD || k == Look.INSTITUTION ? Mat.STRIP : Mat.BULB, fail));
    }

    /** Great empty rooms, forty blocks across, behind one small door. */
    private void chambers(Random r, Look k) {
        int n = k == Look.CORRIDOR ? 2 : k == Look.DARK || k == Look.DAMP ? 1 : r.nextInt(2);
        for (int t = 0, made = 0; t < 40 && made < n; t++) {
            int i = 1 + r.nextInt(N - 4), j = 1 + r.nextInt(N - 4);
            if (!spare(i, j, i + 2, j + 2) || street(i, j, i + 2, j + 2)) continue;
            int d = r.nextInt(4), ni = d == 1 ? i + 3 : d == 3 ? i - 1 : i + 1, nj = d == 2 ? j + 3 : d == 0 ? j - 1 : j + 1;
            if (ni < 0 || nj < 0 || ni >= N || nj >= N || taken[ni][nj]) continue;
            take(i, j, i + 2, j + 2);
            made++;
            int x0 = lx(i) - 4, z0 = lz(j) - 4, x1 = x0 + 39, z1 = z0 + 39, h = 16 + r.nextInt(16), kind = r.nextInt(4);
            piece(15, x0, z0, x1, z1, v -> {
                v.open(x0, MAIN + 1, z0, x1, MAIN + h, z1, Pal.HALL);
                int mx = x0 + 19, mz = z0 + 19;
                if (kind == 0) v.rock(mx - 4, MAIN + 5, mz - 4, mx + 5, MAIN + h, mz + 5);                      // a block of it hangs from the ceiling, over nothing
                if (kind == 1) for (int x = x0 + 5; x < x1; x += 7) for (int z = z0 + 5; z < z1; z += 7) v.rock(x, MAIN + 1, z, x + 1, MAIN + h, z + 1);
                if (kind == 2) for (int s = 0; s < 4; s++) v.open(x0 + 8 + s * 2, MAIN - s, z0 + 8 + s * 2, x1 - 8 - s * 2, MAIN - s, z1 - 8 - s * 2, Pal.HALL);   // steps down to a flat bottom
                v.fill(mx - 1, MAIN + h + 1, z0 + 2, mx + 2, MAIN + h + 1, z1 - 2, Mat.SKYLIGHT);
            });
            if (r.nextInt(3) != 0) glow(MAIN + 5, 5, 14, x0 + 15, z0 + 2, x0 + 24, z1 - 2);
            tie(ni, nj, d, lx(i), lz(j), 1, 2, k.pal);
        }
    }

    /** A way from a crossing to the edge of something forty across that starts on lines (i, j): it comes from outside, on side {@code d}, on the middle line. */
    private void tie(int ni, int nj, int d, int cx, int cz, int wide, int high, Pal p) {
        int x = lx(ni), z = lz(nj), x0 = Math.min(x, d == 3 ? cx - 4 : d == 1 ? cx + 36 : x), x1 = Math.max(x, d == 1 ? cx + 35 : d == 3 ? cx - 5 : x),
                z0 = Math.min(z, d == 0 ? cz - 4 : d == 2 ? cz + 36 : z), z1 = Math.max(z, d == 2 ? cz + 35 : d == 0 ? cz - 5 : z);
        int w = wide - 1;
        piece(13, x0, z0, x1 + w, z1 + w, v -> v.dig(x0, MAIN + 1, z0, x1 + (DX[d] == 0 ? w : 0), MAIN + high, z1 + (DZ[d] == 0 ? w : 0), p));
    }

    // ---------------------------------------------------------------- up and down

    /** Stairs down to the tunnels, one crossing each; and in a plaza's sector, up to the plaza. */
    private void stairs(Random r, Look k) {
        for (int t = 0, made = 0; t < 60 && made < 3; t++) {
            int i = 1 + 2 * r.nextInt(N / 2), j = 2 + 2 * r.nextInt(N / 2 - 1);
            if (!free(i, j - 1, i, j - 1) || !spare(i, j, i, j) || street(i, j, i, j)) continue;
            take(i, j, i, j);
            made++;
            shaft(i, j, UNDER, MAIN, 6, k.pal);
        }
        if (area != Gen.Area.PLAZA) return;
        for (int t = 0, made = 0; t < 60 && made < 3; t++) {
            int i = 2 + r.nextInt(N - 4), j = 2 + r.nextInt(N - 5);
            if (!free(i, j - 1, i, j - 1) || !spare(i, j, i, j + 1) || street(i, j, i, j + 1)) continue;
            take(i, j, i, j + 1);
            made++;
            shaft(i, j, MAIN, UPPER, 4, k.pal);
        }
    }

    /** Some areas have a way out: a closed stair up to a steel door, with Level 0 behind it. */
    private void wayOut(Random r, Look k) {
        if (r.nextDouble() >= g.exits) return;
        for (int t = 0; t < 60; t++) {
            int i = 1 + r.nextInt(N - 2), j = 2 + r.nextInt(N - 4);
            if (!free(i, j - 1, i, j - 1) || !spare(i, j, i, j) || street(i, j, i, j)) continue;
            take(i, j, i, j);
            exit = new int[]{lx(i), lz(j) - 9};
            shaft(i, j, MAIN, MAIN + 20, 4, k.pal);
            return;
        }
    }

    /** The staircase that turns back into itself: four landings alike, twelve apart; from the third you're on the second again. */
    private void noTop(Random r, Look k) {
        if (r.nextDouble() >= g.loops) return;
        for (int t = 0; t < 60; t++) {
            int i = 1 + r.nextInt(N - 2), j = 2 + r.nextInt(N - 6);
            if (!free(i, j - 1, i, j - 1) || !spare(i, j, i, j + 2) || street(i, j, i, j + 2)) continue;
            take(i, j, i, j + 2);
            int x0 = lx(i) - 1, z0 = lz(j) - 4;
            loop = new int[]{lx(i), z0 + 25};
            piece(18, x0 - 1, z0 - 12, x0 + 3, z0 + 40, v -> {
                v.dig(x0, MAIN + 1, z0 - 12, x0 + 2, MAIN + 3, z0 - 1, k.pal);
                for (int f = 0; f < 4; f++) {
                    int z = z0 + f * 12, y = MAIN + f * 8;
                    v.open(x0, y + 1, z, x0 + 2, y + 4, z + 3, Pal.STAIR);
                    if (f == 3) break;
                    for (int s = 0; s < 8; s++) {
                        v.open(x0, y + s + 2, z + 4 + s, x0 + 2, y + s + 5, z + 4 + s, Pal.STAIR);
                        for (int x = x0; x < x0 + 3; x++) v.set(x, y + 1 + s, z + 4 + s, Mat.STAIRS, 2);
                    }
                }
                for (int f = 0; f < 4; f++) v.put(x0, MAIN + f * 8 + 3, z0 + f * 12 + 1, Mat.BULKHEAD, 3);
                for (int x = x0; x < x0 + 3; x++) v.put(x, MAIN + 17, z0 + 25, Mat.LOOP, 0);
            });
            return;
        }
    }

    /** One straight corridor the length of the area, a door at every other step on both sides. None of them open. */
    private void hallOfDoors(Random r) {
        for (int j = 2 + r.nextInt(3); j < N - 1; j++) {
            boolean ok = true;
            for (int i = 1; i < N - 1; i++) ok &= !taken[i][j] && !(onStreet(i, j) && onStreet(i + 1, j));
            if (!ok) continue;
            for (int i = 1; i < N - 2; i++) east[i][j] = 1;
            int z = lz(j), a = lx(1) + 4, b = lx(N - 2) - 4;
            doors = new int[]{a, z};
            piece(37, a, z - 1, b, z + 1, v -> {
                for (int x = a; x <= b; x += 2) for (int d : new int[]{0, 2}) {
                    int zz = z + DZ[d];
                    if (v.wall(x, MAIN + 1, zz, d) && v.wall(x, MAIN + 2, zz, d)) { v.put(x, MAIN + 1, zz, Mat.DARK_DOOR, d); v.put(x, MAIN + 2, zz, Mat.DARK_DOOR, d); }
                }
            });
            return;
        }
    }

    /** The surveyors' chalk: from ten crossings off, arrows along the way to the door out; and here and there a cross on a corridor that goes nowhere. */
    private void chalk(Random r, Look k) {
        to = new int[N][N];
        for (int[] row : to) java.util.Arrays.fill(row, -1);
        if (exit != null) {
            int i = (exit[0] - ox - 8) / 16, j = (exit[1] - oz + 8) / 16 - 1;
            java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
            q.add(new int[]{i, j, 0});
            to[i][j] = 4;
            while (!q.isEmpty()) {
                int[] c = q.poll();
                for (int d = 0; d < 4; d++) {
                    int a = c[0] + DX[d], b = c[1] + DZ[d];
                    if (a < 0 || b < 0 || a >= N || b >= N || to[a][b] >= 0 || c[2] >= 10) continue;
                    int w = d == 1 ? east[c[0]][c[1]] : d == 2 ? south[c[0]][c[1]] : d == 3 ? east[a][b] : south[a][b];
                    if (w == 0) continue;
                    to[a][b] = opp(d);
                    q.add(new int[]{a, b, c[2] + 1});
                }
            }
            mark(lx(i), lz(j), 2, 3, k, false);
        }
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
            if (taken[i][j]) continue;
            if (to[i][j] >= 0 && to[i][j] < 4) { if (r.nextInt(5) != 0) mark(lx(i), lz(j), to[i][j], -1, k, wide(i, j, to[i][j])); continue; }
            int only = -1, n = 0;
            for (int d = 0; d < 4; d++) if (wide(i, j, d) || at(i, j, d) == 1) { n++; only = d; }
            if (n == 1 && at(i, j, only) == 1 && r.nextInt(4) == 0) mark(lx(i + DX[only]), lz(j + DZ[only]), opp(only), 0, k, false);
        }
    }

    private int at(int i, int j, int d) {
        int a = d == 3 ? i - 1 : i, b = d == 0 ? j - 1 : j;
        return a < 0 || b < 0 ? 0 : d == 1 || d == 3 ? east[a][b] : south[a][b];
    }

    private boolean wide(int i, int j, int d) { return at(i, j, d) == 2; }

    /** A mark on the wall a few steps along from a crossing, on whichever side has a wall there: an arrow that way, or whatever's asked for. */
    private void mark(int x, int z, int d, int what, Look k, boolean street) {
        int w = street ? 9 : k.wide;
        piece(36, x - 7, z - 7, x + 7, z + 7, v -> {
            int t = street ? 7 : 5, sd = (Gen.hash(g.seed, x, z, 75 + d) & 1) == 0 ? d + 1 & 3 : d + 3 & 3, out = sd == 0 || sd == 3 ? (w - 1) / 2 : w / 2;
            int a = x + DX[d] * t + DX[sd] * out, b = z + DZ[d] * t + DZ[sd] * out;
            if (v.wall(a, MAIN + 2, b, sd)) v.put(a, MAIN + 2, b, Mat.CHALK, sd | (what >= 0 ? what : d == (sd + 1 & 3) ? 2 : 1) << 2);
        });
    }

    /** The room everything else in here was copied from, behind an ordinary door off an ordinary corridor. */
    private void firstRoom(Random r) {
        if (!g.blank(sx, sz)) return;
        for (int t = 0; t < 400; t++) {
            int i = 1 + r.nextInt(N - 3), j = 1 + r.nextInt(N - 3);
            if (taken[i][j] || taken[i + 1][j] || taken[i][j + 1] || taken[i + 1][j + 1] || street(i, j, i + 1, j + 1) || east[i][j] != 1 || kept[i][j]) continue;
            kept[i][j] = true;
            int x0 = lx(i) + 4, z0 = lz(j) + 4, x1 = lx(i) + 12, z1 = lz(j) + 12, mx = lx(i) + 8;
            first = new int[]{x0, z0, mx, z0 - 1};
            piece(20, x0, lz(j), x1, z1 + 1, v -> { v.dig(x0, MAIN + 1, z0, x1, MAIN + 4, z1, Pal.HOME); v.dig(mx, MAIN + 1, lz(j), mx, MAIN + 2, z0 - 1, look.pal); });
            piece(35, x0 - 1, z0 - 1, x1 + 1, z1 + 1, v -> {
                v.put(mx, MAIN + 1, z0 - 1, Mat.FIRST_DOOR, 0);
                v.put(mx, MAIN + 2, z0 - 1, Mat.FIRST_DOOR, 4);
                v.fill(mx, MAIN + 3, z0 - 1, mx, MAIN + 4, z0 - 1, Mat.PAPER_HOME);
                new Places(this).theFirst(v, x0, z0);
                for (int e : new int[]{2, 6}) v.put(x0 + e, MAIN + 4, z0 + 4, Mat.GLOW, 14);
            });
            return;
        }
    }

    /** The surveyors' camp, in a room of its own: cots, lanterns, their map, a chest. */
    private void camp(Random r, Look k) {
        if (area == Gen.Area.CISTERN || r.nextDouble() >= g.camps) return;
        for (int t = 0; t < 80; t++) {
            int i = 1 + r.nextInt(N - 3), j = 1 + r.nextInt(N - 3);
            if (taken[i][j] || taken[i + 1][j] || taken[i][j + 1] || taken[i + 1][j + 1] || street(i, j, i + 1, j + 1) || east[i][j] != 1 || kept[i][j]) continue;
            kept[i][j] = true;
            int x0 = lx(i) + 4, z0 = lz(j) + 4, x1 = lx(i) + 12, z1 = lz(j) + 12, mx = lx(i) + 8;
            camp = new int[]{x1, z1 - 1};
            piece(20, x0, lz(j), x1, z1, v -> { v.dig(x0, MAIN + 1, z0, x1, MAIN + 4, z1, k.pal); v.dig(mx, MAIN + 1, lz(j), mx, MAIN + 2, z0 - 1, k.pal); });
            piece(35, x0, z0, x1, z1, v -> {
                for (int c = 0; c < 3; c++) v.put(x0 + c * 3, MAIN + 1, z1, Mat.COT, 2);
                v.put(x0, MAIN + 1, z0, Mat.LANTERN, 0);
                v.put(x1, MAIN + 1, z0 + 1, Mat.LANTERN, 0);
                v.put(x1, MAIN + 2, z0 + 4, Mat.MAP, 1);
                v.put(x0, MAIN + 2, z0 + 4, Mat.NOTE, 3 | 7 << 2);
                v.put(x0 + 2, MAIN + 2, z1, Mat.NOTE, 2);
                v.put(x1, MAIN + 1, z1 - 1, Mat.STASH, 1);
            });
            return;
        }
    }

    /** A closed stair, flights side by side round a wall: its doors, at the bottom and the top, are both on the north, straight at the crossing there. */
    private void shaft(int i, int j, int low, int high, int flights, Pal p) {
        int rise = (high - low) / flights, x0 = lx(i) - 3, z0 = lz(j) - 6, x1 = x0 + 6, z1 = z0 + rise + 5;
        boolean up = high == UPPER, door = high == MAIN + 20;
        piece(18, x0, z0 - 9, x1, z1, v -> {
            v.open(x0, low + 1, z0, x1, high + 4, z1, Pal.STAIR);
            v.fill(x0 + 3, low + 1, z0 + 3, x0 + 3, high, z1 - 3, Mat.BOARD);
            for (int f = 0; f < flights; f++) {
                boolean out = f % 2 == 0;
                int a = out ? x0 : x0 + 4, base = low + f * rise;
                for (int s = 0; s < rise; s++) {
                    int z = out ? z0 + 3 + s : z1 - 3 - s;
                    for (int x = a; x < a + 3; x++) { v.set(x, base + 1 + s, z, Mat.STAIRS, out ? 2 : 0); if (s > 0) v.fill(x, base + s, z, x, base + s, z, Mat.FLOOR); }
                }
                int l0 = out ? z1 - 2 : z0, y = base + rise;                              // the landing it comes to
                if (f < flights - 1) v.fill(x0, y, l0, x1, y, l0 + 2, Mat.FLOOR);
                else v.fill(x0 + 3, y, l0, x1, y, l0 + 2, Mat.FLOOR);
                v.put(x0 + 3, y + 3, out ? z1 : z0, Mat.BULKHEAD, out ? 2 : 0);
            }
            v.fill(x0, high, z0, x0 + 3, high, z0 + 2, Mat.FLOOR);
            v.dig(lx(i) - 1, low + 1, z0 - 9, lx(i) + 1, low + 3, z0 - 1, low == UNDER ? Pal.TUNNEL : p);
            if (door) { v.put(lx(i), high + 1, z0, Mat.EXIT, 0); v.put(lx(i), high + 2, z0, Mat.EXIT_TOP, 0); v.put(lx(i), high + 3, z0, Mat.EMERGENCY, 0); }
            else if (!up) v.dig(lx(i) - 1, high + 1, z0 - 9, lx(i) + 1, high + 3, z0 - 1, p);
        });
        if (up) piece(31, x0 - 1, z0 - 4, x1 + 1, z1 + 1, v -> {                                // it comes out in a hut on the plaza
            v.fill(x0 - 1, UPPER + 1, z0 - 1, x1 + 1, UPPER + 5, z1 + 1, Mat.BOARD);
            v.open(x0, UPPER + 1, z0, x1, UPPER + 4, z1, Pal.STAIR);
            v.open(lx(i) - 1, UPPER + 1, z0 - 4, lx(i) + 1, UPPER + 3, z0 - 1, Pal.STAIR);
            for (int z = z0 + 3; z <= z1 - 3; z++) v.fill(x0, UPPER, z, x0 + 2, UPPER, z, Mat.FLOOR);
            v.put(x0 + 3, UPPER + 3, z1, Mat.BULKHEAD, 2);
        });
    }

    /** A well: a shaft forty blocks square through all three layers, with one long stair round its walls. Open to the sky. */
    private void well(Random r) {
        for (int t = 0; t < 60; t++) {
            int i = 2 + r.nextInt(N - 6), j = 2 + r.nextInt(N - 6);
            if (street(i, j, i + 2, j + 2) || street(i - 1, j + 2, i - 1, j + 2)) continue;
            wi = i; wj = j;
            break;
        }
        if (wi < 0) return;
        take(wi, wj, wi + 2, wj + 2);
        int x0 = lx(wi) - 4, z0 = lz(wj) - 4, x1 = x0 + 39, z1 = z0 + 39;
        piece(16, x0 - 12, z0 - 12, x1 + 12, z1 + 12, v -> {
            if (area != Gen.Area.PLAZA) v.open(x0 - 8, UPPER + 1, z0 - 8, x1 + 8, TOP, z1 + 8, Pal.SKY);
            v.open(x0, UNDER + 1, z0, x1, TOP, z1, Pal.WELL);
            // the gallery on the main level: every side but the south, where the lower stair comes up
            ring(v, x0, z0, 0, MAIN); ring(v, x0, z0, 1, MAIN); ring(v, x0, z0, 3, MAIN);
            v.fill(x0, MAIN, z1 - 3, x0 + 3, MAIN, z1, Mat.SLABS);
            int[] side = {0, 1, 2, 3, 0, 1, 2};
            for (int f = 0, y = UNDER; f < 7; f++) { int up = f < 3 ? 14 : 13; flight(v, x0, z0, side[f], y, up); y += up; }
        });
        for (int y = UNDER + 8; y < UPPER + 12; y += 13) glow(y, 10, Math.min(13, 6 + (y - UNDER) / 13), x0 + 5, z0 + 5, x1 - 5, z1 - 5);
        // in from the corridors, by the middle of three sides, and out of the corner the stair comes up to
        tie(wi + 1, wj - 1, 0, lx(wi), lz(wj), 3, 4, Pal.WELL);
        if (wi + 3 < N) tie(wi + 3, wj + 1, 1, lx(wi), lz(wj), 3, 4, Pal.WELL);
        tie(wi - 1, wj + 1, 3, lx(wi), lz(wj), 3, 4, Pal.WELL);
        int cz = lz(wj + 2) + 1;
        piece(17, lx(wi - 1), cz - 1, x0, cz + 1, v -> v.dig(lx(wi - 1), MAIN + 1, cz - 1, x0 - 1, MAIN + 4, cz + 1, Pal.WELL));
    }

    /** One side of a gallery round a well, four wide, with a rail; the sides meet at the corners. */
    private static void ring(Vox v, int x0, int z0, int d, int y) {
        for (int t = 0; t < 40; t++) for (int w = 0; w < 4; w++) {
            int x = d == 3 ? x0 + w : d == 1 ? x0 + 39 - w : x0 + t, z = d == 0 ? z0 + w : d == 2 ? z0 + 39 - w : z0 + t;
            v.fill(x, y, z, x, y, z, Mat.SLABS);
            if (w == 3 && t > 3 && t < 36) v.put(x, y + 1, z, Mat.RAILING, opp(d));
        }
    }

    /** One side of a well's stair, clockwise: it climbs from its corner, then runs level to the next. */
    private static void flight(Vox v, int x0, int z0, int d, int y, int up) {
        for (int t = 0; t < 40; t++) for (int w = 0; w < 4; w++) {
            int x = d == 0 ? x0 + t : d == 1 ? x0 + 39 - w : d == 2 ? x0 + 39 - t : x0 + w, z = d == 0 ? z0 + w : d == 1 ? z0 + t : d == 2 ? z0 + 39 - w : z0 + 39 - t;
            int s = Math.max(0, Math.min(up, t - 3)), f = y + s;
            if (t < 4) { if (y > UNDER) v.fill(x, y, z, x, y, z, Mat.SLABS); continue; }
            if (s < up) { v.set(x, f, z, Mat.STAIRS, d + 1 & 3); v.fill(x, f - 1, z, x, f - 1, z, Mat.CONCRETE); }
            else if (t - 3 == up) { v.set(x, f, z, Mat.STAIRS, d + 1 & 3); v.fill(x, f - 1, z, x, f - 1, z, Mat.CONCRETE); }
            else v.fill(x, f, z, x, f, z, Mat.SLABS);
            if (w == 3 && t < 36) v.put(x, f + 1, z, Mat.RAILING, opp(d));
            if (w == 0 && t % 12 == 8) v.put(x, f + 4, z, Mat.BULKHEAD, d);
        }
    }

    // ---------------------------------------------------------------- the tunnels

    private void tunnels(Random r) {
        boolean[][] hall = new boolean[N][N];
        int[] root = new int[N * N];
        for (int i = 0; i < root.length; i++) root[i] = i;
        List<int[]> all = new ArrayList<>();
        for (int i = 1; i < N; i += 2) for (int j = 1; j < N; j += 2) { if (i + 2 < N) all.add(new int[]{i, j, 1}); if (j + 2 < N) all.add(new int[]{i, j, 0}); }
        java.util.Collections.shuffle(all, r);
        boolean cis = area == Gen.Area.CISTERN;
        for (int[] e : all) {
            int p = find(root, e[0] * N + e[1]), q = find(root, e[2] == 1 ? (e[0] + 2) * N + e[1] : e[0] * N + e[1] + 2);
            if (p == q && r.nextDouble() > .25 && !cis) continue;
            root[p] = q;
            tunnel(lx(e[0]), lz(e[1]), lx(e[0]) + (e[2] == 1 ? 32 : 0), lz(e[1]) + (e[2] == 1 ? 0 : 32));
        }
        for (int d = 0; d < 4; d++) for (int i = 1; i < N; i += 2) {
            if (!g.tunnel(sx, sz, d, i)) continue;
            int x = d == 1 ? lx(N - 1) : d == 3 ? lx(1) : lx(i), z = d == 2 ? lz(N - 1) : d == 0 ? lz(1) : lz(i), ex = d == 1 ? ox + 255 : d == 3 ? ox : x, ez = d == 2 ? oz + 255 : d == 0 ? oz : z;
            tunnel(Math.min(x, ex), Math.min(z, ez), Math.max(x, ex), Math.max(z, ez));
            if (g.area(sx + DX[d], sz + DZ[d]) == Gen.Area.VOID)                                      // its mouth, high over nothing: a rail across it
                rail(ex, ez, d);
        }
    }

    private void rail(int x, int z, int d) {
        piece(42, x - 2, z - 2, x + 2, z + 2, v -> { for (int w = -2; w <= 2; w++) v.put(x + (DX[d] == 0 ? w : 0), UNDER + 1, z + (DZ[d] == 0 ? w : 0), Mat.RAILING, d); });
    }

    private void tunnel(int x0, int z0, int x1, int z1) {
        boolean alongX = z0 == z1;
        long h = Gen.hash(g.seed, x0, z0, 81);
        long ph = Gen.hash(g.seed, x0 * 2 + (alongX ? 1 : 0), z0, 71);
        if (Gen.unit(ph) < 1.2 / g.photoUnder) {
            int side = alongX ? (ph & 1) == 0 ? 0 : 2 : (ph & 1) == 0 ? 3 : 1, len = Math.max(x1 - x0, z1 - z0), t = 4 + (int) Long.remainderUnsigned(ph >> 3, Math.max(1, len - 7));
            photo(alongX ? x0 + t : x0 + DX[side] * 2, UNDER + 2, alongX ? z0 + DZ[side] * 2 : z0 + t, side, ph);
        }
        int wx = alongX ? 0 : 2, wz = alongX ? 2 : 0;
        piece(10, x0 - 2, z0 - 2, x1 + 2, z1 + 2, v -> v.dig(x0 - 2, UNDER + 1, z0 - 2, x1 + 2, UNDER + 4, z1 + 2, Pal.TUNNEL));
        piece(43, x0 - wx, z0 - wz, x1 + wx, z1 + wz, v -> {
            int side = (h & 1) == 0 ? (alongX ? 0 : 3) : alongX ? 2 : 1;
            for (int t = 3; t <= (alongX ? x1 - x0 : z1 - z0) - 3; t++) {
                int x = alongX ? x0 + t : x0, z = alongX ? z0 : z0 + t;
                int a = x + DX[side] * 2, b = z + DZ[side] * 2;
                if (v.wall(a, UNDER + 4, b, side)) v.put(a, UNDER + 4, b, (h >> 1 & 1) == 0 ? Mat.PIPES : Mat.CABLES, side);
                int o = opp(side), c = x + DX[o] * 2, e = z + DZ[o] * 2;
                if (t % 16 == 8 && (h >> 4 & 3) != 0 && v.wall(c, UNDER + 3, e, o)) v.put(c, UNDER + 3, e, (h >> 6 & 7) == 0 ? Mat.EMERGENCY : Mat.BULKHEAD, o);
            }
        });
    }

    // ---------------------------------------------------------------- the areas that aren't corridors

    /** One hall the size of the sector, pillar after pillar, daylight in slots along the roof, and a gallery down two of its sides. */
    private void hall(Random r) {
        boolean[] on = new boolean[4];
        boolean any = false;
        for (int d = 0; d < 4; d++) any |= on[d] = g.area(sx + DX[d], sz + DZ[d]) == Gen.Area.HALL;
        int x0 = on[3] ? ox : ox + 4, z0 = on[0] ? oz : oz + 4, x1 = on[1] ? ox + 255 : ox + 251, z1 = on[2] ? oz + 255 : oz + 251, h = 38;
        boolean slim = Gen.unit(Gen.hash(g.seed, any ? 0 : sx, any ? 0 : sz, 58)) < .5, alone = !any;
        int gal = r.nextInt(4), g2 = gal + 2 & 3;
        piece(10, ox, oz, ox + 255, oz + 255, v -> {
            v.open(x0, MAIN + 1, z0, x1, MAIN + h, z1, Pal.HALL);
            for (int i = -1; i < N; i++) for (int j = -1; j < N; j++) {
                int x = lx(i) + 6, z = lz(j) + 6;
                v.rock(x, MAIN + 1, z, x + (slim ? 2 : 3), MAIN + h, z + 4);
                if (slim) v.rock(x - 1, MAIN + h - 3, z - 1, x + 3, MAIN + h, z + 5);                  // they widen under the roof
            }
            for (int i = 0; i < N; i++) v.rock(lx(i) - 1, MAIN + h - 2, z0, lx(i) + 1, MAIN + h, z1);       // beams
            for (int j = 1; j < N; j += 3) for (int i = 0; i < N; i++) if (i < N - 1 || on[1]) v.fill(lx(i) + 3, MAIN + h + 1, lz(j) - 1, lx(i) + 13, MAIN + h + 1, lz(j) + 1, Mat.SKYLIGHT);
            if (alone) for (int d : new int[]{gal, g2}) {
                boolean ns = d == 0 || d == 2;
                int a0 = ns ? x0 : d == 3 ? x0 : x1 - 5, a1 = ns ? x1 : d == 3 ? x0 + 5 : x1, b0 = ns ? d == 0 ? z0 : z1 - 5 : z0, b1 = ns ? d == 0 ? z0 + 5 : z1 : z1;
                v.fill(a0, MAIN + 18, b0, a1, MAIN + 19, b1, Mat.BOARD);
                for (int t = 0; t < 248; t++) v.put(ns ? x0 + t : d == 3 ? x0 + 5 : x1 - 5, MAIN + 20, ns ? d == 0 ? z0 + 5 : z1 - 5 : z0 + t, Mat.RAILING, opp(d));
                // a stair up to it along the wall, just past the street's gate (no other way comes in there)
                int st = 14 + 16 * g.gate(sx, sz, d);
                for (int s = 0; s < 19; s++) for (int w = 0; w < 4; w++) {
                    int x = ns ? ox + st + s : d == 3 ? x0 + w : x1 - w, z = ns ? d == 0 ? z0 + w : z1 - w : oz + st + s;
                    v.open(x, MAIN + s + 2, z, x, MAIN + s + 5, z, Pal.HALL);
                    v.set(x, MAIN + 1 + s, z, Mat.STAIRS, ns ? 1 : 2);
                    v.fill(x, MAIN + 1, z, x, MAIN + s, z, Mat.BOARD);
                }
            }
        });
        for (int j = 1; j < N; j += 3) for (int y : new int[]{5, 14, 26}) glow(MAIN + y, y < 26 ? 4 : 7, 15, x0 + 4, lz(j), x1 - 4, lz(j));
        for (int j = 0; j < N; j++) if (j % 3 != 1) glow(MAIN + 5, 7, 8, x0 + 4, lz(j), x1 - 4, lz(j));                 // (and what little of it gets between them)
        for (int d = 0; d < 4; d++) for (int i = 0; i < N; i++) if (!on[d] && (i == g.gate(sx, sz, d) || g.way(sx, sz, d, i))) mouth(d, i, 6, Pal.HALL);
        for (int t = 0, made = 0; t < 40 && made < 3; t++) {                                           // down to the tunnels, in its own block of concrete
            int i = 3 + 2 * r.nextInt(5), j = 4 + 2 * r.nextInt(4);
            if (!free(i, j, i, j)) continue;
            take(i, j, i, j); made++;
            int bx = lx(i) - 4, bz = lz(j) - 7;
            piece(17, bx, bz, bx + 8, bz + 14, v -> v.fill(bx, MAIN + 1, bz, bx + 8, MAIN + 6, bz + 14, Mat.BOARD));
            shaft(i, j, UNDER, MAIN, 6, Pal.HALL);
        }
    }

    /** The area's number, on the wall as you come in: {@code out} is how far from the middle the wall is. */
    private void sign(int x1, int z1, int d, int out) {
        int sd = (int) (Gen.hash(g.seed, x1, z1, 74) & 1) == 0 ? d + 1 & 3 : d + 3 & 3, x = x1 - DX[d] * 4 + DX[sd] * (out - 1), z = z1 - DZ[d] * 4 + DZ[sd] * (out - 1);
        if (g.blank(sx, sz)) return;                                                    // (nothing on these walls: that is how you know)
        piece(39, x, z, x, z, v -> { if (v.wall(x, MAIN + 3, z, sd)) v.put(x, MAIN + 3, z, Mat.SIGN, sd | Gen.code(sx, sz) << 2); });
    }

    /** Her photograph, in its frame: one of five, and very rarely the other one. */
    private void photo(int x, int y, int z, int d, long h) {
        int which = Long.remainderUnsigned(h >> 7, 200) == 0 ? 5 : (int) Long.remainderUnsigned(h >> 17, 5);
        piece(38, x, z, x, z, v -> { if (v.wall(x, y, z, d)) v.put(x, y, z, Mat.PHOTO, d | which << 2); });
    }

    /** A way through a hall's own wall on line i of side d. */
    private void mouth(int d, int i, int deep, Pal p) {
        boolean gate = i == g.gate(sx, sz, d);
        int a = gate ? 4 : 1, h = gate ? 12 : 4, x0 = d == 1 ? ox + 256 - deep : d == 3 ? ox : lx(i) - a, x1 = d == 1 ? ox + 255 : d == 3 ? ox + deep - 1 : lx(i) + a,
                z0 = d == 2 ? oz + 256 - deep : d == 0 ? oz : lz(i) - a, z1 = d == 2 ? oz + 255 : d == 0 ? oz + deep - 1 : lz(i) + a;
        piece(12, x0, z0, x1, z1, v -> v.dig(x0, MAIN + 1, z0, x1, MAIN + h, z1, gate ? Pal.STREET : p));
    }

    /** No floor: bridges over grey fog, between towers that come up out of it. */
    private void theVoid(Random r) {
        int cx = lx(7), cz = lz(7), w = 14;
        piece(1, ox, oz, ox + 255, oz + 255, v -> v.open(ox, 0, oz, ox + 255, TOP, oz + 255, Pal.VOID));
        for (int t = 0, made = 0; t < 80 && made < 9; t++) {                                           // towers nobody can get to
            int x = ox + 14 + r.nextInt(215), z = oz + 14 + r.nextInt(215), a = 5 + r.nextInt(9), b = 5 + r.nextInt(9), top = 90 + r.nextInt(80);
            boolean clear = Math.abs(x + a / 2 - cx) > 40 || Math.abs(z + b / 2 - cz) > 40;
            for (int d = 0; d < 4 && clear; d++) {
                int line = d == 0 || d == 2 ? lx(g.gate(sx, sz, d)) : lz(g.gate(sx, sz, d));
                clear = d == 0 || d == 2 ? x + a + 8 < line || x - 8 > line : z + b + 8 < line || z - 8 > line;
            }
            clear &= (z + b + 8 < cz || z - 8 > cz) && (x + a + 8 < cx || x - 8 > cx);
            if (!clear) continue;
            made++;
            long h = r.nextLong();
            piece(3, x, z, x + a, z + b, v -> {
                v.rock(x, 0, z, x + a, top, z + b);
                for (int y = 6; y < top - 3; y += 6) for (int q = 1; q < a; q += 3) if ((h >>> (y + q) % 61 & 7) == 0) { v.fill(x + q, y, z, x + q, y + 1, z, Mat.WINDOW); v.fill(x + q, y, z + b, x + q, y + 1, z + b, Mat.WINDOW); }
            });
        }
        for (int y : new int[]{8, 34, MAIN + 5, MAIN + 33}) glow(y, 12, y < MAIN ? 7 : 11, ox, oz, ox + 255, oz + 255);
        // the tower in the middle, with a walk round it at the bridges' height, ways straight through, and a stair to a second walk
        piece(4, cx - w - 6, cz - w - 6, cx + w + 6, cz + w + 6, v -> {
            v.rock(cx - w, 0, cz - w, cx + w, 150, cz + w);
            for (int y : new int[]{MAIN, MAIN + 28}) {
                v.fill(cx - w - 5, y, cz - w - 5, cx + w + 5, y, cz + w + 5, Mat.SLABS);
                v.rock(cx - w, y, cz - w, cx + w, y, cz + w);
                for (int t = -w - 5; t <= w + 5; t++) { v.put(cx + t, y + 1, cz - w - 5, Mat.RAILING, 0); v.put(cx + t, y + 1, cz + w + 5, Mat.RAILING, 2); v.put(cx - w - 5, y + 1, cz + t, Mat.RAILING, 3); v.put(cx + w + 5, y + 1, cz + t, Mat.RAILING, 1); }
                for (int q = 0; q < 4; q++) v.put(cx + (q == 1 || q == 0 ? w + 5 : -w - 5), y + 1, cz + (q == 1 || q == 2 ? w + 5 : -w - 5), Mat.RAILING, q | 4);
            }
            v.open(cx - 2, MAIN + 1, cz - w, cx + 2, MAIN + 5, cz + w, Pal.STREET);
            v.open(cx - w, MAIN + 1, cz - 2, cx + w, MAIN + 5, cz + 2, Pal.STREET);
            for (int d = 0; d < 4; d++) v.put(cx + DX[d] * 6 + (DX[d] == 0 ? 2 : 0), MAIN + 4, cz + DZ[d] * 6 + (DZ[d] == 0 ? 2 : 0), Mat.BULKHEAD, DX[d] == 0 ? 1 : 2);
        });
        tower(cx + 5, cz - w + 3);
        for (int d = 0; d < 4; d++) {
            int line = g.gate(sx, sz, d), side = d;
            boolean ns = d == 0 || d == 2;
            int lx = lx(line), lz = lz(line);
            // in along the gate's line to beside the middle, then across to the walk
            int ax = ns ? lx : d == 3 ? ox : ox + 255, az = ns ? d == 0 ? oz : oz + 255 : lz, tx = ns ? lx : cx, tz = ns ? cz : lz;
            if (ns && Math.abs(lx - cx) <= w + 5) tz = cz + (d == 0 ? -w - 5 : w + 5);
            if (!ns && Math.abs(lz - cz) <= w + 5) tx = cx + (d == 3 ? -w - 5 : w + 5);
            int bx = tx, bz = tz;
            bridge(ax, az, bx, bz, side);
            if (ns && Math.abs(lx - cx) > w + 5) bridge(bx, bz, cx + (lx < cx ? -w - 5 : w + 5), bz, lx < cx ? 1 : 3);
            if (!ns && Math.abs(lz - cz) > w + 5) bridge(bx, bz, bx, cz + (lz < cz ? -w - 5 : w + 5), lz < cz ? 2 : 0);
            if ((ns ? Math.abs(lx - cx) : Math.abs(lz - cz)) > w + 5) pier(bx, bz);
        }
        for (int d = 0; d < 4; d++) for (int i = 0; i < N; i++) if (g.way(sx, sz, d, i) && i != g.gate(sx, sz, d)) balcony(d, i);
    }

    /** Stairs inside the void's middle tower, from its lower walk to the upper: they open north, onto both. */
    private void tower(int x0, int z0) {
        piece(6, x0, z0 - 4, x0 + 6, z0 + 12, v -> {
            int rise = 7, z1 = z0 + 12;
            v.open(x0, MAIN + 1, z0, x0 + 6, MAIN + 32, z1, Pal.STAIR);
            v.fill(x0 + 3, MAIN + 1, z0 + 3, x0 + 3, MAIN + 28, z1 - 3, Mat.BOARD);
            for (int f = 0; f < 4; f++) {
                boolean out = f % 2 == 0;
                int a = out ? x0 : x0 + 4, base = MAIN + f * rise;
                for (int s = 0; s < rise; s++) for (int x = a; x < a + 3; x++) { int z = out ? z0 + 3 + s : z1 - 3 - s; v.set(x, base + 1 + s, z, Mat.STAIRS, out ? 2 : 0); if (s > 0) v.fill(x, base + s, z, x, base + s, z, Mat.FLOOR); }
                int l0 = out ? z1 - 2 : z0;
                v.fill(x0, base + rise, l0, x0 + 6, base + rise, l0 + 2, Mat.FLOOR);
                v.put(x0 + 3, base + rise + 3, out ? z1 : z0, Mat.BULKHEAD, out ? 2 : 0);
            }
            for (int y : new int[]{MAIN, MAIN + 28}) v.open(x0 + 2, y + 1, z0 - 3, x0 + 4, y + 3, z0 - 1, Pal.STAIR);
        });
    }

    private void bridge(int x0, int z0, int x1, int z1, int dir) {
        boolean alongX = z0 == z1;
        int a = Math.min(x0, x1), b = Math.max(x0, x1), c = Math.min(z0, z1), e = Math.max(z0, z1), wx = alongX ? 0 : 2, wz = alongX ? 2 : 0;
        piece(5, a - wx, c - wz, b + wx, e + wz, v -> { for (int x = a - wx; x <= b + wx; x++) for (int z = c - wz; z <= e + wz; z++) if (v.isOpen(x, MAIN, z) || !v.in(x, MAIN, z)) v.fill(x, MAIN, z, x, MAIN, z, Mat.SLABS); });
        rails(a - wx, c - wz, b + wx, e + wz);
    }

    /** Rails round what there is to walk on, wherever it stops. They come after all the bridges, so none runs across another. */
    private void rails(int a, int c, int b, int e) {
        piece(8, a - 1, c - 1, b + 1, e + 1, v -> {
            for (int x = a; x <= b; x++) for (int z = c; z <= e; z++) {
                if (!v.in(x, MAIN + 1, z) || !v.isOpen(x, MAIN + 1, z)) continue;
                int side = -1, k = v.at(x, MAIN + 1, z);
                for (int d = 3; d >= 0; d--) if (drop(v, x, z, d)) side = drop(v, x, z, d + 1 & 3) ? d | 4 : side < 0 ? d : side;       // (a corner: this side and the next one round)
                if (side >= 0) v.set(x, MAIN + 1, z, Mat.RAILING, side);
                else if (v.put[k] != 0 && Mat.of(v.put[k]) == Mat.RAILING) v.put[k] = 0;
            }
        });
    }

    private boolean drop(Vox v, int x, int z, int d) {
        int nx = x + DX[d], nz = z + DZ[d];
        return nx >= ox && nz >= oz && nx <= ox + 255 && nz <= oz + 255 && v.isOpen(nx, MAIN, nz);
    }

    /** What a corner of the bridges stands on. */
    private void pier(int x, int z) {
        piece(4, x - 3, z - 3, x + 3, z + 3, v -> { v.rock(x - 1, 0, z - 1, x + 1, MAIN - 1, z + 1); v.fill(x - 3, MAIN, z - 3, x + 3, MAIN, z + 3, Mat.SLABS); });
        rails(x - 3, z - 3, x + 3, z + 3);
    }

    /** The data of a rail along both of two sides next to each other. */
    private static int corner(int a, int b) { return (b == (a + 1 & 3) ? a : b) | 4; }

    /** Where a corridor next door comes to the void: a slab to stand on, and a rail. */
    private void balcony(int d, int i) {
        int x = d == 1 ? ox + 255 : d == 3 ? ox : lx(i), z = d == 2 ? oz + 255 : d == 0 ? oz : lz(i);
        piece(6, x - 4, z - 4, x + 4, z + 4, v -> {
            for (int t = -2; t <= 2; t++) for (int q = 0; q < 3; q++) {
                int a = x - DX[d] * q + (DX[d] == 0 ? t : 0), b = z - DZ[d] * q + (DZ[d] == 0 ? t : 0);
                v.fill(a, MAIN, b, a, MAIN, b, Mat.SLABS);
                if (q == 2) v.put(a, MAIN + 1, b, Mat.RAILING, Math.abs(t) < 2 ? opp(d) : corner(opp(d), DX[d] == 0 ? t < 0 ? 3 : 1 : t < 0 ? 0 : 2));
                else if (Math.abs(t) == 2) v.put(a, MAIN + 1, b, Mat.RAILING, DX[d] == 0 ? t < 0 ? 3 : 1 : t < 0 ? 0 : 2);
            }
        });
    }

    /** The plaza on top: paving under a grey sky, cliffs of building all round it, blocks standing about, slots that let daylight down. */
    private void plaza(Random r) {
        int e = 10;
        piece(30, ox, oz, ox + 255, oz + 255, v -> v.open(ox + e, UPPER + 1, oz + e, ox + 255 - e, TOP, oz + 255 - e, Pal.SKY));
        glow(UPPER + 8, 4, 15, ox + e, oz + e, ox + 255 - e, oz + 255 - e);
        for (int t = 0, made = 0; t < 60 && made < 7; t++) {
            int i = 1 + r.nextInt(N - 4), j = 1 + r.nextInt(N - 4), a = 10 + r.nextInt(14), b = 10 + r.nextInt(14), top = UPPER + 12 + r.nextInt(48), x = lx(i) + 4, z = lz(j) + 4;
            if (wi >= 0 && x + a > lx(wi) - 8 && x < lx(wi) + 44 && z + b > lz(wj) - 8 && z < lz(wj) + 44) continue;
            made++;
            long h = r.nextLong();
            boolean stilts = r.nextInt(3) == 0;
            piece(30, x, z, x + a, z + b, v -> {
                v.rock(x, UPPER + 1, z, x + a, top, z + b);
                if (stilts) { v.open(x, UPPER + 1, z, x + a, UPPER + 6, z + b, Pal.SKY); for (int px = x + 1; px < x + a; px += Math.max(4, a - 3)) for (int pz = z + 1; pz < z + b; pz += Math.max(4, b - 3)) v.rock(px, UPPER + 1, pz, px + 1, UPPER + 6, pz + 1); }
                for (int y = UPPER + 9; y < top - 3; y += 5) for (int q = 2; q < a - 1; q += 3) if ((h >>> (y * 3 + q) % 61 & 3) == 0) { v.fill(x + q, y, z, x + q + 1, y + 1, z, Mat.WINDOW); v.fill(x + q, y, z + b, x + q + 1, y + 1, z + b, Mat.WINDOW); }
            });
        }
    }

    /** The other plaza: drums on stalks, standing round steps that go down to a grate. A long way under the grate there's a lamp on. */
    private void cylinders() {
        int e = 10, cx = ox + 128, cz = oz + 128;
        piece(30, ox, oz, ox + 255, oz + 255, v -> v.open(ox + e, UPPER + 1, oz + e, ox + 255 - e, TOP, oz + 255 - e, Pal.SKY));
        glow(UPPER + 8, 4, 15, ox + e, oz + e, ox + 255 - e, oz + 255 - e);
        for (int[] t : new int[][]{{60, 70, 26, 11}, {190, 60, 32, 12}, {70, 190, 22, 10}, {184, 186, 40, 14}, {128, 40, 28, 9}, {38, 128, 34, 9}, {216, 124, 24, 10}, {128, 214, 30, 11}}) {
            int x = ox + t[0], z = oz + t[1], top = UPPER + t[2], big = t[3];
            piece(31, x - big, z - big, x + big, z + big, v -> {
                for (int a = -big; a <= big; a++) for (int b = -big; b <= big; b++) {
                    double q = Math.hypot(a, b);
                    if (q < 4.3) v.rock(x + a, UPPER + 1, z + b, x + a, top, z + b);
                    if (q < big + .3) { v.rock(x + a, top, z + b, x + a, top + 9, z + b); if (q >= big - .8) v.fill(x + a, top + 4, z + b, x + a, top + 5, z + b, (a + b & 3) == 0 ? Mat.DARK : Mat.WINDOW); }
                    if (q < big - 3) v.rock(x + a, top - 9, z + b, x + a, top - 7, z + b);
                }
            });
        }
        kept[7][7] = true;
        piece(32, cx - 24, cz - 24, cx + 24, cz + 24, v -> {
            for (int a = -23; a <= 23; a++) for (int b = -23; b <= 23; b++) {
                double q = Math.hypot(a, b);
                int down = q < 4 ? 8 : q < 22 ? Math.min(7, (int) ((22 - q) / 2) ) : 0;
                if (down > 0) v.open(cx + a, UPPER + 1 - down, cz + b, cx + a, UPPER, cz + b, Pal.SKY);
                if (q >= 22 && q < 23.2 && Math.abs(a) > 3 && Math.abs(b) > 3) v.fill(cx + a, UPPER + 1, cz + b, cx + a, UPPER + 1, cz + b, Mat.CONCRETE);
                // the grate, and the drop under it, through every floor there is
                if (q < 3.3) { v.open(cx + a, 14, cz + b, cx + a, UPPER - 9, cz + b, Pal.WELL); v.fill(cx + a, UPPER - 8, cz + b, cx + a, UPPER - 8, cz + b, Mat.NONE); v.set(cx + a, UPPER - 8, cz + b, Mat.GRATING, 0); }
            }
        });
        underPlaza(cx, cz);
    }

    /** Under the grate, under the tunnels: a small round plaza, dark, ankle deep. One lamp. A ladder. */
    private void underPlaza(int cx, int cz) {
        int f = 4, big = 19;
        piece(9, cx - big, cz - big, cx + big, cz + big, v -> {
            for (int a = -big; a <= big; a++) for (int b = -big; b <= big; b++) {
                double q = Math.hypot(a, b);
                if (q > big + .2) continue;
                v.open(cx + a, f + 1, cz + b, cx + a, q < 4 ? 14 : 13, cz + b, Pal.CISTERN);
                if (q > 6 && q < 16.5) { v.open(cx + a, f, cz + b, cx + a, f, cz + b, Pal.CISTERN); v.set(cx + a, f, cz + b, Mat.WATER, 0); }
                double turn = Math.floorMod((long) Math.round(Math.toDegrees(Math.atan2(b, a))) + 22, 45) - 22;
                if (q > 10.5 && q < 13.2 && Math.abs(turn) * q < 80) v.rock(cx + a, f, cz + b, cx + a, 13, cz + b);
            }
        });
        // down to it from the tunnels' crossing, in a fold of the wall
        int x0 = lx(7) + 3, z0 = lz(7) - 1;
        piece(19, x0 - 4, z0, x0 + 15, z0 + 2, v -> {
            for (int s = 0; s < 14; s++) {
                v.open(x0 + s, UNDER + 1 - s, z0, x0 + s, UNDER + 4 - s, z0 + 2, Pal.CISTERN);
                for (int z = z0; z < z0 + 3; z++) { v.set(x0 + s, UNDER - s, z, Mat.STAIRS, 3); if (UNDER - s - 1 > f) v.fill(x0 + s, f, z, x0 + s, UNDER - s - 1, z, Mat.DAMP); }
            }
        });
        // the lamp that's still on, right under the grate; the ladder, in a slot in the south wall
        piece(44, cx - 3, cz - 3, cx + 3, cz + big + 3, v -> {
            v.put(cx, f + 1, cz, Mat.LANTERN, 0);
            v.open(cx, f + 1, cz + big, cx, 40, cz + big + 1, Pal.CISTERN);
            v.fill(cx, 9, cz + big, cx, 40, cz + big, Mat.DAMP);
            for (int y = f + 1; y < 40; y++) v.put(cx, y, cz + big + 1, Mat.LADDER, 2);
            v.put(cx, 40, cz + big + 1, Mat.WAY_UP, 0);
        });
    }

    /** Down among the tunnels: a dark hall of round columns standing in water, with dry ways across it on the tunnels' lines. */
    private void cistern(Random r) {
        int x0 = ox + 12, z0 = oz + 12, x1 = ox + 243, z1 = oz + 243, floor = UNDER - 4, top = UNDER + 26;
        piece(8, x0, z0, x1, z1, v -> {
            v.open(x0, floor + 1, z0, x1, top, z1, Pal.CISTERN);
            for (int x = Math.max(x0, v.ax); x <= Math.min(x1, v.bx); x++) for (int z = Math.max(z0, v.az); z <= Math.min(z1, v.bz); z++) {
                int mx = Math.floorMod(x - ox - 24, 16) - 8, mz = Math.floorMod(z - oz - 24, 16) - 8, q = mx * mx + mz * mz;
                if (q <= 7) v.rock(x, floor + 1, z, x, top, z);
                else { for (int y = floor + 1; y <= UNDER; y++) v.set(x, y, z, Mat.WATER, 0); if (q <= 16) v.rock(x, top - 2, z, x, top, z); if (q <= 11) v.rock(x, top - 4, z, x, top - 3, z); }
                int tx = Math.floorMod(x - ox - 24 + 16, 32) - 16, tz = Math.floorMod(z - oz - 24 + 16, 32) - 16;
                if (Math.abs(tx) <= 2 || Math.abs(tz) <= 2) { v.fill(x, floor + 1, z, x, UNDER, z, Mat.DAMP); }
            }
        });
        // lamps on some of the columns by the dry ways, and the water with their light on it
        piece(41, x0, z0, x1, z1, v -> {
            for (int a = ox + 32; a < x1 - 8; a += 16) for (int b = oz + 24; b < z1 - 8; b += 32) for (int e = 0; e < 4; e++) {
                boolean across = e < 2;
                int side = (e & 1) == 0 ? 1 : -1, x = across ? a : b - oz + ox + 5 * side, z = across ? b + 5 * side : a - ox + oz;
                int to = across ? side > 0 ? 2 : 0 : side > 0 ? 1 : 3;
                if (x <= x0 || z <= z0 || x >= x1 || z >= z1 || Gen.unit(Gen.hash(g.seed, x, z, 66)) > .8 || !v.wall(x, UNDER + 4, z, to)) continue;
                v.put(x, UNDER + 4, z, Gen.unit(Gen.hash(g.seed, x, z, 67)) < .15 ? Mat.EMERGENCY : Mat.BULKHEAD, to);
            }
        });
        // rounds in the main level's floor to look down through
        for (int t = 0, made = 0; t < 40 && made < 3; t++) {
            int i = 2 + r.nextInt(N - 6), j = 2 + r.nextInt(N - 6);
            if (!spare(i, j, i + 2, j + 2) || street(i, j, i + 2, j + 2)) continue;
            take(i, j, i + 2, j + 2);
            made++;
            int a = lx(i) - 4, b = lz(j) - 4;
            piece(15, a, b, a + 39, b + 39, v -> {
                v.open(a, MAIN + 1, b, a + 39, MAIN + 18, b + 39, Pal.DAMP);
                v.open(a + 8, top - 1, b + 8, a + 31, MAIN, b + 31, Pal.CISTERN);
                for (int k = 8; k < 32; k++) { v.put(a + k, MAIN + 1, b + 7, Mat.RAILING, 2); v.put(a + k, MAIN + 1, b + 32, Mat.RAILING, 0); v.put(a + 7, MAIN + 1, b + k, Mat.RAILING, 1); v.put(a + 32, MAIN + 1, b + k, Mat.RAILING, 3); }
                v.fill(a + 18, MAIN + 19, b + 2, a + 21, MAIN + 19, b + 37, Mat.SKYLIGHT);
                for (int y = UNDER + 3; y < MAIN + 6; y += 9) for (int k = 14; k <= 26; k += 6) for (int q = 14; q <= 26; q += 6) if (v.isOpen(a + k, y, b + q)) v.put(a + k, y, b + q, Mat.GLOW, 14);      // (daylight, down as far as the water)
            });
            for (int d = 0; d < 4; d++) {
                int ni = d == 1 ? i + 3 : d == 3 ? i - 1 : i + 1, nj = d == 2 ? j + 3 : d == 0 ? j - 1 : j + 1;
                if (!taken[ni][nj]) tie(ni, nj, d, lx(i), lz(j), 3, 4, Pal.DAMP);
            }
        }
    }
}
