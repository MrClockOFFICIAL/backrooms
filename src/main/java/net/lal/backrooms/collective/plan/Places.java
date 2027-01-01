package net.lal.backrooms.collective.plan;

import java.util.Random;

/**
 * The four newer kinds of area. This place copies what it has seen: the same room hundreds of times over, all of it cast in concrete,
 * and very rarely one that's as it was. Blocks of flats round courts open to the sky; halls of machines; stacks of files, and an auditorium.
 */
final class Places {
    private static final int MAIN = Gen.MAIN, TOP = Vox.HIGH - 1;
    private final Sector s;
    private final long seed;

    Places(Sector s) { this.s = s; seed = Gen.hash(s.g.seed, s.sx, s.sz, 401); }

    /** A square seen from its door: {@code u} from left to right, {@code v} away from you. */
    private record Frame(int x0, int z0, int w, int d) {
        /** Where the way in comes to it, along its near side. */
        int door() { int at = 4 + 16 * ((w + 8) / 32); return d == 0 || d == 1 ? at : w - 2 - at; }

        int x(int u, int v) { return switch (d) { case 1 -> x0 + w - 1 - v; case 2 -> x0 + w - 1 - u; case 3 -> x0 + v; default -> x0 + u; }; }

        int z(int u, int v) { return switch (d) { case 1 -> z0 + u; case 2 -> z0 + w - 1 - v; case 3 -> z0 + w - 1 - u; default -> z0 + v; }; }

        /** A direction as seen from the door (0 is back towards it) as one of the world's. */
        int dir(int l) { return l + d & 3; }

        void open(Vox o, int u0, int y0, int v0, int u1, int y1, int v1, Pal p) { int a = x(u0, v0), b = x(u1, v1), c = z(u0, v0), e = z(u1, v1); o.open(Math.min(a, b), y0, Math.min(c, e), Math.max(a, b), y1, Math.max(c, e), p); }

        void dig(Vox o, int u0, int y0, int v0, int u1, int y1, int v1, Pal p) { int a = x(u0, v0), b = x(u1, v1), c = z(u0, v0), e = z(u1, v1); o.dig(Math.min(a, b), y0, Math.min(c, e), Math.max(a, b), y1, Math.max(c, e), p); }

        void fill(Vox o, int u0, int y0, int v0, int u1, int y1, int v1, Mat m) { int a = x(u0, v0), b = x(u1, v1), c = z(u0, v0), e = z(u1, v1); o.fill(Math.min(a, b), y0, Math.min(c, e), Math.max(a, b), y1, Math.max(c, e), m); }

        void rock(Vox o, int u0, int y0, int v0, int u1, int y1, int v1) { int a = x(u0, v0), b = x(u1, v1), c = z(u0, v0), e = z(u1, v1); o.rock(Math.min(a, b), y0, Math.min(c, e), Math.max(a, b), y1, Math.max(c, e)); }

        void put(Vox o, int u, int y, int v, Mat m, int data) { o.put(x(u, v), y, z(u, v), m, data); }

        void thing(Vox o, String n, int u, int y, int v, int l, boolean real) { Things.put(o, n, x(u, v), y, z(u, v), dir(l), real); }
    }

    /** Which room an area has copied. */
    enum Room { BEDROOM, OFFICE, WAITING, KITCHEN, NURSERY }

    private Room kind() { return Room.values()[(int) Math.floorMod(seed >> 7, 5L)]; }

    void all(Random r, Sector.Look k) {
        switch (k) {
            case COPY -> { for (int n = 0; n < 2; n++) big(r, 3, k, (f, d) -> wallOfRooms(f, r.nextLong())); }
            case FLATS -> { if (!big(r, 5, k, (f, d) -> court(f, r.nextLong()))) big(r, 4, k, (f, d) -> court(f, r.nextLong())); big(r, 4, k, (f, d) -> court(f, r.nextLong())); }
            case WORKS -> { int first = r.nextInt(3); for (int n = 0; n < 3; n++) { int which = first + n; big(r, n == 0 ? 4 : 3, k, (f, d) -> machines(f, which % 3, r.nextLong())); } }
            case ARCHIVE -> { big(r, 4, k, (f, d) -> auditorium(f, r.nextLong())); big(r, 4, k, (f, d) -> stacks(f, r.nextLong())); big(r, 3, k, (f, d) -> stacks(f, r.nextLong())); }
            default -> {}
        }
    }

