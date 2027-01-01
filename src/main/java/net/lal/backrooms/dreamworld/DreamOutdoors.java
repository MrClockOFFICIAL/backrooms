package net.lal.backrooms.dreamworld;

import static net.lal.backrooms.dreamworld.DreamCanvas.facing;
import static net.lal.backrooms.dreamworld.DreamCanvas.slab;
import static net.lal.backrooms.dreamworld.DreamCanvas.stairs;
import static net.lal.backrooms.dreamworld.DreamLayout.GROUND;
import static net.lal.backrooms.dreamworld.DreamLayout.HALF;
import static net.lal.backrooms.dreamworld.DreamLayout.NOTHING;
import static net.lal.backrooms.dreamworld.DreamLayout.REGION;
import static net.lal.backrooms.dreamworld.DreamLayout.noise;
import static net.lal.backrooms.dreamworld.DreamLayout.unit;

import net.lal.backrooms.dreamworld.DreamLayout.Region;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Dreamworld's open world, drawn after the photos in references/dreamworld: green hills stepped like a map's contour lines with small
 * white houses on them, a crater, houses at the edge of nothing, a field in stripes, a train in the poppies, and the wind farm.
 * In each region (a, b) is the way from its middle.
 */
final class DreamOutdoors {
    private DreamOutdoors() {}

    // ------------------------------------------------------------------ where things are in the Lonely Houses' region

    static final int FAR_HOUSE_A = 238, FAR_HOUSE_B = -300;
    private static final int ROAD_A = 45, PINK_A = 112, PINK_B = 120;

    /** The drop beside the blue house, the notch in its edge, and the two pits before the pink one. */
    static boolean hole(int a, int b) {
        if (a >= -330 && a <= -40 && b >= -300 && b <= 300) return true;
        if (a >= -39 && a <= -38 && b >= -129 && b <= -128) return true;
        return a >= 67 && a <= 105 && (b >= 72 && b <= 116 || b >= 124 && b <= 168);
    }

    private static boolean stripes(int a, int b) {
        return a >= 92 && b <= -50;
    }

    static int trainEnd() {
        return DreamConfig.get().trainCarriages * 11;
    }

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Wind Farm City's wooded hills along two of its sides: how much they lift the ground. */
    static int forest(Region r, int a, int b) {
        double t = smooth(Math.max(a - 262, -262 - b) / 60.0) * smooth((r.in() - 4) / 50);
        if (t <= 0) return 0;
        t *= smooth((Math.abs(b) - 12) / 24.0) * smooth((Math.abs(a) - 12) / 24.0);                  // a way through on each side
        return (int) (t * (6 + 20 * noise(a + r.cx(), b + r.cz(), 46, 61)));
    }

    static int pathA(int b) {
        return 6 + (int) Math.round(10 * Math.sin((b - 32) / 38.0));
    }

    // ------------------------------------------------------------------ drawing a chunk

