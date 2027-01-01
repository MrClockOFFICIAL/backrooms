package net.lal.backrooms.dreamworld;

import static net.lal.backrooms.dreamworld.DreamLayout.GROUND;
import static net.lal.backrooms.dreamworld.DreamLayout.HALF;
import static net.lal.backrooms.dreamworld.DreamLayout.REGION;
import static net.lal.backrooms.dreamworld.DreamLayout.noise;
import static net.lal.backrooms.dreamworld.DreamLayout.unit;

import net.lal.backrooms.dreamworld.DreamLayout.Region;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The three rarer places of the open country [ANSWERS 27 Dec]: the Beach of Doors, the Sunken Meadow and the Balloon Fields. (a, b) is the way from a region's middle. */
public final class DreamWilds {
    private DreamWilds() {}

    // ------------------------------------------------------------------ the ground

    /** The Balloon Fields' round hills: how far they lift the ground (whole blocks only come later, so a balloon can follow them smoothly). */
    static double hills(double x, double z) {
        double h = 0;
        int s = 78;
        for (int i = (int) Math.floor(x / s) - 1; i <= Math.floor(x / s) + 1; i++)
            for (int j = (int) Math.floor(z / s) - 1; j <= Math.floor(z / s) + 1; j++) {
                double cx = (i + 0.2 + 0.6 * unit(i, j, 401)) * s, cz = (j + 0.2 + 0.6 * unit(i, j, 402)) * s, r = 36 + 16 * unit(i, j, 403), d = Math.hypot(x - cx, z - cz) / r;
                if (d < 1) h = Math.max(h, (6 + 9 * unit(i, j, 404)) * (1 + Math.cos(Math.PI * d)) / 2);
            }
        return h;
    }

    /** How deep the Beach's sea is there: 0 is sand. It lies along the south, and never quite reaches the next place. */
    static int sea(Region r, int a, int b) {
        double out = Math.min(b - 34 - 14 * Math.sin(a * 0.018 + r.i()) - 5 * Math.sin(a * 0.061), r.in() - 9);
        return out <= 0 ? 0 : out < 30 ? 1 : 2;
    }

    /** Is the Sunken Meadow under water there? A few low places stay dry. */
    static boolean flooded(Region r, int x, int z) {
        return r.in() > 14 + 8 * noise(x, z, 9, 411) && noise(x, z, 27, 412) < (Math.hypot(x - r.cx(), z - r.cz()) < 55 ? 2 : 0.8) && Math.hypot(x - r.cx(), z - r.cz()) > 2.6;
    }

    /** What lies on top of the ground: sand, water, plants. */
    static void top(DreamCanvas c, Region r, int x, int z, int g, double u, double v, double edge) {
        switch (r.area()) {
            case DreamLayout.BEACH -> {
                if (v <= edge * 1.6) for (int y = g - 2; y <= g; y++) c.put(x, y, z, DreamBlocks.SAND);
                for (int y = g + 1; y <= GROUND; y++) c.put(x, y, z, Blocks.WATER);
            }
            case DreamLayout.MEADOW -> {
                double n = noise(x, z, 12, 413), m = noise(x, z, 17, 414);
                if (g < GROUND) {
                    Block p = u < 0.12 + 0.2 * n ? DreamBlocks.SUNK_GRASS : u < 0.22 + 0.34 * n ? m > 0.5 ? DreamBlocks.SUNK_YELLOW : DreamBlocks.SUNK_PINK : DreamBlocks.SHALLOWS;
                    c.put(x, GROUND, z, p);
                } else if (v < edge && u < 0.75) c.put(x, g + 1, z, u < 0.4 ? DreamBlocks.TALL_GRASS : u < 0.66 ? DreamBlocks.SHORT_GRASS : m > 0.5 ? DreamBlocks.WILDFLOWER : DreamBlocks.DREAMBLOOM);
            }
            default -> {
                if (v > edge) return;
                double n = noise(x, z, 14, 415);
                if (u < 0.10 + 0.22 * n) c.put(x, g + 1, z, DreamBlocks.SHORT_GRASS);
                else if (u > 0.992 - 0.03 * n) c.put(x, g + 1, z, v < 0.4 * edge ? DreamBlocks.WILDFLOWER : DreamBlocks.CORNFLOWER);
            }
        }
    }

    // ------------------------------------------------------------------ the Beach of Doors

    public static final int DOORS = 16;
    private static final Block[] PAINT = {DreamBlocks.DOOR_BLUE, DreamBlocks.DOOR_RED, DreamBlocks.DOOR_YELLOW, DreamBlocks.DOOR_GREEN, DreamBlocks.DOOR_PINK, DreamBlocks.DOOR_WHITE};