    private interface Build { void at(Frame f, int d); }

    /** Finds ground for something {@code n} lines square, makes a way to it, and has it built. */
    private boolean big(Random r, int n, Sector.Look k, Build b) {
        int N = Sector.N, m = n / 2, w = 16 * n - 8;
        for (int t = 0; t < 80; t++) {
            int i = 1 + r.nextInt(N - n - 1), j = 1 + r.nextInt(N - n - 1);
            if (!s.spare(i, j, i + n - 1, j + n - 1) || s.street(i, j, i + n - 1, j + n - 1)) continue;
            int d = r.nextInt(4), ni = d == 1 ? i + n : d == 3 ? i - 1 : i + m, nj = d == 2 ? j + n : d == 0 ? j - 1 : j + m;
            if (ni < 0 || nj < 0 || ni >= N || nj >= N || s.taken[ni][nj]) continue;
            s.take(i, j, i + n - 1, j + n - 1);
            Frame f = new Frame(s.lx(i) - 4, s.lz(j) - 4, w, d);
            int x = s.lx(ni), z = s.lz(nj), a = f.x0, c = f.z0, x0 = d == 1 ? a + w : x, x1 = d == 3 ? a - 1 : x, z0 = d == 2 ? c + w : z, z1 = d == 0 ? c - 1 : z;
            s.piece(13, x0, z0, x1 + 1, z1 + 1, v -> v.dig(x0, MAIN + 1, z0, x1 + (d == 0 || d == 2 ? 1 : 0), MAIN + 3, z1 + (d == 1 || d == 3 ? 1 : 0), k.pal));
            if (s.great == null) s.great = new int[]{f.x(w / 2, w / 2), f.z(w / 2, w / 2), n, d, f.x(f.door(), 4), f.z(f.door(), 4)};
            b.at(f, d);
            return true;
        }
        return false;
    }

    private void piece(int order, Frame f, java.util.function.Consumer<Vox> c) { s.piece(order, f.x0 - 1, f.z0 - 1, f.x0 + f.w, f.z0 + f.w, c); }

    // ---------------------------------------------------------------- the copies

    /** One copy of the area's room, with a doorway {@code reach} blocks out to the way in front of it. */
    void copied(int x0, int z0, int y, int d, int w, int deep, long h, int reach) {
        Frame f = new Frame(x0, z0, w, d);
        boolean real = Gen.unit(h) < 1 / 40.0;
        int odd = real ? 0 : (int) Math.floorMod(h >> 9, 24L);                             // (a copy goes wrong now and then)
        s.piece(20, x0 - 5, z0 - 5, x0 + w + 4, z0 + w + 4, v -> {
            Pal p = real ? kind() == Room.OFFICE || kind() == Room.WAITING ? Pal.OFFICE : Pal.HOME : Pal.COPY;
            f.dig(v, 0, y + 1, 0, w - 1, y + 4, deep - 1, p);
            f.dig(v, 1, y + 1, -4, 1, y + 2, -1, p);
            if (real) f.fill(v, 6, y + 2, deep, 7, y + 3, deep, Mat.PANE_LIT);
        });
        s.piece(34, x0 - 5, z0 - 5, x0 + w + 4, z0 + w + 4, v -> {
            if (odd == 1) f.rock(v, 2, y + 1, 2, w - 1, y + 1, deep - 1);                     // set in the floor to its knees
            furnish(v, f, kind(), y + 1, real, odd == 2 ? 1 : odd == 3 ? 3 : 0, h);
            if (real || (h >> 20 & 3) != 0) f.put(v, 4, y + 4, 4, real ? Mat.STRIP : Mat.BULB, real ? 0 : (h >> 24 & 7) == 0 ? 1 : 0);
        });
    }

