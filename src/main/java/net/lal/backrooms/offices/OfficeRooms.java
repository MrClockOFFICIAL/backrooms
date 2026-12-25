package net.lal.backrooms.offices;

import static net.lal.backrooms.offices.OfficePlan.FREE;
import static net.lal.backrooms.offices.OfficePlan.GLASS;
import static net.lal.backrooms.offices.OfficePlan.HIGH;
import static net.lal.backrooms.offices.OfficePlan.LOW;
import static net.lal.backrooms.offices.OfficePlan.PROP;
import static net.lal.backrooms.offices.OfficePlan.S;
import static net.lal.backrooms.offices.OfficePlan.SOLID;
import static net.lal.backrooms.offices.OfficePlan.WALL;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.offices.OfficePlan.Area;
import net.lal.backrooms.offices.OfficePlan.Kind;
import net.lal.backrooms.offices.OfficePlan.Thing;

/**
 * Doors and furniture, added to a finished plan. Part of the plan, not of the building, so what stands where is known without the world: a thing only goes where the floor round it
 * stays joined up ({@link OfficePlan#put}), never in a doorway or just inside one, and things on walls only go on walls that stay walls.
 */
final class OfficeRooms {
    static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

    private final OfficePlan p;
    private final Random r;
    /** Cells with something hung over them already. */
    private final boolean[][] hung = new boolean[S][S];
    private final boolean[][] way = new boolean[S][S];

    private OfficeRooms(OfficePlan p, Random r) { this.p = p; this.r = r; }

    static void furnish(OfficePlan p, Random r) { new OfficeRooms(p, r).all(); }

    private byte at(int x, int z) { return p.in(x, z) ? p.cell[x][z] : SOLID; }

    private boolean solid(int x, int z) { byte c = at(x, z); return c == WALL || c == SOLID || c == GLASS; }

    private String pick(String... of) { return of[r.nextInt(of.length)]; }

    private void all() {
        doors();
        glowing();
        boolean[][] seen = new boolean[S][S];
        for (int x = 1; x < S - 1; x++) for (int z = 1; z < S - 1; z++) {
            if (seen[x][z] || p.cell[x][z] != FREE || way[x][z]) continue;
            List<int[]> cells = new ArrayList<>();
            ArrayDeque<int[]> q = new ArrayDeque<>();
            q.add(new int[]{x, z});
            seen[x][z] = true;
            int k = p.area[x][z];
            while (!q.isEmpty()) {
                int[] c = q.poll();
                cells.add(c);
                for (int f = 0; f < 4; f++) {
                    int a = c[0] + DX[f], b = c[1] + DZ[f];
                    if (a < 1 || b < 1 || a > S - 2 || b > S - 2 || seen[a][b] || p.cell[a][b] != FREE || way[a][b] || p.area[a][b] != k) continue;
                    seen[a][b] = true;
                    q.add(new int[]{a, b});
                }
            }
            if (cells.size() > 3) room(p.areas.get(k), cells);
        }
        ceilings();
        outlets();
    }

    /** Sockets low on the walls, here and there; and, in a janitor's closet now and then, a ladder left standing up into the ceiling. */
    private void outlets() {
        for (int x = 1; x < S - 1; x++) for (int z = 1; z < S - 1; z++) {
            if (p.cell[x][z] != FREE || way[x][z] || r.nextInt(14) != 0) continue;
            int f = r.nextInt(4), a = x - DX[f], b = z - DZ[f];
            if (p.cell[a][b] == WALL && p.window(a, b) < 0 && p.door[a][b] == 0) p.things.add(new Thing("outlet", x, 1, z, f));
        }
        if (p.core == null || r.nextInt(12) != 0) return;
        for (int x = p.core[0] + 17; x < p.core[0] + 20; x++) for (int z = p.core[1] + 14; z < p.core[1] + 20; z++) for (int f = 0; f < 4; f++) {
            int px = x, pz = z;
            if (p.cell[x][z] != FREE || way[x][z] || !wall(x, z, f) || p.things.stream().anyMatch(t -> t.x() == px && t.z() == pz)) continue;
            p.things.add(new Thing("ladder", x, 1, z, f));
            return;
        }
    }


    // ------------------------------------------------------------------ doors

    private void doors() {
        for (int x = 1; x < S - 1; x++) for (int z = 1; z < S - 1; z++) {
            if (p.cell[x][z] == FREE) {
                boolean ns = solid(x - 1, z) && solid(x + 1, z) && at(x, z - 1) == FREE && at(x, z + 1) == FREE && wide(x, z - 1, true) && wide(x, z + 1, true);
                boolean we = !ns && solid(x, z - 1) && solid(x, z + 1) && at(x - 1, z) == FREE && at(x + 1, z) == FREE && wide(x - 1, z, false) && wide(x + 1, z, false);
                if (!ns && !we) continue;
                way[x][z] = true;
                Area a = p.areas.get(p.area[ns ? x : x - 1][ns ? z - 1 : z]), b = p.areas.get(p.area[ns ? x : x + 1][ns ? z + 1 : z]);
                boolean glass = at(ns ? x - 1 : x, ns ? z : z - 1) == GLASS || at(ns ? x + 1 : x, ns ? z : z + 1) == GLASS, rot = a.decayed || b.decayed, core = a.kind == Kind.CORE || b.kind == Kind.CORE;
                int odds = core || a.rare != null || b.rare != null ? 100 : rot ? 62 : 84;
                if (r.nextInt(100) >= odds) continue;
                p.door[x][z] = (byte) ((glass ? 3 : core ? 1 : style(a)) + (r.nextInt(100) < (rot ? 45 : 22) ? 20 : 0));
                if (!core && r.nextInt(100) < 55) {                                            // a light switch beside it, inside the room
                    int f = ns ? r.nextBoolean() ? 0 : 2 : r.nextBoolean() ? 1 : 3, side = r.nextBoolean() ? 1 : -1, u = x + DX[f] + (ns ? side : 0), v = z + DZ[f] + (ns ? 0 : side);
                    if (p.in(u, v) && at(u, v) == FREE && p.cell[u - DX[f]][v - DZ[f]] == WALL) p.things.add(new Thing("light_switch", u, 2, v, f));
                }
                if (r.nextInt(100) < 34) {                                                    // an exit sign over it, on one side
                    int f = ns ? r.nextBoolean() ? 0 : 2 : r.nextBoolean() ? 1 : 3;
                    int u = x + DX[f], v = z + DZ[f];
                    if (!hung[u][v]) { hung[u][v] = true; p.things.add(new Thing("exit_wall_" + (r.nextInt(3) == 0 ? "r" : "g"), u, 3, v, f)); }
                }
            } else if (p.cell[x][z] == WALL) {                                               // a door that has never opened, in a wall by a corridor
                if (r.nextInt(100) >= 4) continue;
                Area a = p.areas.get(p.area[x][z]);
                if (a.kind == Kind.CORE || a.windows || p.hall != null && x >= p.hall.x() && z >= p.hall.z() && x <= p.hall.x() + p.hall.w() && z <= p.hall.z() + p.hall.d() || a.kind == Kind.SUNKEN || a.kind.open && r.nextInt(3) > 0) continue;
                boolean ns = solid(x - 1, z) && solid(x + 1, z) && (at(x, z - 1) == FREE && solid(x, z + 1) || at(x, z + 1) == FREE && solid(x, z - 1));
                boolean we = !ns && solid(x, z - 1) && solid(x, z + 1) && (at(x - 1, z) == FREE && solid(x + 1, z) || at(x + 1, z) == FREE && solid(x - 1, z));
                if ((ns || we) && !near(x, z)) p.door[x][z] = (byte) (style(a) + 10);
            }
        }
        if (p.core != null) for (int x : new int[]{3, 21}) {
            p.door[p.core[0] + x][p.core[1] + 9] = 4;
            way[p.core[0] + x][p.core[1] + 9] = true;
        }
    }