    /** The {@code k}th front door in region (i, j): {x, z, paint, where it goes or -1}, or null. The first three always stand near the middle. */
    public static int[] door(int i, int j, int k) {
        long q = i * 40L + k;
        int a = k == 0 ? 4 : k == 1 ? -21 : k == 2 ? 23 : (int) (unit(q, j, 421) * 460) - 230, b = k == 0 ? -10 : k == 1 ? 2 : k == 2 ? 6 : (int) (unit(q, j, 422) * 190) - 170;
        if (k > 2 && Math.hypot(a, b + 10) < 34) return null;
        int x = i * REGION + a, z = j * REGION + b;
        for (int d = -2; d <= 3; d++) {
            Region r = DreamLayout.region(x, z + d);
            if (r.i() != i || r.j() != j || r.in() < 24 || sea(r, a, b + d) > 0) return null;
        }
        boolean goes = k == 0 || k == 2 || k > 2 && unit(q, j, 423) < 0.4;
        int to = !goes ? -1 : k == 0 ? DreamLayout.SKYHALL : DreamLayout.somewhere(unit(q, j, 424), unit(q, j, 425), DreamLayout.BEACH);
        return new int[]{x, z, k < 3 ? k : (int) (unit(q, j, 426) * PAINT.length), to};
    }

    static void beach(DreamCanvas c, int cx, int cz) {
        int y = GROUND + 1;
        for (int k = 0; k < DOORS; k++) {
            int[] d = door(cx / REGION, cz / REGION, k);
            if (d == null || !c.touches(d[0] - 1, d[1], d[0] + 1, d[1] + 1)) continue;
            for (int s : new int[]{-1, 1}) c.box(d[0] + s, y, d[1], d[0] + s, y + 1, d[1], DreamCanvas.facing(DreamBlocks.DOOR_POST, s < 0 ? Direction.WEST : Direction.EAST));
            c.put(d[0], y + 2, d[1], DreamBlocks.DOOR_LINTEL);
            c.door(d[0], y, d[1], PAINT[d[2]], Direction.SOUTH);
            if (d[3] >= 0) c.box(d[0], y, d[1] + 1, d[0], y + 1, d[1] + 1, DreamBlocks.DOORLIGHT);
        }
    }

    /** Where somebody standing there has just gone: through a door that leads somewhere, or -1. */
    static int through(double x, double y, double z) {
        if (DreamLayout.pocket(x) || y < GROUND + 0.5 || y > GROUND + 2.5) return -1;
        Region r = DreamLayout.region((int) Math.floor(x), (int) Math.floor(z));
        if (r.area() != DreamLayout.BEACH) return -1;
        for (int k = 0; k < DOORS; k++) {
            int[] d = door(r.i(), r.j(), k);
            if (d != null && d[3] >= 0 && Math.abs(x - d[0] - 0.5) < 0.55 && z > d[1] + 0.55 && z < d[1] + 1.95) return d[3];
        }
        return -1;
    }

    // ------------------------------------------------------------------ the Sunken Meadow

    static final int SLIT_A = 34, SLIT_B = -26;