    /** The one that isn't a copy: a bed, a desk, a sofa, a table, a cot. Everything they were all made from is in it. */
    void theFirst(Vox v, int x0, int z0) {
        Frame f = new Frame(x0, z0, 9, 0);
        int y = MAIN + 1;
        Object[][] all = {{"lh_bed_blue", 1, 0, 7, 0}, {"lh_side_lamp", 3, 0, 8, 0}, {"lh_crib", 5, 0, 8, 0}, {"lh_side_lamp", 8, 0, 8, 0}, {"lh_wardrobe", 8, 0, 6, 3}, {"of_desk_crt_off", 8, 0, 3, 3}, {"of_chair", 7, 0, 3, 1},
                {"of_sofa", 0, 0, 3, 1}, {"lh_tv_old", 0, 0, 5, 1}, {"of_plant", 0, 0, 0, 0}, {"lh_table_set", 6, 0, 0, 0}, {"lh_picture_same", 4, 1, 8, 0}, {"lh_clock", 0, 2, 4, 1}};
        for (Object[] a : all) f.thing(v, (String) a[0], (int) a[1], y + (int) a[2], (int) a[3], (int) a[4], true);
        v.put(x0 + 4, y, z0 + 4, Mat.LITTLE_ROOM, 0);
    }

    /** The furniture of a room nine by nine, always in the same places. {@code few}: 1, only one thing was copied; 3, it was copied again on top of itself. */
    private void furnish(Vox v, Frame f, Room k, int y, boolean real, int few, long h) {
        Object[][] all = switch (k) {
            case BEDROOM -> new Object[][]{{"lh_bed_blue", 4, 0, 7, 0}, {"lh_side_lamp", 6, 0, 8, 0}, {"lh_wardrobe", 8, 0, 4, 3}, {"lh_tv_old", 0, 0, 5, 1}, {"lh_chair", 0, 0, 7, 1}, {"lh_picture_same", 2, 1, 8, 0}};
            case OFFICE -> new Object[][]{{"of_desk_crt_off", 4, 0, 5, 2}, {"of_chair", 4, 0, 7, 0}, {"of_files_a", 8, 0, 3, 3}, {"of_files_b", 8, 0, 4, 3}, {"of_plant", 8, 0, 8, 3}, {"of_bin", 6, 0, 6, 0}, {"lh_clock", 4, 2, 8, 0}, {"of_box", 0, 0, 8, 1}};
            case WAITING -> new Object[][]{{"of_sofa", 3, 0, 8, 0}, {"of_sofa", 8, 0, 6, 3}, {"of_sofa", 0, 0, 5, 1}, {"of_table_coffee", 3, 0, 5, 0}, {"of_plant", 8, 0, 8, 3}, {"of_cooler", 8, 0, 2, 3}, {"lh_clock", 4, 2, 8, 0}};
            case KITCHEN -> new Object[][]{{"lh_table_set", 3, 0, 4, 0}, {"lh_fridge", 8, 0, 2, 3}, {"lh_counter_white", 8, 0, 3, 3}, {"lh_stove", 8, 0, 4, 3}, {"lh_counter_white", 8, 0, 5, 3}, {"lh_picture_same", 0, 1, 5, 1}, {"lh_clock", 4, 2, 8, 0}};
            case NURSERY -> new Object[][]{{"lh_crib", 4, 0, 7, 0}, {"lh_dresser", 8, 0, 4, 3}, {"lh_armchair_grey", 0, 0, 6, 1}, {"lh_side_lamp", 0, 0, 8, 1}, {"lh_picture_same", 2, 1, 8, 0}};
        };
        for (int n = 0; n < all.length; n++) {
            if (few == 1 && n != 0) continue;
            for (int up = 0; up < Math.max(1, few == 3 && n == 0 ? 3 : 1); up++) f.thing(v, (String) all[n][0], (int) all[n][1], y + (int) all[n][2] + up, (int) all[n][3], (int) all[n][4], real);
        }
    }

    /** A chamber with one wall cut open: the same room, twelve times, four across and three up, all lit. Only the lowest can be walked into. One of them is right. */
    private void wallOfRooms(Frame f, long h) {
        int right = (int) Math.floorMod(h, 12L);
        piece(15, f, v -> {
            f.open(v, 0, MAIN + 1, 0, 39, MAIN + 19, 27, Pal.HALL);
            for (int a = 0; a < 4; a++) for (int up = 0; up < 3; up++) {
                Pal p = up * 4 + a == right ? kind() == Room.OFFICE || kind() == Room.WAITING ? Pal.OFFICE : Pal.HOME : Pal.COPY;
                f.open(v, 1 + a * 10, MAIN + 1 + up * 6, 29, 8 + a * 10, MAIN + 5 + up * 6, 37, p);
                f.open(v, 1 + a * 10, MAIN + 1 + up * 6, 28, 8 + a * 10, MAIN + 5 + up * 6, 28, p);
            }
        });
        piece(34, f, v -> {
            for (int a = 0; a < 4; a++) for (int up = 0; up < 3; up++) {
                boolean real = up * 4 + a == right;
                Frame q = new Frame(f.x0, f.z0, f.w, f.d) ;
                part(v, q, 1 + a * 10, 29, MAIN + 1 + up * 6, real, h);
                f.put(v, 4 + a * 10, MAIN + 5 + up * 6, 32, real ? Mat.STRIP : Mat.BULB, 0);
            }
        });
        if ((h >> 5 & 1) == 0) s.piece(50, f.x0, f.z0, f.x0 + 39, f.z0 + 39, v -> { for (int u = 5; u < 40; u += 10) f.put(v, u, MAIN + 8, 14, Mat.GLOW, 11); });
    }

