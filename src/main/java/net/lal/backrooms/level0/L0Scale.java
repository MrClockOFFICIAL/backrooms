package net.lal.backrooms.level0;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.level0.L0Planner.Ctx;
import net.lal.backrooms.level0.L0Planner.Kind;
import net.lal.backrooms.level0.L0Planner.Zone;

/** Where the open space suddenly changes size [BRIEF 28 Dec: "rare and strong"]: the pillar dark, the pits, the crawl rooms, the empty hall; and the long corridor. */
final class L0Scale {
    private L0Scale() {}

    static final int PILLARS = 1, PITS = 2, LOW = 3, EMPTY = 4, CORRIDOR = 5;
    static final String[] NAME = {"", "pillar_dark", "great_pits", "crawl_rooms", "empty_hall", "long_corridor"};
    /** The long corridor: how wide with its walls, and how far apart its doorways are. */
    static final int LANE = 5, DOORS = 12;

    /** Puts one in a section, now and then, if there's open space enough. */
    static void place(Ctx c, L0Style.Section s, L0Config cfg, int force) {
        double[] odds = {0, 1.0 / cfg.pillarDark, c.L.noPits ? 0 : 1.0 / cfg.greatPits, 1.0 / cfg.crawlRooms, 1.0 / cfg.emptyHall};
        int kind = force;
        double u = c.r.nextDouble();
        for (int i = 1; i < 5 && kind == 0; i++) { if (u < odds[i]) kind = i; u -= odds[i]; }
        if (kind == 0 || kind == CORRIDOR) return;
        int most = kind == LOW ? 46 : 146, least = kind == LOW ? 30 : 74;
        for (int t = 0; t < 400; t++) {
            int top = Math.max(least, most - t / 4), w = top - c.r.nextInt(Math.max(1, (top - least) / 2)), d = top - c.r.nextInt(Math.max(1, (top - least) / 2));
            int x = 27 + c.r.nextInt(BackroomsGenerator.TILE - 53 - w), z = 27 + c.r.nextInt(BackroomsGenerator.TILE - 53 - d);
            if (!L0Plan.vacant(c, s, x, z, w, d)) continue;
            Zone n = new Zone(c.zones.size(), x, z, x + w - 1, z + d - 1);
            n.kind = Kind.OPEN;
            n.scale = kind;
            c.zones.add(n);
            return;
        }
    }

    static void fill(Ctx c, Zone z) {
        z.variant = NAME[z.scale];
        z.paper = z.fin = 0;
        switch (z.scale) {
            case PILLARS -> pillars(c, z);
            case PITS -> pits(c, z);
            case LOW -> low(c, z);
            case EMPTY -> { L0Rooms.shell(c, z, 4); L0Rooms.lights(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, false); for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) if (c.L.light[x][q] > 1) c.L.light[x][q] = 1; }
            default -> corridor(c, z);
        }
    }

    /** Giant square pillars in the dark, under a ceiling you can hardly see. */
    private static void pillars(Ctx c, Zone z) {
        int h = 8 + c.r.nextInt(3), s = 5, step = 13;
        L0Rooms.shell(c, z, h);
        L0Rooms.lights(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, false);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
            if (c.L.light[x][q] == 0) continue;
            int a = Math.floorDiv(x - z.x0 - 1, 5), b = Math.floorDiv(q - z.z0 - 1, 5);
            long d = Math.floorMod(L0Tower.hash(c.salt, a, b, 77), 100L);       // both tiles of a panel the same
            c.L.light[x][q] = d < 7 ? 1 : d < 11 ? 2 : 0;
        }
        L0Rooms.pillars(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, step, s, h);
    }

    /** The floor drops away in big rectangles, with walkways three wide between them. */
    private static void pits(Ctx c, Zone z) {
        int h = 5;
        L0Rooms.shell(c, z, h);
        L0Rooms.lights(c, z, z.x0 + 1, z.z0 + 1, z.x1 - 1, z.z1 - 1, false);
        for (int x = z.x0 + 6; x + 6 < z.x1 - 4; ) {
            int w = 5 + c.r.nextInt(5);
            for (int q = z.z0 + 6; q + 6 < z.z1 - 4; ) {
                int d = 5 + c.r.nextInt(7);
                if (c.r.nextInt(7) != 0)
                    for (int i = x; i < x + w; i++) for (int j = q; j < q + d; j++)
                        if (i < z.x1 - 4 && j < z.z1 - 4 && !L0Rooms.kept(c, z, i, j)) { c.L.pit[i][j] = !c.L.noPits; if (c.L.light[i][j] == 1 && c.r.nextInt(3) == 0) c.L.light[i][j] = 0; }
                q += d + 3;
            }
            x += w + 3;
        }
    }

    /** A run of small rooms you have to crouch through: a block and a half from the carpet to the ceiling. */
    private static void low(Ctx c, Zone z) {
        int h = 2;
        L0Rooms.shell(c, z, 3);
        List<int[]> rooms = new ArrayList<>();
        L0Rooms.cut(c, z, z.x0, z.z0, z.x1, z.z1, 6, 12, rooms, 0);
        for (int x = z.x0 + 1; x < z.x1; x++) for (int q = z.z0 + 1; q < z.z1; q++) c.L.ceil[x][q] = c.L.airTop[x][q] = h;
        for (int[] m : rooms) for (int x = m[0]; x <= m[2]; x++) for (int q = m[1]; q <= m[3]; q++) if (x == m[0] || x == m[2] || q == m[1] || q == m[3]) c.wall(x, q, h);
        java.util.Collections.shuffle(rooms, c.r);
        for (int i = 0; i < rooms.size(); i++) for (int j = i + 1; j < rooms.size(); j++) {
            int[] w = L0Rooms.shared(rooms.get(i), rooms.get(j));
            if (w == null) continue;
            int wide = 1 + c.r.nextInt(2), p = w[2] + 1 + c.r.nextInt(w[3] - w[2] - wide);
            c.doors.add(new L0Rooms.Door(w[0] == 1, w[0] == 1 ? p : w[1], w[0] == 1 ? w[1] : p, wide, h, 1, L0Rooms.Door.BARE));
        }
        for (int[] m : rooms) L0Rooms.lights(c, z, m[0] + 1, m[1] + 1, m[2] - 1, m[3] - 1, c.r.nextInt(4) == 0);
        // the ceiling, half a block down from where it ought to be; not in the first two columns, where you come in
        for (int x = z.x0 + 3; x <= z.x1 - 3; x++) for (int q = z.z0 + 3; q <= z.z1 - 3; q++)
            if (c.L.airTop[x][q] == h && c.L.light[x][q] == 0) c.L.extras.add(new int[]{x, 2, q, BackroomsGenerator.K_BLOCK, 2, L0Modules.B_LOW, 0});
    }

    /** Four hundred blocks, all of them the same. */
    private static void corridor(Ctx c, Zone z) {
        L0Rooms.shell(c, z, 4);
        boolean alongX = z.w() > z.d();
        int m = alongX ? (z.z0 + z.z1) / 2 : (z.x0 + z.x1) / 2, from = alongX ? z.x0 : z.z0, to = alongX ? z.x1 : z.z1;
        for (int p = from; p <= to; p++) if (p % 6 == 2 || p % 6 == 3) c.L.light[alongX ? p : m][alongX ? m : p] = 1;
    }
}
