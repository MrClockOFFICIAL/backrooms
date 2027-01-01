package net.lal.backrooms.lattice;

import java.util.Arrays;

/**
 * What the Lattice is made of, worked out from nothing but where it is. The big lattice (a joint every 48 blocks every way, all the floors of it level with each other, so you can walk it)
 * has beams of many thicknesses and makes: plain, banded, I-shaped, hollow ones held together by bars; some snapped, some gone. Stairs run up some of them to the next floor. In the
 * cells between: nested frames, tilted beams, panels of slats, small lattices, cubes in cubes; and through it all long shafts and, now and then, something enormous, askew.
 *
 * One light, low and hard, from one side of the sky: whatever the big lattice stands in the way of is a shade darker.
 */
public final class LatticePlan {
    public static final int P = Lattice.PERIOD, LOW = Lattice.MIN_Y, HIGH = Lattice.MAX_Y - Lattice.MIN_Y;
    /** What can be at a place. */
    public static final byte AIR = 0, BLACK = 1, WHITE = 2, GRAY = 3, WHITE_SHADE = 4, GRAY_SHADE = 5, SLAT = 6, STAIR = 7;          // (stairs: STAIR + colour (0 white, 1 gray, 2 black) * 4 + facing (0 east, 1 south, 2 west, 3 north))
    private static final int TOP = 12, NEAR = -2, FAR = 14;                                    // a joint: 16 across, its top level with every beam's
    private static final double SX = .5, SY = 1, SZ = .33;                                     // towards the light

    private final int x0, z0;
    private final byte[] d = new byte[256 * HIGH];
    private final int[] memo = new int[1 << 14];
    private final long[] key = new long[1 << 14];

    private LatticePlan(int cx, int cz) {
        x0 = cx * 16;
        z0 = cz * 16;
        Arrays.fill(key, Long.MIN_VALUE);
    }

    /** One 16 x 16 column, all its height: x + 16 z + 256 (y - {@link #LOW}). */
    public static byte[] column(int cx, int cz) {
        LatticePlan p = new LatticePlan(cx, cz);
        p.build();
        return p.d;
    }

    // ------------------------------------------------------------------ numbers