    /** The room's things eight wide, for the wall of rooms. */
    private void part(Vox v, Frame f, int u, int w, int y, boolean real, long h) {
        switch (kind()) {
            case BEDROOM -> { f.thing(v, "lh_bed_blue", u + 3, y, w + 7, 0, real); f.thing(v, "lh_side_lamp", u + 5, y, w + 8, 0, real); f.thing(v, "lh_wardrobe", u + 7, y, w + 4, 3, real); f.thing(v, "lh_tv_old", u, y, w + 4, 1, real); }
            case OFFICE -> { f.thing(v, "of_desk_crt_off", u + 4, y, w + 4, 2, real); f.thing(v, "of_chair", u + 4, y, w + 6, 0, real); f.thing(v, "of_files_a", u + 7, y, w + 8, 0, real); f.thing(v, "of_plant", u, y, w + 8, 0, real); }
            case WAITING -> { f.thing(v, "of_sofa", u + 2, y, w + 8, 0, real); f.thing(v, "of_table_coffee", u + 2, y, w + 5, 0, real); f.thing(v, "of_plant", u + 7, y, w + 8, 0, real); f.thing(v, "of_sofa", u, y, w + 4, 1, real); }
            case KITCHEN -> { f.thing(v, "lh_table_set", u + 3, y, w + 3, 0, real); f.thing(v, "lh_fridge", u + 7, y, w + 8, 0, real); f.thing(v, "lh_counter_white", u + 6, y, w + 8, 0, real); f.thing(v, "lh_stove", u + 5, y, w + 8, 0, real); }
            case NURSERY -> { f.thing(v, "lh_crib", u + 3, y, w + 7, 0, real); f.thing(v, "lh_dresser", u + 7, y, w + 4, 3, real); f.thing(v, "lh_armchair_grey", u, y, w + 5, 1, real); }
        }
    }

    // ---------------------------------------------------------------- the flats