    /**
     * The glowing doors [ANSWER 23 Dec]: in every sunken carpet room, and in about one in sixty of the glass offices, door corridors, cubicle farms and vacant floors, a little oftener higher up.
     * In a wall with only wall behind it if the area has one like that; otherwise it's a door on the other side too.
     */
    private void glowing() {
        var c = net.lal.backrooms.home.HomeConfig.get();
        for (int k = 0; k < p.areas.size(); k++) {
            Area a = p.areas.get(k);
            boolean sunk = "sunken".equals(a.rare);
            if (!sunk) {
                if (c.glowingDoorIn <= 0 || a.rare != null || a.kind != Kind.GLASS && a.kind != Kind.DOORS && a.kind != Kind.CUBES && a.kind != Kind.VACANT) continue;
                double odds = (1 + c.glowingDoorPerFloor * p.floor) / c.glowingDoorIn;
                if ((OfficePlan.mix(a.roll, 0x610DL) >>> 12 & 0xFFFFF) / (double) 0x100000 >= odds) continue;
            }
            int[] best = null;
            int least = Integer.MAX_VALUE, n = 0;
            for (int x = 2; x < S - 2; x++) for (int z = 2; z < S - 2; z++) {
                if (p.cell[x][z] != WALL || p.door[x][z] != 0 || p.window(x, z) >= 0 || near(x, z)) continue;
                for (int f = 0; f < 4; f++) {
                    int u = x + DX[f], v = z + DZ[f], sx = DZ[f], sz = DX[f];
                    if (at(u, v) != FREE || p.area[u][v] != k || way[u][v] || at(x + sx, z + sz) != WALL || at(x - sx, z - sz) != WALL || at(u + sx, v + sz) != FREE || at(u - sx, v - sz) != FREE) continue;
                    int back = solid(x - DX[f], z - DZ[f]) ? 0 : 1000, w = back + r.nextInt(500);                      // (a cupboard's worth of wall behind it, if there's one like that)
                    if (w < least) { least = w; best = new int[]{x, z, f}; }
                }
            }
            if (best == null) continue;
            p.glowing.add(best);
            way[best[0] + DX[best[2]]][best[1] + DZ[best[2]]] = true;
            p.door[best[0]][best[1]] = 9;
        }
    }

