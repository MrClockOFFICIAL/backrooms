package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsGenerator.K_AIR;
import static net.lal.backrooms.BackroomsGenerator.K_BLOCK;
import static net.lal.backrooms.BackroomsGenerator.K_BOX;
import static net.lal.backrooms.BackroomsGenerator.K_CAP;
import static net.lal.backrooms.BackroomsGenerator.K_CARPET;
import static net.lal.backrooms.BackroomsGenerator.K_PROP;
import static net.lal.backrooms.BackroomsGenerator.K_SHELVING;
import static net.lal.backrooms.BackroomsGenerator.K_STAIRS;
import static net.lal.backrooms.BackroomsGenerator.K_WALL;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.ArchBlock;
import net.lal.backrooms.level0.L0Planner.Ctx;
import net.lal.backrooms.level0.L0Planner.Kind;
import net.lal.backrooms.level0.L0Planner.Zone;
import net.minecraft.core.Direction;

/**
 * The kinds of space Level 0 is built from, each laying out one zone (see {@link L0Planner}). Each has its own
 * randomised sizes and variations:
 * <ul>
 * <li><b>offices</b>: rectangular rooms of every size off one another, doorways, square columns in the big
 * ones, half-height partition walls with a wooden cap, the odd supply closet;</li>
 * <li><b>large open rooms</b>: wide halls, higher ceilings, square columns in a grid, rows of lights, now and
 * then a partial wall standing alone, or a stop sign that stops nothing;</li>
 * <li><b>corridors</b>: long straight halls of different widths crossing in L's, T's and fours, branches and
 * dead ends (on the bottom floor, sometimes with holes in the floor: the pitfalls);</li>
 * <li><b>unusual spaces</b>: storage and maintenance rooms (concrete, shelving, boxes, dim), a heap of
 * furniture in an empty hall, a floor of square holes, a colonnade of arched windows, an abandoned
 * laboratory, and (rarely) an indoor street of garage doors;</li>
 * <li>and through it all, the section's <b>tall spaces</b> (atriums with balconies; open halls and shafts you
 * can fall down) and <b>stairwells</b>.</li>
 * </ul>
 */
public final class L0Modules {
    private L0Modules() {}

    /** Wallpapers the kinds favour (indices into BackroomsMod.WALLPAPERS): mostly the classic one. */
    private static int paper(Random r, Kind k) {
        int roll = r.nextInt(100);
        if (roll < 55) return 0;
        int[] pool = switch (k) {
            case OFFICE -> new int[]{1, 4, 5, 7, 8};
            case OPEN -> new int[]{1, 4, 7, 8};
            case CORRIDORS -> new int[]{3, 6, 9, 2};
            case FURNISHED -> new int[]{5, 2, 3, 7, 4};
            default -> new int[]{9, 2, 3, 6};
        };
        return pool[r.nextInt(pool.length)];
    }

    /** The finishes of a V3 zone [DEFAULT mapping]: 0 classic, 1 pale, 2 arcade, 3 manor, 4 waiting, 5 red. */
    static int finish(Ctx c, Zone z) {
        L0Config f = L0Config.get();
        double[] w = {f.finClassic, f.finPale, f.finArcade, f.finManor, f.finWaiting, f.finRed};
        if (c.k > 0) {                                  // [ANSWER 19 Dec] upper floors: mostly yellow, but each floor has its own random design
            if (c.floorMood == null) { c.floorMood = new double[6]; double rest = 0.15 + 0.2 * c.r.nextDouble(); c.floorMood[0] = 1 - rest; double t = 0; for (int i = 1; i < 6; i++) t += (c.floorMood[i] = c.r.nextDouble() * c.r.nextDouble()); for (int i = 1; i < 6; i++) c.floorMood[i] *= rest / Math.max(t, 1e-6); }
            w = c.floorMood.clone();
        }
        if (z.near) for (int i = 1; i < 6; i++) w[i] *= f.hybridKeep;
        double[] bias;
        if (z.rise < 0) bias = new double[]{1.0, 0.5, 0.2, 0.2, 0.2, 0};            // sunken: leans damp (worn classic below)
        else if (z.rise == 0) bias = new double[]{1.2, 1, 1, 0.8, 0.8, 0.5};        // the main floor: mostly classic
        else bias = new double[]{0.4, 1.6, 0.8, 2.2, 2.2, 1.5};                     // raised: manor, waiting, pale
        double tot = 0;
        for (int i = 0; i < w.length; i++) tot += w[i] *= bias[i];
        double roll = c.r.nextDouble() * tot;
        for (int i = 0; i < w.length; i++) { roll -= w[i]; if (roll < 0) return i; }
        return 0;
    }

    /** Test hook: when set, V3 fills add each zone's area to [finish][0 main, 1 sunken, 2 raised]. */
    public static long[][] finStats;

    private static int paperV3(Ctx c, Zone z) {
        Random r = c.r;
        int fin = z.fin = finish(c, z);
        if (finStats != null) finStats[fin][z.rise < 0 ? 1 : z.rise > 0 ? 2 : 0] += (long) (z.x1 - z.x0 + 1) * (z.z1 - z.z0 + 1);
        return switch (fin) {
            case 1 -> 11;                                                            // leaf
            case 2 -> 10;                                                            // diamond
            case 3 -> r.nextInt(3) == 0 ? 5 : 12;                                    // gilt (or the old damask)
            case 4 -> 13;                                                            // silver
            case 5 -> 2;                                                             // floral, on red carpet
            default -> z.near && r.nextDouble() >= L0Config.get().hybridKeep ? 0 : (z.rise < 0 && r.nextInt(3) == 0) || r.nextDouble() < L0Config.get().wornClassic ? 9 : paper(r, z.kind);
        };
    }

    public static void fill(Ctx c, Zone z) {
        if (z.photo) { ThePhoto.fill(c, z); return; }
        Random r = c.r;
        z.paper = c.L.v3 && z.kind != Kind.FURNISHED ? paperV3(c, z) : paper(r, z.kind);
        if (z.scale > 0) z.paper = 0;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.L.paper[x][q] = z.paper;
        if (z.scale > 0) { L0Scale.fill(c, z); return; }
        switch (z.kind) {
            case OFFICE -> { if (c.L.v4) L0Rooms.office(c, z); else office(c, z); }
            case OPEN -> { if (c.L.v4) L0Rooms.hall(c, z); else open(c, z); }
            case CORRIDORS -> { if (c.L.v4) L0Rooms.corridors(c, z); else corridors(c, z); }
            case FURNISHED -> L0Home.fill(c, z);
            default -> unusual(c, z);
        }
        if (c.L.v3 && (z.kind != Kind.FURNISHED || z.fin > 0)) {                    // the finish's floor [DEFAULT]: red carpet, wood (manor), pale carpet (pale halls), mustard carpet (waiting rooms)
            int style = switch (z.fin) { case 1, 3 -> 2; case 2 -> 3; case 4 -> 1; case 0 -> c.r.nextInt(4) == 0 ? 1 : 0; default -> 0; };    // [DEFAULT]: round downlights in pale and manor rooms, slits in the arcade, four-tube panels in waiting rooms (and a quarter of the classic)
            if (style != 0) for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if (c.mine(z, x, q)) c.L.lightStyle[x][q] = (byte) style;
            if (z.want >= 4)                                                         // now and then a bare tube hanging crooked [DEFAULT: about 1 column in 400 that has no lamp]
                for (int x = z.x0 + 2; x <= z.x1 - 2; x++) for (int q = z.z0 + 2; q <= z.z1 - 2; q++)
                    if (c.mine(z, x, q) && c.L.light[x][q] == 0 && c.r.nextInt(400) == 0) c.L.hang[x][q] = true;
            int mat = switch (z.fin) { case 5 -> 4; case 3 -> 5; case 4 -> 6; case 1 -> 7; default -> 0; };
            if (mat != 0) for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if (c.mine(z, x, q) && c.L.floorMat[x][q] == 0) c.L.floorMat[x][q] = mat;
        }
    }

    // ------------------------------------------------------------------ offices

    private static void office(Ctx c, Zone z) {
        int h = c.h(z, c.r.nextInt(6) == 0 ? 3 : 4);
        z.height = h;
        List<int[]> rooms = new ArrayList<>();
        rooms(c, z.x0, z.z0, z.x1, z.z1, 6 + c.r.nextInt(5), 14 + c.r.nextInt(14), rooms, 0);
        for (int[] rm : rooms) {
            int rh = c.r.nextInt(8) == 0 ? Math.min(6, h + 1) : h;
            for (int x = rm[0] + 1; x < rm[2]; x++)
                for (int q = rm[1] + 1; q < rm[3]; q++) if (c.mine(z, x, q)) c.open(x, q, rh);
            for (int x = rm[0]; x <= rm[2]; x++) for (int q = rm[1]; q <= rm[3]; q++) if ((x == rm[0] || x == rm[2] || q == rm[1] || q == rm[3]) && c.mine(z, x, q)) c.wall(x, q, rh);
            int w = rm[2] - rm[0], d = rm[3] - rm[1];
            lightGrid(c, z, rm[0] + 1, rm[1] + 1, rm[2] - 1, rm[3] - 1, 4, 5, c.r.nextInt(9) == 0);
            if (w >= 14 && d >= 14 && c.r.nextInt(2) == 0) columns(c, z, rm[0] + 1, rm[1] + 1, rm[2] - 1, rm[3] - 1, 7 + c.r.nextInt(3), 2, rh);
            if (w >= 9 && d >= 7 && c.r.nextInt(6) == 0) partition(c, z, rm);
            if (w <= 8 && d <= 8 && c.r.nextInt(25) == 0) closet(c, z, rm);      // supply closets: rare
        }
        // the rooms open onto one another
        for (int[] a : rooms)
            for (int[] b : rooms) if (a != b) roomDoor(c, z, a, b, h);
    }

    /** Splits a rectangle into rooms between minS and maxS across (sharing their walls). */
    static void rooms(Ctx c, int x0, int z0, int x1, int z1, int minS, int maxS, List<int[]> out, int depth) {
        int w = x1 - x0, d = z1 - z0;
        if ((w <= maxS && d <= maxS && (depth > 0 && c.r.nextInt(3) != 0 || w <= minS * 2 || d <= minS * 2)) || depth > 12) {
            out.add(new int[]{x0, z0, x1, z1});
            return;
        }
        boolean alongX = w >= d;
        int span = alongX ? w : d;
        if (span < 2 * minS) {
            out.add(new int[]{x0, z0, x1, z1});
            return;
        }
        int at = minS + c.r.nextInt(span - 2 * minS + 1);
        if (alongX) {
            rooms(c, x0, z0, x0 + at, z1, minS, maxS, out, depth + 1);
            rooms(c, x0 + at, z0, x1, z1, minS, maxS, out, depth + 1);
        } else {
            rooms(c, x0, z0, x1, z0 + at, minS, maxS, out, depth + 1);
            rooms(c, x0, z0 + at, x1, z1, minS, maxS, out, depth + 1);
        }
    }