    /** A court open to the sky between two slabs of flats: galleries five floors up them, a stair, and above that windows as far as you can see. */
    private void court(Frame f, long h) {
        int w = f.w, a = 12, b = w - 13, units = w / 8, floors = 5;
        piece(14, f, v -> {
            f.open(v, 0, MAIN + 1, a, w - 1, TOP, b, Pal.FLATS);
            f.dig(v, f.door() - 1, MAIN + 1, 0, f.door() + 2, MAIN + 3, a - 1, Pal.FLATS);           // in under the first slab
            for (int y = MAIN; y < TOP - 4; y += 4) for (int side = 0; side < 2; side++) for (int u = 0; u < w - 1; u++) {
                int k = (y - MAIN) / 4, at = u % 8, unit = u / 8;
                long q = Gen.hash(h, unit * 2 + side, k, 5);
                if (at == 0 || at == 1 || at == 7 || k == 0 && side == 0 && Math.abs(u - f.door()) < 5) continue;
                boolean lit = k > floors ? Gen.unit(q) < .06 : Gen.unit(q) < .14;
                if (at == 3 || at == 4 || at == 6) f.fill(v, u, y + 2, side == 0 ? a - 1 : b + 1, u, y + 3, side == 0 ? a - 1 : b + 1, lit ? Mat.PANE_LIT : Mat.PANE);
            }
            for (int y = MAIN + 4; y < TOP - 4; y += 4) for (int x = 4; x + 4 < b - a; x += 8) for (int e = 0; e < 2; e++) {   // the two ends: windows and shallow balconies
                int u = e == 0 ? 0 : w - 1, out = e == 0 ? -1 : w;
                boolean lit = Gen.unit(Gen.hash(h, x + e, y, 6)) < .07;
                f.fill(v, out, y + 2, a + x, out, y + 3, a + x + 2, lit ? Mat.PANE_LIT : Mat.PANE);
                f.fill(v, u, y, a + x - 1, u, y, a + x + 3, Mat.CONCRETE);
                for (int z = -1; z <= 3; z++) f.put(v, u, y + 1, a + x + z, Mat.RAILING, f.dir(e == 0 ? 1 : 3));
            }
        });
        // the galleries: three blocks of floor in front of the doors, a rail, and a flight from each to the next, just outside it
        piece(22, f, v -> {
            for (int side = 0; side < 2; side++) for (int k = 0; k <= floors; k++) {
                int y = MAIN + 4 * k, in = side == 0 ? a : b, dv = side == 0 ? 1 : -1, look = side == 0 ? 2 : 0;
                int fu = 10 + (k & 1) * 10;                                                // where this floor's flight starts
                int lu = 10 + (k - 1 & 1) * 10 + 5;                                         // and where the one from below arrives
                for (int u = 0; u < w; u++) for (int q = 0; q < 3 && k > 0; q++) f.fill(v, u, y, in + dv * q, u, y, in + dv * q, Mat.CONCRETE);
                if (k > 0) f.fill(v, lu, y, in + dv * 3, lu, y, in + dv * 3, Mat.CONCRETE);
                if (k > 0 && k < floors) f.fill(v, fu, y, in + dv * 3, fu, y, in + dv * 3, Mat.CONCRETE);
                for (int u = 0; u < w && k > 0; u++) {
                    boolean gap = u == lu || k < floors && u == fu;
                    f.put(v, u, y + 1, in + dv * (gap ? 3 : 2), Mat.RAILING, f.dir(look));
                }
                if (k < floors) for (int c = 0; c < 4; c++) {
                    v.set(f.x(fu + 1 + c, in + dv * 3), y + 1 + c, f.z(fu + 1 + c, in + dv * 3), Mat.STAIRS, f.dir(1));
                    if (c > 0 && k == 0) f.fill(v, fu + 1 + c, y + 1, in + dv * 3, fu + 1 + c, y + c, in + dv * 3, Mat.CONCRETE);
                }
                for (int n = 0; n < units; n++) {
                    int u = n * 8 + 1, wall = side == 0 ? a - 1 : b + 1;
                    long q = Gen.hash(h, n * 2 + side, k, 7);
                    boolean way = k == 0 && side == 0 && u + 6 > f.door() - 3 && u - 1 < f.door() + 4;
                    if (k > 0) f.put(v, u + 3, y + 3, in, Mat.BULKHEAD, f.dir(side == 0 ? 0 : 2));
                    if (way) continue;
                    if (Gen.unit(q) < .22) flat(v, f, u, wall, side == 0 ? -1 : 1, y, q);
                    else { f.put(v, u, y + 1, in, Mat.DARK_DOOR, f.dir(side == 0 ? 0 : 2)); f.put(v, u, y + 2, in, Mat.DARK_DOOR, f.dir(side == 0 ? 0 : 2)); }
                }
            }
        });
        // what's in the middle of the court: a square of dead grass that's concrete, benches, a lamp or two
        piece(33, f, v -> {
            int m = (a + b) / 2;
            for (int u = 8; u < w - 8; u += 14) { f.put(v, u, MAIN + 1, m, Mat.BENCH, f.dir(0)); f.put(v, u + 5, MAIN + 1, m + 2, Mat.LANTERN, 0); }
        });
        s.piece(50, f.x0, f.z0, f.x0 + w - 1, f.z0 + w - 1, v -> { for (int u = 4; u < w; u += 8) for (int q = a + 5; q < b; q += 6) { f.put(v, u, MAIN + 9, q, Mat.GLOW, 12); f.put(v, u, MAIN + 24, q, Mat.GLOW, 13); } });
    }