    static long mix(long a, long b, long c, long salt) {
        long h = a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL ^ c * 0x165667B19E3779F9L ^ salt * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 32) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 29) * 0x94D049BB133111EBL;
        return h ^ h >>> 32;
    }

    private static double unit(long h, int i) { return ((h * (2L * i + 1) * 0x9E3779B97F4A7C15L >>> 11) & 0xFFFFFFF) / (double) 0x10000000; }

    // ------------------------------------------------------------------ the big lattice

    /** The stretch of beam that leaves joint (cx, cy, cz) along an axis (0 x, 1 y, 2 z): thickness, colour, make, and where it's gone. */
    private int seg(int axis, int cx, int cy, int cz) {
        long k = ((cx & 0xFFFFFL) << 40) | ((cz & 0xFFFFFL) << 20) | ((cy & 0xFFFL) << 4) | axis;
        int i = (int) (k * 0x9E3779B97F4A7C15L >>> 50);
        if (key[i] == k) return memo[i];
        key[i] = k;
        return memo[i] = beam(axis, cx, cy, cz);
    }

    public static boolean spans(int axis, int cx, int cy, int cz) { int b = beam(axis, cx, cy, cz); return (b >> 15) < P - (FAR - NEAR) + 9; }

    static int beam(int axis, int cx, int cy, int cz) {
        long h = mix(cx, cy, cz, 71 + axis);
        int r = (int) Math.floorMod(h, 100L), wide = axis == 1 ? new int[]{4, 6, 6, 8, 8}[(int) Math.floorMod(h >> 8, 5L)] : new int[]{4, 6, 8, 8, 10, 12, 12, 14}[(int) Math.floorMod(h >> 8, 8L)];
        int colour = 1 + (int) Math.floorMod(h >> 16, 3L), make = (int) Math.floorMod(h >> 24, 8L), from = 0, to = 0;
        make = make < 3 || wide < 6 ? 0 : make < 5 ? 1 : make < 7 || wide < 10 ? 2 : 3;       // plain, banded, I-shaped, hollow
        int len = P - (FAR - NEAR);
        if (axis == 0) {                                                                       // along x they always go on: at worst there's a gap to jump
            if (r < 16 && !(cx == 0 && cz == 0)) { from = 6 + (int) Math.floorMod(h >> 32, 18L); to = from + 2; }
        } else if (axis == 1) {
            if (r < 22) to = len + 9;                                                          // (none at all)
            else if (r < 46) { from = 4 + (int) Math.floorMod(h >> 32, 8L); to = Math.min(len - 3, from + 6 + (int) Math.floorMod(h >> 40, 12L)); }
        } else if (r < 8) to = len + 9;
        else if (r < 30) { from = 4 + (int) Math.floorMod(h >> 32, 10L); to = Math.min(len - 3, from + (r < 18 ? 2 : 5 + (int) Math.floorMod(h >> 40, 11L))); }
        return wide | colour << 4 | make << 6 | from << 9 | to << 15;
    }

    /** What of the big lattice is at a place, or 0. */
    private byte main(int x, int y, int z) {
        int lx = Math.floorMod(x - NEAR, P) + NEAR, ly = Math.floorMod(y - NEAR, P) + NEAR, lz = Math.floorMod(z - NEAR, P) + NEAR;
        boolean jx = lx < FAR, jy = ly < TOP, jz = lz < FAR;
        int axis;
        if (jx && jz) axis = jy ? 3 : 1;
        else if (jy && jz) axis = 0;
        else if (jx && jy) axis = 2;
        else return 0;
        int cx = Math.floorDiv(x - NEAR, P), cy = Math.floorDiv(y - NEAR, P), cz = Math.floorDiv(z - NEAR, P);
        if (axis == 3) {                                                                       // a joint: a block with its edges cut back, or a plain one
            long h = mix(cx, cy, cz, 70);
            int e = (lx == NEAR || lx == FAR - 1 ? 1 : 0) + (ly == NEAR ? 1 : 0) + (lz == NEAR || lz == FAR - 1 ? 1 : 0);
            if ((h & 1) == 0 && e >= 2) return 0;
            byte c = (h & 6) == 0 ? BLACK : (h & 6) == 2 ? WHITE : GRAY;
            return (h & 8) == 0 && ly >= 3 && ly <= 5 ? (c == BLACK ? GRAY : BLACK) : c;
        }
        int s = seg(axis, cx, cy, cz), w = s & 15, make = s >> 6 & 7, from = s >> 9 & 63, to = s >> 15 & 63;
        byte c = (byte) (s >> 4 & 3);
        int along = axis == 0 ? lx - FAR : axis == 1 ? ly - TOP : lz - FAR, a, b;                 // a: across, b: across or up, both from its middle doubled
        if (axis == 0) { a = 2 * lz - 11; b = 2 * ly - (2 * TOP - w - 1); }
        else if (axis == 1) { a = 2 * lx - 11; b = 2 * lz - 11; }
        else { a = 2 * lx - 11; b = 2 * ly - (2 * TOP - w - 1); }
        int aa = Math.abs(a), bb = Math.abs(b);
        if (aa >= w || bb >= w) return 0;
        if (to > 0) {
            int j = axis == 0 ? 0 : (int) Math.floorMod(mix(axis == 0 ? 0 : x, axis == 1 ? 0 : y, axis == 2 ? 0 : z, 81) >> 3, 4L);
            if (along >= from - (from == 0 ? 0 : j) && along < to + j) return 0;
        }
        if (make == 2 && aa >= w - 5 + (w > 8 ? 0 : 2) && bb < w - 3) return 0;                     // an I: a web between two plates
        if (make == 3) {                                                                        // four rails and bars between them, its top closed over
            boolean rail = aa >= w - 4 && bb >= w - 4;
            if (!rail && !(axis != 1 && b > w - 3) && !(Math.floorMod(along, 8) < 2 && (aa >= w - 4 || bb >= w - 4))) return 0;
        }
        if (make == 1 && Math.floorMod(along, 6) == 0) return c == BLACK ? GRAY : c == WHITE ? GRAY : BLACK;
        return c;
    }

    // ------------------------------------------------------------------ drawing in the column

    private boolean in(int x, int y, int z) { return x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16 && y >= LOW && y < LOW + HIGH; }

    private void set(int x, int y, int z, byte c) { if (in(x, y, z)) d[x - x0 + 16 * (z - z0) + 256 * (y - LOW)] = c; }

    private void fill(int ax, int ay, int az, int bx, int by, int bz, byte c) {
        for (int y = Math.max(ay, LOW); y <= Math.min(by, LOW + HIGH - 1); y++) for (int z = Math.max(az, z0); z <= Math.min(bz, z0 + 15); z++) for (int x = Math.max(ax, x0); x <= Math.min(bx, x0 + 15); x++)
            d[x - x0 + 16 * (z - z0) + 256 * (y - LOW)] = c;
    }

    /** A bar at any angle: its middle, three directions at right angles (each as long as half of it that way). */
    private void bar(double mx, double my, double mz, double[] u, double[] v, double[] w, byte c) {
        double ex = Math.abs(u[0]) + Math.abs(v[0]) + Math.abs(w[0]), ey = Math.abs(u[1]) + Math.abs(v[1]) + Math.abs(w[1]), ez = Math.abs(u[2]) + Math.abs(v[2]) + Math.abs(w[2]);
        int ax = Math.max(x0, (int) Math.floor(mx - ex)), bx = Math.min(x0 + 15, (int) Math.ceil(mx + ex)), az = Math.max(z0, (int) Math.floor(mz - ez)), bz = Math.min(z0 + 15, (int) Math.ceil(mz + ez));
        if (ax > bx || az > bz) return;
        double uu = dot(u, u), vv = dot(v, v), ww = dot(w, w);
        for (int y = Math.max(LOW, (int) Math.floor(my - ey)); y <= Math.min(LOW + HIGH - 1, (int) Math.ceil(my + ey)); y++) for (int z = az; z <= bz; z++) for (int x = ax; x <= bx; x++) {
            double px = x + .5 - mx, py = y + .5 - my, pz = z + .5 - mz;
            if (Math.abs(px * u[0] + py * u[1] + pz * u[2]) <= uu && Math.abs(px * v[0] + py * v[1] + pz * v[2]) <= vv && Math.abs(px * w[0] + py * w[1] + pz * w[2]) <= ww)
                d[x - x0 + 16 * (z - z0) + 256 * (y - LOW)] = c;
        }
    }

    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }

    private static double[] by(double[] a, double f) { return new double[]{a[0] * f, a[1] * f, a[2] * f}; }

    /** Three directions at right angles, turned every way by three angles. */
    private static double[][] turned(double a, double b, double c) {
        double ca = Math.cos(a), sa = Math.sin(a), cb = Math.cos(b), sb = Math.sin(b), cc = Math.cos(c), sc = Math.sin(c);
        return new double[][]{{ca * cc + sa * sb * sc, cb * sc, -sa * cc + ca * sb * sc}, {-ca * sc + sa * sb * cc, cb * cc, sa * sc + ca * sb * cc}, {sa * cb, -sb, ca * cb}};
    }

    /** A square ring, {@code r} from its middle to its side, {@code t} thick. */
    private void ring(double x, double y, double z, double[][] m, double r, double t, byte c) {
        for (int i = 0; i < 4; i++) {
            double[] out = i < 2 ? m[0] : m[1], along = i < 2 ? m[1] : m[0];
            double f = (i & 1) == 0 ? r - t / 2 : t / 2 - r;
            bar(x + out[0] * f, y + out[1] * f, z + out[2] * f, by(out, t / 2), by(along, r), by(m[2], t / 2), c);
        }
    }

    private static byte colour(long h) { return (byte) (1 + Math.floorMod(h, 3L)); }

    private void build() {
        for (int y = LOW, i = 0; y < LOW + HIGH; y++) for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) d[i++] = main(x, y, z);
        int ax = Math.floorDiv(x0 - 16, P), bx = Math.floorDiv(x0 + 32, P), az = Math.floorDiv(z0 - 16, P), bz = Math.floorDiv(z0 + 32, P), low = Math.floorDiv(LOW, P) - 1, high = Math.floorDiv(LOW + HIGH, P) + 1;
        for (int cx = ax; cx <= bx; cx++) for (int cz = az; cz <= bz; cz++) {
            int[] sh = shaft(cx, cz);
            if (sh != null) shaft(cx, cz, sh);
            for (int cy = low; cy <= high; cy++) if (sh == null || cy < sh[0] || cy > sh[1]) cell(cx, cy, cz);
        }
        huge();
        for (int cx = ax - 1; cx <= bx; cx++) for (int cz = az; cz <= bz; cz++) for (int cy = low; cy <= high; cy++) if (stairs(cx, cy, cz)) flight(cx, cy, cz);
        keepClear();
        shade();
    }

    // ------------------------------------------------------------------ in the cells

    private void cell(int cx, int cy, int cz) {
        long h = mix(cx, cy, cz, 90);
        int r = (int) Math.floorMod(h, 100L), ox = cx * P, oy = cy * P, oz = cz * P;
        double mx = ox + 30, my = oy + 30, mz = oz + 30;
        byte c = colour(h >> 8);
        if (r < 13) {                                                                           // frames in frames, each turned a little more than the one round it
            int way = (int) Math.floorMod(h >> 12, 3L);
            double a = way == 0 ? Math.PI / 2 : 0, b = way == 1 ? Math.PI / 2 : 0, s = (unit(h, 1) - .5) * .5, q = (unit(h, 2) - .5) * .5;
            int n = 3 + (int) Math.floorMod(h >> 16, 3L);
            double size = 14.5 + unit(h, 3) * 3;
            for (int i = 0; i < n; i++) ring(mx, my, mz, turned(a + s * i, b + q * i, (unit(h, 4) - .5) * .6 * i), size * (1 - i / (n + .6)), i == 0 ? 3 : 2, (byte) (1 + (c + i) % 3));
        } else if (r < 27) {                                                                    // tilted beams, right through
            int n = 1 + (int) Math.floorMod(h >> 12, 3L);
            for (int i = 0; i < n; i++) {
                double[][] m = turned(unit(h, 5 + i) * 6.28, (unit(h, 8 + i) - .5) * 2.4, unit(h, 11 + i) * 1.5);
                double t = 1.2 + unit(h, 14 + i) * 1.9, half = 15 + unit(h, 17 + i) * 11;
                bar(mx + (unit(h, 20 + i) - .5) * 18, my + (unit(h, 23 + i) - .5) * 18, mz + (unit(h, 26 + i) - .5) * 18, by(m[0], t), by(m[1], t), by(m[2], half), (byte) (1 + (c + i) % 3));
            }
        } else if (r < 38) {                                                                    // a panel of slats, some of them missing
            int way = (int) Math.floorMod(h >> 12, 3L), at = 20 + (int) Math.floorMod(h >> 16, 20L), step = 2 + (int) Math.floorMod(h >> 22, 3L), rows = (h >> 26 & 3) == 0 ? 2 : 1;
            for (int k = 0; k < rows; k++) for (int i = 14; i < 46; i++) {
                if (Math.floorMod(i, step + 1) == 0 || Math.floorMod(mix(i, cx + k, cy * 31L + cz, 91), 9L) == 0) continue;
                int o = at + k * 5;
                if (way == 0) fill(ox + o, oy + 13, oz + i, ox + o, oy + 45, oz + i, SLAT);
                else if (way == 1) fill(ox + i, oy + 13, oz + o, ox + i, oy + 45, oz + o, SLAT);
                else fill(ox + 14, oy + i, oz + o, ox + 45, oy + i, oz + o, SLAT);
            }
        } else if (r < 44) {                                                                    // a small lattice
            int step = 6 + 2 * (int) Math.floorMod(h >> 12, 3L), t = step > 8 ? 2 : 1, n = 28 / step * step;
            for (int i = 0; i <= n; i += step) for (int j = 0; j <= n; j += step) {
                byte q = (byte) (1 + Math.floorMod(mix(i, j, h, 92), 3L));
                int l = 14, e = n + t - 1;
                if (Math.floorMod(mix(i, j, h, 93), 6L) != 0) fill(ox + l, oy + l + i, oz + l + j, ox + l + e, oy + l + i + t - 1, oz + l + j + t - 1, q);
                if (Math.floorMod(mix(i, j, h, 94), 6L) != 0) fill(ox + l + i, oy + l, oz + l + j, ox + l + i + t - 1, oy + l + e, oz + l + j + t - 1, q);
                if (Math.floorMod(mix(i, j, h, 95), 6L) != 0) fill(ox + l + i, oy + l + j, oz + l, ox + l + i + t - 1, oy + l + j + t - 1, oz + l + e, q);
            }
        } else if (r < 50) {                                                                    // cubes in cubes
            double[][] m = turned(0, 0, 0);
            for (double s = 13; s > 2.5; s -= 4.2) {
                for (int k = -1; k <= 1; k += 2) {
                    ring(mx, my, mz + k * (s - 1), m, s, 2, c);
                    for (int j = -1; j <= 1; j += 2) bar(mx + k * (s - 1), my + j * (s - 1), mz, by(m[0], 1), by(m[1], 1), by(m[2], s), c);
                }
                m = turned(unit(h, (int) s) * .7, unit(h, (int) s + 20) * .7, 0);
                c = (byte) (1 + c % 3);
            }
        }
        // what's left of a snapped beam, still where it was
        for (int axis = 1; axis < 3; axis++) {
            int s = beam(axis, cx, cy, cz), from = s >> 9 & 63, to = s >> 15 & 63;
            if (to - from < 5 || to > 34) continue;
            for (int i = 0; i < 4; i++) {
                long q = mix(cx * 5L + i, cy, cz, 96 + axis);
                double at = (axis == 1 ? TOP : FAR) + from + unit(q, 1) * (to - from), a = 6 + (unit(q, 2) - .5) * 15, b = 6 + (unit(q, 3) - .5) * 13, t = .8 + unit(q, 4) * 1.5;
                double[][] m = turned(unit(q, 5) * 3, unit(q, 6) * 3, unit(q, 7) * 3);
                bar(ox + a, axis == 1 ? oy + at : oy + b, axis == 1 ? oz + b : oz + at, by(m[0], t), by(m[1], t * (.6 + unit(q, 8))), by(m[2], t), (byte) (s >> 4 & 3));
            }
        }
    }

    /** A square shaft in this column of cells, or null: from which floor to which. */
    private static int[] shaft(int cx, int cz) {
        long h = mix(cx, 0, cz, 60);
        if (Math.floorMod(h, 11L) != 0) return null;
        int from = -2 + (int) Math.floorMod(h >> 8, 14L);
        return new int[]{from, from + 5 + (int) Math.floorMod(h >> 16, 14L)};
    }

    /** Hollow, slit all the way up, open at both ends, with frames inside it that you see one behind another when you look up. */
    private void shaft(int cx, int cz, int[] s) {
        long h = mix(cx, 1, cz, 60);
        int ax = cx * P + 19, az = cz * P + 19, bx = ax + 21, bz = az + 21, ay = s[0] * P + 6, by = s[1] * P + 40, slit = 9 + (int) Math.floorMod(h, 3L);
        byte c = colour(h >> 8), e = (byte) (1 + c % 3);
        if (bx < x0 || ax > x0 + 15 || bz < z0 || az > z0 + 15) return;
        for (int y = Math.max(LOW, ay); y <= Math.min(LOW + HIGH - 1, by); y++) for (int z = Math.max(az, z0); z <= Math.min(bz, z0 + 15); z++) for (int x = Math.max(ax, x0); x <= Math.min(bx, x0 + 15); x++) {
            int px = Math.min(x - ax, bx - x), pz = Math.min(z - az, bz - z), wall = Math.min(px, pz), k = Math.floorMod(y - ay, 24), in = Math.max(px, pz);
            if (wall < 2) {
                if (in >= slit - 6 && k > 4 && in % 3 != 0 && Math.floorMod(mix(y / 24, x == ax || x == ax + 1 ? 1 : x >= bx - 1 ? 2 : z <= az + 1 ? 3 : 4, h, 61), 3L) != 0) { set(x, y, z, AIR); continue; }
                set(x, y, z, k < 2 ? e : c);
            } else set(x, y, z, k < 2 && wall < 5 ? e : AIR);
        }
    }

    /** The enormous things: one beam in four big blocks (192 each way) or so, or a frame, lying across everything. */
    private void huge() {
        int q = P * 4, cx = Math.floorDiv(x0, q), cz = Math.floorDiv(z0, q);
        for (int i = cx - 1; i <= cx + 1; i++) for (int k = cz - 1; k <= cz + 1; k++) for (int j = Math.floorDiv(LOW, q) - 1; j <= Math.floorDiv(LOW + HIGH, q) + 1; j++) {
            long h = mix(i, j, k, 50);
            int r = (int) Math.floorMod(h, 10L);
            if (r > 4) continue;
            double x = (i + unit(h, 1)) * q, y = (j + unit(h, 2)) * q, z = (k + unit(h, 3)) * q;
            double[][] m = turned(unit(h, 4) * 6.28, (unit(h, 5) - .5) * 1.7, unit(h, 6) * .8);
            byte c = colour(h >> 8);
            if (r < 3) bar(x, y, z, by(m[0], 3.5 + unit(h, 7) * 3.5), by(m[1], 3.5 + unit(h, 8) * 3.5), by(m[2], 70 + unit(h, 9) * 80), c);
            else for (int n = 0; n < 3; n++) ring(x, y, z, turned(unit(h, 4) * 6.28 + n * .12, (unit(h, 5) - .5) * 1.7, unit(h, 6) + n * .1), 66 - n * 19, 7 - n, (byte) (1 + (c + n) % 3));
        }
    }

    // ------------------------------------------------------------------ the stairs

    /** Whether a flight goes up from joint (cx, cy, cz) to the one a floor up and one along. */
    static boolean stairs(int cx, int cy, int cz) {
        if (Math.floorMod(mix(cx, cy, cz, 40), 5L) != 0) return false;
        int s = beam(0, cx, cy, cz);
        return (s >> 15 & 63) == 0;                                                              // (not where the beam under it is snapped)
    }

    private void flight(int cx, int cy, int cz) {
        long h = mix(cx, cy, cz, 41);
        int c = (int) Math.floorMod(h, 3L), ox = cx * P + 9, oy = cy * P + TOP, oz = cz * P + 11;
        byte under = c == 0 ? WHITE : c == 1 ? GRAY : BLACK;
        if (ox > x0 + 15 || ox + P < x0 || oz > z0 + 15 || oz + 2 < z0) return;
        for (int i = 0; i < P; i++) {
            fill(ox + i, oy + i - 2, oz, ox + i, oy + i - 1, oz + 2, i == 0 ? AIR : under);
            if (i == 0) fill(ox, oy - 2, oz, ox, oy - 1, oz + 2, GRAY);
            fill(ox + i, oy + i, oz, ox + i, oy + i, oz + 2, (byte) (STAIR + c * 4));
            fill(ox + i, oy + i + 1, oz, ox + i, oy + i + 4, oz + 2, AIR);
        }
    }

    /** Where you come in is as it was: a whole beam, nothing across it. */
    private void keepClear() { if (x0 <= 40 && x0 >= 0 && z0 == 0) fill(14, 2 * P + TOP, 0, 45, 2 * P + TOP + 5, 12, AIR); }

    // ------------------------------------------------------------------ the light

    private byte at(int x, int y, int z) { return y < LOW || y >= LOW + HIGH ? 0 : d[x - x0 + 16 * (z - z0) + 256 * (y - LOW)]; }

    private void shade() {
        for (int y = LOW; y < LOW + HIGH; y++) for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) {
            byte c = at(x, y, z);
            if (c != WHITE && c != GRAY && c != SLAT) continue;
            boolean up = at(x, y + 1, z) == 0, side = x < x0 + 15 ? at(x + 1, y, z) == 0 : main(x + 1, y, z) == 0, front = z < z0 + 15 ? at(x, y, z + 1) == 0 : main(x, y, z + 1) == 0;
            if (!(up || side || front) || !dark(x + (up ? .5 : side ? 1.1 : .5), y + (up ? 1.1 : .5), z + (up || side ? .5 : 1.1))) continue;
            d[x - x0 + 16 * (z - z0) + 256 * (y - LOW)] = c == GRAY ? GRAY_SHADE : WHITE_SHADE;
        }
    }

    private boolean dark(double x, double y, double z) {
        for (int i = 0; i < 58; i++) {
            x += SX; y += SY; z += SZ;
            int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
            if (by >= LOW + HIGH) return false;
            if (bx >= x0 && bx < x0 + 16 && bz >= z0 && bz < z0 + 16 ? at(bx, by, bz) != 0 : main(bx, by, bz) != 0) return true;
        }
        return false;
    }
}