    static void roomDoor(Ctx c, Zone z, int[] a, int[] b, int h) {
        if (a[2] == b[0] && a[1] < b[3] && b[1] < a[3]) {
            int from = Math.max(a[1], b[1]) + 1, to = Math.min(a[3], b[3]) - 1;
            if (to - from < 1) return;
            int p = from + c.r.nextInt(to - from + 1), wd = c.r.nextInt(5) == 0 ? 2 : 1;
            if (c.r.nextInt(7) == 0) { p = from; wd = to - from + 1; }                  // now and then, no wall at all
            for (int q = p; q < p + wd && q <= to; q++) if (c.mine(z, a[2], q)) c.door(a[2], q, wd > 2 ? h : 3);
        } else if (a[3] == b[1] && a[0] < b[2] && b[0] < a[2]) {
            int from = Math.max(a[0], b[0]) + 1, to = Math.min(a[2], b[2]) - 1;
            if (to - from < 1) return;
            int p = from + c.r.nextInt(to - from + 1), wd = c.r.nextInt(5) == 0 ? 2 : 1;
            if (c.r.nextInt(7) == 0) { p = from; wd = to - from + 1; }
            for (int x = p; x < p + wd && x <= to; x++) if (c.mine(z, x, a[3])) c.door(x, a[3], wd > 2 ? h : 3);
        }
    }

    static void lightGrid(Ctx c, Zone z, int x0, int z0, int x1, int z1, int sx, int sz, boolean dim) {
        int ox = c.r.nextInt(sx), oz = c.r.nextInt(sz);
        for (int x = x0; x <= x1; x++)
            for (int q = z0; q <= z1; q++)
                if (Math.floorMod(x - x0 - ox, sx) == 0 && Math.floorMod(q - z0 - oz, sz) == 0 && c.mine(z, x, q) && c.L.airTop[x][q] > 0) {
                    int k = dim ? (c.r.nextInt(3) == 0 ? 2 : 0) : (c.r.nextInt(14) == 0 ? 2 : c.r.nextInt(40) == 0 ? 3 : 1);
                    c.light(x, q, k);
                    if (k == 1 && c.r.nextInt(3) != 0 && x + 1 <= x1 && c.mine(z, x + 1, q)) c.light(x + 1, q, 1);   // two-panel fixtures
                }
    }

    /** Square columns in a grid, size s, every `step`. */
    private static void columns(Ctx c, Zone z, int x0, int z0, int x1, int z1, int step, int s, int h) {
        int ox = x0 + step / 2 + c.r.nextInt(3), oz = z0 + step / 2 + c.r.nextInt(3);
        for (int x = ox; x + s - 1 < x1 - 1; x += step)
            for (int q = oz; q + s - 1 < z1 - 1; q += step)
                for (int i = 0; i < s; i++) for (int j = 0; j < s; j++) if (c.mine(z, x + i, q + j)) {
                    c.wall(x + i, q + j, Math.max(h, c.L.ceil[x + i][q + j]));
                    c.L.light[x + i][q + j] = 0;
                }
    }