    static void draw(DreamCanvas c) {
        int n = DreamCanvas.W + 2;
        Region[] rs = new Region[n * n];
        int[] g = new int[n * n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                int x = c.minX - 1 + i, z = c.minZ - 1 + j;
                rs[i * n + j] = DreamLayout.region(x, z);
                g[i * n + j] = x >= DreamLayout.POCKETS_FROM ? NOTHING : DreamLayout.ground(rs[i * n + j], x, z);
            }
        for (int i = 1; i < n - 1; i++)
            for (int j = 1; j < n - 1; j++) {
                int k = i * n + j;
                column(c, rs[k], c.minX - 1 + i, c.minZ - 1 + j, g[k], Math.min(Math.min(g[k - 1], g[k + 1]), Math.min(g[k - n], g[k + n])));
            }
        houses(c);
        int i0 = Math.floorDiv(c.minX - 60 + HALF, REGION), i1 = Math.floorDiv(c.maxX + 60 + HALF, REGION);
        int j0 = Math.floorDiv(c.minZ - 60 + HALF, REGION), j1 = Math.floorDiv(c.maxZ + 60 + HALF, REGION);
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++) {
                int cx = i * REGION, cz = j * REGION;
                if (cx + HALF >= DreamLayout.POCKETS_FROM) continue;
                switch (DreamLayout.outdoor(i, j)) {
                    case DreamLayout.HILLS -> hills(c, cx, cz);
                    case DreamLayout.WIND -> wind(c, cx, cz);
                    case DreamLayout.POPPY -> poppies(c, cx, cz);
                    case DreamLayout.LONELY -> lonely(c, cx, cz);
                    case DreamLayout.BEACH -> DreamWilds.beach(c, cx, cz);
                    case DreamLayout.MEADOW -> DreamWilds.meadow(c, cx, cz);
                    default -> DreamWilds.balloons(c, cx, cz);
                }
            }
    }

    private static void column(DreamCanvas c, Region r, int x, int z, int g, int low) {
        if (g == NOTHING) {
            for (int y = 0; y <= 2; y++) c.put(x, y, z, DreamBlocks.CLOUD);
            int m = 3 + (int) (noise(Math.floorDiv(x, 4) * 4, Math.floorDiv(z, 4) * 4, 9, 71) * 5);
            for (int y = 3; y <= m; y++) c.put(x, y, z, DreamBlocks.MIST);
            return;
        }
        int a = x - r.cx(), b = z - r.cz();
        int green = Math.max(0, Math.min(low, g - 1) + 1);
        for (int y = 0; y < green; y++) c.put(x, y, z, DreamBlocks.STONE);
        for (int y = green; y <= g; y++) c.put(x, y, z, y < g && g - low > 7 ? DreamBlocks.CLIFF : DreamBlocks.GRASS);     // sheer drops are a darker green
        double u = unit(x, z, 21), v = unit(x, z, 22), edge = smooth(r.in() / 36);
        switch (r.area()) {
            case DreamLayout.LONELY -> lonelyTop(c, a, b, x, z, u);
            case DreamLayout.POPPY -> {
                if (Math.abs(a) <= 5 && Math.abs(b) <= trainEnd()) return;
                if (v > edge) return;
                double far = 0.35 + 0.65 * noise(x, z, 13, 31);
                Block p = u < 0.44 * far + 0.12 ? DreamBlocks.POPPY : u < 0.60 * far + 0.12 ? DreamBlocks.POPPY_BUSH : u < 0.94 ? DreamBlocks.PALE_GRASS : null;
                if (p != null) c.put(x, g + 1, z, p);
            }
            case DreamLayout.WIND -> {
                int f = g - GROUND;
                if (f >= 2) {                                                             // the woods: a rounded roof of leaves
                    int h = 1 + (int) (noise(x, z, 6, 62) * 5);
                    for (int y = 1; y <= h; y++) c.put(x, g + y, z, DreamBlocks.LEAVES);
                    return;
                }
                if (v > edge) return;
                double clump = noise(x, z, 5, 41), thick = noise(x, z, 22, 42);
                double hedge = Math.abs(noise(x, z, 44, 43) - 0.5);
                if (hedge < 0.016 && noise(x, z, 17, 44) > 0.42 && Math.hypot(a, b) > 60) {
                    c.put(x, g + 1, z, DreamBlocks.LEAVES);
                    if (hedge < 0.009 && u < 0.7) c.put(x, g + 2, z, DreamBlocks.LEAVES);
                } else if (clump > 0.62 - 0.16 * thick) c.put(x, g + 1, z, u < 0.62 ? DreamBlocks.TALL_GRASS : DreamBlocks.SHORT_GRASS);
                else if (u < 0.07) c.put(x, g + 1, z, DreamBlocks.SHORT_GRASS);
                else if (u > 0.996) c.put(x, g + 1, z, DreamBlocks.WILDFLOWER);
                else if (u > 0.9955) c.put(x, g + 1, z, DreamBlocks.DREAMBLOOM);
            }
            case DreamLayout.BEACH, DreamLayout.MEADOW, DreamLayout.BALLOONS -> DreamWilds.top(c, r, x, z, g, u, v, edge);
            default -> { }
        }
    }

    /** A slit in region (cx, cz) of the kind {@code k}th in the list, leading where this region's does. */
    static void slit(DreamCanvas c, int k, int cx, int cz, int x, int y, int z, Block slit, Block shell) {
        c.slit(DreamLayout.of(DreamLayout.slits().get(k), cx / REGION, cz / REGION), x, y, z, slit, shell);
    }

    // ------------------------------------------------------------------ Village Hills

    private static void hills(DreamCanvas c, int cx, int cz) {
        // the slit, in a bit of white wall standing by itself
        int x = cx + DreamLayout.SLIT_HILLS_X, z = cz + DreamLayout.SLIT_HILLS_Z;
        if (c.touches(x - 4, z - 2, x + 4, z + 8)) {
            int y = DreamLayout.natural(x, z) + 1;
            c.box(x - 3, y - 6, z, x + 3, y + 4, z, DreamBlocks.PLASTER);
            c.box(x - 2, y - 6, z + 1, x + 2, y - 2, z + 6, DreamBlocks.PLASTER);
            slit(c, 0, cx, cz, x, y, z, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
        }
        // mist hanging in the crater's shaft
        DreamConfig k = DreamConfig.get();
        int px = cx + k.craterX, pz = cz + k.craterZ;
        if (!c.touches(px - 44, pz - 44, px + 44, pz + 44)) return;
        for (int xx = Math.max(c.minX, px - 44); xx <= Math.min(c.maxX, px + 44); xx++)
            for (int zz = Math.max(c.minZ, pz - 44); zz <= Math.min(c.maxZ, pz + 44); zz++) {
                double d = Math.hypot(xx - px, zz - pz);
                if (d > 44) continue;
                // a soft white floor, deep down (you sink through it, and that is the way to Motion); the wisps above it are particles
                int top = 25 + (int) (noise(xx, zz, 11, 72) * 5);
                for (int y = 21; y <= top; y++) if (c.get(xx, y, zz).isAir()) c.put(xx, y, zz, DreamBlocks.MIST);
            }
    }

    private static void houses(DreamCanvas c) {
        int hs = Math.max(24, DreamConfig.get().houseEvery);
        for (int gi = Math.floorDiv(c.minX - 12, hs); gi <= Math.floorDiv(c.maxX + 12, hs); gi++)
            for (int gj = Math.floorDiv(c.minZ - 12, hs); gj <= Math.floorDiv(c.maxZ + 12, hs); gj++) {
                int[] h = DreamLayout.hillHouse(gi, gj);
                if (h != null && c.touches(h[0] - 12, h[1] - 12, h[0] + 12, h[1] + 12)) house(c, h);
            }
    }

    private static final int[] ROOF = {4, 4, 3, 2, 1};

    /** The white house in its own blocks (x -5..5 along the ridge, y from its floor, z -4..4), or null for nothing there. */
    static BlockState houseAt(int x, int y, int z, boolean pale) {
        int ax = Math.abs(x), az = Math.abs(z);
        BlockState roof = (pale ? DreamBlocks.ROOF_WHITE : DreamBlocks.ROOF_GRAY).defaultBlockState();
        if (y >= 5 && y < 10) {
            int w = ROOF[y - 5], up = y == 9 ? -1 : ROOF[y - 4];
            if (ax > 5 || az > w) return null;
            if (az == w || az > up) return roof;
            return ax == 4 ? DreamBlocks.PLASTER.defaultBlockState() : ax == 5 ? null : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        if (y == 4 && az == 4 && ax <= 5) return roof;
        if (y < -3 || y > 4 || ax > 4 || az > 3) return null;
        if (y < 0) return DreamBlocks.PLASTER.defaultBlockState();
        if (y == 0) return (ax == 4 || az == 3 ? DreamBlocks.PLASTER : DreamBlocks.OAK_FLOOR).defaultBlockState();
        if (ax == 4 || az == 3) {
            if (x == 4 && z == 0 && y <= 2) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            if (az == 3 && ax == 2 && (y == 2 || y == 3) || x == -4 && z == 0 && (y == 2 || y == 3)) return DreamBlocks.WINDOW_BLACK.defaultBlockState();
            return DreamBlocks.PLASTER.defaultBlockState();
        }
        if (y == 4 && x == 0 && z == 0) return DreamBlocks.LAMP.defaultBlockState();
        return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    }

    static void house(DreamCanvas c, int[] h) {
        double lean = Math.toRadians(h[5]), cos = Math.cos(lean), sin = Math.sin(lean);
        for (int x = Math.max(c.minX, h[0] - 11); x <= Math.min(c.maxX, h[0] + 11); x++)
            for (int z = Math.max(c.minZ, h[1] - 11); z <= Math.min(c.maxZ, h[1] + 11); z++)
                for (int dy = -6; dy <= 13; dy++) {
                    int dx = x - h[0], dz = z - h[1];
                    int u = switch (h[3]) { case 0 -> dx; case 1 -> dz; case 2 -> -dx; default -> -dz; };
                    int v = switch (h[3]) { case 0 -> dz; case 1 -> -dx; case 2 -> -dz; default -> dx; };
                    int lx = u, ly = dy;
                    if (h[5] > 0) {
                        lx = (int) Math.round(u * cos + dy * sin);
                        ly = (int) Math.round(-u * sin + dy * cos);
                    }
                    BlockState s = houseAt(lx, ly, v, h[4] == 1);
                    if (s != null && (ly >= 0 || c.get(x, h[2] + dy, z).isAir())) c.put(x, h[2] + dy, z, s);
                }
    }

    // ------------------------------------------------------------------ Lonely Houses

    private static void lonelyTop(DreamCanvas c, int a, int b, int x, int z, double u) {
        int y = GROUND;
        if (stripes(a, b)) {
            boolean lime = Math.floorMod(a, 6) < 3;
            c.put(x, y, z, lime ? DreamBlocks.TURF_LIGHT : DreamBlocks.TURF_DARK);
            if (lime) c.put(x, y + 1, z, DreamBlocks.LIME_STRIP);
            return;
        }
        int road = a - ROAD_A;
        if (road >= 0 && road < 20 && b >= -30) {
            c.put(x, y, z, road < 3 || road >= 17 ? DreamBlocks.PATH_DIRT : road == 9 || road == 10 ? DreamBlocks.STRIPE : DreamBlocks.ASPHALT);
            return;
        }
        if (a >= ROAD_A + 20 && a <= PINK_A - 1 && Math.abs(b - PINK_B) <= 2) {
            c.put(x, y, z, DreamBlocks.PATH_DIRT);
            return;
        }
        if (a > -37 && a < -10 && b > -146 && b < -114) {
            if (u < 0.5) c.put(x, y + 1, z, u < 0.32 ? DreamBlocks.TALL_GRASS : DreamBlocks.SHORT_GRASS);
        } else if (u < 0.012 && a > -36) c.put(x, y + 1, z, DreamBlocks.SHORT_GRASS);
    }

    /**
     * A house with a gable roof of steps: floor at y0, walls {@code h} high, the ridge along x or z, eaves a block out. Hollow to the ridge.
     */
    static void gable(DreamCanvas c, int x0, int z0, int x1, int z1, int y0, int h, boolean alongX, Block wall, Block floor, Block st, Block top) {
        if (!c.touches(x0 - 1, z0 - 1, x1 + 1, z1 + 1)) return;
        c.box(x0, y0, z0, x1, y0, z1, floor);
        c.clear(x0, y0 + 1, z0, x1, y0 + h, z1);
        c.walls(x0, y0 + 1, z0, x1, y0 + h, z1, wall);
        int lo = alongX ? z0 : x0, hi = alongX ? z1 : x1, e0 = alongX ? x0 : z0, e1 = alongX ? x1 : z1;
        int half = (hi - lo) / 2;
        for (int k = -1; k <= half; k++) {
            int y = y0 + h + 1 + k;
            for (int e = e0 - 1; e <= e1 + 1; e++) {
                boolean end = e == e0 || e == e1;
                int p = lo + k, q = hi - k;
                for (int s = p + 1; s < q; s++)
                    if (end) c.put(alongX ? e : s, y, alongX ? s : e, wall);
                    else if (e > e0 && e < e1) c.air(alongX ? e : s, y, alongX ? s : e);
                if (p >= q) c.put(alongX ? e : p, y, alongX ? p : e, top);
                else {
                    c.put(alongX ? e : p, y, alongX ? p : e, stairs(st, alongX ? Direction.SOUTH : Direction.EAST, false));
                    c.put(alongX ? e : q, y, alongX ? q : e, stairs(st, alongX ? Direction.NORTH : Direction.WEST, false));
                }
            }
        }
    }

    private static void lonely(DreamCanvas c, int cx, int cz) {
        int y = GROUND;
        // ---- the blue house at the edge
        int hx = cx - 30, hz = cz - 138;
        gable(c, hx, hz, hx + 13, hz + 8, y, 4, true, DreamBlocks.PLASTER_BLUE, DreamBlocks.OAK_FLOOR, DreamBlocks.ROOF_STAIRS_WHITE, DreamBlocks.ROOF_WHITE);
        if (c.touches(hx - 10, hz - 10, hx + 24, hz + 26)) {
            gable(c, hx, hz + 6, hx + 6, hz + 13, y, 4, false, DreamBlocks.PLASTER_BLUE, DreamBlocks.OAK_FLOOR, DreamBlocks.ROOF_STAIRS_WHITE, DreamBlocks.ROOF_WHITE);
            c.clear(hx + 1, y + 1, hz + 1, hx + 12, y + 4, hz + 7);                             // one room, round the corner
            c.clear(hx + 1, y + 1, hz + 7, hx + 5, y + 4, hz + 12);
            for (int k = 1; k <= 2; k++) {                                                     // windows
                for (int d : new int[]{3, 4, 9, 10}) c.put(hx + d, y + 1 + k, hz, DreamBlocks.PANE);
                for (int d : new int[]{9, 10}) c.put(hx + d, y + 1 + k, hz + 8, DreamBlocks.PANE);
                for (int d : new int[]{2, 3, 4}) c.put(hx + d, y + 1 + k, hz + 13, DreamBlocks.PANE);
                for (int d : new int[]{3, 4, 5}) c.put(hx, y + 1 + k, hz + d, DreamBlocks.PANE);
                for (int d : new int[]{9, 10}) c.put(hx, y + 1 + k, hz + d, DreamBlocks.PANE);
            }
            c.door(hx + 13, y + 1, hz + 4, DreamBlocks.DOOR_WHITE, Direction.WEST);
            c.box(hx + 10, y + 5, hz + 2, hx + 11, y + 12, hz + 3, DreamBlocks.COBBLE);           // the chimney, and its hearth
            c.box(hx + 10, y + 1, hz + 1, hx + 11, y + 4, hz + 2, DreamBlocks.COBBLE);
            c.air(hx + 10, y + 1, hz + 2);
            c.air(hx + 11, y + 1, hz + 2);
            c.box(hx + 3, y + 1, hz + 3, hx + 6, y + 1, hz + 5, DreamBlocks.RUG);
            c.put(hx + 1, y + 1, hz + 1, DreamBlocks.SEAT_BLOCK);
            c.put(hx + 1, y + 2, hz + 1, DreamBlocks.POT_BLUE);
            c.box(hx + 1, y + 1, hz + 10, hx + 2, y + 1, hz + 12, slab(DreamBlocks.WHITE_SLAB, false));    // a bed
            c.put(hx + 4, y + 4, hz + 4, DreamBlocks.HANGING_LAMP);
            c.put(hx + 4, y + 5, hz + 4, DreamBlocks.PLANKS);
            c.put(hx + 4, y + 6, hz + 4, DreamBlocks.PLANKS);
            // the yard's fence, open at the notch in the cliff, with a lamp on a post beside it
            int fx0 = cx - 37, fx1 = cx - 9, fz0 = cz - 146, fz1 = cz - 113;
            for (int x = fx0; x <= fx1; x++) {
                c.put(x, y + 1, fz0, DreamBlocks.WOOD_FENCE);
                c.put(x, y + 1, fz1, DreamBlocks.WOOD_FENCE);
            }
            for (int z = fz0; z <= fz1; z++) {
                if (z != cz - 129 && z != cz - 128) c.put(fx0, y + 1, z, DreamBlocks.WOOD_FENCE);
                if (z != hz + 4) c.put(fx1, y + 1, z, DreamBlocks.WOOD_FENCE);
                else c.air(fx1, y + 1, z);
            }
            c.box(fx0, y + 1, cz - 127, fx0, y + 3, cz - 127, DreamBlocks.WOOD_FENCE);
            c.put(fx0, y + 4, cz - 127, DreamBlocks.POST_LAMP);
        }
        pink(c, cx + PINK_A, cz + PINK_B);
        far(c, cx + FAR_HOUSE_A, cz + FAR_HOUSE_B, cx, cz);
    }

    private static void pink(DreamCanvas c, int x, int z) {
        int y = GROUND;
        if (!c.touches(x - 6, z - 12, x + 13, z + 12)) return;
        gable(c, x, z - 9, x + 10, z + 9, y, 7, false, DreamBlocks.PLASTER_PINK, DreamBlocks.OAK_FLOOR, DreamBlocks.ROOF_STAIRS_BLACK, DreamBlocks.ROOF_BLACK);
        c.box(x + 1, y + 4, z - 8, x + 9, y + 4, z + 8, DreamBlocks.OAK_FLOOR);                       // upstairs
        for (int f = 0; f < 2; f++)
            for (int s : new int[]{-1, 1})
                for (int d = 5; d <= 7; d++)
                    for (int k = 0; k < 2; k++) {                                              // white windows with panes, front and back
                        int yy = y + 2 + f * 4 + k;
                        if (d == 6) for (int xx : new int[]{x, x + 10}) c.put(xx, yy, z + s * d, DreamBlocks.PANE);
                        else for (int xx : new int[]{x, x + 10}) c.put(xx, yy, z + s * d, DreamBlocks.PLASTER);
                    }
        for (int k = 0; k < 2; k++) {
            c.put(x, y + 6 + k, z, DreamBlocks.PANE);
            for (int e : new int[]{z - 9, z + 9}) for (int d : new int[]{3, 7}) for (int f = 0; f < 2; f++) c.put(x + d, y + 2 + 4 * f + k, e, DreamBlocks.PANE);
        }
        c.door(x, y + 1, z, DreamBlocks.DOOR_WHITE, Direction.EAST);
        // the porch
        c.box(x - 4, y, z - 5, x - 1, y, z + 5, DreamBlocks.FLOOR_GRAY);
        for (int d : new int[]{-5, -2, 2, 5}) c.box(x - 4, y + 1, z + d, x - 4, y + 3, z + d, DreamBlocks.WHITE_POST);
        for (int d = -5; d <= 5; d++) if (Math.abs(d) > 2) if (Math.abs(d) != 5) c.put(x - 4, y + 1, z + d, DreamBlocks.RAILING);
        for (int d = -6; d <= 6; d++) {
            for (int k = 0; k < 2; k++) c.put(x - 5 + k, y + 4, z + d, k == 0 ? stairs(DreamBlocks.ROOF_STAIRS_BLACK, Direction.EAST, false) : DreamBlocks.ROOF_BLACK.defaultBlockState());
            c.put(x - 3, y + 4, z + d, DreamBlocks.ROOF_BLACK);
            c.put(x - 3, y + 5, z + d, stairs(DreamBlocks.ROOF_STAIRS_BLACK, Direction.EAST, false));
            c.box(x - 2, y + 4, z + d, x - 1, y + 5, z + d, DreamBlocks.ROOF_BLACK);
        }
        // two dormers
        for (int s : new int[]{-6, 6}) {
            c.box(x, y + 9, z + s - 1, x + 3, y + 10, z + s + 1, DreamBlocks.PLASTER_PINK);
            c.box(x, y + 9, z + s, x, y + 10, z + s, DreamBlocks.PANE);
            c.box(x + 1, y + 9, z + s, x + 4, y + 10, z + s, net.minecraft.world.level.block.Blocks.AIR);
            for (int xx = x - 1; xx <= x + 4; xx++) {
                c.put(xx, y + 11, z + s - 1, stairs(DreamBlocks.ROOF_STAIRS_BLACK, Direction.SOUTH, false));
                c.put(xx, y + 11, z + s + 1, stairs(DreamBlocks.ROOF_STAIRS_BLACK, Direction.NORTH, false));
                c.put(xx, y + 11, z + s, DreamBlocks.ROOF_BLACK);
                c.put(xx, y + 12, z + s, DreamBlocks.ROOF_BLACK);
            }
        }
        // inside: stairs up the back wall, a table, a sofa, flowers, lamps
        for (int k = 0; k < 4; k++) {
            c.air(x + 9, y + 4, z - 3 + k);
            c.put(x + 9, y + 1 + k, z - 4 + k, stairs(DreamBlocks.WOOD_STAIRS, Direction.SOUTH, false));
            for (int q = 1; q < 1 + k; q++) c.put(x + 9, y + q, z - 4 + k, DreamBlocks.PLANKS);
        }
        c.air(x + 9, y + 4, z - 4);
        c.box(x + 3, y + 1, z + 4, x + 6, y + 1, z + 6, DreamBlocks.RUG);
        for (int d = 3; d <= 6; d++) c.put(x + d, y + 1, z + 8, stairs(DreamBlocks.SEAT_STAIRS, Direction.SOUTH, false));
        c.put(x + 4, y + 1, z - 6, DreamBlocks.WOOD_FENCE);
        c.box(x + 3, y + 2, z - 7, x + 5, y + 2, z - 5, slab(DreamBlocks.WOOD_SLAB, false));
        c.put(x + 1, y + 1, z + 8, DreamBlocks.POT_VIOLET);
        c.put(x + 1, y + 5, z - 8, DreamBlocks.POT_FERN);
        c.box(x + 2, y + 5, z + 6, x + 4, y + 5, z + 8, slab(DreamBlocks.WHITE_SLAB, false));
        for (int s : new int[]{-5, 5}) {
            c.put(x + 5, y + 3, z + s, DreamBlocks.HANGING_LAMP);
            c.box(x + 5, y + 12, z + s, x + 5, y + 12, z + s, DreamBlocks.LAMP);
        }
    }

    /** The pale house a long way down the striped field; the slit is in its back room. */
    private static void far(DreamCanvas c, int x, int z, int cx, int cz) {
        int y = GROUND;
        if (!c.touches(x - 9, z - 10, x + 9, z + 7)) return;
        c.clear(x - 8, y + 1, z - 9, x + 8, y + 1, z + 6);
        gable(c, x - 7, z - 8, x + 7, z + 4, y, 4, false, DreamBlocks.PLASTER, DreamBlocks.OAK_FLOOR, DreamBlocks.ROOF_STAIRS_GRAY, DreamBlocks.ROOF_GRAY);
        c.box(x - 6, y + 5, z - 7, x + 6, y + 5, z + 3, DreamBlocks.OAK_PANEL);
        c.box(x - 6, y + 1, z - 2, x + 6, y + 4, z - 2, DreamBlocks.OAK_PANEL);
        slit(c, 7, cx, cz, x, y + 1, z - 2, DreamBlocks.SLIT_OAK, DreamBlocks.OAK_PANEL);
        c.door(x, y + 1, z + 4, DreamBlocks.DOOR_WHITE, Direction.NORTH);
        for (int s : new int[]{-4, 4}) for (int k = 2; k <= 3; k++) {
            c.put(x + s, y + k, z + 4, DreamBlocks.WINDOW_BLACK);
            c.put(x + s / 4 * 7, y + k, z + 1, DreamBlocks.WINDOW_BLACK);
        }
        c.put(x + 3, y + 5, z + 1, DreamBlocks.LAMP);
        c.put(x - 5, y + 1, z + 2, DreamBlocks.POT_WHITE);
        c.box(x + 5, y + 5, z - 5, x + 5, y + 14, z - 5, DreamBlocks.PLASTER);                          // a chimney
    }

    // ------------------------------------------------------------------ Poppy Line

    private static void poppies(DreamCanvas c, int cx, int cz) {
        int n = DreamConfig.get().trainCarriages, z0 = cz - n * 11;
        if (!c.touches(cx - 8, z0 - 4, cx + 8, cz + n * 11 + 14)) return;
        for (int i = 0; i < n; i++) carriage(c, cx, z0 + i * 22 + 1, unit(cx + i, cz, 51));
        int z = cz + trainEnd() + 5, y = GROUND + 1;
        c.clear(cx - 4, y, z - 3, cx + 4, y + 2, z + 7);
        c.box(cx - 3, y, z, cx + 3, y + 4, z, DreamBlocks.PLASTER);
        slit(c, 8, cx, cz, cx, y, z, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
    }

    /** One white carriage, twenty long from z0, seven across inside. */
    private static void carriage(DreamCanvas c, int cx, int z0, double u) {
        if (!c.touches(cx - 7, z0 - 1, cx + 7, z0 + 20)) return;
        int y = GROUND;
        c.clear(cx - 5, y + 1, z0 - 1, cx + 5, y + 7, z0 + 20);
        c.box(cx - 4, y, z0, cx + 4, y, z0 + 19, DreamBlocks.PLASTER);
        int open = u < 0.45 ? 1 : 0, side = unit(cx, z0, 52) < 0.5 ? 1 : -1;
        for (int d = 0; d < 20; d++) {
            int z = z0 + d;
            boolean end = d == 0 || d == 19, pier = end || d % 6 == 1;
            for (int s : new int[]{-1, 1}) {
                c.box(cx + s * 4, y + 1, z, cx + s * 4, y + 4, z, DreamBlocks.PLASTER);
                if (!pier) c.box(cx + s * 4, y + 2, z, cx + s * 4, y + 3, z, DreamBlocks.PANE_ROSE);
                c.put(cx + s * 5, y + 4, z, slab(DreamBlocks.WHITE_SLAB, true));                          // the eaves
                c.put(cx + s * 3, y + 4, z, stairs(DreamBlocks.WHITE_STAIRS, s > 0 ? Direction.EAST : Direction.WEST, true));
                c.put(cx + s * 4, y + 5, z, stairs(DreamBlocks.WHITE_STAIRS, s > 0 ? Direction.WEST : Direction.EAST, false));
                c.box(cx + Math.min(s * 3, s), y + 5, z, cx + Math.max(s * 3, s), y + 5, z, DreamBlocks.PLASTER);
                c.put(cx + s * 2, y + 6, z, slab(DreamBlocks.WHITE_SLAB, false));
            }
            c.box(cx - 1, y + 6, z, cx + 1, y + 6, z, DreamBlocks.PLASTER);         // (the strip of light is let into the ceiling under it)
            if (!end) c.put(cx, y + 5, z, DreamBlocks.LAMP);
            c.box(cx - 1, y + 7, z, cx + 1, y + 7, z, slab(DreamBlocks.WHITE_SLAB, false));
            if (end) {
                c.box(cx - 3, y + 1, z, cx + 3, y + 5, z, DreamBlocks.PLASTER);
                c.door(cx, y + 1, z, DreamBlocks.DOOR_RED, d == 0 ? Direction.SOUTH : Direction.NORTH);
                continue;
            }
            for (int s : new int[]{-1, 1}) {
                int k = Math.floorMod(d - 1, 6);
                if (k == 0) {
                    if (d > 1) c.box(cx + s * 2, y + 1, z, cx + s * 2, y + 4, z, DreamBlocks.CHAIN);
                    if (unit(cx + s, z, 53) < 0.4) c.box(cx + s * 3, y + 1, z, cx + s * 3, y + 3, z, facing(DreamBlocks.IVY, s > 0 ? Direction.WEST : Direction.EAST));
                } else if (k == 1 || k == 5) {
                    BlockState st = stairs(DreamBlocks.SEAT_STAIRS, k == 1 ? Direction.NORTH : Direction.SOUTH, false);
                    c.put(cx + s * 2, y + 1, z, st);
                    c.put(cx + s * 3, y + 1, z, st);
                }
            }
        }
        if (open == 0) return;
        // a side doorway standing open to the field, moss and white squares on its floor, ivy round it
        int z = z0 + 9;
        c.clear(cx + Math.min(side * 5, side * 2), y + 1, z - 1, cx + Math.max(side * 5, side * 2), y + 4, z + 2);
        for (int k = -1; k <= 2; k++) {
            c.put(cx + side * 4, y + 4, z + k, slab(DreamBlocks.WHITE_SLAB, true));
            for (int e = 2; e <= 6; e++) c.put(cx + side * e, y, z + k, (e / 2 + (k + 1) / 2 & 1) == 0 ? DreamBlocks.GRASS : DreamBlocks.PLASTER);
        }
        for (int e = 5; e <= 6; e++) for (int k = -1; k <= 2; k++) c.air(cx + side * e, y + 1, z + k);
        BlockState st = facing(DreamBlocks.IVY, Direction.SOUTH);
        c.box(cx + side * 4, y + 1, z - 1, cx + side * 4, y + 3, z - 1, st);
        c.box(cx - side * 3, y + 1, z + 4, cx - side * 3, y + 3, z + 4, facing(DreamBlocks.IVY, side > 0 ? Direction.EAST : Direction.WEST));
    }

    // ------------------------------------------------------------------ Wind Farm City

    private static void wind(DreamCanvas c, int cx, int cz) {
        // the path to the villa
        for (int z = Math.max(c.minZ, cz + 30); z <= Math.min(c.maxZ, cz + HALF - 20); z++) {
            int a = cx + pathA(z - cz);
            for (int x = a - 3; x <= a + 3; x++)
                if (c.in(x, z) && !(Math.abs(x - a) == 3 && unit(x, z, 45) < 0.5) && DreamLayout.region(x, z).area() == DreamLayout.WIND) {
                    c.put(x, GROUND, z, DreamBlocks.GRAVEL_ROAD);
                    c.air(x, GROUND + 1, z);
                    c.air(x, GROUND + 2, z);
                }
        }
        trees(c, cx, cz);
        DreamVilla.draw(c, cx, cz);
        turbines(c, cx, cz);
        spheres(c, cx, cz);
        city(c, cx, cz);
    }

    private static void trees(DreamCanvas c, int cx, int cz) {
        int s = 96;
        for (int i = Math.floorDiv(c.minX - 12, s); i <= Math.floorDiv(c.maxX + 12, s); i++)
            for (int j = Math.floorDiv(c.minZ - 12, s); j <= Math.floorDiv(c.maxZ + 12, s); j++) {
                if (unit(i, j, 91) > 0.35) continue;
                int x = i * s + 14 + (int) (unit(i, j, 92) * (s - 28)), z = j * s + 14 + (int) (unit(i, j, 93) * (s - 28));
                Region r = DreamLayout.region(x, z);
                if (r.cx() != cx || r.cz() != cz || r.in() < 30 || Math.hypot(x - cx, z - cz) < 74 || Math.abs(x - cx - pathA(z - cz)) < 12) continue;
                DreamTree.draw(c, x, DreamLayout.ground(x, z), z, 7);
            }
    }

    private static final int[][] VILLA_ROW = {{-118, -52, 92, 1}, {-86, -92, 80, 3}, {-48, -70, 84, 5}, {-20, -128, 78, 2}, {12, -74, 92, 4}, {52, -112, 80, 7}, {92, -66, 88, 2}};

    private static void turbines(DreamCanvas c, int cx, int cz) {
        DreamConfig k = DreamConfig.get();
        int s = Math.max(40, k.turbineEvery), m = HALF / s + 1;
        // the row that always stands behind the villa: {a, b, height, turn in 24ths}
        for (int[] t : VILLA_ROW) {
            int x = cx + t[0], z = cz + t[1];
            if (c.touches(x - 38, z - 38, x + 38, z + 38)) turbine(c, x, z, t[2], true, t[3] * Math.PI / 12, t[0] * 31L + t[1]);
        }
        for (int i = -m; i <= m; i++)
            for (int j = -m; j <= m; j++) {
                long gi = cx / REGION * 64L + i, gj = cz / REGION * 64L + j;
                if (unit(gi, gj, 81) >= k.turbineOdds) continue;
                int a = i * s + (int) (unit(gi, gj, 82) * s * 0.6), b = j * s + (int) (unit(gi, gj, 83) * s * 0.6);
                if (Math.hypot(a, b) < 62 || a > -160 && a < 135 && b > -190 && b < -30 || Math.abs(a - pathA(b)) < 14 || a > 250 || b < -250) continue;
                int x = cx + a, z = cz + b;
                if (!c.touches(x - 38, z - 38, x + 38, z + 38)) continue;
                Region r = DreamLayout.region(x, z);
                if (r.cx() != cx || r.cz() != cz || r.in() < 26) continue;
                turbine(c, x, z, 78 + (int) (unit(gi, gj, 84) * 16), unit(gi, gj, 85) < 0.7, unit(gi, gj, 86) * Math.PI * 2 / 3, gi * 31 + gj);
            }
    }

    private static void turbine(DreamCanvas c, int x, int z, int h, boolean facesZ, double turn, long id) {
        int y0 = GROUND + 1, mid = y0 + h * 11 / 20;
        c.box(x - 3, y0 - 2, z - 3, x + 3, y0 + 2, z + 3, DreamBlocks.PLASTER);
        c.box(x - 2, y0, z - 2, x + 2, mid, z + 2, DreamBlocks.PLASTER);
        c.box(x - 1, mid, z - 1, x + 1, y0 + h, z + 1, DreamBlocks.PLASTER);
        int hy = y0 + h;
        if (facesZ) c.box(x - 1, hy, z - 3, x + 1, hy + 2, z + 3, DreamBlocks.PLASTER);
        else c.box(x - 3, hy, z - 1, x + 3, hy + 2, z + 1, DreamBlocks.PLASTER);
        for (int q = 0; q < 3; q++) {
            double ang = turn + q * Math.PI * 2 / 3, cu = Math.cos(ang), su = Math.sin(ang);
            for (double t = 0; t <= 34; t += 0.5) {
                int u = (int) Math.round(cu * t), v = hy + 1 + (int) Math.round(su * t);
                int bx = facesZ ? x + u : x + 4, bz = facesZ ? z + 4 : z + u;
                c.put(bx, v, bz, DreamBlocks.PLASTER);
                if (t < 16) {                                                             // broader near the hub
                    if (Math.abs(cu) > Math.abs(su)) c.put(bx, v - 1, bz, DreamBlocks.PLASTER);
                    else c.put(facesZ ? bx + 1 : bx, v, facesZ ? bz : bz + 1, DreamBlocks.PLASTER);
                }
            }
        }
        // bushes round the foot
        for (int q = 0; q < 3; q++) {
            double ang = unit(id, q, 87) * Math.PI * 2;
            int bx = x + (int) Math.round(Math.cos(ang) * 5.5), bz = z + (int) Math.round(Math.sin(ang) * 5.5), rad = 2 + (int) (unit(id, q, 88) * 3);
            for (int xx = Math.max(c.minX, bx - rad); xx <= Math.min(c.maxX, bx + rad); xx++)
                for (int zz = Math.max(c.minZ, bz - rad); zz <= Math.min(c.maxZ, bz + rad); zz++)
                    for (int dy = 0; dy <= rad; dy++)
                        if (Math.hypot(Math.hypot(xx - bx, zz - bz), dy * 1.15) <= rad + 0.3 - 0.8 * unit(xx * 7L + dy, zz, 89)) {
                            BlockState s = c.get(xx, y0 + dy, zz);
                            if (s.isAir() || s.getBlock() instanceof DreamPlant) c.put(xx, y0 + dy, zz, DreamBlocks.LEAVES);
                        }
        }
    }

    private static void spheres(DreamCanvas c, int cx, int cz) {
        DreamConfig k = DreamConfig.get();
        int s = Math.max(24, k.sphereEvery), m = HALF / s;
        for (int i = -m; i <= m; i++)
            for (int j = -m; j <= m; j++) {
                long gi = cx / REGION * 64L + i, gj = cz / REGION * 64L + j;
                if (unit(gi, gj, 95) >= k.sphereOdds) continue;
                int x = cx + i * s + (int) (unit(gi, gj, 96) * s * 0.7), z = cz + j * s + (int) (unit(gi, gj, 97) * s * 0.7);
                double r = 2.6 + 7 * Math.pow(unit(gi, gj, 98), 2);
                int y = GROUND + 34 + (int) (unit(gi, gj, 99) * 50), q = (int) Math.ceil(r);
                for (int xx = Math.max(c.minX, x - q); xx <= Math.min(c.maxX, x + q); xx++)
                    for (int zz = Math.max(c.minZ, z - q); zz <= Math.min(c.maxZ, z + q); zz++)
                        for (int yy = y - q; yy <= y + q; yy++) {
                            double d = Math.sqrt((xx - x) * (xx - x) + (zz - z) * (zz - z) + (yy - y) * (yy - y));
                            if (d <= r && d > r - 1.05) c.putIfAir(xx, yy, zz, DreamBlocks.GLOBE.defaultBlockState());
                        }
            }
    }

    /** Pale blue glass towers beyond the woods. */
    private static void city(DreamCanvas c, int cx, int cz) {
        for (int i = 0; i < 16; i++) {
            boolean east = i < 8;
            double along = -230 + (i & 7) * 62 + unit(cx + i, cz, 101) * 34, out = 268 + unit(cx + i, cz, 102) * 42;
            int x = cx + (int) (east ? out : along), z = cz + (int) (east ? along : -out), w = 4 + (int) (unit(cx + i, cz, 103) * 5);
            if (!c.touches(x - w, z - w, x + w, z + w) || Math.abs(along) < 20) continue;
            Region r = DreamLayout.region(x, z);
            if (r.cx() != cx || r.cz() != cz || r.in() < 16) continue;
            int h = 46 + (int) (unit(cx + i, cz, 104) * 62), step = h * 2 / 3;
            c.box(x - w, GROUND - 1, z - w, x + w, GROUND + step, z + w, DreamBlocks.TOWER);
            c.box(x - w + 2, GROUND + step, z - w + 2, x + w - 2, GROUND + h, z + w - 2, DreamBlocks.TOWER);
        }
    }
}
