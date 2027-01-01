package net.lal.backrooms.dreamworld;

import static net.lal.backrooms.dreamworld.DreamCanvas.facing;
import static net.lal.backrooms.dreamworld.DreamCanvas.slab;
import static net.lal.backrooms.dreamworld.DreamCanvas.stairs;
import static net.lal.backrooms.dreamworld.DreamLayout.GROUND;
import static net.lal.backrooms.dreamworld.DreamLayout.unit;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The curved white villa among the turbines, drawn after the photos: two storeys of pale blue glass under fluted white parapets, a stream of
 * blue across its white floor, clover-shaped skylights, sea-green sofas round a lime rug under hanging vines, flower shelves, a planted
 * glass box, beds by the windows, and a side room with a door. (a, b) is the way from its middle; the front looks towards +b.
 */
final class DreamVilla {
    private DreamVilla() {}

    /** The slit, in the cupboard behind the side room's door. */
    static final int SLIT_A = 38, SLIT_B = -6;

    private static final double[][] LOW = {{-31, 4, 12.4}, {-15, 0, 14.4}, {4, 3, 15.4}, {22, -1, 14.4}, {38, 2, 14.4}};
    private static final double[][] HIGH = {{8, -4, 11.4}, {24, -5, 12.4}};
    private static final int F1 = GROUND, C1 = GROUND + 6, C2 = GROUND + 11;

    /** How far inside the curved outline a column is (below nothing: outside), and the way round it for the flutes. */
    private static double in(double[][] discs, int a, int b) {
        double best = -99;
        for (double[] d : discs) best = Math.max(best, d[2] - Math.hypot(a - d[0], b - d[1]));
        return best;
    }

    private static double flute(double[][] discs, int a, int b) {
        double best = -99, turn = 0;
        for (double[] d : discs) {
            double e = d[2] - Math.hypot(a - d[0], b - d[1]);
            if (e > best) {
                best = e;
                turn = Math.atan2(b - d[1], a - d[0]) * d[2];
            }
        }
        return Math.sin(turn * 1.55);
    }

    private static int stream(int a) {
        return (int) Math.round(2 + 5 * Math.sin(Math.floorDiv(a, 2) * 2 / 7.5));
    }

    private static boolean clover(int a, int b, int ca, int cb) {
        for (int[] d : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) if (Math.hypot(a - ca - d[0], b - cb - d[1]) < 1.6) return true;
        return a == ca && b == cb;
    }

    static void draw(DreamCanvas c, int cx, int cz) {
        if (!c.touches(cx - 50, cz - 24, cx + 58, cz + 46)) return;
        for (int x = Math.max(c.minX, cx - 50); x <= Math.min(c.maxX, cx + 58); x++)
            for (int z = Math.max(c.minZ, cz - 24); z <= Math.min(c.maxZ, cz + 46); z++) column(c, x, z, x - cx, z - cz);
        inside(c, cx, cz);
        upstairs(c, cx, cz);
        terrace(c, cx, cz);
    }

    private static void column(DreamCanvas c, int x, int z, int a, int b) {
        double e = in(LOW, a, b), h = in(HIGH, a, b);
        if (e > -4.5) for (int y = F1 + 1; y <= C2 + 4; y++) c.air(x, y, z);
        if (e <= -4.5) return;
        c.put(x, F1, z, e > -1 ? DreamBlocks.PLASTER : DreamBlocks.GRASS);
        if (e >= 0 && e < 1.1) {                                                               // the glass, and a white mullion now and then
            boolean post = Math.floorMod(a * 3 + b * 5, 23) == 0;
            for (int y = F1 + 1; y < C1; y++) c.put(x, y, z, post ? DreamBlocks.PLASTER : DreamBlocks.GLASS);
        } else if (e >= 1.1) {
            int s = stream(a);
            if (a > -23 && a < 32 && b >= s - 2 && b <= s + 2) c.put(x, F1, z, unit(Math.floorDiv(a, 5), Math.floorDiv(b, 4), 7) < 0.12 ? DreamBlocks.TRIM_BLUE : DreamBlocks.PATH_BLUE);
        }
        double f = flute(LOW, a, b);
        if (e >= -2.2 + 0.6 * f) c.put(x, C1, z, DreamBlocks.PLASTER);
        if (e >= -2.6 + 0.9 * f && e < -0.6 + 0.9 * f) {                                          // the wavy parapet
            c.put(x, C1, z, DreamBlocks.PLASTER);
            c.put(x, C1 + 1, z, DreamBlocks.PLASTER);
            if (f > -0.2) c.put(x, C1 + 2, z, slab(DreamBlocks.WHITE_SLAB, false));
        }
        if (h >= 0) {
            boolean wall = h < 1.1;
            c.put(x, C1, z, DreamBlocks.PLASTER);
            for (int y = C1 + 1; y < C2; y++) c.put(x, y, z, wall ? DreamBlocks.GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState());
        } else if (e > 1 && (clover(a, b, -13, -6) || clover(a, b, -13, 7) || clover(a, b, 33, 9) || clover(a, b, 5, 12))) c.put(x, C1, z, DreamBlocks.GLASS);
        f = flute(HIGH, a, b);
        if (h >= -2.2 + 0.6 * f) c.put(x, C2, z, h > 1 && (clover(a, b, 8, -4) || clover(a, b, 26, -6)) ? DreamBlocks.GLASS : DreamBlocks.PLASTER);
        if (h >= -2.6 + 0.9 * f && h < -0.6 + 0.9 * f) {
            c.put(x, C2, z, DreamBlocks.PLASTER);
            c.put(x, C2 + 1, z, DreamBlocks.PLASTER);
            if (f > -0.2) c.put(x, C2 + 2, z, slab(DreamBlocks.WHITE_SLAB, false));
        }
    }