    private boolean near(int x, int z) {
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) if (p.in(x + a, z + b) && p.door[x + a][z + b] != 0) return true;
        return false;
    }

    private boolean wide(int x, int z, boolean ns) { return ns ? at(x - 1, z) == FREE || at(x + 1, z) == FREE : at(x, z - 1) == FREE || at(x, z + 1) == FREE; }

    /** All the doors of an area are one sort. */
    private static int style(Area a) {
        if (a.kind == Kind.EXECUTIVE || a.kind == Kind.ODD) return 1;
        return (a.roll >>> 44 & 7) < 3 ? 2 : 1;
    }

    // ------------------------------------------------------------------ putting things down

    /** Stands a thing w wide and d deep with its back row's first cell at x, z (facing f), if every cell of it is clear and the way round stays open. */
    private boolean stand(String n, int w, int d, int x, int z, int f) {
        int sx = DX[f + 1 & 3], sz = DZ[f + 1 & 3], fx = DX[f], fz = DZ[f];
        List<int[]> done = new ArrayList<>();
        for (int a = 0; a < w; a++) for (int b = 0; b < d; b++) {
            int u = x + sx * a + fx * b, v = z + sz * a + fz * b;
            if (u < 1 || v < 1 || u > S - 2 || v > S - 2 || way[u][v] || p.area[u][v] != p.area[x][z] || !p.put(u, v, PROP)) {
                for (int[] c : done) p.cell[c[0]][c[1]] = FREE;
                return false;
            }
            done.add(new int[]{u, v});
        }
        p.things.add(new Thing(n, x + fx * (d - 1), 1, z + fz * (d - 1), f));
        return true;
    }

    private boolean wall(int x, int z, int f) {                                            // the wall behind something that faces f
        int u = x - DX[f], v = z - DZ[f];
        return p.in(u, v) && (p.cell[u][v] == WALL || p.cell[u][v] == SOLID) && p.door[u][v] == 0;
    }

    /** Against a wall of a room, anywhere it fits. */
    private boolean against(List<int[]> cells, String n, int w, int d) {
        for (int tries = 0; tries < 40 + cells.size(); tries++) {
            int[] c = cells.get(r.nextInt(cells.size()));
            int f = r.nextInt(4), sx = DX[f + 1 & 3], sz = DZ[f + 1 & 3];
            boolean ok = true;
            for (int a = 0; a < w && ok; a++) ok = wall(c[0] + sx * a, c[1] + sz * a, f) && !hung[Math.max(0, Math.min(S - 1, c[0] + sx * a))][Math.max(0, Math.min(S - 1, c[1] + sz * a))];
            if (ok && stand(n, w, d, c[0], c[1], f)) return true;
        }
        return false;
    }

    /** On a wall of a room, y up, over floor or over something low. */
    private boolean on(List<int[]> cells, String n, int w, int y) {
        for (int tries = 0; tries < 30; tries++) {
            int[] c = cells.get(r.nextInt(cells.size()));
            if (hang(n, w, c[0], y, c[1], r.nextInt(4))) return true;
        }
        return false;
    }

    private boolean hang(String n, int w, int x, int y, int z, int f) {
        int sx = DX[f + 1 & 3], sz = DZ[f + 1 & 3];
        for (int a = 0; a < w; a++) {
            int u = x + sx * a, v = z + sz * a;
            if (u < 1 || v < 1 || u > S - 2 || v > S - 2 || p.cell[u][v] != FREE || hung[u][v] || way[u][v] || !wall(u, v, f) || p.window(u - DX[f], v - DZ[f]) >= 0) return false;
        }
        for (int a = 0; a < w; a++) hung[x + sx * a][z + sz * a] = true;
        p.things.add(new Thing(n, x, y, z, f));
        return true;
    }

    /** Anywhere on the floor. */
    private boolean loose(List<int[]> cells, String n) {
        for (int tries = 0; tries < 12; tries++) {
            int[] c = cells.get(r.nextInt(cells.size()));
            if (stand(n, 1, 1, c[0], c[1], r.nextInt(4))) return true;
        }
        return false;
    }

    /** Lying flat: walked over, so it takes up no floor. */
    private void flat(List<int[]> cells, String n) {
        int[] c = cells.get(r.nextInt(cells.size()));
        if (p.cell[c[0]][c[1]] == FREE && !hung[c[0]][c[1]] && !way[c[0]][c[1]]) { hung[c[0]][c[1]] = true; p.things.add(new Thing(n, c[0], 1, c[1], r.nextInt(4))); }
    }

    private String desk(Area a) {
        if ("department".equals(a.rare)) return "desk_same";
        int n = r.nextInt(100);
        return n < 30 ? "desk_crt_off" : n < (a.decayed ? 34 : 48) ? "desk_crt_blue" : n < 54 ? "desk_crt_saver" : n < 58 ? "desk_crt_login" : n < 78 ? "desk_papers" : "desk";
    }

    private String chair(Area a) { return r.nextInt(a.decayed ? 3 : 14) == 0 ? "chair_down" : "chair"; }

    // ------------------------------------------------------------------ rooms

    private void room(Area a, List<int[]> cells) {
        int n = cells.size();
        switch (a.kind) {
            case VACANT, DARK, PILLARS -> {
                for (int k = 0; k < n / 500 + 1; k++) if (r.nextInt(3) == 0) loose(cells, pick("trolley", "lamp_pole", "chair", "box", "chair_down", "bin", "plant_dead"));
                if (n > 200) { on(cells, "extinguisher", 1, 1); if (r.nextBoolean()) on(cells, "clock", 1, 2); if (r.nextInt(4) == 0) against(cells, "cooler_empty", 1, 1); }
                windows(a, cells);
                rows(a, cells);
            }
            case CUBES, INTERIOR -> {
                if (a.rare != null && !a.rare.equals("department")) { wrong(a, cells); return; }
                boolean lit = a.kind == Kind.INTERIOR;
                for (int[] c : cells) for (int f = 0; f < 4; f++) {
                    int b = at(c[0] - DX[f], c[1] - DZ[f]), b2 = at(c[0] - DX[f] + DX[f + 1 & 3], c[1] - DZ[f] + DZ[f + 1 & 3]);
                    if (b != LOW && b != HIGH || b2 != LOW && b2 != HIGH || a.rare == null && r.nextInt(100) >= 86) continue;
                    if (!stand(lit && r.nextInt(3) > 0 ? "desk_crt_blue" : desk(a), 2, 1, c[0], c[1], f)) continue;
                    if (r.nextInt(100) < 80) stand(chair(a), 1, 1, c[0] + DX[f] + (r.nextBoolean() ? DX[f + 1 & 3] : 0), c[1] + DZ[f] + (r.nextBoolean() ? DZ[f + 1 & 3] : 0), f + 2 & 3);
                }
                for (int k = 0; k < n / 160 + 1; k++) if (r.nextInt(3) == 0) loose(cells, pick("bin", "bin_full", "box", "chair", "plant"));
                if (r.nextInt(3) == 0) against(cells, "cooler", 1, 1);
                if (lit) { against(cells, "armchair", 1, 1); against(cells, "plant", 1, 1); against(cells, "cooler", 1, 1); }
                if (r.nextBoolean()) against(cells, pick("printer", "fax", "shredder"), 1, 1);
                on(cells, pick("clock", "corkboard_2", "poster_team", "poster_focus"), 2, 2);
                windows(a, cells);
            }
            case FILING -> {
                for (int k = 0; k < n / 120 + 1; k++) if (r.nextInt(3) == 0) loose(cells, pick("box", "boxes", "trolley"));
                if (r.nextInt(3) == 0) against(cells, "lateral", 2, 1);
            }
            case MEETING -> meeting(a, cells);
            case BREAK -> {
                String[] run = {"fridge", "counter", "counter_sink", "counter_microwave", "counter_coffee", "counter"};
                line(cells, run);
                against(cells, r.nextInt(12) == 0 ? "vending_on" : "vending", 1, 1);
                against(cells, "cooler", 1, 1);
                on(cells, "corkboard_1", 2, 2);
                for (int k = 0; k < 1 + n / 70; k++) table(cells, "table_round", 1, 1, "chair_stack");
                against(cells, "bin_full", 1, 1);
                on(cells, "clock", 1, 2);
            }
            case COPY -> {
                against(cells, "copier", 2, 1);
                against(cells, "printer", 1, 1);
                against(cells, "shredder", 1, 1);
                against(cells, "cupboard", 1, 1);
                against(cells, "boxes", 1, 1);
                against(cells, "bin_full", 1, 1);
                if (n > 90) against(cells, "copier", 2, 1);
                on(cells, "corkboard_2", 2, 2);
                flat(cells, "litter");
            }
            case MAIL -> {
                for (int k = 0; k < 2 + n / 60; k++) against(cells, "mail_slots", 2, 1);
                loose2(cells, "mail_trolley", 2, 1);
                table(cells, "table", 3, 2, null);
                for (int k = 0; k < 3; k++) against(cells, pick("box", "boxes"), 1, 1);
            }
            case RECEPTION -> {
                table(cells, "reception", 3, 1, "chair");
                against(cells, "sofa", 2, 1);
                against(cells, "armchair", 1, 1);
                loose2(cells, "table_coffee", 2, 1);
                against(cells, "plant", 1, 1);
                on(cells, "logo", 2, 2);
                on(cells, "directory", 1, 1);
            }
            case TRAINING -> {
                int f = a.w() >= a.d() ? 1 : 2;                                                 // the desks look one way, rows of them
                on(cells, "screen", 3, 1);
                for (int x = a.x0 + 3; x < a.x1 - 2; x++) for (int z = a.z0 + 3; z < a.z1 - 2; z++) {
                    int u = f == 1 ? x - a.x0 : z - a.z0, v = f == 1 ? z - a.z0 : x - a.x0;
                    if (u % 3 == 0 && v % 3 == (f == 1 ? 0 : 1) && x < S - 1 && z < S - 1 && at(x, z) == FREE && stand("desk_crt_login", 2, 1, x, z, f)) stand(chair(a), 1, 1, x + DX[f], z + DZ[f], f + 2 & 3);
                }
            }
            case SERVER, ARCHIVE -> {
                boolean s = a.kind == Kind.SERVER, along = a.w() >= a.d();
                for (int x = a.x0 + 3; x < a.x1 - 2; x++) for (int z = a.z0 + 3; z < a.z1 - 2; z++) {
                    int v = along ? z - a.z0 : x - a.x0, u = along ? x - a.x0 : z - a.z0;
                    if (v % 3 == 0 && u % 8 != 7 && x < S - 1 && z < S - 1 && at(x, z) == FREE) stand(s ? "rack" : "shelf_archive", 1, 1, x, z, along ? 0 : 1);
                }
                if (!s) { loose(cells, "boxes"); loose(cells, "trolley"); }
            }
            case EXECUTIVE -> {
                table(cells, "desk_exec", 3, 1, "chair_leather");
                against(cells, "shelf_1", 1, 1);
                against(cells, "shelf_2", 1, 1);
                against(cells, "sofa", 2, 1);
                against(cells, "plant", 1, 1);
                against(cells, "coat_stand", 1, 1);
                on(cells, "painting", 2, 2);
                on(cells, "clock", 1, 2);
            }
            case SUNKEN -> {                                                                   // [picture 12] a desk with a dead computer, a chair a long way from it, and nothing else
                against(cells, "desk_crt_off", 2, 1);
                against(cells, "chair", 1, 1);
            }
            case CORE -> core(cells);
            case CAFETERIA -> cafeteria(a, cells);
            case CALLS -> {                                                                    // rows of booths back to back, and a board that has never gone down
                boolean ew = a.w() >= a.d();
                int f = ew ? 0 : 3;
                for (int x = a.x0 + 3; x < a.x1 - 2; x++) for (int z = a.z0 + 3; z < a.z1 - 2; z++) {
                    int u = ew ? x - a.x0 : z - a.z0, v = (ew ? z - a.z0 : x - a.x0) % 6;
                    if (v != 4 && v != 5 || u % 9 == 8 || x > S - 3 || z > S - 3 || at(x, z) != FREE) continue;
                    int g = v == 4 ? f : f + 2 & 3;
                    if (stand("call_booth", 1, 1, x, z, g) && r.nextInt(5) > 0) stand(chair(a), 1, 1, x + DX[g], z + DZ[g], g + 2 & 3);
                }
                for (int k = 0; k < 2; k++) on(cells, "call_board", 3, 2);
                on(cells, "corkboard_1", 2, 2);
                against(cells, "cooler", 1, 1);
                against(cells, "printer", 1, 1);
            }
            case BOARDROOM -> boardroom(a, cells);
            case NURSE -> {
                against(cells, "exam_bed", 1, 2);
                if (n > 60) against(cells, "exam_bed", 1, 2);
                on(cells, "eye_chart", 1, 2);
                on(cells, "medicine", 1, 2);
                against(cells, "scales", 1, 1);
                against(cells, "counter_sink", 1, 1);
                against(cells, "cupboard", 1, 1);
                if (!table(cells, "desk_papers", 2, 1, "chair")) against(cells, "chair", 1, 1);
                against(cells, "bin", 1, 1);
            }
            case MOTHERS -> {
                against(cells, "armchair", 1, 1);
                against(cells, "changing", 1, 1);
                against(cells, "mini_fridge", 1, 1);
                against(cells, "lh:crib", 2, 1);
                against(cells, "plant", 1, 1);
                on(cells, "clock", 1, 2);
                on(cells, "painting", 2, 2);
                if (n > 40) { against(cells, "sofa", 2, 1); against(cells, "lamp_pole", 1, 1); against(cells, "counter_sink", 1, 1); loose2(cells, "table_coffee", 2, 1); }
            }
            case GYM -> {
                int mirror = r.nextInt(4);
                for (int[] c : cells) hang("gym_mirror", 1, c[0], 1, c[1], mirror);
                for (int k = 0; k < 2 + n / 60; k++) loose2(cells, "treadmill", 1, 2);
                for (int k = 0; k < 1 + n / 70; k++) loose(cells, "bike");
                for (int k = 0; k < 1 + n / 130; k++) loose2(cells, "weight_bench", 1, 2);
                for (int k = 0; k < 2; k++) against(cells, "weights", 2, 1);
                for (int k = 0; k < 3; k++) against(cells, "locker", 1, 1);
                against(cells, "cooler", 1, 1);
                against(cells, "bench", 2, 1);
                on(cells, "poster_team", 2, 1);
                on(cells, "clock", 1, 2);
            }
            case SUPPLY -> {
                for (int k = 0; k < 4 + n / 12; k++) against(cells, r.nextInt(5) == 0 ? "boxes" : "shelf_supply", 1, 1);
                if (n > 40) for (int k = 0; k < n / 30; k++) loose(cells, pick("boxes", "box", "shelf_supply", "trolley"));
                against(cells, "desk_papers", 2, 1);
                against(cells, "carpet_roll", 1, 1);
            }
            case BOILER, AIR, PRINT, LOADING, PHONES -> plant(a, cells);
            case SECURITY -> {
                if (!against(cells, "camera_wall", 3, 1) && !against(cells, "camera_wall", 3, 1)) table(cells, "camera_wall", 3, 1, null);
                for (OfficePlan.Thing t : new ArrayList<>(p.things)) if (t.name().equals("camera_wall") && p.area[t.x()][t.z()] == p.area[cells.get(0)[0]][cells.get(0)[1]])
                    stand("chair_leather", 1, 1, t.x() + DX[t.f() + 1 & 3] + DX[t.f()], t.z() + DZ[t.f() + 1 & 3] + DZ[t.f()], t.f() + 2 & 3);
                on(cells, "st:key_rack", 1, 2);
                against(cells, "locker", 1, 1);
                against(cells, "files_a", 1, 1);
                against(cells, "coat_stand", 1, 1);
                on(cells, "clock", 1, 2);
                on(cells, "corkboard_2", 2, 2);
            }
            case GALLERY -> {
                windows(a, cells);
                for (int k = 0; k < 2 + n / 60; k++) against(cells, pick("plant", "planter_low", "armchair"), r.nextInt(3) == 0 ? 2 : 2, 1);
                for (int k = 0; k < 1 + n / 80; k++) loose2(cells, "bench", 2, 1);
                for (int k = 0; k < 2; k++) on(cells, "painting", 2, 2);
            }
            case PARKING -> parking(a, cells);
            case SHRINK -> shrink(a);
            case ATRIUM, MEZZANINE, AUDITORIUM -> hall(a, cells);
            case SERVICE, ODD -> {
                if (r.nextInt(3) == 0) on(cells, "extinguisher", 1, 1);
                if (r.nextInt(3) == 0) on(cells, "pull", 1, 1);
                if (r.nextInt(8) == 0 && n > 24) against(cells, pick("trolley", "box", "cleaning", "plant_dead"), 1, 1);
                plates(cells);
            }
            case DOORS, DECAY, GLASS -> {
                if (n <= 60) office(a, cells);
                else {
                    plates(cells);
                    if (r.nextInt(3) == 0) on(cells, pick("extinguisher", "pull", "clock"), 1, 1);
                    if (r.nextInt(4) == 0) on(cells, "poster_" + pick("team", "focus", "stairs", "time"), 2, 1);
                    if (r.nextInt(4) == 0) against(cells, pick("chair", "cooler", "bench", "plant", "box"), 1, 1);
                }
            }
            default -> {}
        }
        if ("no_carpet".equals(a.rare)) for (int k = 0; k < n / 60 + 2; k++) against(cells, "carpet_roll", 1, 1);
        if (a.decayed) for (int k = 0; k < n / 26 + 1; k++) flat(cells, pick("litter", "litter", "plaster", "plaster", "tile_down", "shards", "stain", "blind_down"));
        else if (n > 60 && r.nextInt(5) == 0) flat(cells, pick("litter", "stain"));
    }

    // ------------------------------------------------------------------ the newer areas [ANSWER 23 Dec]

    private void cafeteria(Area a, List<int[]> cells) {
        boolean along = a.w() >= a.d();
        int u = 0;
        for (int[] c : cells) u += along ? c[0] - a.x0 - 1 : c[1] - a.z0 - 1;
        if (u / cells.size() < 6) {                                                           // the kitchen
            line(cells, new String[]{"range", "range", "counter", "counter_sink"});
            for (int k = 0; k < 2; k++) against(cells, "fridge", 1, 1);
            for (int k = 0; k < 4 + cells.size() / 14; k++) against(cells, pick("counter", "counter_microwave", "range", "shelf_supply", "counter"), 1, 1);
            for (int k = 0; k < cells.size() / 40; k++) loose(cells, "counter");
            against(cells, "bin_full", 1, 1);
            on(cells, "extinguisher", 1, 1);
            return;
        }
        for (int x = a.x0 + 2; x < a.x1 - 2; x++) for (int z = a.z0 + 2; z < a.z1 - 3; z++) {
            int s = along ? x - a.x0 : z - a.z0, t = along ? z - a.z0 : x - a.x0;
            if (s < 10 || (s - 10) % 5 != 0 || (t - 3) % 6 != 0 || r.nextInt(12) == 0 || at(x, z) != FREE) continue;
            int f = along ? 1 : 2;
            if (!stand("cafe_table", 2, 2, x, z, f)) continue;
            for (int q = 0; q < 2; q++) for (int side = 0; side < 2; side++) if (r.nextInt(6) > 0) {
                int g = side == 0 ? f : f + 2 & 3, o = side == 0 ? 2 : -1;
                stand("chair_stack", 1, 1, x + DX[f + 1 & 3] * q + DX[f] * o, z + DZ[f + 1 & 3] * q + DZ[f] * o, g + 2 & 3);
            }
        }
        for (int k = 0; k < 2; k++) against(cells, r.nextInt(12) == 0 ? "vending_on" : "vending", 1, 1);
        against(cells, "bin_full", 1, 1);
        on(cells, "menu_board", 2, 2);
        on(cells, "clock", 1, 2);
        on(cells, "corkboard_1", 2, 2);
        flat(cells, "litter");
    }

    private void boardroom(Area a, List<int[]> cells) {
        if (cells.size() < 50) { against(cells, "sofa", 2, 1); against(cells, "plant", 1, 1); on(cells, "painting", 2, 2); return; }
        double mx = 0, mz = 0;
        for (int[] c : cells) { mx += c[0]; mz += c[1]; }
        mx /= cells.size();
        mz /= cells.size();
        boolean along = a.w() >= a.d();
        int long_ = (along ? a.w() : a.d()) - 6, f = along ? 1 : 2, parts = Math.max(1, Math.min(4, long_ / 3)), x = (int) Math.round(mx), z = (int) Math.round(mz);
        for (int k = 0; k < parts; k++) {                                                     // one table as long as the room
            int o = -parts * 3 / 2 + 3 * k, bx = along ? x + o : x + 1, bz = along ? z : z + o;
            if (!stand("board_table", 2, 3, bx, bz, f)) continue;
            for (int q = 0; q < 3; q++) for (int side = 0; side < 2; side++) {
                int s = side == 0 ? -1 : 2;
                stand("chair_leather", 1, 1, bx + DX[f] * q + DX[f + 1 & 3] * s, bz + DZ[f] * q + DZ[f + 1 & 3] * s, side == 0 ? f + 1 & 3 : f + 3 & 3);
            }
        }
        on(cells, "screen", 3, 1);
        for (int k = 0; k < 3; k++) on(cells, "painting", 2, 2);
        against(cells, "counter_coffee", 1, 1);
        for (int k = 0; k < 2; k++) against(cells, "plant", 1, 1);
        on(cells, "clock", 1, 2);
    }

    private void plant(Area a, List<int[]> cells) {
        int n = cells.size();
        boolean along = a.w() >= a.d();
        switch (a.kind) {
            case BOILER -> {
                for (int k = 0; k < 1 + n / 110; k++) if (!against(cells, "boiler", 2, 2)) loose2(cells, "boiler", 2, 2);
                for (int k = 0; k < 2 + n / 80; k++) against(cells, "tank", 1, 1);
                for (int k = 0; k < 4 + n / 40; k++) against(cells, "pipe_valve", 1, 1);
                for (int k = 0; k < 2; k++) against(cells, "pump", 1, 1);
                for (int k = 0; k < 3; k++) on(cells, "gauges", 1, 2);
                overhead(a, "pipes", along ? 0 : 1, 4);
                against(cells, "st:workbench", 2, 1);
            }
            case AIR -> {
                for (int k = 0; k < 1 + n / 90; k++) if (!against(cells, "air_unit", 3, 2)) loose2(cells, "air_unit", 3, 2);
                for (int k = 0; k < 3; k++) against(cells, pick("filters", "pump", "st:ac_outdoor"), 1, 1);
                for (int k = 0; k < 2; k++) on(cells, "gauges", 1, 2);
                overhead(a, "duct", along ? 0 : 1, 5);
            }
            case PRINT -> {
                for (int k = 0; k < 1 + n / 120; k++) if (!table(cells, "press", 3, 2, null)) against(cells, "press", 3, 2);
                for (int k = 0; k < 3; k++) against(cells, "paper_rolls", 1, 1);
                for (int k = 0; k < 2 + n / 60; k++) if (r.nextBoolean()) loose(cells, "paper_stack"); else against(cells, "paper_stack", 1, 1);
                against(cells, "cutter", 1, 1);
                against(cells, "copier", 2, 1);
                against(cells, "desk_papers", 2, 1);
                for (int k = 0; k < 4; k++) flat(cells, "litter");
            }
            case PHONES -> {
                for (int x = a.x0 + 3; x < a.x1 - 2; x++) for (int z = a.z0 + 3; z < a.z1 - 2; z++) {
                    int v = along ? z - a.z0 : x - a.x0, u = along ? x - a.x0 : z - a.z0;
                    if (v % 4 == 3 && u % 9 != 8 && x < S - 1 && z < S - 1 && at(x, z) == FREE) stand("exchange", 1, 1, x, z, along ? 0 : 1);
                }
                for (int k = 0; k < 2; k++) against(cells, "switchboard", 2, 1);
                overhead(a, "cord", 0, 7);
            }
            default -> {                                                                      // the loading bay: shutters down one side, that have never been up
                int f = along ? 0 : 3, bay = 0, z = along ? a.z1 - 1 : a.z0 + 2, x = along ? a.x0 + 2 : a.x1 - 1;
                for (int u = 0; u < (along ? a.w() : a.d()) - 4; u++) {
                    int cx = along ? x + u : x, cz = along ? z : z + u;
                    boolean clear = true;
                    for (int q = 0; q < 3 && clear; q++) clear = wall(cx + DX[f + 1 & 3] * q, cz + DZ[f + 1 & 3] * q, f);
                    if (!clear || !stand("st:shutter", 3, 1, cx, cz, f)) continue;
                    if (bay < 4) hang("st:bay_number_" + ++bay, 1, cx - DX[f + 1 & 3], 3, cz - DZ[f + 1 & 3], f);
                    u += 5;
                }
                for (int k = 0; k < 3 + n / 45; k++) loose(cells, pick("pallet", "pallet_full", "pallet_full", "st:dolly", "boxes"));
                for (int k = 0; k < 2; k++) loose2(cells, "pallet_jack", 1, 2);
                against(cells, "desk_papers", 2, 1);
                on(cells, "extinguisher", 1, 1);
                overhead(a, "pipes", along ? 0 : 1, 8);
            }
        }
    }

    /** Pipes or ducts in lines under a ceiling, every so many blocks. */
    private void overhead(Area a, String n, int f, int every) {
        for (int x = a.x0 + 1; x < a.x1; x++) for (int z = a.z0 + 1; z < a.z1; z++) {
            int v = f == 0 ? z - a.z0 : x - a.x0;
            if (v % every != every / 2 || x > S - 1 || z > S - 1 || n.equals("cord") && r.nextInt(3) > 0) continue;
            byte c = at(x, z);
            if (c != FREE || way[x][z] || hung[x][z]) continue;
            hung[x][z] = true;
            p.things.add(new Thing(n, x, 90, z, f));
        }
    }

    private void parking(Area a, List<int[]> cells) {
        boolean along = a.w() >= a.d();
        int len = along ? a.w() : a.d(), deep = along ? a.d() : a.w();
        for (int u = 1; u < len - 2; u += 4) for (int side = 0; side < 2; side++) {           // a stop at the head of every bay, and no cars
            int v = side == 0 ? 1 : deep - 2, f = along ? side == 0 ? 2 : 0 : side == 0 ? 1 : 3;
            int x = a.x0 + 1 + (along ? u + 1 : v), z = a.z0 + 1 + (along ? v : u + 1);
            if (f == 2 || f == 3) { if (along) x++; }
            if (!along && f == 3) z++;
            if (r.nextInt(6) > 0) stand("wheel_stop", 2, 1, x, z, f);
        }
        against(cells, "pay_machine", 1, 1);
        loose2(cells, "barrier", 3, 1);
        for (int k = 0; k < 3; k++) loose(cells, "bollard");
        for (int k = 0; k < 2; k++) on(cells, "sign_p", 1, 2);
        for (int k = 0; k < 2; k++) against(cells, "st:shutter", 3, 1);
        on(cells, "extinguisher", 1, 1);
        overhead(a, "pipes", along ? 0 : 1, 9);
        flat(cells, "stain");
    }

    /** At the far end of the corridor that shrinks, where nobody could get to it: a door. */
    private void shrink(Area a) {
        boolean along = a.w() >= a.d(), back = (a.roll & 4) != 0;
        if (p.things.stream().anyMatch(t -> t.name().equals("tiny_door") && p.area[t.x()][t.z()] == p.area[a.x0 + 1][a.z0 + 1])) return;
        int mid = along ? (a.z0 + a.z1) / 2 : (a.x0 + a.x1) / 2, end = along ? back ? a.x0 + 1 : a.x1 - 1 : back ? a.z0 + 1 : a.z1 - 1;
        for (int o = 0; o < 2; o++) {
            int x = along ? end : mid + o, z = along ? mid + o : end;
            if (at(x, z) != PROP) continue;
            p.things.add(new Thing("tiny_door", x, 1, z, along ? back ? 1 : 3 : back ? 2 : 0));
            return;
        }
    }

    /** What stands about in the atrium, the auditorium and the mezzanine. */
    private void hall(Area a, List<int[]> cells) {
        OfficeHalls.Hall h = p.hall;
        int q = p.floor - h.lo(), n = cells.size();
        switch (a.kind) {
            case ATRIUM -> {
                if (q == 0) {
                    for (int u = 11; u <= 19; u += 8) for (int v = 7; v <= 17; v += 10) { int[] c = h.cell(u, v); planter(c[0], c[1]); }
                    int[] m = h.cell(14, 12);
                    stand("reception", 3, 1, m[0], m[1], h.face(2));
                    for (int k = 0; k < 5; k++) loose2(cells, "bench", 2, 1);
                    on(cells, "logo", 2, 2);
                } else for (int k = 0; k < 4; k++) against(cells, pick("bench", "planter_low", "sofa"), 2, 1);
                for (int k = 0; k < 3; k++) against(cells, "plant", 1, 1);
                on(cells, "directory", 1, 1);
            }
            case MEZZANINE -> {
                if (q == 0) {
                    for (int k = 0; k < 2; k++) table(cells, "table", 3, 2, "chair");
                    for (int u = 9; u < 30; u += 7) { int[] c = h.cell(u, 21); planter(c[0], c[1]); }
                    for (int k = 0; k < 3; k++) loose2(cells, "sofa", 2, 1);
                } else for (int[] c : cells) {
                    int[] o = h.own(c[0], c[1]);
                    if (o[1] != 4 || o[0] % 4 != 2 || o[0] < 6 || !stand(desk(a), 2, 1, c[0], c[1], h.face(2))) continue;
                    stand("chair", 1, 1, c[0] + DX[h.face(2)], c[1] + DZ[h.face(2)], h.face(0));
                }
                against(cells, "cooler", 1, 1);
                for (int k = 0; k < 3; k++) against(cells, "plant", 1, 1);
                on(cells, "clock", 1, 2);
            }
            default -> {
                if (q == 0) return;
                for (int k = 0; k < 2; k++) against(cells, "bench", 2, 1);
                against(cells, "st:stage_lamp_on", 1, 1);
                on(cells, "exit_wall_g", 1, 3);
                on(cells, "poster_team", 2, 1);
            }
        }
    }

    private void planter(int x, int z) {
        for (int f = 0; f < 4; f++) if (stand("planter", 2, 2, x, z, f)) return;
    }

    /** The four offices something is wrong with: desks in rows on a lawn, or in water, or under sheets, or as they were in 1974. */
    private void wrong(Area a, List<int[]> cells) {
        String w = a.rare;
        int n = cells.size();
        for (int[] c : cells) for (int f = 0; f < 4; f++) {
            int b = at(c[0] - DX[f], c[1] - DZ[f]), b2 = at(c[0] - DX[f] + DX[f + 1 & 3], c[1] - DZ[f] + DZ[f + 1 & 3]);
            if (b != LOW && b != HIGH || b2 != LOW && b2 != HIGH || r.nextInt(100) >= 90) continue;
            if (!stand(w.equals("sheets") ? "sheet_desk" : w.equals("seventies") ? "desk_70" : r.nextInt(3) == 0 ? "desk_crt_blue" : desk(a), 2, 1, c[0], c[1], f)) continue;
            stand(w.equals("sheets") ? "sheet_chair" : w.equals("seventies") ? "chair_orange" : "chair", 1, 1, c[0] + DX[f], c[1] + DZ[f], f + 2 & 3);
        }
        switch (w) {
            case "lawn" -> {
                loose2(cells, "mower", 1, 2);
                for (int k = 0; k < n / 45; k++) loose(cells, "lh:shrub");
                for (int k = 0; k < n / 4; k++) flat(cells, "tuft");
            }
            case "flooded" -> { for (int k = 0; k < n / 60; k++) loose(cells, pick("chair_down", "bin", "box")); against(cells, "cleaning", 1, 1); }
            case "sheets" -> {
                for (int k = 0; k < n / 28; k++) loose(cells, pick("sheet_low", "sheet_tall", "sheet_chair"));
                for (int k = 0; k < 3; k++) against(cells, "sheet_tall", 1, 1);
            }
            default -> {
                for (int k = 0; k < 2 + n / 80; k++) against(cells, pick("lamp_70", "plant", "files_c"), 1, 1);
                on(cells, "clock_sun", 1, 2);
                on(cells, "painting", 2, 2);
                for (int k = 0; k < 2; k++) loose(cells, "lamp_70");
            }
        }
    }

    /** One small room: somebody's office, a closet, a little meeting room, or nothing at all. */
    private void office(Area a, List<int[]> cells) {
        int n = r.nextInt(100);
        if ("left_on".equals(a.rare) && p.things.stream().noneMatch(t -> t.name().equals("desk_left_on"))) {
            if (table(cells, "desk_left_on", 2, 1, "chair") | against(cells, "coat_stand", 1, 1)) { against(cells, "shelf_1", 1, 1); on(cells, "clock", 1, 2); return; }
        }
        if (n < 52) {
            if (!table(cells, desk(a), 2, 1, chair(a))) against(cells, desk(a), 2, 1);
            if (r.nextBoolean()) against(cells, pick("shelf_1", "shelf_2", "files_a", "files_c"), 1, 1);
            if (r.nextInt(3) == 0) against(cells, pick("plant", "plant_dead", "coat_stand", "bin", "armchair"), 1, 1);
            if (r.nextInt(3) == 0) on(cells, pick("corkboard_1", "corkboard_2", "painting", "poster_time", "poster_focus"), 2, 2);
        } else if (n < 66) {
            for (int k = 0; k < 4; k++) against(cells, pick("boxes", "box", "cupboard", "shelf_1", "locker", "files_b"), 1, 1);
            if (r.nextInt(3) == 0) against(cells, "cleaning", 1, 1);
        } else if (n < 78) {
            table(cells, "table_round", 1, 1, "chair_stack");
            on(cells, "whiteboard", 3, 2);
        } else if (n < 84) {
            against(cells, "copier", 2, 1);
            against(cells, "boxes", 1, 1);
        } else if (n < 90) loose(cells, "chair");
    }

    private void meeting(Area a, List<int[]> cells) {
        if (cells.size() < 30) { office(a, cells); return; }
        table(cells, "table", 3, 2, "chair");
        on(cells, "whiteboard", 3, 2);
        if (r.nextInt(3) == 0) on(cells, "screen", 3, 1);
        if (r.nextInt(3) == 0) against(cells, pick("plant", "cooler", "bin"), 1, 1);
        if (r.nextInt(3) == 0) on(cells, "clock", 1, 2);
        windows(a, cells);
    }

    /** Something in the middle of a room with chairs round it. */
    private boolean table(List<int[]> cells, String n, int w, int d, String chair) {
        double cx = 0, cz = 0;
        for (int[] c : cells) { cx += c[0]; cz += c[1]; }
        double mx = cx / cells.size(), mz = cz / cells.size();
        List<int[]> by = new ArrayList<>(cells);
        double sway = Math.sqrt(cells.size()) * .16;
        double tx = mx + (r.nextDouble() - .5) * 2 * sway, tz = mz + (r.nextDouble() - .5) * 2 * sway;
        by.sort((a, b) -> Double.compare(Math.hypot(a[0] - tx, a[1] - tz), Math.hypot(b[0] - tx, b[1] - tz)));
        for (int k = 0; k < Math.min(14, by.size()); k++) {
            int[] c = by.get(k);
            int f = r.nextInt(4);
            if (!stand(n, w, d, c[0], c[1], f)) continue;
            if (chair == null) return true;
            int sx = DX[f + 1 & 3], sz = DZ[f + 1 & 3], fx = DX[f], fz = DZ[f];
            if (chair.startsWith("chair_leather") || n.startsWith("desk") || n.equals("reception")) { stand(chair, 1, 1, c[0] + sx * (w / 2) - fx, c[1] + sz * (w / 2) - fz, f); return true; }
            for (int q = 0; q < w; q++) {
                if (r.nextInt(5) > 0) stand(chair, 1, 1, c[0] + sx * q - fx, c[1] + sz * q - fz, f);
                if (r.nextInt(5) > 0) stand(chair, 1, 1, c[0] + sx * q + fx * d, c[1] + sz * q + fz * d, f + 2 & 3);
            }
            return true;
        }
        return false;
    }

    private void loose2(List<int[]> cells, String n, int w, int d) {
        for (int tries = 0; tries < 20; tries++) { int[] c = cells.get(r.nextInt(cells.size())); if (stand(n, w, d, c[0], c[1], r.nextInt(4))) return; }
    }

    /** Units side by side along one wall. */
    private void line(List<int[]> cells, String[] run) {
        for (int tries = 0; tries < 60 + 2 * cells.size(); tries++) {
            int[] c = cells.get(r.nextInt(cells.size()));
            int f = r.nextInt(4), sx = DX[f + 1 & 3], sz = DZ[f + 1 & 3];
            boolean ok = true;
            for (int k = 0; k < run.length && ok; k++) { int x = c[0] + sx * k, z = c[1] + sz * k; ok = at(x, z) == FREE && !p.keep[x][z] && wall(x, z, f); }
            if (!ok) continue;
            for (int k = 0; k < run.length; k++) stand(run[k], 1, 1, c[0] + sx * k, c[1] + sz * k, f);
            return;
        }
    }

    /** Under and over an area's windows: radiators, and blinds, up or down or hanging off. */
    private void windows(Area a, List<int[]> cells) {
        if (!a.windows || "window".equals(a.rare)) return;
        int mode = a.kind == Kind.PILLARS ? 0 : r.nextInt(4);
        for (int[] c : cells) for (int f = 0; f < 4; f++) {
            int u = c[0] - DX[f], v = c[1] - DZ[f];
            if (!p.in(u, v) || p.window(u, v) != f) continue;
            if (a.kind != Kind.CUBES && r.nextInt(4) > 0) stand("radiator", 1, 1, c[0], c[1], f);
            if (!hung[c[0]][c[1]] && (mode == 0 || r.nextInt(12) == 0)) {
                hung[c[0]][c[1]] = true;
                String b = a.decayed && r.nextInt(3) == 0 ? "blind_broken" : r.nextInt(3) == 0 ? "blind_half" : "blind";
                p.things.add(new Thing(b, c[0], 3, c[1], f));
                if (b.equals("blind") && r.nextBoolean()) p.things.add(new Thing(b, c[0], 2, c[1], f));
            }
        }
    }

    /** Shut doors in a row along a wall of an open floor [picture 06], and exit signs hung from the ceiling. */
    private void rows(Area a, List<int[]> cells) {
        if (cells.size() < 120) return;
        for (int tries = 0; tries < 3; tries++) {
            int[] c = cells.get(r.nextInt(cells.size()));
            int f = r.nextInt(4), sx = DX[f + 1 & 3], sz = DZ[f + 1 & 3];
            for (int n = 0; n < 40 && !wall(c[0], c[1], f); n++) c = cells.get(r.nextInt(cells.size()));
            int kind = 10 + style(a);
            for (int k = 0; k < 4; k++) {
                int x = c[0] + sx * k * 3 - DX[f], z = c[1] + sz * k * 3 - DZ[f];
                if (x < 1 || z < 1 || x > S - 2 || z > S - 2 || p.cell[x][z] != WALL || p.window(x, z) >= 0 || near(x, z) || !solid(x + sx, z + sz) || !solid(x - sx, z - sz)) continue;
                if (at(x + DX[f], z + DZ[f]) != FREE) continue;
                p.door[x][z] = (byte) kind;
            }
        }
    }

    private void plates(List<int[]> cells) {                                                // room numbers, beside the doors
        for (int[] c : cells) for (int f = 0; f < 4; f++) {
            int u = c[0] - DX[f] + DX[f + 1 & 3], v = c[1] - DZ[f] + DZ[f + 1 & 3];
            if (p.in(u, v) && p.door[u][v] % 10 > 0 && r.nextInt(3) > 0) hang("plate_" + (1 + r.nextInt(6)), 1, c[0], 2, c[1], f);
        }
    }

    // ------------------------------------------------------------------ the core

    private void core(List<int[]> cells) {
        int a = p.core[0], b = p.core[1], x = cells.get(0)[0] - a, z = cells.get(0)[1] - b;
        for (int[] c : cells) { x = Math.min(x, c[0] - a); z = Math.min(z, c[1] - b); }
        if (z >= 14 && x < 16) {                                                              // a restroom
            for (int k = 0; k < 3; k++) {
                stand("toilet", 1, 1, a + x + 2 * k, b + 19, 0);
                stand("stall", 1, 1, a + x + 2 * k + 1, b + 19, 0);
            }
            for (int k = 0; k < 2; k++) {
                int u = a + x + 6, v = b + 15 + 2 * k;
                if (stand("sink", 1, 1, u, v, 3)) p.things.add(new Thing("mirror", u, 2, v, 3));
            }
            hang("dryer", 1, a + x, 1, b + 15, 1);
        } else if (z >= 14 && x < 20) {
            against(cells, "cupboard", 1, 1);
            against(cells, "cleaning", 1, 1);
            against(cells, "box", 1, 1);
        } else if (z >= 14) {
            against(cells, "locker", 1, 1);
            for (int k = 0; k < 3; k++) p.things.add(new Thing("pipes", a + 21 + k, 3, b + 18, 0));
        } else {                                                                              // the lobby and the corridor
            against(cells, "plant", 1, 1);
            on(cells, "directory", 1, 1);
            on(cells, "extinguisher", 1, 1);
            hang("sign_women", 1, a + 5, 2, b + 12, 0);
            hang("sign_men", 1, a + 13, 2, b + 12, 0);
            hang("sign_janitor", 1, a + 19, 2, b + 12, 0);
            int n = p.floor + 1;
            for (int k : new int[]{4, 20}) hang("floor_" + (r.nextInt(14) == 0 ? "13" : r.nextInt(14) == 0 ? "" + (1 + r.nextInt(6)) : "" + n), 1, a + k, 2, b + 10, 2);   // (now and then it's wrong)
            if (r.nextInt(3) == 0) against(cells, "bin", 1, 1);
        }
    }

    // ------------------------------------------------------------------ overhead

    private void ceilings() {
        int ox = p.i * S, oz = p.j * S;
        for (int x = 1; x < S - 1; x++) for (int z = 1; z < S - 1; z++) {
            byte c = p.cell[x][z];
            if (c != FREE || hung[x][z] || way[x][z]) continue;
            Area a = p.areas.get(p.area[x][z]);
            if (a.kind == Kind.SUNKEN || a.kind == Kind.SHRINK || p.hall != null && a.kind == p.hall.kind()) continue;
            int wx = Math.floorMod(ox + x, 16), wz = Math.floorMod(oz + z, 12);
            String n = wx == 6 && wz == 0 ? "vent" : wx == 13 && wz == 6 ? "sprinkler" : wx == 5 && wz == 6 ? "smoke" : wx == 14 && wz == 0 ? "speaker" : null;
            if (n == null && a.decayed && r.nextInt(140) == 0) n = r.nextInt(3) == 0 ? "cord" : "sag";
            if (n == null && r.nextInt(900) == 0 && a.kind != Kind.CORE) n = "exit_" + (r.nextInt(4) == 0 ? "r" : "g");
            if (n != null) p.things.add(new Thing(n, x, 90, z, r.nextInt(4)));
        }
    }
}
