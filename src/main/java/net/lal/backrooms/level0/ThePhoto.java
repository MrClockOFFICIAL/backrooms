package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsGenerator.K_BLOCK;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.level0.L0Planner.Ctx;
import net.lal.backrooms.level0.L0Planner.Zone;
import net.minecraft.core.Direction;

/**
 * The Photo: the room in the author's photograph, as near to it as blocks get, with more rooms of the same paper round it. In one section of
 * {@link L0Config#photoRarity}, worked out from the world's seed alone, so {@code /backrooms locate} knows where they are before they are built.
 *
 * <p>The photograph is taken from (0, 0), looking the way {@code v} counts; {@code u} counts to the right.
 */
public final class ThePhoto {
    private ThePhoto() {}

    public static final String NAME = "the_photo";
    /** The paper, the carpet and the ceiling (indices as in Layout), and the strip lights that run along x; one more, along z. */
    public static final int PAPER = 15, CARPET = 9, CEILING = 3, STRIP = 4;
    /** What is copied from the photograph, walls and all. */
    public static final int U0 = -12, U1 = 9, V0 = -7, V1 = 21, H = 3;
    /** How many blocks past it the same rooms go on, before they are ordinary Level 0 [DEFAULT]. */
    static final int REACH = 18;
    /** Test hook: every section that has the room for one has one. */
    public static volatile boolean force;

    /** Whether this section of Level 0 has one (if one of its zones is large enough: nearly always). */
    public static boolean here(long seed, int tx, int tz) {
        // (not where a stairwell to the Studio could come down in the middle of it; the rest are picked that much more often)
        long one = Math.max(1, Math.round(L0Config.get().photoRarity * (1.0 - net.lal.backrooms.BackroomsGenerator.STUDIO_STAIR_CHANCE)));
        return (force || Math.floorMod(L0Tower.hash(seed, tx, tz, 90210), one) == 0) && !net.lal.backrooms.studio.StudioLinks.hasLevel0Stair(seed, tx, tz);
    }

    static boolean fits(Zone z) {
        int a = U1 - U0 + 3, b = V1 - V0 + 3;
        return Math.min(z.w(), z.d()) >= a && Math.max(z.w(), z.d()) >= b;
    }

    /** Where the camera stands (section columns) and which way it looks, for a zone filled with one. */
    public record Frame(int x, int z, Direction look) {
        public int[] at(int u, int v) {
            Direction r = look.getClockWise();
            return new int[]{x + u * r.getStepX() + v * look.getStepX(), z + u * r.getStepZ() + v * look.getStepZ()};
        }
    }

    static void fill(Ctx c, Zone z) {
        Random r = c.r;
        z.variant = NAME;
        z.paper = PAPER;
        z.height = H;
        // which way round: along the longer side
        boolean alongX = z.d() < V1 - V0 + 3 || z.w() >= V1 - V0 + 3 && r.nextBoolean();
        Direction look = alongX ? r.nextBoolean() ? Direction.EAST : Direction.WEST : r.nextBoolean() ? Direction.SOUTH : Direction.NORTH;
        Frame zero = new Frame(0, 0, look);
        int[] a = zero.at(U0, V0), b = zero.at(U1, V1);
        int lx = Math.min(a[0], b[0]), hx = Math.max(a[0], b[0]), lz = Math.min(a[1], b[1]), hz = Math.max(a[1], b[1]);
        Frame f = new Frame(z.x0 + 1 - lx + r.nextInt(Math.max(1, z.w() - 1 - (hx - lx))), z.z0 + 1 - lz + r.nextInt(Math.max(1, z.d() - 1 - (hz - lz))), look);
        c.L.photo = f;
        int strip = look.getAxis() == Direction.Axis.Z ? STRIP : STRIP + 1;

        // the rooms round it
        List<int[]> rooms = new ArrayList<>();
        L0Modules.rooms(c, z.x0, z.z0, z.x1, z.z1, 7, 15, rooms, 0);
        for (int[] m : rooms) for (int x = m[0]; x <= m[2]; x++) for (int q = m[1]; q <= m[3]; q++) {
            if (!c.mine(z, x, q)) continue;
            if (x == m[0] || x == m[2] || q == m[1] || q == m[3]) c.wall(x, q, H); else c.open(x, q, H);
        }
        for (int[] m : rooms) for (int[] n : rooms) if (m != n) gap(c, z, m, n);
        for (int[] m : rooms) for (int i = m[0] + 3; i < m[2] - 1; i += 4) for (int j = m[1] + 3; j < m[3] - 1; j += 4) if (r.nextInt(3) != 0) c.light(i, j, r.nextInt(20) == 0 ? 2 : 1);
        for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) {
            if (!c.mine(z, x, q)) continue;
            // the cream reaches a few rooms past the photograph; more and more of the usual yellow, and past REACH nothing else
            int out = Math.max(Math.max(f.x() + lx - x, x - f.x() - hx), Math.max(f.z() + lz - q, q - f.z() - hz));
            int in = Math.min(Math.min(Math.min(x - z.x0, z.x1 - x), Math.min(q - z.z0, z.z1 - q)), REACH - out);
            if (in < 0) { c.L.paper[x][q] = 0; continue; }
            c.L.paper[x][q] = in < 5 && r.nextInt(5) >= in ? 0 : PAPER;
            c.L.floorMat[x][q] = CARPET;
            c.L.ceilStyle[x][q] = CEILING;
            c.L.lightStyle[x][q] = (byte) strip;
        }