    private static void lights(DreamCanvas c, int x, int y, int z, int n, Block b) {
        c.box(x, y, z, x + n - 1, y, z, b);
    }

    private static final Block[] POTS = {DreamBlocks.POT_WHITE, DreamBlocks.POT_BLUE, DreamBlocks.POT_FERN, DreamBlocks.POT_ORANGE, DreamBlocks.POT_VIOLET};

    private static void inside(DreamCanvas c, int cx, int cz) {
        int y = F1 + 1, top = C1 - 1;
        for (int[] p : new int[][]{{-22, -7}, {-22, 8}, {-5, -9}, {-4, 10}, {12, -9}, {12, 11}, {27, -9}, {27, 8}}) c.box(cx + p[0], y, cz + p[1], cx + p[0] + 1, top, cz + p[1] + 1, DreamBlocks.PLASTER);
        // ---- the lounge: a square of sofas round a lime rug, a column of leaves at each corner
        int lx = cx - 32, lz = cz + 4;
        c.box(lx - 2, y, lz - 2, lx + 2, y, lz + 2, DreamBlocks.RUG);
        for (int d = -3; d <= 3; d++) {
            boolean corner = Math.abs(d) == 3;
            c.put(lx + d, y, lz - 3, corner ? DreamBlocks.SOFA.defaultBlockState() : stairs(DreamBlocks.SOFA_STAIRS, Direction.NORTH, false));
            c.put(lx + d, y, lz + 3, corner ? DreamBlocks.SOFA.defaultBlockState() : stairs(DreamBlocks.SOFA_STAIRS, Direction.SOUTH, false));
            c.put(lx - 3, y, lz + d, corner ? DreamBlocks.SOFA.defaultBlockState() : stairs(DreamBlocks.SOFA_STAIRS, Direction.WEST, false));
            if (corner) c.put(lx + 3, y, lz + d, DreamBlocks.SOFA);                              // open on the side you come from
        }
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) c.box(lx + s * 3, y + 1, lz + t * 3, lx + s * 3, top, lz + t * 3, DreamBlocks.TRAILER);
        lights(c, lx - 1, C1, lz, 3, DreamBlocks.GLOW_GREEN);
        lights(c, lx - 1, C1, lz - 6, 2, DreamBlocks.GLOW_GREEN);
        // ---- the shelf wall: flowers, a yellow cabinet, a light over them
        int sz = cz - 11;
        c.box(cx - 20, y, sz, cx - 9, top, sz, DreamBlocks.PLASTER);
        c.box(cx - 19, y, sz + 1, cx - 13, y, sz + 1, DreamBlocks.PLASTER);
        c.air(cx - 16, y, sz + 1);
        c.box(cx - 19, y + 2, sz + 1, cx - 13, y + 2, sz + 1, slab(DreamBlocks.WHITE_SLAB, true));
        for (int k = 0; k < 7; k += 2) {
            c.put(cx - 19 + k, y + 1, sz + 1, POTS[k / 2]);
            c.put(cx - 19 + k, y + 3, sz + 1, POTS[(k / 2 + 2) % 5]);
        }
        c.box(cx - 12, y, sz + 1, cx - 11, y, sz + 1, DreamBlocks.BAMBOO);
        c.put(cx - 11, y + 1, sz + 1, DreamBlocks.POT_ORANGE);
        c.box(cx - 10, y, sz + 1, cx - 9, y + 1, sz + 1, DreamBlocks.LEAVES);
        c.put(cx - 9, y + 2, sz + 1, slab(DreamBlocks.WHITE_SLAB, true));
        c.put(cx - 9, y + 3, sz + 1, DreamBlocks.POT_VIOLET);
        lights(c, cx - 17, C1, sz + 3, 3, DreamBlocks.GLOW_GREEN);
        // ---- the planted glass box
        c.box(cx + 1, y, cz - 11, cx + 9, top, cz - 6, DreamBlocks.GLASS);
        c.box(cx + 1, y, cz - 11, cx + 9, y, cz - 6, DreamBlocks.PLASTER);
        c.clear(cx + 2, y + 1, cz - 10, cx + 8, top, cz - 7);
        c.box(cx + 2, y, cz - 10, cx + 8, y, cz - 7, DreamBlocks.GRASS);
        for (int i = 2; i <= 8; i++)
            for (int j = -10; j <= -7; j++) {
                double u = unit(i, j, 11);
                Block b = u < 0.45 ? DreamBlocks.TALL_GRASS : u < 0.62 ? DreamBlocks.CORNFLOWER : u < 0.7 ? DreamBlocks.LEAVES : u < 0.8 ? DreamBlocks.TRAILER : null;
                if (b != null) c.put(cx + i, y + 1, cz + j, b);
                if (b == DreamBlocks.TRAILER) c.box(cx + i, y + 2, cz + j, cx + i, top, cz + j, b);
            }
        lights(c, cx + 4, C1, cz - 8, 3, DreamBlocks.GLOW_GREEN);
        // ---- beds along the front windows, with lime covers, and a low lime table of glass
        for (int[] p : new int[][]{{-14, 10}, {20, 9}}) {
            c.box(cx + p[0] - 2, y, cz + p[1], cx + p[0] + 3, y, cz + p[1] + 1, DreamBlocks.PLASTER);
            c.box(cx + p[0] - 1, y + 1, cz + p[1], cx + p[0] + 2, y + 1, cz + p[1] + 1, DreamBlocks.RUG);
        }
        c.box(cx - 8, y, cz - 6, cx - 5, y, cz - 4, DreamBlocks.GLASS_GREEN);
        c.box(cx - 8, y + 1, cz - 6, cx - 5, y + 1, cz - 4, DreamBlocks.RUG);
        for (int k = 0; k < 4; k++) c.put(cx - 8 + k, y, cz - 8, stairs(DreamBlocks.SOFA_STAIRS, Direction.NORTH, false));
        // ---- dark leafy screens
        c.box(cx + 16, y, cz - 11, cx + 17, y + 3, cz - 11, DreamBlocks.LEAVES);
        c.box(cx - 24, y, cz - 7, cx - 24, y + 3, cz - 5, DreamBlocks.LEAVES);
        lights(c, cx + 18, C1, cz + 4, 2, DreamBlocks.LAMP);
        lights(c, cx - 1, C1, cz + 8, 2, DreamBlocks.LAMP);
        // ---- the side room: a door, a button, a fern on a block, three lights in a row
        int wx = cx + 32;
        for (int b = -13; b <= 15; b++) if (in(LOW, 32, b) > 0) c.box(wx, y, cz + b, wx, top, cz + b, DreamBlocks.PLASTER);
        c.clear(wx, y, cz + 5, wx, y + 2, cz + 7);
        int bz = cz - 5;
        for (int a = 33; a <= 52; a++) if (in(LOW, a, -5) > 0) c.box(cx + a, y, bz, cx + a, top, bz, DreamBlocks.PLASTER);
        c.door(cx + SLIT_A, y, bz, DreamBlocks.DOOR_WHITE, Direction.NORTH);
        c.put(cx + SLIT_A + 1, y + 1, bz + 1, facing(DreamBlocks.BUTTON, Direction.SOUTH));
        c.put(cx + 35, y, bz + 1, DreamBlocks.PLASTER);
        c.put(cx + 35, y + 1, bz + 1, DreamBlocks.POT_FERN);
        lights(c, cx + 36, C1, cz + 1, 3, DreamBlocks.GLOW_GREEN);
        c.box(cx + 41, y, cz - 4, cx + 41, top, cz + 7, DreamBlocks.PLASTER);                       // its other wall, with a long low slot of glass in it
        c.box(cx + 41, y + 1, cz - 1, cx + 41, y + 1, cz + 5, DreamBlocks.PANE);
        for (int b = -3; b <= 10; b++) for (int a = 44; a <= 53; a++) if (in(LOW, a, b) >= 0 && in(LOW, a, b) < 1.1) {     // its wide low window
            c.put(cx + a, y, cz + b, DreamBlocks.PLASTER);
            c.box(cx + a, y + 3, cz + b, cx + a, top, cz + b, DreamBlocks.PLASTER);
        }
        c.box(cx + 33, y, cz + SLIT_B - 6, cx + 43, top, cz + SLIT_B, DreamBlocks.PLASTER);
        DreamOutdoors.slit(c, 12, cx, cz, cx + SLIT_A, y, cz + SLIT_B, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
        // ---- the front door: a gap in the glass
        for (int a = 3; a <= 5; a++) for (int b = 15; b <= 20; b++) {
            double e = in(LOW, a, b);
            if (e >= 0 && e < 1.1) c.clear(cx + a, y, cz + b, cx + a, y + 2, cz + b);
        }
        // ---- the stairs up
        for (int k = 0; k < 6; k++) {
            c.clear(cx + 15 + k, y + k, cz - 1, cx + 15 + k, C1 + 3, cz);
            c.box(cx + 15 + k, y, cz - 1, cx + 15 + k, y + k, cz, DreamBlocks.PLASTER);
            c.box(cx + 15 + k, y + k, cz - 1, cx + 15 + k, y + k, cz, stairs(DreamBlocks.WHITE_STAIRS, Direction.EAST, false));
        }
    }