    /** A flat whose door is off: one room, seven by nine, the same as the last one. */
    private void flat(Vox v, Frame f, int u, int wall, int dv, int y, long h) {
        boolean real = Gen.unit(h >> 3) < 1 / 40.0;
        Pal p = real ? Pal.HOME : Pal.COPY;
        int near = wall + dv, far = wall + dv * 9;
        f.dig(v, u, y + 1, wall, u, y + 2, wall, p);
        f.dig(v, u, y + 1, near, u + 5, y + 3, far, p);
        int l = dv < 0 ? 0 : 2, back = dv < 0 ? 2 : 0;                                      // things against the far wall look back at the door
        // (seen from the court, both slabs' flats are laid out the same way round)
        f.thing(v, "lh_tv_old", u + 5, y + 1, wall + dv * 5, 3, real);
        f.thing(v, "lh_sofa_grey", u + 2 + (dv < 0 ? 1 : 0), y + 1, near + dv, back == 2 ? 0 : 2, real);
        f.thing(v, "lh_bed_pink", dv < 0 ? u + 3 : u + 2, y + 1, dv < 0 ? far + 1 : far - 1, back, real);
        f.thing(v, "lh_side_lamp", dv < 0 ? u + 1 : u + 5, y + 1, far, back, real);
        if (real || (h >> 11 & 1) == 0) f.put(v, u + 2, y + 3, wall + dv * 4, Mat.BULB, 0);
    }

    // ---------------------------------------------------------------- the machines

    /** 0: three great turbines, with a walkway over them. 1: round vats, brim-full. 2: one press, over and over. */
    private void machines(Frame f, int kind, long h) {
        int w = f.w, high = 22;
        piece(15, f, v -> f.open(v, 0, MAIN + 1, 0, w - 1, MAIN + high, w - 1, Pal.WORKS));
        piece(16, f, v -> {
            for (int u = 6; u < w; u += 11) f.fill(v, u, MAIN + high, 0, u + 1, MAIN + high, w - 1, Mat.STEEL);
            if (kind == 0) for (int c = 0; c < (w > 50 ? 3 : 2); c++) {
                int m = 12 + c * 16;
                for (int q = 9; q < w - 8; q++) for (int e = -6; e <= 6; e++) for (int y = 1; y <= 11; y++) {
                    double t = Math.hypot(e, y - 5);
                    int run = Math.floorMod(q - 9, 10);
                    if (y <= 3 && Math.abs(e) <= 5) f.fill(v, m + e, MAIN + y, q, m + e, MAIN + y, q, Mat.CONCRETE);
                    else if (t <= (run == 0 ? 6.2 : run == 5 ? 5.8 : 5.2)) f.fill(v, m + e, MAIN + y, q, m + e, MAIN + y, q, run == 0 ? Mat.DARK : Mat.STEEL);
                }
            }
            if (kind == 1) for (int a = 11; a < w - 6; a += 17) for (int b = 11; b < w - 6; b += 17) for (int e = -6; e <= 6; e++) for (int q = -6; q <= 6; q++) {
                double t = Math.hypot(e, q);
                if (t > 6.3) continue;
                if (t > 5.2) f.fill(v, a + e, MAIN + 1, b + q, a + e, MAIN + 7, b + q, Mat.STEEL);
                else { f.fill(v, a + e, MAIN + 1, b + q, a + e, MAIN + 5, b + q, Mat.DARK); v.set(f.x(a + e, b + q), MAIN + 6, f.z(a + e, b + q), Mat.WATER, 0); }
            }
        });
        piece(23, f, v -> {
            if (kind != 2) {                                                                 // the walkway: along the left wall, and across
                int y = MAIN + (kind == 0 ? 13 : 9);
                int across = kind == 0 ? w / 2 : 19;
                for (int c = 0; c < y - MAIN; c++) for (int e = 0; e < 2; e++) v.set(f.x(e, 3 + c), MAIN + 1 + c, f.z(e, 3 + c), Mat.STAIRS, f.dir(2));
                for (int q = 3 + y - MAIN; q < w; q++) for (int e = 0; e < 2; e++) f.put(v, e, y, q, Mat.GRATING, 0);
                for (int q = 3 + y - MAIN; q < w; q++) if (q < across || q > across + 1) f.put(v, 1, y + 1, q, Mat.RAILING, f.dir(1));
                for (int u = 2; u < w; u++) for (int e = 0; e < 2; e++) { f.put(v, u, y, across + e, Mat.GRATING, 0); f.put(v, u, y + 1, across + e, Mat.RAILING, f.dir(e == 0 ? 0 : 2)); }
            }
            if (kind == 2) {
                int one = (int) Math.floorMod(h, 24L), n = 0;
                for (int q = 7; q + 2 < w - 2; q += 5) for (int u = 3; u + 3 < w - 1; u += 6, n++) f.thing(v, "of_press", u, MAIN + 1, q, 0, n == one && (h >> 9 & 3) == 0);
            }
        });
        piece(34, f, v -> {
            for (int u = 6; u + 3 < w; u += 7) {
                long q = Gen.hash(h, u, 1, 9);
                if (Math.abs(u - f.door()) < 6) continue;
                String[] of = {"of_boiler", "of_tank", "of_switchboard", "of_exchange", "of_pump", "of_gauges"};
                f.thing(v, of[(int) (q & 7) % 6], u + 1, MAIN + 1, 0 + (((q & 7) % 6) == 0 ? 1 : 0), 2, (q >> 5 & 15) == 0);
                if (kind != 1) f.thing(v, of[(int) (q >> 9 & 7) % 6], u, MAIN + 1, w - 1 - (((q >> 9 & 7) % 6) == 0 ? 1 : 0), 0, false);
            }
            for (int q = 2; q < w - 2; q++) { f.put(v, w - 1, MAIN + 5, q, Mat.PIPES, f.dir(1)); f.put(v, w - 1, MAIN + 6, q, Mat.PIPES, f.dir(1)); if (q % 9 == 4) f.put(v, w - 1, MAIN + 9, q, Mat.BULKHEAD, f.dir(1)); }
            for (int u = 8; u < w; u += 11) for (int q = 6; q < w - 4; q += 12) for (int e = 0; e < 3; e++) if ((Gen.hash(h, u, q, 12) & 3) != 0) f.put(v, u, MAIN + high, q + e, Mat.STRIP, f.d % 2 == 0 ? 2 : 0);
        });
        s.piece(50, f.x0, f.z0, f.x0 + w - 1, f.z0 + w - 1, v -> { for (int u = 4; u < w; u += 9) for (int q = 5; q < w; q += 9) if ((Gen.hash(h, u, q, 13) & 3) != 0) { f.put(v, u, MAIN + 15, q, Mat.GLOW, 11); f.put(v, u, MAIN + 6, q, Mat.GLOW, 11); } });
    }