    static void meadow(DreamCanvas c, int cx, int cz) {
        int s = 104, m = HALF / s + 1;
        for (int i = -m; i <= m; i++)
            for (int j = -m; j <= m; j++) {
                long gi = cx / REGION * 16L + i, gj = cz / REGION * 16L + j;
                boolean first = i == 0 && j == 0;                                             // (one always stands beside where you arrive)
                if (!first && unit(gi, gj, 431) > 0.42) continue;
                int x = cx + (first ? 27 : i * s + (int) ((unit(gi, gj, 432) - 0.5) * 60)), z = cz + (first ? 20 : j * s + (int) ((unit(gi, gj, 433) - 0.5) * 60));
                Region r = DreamLayout.region(x, z);
                if (r.cx() != cx || r.cz() != cz || r.in() < 34 || !first && Math.hypot(x - cx, z - cz) < 60) continue;
                if (!c.touches(x - 12, z - 12, x + 12, z + 12)) continue;
                DreamOutdoors.house(c, new int[]{x, z, GROUND, first ? 2 : (int) (unit(gi, gj, 434) * 4), unit(gi, gj, 435) < 0.5 ? 1 : 0, 0});
            }
        int x = cx + SLIT_A, z = cz + SLIT_B, y = GROUND + 1;
        if (!c.touches(x - 4, z - 3, x + 4, z + 8)) return;
        c.box(x - 3, y - 2, z, x + 3, y + 4, z, DreamBlocks.PLASTER);
        c.box(x - 1, y - 1, z - 2, x + 1, y - 1, z - 1, DreamBlocks.PLASTER);                                // (a step out of the water)
        c.box(x - 2, y - 2, z + 1, x + 2, y - 2, z + 6, DreamBlocks.PLASTER);
        DreamOutdoors.slit(c, 13, cx, cz, x, y, z, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
    }

    // ------------------------------------------------------------------ the Balloon Fields

    /** The envelope's radius, a layer at a time from its mouth up. */
    private static final double[] ROUND = {1.6, 2.4, 3.3, 4.2, 4.9, 5.4, 5.7, 5.7, 5.5, 5.1, 4.4, 3.4, 2.0};
    /** The envelope's mouth is this far above the basket's floor. */
    static final int MOUTH = 5;
    static final int LAYERS = ROUND.length;
    /** How many ways of painting one there are. */
    static final int KINDS = 4;

    private static boolean inside(int x, int y, int z) {
        return y >= 0 && y < LAYERS && Math.hypot(x, z) <= ROUND[y];
    }

    /** The cloth of a balloon painted the {@code kind}th way, at (x, z) from its middle and y layers up: 0 red, 1 yellow, 2 blue, 3 white, -1 for none. */
    static int cloth(int kind, int x, int y, int z) {
        if (!inside(x, y, z) || y == 0 && Math.hypot(x, z) < 1) return -1;
        if (y > 0 && inside(x + 1, y, z) && inside(x - 1, y, z) && inside(x, y, z + 1) && inside(x, y, z - 1) && inside(x, y + 1, z) && inside(x, y - 1, z)) return -1;
        boolean gore = (Math.floorMod((int) Math.floor((Math.atan2(z, x) / Math.PI * 4) + 0.5), 8) & 1) == 0;
        return switch (kind) {
            case 0 -> gore ? 0 : 3;
            case 1 -> y / 2 % 2 == 0 ? 1 : 2;
            case 2 -> y == 6 || y == 7 ? 1 : gore ? 2 : 3;
            default -> y < 3 || y > 10 ? 0 : gore ? 1 : 0;
        };
    }

    private static final Block[] CLOTH = {DreamBlocks.BALLOON_RED, DreamBlocks.BALLOON_YELLOW, DreamBlocks.BALLOON_BLUE, DreamBlocks.BALLOON_WHITE};

    /** A balloon tied down, its basket's floor at y. */
    private static void balloon(DreamCanvas c, int x, int y, int z, int kind) {
        c.box(x - 1, y, z - 1, x + 1, y, z + 1, DreamBlocks.WICKER);
        c.walls(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, DreamBlocks.WICKER);
        c.air(x, y + 1, z);
        for (int s : new int[]{-1, 1}) for (int t : new int[]{-1, 1}) {
            c.box(x + s, y + 2, z + t, x + s, y + MOUTH - 1, z + t, DreamBlocks.ROPE);
            int g = DreamLayout.ground(x + s * 3, z + t * 3);
            c.put(x + s * 3, g + 1, z + t * 3, DreamBlocks.WOOD_FENCE);                          // pegs
        }
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) for (int l = 0; l < LAYERS; l++) {
            int q = cloth(kind, dx, l, dz);
            if (q >= 0) c.put(x + dx, y + MOUTH + l, z + dz, CLOTH[q]);
        }
    }

    private static int highest(int x, int z) {
        int g = 0;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) g = Math.max(g, DreamLayout.ground(x + a, z + b));
        return g;
    }

    static void balloons(DreamCanvas c, int cx, int cz) {
        int s = 66, m = HALF / s + 1;
        for (int i = -m; i <= m; i++)
            for (int j = -m; j <= m; j++) {
                long gi = cx / REGION * 16L + i, gj = cz / REGION * 16L + j;
                double u = unit(gi, gj, 441);
                int x = cx + i * s + (int) ((unit(gi, gj, 442) - 0.5) * 36), z = cz + j * s + (int) ((unit(gi, gj, 443) - 0.5) * 36);
                Region r = DreamLayout.region(x, z);
                if (r.cx() != cx || r.cz() != cz || r.in() < 30 || Math.abs(Math.hypot(x - cx, z - cz) - DreamRide.Balloon.ROUND) < 15 || Math.hypot(x - cx, z - cz) < 20) continue;
                if (u < 0.46) {
                    if (c.touches(x - 7, z - 7, x + 7, z + 7)) balloon(c, x, highest(x, z) + 1, z, (int) (unit(gi, gj, 444) * KINDS));
                } else if (u < 0.62) DreamTree.draw(c, x, DreamLayout.ground(x, z), z, 7);
            }
    }
}