    private static void upstairs(DreamCanvas c, int cx, int cz) {
        int y = C1 + 1;
        for (int k = 14; k <= 20; k++) {
            c.put(cx + k, y, cz - 2, DreamBlocks.RAILING);
            if (k < 20) c.put(cx + k, y, cz + 1, DreamBlocks.RAILING);
        }
        c.box(cx + 24, y, cz - 10, cx + 29, y, cz - 9, DreamBlocks.PLASTER);
        c.box(cx + 25, y + 1, cz - 10, cx + 28, y + 1, cz - 9, DreamBlocks.RUG);
        c.box(cx + 4, y, cz - 5, cx + 8, y, cz - 2, DreamBlocks.RUG);
        for (int d = 4; d <= 8; d++) c.put(cx + d, y, cz - 6, stairs(DreamBlocks.SOFA_STAIRS, Direction.NORTH, false));
        c.put(cx + 9, y, cz - 6, DreamBlocks.SOFA);
        c.box(cx + 9, y + 1, cz - 6, cx + 9, C2 - 1, cz - 6, DreamBlocks.TRAILER);
        c.box(cx + 30, y, cz - 2, cx + 30, y, cz, DreamBlocks.PLASTER);
        for (int d = 0; d < 3; d++) c.put(cx + 30, y + 1, cz - 2 + d, POTS[d * 2 % 5]);
        lights(c, cx + 13, C2, cz - 8, 3, DreamBlocks.GLOW_GREEN);
        lights(c, cx + 25, C2, cz, 2, DreamBlocks.LAMP);
    }