    // ---------------------------------------------------------------- the archive

    /** A small room of shelves, off a corridor. */
    void stackRoom(int x0, int z0, int d, long h) {
        Frame f = new Frame(x0, z0, 9, d);
        int kind = (int) (h >> 4 & 3);
        s.piece(20, x0 - 5, z0 - 5, x0 + 13, z0 + 13, v -> { f.dig(v, 0, MAIN + 1, 0, 8, MAIN + 4, 8, Pal.ARCHIVE); f.dig(v, 1, MAIN + 1, -4, 1, MAIN + 2, -1, Pal.ARCHIVE); });
        s.piece(34, x0 - 5, z0 - 5, x0 + 13, z0 + 13, v -> {
            if (kind == 3) { f.thing(v, "of_desk_papers", 4, MAIN + 1, 4, 2, true); f.thing(v, "of_chair", 4, MAIN + 1, 6, 0, true); for (int q = 2; q < 9; q++) f.thing(v, "of_files_a", 8, MAIN + 1, q, 3, true); f.thing(v, "of_box", 1, MAIN + 1, 7, 0, true); }
            else for (int u = 3; u < 9; u += 3) for (int q = 1; q < 8; q++) { f.thing(v, "of_shelf_archive", u, MAIN + 1, q, 3, (h >> 7 & 1) == 0); f.thing(v, "of_shelf_archive", u + 1 < 9 ? u + 1 : u, MAIN + 1, q, 1, (h >> 7 & 1) == 0); }
            f.put(v, 2, MAIN + 4, 4, Mat.STRIP, ((h >> 13 & 7) == 0 ? 1 : 0) | (f.d % 2 == 0 ? 2 : 0));
        });
    }