    /** A half-height partition wall with a wooden cap, part way across a room (like a reception counter). */
    private static void partition(Ctx c, Zone z, int[] rm) {
        boolean alongX = c.r.nextBoolean();
        int len = (alongX ? rm[2] - rm[0] : rm[3] - rm[1]) - 3 - c.r.nextInt(4);
        int at = alongX ? rm[1] + 2 + c.r.nextInt(Math.max(1, rm[3] - rm[1] - 4)) : rm[0] + 2 + c.r.nextInt(Math.max(1, rm[2] - rm[0] - 4));
        int start = (alongX ? rm[0] : rm[1]) + 1;
        for (int i = 0; i < len; i++) {
            int x = alongX ? start + i : at, q = alongX ? at : start + i;
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < 3) continue;
            c.extra(x, 1, q, K_WALL, 0);
            c.extra(x, 2, q, K_WALL, 0);
            c.extra(x, 3, q, K_CAP, 0);
        }
    }

    /** A supply closet: boxes against the walls. */
    private static void closet(Ctx c, Zone z, int[] rm) {
        int n = 1 + c.r.nextInt(3);
        for (int i = 0; i < n; i++) {
            int x = rm[0] + 1 + c.r.nextInt(Math.max(1, rm[2] - rm[0] - 1)), q = c.r.nextBoolean() ? rm[1] + 1 : rm[3] - 1;
            if (c.mine(z, x, q) && c.L.airTop[x][q] >= 2) {
                c.extra(x, 1, q, K_BOX, Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(c.r.nextLong())).ordinal());
                c.L.supplyBoxes++;
            }
        }
    }

    // ------------------------------------------------------------------ large open rooms

    static void open(Ctx c, Zone z) {
        int h = c.h(z, 5 + c.r.nextInt(2));
        z.height = h;
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) if (c.mine(z, x, q)) c.open(x, q, h);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if ((x == z.x0 || x == z.x1 || q == z.z0 || q == z.z1) && c.mine(z, x, q)) c.wall(x, q, h);
        boolean bright = c.r.nextInt(8) == 0;                                       // a great lit ceiling
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, bright ? 2 : 3 + c.r.nextInt(2), bright ? 2 : 4, false);
        int s = c.r.nextInt(3) == 0 ? 3 : 2;
        columns(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 8 + c.r.nextInt(6), s, h);
        // a few freestanding wall pieces, full or half height
        int pieces = c.r.nextInt(4);
        for (int i = 0; i < pieces; i++) {
            boolean alongX = c.r.nextBoolean(), half = c.r.nextBoolean();
            int len = 4 + c.r.nextInt(8);
            int x0 = z.x0 + 3 + c.r.nextInt(Math.max(1, z.w() - 6)), q0 = z.z0 + 3 + c.r.nextInt(Math.max(1, z.d() - 6));
            for (int j = 0; j < len; j++) {
                int x = alongX ? x0 + j : x0, q = alongX ? q0 : q0 + j;
                if (!c.mine(z, x, q) || x >= z.x1 - 1 || q >= z.z1 - 1 || c.L.airTop[x][q] < h) continue;
                if (half) {
                    c.extra(x, 1, q, K_WALL, 0);
                    c.extra(x, 2, q, K_WALL, 0);
                    c.extra(x, 3, q, K_CAP, 0);
                } else c.wall(x, q, h);
            }
        }
        if (c.r.nextInt(7) == 0) {                                                   // a stop sign, out in the middle of nowhere
            int x = (z.x0 + z.x1) / 2 + c.r.nextInt(5) - 2, q = (z.z0 + z.z1) / 2 + c.r.nextInt(5) - 2;
            if (c.mine(z, x, q) && c.L.airTop[x][q] >= 3) c.L.extras.add(new int[]{x, 1, q, K_BLOCK, c.r.nextInt(4) + 2, B_STOP, 0});
        }
    }

    // ------------------------------------------------------------------ corridors

    private static void corridors(Ctx c, Zone z) {
        boolean pits = c.k == 0 && c.r.nextInt(7) == 0 && !c.L.noPits;                               // the pitfalls: wide, dim, holes in the floor
        z.variant = pits ? "pitfalls" : "corridors";
        int h = c.h(z, pits ? 4 : 3 + c.r.nextInt(2));
        z.height = h;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if (c.mine(z, x, q)) c.wall(x, q, h);
        // a few long halls each way, of different widths, broken here and there (dead ends, L's and T's)
        int nx = 1 + c.r.nextInt(3), nz = 1 + c.r.nextInt(3);
        for (int i = 0; i < nx + nz; i++) {
            boolean alongX = i < nx;
            int wdt = pits ? 4 + c.r.nextInt(2) : 2 + c.r.nextInt(c.r.nextInt(3) == 0 ? 4 : 2);
            int span = alongX ? z.d() : z.w();
            if (span < wdt + 4) continue;
            int at = (alongX ? z.z0 : z.x0) + 2 + c.r.nextInt(span - wdt - 3);
            int len = alongX ? z.w() : z.d();
            int a = 1, b = len - 1;
            if (c.r.nextInt(3) == 0) a += c.r.nextInt(len / 3);
            if (c.r.nextInt(3) == 0) b -= c.r.nextInt(len / 3);
            for (int s = a; s < b; s++)
                for (int t = 0; t < wdt; t++) {
                    int x = alongX ? z.x0 + s : at + t, q = alongX ? at + t : z.z0 + s;
                    if (c.mine(z, x, q) && x > z.x0 && q > z.z0 && x < z.x1 && q < z.z1) c.open(x, q, h);
                }
            // lights down the middle
            int step = 4 + c.r.nextInt(3);
            for (int s = a + 1; s < b; s += step) {
                int x = alongX ? z.x0 + s : at + wdt / 2, q = alongX ? at + wdt / 2 : z.z0 + s;
                if (c.mine(z, x, q) && c.L.airTop[x][q] > 0) c.light(x, q, pits ? (c.r.nextInt(3) == 0 ? 2 : 0) : (c.r.nextInt(12) == 0 ? 2 : 1));
            }
            // a few branches off it, some going nowhere
            int branches = c.r.nextInt(4);
            for (int j = 0; j < branches; j++) {
                int s0 = a + c.r.nextInt(Math.max(1, b - a)), blen = 4 + c.r.nextInt(14), dir = c.r.nextBoolean() ? 1 : -1;
                for (int u = 0; u < blen; u++)
                    for (int t = 0; t < 2; t++) {
                        int x = alongX ? z.x0 + s0 + t : at + (dir > 0 ? wdt + u : -1 - u), q = alongX ? at + (dir > 0 ? wdt + u : -1 - u) : z.z0 + s0 + t;
                        if (c.mine(z, x, q) && x > z.x0 && q > z.z0 && x < z.x1 && q < z.z1) c.open(x, q, h);
                    }
            }
        }
        if (pits)
            for (int x = z.x0 + 2; x < z.x1 - 2; x++)
                for (int q = z.z0 + 2; q < z.z1 - 2; q++)
                    if (c.mine(z, x, q) && c.L.airTop[x][q] >= 2 && Math.floorMod(x * 7 + q * 13, 23) == 0)
                        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) if (c.mine(z, x + i, q + j) && c.L.airTop[x + i][q + j] >= 2) c.L.pit[x + i][q + j] = true;
    }

    // ------------------------------------------------------------------ the unusual

    /** Test hook: when >= 0, every unusual zone that can be that kind is (6 pit grid, 7 long hall). */
    public static int forceUnusual = -1;

    private static void unusual(Ctx c, Zone z) {
        L0Config cfg = L0Config.get();
        boolean v3 = c.L.v3;
        if (Stockroom.force && Stockroom.here(c, z)) { Stockroom.aisles(c, z); return; }
        double[] odds = {cfg.storage, cfg.furniturePile, c.k > 0 && !c.L.noPits ? cfg.sunkenHoles : 0, cfg.colonnade, cfg.laboratory, cfg.garageStreet,
                v3 ? cfg.pitGrid : 0, v3 && Math.max(z.w(), z.d()) >= 50 ? cfg.longHall : 0,
                v3 ? cfg.thresholds : 0, v3 ? cfg.deadLights : 0, v3 ? cfg.breakRoom : 0, v3 && Math.max(z.w(), z.d()) >= 30 ? cfg.loneChair : 0,
                v3 ? cfg.livingCorner : 0, v3 ? cfg.lowRooms : 0, v3 && Math.max(z.w(), z.d()) >= 30 ? cfg.exhibit : 0, v3 && Math.min(z.w(), z.d()) >= 30 ? cfg.leaning : 0,
                v3 && Math.max(z.w(), z.d()) >= 30 ? cfg.chamfered : 0,
                v3 && z.w() >= 24 && z.d() >= 16 ? cfg.overhang : 0,
                v3 && z.w() >= 40 && z.d() >= 14 ? cfg.showroom : 0,
                v3 && Math.min(z.w(), z.d()) >= 14 && Math.max(z.w(), z.d()) >= 24 ? cfg.deepFrames : 0,
                v3 && z.w() >= 26 && z.d() >= 18 || v3 && z.w() >= 18 && z.d() >= 26 ? cfg.auditorium : 0,
                v3 && Math.min(z.w(), z.d()) >= 16 && Math.max(z.w(), z.d()) >= 26 ? cfg.attic : 0,
                v3 && Math.min(z.w(), z.d()) >= 18 && Math.max(z.w(), z.d()) >= 22 ? cfg.mannequins : 0,
                v3 && Math.min(z.w(), z.d()) >= 24 && Math.max(z.w(), z.d()) >= 30 ? cfg.store : 0,
                v3 && Math.min(z.w(), z.d()) >= 22 && Math.max(z.w(), z.d()) >= 30 ? cfg.windowWall : 0};
        int pick = L0Planner.pick(c.r, odds);
        if (forceUnusual >= 6 && v3 && forceUnusual < odds.length && odds[forceUnusual] > 0) pick = forceUnusual;      // (forced or not, only where there's room for it)
        switch (pick) {
            case 6 -> { pitGrid(c, z); return; }
            case 7 -> { longHall(c, z); return; }
            case 8 -> { thresholds(c, z); return; }
            case 9 -> { deadLights(c, z); return; }
            case 10 -> { breakRoom(c, z); return; }
            case 11 -> { loneChair(c, z); return; }
            case 12 -> { livingCorner(c, z); return; }
            case 13 -> { lowRooms(c, z); return; }
            case 14 -> { exhibit(c, z); return; }
            case 15 -> { leaning(c, z); return; }
            case 16 -> { chamfered(c, z); return; }
            case 17 -> { overhang(c, z); return; }
            case 18 -> { showroom(c, z); return; }
            case 19 -> { deepFrames(c, z); return; }
            case 20 -> { auditorium(c, z); return; }
            case 21 -> { attic(c, z); return; }
            case 22 -> { mannequins(c, z); return; }
            case 23 -> { store(c, z); return; }
            case 24 -> { windowWall(c, z); return; }
            default -> { }
        }
        switch (pick) {
            case 0 -> { if (Stockroom.here(c, z)) Stockroom.aisles(c, z); else storage(c, z); }
            case 1 -> pile(c, z);
            case 2 -> holes(c, z);
            case 3 -> colonnade(c, z);
            case 4 -> laboratory(c, z);
            default -> garage(c, z);
        }
    }


    // ------------------------------------------------------------------ the new areas of 20 Dec (V3 only; each a variant of an unusual zone) [DEFAULT: every look, size and rarity here is mine, from the author's reference photos]

    /** Open inside, walls round the edge, this high. */
    private static void hall(Ctx c, Zone z, int h) {
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
            if (!c.mine(z, x, q)) continue;
            if (x == z.x0 || x == z.x1 || q == z.z0 || q == z.z1) c.wall(x, q, h); else c.open(x, q, h);
        }
    }

    private static void put(Ctx c, int x, int dy, int q, int idx, net.minecraft.core.Direction f) {
        if (c.in(x, q)) c.L.extras.add(new int[]{x, dy, q, net.lal.backrooms.BackroomsGenerator.K_HOME, f.ordinal(), idx, 0});
    }

    /** Deep Frames (ref 5): damask halls cut by walls three blocks thick, each with a doorway through it like a short tunnel and a light in its lintel; one pillar wears a different paper. */
    private static void deepFrames(Ctx c, Zone z) {
        z.variant = "deep_frames";
        int h = Math.max(5, c.h(z, 5));
        z.height = h;
        z.paper = 5;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.L.paper[x][q] = 5;
        hall(c, z, h);
        boolean alongX = z.w() >= z.d();
        int len = alongX ? z.w() : z.d(), lo = alongX ? z.z0 : z.x0, hi = alongX ? z.z1 : z.x1;
        for (int s = 7; s < len - 5; s += 9) {
            int a0 = lo + 3 + c.r.nextInt(Math.max(1, hi - lo - 8));
            int w2 = c.r.nextInt(3) == 0 ? 6 : 3;                                                   // now and then a wider opening
            for (int t = 0; t < 3; t++) for (int a = lo + 1; a < hi; a++) {
                int x = alongX ? z.x0 + s + t : a, q = alongX ? a : z.z0 + s + t;
                if (!c.mine(z, x, q)) continue;
                c.wall(x, q, h);
                if (a >= a0 && a < a0 + w2) {
                    c.open(x, q, h);
                    c.door(x, q, h - 1);                                                            // the lintel, a block thick
                    c.L.paper[x][q] = 5;
                    if (a == a0 + w2 / 2 && t == 1) c.light(x, q, 1);                               // the light set into it
                }
            }
        }
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 8, 8, true);
        int px = z.x0 + 3 + c.r.nextInt(Math.max(1, z.w() - 6)), pq = z.z0 + 3 + c.r.nextInt(Math.max(1, z.d() - 6));
        if (c.mine(z, px, pq) && c.L.airTop[px][pq] >= h) { c.wall(px, pq, h); c.L.paper[px][pq] = 10; }    // the lattice pillar
    }

    /** The Auditorium (ref 9): a long hall of dark wooden chairs in rows facing a low stage with steps at the front; dim, with the stage lit. */
    private static void auditorium(Ctx c, Zone z) {
        z.variant = "auditorium";
        int h = Math.max(5, c.h(z, 6));
        boolean alongX = z.w() >= z.d();
        int len = alongX ? z.w() : z.d(), lo = alongX ? z.z0 : z.x0, hi = alongX ? z.z1 : z.x1;
        int sMax = Math.min(len - 1, 46), aMax = Math.min(hi - 1, lo + 36);                  // the room itself is at most 46 x 36 [DEFAULT]; the rest of a big zone is an ordinary hall
        if (len > 50 || hi - lo > 40) open(c, z);
        h = Math.max(h, z.height);
        z.height = h;
        for (int s = 0; s <= sMax; s++) for (int a = lo; a <= aMax + 1; a++) {
            int x = alongX ? z.x0 + s : a, q = alongX ? a : z.z0 + s;
            if (!c.mine(z, x, q)) continue;
            boolean ring = s == 0 || s == sMax || a == lo || a == aMax + 1;
            if (ring) c.wall(x, q, h); else c.open(x, q, h);
        }
        int mid = (lo + aMax + 1) / 2;
        net.minecraft.core.Direction toStage = alongX ? net.minecraft.core.Direction.WEST : net.minecraft.core.Direction.NORTH;
        for (int d = -1; d <= 0; d++) {                                                         // the way in: two doors in the far end
            int x = alongX ? z.x0 + sMax : mid + d, q = alongX ? mid + d : z.z0 + sMax;
            if (c.mine(z, x, q) && (alongX ? x < z.x1 : q < z.z1)) { c.open(x, q, h); c.door(x, q, 4); }
        }
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, alongX ? z.x0 + sMax - 1 : aMax, alongX ? aMax : z.z0 + sMax - 1, 6, 6, true);
        for (int s = 1; s <= 6 && s < sMax; s++) for (int a = lo + 1; a <= aMax; a++) {         // the stage: one block high, across the near end
            int x = alongX ? z.x0 + s : a, q = alongX ? a : z.z0 + s;
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < h) continue;
            if (s == 6) {
                if (Math.abs(a - mid) <= 2) c.L.extras.add(new int[]{x, 1, q, K_STAIRS, (alongX ? Direction.WEST : Direction.NORTH).ordinal()});   // the steps down, climbing toward the stage
                continue;
            }
            c.L.extras.add(new int[]{x, 1, q, K_CARPET, 0});
            if (s >= 2 && s <= 4 && (a - lo) % 6 == 3) c.light(x, q, 1);                           // the stage is lit
        }
        for (int s = 10; s < sMax - 2; s += 2) for (int a = lo + 3; a < aMax - 1; a++) {         // rows of chairs with an aisle down the middle
            if (Math.abs(a - mid) <= 1) continue;
            int x = alongX ? z.x0 + s : a, q = alongX ? a : z.z0 + s;
            if (c.mine(z, x, q) && c.L.airTop[x][q] >= h && c.r.nextInt(30) != 0) put(c, x, 1, q, HomeBlocks.I_BENTWOOD, toStage);
        }
        for (int s = 8; s < sMax - 1; s += 6) {                                                     // pillars down the one side
            int x = alongX ? z.x0 + s : lo + 2, q = alongX ? lo + 2 : z.z0 + s;
            if (c.mine(z, x, q)) c.wall(x, q, h);
        }
    }

    /** The Attic Hall (ref 16): a long room whose ceiling slopes down to one side in steps, with a lit skylight row on the slope, green columns, a wooden half-wall and a chandelier. */
    private static void attic(Ctx c, Zone z) {
        z.variant = "attic";
        int top = 6, low = 3;
        z.height = top;
        boolean alongX = z.w() >= z.d();
        int lo = alongX ? z.z0 : z.x0, hi = alongX ? z.z1 : z.x1, span = Math.max(1, hi - lo - 2);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
            if (!c.mine(z, x, q)) continue;
            c.L.paper[x][q] = 0;
            if (x == z.x0 || x == z.x1 || q == z.z0 || q == z.z1) { c.wall(x, q, top); continue; }
            int a = (alongX ? q : x) - lo - 1;
            int hh = top - (int) Math.round((top - low) * Math.max(0, a - span / 3) / (double) Math.max(1, span - span / 3));       // flat over the first third, then down
            c.open(x, q, Math.max(low, hh));
        }
        int len = alongX ? z.w() : z.d();
        for (int s = 4; s < len - 3; s += 5) {
            int a = lo + 1 + span / 2 + span / 4;                                                      // a skylight on the slope (a 2 x 2 pane)
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
                int x = alongX ? z.x0 + s + i : a + j, q = alongX ? a + j : z.z0 + s + i;
                if (c.mine(z, x, q) && c.L.airTop[x][q] > 0 && c.L.light[x][q] == 0) c.L.ceilStyle[x][q] = 2;
            }
            int a2 = lo + 1 + span / 4;                                                                // a lamp on the flat part
            int x2 = alongX ? z.x0 + s : a2, q2 = alongX ? a2 : z.z0 + s;
            if (c.mine(z, x2, q2) && c.L.airTop[x2][q2] > 0 && s % 10 == 4) c.light(x2, q2, 1);
        }
        for (int s = 6; s < len - 3; s += 8) {                                                          // the green columns, down the middle of the flat part
            int a = lo + 1 + span / 3;
            int x = alongX ? z.x0 + s : a, q = alongX ? a : z.z0 + s;
            if (c.mine(z, x, q) && c.L.airTop[x][q] >= top - 1) { c.wall(x, q, top); c.L.paper[x][q] = 14; }
        }
        int railA = lo + 1 + span / 2 + 1;                                                              // the half-wall where the slope starts to bite, with gaps
        for (int s = 2; s < len - 1; s++) {
            if (s % 11 > 8) continue;
            int x = alongX ? z.x0 + s : railA, q = alongX ? railA : z.z0 + s;
            if (c.mine(z, x, q) && c.L.airTop[x][q] >= 3) put(c, x, 1, q, HomeBlocks.I_CABINET, alongX ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.EAST);
        }
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++)                    // the pressed-tin ceiling, over the whole room (the skylights stay glass)
            if (c.mine(z, x, q) && c.L.airTop[x][q] > 0 && c.L.ceilStyle[x][q] == 0) c.L.ceilStyle[x][q] = 1;
        int cs = len / 2, ca = lo + 1 + span / 4;                                                       // the chandelier, hung from the high ceiling
        int cx = alongX ? z.x0 + cs : ca, cq = alongX ? ca : z.z0 + cs;
        if (c.mine(z, cx, cq) && c.L.airTop[cx][cq] >= top) c.L.extras.add(new int[]{cx, top, cq, net.lal.backrooms.BackroomsGenerator.K_HOME, 2, HomeBlocks.I_CHANDELIER, 0});
    }

    /** The Mannequin Room (ref 11): a pillared, water-stained basement hall with pale mannequins sitting, lying and standing, one tile gone from the ceiling, dim. */
    private static void mannequins(Ctx c, Zone z) {
        z.variant = "mannequins";
        int h = 4;
        z.height = h;
        z.paper = 9;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.L.paper[x][q] = 9;
        hall(c, z, h);
        columns(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 7, 2, h);
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 7, 6, true);
        int n = Math.max(6, z.w() * z.d() / 45);
        net.minecraft.core.Direction[] dirs = net.minecraft.core.Direction.Plane.HORIZONTAL.stream().toArray(net.minecraft.core.Direction[]::new);
        for (int i = 0, tries = 0; i < n && tries < n * 6; tries++) {
            int x = z.x0 + 2 + c.r.nextInt(Math.max(1, z.w() - 3)), q = z.z0 + 2 + c.r.nextInt(Math.max(1, z.d() - 3));
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < 3) continue;
            int pose = c.r.nextInt(5), idx = pose == 0 ? HomeBlocks.I_MANNEQUIN_SIT : pose == 1 ? HomeBlocks.I_MANNEQUIN_LIE : HomeBlocks.I_MANNEQUIN;
            put(c, x, 1, q, idx, dirs[c.r.nextInt(4)]);
            i++;
        }
        for (int t = 0; t < 40; t++) {                                                                  // one tile gone, somewhere
            int x = z.x0 + 3 + c.r.nextInt(Math.max(1, z.w() - 5)), q = z.z0 + 3 + c.r.nextInt(Math.max(1, z.d() - 5));
            if (c.mine(z, x, q) && c.L.airTop[x][q] >= h && c.L.light[x][q] == 0) { c.light(x, q, 3); break; }
        }
    }

    /** The Abandoned Store (ref 12): a wide bright hall of pale carpet with partition rooms in it, a counter, clothing racks and a yellow flower decal on the floor. */
    private static void store(Ctx c, Zone z) {
        z.variant = "store";
        int h = 4;
        z.height = h;
        hall(c, z, h);
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) if (c.mine(z, x, q)) c.L.floorMat[x][q] = 8;
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 5, 5, false);
        for (int k = 0; k < 2; k++) {                                                                   // a partition room, with a door, in the middle of the floor
            int rw = 9 + c.r.nextInt(4), rd = 7 + c.r.nextInt(3);
            int rx = z.x0 + 5 + c.r.nextInt(Math.max(1, z.w() - rw - 10)), rq = z.z0 + 5 + c.r.nextInt(Math.max(1, z.d() - rd - 10));
            for (int x = rx; x <= rx + rw; x++) for (int q = rq; q <= rq + rd; q++) {
                if (!c.mine(z, x, q)) continue;
                boolean edge = x == rx || x == rx + rw || q == rq || q == rq + rd;
                if (edge) c.wall(x, q, h); else c.L.light[x][q] = 0;
            }
            int dx = rx + 2 + c.r.nextInt(rw - 3), side = c.r.nextInt(2);
            for (int t = 0; t < 2; t++) {
                int xx = dx + t, qq = side == 0 ? rq : rq + rd;
                if (c.mine(z, xx, qq)) { c.open(xx, qq, h); c.door(xx, qq, 3); }
            }
        }
        for (int x = z.x0 + 3, n = 0; x < z.x1 - 3 && n < 5; x++, n++) put(c, x, 1, z.z0 + 1, HomeBlocks.I_CABINET, net.minecraft.core.Direction.SOUTH);      // the counter, along the north wall
        for (int s = 0; s < 6; s++) {                                                                    // clothing racks and the odd box
            int x = z.x0 + 3 + c.r.nextInt(Math.max(1, z.w() - 6)), q = z.z0 + 3 + c.r.nextInt(Math.max(1, z.d() - 6));
            if (c.mine(z, x, q) && c.L.airTop[x][q] >= h && !c.blocked[x][q]) {
                int f = c.r.nextInt(4) + 2;
                c.r.nextInt(3); c.r.nextInt(3);                                                          // (what the mill's shelves it used to have were dealt: the rest stays as it was)
                Stockroom.shelf(c, x, q, Direction.values()[f], 2, false);
            }
        }
        for (int t = 0; t < 30; t++) {                                                                   // the yellow flower
            int x = z.x0 + 3 + c.r.nextInt(Math.max(1, z.w() - 6)), q = z.z0 + 3 + c.r.nextInt(Math.max(1, z.d() - 6));
            if (c.mine(z, x, q) && c.L.airTop[x][q] >= h && c.L.floorMat[x][q] == 8) { put(c, x, 1, q, HomeBlocks.I_DECAL, net.minecraft.core.Direction.NORTH); break; }
        }
    }

    /**
     * The Window Wall (refs 13, 14, 15): a big hall with one huge wall cut by windows at all heights into lit rooms behind it; a ladder up the wall to a bare hole;
     * a lone folding chair in the middle of the floor; one back room is a security room (monitor rack, wall TVs, a chair).
     */
    private static void windowWall(Ctx c, Zone z) {
        z.variant = "window_wall";
        int h = 6;
        z.height = h;
        boolean alongX = z.w() >= z.d();
        int len = alongX ? z.w() : z.d(), lo = alongX ? z.z0 : z.x0, hi = alongX ? z.z1 : z.x1;
        int wallA = hi - 9;                                                                              // the wall band: wallA .. wallA + 1; the back rooms behind it
        hall(c, z, h);
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 6, 6, false);
        net.minecraft.core.Direction away = alongX ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.WEST;      // from the wall into the hall
        for (int s = 1; s < len; s++) for (int t = 0; t < 2; t++) {
            int a = wallA + t, x = alongX ? z.x0 + s : a, q = alongX ? a : z.z0 + s;
            if (c.mine(z, x, q)) c.wall(x, q, h);
        }
        for (int s = 1; s < len; s++) for (int a = wallA + 2; a < hi; a++) {                                // the back rooms: cells of 7 along the wall, divided by walls
            int x = alongX ? z.x0 + s : a, q = alongX ? a : z.z0 + s;
            if (c.mine(z, x, q) && s % 7 == 0) c.wall(x, q, h);
        }
        int rooms = 0;
        for (int s0 = 1; s0 + 6 < len; s0 += 7, rooms++) {
            int dm = s0 + 3, dm0 = alongX ? z.x0 + dm : hi - 1, dq = alongX ? hi - 1 : z.z0 + dm;
            int[] lit = {alongX ? z.x0 + s0 + 3 : wallA + 5, alongX ? wallA + 5 : z.z0 + s0 + 3};
            if (c.mine(z, lit[0], lit[1])) c.light(lit[0], lit[1], 1);
            // a window or two: holes through the wall band, at their own heights
            int nWin = 1 + c.r.nextInt(2);
            for (int k = 0; k < nWin; k++) {
                int ws = s0 + 1 + c.r.nextInt(4), ww = 1 + c.r.nextInt(3), y0 = 1 + c.r.nextInt(3), wh = 1 + c.r.nextInt(2);
                for (int i = 0; i < ww && ws + i < s0 + 6; i++) for (int t = 0; t < 2; t++) for (int y = y0; y < y0 + wh; y++) {
                    int a = wallA + t, x = alongX ? z.x0 + ws + i : a, q = alongX ? a : z.z0 + ws + i;
                    if (c.mine(z, x, q)) c.L.extras.add(new int[]{x, y, q, K_AIR, 0});
                }
            }
            if (rooms == 0) {                                                                            // the security room: a door at the far end, a rack, TVs, a chair
                int ex = alongX ? z.x0 + s0 + 6 : hi - 2, eq = alongX ? hi - 2 : z.z0 + s0 + 6;
                for (int t = 0; t < 2; t++) {
                    int dxx = alongX ? ex : hi - 2 - t * 0, dqq = alongX ? hi - 2 - t * 0 : eq;
                    if (c.mine(z, dxx, dqq)) { c.open(dxx, dqq, h); c.door(dxx, dqq, 3); }
                }
                int rx = alongX ? z.x0 + s0 + 1 : hi - 1, rq = alongX ? hi - 1 : z.z0 + s0 + 1;
                put(c, rx, 1, rq, HomeBlocks.I_RACK, alongX ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.WEST);
                put(c, alongX ? rx + 2 : rx - 2, 1, alongX ? rq : rq + 2, HomeBlocks.I_FOLDING, alongX ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.EAST);
                put(c, alongX ? rx + 4 : rx, 2, alongX ? rq : rq + 4, HomeBlocks.I_WALL_TV, alongX ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.WEST);
            }
        }
        // every back room needs a way in or the walk-reachability pass would count it as a hole in the plan: the windows with a low sill are the way (a one-block sill is a hop)
        int ls = Math.max(5, len / 3 + c.r.nextInt(Math.max(1, len / 3)));                              // the ladder up the wall to the bare hole
        int hx = alongX ? z.x0 + ls : wallA - 1, hq = alongX ? wallA - 1 : z.z0 + ls;
        if (c.mine(z, hx, hq) && c.L.airTop[hx][hq] >= h) {
            for (int y = 1; y <= 4; y++) c.L.extras.add(new int[]{hx, y, hq, K_BLOCK, away.ordinal(), B_LADDER, 0});
            int ax = alongX ? hx : wallA, aq = alongX ? wallA : hq;
            for (int t = 0; t < 2; t++) c.L.extras.add(new int[]{alongX ? ax : wallA + t, 4, alongX ? wallA + t : aq, K_AIR, 0});
        }
        int cx = z.x0 + z.w() / 2 + c.r.nextInt(5) - 2, cq = z.z0 + (wallA - z.z0) / 2;
        if (!alongX) { cx = z.x0 + (wallA - z.x0) / 2; cq = z.z0 + z.d() / 2 + c.r.nextInt(5) - 2; }
        put(c, cx, 1, cq, HomeBlocks.I_FOLDING, alongX ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.EAST);
    }

    // ------------------------------------------------------------------ the Level 0 update unique areas (V3 only; each is a variant of an unusual zone)

    private static void home(Ctx c, Zone z, int x, int q, int idx, net.minecraft.core.Direction f) {
        if (c.mine(z, x, q) && c.L.airTop[x][q] >= 3 && !c.L.pit[x][q]) c.L.extras.add(new int[]{x, 1, q, net.lal.backrooms.BackroomsGenerator.K_HOME, f.ordinal(), idx, 0});
    }

    /** One thing by itself in the open space, where nobody would have put it: a chair with its face to the wall, or a table in the middle of a great empty floor. */
    static void lone(Ctx c, Zone open) {
        Random r = c.r;
        for (int t = 0; t < 900; t++) {
            int x = 14 + r.nextInt(net.lal.backrooms.BackroomsGenerator.TILE - 28), q = 14 + r.nextInt(net.lal.backrooms.BackroomsGenerator.TILE - 28);
            boolean table = t % 2 == 0;
            int room = table ? 6 : 1;
            net.minecraft.core.Direction f = net.minecraft.core.Direction.Plane.HORIZONTAL.stream().toList().get(r.nextInt(4));
            boolean ok = true;
            for (int a = -room; a <= room && ok; a++) for (int b = -room; b <= room && ok; b++) {
                if (!table && a * f.getStepX() + b * f.getStepZ() > 0) continue;
                ok = c.owner[x + a][q + b] == open.id && c.L.airTop[x + a][q + b] >= 3 && c.L.rise[x + a][q + b] == 0 && !c.L.pit[x + a][q + b] && !c.L.noFloor[x + a][q + b];
            }
            if (!ok || !table && c.L.airTop[x + f.getStepX()][q + f.getStepZ()] != 0) continue;
            final int fx = x, fq = q;
            if (c.claims.stream().anyMatch(m -> fx >= m[0] - 3 && fx <= m[2] + 3 && fq >= m[1] - 3 && fq <= m[3] + 3) || c.L.extras.stream().anyMatch(e -> e[0] == fx && e[2] == fq)) continue;
            c.L.extras.add(new int[]{x, 1, q, net.lal.backrooms.BackroomsGenerator.K_HOME, f.ordinal(), table ? HomeBlocks.I_TABLE : HomeBlocks.I_BENTWOOD, 0});
            return;
        }
    }

    private static void repaper(Ctx c, Zone z, int paper, int fin) {
        z.paper = paper;
        z.fin = fin;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.L.paper[x][q] = paper;
    }

    /** Fills the zone with walls, then opens 4-wide corridors on a pitch (or whatever the lambda says), so the callers only carve. */
    private static void solid(Ctx c, Zone z, int h) {
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if (c.mine(z, x, q)) c.wall(x, q, h);
    }

    /** The Thresholds (ref 39): a grid of halls made of thick doorframes, damask, a light every few gaps. */
    private static void thresholds(Ctx c, Zone z) {
        z.variant = "thresholds";
        int h = c.h(z, 4);
        z.height = h;
        repaper(c, z, 5, 3);
        solid(c, z, h);
        for (int x = z.x0 + 1; x < z.x1; x++)
            for (int q = z.z0 + 1; q < z.z1; q++) {
                if (!c.mine(z, x, q)) continue;
                int ax = Math.floorMod(x - z.x0, 7), aq = Math.floorMod(q - z.z0, 7);
                boolean cx = ax >= 1 && ax <= 4, cq = aq >= 1 && aq <= 4;                    // inside a hall running north-south (cx) or east-west (cq)
                if (!cx && !cq) continue;
                c.open(x, q, h);
                if (cx && cq) continue;                                                      // a crossing: clear
                int along = cx ? aq : ax, side = cx ? ax : aq;                               // the frame cells are every third gap: the outer two of the four are the posts, the lintel drops to 3
                int pos = cx ? q - z.z0 : x - z.x0;
                if (pos % 3 == 0) {
                    if (side == 1 || side == 4) c.wall(x, q, h);
                    else c.door(x, q, 3);
                } else if (pos % 6 == 1 && (side == 2) && h >= 4) c.light(x, q, 1);
            }
    }

    /** The Dead Lights (ref 42): rooms where nearly every light is out: one lit panel per room, dark doorways. */
    private static void deadLights(Ctx c, Zone z) {
        z.variant = "dead_lights";
        int h = c.h(z, 4);
        z.height = h;
        List<int[]> rooms = new ArrayList<>();
        rooms(c, z.x0, z.z0, z.x1, z.z1, 6, 11, rooms, 0);
        for (int[] rm : rooms) {
            for (int x = rm[0] + 1; x < rm[2]; x++) for (int q = rm[1] + 1; q < rm[3]; q++) if (c.mine(z, x, q)) c.open(x, q, h);
            for (int x = rm[0]; x <= rm[2]; x++) for (int q = rm[1]; q <= rm[3]; q++) if ((x == rm[0] || x == rm[2] || q == rm[1] || q == rm[3]) && c.mine(z, x, q)) c.wall(x, q, h);
            int lx = (rm[0] + rm[2]) / 2, lq = (rm[1] + rm[3]) / 2;
            if (c.mine(z, lx, lq)) c.light(lx, lq, 1);
        }
        for (int[] a : rooms) for (int[] b : rooms) if (a != b) roomDoor(c, z, a, b, h);
    }

    /** The Break Room (ref 38): small plain rooms, white walls, a polished floor, tube lights, a round table with rattan (here: bentwood) chairs. */
    private static void breakRoom(Ctx c, Zone z) {
        z.variant = "break_room";
        int h = c.h(z, 4);
        z.height = h;
        repaper(c, z, 13, 4);
        List<int[]> rooms = new ArrayList<>();
        rooms(c, z.x0, z.z0, z.x1, z.z1, 7, 10, rooms, 0);
        for (int[] rm : rooms) {
            for (int x = rm[0] + 1; x < rm[2]; x++) for (int q = rm[1] + 1; q < rm[3]; q++) if (c.mine(z, x, q)) { c.open(x, q, h); c.L.floorMat[x][q] = 5; }
            for (int x = rm[0]; x <= rm[2]; x++) for (int q = rm[1]; q <= rm[3]; q++) if ((x == rm[0] || x == rm[2] || q == rm[1] || q == rm[3]) && c.mine(z, x, q)) c.wall(x, q, h);
            lightGrid(c, z, rm[0] + 1, rm[1] + 1, rm[2] - 1, rm[3] - 1, 4, 5, false);
            int mx = (rm[0] + rm[2]) / 2, mq = (rm[1] + rm[3]) / 2;
            home(c, z, mx, mq, HomeBlocks.I_OCTAGON, net.minecraft.core.Direction.NORTH);
            home(c, z, mx, mq - 1, HomeBlocks.I_BENTWOOD, net.minecraft.core.Direction.SOUTH);
            home(c, z, mx, mq + 1, HomeBlocks.I_BENTWOOD, net.minecraft.core.Direction.NORTH);
            home(c, z, mx - 1, mq, HomeBlocks.I_BENTWOOD, net.minecraft.core.Direction.EAST);
            home(c, z, mx + 1, mq, HomeBlocks.I_BENTWOOD, net.minecraft.core.Direction.WEST);
        }
        for (int[] a : rooms) for (int[] b : rooms) if (a != b) roomDoor(c, z, a, b, h);
    }

    /** The Lone Chair (ref 51): a long plain tan corridor with one dark chair against the wall halfway along. */
    private static void loneChair(Ctx c, Zone z) {
        z.variant = "lone_chair";
        int h = c.h(z, 4);
        z.height = h;
        z.paper = 0;
        boolean alongX = z.w() >= z.d();
        int mid = alongX ? (z.z0 + z.z1) / 2 : (z.x0 + z.x1) / 2;
        solid(c, z, h);
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) {
            if (!c.mine(z, x, q)) continue;
            int across = alongX ? q : x;
            if (Math.abs(across - mid) <= 1) c.open(x, q, h);
        }
        int len = alongX ? z.w() : z.d();
        for (int s = 4; s < len - 3; s += 6) {
            int x = alongX ? z.x0 + s : mid, q = alongX ? mid : z.z0 + s;
            if (c.mine(z, x, q)) c.light(x, q, 1);
        }
        int s = len / 2;
        int x = alongX ? z.x0 + s : mid - 1, q = alongX ? mid - 1 : z.z0 + s;
        home(c, z, x, q, HomeBlocks.I_BENTWOOD, alongX ? net.minecraft.core.Direction.SOUTH : net.minecraft.core.Direction.EAST);
    }

    /** The Living Corner (ref 49): an open room with a living room set up in it; the odd thing from outside is a bench here (no sign model yet). */
    private static void livingCorner(Ctx c, Zone z) {
        z.variant = "living_corner";
        open(c, z);
        int cx = (z.x0 + z.x1) / 2, cq = (z.z0 + z.z1) / 2;
        for (int t = 0; t < 40; t++) {
            int x = cx + c.r.nextInt(9) - 4, q = cq + c.r.nextInt(9) - 4;
            boolean ok = true;
            for (int dx = -1; dx <= 3 && ok; dx++) for (int dq = -3; dq <= 1 && ok; dq++) ok = c.mine(z, x + dx, q + dq) && c.L.airTop[x + dx][q + dq] >= 4 && !c.L.pit[x + dx][q + dq];
            if (!ok) continue;
            home(c, z, x, q, HomeBlocks.I_SOFA, net.minecraft.core.Direction.NORTH);
            home(c, z, x + 1, q, HomeBlocks.I_SOFA, net.minecraft.core.Direction.NORTH);
            home(c, z, x + 2, q, HomeBlocks.I_COFFEE, net.minecraft.core.Direction.NORTH);
            home(c, z, x + 1, q - 2, HomeBlocks.I_BENTWOOD, net.minecraft.core.Direction.SOUTH);
            home(c, z, x - 1, q - 2, HomeBlocks.I_BENCH, net.minecraft.core.Direction.SOUTH);
            return;
        }
    }

    /** The Low Rooms (ref 47), part: low 3-block rooms with a wall ledge of boxes and a dehumidifier stand-in; not yet sunken or navy. */
    private static void lowRooms(Ctx c, Zone z) {
        z.variant = "low_rooms";
        int h = 3;
        z.height = h;
        List<int[]> rooms = new ArrayList<>();
        rooms(c, z.x0, z.z0, z.x1, z.z1, 6, 9, rooms, 0);
        for (int[] rm : rooms) {
            for (int x = rm[0] + 1; x < rm[2]; x++) for (int q = rm[1] + 1; q < rm[3]; q++) if (c.mine(z, x, q)) { c.open(x, q, h); c.L.floorMat[x][q] = 3; }
            for (int x = rm[0]; x <= rm[2]; x++) for (int q = rm[1]; q <= rm[3]; q++) if ((x == rm[0] || x == rm[2] || q == rm[1] || q == rm[3]) && c.mine(z, x, q)) c.wall(x, q, h);
            int lx = (rm[0] + rm[2]) / 2, lq = (rm[1] + rm[3]) / 2;
            if (c.mine(z, lx, lq)) c.light(lx, lq, 1);
            home(c, z, lx, lq + 1, HomeBlocks.I_WASHER, net.minecraft.core.Direction.NORTH);
        }
        for (int[] a : rooms) for (int[] b : rooms) if (a != b) roomDoor(c, z, a, b, h);
    }

    /** The Exhibit Corridor (ref 53), part: a long corridor with floor-level alcoves down one wall, each a little scene (a chair, a water cooler, a basket); straight and without the fan or the other-level scenes. */
    private static void exhibit(Ctx c, Zone z) {
        z.variant = "exhibit_corridor";
        int h = c.h(z, 4);
        z.height = h;
        boolean alongX = z.w() >= z.d();
        int mid = alongX ? (z.z0 + z.z1) / 2 : (z.x0 + z.x1) / 2;
        solid(c, z, h);
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) {
            if (!c.mine(z, x, q)) continue;
            int across = alongX ? q : x;
            if (Math.abs(across - mid) <= 1) c.open(x, q, h);
        }
        int len = alongX ? z.w() : z.d();
        int[] scenes = {HomeBlocks.I_BENTWOOD, HomeBlocks.I_COOLER, HomeBlocks.I_BASKET, HomeBlocks.I_STOOL};
        for (int s = 4, n = 0; s < len - 3; s += 6, n++) {
            int x = alongX ? z.x0 + s : mid + 2, q = alongX ? mid + 2 : z.z0 + s;               // the alcove, one cell into the wall
            if (!c.mine(z, x, q)) continue;
            c.open(x, q, 3);
            c.L.floorMat[x][q] = 0;
            home(c, z, x, q, scenes[c.r.nextInt(scenes.length)], alongX ? net.minecraft.core.Direction.NORTH : net.minecraft.core.Direction.WEST);
            int lx = alongX ? x : mid, lq = alongX ? mid : q;
            if (n % 2 == 0 && c.mine(z, lx, lq)) c.light(lx, lq, 1);
        }
    }

    /** The Leaning Pillars (ref 41): a big open hall on a grid of wallpapered pillars that lean a little more the further in you go (visual only; the collision is straight). */
    private static void leaning(Ctx c, Zone z) {
        z.variant = "leaning_pillars";
        int h = Math.max(5, c.h(z, 6));
        z.height = h;
        int paper = c.r.nextBoolean() ? 0 : 11;
        z.paper = paper;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.L.paper[x][q] = paper;
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) if (c.mine(z, x, q)) c.open(x, q, h);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if ((x == z.x0 || x == z.x1 || q == z.z0 || q == z.z1) && c.mine(z, x, q)) c.wall(x, q, h);
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 5, 5, false);
        int maxD = Math.max(1, Math.min(z.w(), z.d()) / 2);
        for (int x = z.x0 + 5; x < z.x1 - 3; x += 6)
            for (int q = z.z0 + 5; q < z.z1 - 3; q += 6) {
                if (!c.mine(z, x, q) || c.L.airTop[x][q] < h) continue;
                double depth = Math.min(Math.min(x - z.x0, z.x1 - x), Math.min(q - z.z0, z.z1 - q)) / (double) maxD;       // 0 at the walls, 1 in the middle
                double ang = c.r.nextDouble() * Math.PI * 2, mag = 0.15 + 0.85 * depth;                                        // px of lean per block of height
                c.wall(x, q, h);                                                                                              // (blocks the cell for the walk; the extras below overwrite it)
                for (int y = 1; y <= h; y++) {
                    int dx = (int) Math.max(-4, Math.min(4, Math.round(Math.cos(ang) * mag * y * 0.8))), dz = (int) Math.max(-4, Math.min(4, Math.round(Math.sin(ang) * mag * y * 0.8)));
                    c.L.extras.add(new int[]{x, y, q, K_BLOCK, 2, B_LEAN, (paper == 0 ? 0 : 1) * 81 + (dx + 4) * 9 + (dz + 4)});
                }
            }
    }

    /**
     * The Chamfered Passages (ref 44): pale striped wallpaper, a 2-wide passage that bends a block at a time, with a
     * frame every few blocks whose top corners are cut at 45 degrees (the octagonal opening). [DEFAULT: simplified, no curved walls.]
     */
    private static void chamfered(Ctx c, Zone z) {
        z.variant = "chamfered_passages";
        int h = Math.max(5, c.h(z, 5));
        z.height = h;
        z.paper = 7;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.L.paper[x][q] = 7;
        boolean alongX = z.w() >= z.d();
        int len = alongX ? z.w() : z.d(), lo = alongX ? z.z0 : z.x0, hi = alongX ? z.z1 : z.x1;
        int[] cen = new int[len + 1];
        int cur = (lo + hi) / 2;
        for (int s = 0; s <= len; s++) {
            if (s % 9 == 8 && c.r.nextBoolean()) cur = Math.max(lo + 2, Math.min(hi - 3, cur + (c.r.nextBoolean() ? 1 : -1)));
            cen[s] = cur;
        }
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
            if (!c.mine(z, x, q)) continue;
            int s = alongX ? x - z.x0 : q - z.z0, across = alongX ? q : x;
            int pv = cen[s - (s > 0 ? 1 : 0)];
            boolean inside = s > 0 && s < len && (across == cen[s] || across == cen[s] + 1 || across == pv || across == pv + 1);
            if (inside) { c.open(x, q, h); if (s % 7 == 3) c.light(x, q, 1); } else c.wall(x, q, h);
        }
        for (int s = 4; s < len - 3; s += 5) {                               // a frame: wall above, chamfered corners either side
            if (cen[s - 1] != cen[s] || cen[s + 1] != cen[s]) continue;
            for (int k = 0; k < 2; k++) {
                int x = alongX ? z.x0 + s : cen[s] + k, q = alongX ? cen[s] + k : z.z0 + s;
                if (!c.mine(z, x, q) || c.L.airTop[x][q] < 5) continue;
                c.extra(x, 5, q, K_WALL, 0);
                Direction toward = alongX ? (k == 0 ? Direction.SOUTH : Direction.NORTH) : (k == 0 ? Direction.EAST : Direction.WEST);
                c.L.arches.add(new int[]{x, 4, q, ArchBlock.Shape.CHAMFER.ordinal(), toward.ordinal()});
            }
        }
    }

    /**
     * The Overhang (ref 40): a tall room; a wide carpeted stair climbs along one wall to an upper level that juts out over the room
     * as a slab with nothing under it but a low dark gap. [DEFAULT: three steps up, a 2-high gap, no lights under the slab.]
     */
    private static void overhang(Ctx c, Zone z) {
        z.variant = "overhang";
        int h = 9;
        z.height = h;
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) if (c.mine(z, x, q)) c.open(x, q, h);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if ((x == z.x0 || x == z.x1 || q == z.z0 || q == z.z1) && c.mine(z, x, q)) c.wall(x, q, h);
        int px0 = z.x0 + 5, px1 = z.x1 - 1, pz0 = z.z0 + 1, pz1 = Math.min(z.z1 - 3, z.z0 + 10);
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 5, 5, false);
        for (int x = px0; x <= px1; x++) for (int q = pz0; q <= pz1; q++) {
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < h) continue;
            c.L.light[x][q] = 0;                                                   // dark underneath
            c.extra(x, 3, q, K_WALL, 0);                                            // the slab, held up by nothing
        }
        for (int i = 0; i < 3; i++) for (int q = pz0; q <= pz0 + 3; q++) {          // the stair, four wide, up toward +x
            int x = z.x0 + 1 + i;
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < h) continue;
            c.L.light[x][q] = 0;
            for (int y = 1; y <= i; y++) c.L.extras.add(new int[]{x, y, q, K_CARPET, 0});
            c.L.extras.add(new int[]{x, i + 1, q, K_STAIRS, Direction.EAST.ordinal()});
        }
        for (int q = pz0; q <= pz0 + 3; q++) c.extra(z.x0 + 4, 3, q, K_WALL, 0);    // (the slab's first column, over the foot of the gap)
        if (c.r.nextBoolean()) {                                                    // something in the dark, at the back
            int x = px0 + 2 + c.r.nextInt(Math.max(1, px1 - px0 - 4)), q = pz1 - 1;
            if (c.mine(z, x, q)) c.extra(x, 1, q, K_BOX, Direction.SOUTH.ordinal());
        }
    }

    /**
     * The Showroom (ref 37), adapted: a quiet bright hall of bays, each its own carpet and wallpaper (and its own pillar), a sample of the
     * finishes. [DEFAULT: built as an ordinary unusual zone, since V3 has no upper floors; no gabled roof, no fans, no glass-block platform,
     * no blinded window, no Water Damage bay yet.]
     */
    private static void showroom(Ctx c, Zone z) {
        z.variant = "showroom";
        int h = 5;
        z.height = h;
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) if (c.mine(z, x, q)) c.open(x, q, h);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if ((x == z.x0 || x == z.x1 || q == z.z0 || q == z.z1) && c.mine(z, x, q)) c.wall(x, q, h);
        boolean alongX = z.w() >= z.d();
        int[][] samples = {{0, 0}, {7, 7}, {12, 5}, {13, 6}, {5, 4}, {11, 0}, {6, 7}, {9, 4}};      // paper, floor
        int len = alongX ? z.w() : z.d(), bay = 8, n = Math.max(1, len / bay);
        for (int b = 0; b < n; b++) {
            int[] sm = samples[b % samples.length];
            int s0 = b * bay, s1 = b == n - 1 ? len : s0 + bay;
            for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
                int s = alongX ? x - z.x0 : q - z.z0;
                if (s < s0 || s > s1 || (s == s1 && b < n - 1)) continue;
                c.L.paper[x][q] = sm[0];
                if (c.mine(z, x, q) && c.L.airTop[x][q] > 0) c.L.floorMat[x][q] = sm[1];
            }
            int mx = alongX ? z.x0 + (s0 + s1) / 2 : (z.x0 + z.x1) / 2, mq = alongX ? (z.z0 + z.z1) / 2 : z.z0 + (s0 + s1) / 2;
            if (c.mine(z, mx, mq)) { c.wall(mx, mq, h); c.L.paper[mx][mq] = b % 3 == 1 ? 7 : sm[0]; }     // its pillar (every third a striped one)
            if (b > 0) {                                                                                      // a partition on the bay line, four-wide gap
                int gap = (alongX ? z.z0 : z.x0) + 2 + c.r.nextInt(Math.max(1, (alongX ? z.d() : z.w()) - 7));
                for (int a = alongX ? z.z0 + 1 : z.x0 + 1; a < (alongX ? z.z1 : z.x1); a++) {
                    if (a >= gap && a < gap + 4) continue;
                    int x = alongX ? z.x0 + s0 : a, q = alongX ? a : z.z0 + s0;
                    if (c.mine(z, x, q)) c.wall(x, q, h);
                }
            }
        }
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 4, 4, false);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if (c.mine(z, x, q) && c.L.light[x][q] != 0) c.L.lightStyle[x][q] = 2;
    }

    /** Storage and maintenance: small concrete rooms, shelving, boxes, dim and flickering. */
    /** A stockroom block is small [ANSWER 16 Dec: shelves area smaller and rarer]: a window of at most this many blocks, set into a plain hall. */
    static final int STORAGE_MAX = 30;

    private static void storage(Ctx c, Zone z) {
        z.variant = "storage";
        int h = c.h(z, 4);
        z.height = h;
        // the rest of the zone is an ordinary hall; the stockrooms sit in a corner of it
        boolean small = z.w() > STORAGE_MAX + 6 || z.d() > STORAGE_MAX + 6;
        int wx0 = z.x0, wz0 = z.z0, wx1 = z.x1, wz1 = z.z1;
        if (small) {
            open(c, z);
            h = z.height;
            int ww = Math.min(z.w(), STORAGE_MAX - c.r.nextInt(8)), wd = Math.min(z.d(), STORAGE_MAX - c.r.nextInt(8));
            wx0 = c.r.nextBoolean() ? z.x0 + 2 : z.x1 - ww - 1;
            wz0 = c.r.nextBoolean() ? z.z0 + 2 : z.z1 - wd - 1;
            wx1 = wx0 + ww;
            wz1 = wz0 + wd;
            z.variant = "storage";
        }
        List<int[]> rooms = new ArrayList<>();
        rooms(c, wx0, wz0, wx1, wz1, 5, 10, rooms, 0);
        for (int[] rm : rooms) {
            for (int x = rm[0] + 1; x < rm[2]; x++) for (int q = rm[1] + 1; q < rm[3]; q++) if (c.mine(z, x, q)) {
                c.open(x, q, h);
                c.L.floorMat[x][q] = 1;
            }
            for (int x = rm[0]; x <= rm[2]; x++) for (int q = rm[1]; q <= rm[3]; q++) if ((x == rm[0] || x == rm[2] || q == rm[1] || q == rm[3]) && c.mine(z, x, q)) c.wall(x, q, h);
            lightGrid(c, z, rm[0] + 1, rm[1] + 1, rm[2] - 1, rm[3] - 1, 5, 5, c.r.nextInt(2) == 0);
            // shelving along a wall, boxes about
            if (rm[2] - rm[0] >= 6 && c.r.nextInt(2) == 0)
                for (int x = rm[0] + 2; x < rm[2] - 1; x++) if (c.mine(z, x, rm[1] + 1) && c.L.airTop[x][rm[1] + 1] >= 3) {
                    int a = c.r.nextInt(3), b = c.r.nextInt(3);
                    if (c.L.v3) { Stockroom.shelf(c, x, rm[1] + 1, Direction.SOUTH, 2, true); continue; }
                    c.L.extras.add(new int[]{x, 1, rm[1] + 1, K_SHELVING, Direction.SOUTH.ordinal(), 0, a});
                    c.L.extras.add(new int[]{x, 2, rm[1] + 1, K_SHELVING, Direction.SOUTH.ordinal(), 1, b});
                }
            if (c.r.nextInt(15) == 0) closet(c, z, rm);
        }
        for (int[] a : rooms) for (int[] b : rooms) if (a != b) roomDoor(c, z, a, b, h);
        if (small) {
            // a way out into the hall from each room that borders it
            for (int[] rm : rooms) {
                int mx = (rm[0] + rm[2]) / 2, mz = (rm[1] + rm[3]) / 2;
                if (rm[0] == wx0 && wx0 > z.x0 + 1 && c.mine(z, rm[0], mz)) c.door(rm[0], mz, 3);
                else if (rm[2] == wx1 && wx1 < z.x1 - 1 && c.mine(z, rm[2], mz)) c.door(rm[2], mz, 3);
                else if (rm[1] == wz0 && wz0 > z.z0 + 1 && c.mine(z, mx, rm[1])) c.door(mx, rm[1], 3);
                else if (rm[3] == wz1 && wz1 < z.z1 - 1 && c.mine(z, mx, rm[3])) c.door(mx, rm[3], 3);
            }
        }
    }

    /** A heap of furniture in the middle of an empty hall. */
    private static void pile(Ctx c, Zone z) {
        z.variant = "furniture_pile";
        open(c, z);
        int cx = (z.x0 + z.x1) / 2, cz = (z.z0 + z.z1) / 2;
        for (int i = 0; i < 26; i++) {
            int x = cx + c.r.nextInt(7) - 3, q = cz + c.r.nextInt(7) - 3;
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < 4) continue;
            int dy = 1 + (int) Math.floor(Math.max(0, 3 - Math.hypot(x - cx, q - cz)) * c.r.nextDouble() * 1.2);
            c.L.extras.add(new int[]{x, dy, q, K_PROP, c.r.nextInt(4) + 2, c.r.nextInt(6), c.r.nextInt(3)});
            for (int y = 1; y < dy; y++) c.L.extras.add(new int[]{x, y, q, K_PROP, c.r.nextInt(4) + 2, c.r.nextInt(6), 0});
        }
    }

    /** A floor full of square holes, in rows (you can see down into the dark between floors). */
    private static void holes(Ctx c, Zone z) {
        z.variant = "sunken_holes";
        open(c, z);
        int step = 5 + c.r.nextInt(2);
        for (int x = z.x0 + 3; x < z.x1 - 3; x += step)
            for (int q = z.z0 + 3; q < z.z1 - 3; q += step)
                for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) if (c.mine(z, x + i, q + j) && c.L.airTop[x + i][q + j] >= 2) c.L.pit[x + i][q + j] = !c.L.noPits;      // (on an upper floor, a hole down into the room below)

    }

    /** the Level 0 update pit grid: an even grid of square holes (2 x 2) in an open hall, every 6 blocks, dropping to what's below. */
    private static void pitGrid(Ctx c, Zone z) {
        z.variant = "pit_grid";
        open(c, z);
        int step = 6, ox = z.x0 + 4 + c.r.nextInt(2), oz = z.z0 + 4 + c.r.nextInt(2);
        for (int x = ox; x < z.x1 - 4; x += step)
            for (int q = oz; q < z.z1 - 4; q += step)
                for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++)
                    if (c.mine(z, x + i, q + j) && c.L.airTop[x + i][q + j] >= 2) c.L.pit[x + i][q + j] = !c.L.noPits;
        // in some pit grids one hole is different: darker, with no bottom you can see; it drops you into the Abandoned Studio
        if (deepPitForce || c.r.nextDouble() < DEEP_PIT_CHANCE) {
            java.util.List<int[]> whole = new java.util.ArrayList<>();
            for (int x = ox; x < z.x1 - 4; x += step)
                for (int q = oz; q < z.z1 - 4; q += step)
                    if (c.L.pit[x][q] && c.L.pit[x + 1][q] && c.L.pit[x][q + 1] && c.L.pit[x + 1][q + 1]) whole.add(new int[]{x, q});
            if (!whole.isEmpty()) c.L.deepPit = whole.get(c.r.nextInt(whole.size()));
        }
    }

    /** Chance that a pit grid has the bottomless hole [DEFAULT, not set by the brief: 1 in 3]. */
    public static final double DEEP_PIT_CHANCE = 1.0 / 3;
    /** Test hook: every pit grid has one. */
    public static volatile boolean deepPitForce;

    /** the Level 0 update long hall: a dead straight corridor 3 wide down the zone's long side (as long as the zone allows: [DEFAULT] up to its length, not the 180 the brief asks), tubes hanging crooked, more crooked further in. */
    private static void longHall(Ctx c, Zone z) {
        z.variant = "long_hall";
        int h = c.h(z, 4);
        z.height = h;
        boolean alongX = z.w() >= z.d();
        int mid = alongX ? (z.z0 + z.z1) / 2 : (z.x0 + z.x1) / 2;
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
            if (!c.mine(z, x, q)) continue;
            int across = alongX ? q : x;
            if (Math.abs(across - mid) <= 1 && x > z.x0 && x < z.x1 && q > z.z0 && q < z.z1) c.open(x, q, h);
            else c.wall(x, q, h);
        }
        int len = alongX ? z.w() : z.d();
        for (int s = 3; s < len - 2; s += 4) {
            int x = alongX ? z.x0 + s : mid, q = alongX ? mid : z.z0 + s;
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < 4) continue;
            double depth = s / (double) len, t = Math.min(depth, 1 - depth) * 2;          // 0 at an end, 1 in the middle
            int tilt = t < 0.2 ? 0 : c.r.nextDouble() < t ? 3 + c.r.nextInt(2) : 1 + c.r.nextInt(2);
            c.L.hang[x][q] = true;
            c.L.hangTilt[x][q] = (byte) (tilt + 1);
        }
    }

    /** A long room with a wall of arched windows down one side, onto the room beside it. */
    private static void colonnade(Ctx c, Zone z) {
        z.variant = "colonnade";
        int h = c.h(z, 5);
        z.height = h;
        boolean alongX = z.w() >= z.d();
        int mid = alongX ? (z.z0 + z.z1) / 2 : (z.x0 + z.x1) / 2;
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) if (c.mine(z, x, q)) c.open(x, q, h);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if ((x == z.x0 || x == z.x1 || q == z.z0 || q == z.z1) && c.mine(z, x, q)) c.wall(x, q, h);
        int len = alongX ? z.w() : z.d();
        for (int s = 1; s < len; s++) {
            int x = alongX ? z.x0 + s : mid, q = alongX ? mid : z.z0 + s;
            if (!c.mine(z, x, q)) continue;
            if (s % 3 == 0) {                                                         // the piers
                c.wall(x, q, h);
                continue;
            }
            // a window two wide: a sill two high, open above it, a round arch over the top, wall above that
            // (every other bay is an archway right down to the floor instead, so the room beside is never shut off by the sills)
            boolean first = s % 3 == 1, walkThrough = (s / 3) % 2 == 0;
            if (!walkThrough) {
                c.extra(x, 1, q, K_WALL, 0);
                c.extra(x, 2, q, K_WALL, 0);
            }
            c.extra(x, 5, q, K_WALL, 0);
            Direction toward = alongX ? (first ? Direction.EAST : Direction.WEST) : (first ? Direction.SOUTH : Direction.NORTH);
            c.L.arches.add(new int[]{x, 4, q, ArchBlock.Shape.CORNER.ordinal(), toward.ordinal()});
        }
        lightGrid(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, 4, 5, false);
    }

    /** An abandoned laboratory: benches, a terminal, papers left about (the first research into the rifts). */
    private static void laboratory(Ctx c, Zone z) {
        z.variant = "laboratory";
        storage(c, z);
        z.variant = "laboratory";
        int cx = (z.x0 + z.x1) / 2, cz = (z.z0 + z.z1) / 2;
        for (int t = 0; t < 200; t++) {                                              // one room in it is the lab
            int x = cx + c.r.nextInt(21) - 10, q = cz + c.r.nextInt(21) - 10;
            boolean room = true;                                                      // a 5 x 3 patch clear: benches, a terminal, the research computer
            for (int i = 0; i < 5 && room; i++) for (int j = 0; j < 3 && room; j++) room = c.mine(z, x + i, q + j) && c.L.airTop[x + i][q + j] >= 3;
            if (room) {
                for (int i = 0; i < 5; i++) for (int j = 0; j < 3; j++) { final int fx = x + i, fz = q + j; c.L.extras.removeIf(e -> e[0] == fx && e[2] == fz); }
                c.L.extras.add(new int[]{x, 1, q, K_BLOCK, Direction.SOUTH.ordinal(), B_LAB, 0});
                c.L.extras.add(new int[]{x + 2, 1, q, K_BLOCK, Direction.SOUTH.ordinal(), B_LAB, 0});
                c.L.extras.add(new int[]{x + 4, 1, q, K_BLOCK, Direction.SOUTH.ordinal(), B_TERMINAL, 3 + c.r.nextInt(3)});
                c.L.extras.add(new int[]{x + 4, 1, q + 2, K_BLOCK, Direction.WEST.ordinal(), B_RESEARCH, 0});
                c.L.labs++;
                return;
            }
        }
    }

    /** An indoor street: a long road between two rows of garage doors, fences between them, a high bright ceiling. */
    private static void garage(Ctx c, Zone z) {
        z.variant = "garage_street";
        int h = 6;
        z.height = h;
        boolean alongX = z.w() >= z.d();
        int mid = alongX ? (z.z0 + z.z1) / 2 : (z.x0 + z.x1) / 2;
        int len = alongX ? z.w() : z.d();
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if (c.mine(z, x, q)) c.wall(x, q, h);
        for (int s = 1; s < len; s++)
            for (int t = -5; t <= 5; t++) {
                int x = alongX ? z.x0 + s : mid + t, q = alongX ? mid + t : z.z0 + s;
                if (!c.mine(z, x, q)) continue;
                if (Math.abs(t) == 5) {                                               // the garages' fronts: doors, with fences between
                    c.wall(x, q, h);
                    continue;
                }
                c.open(x, q, h);
                c.L.floorMat[x][q] = Math.abs(t) <= 3 ? (t == 0 && s % 4 < 2 ? 3 : 2) : 1;     // the road, its centre line, the pavements
                if (Math.abs(t) == 4) {
                    Direction face = alongX ? (t > 0 ? Direction.NORTH : Direction.SOUTH) : (t > 0 ? Direction.WEST : Direction.EAST);
                    if (s % 6 >= 1 && s % 6 <= 3) {
                        if (s % 6 == 2) c.L.extras.add(new int[]{x + (alongX ? 0 : (t > 0 ? 1 : -1)), 1, q + (alongX ? (t > 0 ? 1 : -1) : 0), K_BLOCK, face.ordinal(), B_GARAGE, 0});
                    } else if (s % 6 == 4) c.L.extras.add(new int[]{x, 1, q, K_BLOCK, face.ordinal(), B_FENCE, 0});
                }
                if (t == 0 && s % 3 == 0) c.light(x, q, 1);
                if (Math.abs(t) == 3 && s % 3 == 0) c.light(x, q, 1);
            }
    }

    // ------------------------------------------------------------------ tall spaces and stairwells

    /** An atrium (or an open hall or shaft) through this floor. */
    public static void tall(Ctx c, L0Tower.Tall t) {
        int k = c.k, h = 6;
        boolean bottom = k == t.floor(), top = k == t.floor() + t.floors() - 1;
        int paper = 0;
        for (int x = t.x0(); x <= t.x1(); x++)
            for (int z = t.z0(); z <= t.z1(); z++) {
                c.owner[x][z] = -1;
                c.L.paper[x][z] = paper;
                c.L.light[x][z] = 0;
                c.L.pit[x][z] = false;
                c.L.floorMat[x][z] = 0;
                final int fx = x, fz = z;
                c.L.extras.removeIf(e -> e[0] == fx && e[2] == fz);
                boolean edge = x == t.x0() || x == t.x1() || z == t.z0() || z == t.z1();
                if (edge) {
                    c.wall(x, z, h);
                    c.L.ceil[x][z] = h;
                    continue;
                }
                c.open(x, z, h);
                boolean voidHere = t.voidAt(x, z, k), voidAbove = t.voidAt(x, z, k + 1);
                if (voidHere) {
                    c.L.noFloor[x][z] = true;
                    c.fixed[x][z] = true;
                }
                if (voidAbove && !top) c.L.noCeil[x][z] = true;
                // the balcony's railing, where the floor ends
                if (!voidHere && !bottom) {
                    boolean rail = false;
                    for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) rail |= t.voidAt(x + d[0], z + d[1], k);
                    if (rail) {
                        c.extra(x, 1, z, K_WALL, 0);
                        c.extra(x, 2, z, K_CAP, 0);
                    }
                }
                // lights: round the balconies, and the whole of the top ceiling over the void
                if (top && voidHere && Math.floorMod(x + z, 2) == 0) c.light(x, z, 1);
                else if (!voidAbove && !voidHere && Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 1) c.light(x, z, 1);
                else if (bottom && voidAbove && Math.floorMod(x, 6) == 2 && Math.floorMod(z, 6) == 2) c.L.light[x][z] = 0;
            }
        // square columns round the void, all the way up
        int r = t.balconies() ? t.ring() : 0;
        for (int x = t.x0() + r + 1; x <= t.x1() - r - 1; x += 8)
            for (int z : new int[]{t.z0() + r + 1, t.z1() - r - 2})
                for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) pillar(c, x + i, z + j, h);
        for (int z = t.z0() + r + 1; z <= t.z1() - r - 1; z += 8)
            for (int x : new int[]{t.x0() + r + 1, t.x1() - r - 2})
                for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) pillar(c, x + i, z + j, h);
        // ways in: a few wide openings on each side
        for (int side = 0; side < 4; side++) {
            int n = 2;
            for (int i = 0; i < n; i++) {
                boolean vertical = side < 2;
                int line = side == 0 ? t.x0() : side == 1 ? t.x1() : side == 2 ? t.z0() : t.z1();
                int from = (vertical ? t.z0() : t.x0()) + 3, to = (vertical ? t.z1() : t.x1()) - 6;
                if (to <= from) continue;
                int p = from + c.r.nextInt(to - from);
                for (int q = p; q < p + 3; q++) {
                    int x = vertical ? line : q, z = vertical ? q : line;
                    c.door(x, z, 3);
                }
            }
        }
        for (int x = t.x0() + 1; x < t.x1(); x++) for (int z = t.z0() + 1; z < t.z1(); z++) if (!c.L.noFloor[x][z] && c.L.airTop[x][z] >= 2) { c.seeds.add(new int[]{x, z}); return; }
    }

    private static void pillar(Ctx c, int x, int z, int h) {
        if (!c.in(x, z)) return;
        c.L.noFloor[x][z] = false;
        c.L.noCeil[x][z] = false;
        c.wall(x, z, h);
        c.fixed[x][z] = true;
        c.L.light[x][z] = 0;
    }

    /** A stairwell up from this floor: an enclosure, a landing, seven steps, and the next floor's landing over the end. */
    public static void stairUp(Ctx c, L0Tower.Stair s) {
        int h = 4;
        Direction up = upOf(s);
        for (int a = -1; a <= 11; a++)
            for (int b = -1; b <= 3; b++) {
                int[] p = s.at(a, b);
                int x = p[0], z = p[1];
                if (!c.in(x, z)) continue;
                c.owner[x][z] = -1;
                c.fixed[x][z] = true;
                c.L.paper[x][z] = 0;
                c.L.light[x][z] = 0;
                c.L.pit[x][z] = false;
                c.L.floorMat[x][z] = 0;
                final int fx = x, fz = z;
                c.L.extras.removeIf(e -> e[0] == fx && e[2] == fz);
                boolean wall = b == -1 || b == 3 || a == 11 || (a == -1 && (b == 0 || b == 2));
                if (wall) {
                    c.wall(x, z, h);
                    continue;
                }
                if (a >= 9) {                                                         // under the top landing: solid
                    c.wall(x, z, h);
                    continue;
                }
                c.open(x, z, h);
                if (a >= 2) {
                    int step = a - 1;                                                 // 1..7
                    c.L.noCeil[x][z] = true;
                    for (int y = 1; y < step; y++) c.L.extras.add(new int[]{x, y, z, K_CARPET, 0});
                    c.L.extras.add(new int[]{x, step, z, K_STAIRS, up.ordinal()});
                } else if (a == 0 && b == 1) c.light(x, z, 1);
            }
        int[] foot = s.at(-1, 1);
        if (c.in(foot[0], foot[1])) c.seeds.add(foot);
        int[] before = s.at(-2, 1);
        if (c.in(before[0], before[1]) && !c.fixed[before[0]][before[1]]) c.open(before[0], before[1], Math.max(3, c.L.ceil[before[0]][before[1]]));
        if (c.in(before[0], before[1])) c.seeds.add(before);
    }

    /** The top of a stairwell from the floor below: a hole over the steps with a railing round it, and the landing. */
    public static void stairArrival(Ctx c, L0Tower.Stair s) {
        int h = 4;
        for (int a = -1; a <= 11; a++)
            for (int b = -1; b <= 3; b++) {
                int[] p = s.at(a, b);
                int x = p[0], z = p[1];
                if (!c.in(x, z)) continue;
                c.owner[x][z] = -1;
                c.fixed[x][z] = true;
                c.L.paper[x][z] = 0;
                c.L.pit[x][z] = false;
                c.L.floorMat[x][z] = 0;
                final int fx = x, fz = z;
                c.L.extras.removeIf(e -> e[0] == fx && e[2] == fz);
                c.open(x, z, Math.max(h, Math.min(6, c.L.ceil[x][z])));
                boolean hole = a >= 2 && a <= 8 && b >= 0 && b <= 2;
                if (hole) {
                    c.L.noFloor[x][z] = true;
                    c.L.light[x][z] = 0;
                } else if (a >= 1 && a <= 8 && (b == -1 || b == 3) || a == 1 && b >= 0 && b <= 2) {   // a railing round the hole
                    c.extra(x, 1, z, K_WALL, 0);
                    c.extra(x, 2, z, K_CAP, 0);
                }
                else if (a == 10 && b == 1) c.light(x, z, 1);
                if (a == 9 && b >= 0 && b <= 2) c.L.extras.add(new int[]{x, 0, z, K_STAIRS, upOf(s).ordinal()});   // the last step, in the landing
            }
        int[] land = s.at(10, 1);
        if (c.in(land[0], land[1])) c.seeds.add(land);
        int[] beyond = s.at(12, 1);
        if (c.in(beyond[0], beyond[1]) && !c.fixed[beyond[0]][beyond[1]]) c.open(beyond[0], beyond[1], Math.max(3, c.L.ceil[beyond[0]][beyond[1]]));
    }

    static Direction upOf(L0Tower.Stair s) {
        return switch (s.dir()) {
            case 0 -> Direction.EAST;
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    /** Blocks the modules put in by index (K_BLOCK extras): a stop sign, a garage door, a picket fence, the lab terminal. */
    public static final int B_STOP = 0, B_GARAGE = 1, B_FENCE = 2, B_LAB = 3, B_TERMINAL = 4, B_RESEARCH = 5, B_LEAN = 6, B_LADDER = 7, B_RAIL = 8, B_RAIL_CORNER = 9, B_OUTLET = 10, B_OLIVE = 11, B_THIN = 12, B_LOW = 13;
}