    private static void terrace(DreamCanvas c, int cx, int cz) {
        int y = F1;
        for (int x = Math.max(c.minX, cx - 14); x <= Math.min(c.maxX, cx + 34); x++)
            for (int z = Math.max(c.minZ, cz + 10); z <= Math.min(c.maxZ, cz + 32); z++) {
                if (in(LOW, x - cx, z - cz) >= 0) continue;
                double r = Math.hypot((x - cx - 10) / 24.0, (z - cz - 16) / 16.0);
                if (r > 1) continue;
                c.put(x, y, z, DreamBlocks.FLOOR_GRAY);
                BlockState s = c.get(x, y + 1, z);
                if (s.getBlock() instanceof DreamPlant) c.air(x, y + 1, z);
                double p = Math.hypot((x - cx - 18) / 8.0, (z - cz - 23) / 4.0);
                if (p <= 1) {
                    c.put(x, y, z, Blocks.WATER);
                    c.put(x, y - 1, z, Blocks.WATER);
                    c.put(x, y - 2, z, DreamBlocks.PATH_BLUE);
                } else if (p < 1.5) {
                    c.box(x, y - 2, z, x, y - 1, z, DreamBlocks.PLASTER);
                    c.put(x, y, z, DreamBlocks.PLASTER);
                }
            }
        for (int[] p : new int[][]{{-7, 23}, {-1, 29}, {29, 21}}) {                                 // parasols and benches
            int x = cx + p[0], z = cz + p[1];
            c.box(x, y + 1, z, x, y + 3, z, DreamBlocks.POLE);
            c.box(x - 2, y + 4, z - 2, x + 2, y + 4, z + 2, slab(DreamBlocks.BAMBOO_SLAB, false));
            c.box(x - 1, y + 4, z - 1, x + 1, y + 4, z + 1, DreamBlocks.GLASS_GREEN);
            for (int s : new int[]{-1, 1}) c.box(x + s * 2, y + 1, z - 1, x + s * 2, y + 1, z + 1, slab(DreamBlocks.BAMBOO_SLAB, false));
        }
    }
}
