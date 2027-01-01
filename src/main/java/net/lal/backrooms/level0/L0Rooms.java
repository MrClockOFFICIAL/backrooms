package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsGenerator.K_BLOCK;
import static net.lal.backrooms.BackroomsGenerator.K_CAP;
import static net.lal.backrooms.BackroomsGenerator.K_WALL;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.level0.L0Planner.Ctx;
import net.lal.backrooms.level0.L0Planner.Zone;

/**
 * The plain rooms of the Rooms style [BRIEF 28 Dec]: offices, halls (bare, with pillars, with a room inside them, or in parallel) and corridors. Each fills one
 * zone that has its own wall all the way round, at one ceiling height, and every doorway is a whole doorway, clear of corners and of the next one.
 *
 * <p>A zone may have gates: doorways in the section's edge that were settled before it was. Nothing is put in front of one.
 */
public final class L0Rooms {
    private L0Rooms() {}

    /** A doorway to be: along x or z (the way its wall runs), its first column, how wide, how high, how deep (the walls it goes through), and what it's like. */
    public static final class Door {
        public static final int FRAMED = 0, BARE = 1, ROUND = 2;
        public final boolean alongX;
        public final int x, z, wide, high, deep, kind;

        Door(boolean alongX, int x, int z, int wide, int high, int deep, int kind) {
            this.alongX = alongX;
            this.x = x;
            this.z = z;
            this.wide = wide;
            this.high = high;
            this.deep = deep;
            this.kind = kind;
        }
    }

    /** The ground: open inside, walled round. */
    static void shell(Ctx c, Zone z, int h) {
        z.height = h;
        for (int x = z.x0; x <= z.x1; x++)
            for (int q = z.z0; q <= z.z1; q++) {
                if (!c.mine(z, x, q) && !c.edge(z, x, q)) continue;
                if (x == z.x0 || x == z.x1 || q == z.z0 || q == z.z1) c.wall(x, q, h); else c.open(x, q, h);
            }
    }

    /** Whether a column is somewhere people walk through a gate, or a stairwell needs. */
    static boolean kept(Ctx c, Zone z, int x, int q) {
        for (int[] g : z.gates) if (x >= g[0] && x <= g[2] && q >= g[1] && q <= g[3]) return true;
        for (int[] g : c.claims) if (x >= g[0] && x <= g[2] && q >= g[1] && q <= g[3]) return true;
        return false;
    }

    /** Whether a wall along a whole line would run into something kept. */
    private static boolean clear(Ctx c, Zone z, boolean alongX, int at, int from, int to) {
        for (int p = from; p <= to; p++) if (kept(c, z, alongX ? p : at, alongX ? at : p)) return false;
        return true;
    }

    // ------------------------------------------------------------------ offices