        // the photograph
        for (int u = U0; u <= U1; u++) for (int v = V0; v <= V1; v++) {
            int[] p = f.at(u, v);
            if (wall(u, v)) { c.L.ceil[p[0]][p[1]] = H; c.wall(p[0], p[1], H); } else c.open(p[0], p[1], H);
            c.L.light[p[0]][p[1]] = 0;
            c.L.paper[p[0]][p[1]] = PAPER;
            c.fixed[p[0]][p[1]] = true;
        }
        for (int v = 6; v <= 15; v += 3) light(c, f, -2, v);                                              // the row of four
        for (int[] l : new int[][]{{2, 1}, {-6, 1}, {-2, -4}, {3, 19}, {5, 10}, {-10, 9}, {-10, 17}}) light(c, f, l[0], l[1]);
        Direction back = look.getOpposite(), right = look.getClockWise();
        for (int u = U0 + 1; u <= -3; u++) block(c, f, u, 3, 1, L0Modules.B_RAIL, back);                       // the rails along the walls
        for (int v = 14; v <= 15; v++) block(c, f, -6, v, 1, L0Modules.B_RAIL, right);
        block(c, f, -6, 16, 1, L0Modules.B_RAIL_CORNER, back);
        for (int u = -5; u <= -4; u++) block(c, f, u, 16, 1, L0Modules.B_RAIL, back);
        for (int u = -7; u <= U1 - 1; u++) block(c, f, u, V1 - 1, 1, L0Modules.B_RAIL, back);
        block(c, f, 0, 3, 1, L0Modules.B_OUTLET, back);
        // the ways out of it, on into the next room
        for (int[] e : new int[][]{{3, V0, 0, -1}, {4, V0, 0, -1}, {U0, -3, -1, 0}, {U0, -2, -1, 0}, {U0, 10, -1, 0}, {U0, 11, -1, 0}, {U1, 8, 1, 0}, {U1, 9, 1, 0}, {U1, 18, 1, 0}, {U1, 19, 1, 0}})
            for (int n = 1; n < 12; n++) {
                int[] p = f.at(e[0] + e[2] * n, e[1] + e[3] * n);
                if (!c.mine(z, p[0], p[1]) || p[0] <= z.x0 || p[1] <= z.z0 || p[0] >= z.x1 || p[1] >= z.z1 || c.L.airTop[p[0]][p[1]] > 0) break;
                c.open(p[0], p[1], H);
            }
    }

    /** Once every way through is settled, the cream rooms' walls become thin ones: the same plan, with the wall down the middle of its block and flush at its ends. */
    static void thin(Ctx c) {
        Frame f = c.L.photo;
        int n = net.lal.backrooms.BackroomsGenerator.SIZE;
        boolean[][] solid = new boolean[n][n];
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) solid[x][z] = c.L.airTop[x][z] == 0;
        int[] olive = f.at(-7, 14);
        for (int x = 1; x < n - 1; x++) for (int z = 1; z < n - 1; z++) {
            if (!solid[x][z] || c.L.paper[x][z] != PAPER || c.L.floorMat[x][z] != CARPET) continue;
            int m = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) if (solid[x + d.getStepX()][z + d.getStepZ()]) m |= ThinWallBlock.bit(d);
            if (m == 0) m = 10;
            if (Integer.bitCount(m) == 1) m |= m > 3 ? m >> 2 : m << 2;                                     // an end goes on to the edge of its block
            c.L.ceil[x][z] = H;
            c.L.airTop[x][z] = H;
            boolean o = x == olive[0] && z == olive[1];
            for (int y = 1; y <= H; y++)
                c.L.extras.add(new int[]{x, y, z, K_BLOCK, o ? f.look().getOpposite().ordinal() : Direction.NORTH.ordinal(), o ? L0Modules.B_OLIVE : L0Modules.B_THIN, m});
        }
    }

    /** The walls of the photograph. */
    public static boolean wall(int u, int v) {
        if (v == V0) return u != 3 && u != 4;                                                             // behind the camera
        if (u == U0) return !(v == -3 || v == -2 || v == 10 || v == 11);
        if (u == U1) return !(v == 8 || v == 9 || v == 18 || v == 19);
        if (v == V1) return true;                                                                         // the farthest one, bright past the corner
        if (v == 4) return u <= -3 || u >= 0;                                                             // the two near ones, and the way between them
        if (u == -7) return v >= 14 && v <= 17;                                                           // the one on the left, that goes away from you
        return v == 17 && u > -7 && u <= -3;                                                              // the one across
    }

    private static void light(Ctx c, Frame f, int u, int v) {
        int[] p = f.at(u, v);
        c.light(p[0], p[1], 1);
    }

    private static void block(Ctx c, Frame f, int u, int v, int y, int which, Direction face) {
        int[] p = f.at(u, v);
        c.L.extras.add(new int[]{p[0], y, p[1], K_BLOCK, face.ordinal(), which, 0});
    }

    /** Two rooms side by side open onto each other up to the ceiling, with no frame: like the wall in the photograph. */
    private static void gap(Ctx c, Zone z, int[] a, int[] b) {
        boolean alongZ = a[2] == b[0] && a[1] < b[3] && b[1] < a[3], alongX = a[3] == b[1] && a[0] < b[2] && b[0] < a[2];
        if (!alongZ && !alongX) return;
        int from = alongZ ? Math.max(a[1], b[1]) + 1 : Math.max(a[0], b[0]) + 1, to = alongZ ? Math.min(a[3], b[3]) - 1 : Math.min(a[2], b[2]) - 1;
        if (to - from < 1) return;
        int w = Math.min(to - from + 1, 2 + c.r.nextInt(3)), p = from + c.r.nextInt(to - from + 2 - w);
        for (int i = p; i < p + w; i++) {
            int x = alongZ ? a[2] : i, q = alongZ ? i : a[3];
            if (c.mine(z, x, q)) c.open(x, q, H);
        }
    }
}