    /** Files from the floor to a ceiling you can't make out, in rows with two blocks between them. Nobody could reach most of them. */
    private void stacks(Frame f, long h) {
        int w = f.w, up = 5 + (int) (h & 3);
        piece(15, f, v -> f.open(v, 0, MAIN + 1, 0, w - 1, MAIN + 2 * up + 6, w - 1, Pal.ARCHIVE));
        piece(34, f, v -> {
            for (int u = 1; u + 1 < w; u += 4) for (int q = 4; q < w - 3; q++) {
                if (q >= w / 2 - 1 && q <= w / 2 + 1) continue;                                    // a way across, half way down
                for (int k = 0; k < up; k++) {
                    long c = Gen.hash(h, u * 64 + q, k, 3);
                    boolean real = (c & 31) != 0 && k < 2;
                    f.thing(v, "of_shelf_archive", u, MAIN + 1 + 2 * k, q, 3, real);
                    f.thing(v, "of_shelf_archive", u + 1, MAIN + 1 + 2 * k, q, 1, real);
                }
            }
            for (int u = 3; u < w; u += 8) for (int q = 5; q < w - 2; q += 9) if ((Gen.hash(h, u, q, 4) & 3) != 0) for (int e = 0; e < 2; e++) f.put(v, u, MAIN + 6, q + e, Mat.GLOW, 11);
            f.thing(v, "of_desk_papers", 2, MAIN + 1, 1, 2, true);
            f.thing(v, "of_boxes", w - 3, MAIN + 1, 1, 2, true);
        });
        s.piece(41, f.x0, f.z0, f.x0 + w - 1, f.z0 + w - 1, v -> { for (int u = 3; u < w; u += 4) for (int q = 5; q < w - 2; q += 9) for (int e = 0; e < 3; e++) Sector.under(v, f.x(u, q + e), MAIN + 2 * up + 6, f.z(u, q + e), Mat.STRIP, f.d % 2 == 0 ? 2 : 0); });
    }

    /** Rows of seats going down to a stage. All of them concrete but one. The microphone's on. */
    private void auditorium(Frame f, long h) {
        int w = f.w, rows = 15, m = w / 2;
        int own = (int) Math.floorMod(h, 13L), seat = 3 + 2 * (int) Math.floorMod(h >> 8, 9L);
        piece(15, f, v -> {
            f.open(v, 0, MAIN + 1, 0, w - 1, MAIN + 11, w - 1, Pal.AUDITORIUM);
            for (int n = 0; n < rows; n++) f.open(v, 0, MAIN + 1 - n / 2 - 1, 5 + n * 2, w - 1, MAIN, w - 1, Pal.AUDITORIUM);
            int low = MAIN - (rows - 1) / 2 - 1;
            f.fill(v, 6, low + 1, w - 11, w - 7, low + 1, w - 1, Mat.SLATS);                             // the stage
            f.rock(v, 0, low + 1, w - 11, 4, MAIN + 11, w - 1); f.rock(v, w - 5, low + 1, w - 11, w - 1, MAIN + 11, w - 1);
        });
        piece(23, f, v -> {
            int low = MAIN - (rows - 1) / 2 - 1;
            v.set(f.x(5, w - 12), low + 1, f.z(5, w - 12), Mat.STAIRS, f.dir(1));
            for (int n = 0; n < rows; n++) if (n % 2 == 0) for (int u = 0; u < w; u++)                      // a step at every second row, all the way across
                v.set(f.x(u, 5 + n * 2), MAIN - n / 2, f.z(u, 5 + n * 2), Mat.STAIRS, f.dir(0));
            for (int n = 0; n < rows - 1; n++) for (int u = 2; u < w - 2; u++) {
                if (Math.abs(u - m) < 2 || u % 14 == 7) continue;
                int y = MAIN + 1 - n / 2 - 1;
                f.thing(v, Gen.unit(Gen.hash(h, u, n, 2)) < .7 ? "studio_theatre_seat_up" : "studio_theatre_seat", u, y, 6 + n * 2, 2, n == own && u == seat);
            }
            f.thing(v, "studio_podium", m, low + 2, w - 8, 0, true);
            f.thing(v, "studio_mic", m, low + 2, w - 9, 0, true);
            if ((h >> 14 & 1) == 0) f.thing(v, "studio_grand_piano", m + 8, low + 2, w - 7, 0, (h >> 15 & 3) == 0);
            for (int u = m - 2; u <= m + 2; u++) f.put(v, u, MAIN + 5, w - 9, Mat.GLOW, 15);
            for (int u = 8; u < w; u += 13) for (int q = 5; q < w - 14; q += 9) { f.put(v, u, MAIN + 11, q, Mat.STRIP, 0); f.put(v, u, MAIN + 5, q, Mat.GLOW, 10); }
        });
    }
}