    static void office(Ctx c, Zone z) {
        int h = Math.max(3, z.want);
        shell(c, z, h);
        List<int[]> rooms = new ArrayList<>();
        cut(c, z, z.x0, z.z0, z.x1, z.z1, 7 + c.r.nextInt(4), 13 + c.r.nextInt(12), rooms, 0);
        for (int[] m : rooms)
            for (int x = m[0]; x <= m[2]; x++) for (int q = m[1]; q <= m[3]; q++) if (x == m[0] || x == m[2] || q == m[1] || q == m[3]) c.wall(x, q, h);
        // the rooms open onto one another: enough doorways that all of them can be reached, and about half the rest
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i < rooms.size(); i++) for (int j = i + 1; j < rooms.size(); j++) if (shared(rooms.get(i), rooms.get(j)) != null) pairs.add(new int[]{i, j});
        java.util.Collections.shuffle(pairs, c.r);
        int[] set = new int[rooms.size()];
        for (int i = 0; i < set.length; i++) set[i] = i;
        for (int pass = 0; pass < 2; pass++)
            for (int[] p : pairs) {
                boolean joined = root(set, p[0]) == root(set, p[1]);
                if (pass == 0 ? joined : !joined || c.r.nextInt(100) >= 22) continue;
                if (door(c, z, rooms.get(p[0]), rooms.get(p[1]), h)) set[root(set, p[0])] = root(set, p[1]);
            }
        for (int[] m : rooms) {
            int w = m[2] - m[0] - 1, d = m[3] - m[1] - 1;
            boolean pillars = w >= 15 && d >= 15 && c.r.nextInt(2) == 0;
            lights(c, z, m[0] + 1, m[1] + 1, m[2] - 1, m[3] - 1, c.r.nextInt(9) == 0);
            if (pillars) pillars(c, z, m[0] + 1, m[1] + 1, m[2] - 1, m[3] - 1, 7 + c.r.nextInt(3), 2, h);
            else if (w >= 8 && d >= 7 && c.r.nextInt(6) == 0) partition(c, z, m);
            else if (w <= 8 && d <= 8 && c.r.nextInt(25) == 0) closet(c, z, m);
        }
    }

    private static int root(int[] s, int i) {
        while (s[i] != i) i = s[i];
        return i;
    }

    /** Splits a rectangle into rooms that share their walls, never where a gate or a stairwell would be in the way. */
    static void cut(Ctx c, Zone z, int x0, int z0, int x1, int z1, int min, int max, List<int[]> out, int depth) {
        int w = x1 - x0, d = z1 - z0;
        if (depth <= 12 && !(w <= max && d <= max && (depth > 0 && c.r.nextInt(3) != 0 || w <= min * 2 || d <= min * 2)))
            for (int axis = 0; axis < 2; axis++) {
                boolean alongX = (w >= d) == (axis == 0);                      // cut across the longer way first
                int span = alongX ? w : d;
                if (span < 2 * min) continue;
                for (int t = 0; t < 12; t++) {
                    int at = min + c.r.nextInt(span - 2 * min + 1) + (alongX ? x0 : z0);
                    if (!(alongX ? clear(c, z, false, at, z0, z1) : clear(c, z, true, at, x0, x1))) continue;
                    if (alongX) { cut(c, z, x0, z0, at, z1, min, max, out, depth + 1); cut(c, z, at, z0, x1, z1, min, max, out, depth + 1); }
                    else { cut(c, z, x0, z0, x1, at, min, max, out, depth + 1); cut(c, z, x0, at, x1, z1, min, max, out, depth + 1); }
                    return;
                }
            }
        out.add(new int[]{x0, z0, x1, z1});
    }

    /** The bit of wall two rooms share: {1 along x / 0 along z, the line, from, to} (the columns between its corners), or null. */
    static int[] shared(int[] a, int[] b) {
        if (a[2] == b[0] || b[2] == a[0]) {
            int from = Math.max(a[1], b[1]) + 1, to = Math.min(a[3], b[3]) - 1;
            return to - from >= 4 ? new int[]{0, a[2] == b[0] ? a[2] : a[0], from, to} : null;
        }
        if (a[3] == b[1] || b[3] == a[1]) {
            int from = Math.max(a[0], b[0]) + 1, to = Math.min(a[2], b[2]) - 1;
            return to - from >= 4 ? new int[]{1, a[3] == b[1] ? a[3] : a[1], from, to} : null;
        }
        return null;
    }

    private static boolean door(Ctx c, Zone z, int[] a, int[] b, int h) {
        int[] s = shared(a, b);
        if (s == null) return false;
        int len = s[3] - s[2] + 1;
        boolean alongX = s[0] == 1;
        if (len >= 6 && c.r.nextInt(8) == 0) {                                  // now and then a wide one, up to the ceiling
            int w = Math.min(len - 4, 3 + c.r.nextInt(4)), p = s[2] + 2 + c.r.nextInt(len - 4 - w + 1);
            c.doors.add(new Door(alongX, alongX ? p : s[1], alongX ? s[1] : p, w, h, 1, Door.BARE));
        } else {
            int w = len >= 6 && c.r.nextInt(3) == 0 ? 2 : 1, p = s[2] + 1 + c.r.nextInt(len - 2 - w + 1);
            c.doors.add(new Door(alongX, alongX ? p : s[1], alongX ? s[1] : p, w, h == 3 ? 2 : 3, 1, w == 2 && h >= 4 && c.r.nextInt(3) == 0 ? Door.ROUND : Door.FRAMED));
        }
        return true;
    }

    // ------------------------------------------------------------------ what stands in them

    /** Panels in rows, set out from the middle of the room, so it looks as if somebody planned it. */
    static void lights(Ctx c, Zone z, int x0, int z0, int x1, int z1, boolean dim) {
        int w = x1 - x0 + 1, d = z1 - z0 + 1;
        boolean alongX = w >= d;                                              // the panels lie the long way
        int a = alongX ? w : d, b = alongX ? d : w, na = Math.max(1, Math.round(a / 5f)), nb = Math.max(1, Math.round(b / 4.6f));
        for (int i = 0; i < na; i++)
            for (int j = 0; j < nb; j++) {
                int p = (int) Math.floor((i + 0.5) * a / na - (a >= 3 ? 1 : 0.5) + 0.01), q = (int) Math.floor((j + 0.5) * b / nb - 0.5 + 0.01);
                int k = dim ? (c.r.nextInt(3) == 0 ? 2 : 0) : c.r.nextInt(14) == 0 ? 2 : c.r.nextInt(30) == 0 ? 0 : c.r.nextInt(150) == 0 ? 3 : 1;
                for (int n = 0; n < (a >= 3 ? 2 : 1); n++) {
                    int x = alongX ? x0 + p + n : x0 + q, y = alongX ? z0 + q : z0 + p + n;
                    if (c.mine(z, x, y) && c.L.airTop[x][y] > 0) c.light(x, y, k);
                }
            }
    }

    /** Square pillars in an even grid, set out from the middle. */
    static void pillars(Ctx c, Zone z, int x0, int z0, int x1, int z1, int step, int s, int h) {
        int w = x1 - x0 + 1, d = z1 - z0 + 1, nx = (w - 6 + step - s) / step, nz = (d - 6 + step - s) / step;
        if (nx < 1 || nz < 1) return;
        int ox = x0 + (w - ((nx - 1) * step + s)) / 2, oz = z0 + (d - ((nz - 1) * step + s)) / 2;
        for (int i = 0; i < nx; i++)
            for (int j = 0; j < nz; j++) {
                int x = ox + i * step, q = oz + j * step;
                boolean ok = true;
                for (int a = -1; a <= s; a++) for (int b = -1; b <= s; b++) ok &= !kept(c, z, x + a, q + b);
                if (!ok) continue;
                for (int a = 0; a < s; a++) for (int b = 0; b < s; b++) { c.wall(x + a, q + b, h); c.L.light[x + a][q + b] = 0; }
            }
    }

    /** A half-height wall with a wooden cap, out from one side of a room, where there's no doorway to stand in the way of. */
    private static void partition(Ctx c, Zone z, int[] m) {
        boolean alongX = c.r.nextBoolean();
        int span = alongX ? m[2] - m[0] - 1 : m[3] - m[1] - 1, across = alongX ? m[3] - m[1] - 1 : m[2] - m[0] - 1;
        if (span < 7 || across < 7) return;
        int len = span - 3 - c.r.nextInt(3), at = (alongX ? m[1] : m[0]) + 4 + c.r.nextInt(across - 6);
        half(c, z, alongX, (alongX ? m[0] : m[1]) + 1, at, len);
    }

    private static void half(Ctx c, Zone z, boolean alongX, int from, int at, int len) {
        for (int i = -1; i <= len; i++)
            for (int s = -1; s <= 1; s++) {
                int x = alongX ? from + i : at + s, q = alongX ? at + s : from + i;
                if (kept(c, z, x, q)) return;
                for (Door d : c.doors) for (int w = 0; w < d.wide; w++) if (Math.abs((d.alongX ? d.x + w : d.x) - x) + Math.abs((d.alongX ? d.z : d.z + w) - q) < 3) return;
            }
        for (int i = 0; i < len; i++) {
            int x = alongX ? from + i : at, q = alongX ? at : from + i;
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < 3) return;
        }
        for (int i = 0; i < len; i++) {
            int x = alongX ? from + i : at, q = alongX ? at : from + i;
            c.extra(x, 1, q, K_WALL, 0);
            c.extra(x, 2, q, K_WALL, 0);
            c.extra(x, 3, q, K_CAP, 0);
        }
    }

    private static void closet(Ctx c, Zone z, int[] m) {
        for (int i = 0, n = 1 + c.r.nextInt(3); i < n; i++) {
            int x = m[0] + 1 + c.r.nextInt(m[2] - m[0] - 1), q = c.r.nextBoolean() ? m[1] + 1 : m[3] - 1;
            boolean ok = c.mine(z, x, q) && c.L.airTop[x][q] >= 2 && !kept(c, z, x, q);
            for (Door d : c.doors) for (int w = 0; w < d.wide; w++) ok &= Math.abs((d.alongX ? d.x + w : d.x) - x) + Math.abs((d.alongX ? d.z : d.z + w) - q) > 2;
            for (int[] e : c.L.extras) ok &= e[0] != x || e[2] != q;
            if (!ok) continue;
            c.extra(x, 1, q, net.lal.backrooms.BackroomsGenerator.K_BOX, 2 + c.r.nextInt(4));
            c.L.supplyBoxes++;
        }
    }

    // ------------------------------------------------------------------ halls

    static void hall(Ctx c, Zone z) {
        int h = Math.max(3, z.want), w = z.w() - 1, d = z.d() - 1;
        shell(c, z, h);
        boolean claimed = false;
        for (int[] g : c.claims) claimed |= g[0] <= z.x1 && g[2] >= z.x0 && g[1] <= z.z1 && g[3] >= z.z0;
        int kind = claimed ? 0 : c.r.nextInt(10);
        if (kind >= 8 && Math.min(w, d) >= 16 && Math.min(w, d) <= 60) { parallel(c, z, h); return; }
        if (kind >= 6 && Math.min(w, d) >= 20) { nested(c, z, h); return; }
        lights(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, false);
        int s = h >= 6 || c.r.nextInt(3) == 0 ? 3 : 2;
        if (kind != 5) pillars(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 7 + s + c.r.nextInt(5), s, h);
        else                                                                    // or nothing but a wall or two standing alone
            for (int i = 0, n = 1 + c.r.nextInt(4); i < n; i++) {
                boolean alongX = c.r.nextBoolean(), low = c.r.nextBoolean();
                int len = 5 + c.r.nextInt(9), x0 = z.x0 + 5 + c.r.nextInt(Math.max(1, w - 10)), q0 = z.z0 + 5 + c.r.nextInt(Math.max(1, d - 10));
                boolean ok = true;
                for (int a = -3; a < len + 3 && ok; a++)
                    for (int b = -3; b <= 3 && ok; b++) {
                        int x = alongX ? x0 + a : x0 + b, q = alongX ? q0 + b : q0 + a;
                        ok = c.mine(z, x, q) && x > z.x0 && q > z.z0 && x < z.x1 && q < z.z1 && c.L.airTop[x][q] == h && !kept(c, z, x, q);
                        if (ok) for (int[] e : c.L.extras) ok &= e[0] != x || e[2] != q;
                    }
                if (!ok) continue;
                if (low) half(c, z, alongX, alongX ? x0 : q0, alongX ? q0 : x0, len);
                else for (int a = 0; a < len; a++) { int x = alongX ? x0 + a : x0, q = alongX ? q0 : q0 + a; c.wall(x, q, h); c.L.light[x][q] = 0; }
            }
        if (c.r.nextInt(7) == 0) {                                             // a stop sign, out in the middle of nowhere
            int x = (z.x0 + z.x1) / 2 + c.r.nextInt(5) - 2, q = (z.z0 + z.z1) / 2 + c.r.nextInt(5) - 2;
            boolean ok = c.mine(z, x, q) && c.L.airTop[x][q] >= 3 && !kept(c, z, x, q);
            for (int[] e : c.L.extras) ok &= e[0] != x || e[2] != q;
            if (ok) c.L.extras.add(new int[]{x, 1, q, K_BLOCK, c.r.nextInt(4) + 2, L0Modules.B_STOP, 0});
        }
    }

    /** Halls side by side, a wall between each and the next, their ends open to a hall across them. */
    private static void parallel(Ctx c, Zone z, int h) {
        boolean alongX = z.w() >= z.d();
        int across = (alongX ? z.d() : z.w()) - 1, len = (alongX ? z.w() : z.d()) - 1, wide = 3 + c.r.nextInt(3), n = Math.max(2, (across + 1) / (wide + 1));
        int end = 4;
        for (int i = 1; i < n; i++) {
            int at = i * (across + 1) / n;
            for (int p = end; p < len - end; p++) {
                int x = alongX ? z.x0 + 1 + p : z.x0 + at, q = alongX ? z.z0 + at : z.z0 + 1 + p;
                c.wall(x, q, h);
            }
        }
        for (int i = 0; i < n; i++) {
            int a = i * (across + 1) / n, b = (i + 1) * (across + 1) / n, m = (a + b) / 2;
            boolean dim = c.r.nextInt(5) == 0;
            for (int p = 2; p < len - 2; p += 5)
                for (int j = 0; j < 2; j++) c.light(alongX ? z.x0 + 1 + p + j : z.x0 + m, alongX ? z.z0 + m : z.z0 + 1 + p + j, dim ? (c.r.nextInt(3) == 0 ? 2 : 0) : c.r.nextInt(16) == 0 ? 2 : 1);
        }
    }

    /** A room standing in the middle of another, and sometimes one in that. */
    private static void nested(Ctx c, Zone z, int h) {
        lights(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, false);
        int[] a = {z.x0, z.z0, z.x1, z.z1};
        for (int t = 0; t < 3; t++) {
            int in = 5 + c.r.nextInt(3);
            int[] b = {a[0] + in, a[1] + in, a[2] - in, a[3] - in};
            if (Math.min(b[2] - b[0], b[3] - b[1]) < 7) break;
            for (int x = b[0]; x <= b[2]; x++) for (int q = b[1]; q <= b[3]; q++) if (x == b[0] || x == b[2] || q == b[1] || q == b[3]) { c.wall(x, q, h); c.L.light[x][q] = 0; }
            int side = c.r.nextInt(4);
            for (int i = 0; i < 1 + c.r.nextInt(2); i++, side = (side + 1 + c.r.nextInt(3)) % 4) {
                boolean alongX = side >= 2;
                int from = (alongX ? b[0] : b[1]) + 2, len = (alongX ? b[2] - b[0] : b[3] - b[1]) - 3, w = 1 + c.r.nextInt(2), p = from + c.r.nextInt(len - w + 1);
                c.doors.add(new Door(alongX, alongX ? p : side == 0 ? b[0] : b[2], alongX ? side == 2 ? b[1] : b[3] : p, w, h == 3 ? 2 : 3, 1, w == 2 && h >= 4 && c.r.nextBoolean() ? Door.ROUND : Door.FRAMED));
            }
            a = b;
        }
    }

    // ------------------------------------------------------------------ corridors

    /** Long straight halls crossing one another, all of a piece: {first column, last} each. */
    static void corridors(Ctx c, Zone z) {
        boolean pits = c.k == 0 && c.r.nextInt(7) == 0 && !c.L.noPits;
        z.variant = pits ? "pitfalls" : "corridors";
        int h = Math.max(3, pits ? Math.max(4, z.want) : z.want);
        z.height = h;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if (c.mine(z, x, q)) c.wall(x, q, h);
        List<int[]> ns = new ArrayList<>(), we = new ArrayList<>();            // the ones that run along z, and along x
        for (int[] g : z.gates) {                                             // every gate has one that starts at it
            boolean side = g[4] < 2;
            add(side ? we : ns, side ? g[1] + 1 : g[0] + 1, side ? g[3] - 1 : g[2] - 1, side ? z.z0 : z.x0, side ? z.z1 : z.x1, true);
        }
        for (int axis = 0; axis < 2; axis++) {
            List<int[]> l = axis == 0 ? ns : we;
            int lo = axis == 0 ? z.x0 : z.z0, hi = axis == 0 ? z.x1 : z.z1, n = Math.max(1, Math.min(4, (hi - lo) / 16)) - l.size() + c.r.nextInt(2);
            if (l.isEmpty()) n = Math.max(1, n);
            for (int i = 0; i < n; i++) {
                int w = pits ? 5 : 2 + c.r.nextInt(c.r.nextInt(3) == 0 ? 4 : 2), span = hi - lo - 1 - w;
                for (int t = 0; t < 10 && span > 0; t++) {
                    int p = lo + 1 + c.r.nextInt(span);
                    if (add(l, p, p + w - 1, lo, hi, false)) break;
                }
            }
        }
        for (int axis = 0; axis < 2; axis++) {
            List<int[]> l = axis == 0 ? ns : we, o = axis == 0 ? we : ns;
            int lo = axis == 0 ? z.z0 : z.x0, hi = axis == 0 ? z.z1 : z.x1, first = Integer.MAX_VALUE, last = 0;
            for (int[] a : o) { first = Math.min(first, a[0]); last = Math.max(last, a[1]); }
            for (int[] a : l) {
                int from = lo + 1, to = hi - 1;                               // some stop short: a dead end, or a corner
                boolean g0 = false, g1 = false;
                for (int[] g : z.gates) if (g[4] / 2 != axis && (axis == 0 ? g[0] + 1 >= a[0] && g[2] - 1 <= a[1] : g[1] + 1 >= a[0] && g[3] - 1 <= a[1])) if ((g[4] & 1) == 0) g0 = true; else g1 = true;
                if (!g0 && c.r.nextInt(3) == 0) from = c.r.nextBoolean() ? first : Math.max(from, first - 3 - c.r.nextInt(8));
                if (!g1 && c.r.nextInt(3) == 0) to = c.r.nextBoolean() ? last : Math.min(to, last + 3 + c.r.nextInt(8));
                for (int p = from; p <= to; p++) for (int s = a[0]; s <= a[1]; s++) c.open(axis == 0 ? s : p, axis == 0 ? p : s, h);
                int m = (a[0] + a[1]) / 2, step = 5 + c.r.nextInt(2);
                for (int p = from + 1; p < to; p += step)
                    for (int j = 0; j < 2 && p + j <= to; j++) {
                        int x = axis == 0 ? m : p + j, q = axis == 0 ? p + j : m;
                        if (c.L.light[x][q] == 0) c.light(x, q, pits ? (c.r.nextInt(3) == 0 ? 2 : 0) : c.r.nextInt(12) == 0 ? 2 : 1);
                    }
            }
        }
        // a few ways off them that go nowhere
        for (int i = 0, n = c.r.nextInt(5); i < n * 6 && n > 0; i++) {
            boolean alongX = c.r.nextBoolean();
            List<int[]> l = alongX ? ns : we;
            int[] a = l.get(c.r.nextInt(l.size()));
            int len = 3 + c.r.nextInt(8), dir = c.r.nextBoolean() ? 1 : -1, s0 = dir > 0 ? a[1] + 1 : a[0] - 1, lo = alongX ? z.z0 : z.x0, hi = alongX ? z.z1 : z.x1, t0 = lo + 3 + c.r.nextInt(Math.max(1, hi - lo - 7));
            boolean ok = true;
            for (int u = 0; u <= len + 1 && ok; u++)
                for (int t = -2; t <= 3 && ok; t++) {
                    int x = alongX ? s0 + dir * u : t0 + t, q = alongX ? t0 + t : s0 + dir * u;
                    ok = x > z.x0 && q > z.z0 && x < z.x1 && q < z.z1 && c.L.airTop[x][q] == 0;
                }
            for (int t = 0; t < 2 && ok; t++) ok = c.L.airTop[alongX ? s0 - dir : t0 + t][alongX ? t0 + t : s0 - dir] > 0;
            if (!ok) continue;
            for (int u = 0; u < len; u++) for (int t = 0; t < 2; t++) c.open(alongX ? s0 + dir * u : t0 + t, alongX ? t0 + t : s0 + dir * u, h);
            n--;
        }
        if (pits)
            for (List<int[]> l : List.of(ns, we))
                for (int[] a : l) {
                    if (a[1] - a[0] < 3) continue;                              // only where there's a way round: a hole to one side, then the other
                    boolean along = l == ns;
                    int lo = along ? z.z0 : z.x0, hi = along ? z.z1 : z.x1, left = 0;
                    for (int p = lo + 5; p < hi - 6; p += 4 + c.r.nextInt(4), left ^= 1)
                        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
                            int s = left == 0 ? a[0] + i : a[1] - i, x = along ? s : p + j, q = along ? p + j : s;
                            if (c.L.airTop[x][q] >= 2 && !kept(c, z, x, q)) { c.L.pit[x][q] = true; c.L.light[x][q] = 0; }
                        }
                }
    }

    /** Adds a hall to the ones running its way: joined to one it would touch, and otherwise at least two blocks of wall from the next. Whether it could. */
    private static boolean add(List<int[]> l, int from, int to, int lo, int hi, boolean must) {
        if (to == from) { if (to < hi - 1) to++; else from--; }
        from = Math.max(lo + 1, from);
        to = Math.min(hi - 1, to);
        for (int[] a : l) if (from <= a[1] + 2 && to >= a[0] - 2) {
            if (!must && Math.max(a[1], to) - Math.min(a[0], from) > 7) return false;
            a[0] = Math.min(a[0], from);
            a[1] = Math.max(a[1], to);
            return true;
        }
        l.add(new int[]{from, to});
        return true;
    }
}
