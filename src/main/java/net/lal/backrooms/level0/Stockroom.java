package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsGenerator.K_BOX;
import static net.lal.backrooms.BackroomsGenerator.K_SUPPLY;

import java.util.Random;

import net.lal.backrooms.level0.L0Planner.Ctx;
import net.lal.backrooms.level0.L0Planner.Zone;
import net.minecraft.core.Direction;

/**
 * Level 0's supply shelves in its small stockrooms, and the real stockroom [ANSWER 28 Dec: "Both. The stockroom aisles later will be super rare"]: a dim room of
 * its own in the corner of a hall, with rows of shelving three blocks high to walk between, pallets, burst boxes and a stepladder.
 * It rolls its own dice, so nothing else in a section is dealt differently for it.
 */
public final class Stockroom {
    private Stockroom() {}

    public static final String NAME = "stockroom";
    /** One stockroom zone in this many is the real thing, where there's room for it [DEFAULT, from "super rare"]. */
    public static final int ODDS = 20;
    /** One shelf in this many has food on it [ANSWER 28 Dec: "Half full"]. */
    public static final int STOCKED = 2;
    /** Test hook: every zone big enough is one. */
    public static boolean force;

    static Random dice(Ctx c, int a, int b) { return new Random(L0Tower.hash(c.salt, a, b, 0x5e1f)); }

    static boolean fits(Zone z) { return z.w() >= 26 && z.d() >= 20; }

    static boolean here(Ctx c, Zone z) { return c.L.v3 && fits(z) && (force || dice(c, z.x0, z.z0).nextInt(ODDS) == 0); }

    /** Shelving one column wide, {@code high} blocks of it. */
    static void shelf(Ctx c, int x, int q, Direction f, int high, boolean food) {
        if (!c.in(x, q)) return;
        for (int dy = 1; dy <= high; dy++) {
            Random r = dice(c, x * 8 + dy, q);
            c.L.extras.add(new int[]{x, dy, q, K_SUPPLY, f.ordinal(), r.nextInt(), food && r.nextInt(STOCKED) == 0 ? 1 : 0});
        }
    }

    private static void thing(Ctx c, Random r, int x, int q, int what) { if (c.in(x, q)) c.L.extras.add(new int[]{x, 1, q, K_SUPPLY, Direction.from2DDataValue(r.nextInt(4)).ordinal(), r.nextInt(), what}); }

    static void aisles(Ctx c, Zone z) {
        L0Modules.open(c, z);
        z.variant = NAME;
        Random r = dice(c, z.x0, z.z0); r.nextInt();
        int w = Math.min(z.w() - 5, 19 + r.nextInt(9)), d = Math.min(z.d() - 5, 14 + r.nextInt(7)), h = Math.max(4, Math.min(6, z.height));
        boolean west = r.nextBoolean(), north = r.nextBoolean();
        int x0 = west ? z.x0 + 2 : z.x1 - w - 2, z0 = north ? z.z0 + 2 : z.z1 - d - 2, x1 = x0 + w, z1 = z0 + d;
        for (int x = x0; x <= x1; x++) for (int q = z0; q <= z1; q++) {
            if (!c.mine(z, x, q)) continue;
            c.L.light[x][q] = 0;
            if (x == x0 || x == x1 || q == z0 || q == z1) { c.wall(x, q, h); continue; }
            c.open(x, q, h);
            c.L.floorMat[x][q] = 1;
        }
        c.L.extras.removeIf(e -> e[0] >= x0 && e[0] <= x1 && e[2] >= z0 && e[2] <= z1);                               // whatever the hall had put here
        int gap = x0 + 3 + (w - 6) / 2 - 1 + r.nextInt(3);                                                       // the way through the middle of the rows
        boolean[][] busy = new boolean[x1 + 1][z1 + 1];
        for (int q = z0 + 3; q <= z1 - 3; q += 3) for (int x = x0 + 3; x <= x1 - 3; x++) {
            if (x == gap || x == gap + 1 || !c.mine(z, x, q) || dice(c, x / 3 + 4000, q).nextInt(11) == 0) continue;                  // and here and there a bay that has gone
            shelf(c, x, q, Direction.SOUTH, 3, true);
            busy[x][q] = true;
        }
        for (int q = z0 + 2; q <= z1 - 1; q += 3) for (int x = x0 + 3 + r.nextInt(3); x < x1 - 1; x += 5) if (c.mine(z, x, q)) {          // a row of lamps down each aisle, most of them gone
            int k = r.nextInt(10);
            c.light(x, q, k < 3 ? 1 : k < 5 ? 2 : k < 6 ? 3 : 0);
        }
        boolean far = north;                                                                                      // pallets along the wall that has the hall's far side behind it
        int side = far ? z0 + 1 : z1 - 1;
        for (int k = 5 + r.nextInt(4), t = 0; k > 0 && t < 40; t++) {
            int x = x0 + 1 + r.nextInt(w - 1);
            if (busy[x][side] || !c.mine(z, x, side)) continue;
            busy[x][side] = true; k--;
            if (r.nextInt(5) < 3) { c.extra(x, 1, side, K_BOX, (far ? Direction.SOUTH : Direction.NORTH).ordinal()); c.L.supplyBoxes++; } else thing(c, r, x, side, r.nextInt(3) == 0 ? 2 : 3);
        }
        for (int k = 0, t = 0; k < 4 && t < 80; t++) {                                                            // the stepladder, and what has come down
            int x = x0 + 3 + r.nextInt(w - 5), q = z0 + 2 + r.nextInt(d - 3);
            if (busy[x][q] || x == gap || x == gap + 1 || !c.mine(z, x, q) || !(busy[x][q - 1] || q < z1 && busy[x][q + 1])) continue;
            busy[x][q] = true;
            thing(c, r, x, q, k++ == 0 ? 5 : 4);
        }
        int door = west ? x1 : x0, wall = north ? z1 : z0, dq = z0 + 1 + r.nextInt(2), dx = gap;                    // one door at the end of an aisle, one in the long side at the way through
        for (int k = 0; k < 2; k++) { if (c.mine(z, door, dq + k)) c.door(door, dq + k, 3); if (c.mine(z, dx + k, wall)) c.door(dx + k, wall, 3); }
    }
}
