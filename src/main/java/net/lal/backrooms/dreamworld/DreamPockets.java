package net.lal.backrooms.dreamworld;

import static net.lal.backrooms.dreamworld.DreamCanvas.facing;
import static net.lal.backrooms.dreamworld.DreamCanvas.slab;
import static net.lal.backrooms.dreamworld.DreamCanvas.stairs;
import static net.lal.backrooms.dreamworld.DreamLayout.GROUND;
import static net.lal.backrooms.dreamworld.DreamLayout.SKY_FLOOR;
import static net.lal.backrooms.dreamworld.DreamLayout.noise;
import static net.lal.backrooms.dreamworld.DreamLayout.unit;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The eight rarer places over the cloud sea [ANSWERS 27 Dec]: indoors the Sky Hallway, the Indoor Hills, the Glasshouse and the Empty Classroom;
 * in the sky the Cloud Railway, the Floating Houses, the Moon Garden and the Staircase in the Clouds.
 */
public final class DreamPockets {
    private DreamPockets() {}

    /** Lengths and heights, in each place's own coordinates. */
    public static final int HALL = 420, BIG = 92, BIG_HIGH = 58, GLASS_LONG = 240, GLASS_WIDE = 7 * 18 + 9, ROOM = 14, ROOMS = 24;
    /** The railway: the deck's height, how far from the first station to the last, and from one to the next. */
    public static final int DECK = 116, LINE = 560, STOP = 140;
    public static final int APART = 40, ISLAND = 186;
    public static final int GARDEN = 168, GARDEN_R = 72;
    public static final int TURNS = 7, RISE = 24, STAIR_FOOT = 112, STAIR_TOP = STAIR_FOOT + TURNS * RISE;

    static void draw(DreamCanvas c, int area, int cx) {
        switch (area) {
            case DreamLayout.SKYHALL -> hallway(c, cx);
            case DreamLayout.INHILLS -> hills(c, cx);
            case DreamLayout.GLASS -> glasshouse(c, cx);
            case DreamLayout.CLASS -> classroom(c, cx);
            case DreamLayout.RAIL -> railway(c, cx);
            case DreamLayout.FLOAT -> islands(c, cx);
            case DreamLayout.MOON -> moon(c, cx);
            default -> staircase(c, cx);
        }
    }

    private static void slits(DreamCanvas c, int area, Block slit, Block shell) {
        for (DreamLayout.Slit s : DreamLayout.slits()) if (s.area() == area) c.slit(s, s.x(), s.y(), s.z(), slit, shell);
    }

    // ------------------------------------------------------------------ the Sky Hallway: a hotel with nothing behind its doors

    private static void hallway(DreamCanvas c, int cx) {
        int y = SKY_FLOOR;
        if (!c.touches(cx - 8, -12, cx + 8, HALL + 8)) return;
        for (int z = Math.max(c.minZ, -4); z <= Math.min(c.maxZ, HALL); z++) {
            int bay = Math.floorDiv(z, 10), k = Math.floorMod(z, 10);
            boolean end = z == -4 || z == HALL;
            c.box(cx - 3, y - 1, z, cx + 3, y - 1, z, DreamBlocks.PLASTER);
            c.box(cx - 3, y, z, cx + 3, y, z, DreamBlocks.CARPET);
            c.box(cx - 3, y + 5, z, cx + 3, y + 5, z, DreamBlocks.CEILING);
            c.box(cx - 3, y + 6, z, cx + 3, y + 6, z, slab(DreamBlocks.WHITE_SLAB, false));
            if (end) {
                c.box(cx - 3, y + 1, z, cx + 3, y + 1, z, DreamBlocks.WAINSCOT);
                c.box(cx - 3, y + 2, z, cx + 3, y + 4, z, DreamBlocks.WALLPAPER);
                continue;
            }
            for (int s : new int[]{-1, 1}) {
                int x = cx + s * 3;
                Direction in = s > 0 ? Direction.EAST : Direction.WEST;
                c.put(x, y + 1, z, DreamBlocks.WAINSCOT);
                c.box(x, y + 2, z, x, y + 4, z, DreamBlocks.WALLPAPER);
                if (k == 2) {                                                                  // a room's door: some stand open, and there's only sky
                    c.box(x, y + 1, z, x, y + 2, z, Blocks.AIR);
                    double u = unit(bay, s, 501);
                    if (u < 0.38 && z > 6 && u >= 0.19) continue;                                 // (or there's no door in it at all)
                    c.door(x, y + 1, z, DreamBlocks.DOOR_WHITE, in);
                    if (u < 0.19 && z > 6) for (int h = 1; h <= 2; h++) c.put(x, y + h, z, c.get(x, y + h, z).getBlock() == DreamBlocks.DOOR_WHITE ? c.get(x, y + h, z).setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true) : c.get(x, y + h, z));
                } else if (k >= 5 && k <= 8) c.box(x, y + 2, z, x, y + 3, z, DreamBlocks.PANE);
                else if (k == 0 && unit(bay, s, 502) < 0.35 && z > 6) {                         // a little table with flowers
                    c.put(cx + s * 2, y + 1, z, slab(DreamBlocks.WOOD_SLAB, true));
                    c.put(cx + s * 2, y + 2, z, unit(bay, s, 503) < 0.5 ? DreamBlocks.POT_WHITE : DreamBlocks.POT_VIOLET);
                }
            }
            if (k == 4 || k == 9) c.put(cx, y + 5, z, DreamBlocks.LAMP);
        }
        slits(c, DreamLayout.SKYHALL, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
    }

    // ------------------------------------------------------------------ the Indoor Hills: a country in a room, its sky painted on

    private static final int[][] MOUNDS = {{-46, -40, 34, 13}, {34, -34, 30, 9}, {52, 30, 36, 15}, {-20, 24, 26, 7}, {-58, 48, 30, 12}, {8, 62, 26, 6}, {4, -6, 18, 4}};
    private static final int HOUSE_X = -20, HOUSE_Z = 24;

    static int mound(int a, int b) {
        double h = 0;
        for (int[] m : MOUNDS) {
            double d = Math.hypot(a - m[0], b - m[1]) / m[2];
            if (d < 1) h = Math.max(h, m[3] * (1 + Math.cos(Math.PI * d)) / 2);
        }
        double wall = Math.clamp((BIG - 3 - Math.max(Math.abs(a), Math.abs(b))) / 14., 0, 1);
        if (Math.max(Math.abs(a - HOUSE_X), Math.abs(b - HOUSE_Z)) <= 7) h = MOUNDS[3][3];             // the house's own flat top
        return (int) Math.round(h * wall);
    }

    private static Block painted(double u, double v, long salt) {
        return noise(u, v * 2.2, 15, salt) * 0.72 + noise(u, v * 2.2, 5, salt + 1) * 0.28 > 0.60 ? DreamBlocks.CLOUD_PAINT : DreamBlocks.SKY_PAINT;
    }

    private static void hills(DreamCanvas c, int cx) {
        if (!c.touches(cx - BIG - 1, -BIG - 8, cx + BIG + 1, BIG + 8)) return;
        int y = GROUND, top = y + BIG_HIGH;
        for (int x = Math.max(c.minX, cx - BIG); x <= Math.min(c.maxX, cx + BIG); x++)
            for (int z = Math.max(c.minZ, -BIG); z <= Math.min(c.maxZ, BIG); z++) {
                int a = x - cx;
                boolean ex = Math.abs(a) == BIG, ez = Math.abs(z) == BIG;
                c.box(x, y - 3, z, x, y - 1, z, DreamBlocks.STONE);
                // the ceiling: painted too, with square lamps in it, and a white cornice all round
                c.put(x, top, z, Math.floorMod(a, 23) <= 2 && Math.floorMod(z, 23) <= 2 ? DreamBlocks.LAMP : painted(a, z, 511));
                if (ex || ez) {
                    int along = ex ? z : a;
                    c.put(x, y, z, DreamBlocks.WAINSCOT);
                    for (int k = 1; k < BIG_HIGH; k++) c.put(x, y + k, z, k <= 1 ? DreamBlocks.WAINSCOT : k >= BIG_HIGH - 2 ? DreamBlocks.BEAM : painted(along + (ex ? 400 : 0) + (a + z > 0 ? 900 : 0), k, 513));
                    continue;
                }
                int h = mound(a, z);
                for (int k = 0; k <= h; k++) c.put(x, y + k, z, DreamBlocks.GRASS);
                if (Math.max(Math.abs(a), Math.abs(z)) == BIG - 1) {                              // a strip of bare floorboards where the grass stops short of the wall
                    c.put(x, y, z, DreamBlocks.OAK_FLOOR);
                    continue;
                }
                if (Math.floorMod(a, 7) == 3 && Math.floorMod(z, 7) == 3) c.put(x, y + h + 6, z, Blocks.LIGHT);      // (as bright as if the painted sky were real)
                double u = unit(x, z, 515), n = noise(x, z, 13, 516);
                boolean way = Math.abs(a - 24) <= 1 && z < -BIG + 14 || Math.abs(a + 20) <= 1 && z > BIG - 14;
                if (way) continue;
                if (u < 0.10 + 0.25 * n) c.put(x, y + h + 1, z, DreamBlocks.SHORT_GRASS);
                else if (u > 0.985) c.put(x, y + h + 1, z, u > 0.993 ? DreamBlocks.WILDFLOWER : DreamBlocks.CORNFLOWER);
            }
        int[][] trees = {{-52, -34}, {-40, -52}, {40, -40}, {60, 22}, {46, 44}, {-64, 56}, {18, 14}, {-4, -58}, {70, -70}, {-72, 6}, {14, 74}};
        for (int[] t : trees) DreamTree.draw(c, cx + t[0], y + mound(t[0], t[1]), t[1], 7);
        DreamOutdoors.house(c, new int[]{cx + HOUSE_X, HOUSE_Z, y + mound(HOUSE_X, HOUSE_Z), 3, 0, 0});
        slits(c, DreamLayout.INHILLS, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
    }

    // ------------------------------------------------------------------ the Glasshouse

    private static void glasshouse(DreamCanvas c, int cx) {
        if (!c.touches(cx - GLASS_WIDE - 1, -GLASS_LONG - 8, cx + GLASS_WIDE + 1, GLASS_LONG + 8)) return;
        int y = GROUND, N = 18;                                                                 // one house is 17 wide, with a wall between it and the next
        BlockState beamZ = DreamBlocks.BEAM.defaultBlockState();
        for (int x = Math.max(c.minX, cx - GLASS_WIDE); x <= Math.min(c.maxX, cx + GLASS_WIDE); x++)
            for (int z = Math.max(c.minZ, -GLASS_LONG); z <= Math.min(c.maxZ, GLASS_LONG); z++) {
                int a = x - cx + 9, i = Math.floorDiv(a, N), u = Math.floorMod(a, N), off = u - 9;     // u 0: the wall; off: from the middle path
                int bay = Math.floorDiv(z + 12, 24), k = Math.floorMod(z + 12, 24);
                boolean rib = Math.floorMod(z, 6) == 0, wall = u == 0, end = Math.abs(z) == GLASS_LONG, cross = k == 0 && !end;
                c.box(x, y - 2, z, x, y - 1, z, DreamBlocks.STONE);
                int roof = 6 + (wall ? 0 : Math.min(5, (9 - Math.abs(off)) * 5 / 8));
                boolean path = Math.abs(off) <= 1 || Math.abs(k - 12) <= 1;                             // down the middle, and across into the next
                c.put(x, y, z, path || wall ? DreamBlocks.FLOOR_GRAY : DreamBlocks.DIRT);
                boolean door = wall && Math.abs(k - 12) <= 1 && Math.abs(x - cx) != GLASS_WIDE;
                if (wall || end || cross) {
                    for (int h = 1; h < roof; h++) {
                        boolean open = door && h <= 3 || cross && Math.abs(off) <= 1 && !wall && h <= 3;
                        boolean frame = h == 1 || h == 4 || wall && rib || !wall && Math.floorMod(off, 4) == 0 && Math.abs(off) > 1;
                        if (open) continue;
                        c.put(x, y + h, z, frame ? DreamBlocks.BEAM : DreamBlocks.GLASS_MIST);
                    }
                }
                c.put(x, y + roof, z, rib || wall || off == 0 ? beamZ : DreamBlocks.GLASS_MIST.defaultBlockState());
                if (wall || end || cross) continue;
                if (!path) {
                    // raised beds, thick with flowers, one kind to a bed more or less
                    boolean rim = Math.abs(off) == 2 || Math.abs(k - 12) == 2 || k == 1 || k == 23;
                    double q = unit(x, z, 521), kind = unit(i * 2L + (off > 0 ? 1 : 0), bay * 2L + (k > 12 ? 1 : 0), 522);
                    if (rim) c.put(x, y + 1, z, slab(DreamBlocks.WHITE_SLAB, false));
                    else {
                        c.put(x, y + 1, z, DreamBlocks.GRASS);
                        Block f = kind < 0.17 ? DreamBlocks.POPPY : kind < 0.34 ? DreamBlocks.CORNFLOWER : kind < 0.5 ? DreamBlocks.WILDFLOWER : kind < 0.67 ? DreamBlocks.DREAMBLOOM
                                : kind < 0.84 ? DreamBlocks.MOONFLOWER : DreamBlocks.POPPY_BUSH;
                        if (q < 0.62) c.put(x, y + 2, z, f);
                        else if (q < 0.86) c.put(x, y + 2, z, DreamBlocks.TALL_GRASS);
                        else if (q > 0.985) c.box(x, y + 2, z, x, y + 3, z, DreamBlocks.LEAVES);
                    }
                }
                if (rib && !path && Math.abs(off) == 5 && unit(x, z, 523) < 0.5) c.box(x, y + roof - 1 - (int) (unit(x, z, 524) * 2), z, x, y + roof - 1, z, DreamBlocks.TRAILER);
                if (off == 0 && Math.floorMod(z, 12) == 6) {
                    c.put(x, y + roof - 1, z, DreamBlocks.ROPE);
                    c.put(x, y + roof - 2, z, DreamBlocks.HANGING_LAMP);
                }
            }
        for (DreamLayout.Slit s : DreamLayout.slits())
            if (s.area() == DreamLayout.GLASS) c.box(s.x() - 2, y + 1, s.z(), s.x() + 2, y + 4, s.z(), DreamBlocks.PLASTER);
        slits(c, DreamLayout.GLASS, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
    }

    // ------------------------------------------------------------------ the Empty Classroom

    private static void classroom(DreamCanvas c, int cx) {
        int y = GROUND, L = ROOMS * ROOM;
        if (!c.touches(cx - 8, -9, cx + 80, L + 9)) return;
        // the field, right outside the windows, rising a little and ending at the clouds
        for (int x = Math.max(c.minX, cx + 7); x <= Math.min(c.maxX, cx + 74); x++)
            for (int z = Math.max(c.minZ, 0); z <= Math.min(c.maxZ, L); z++) {
                int a = x - cx - 7;
                if (a > 58 + 8 * noise(z, 3, 12, 531)) continue;
                int h = (int) Math.round(Math.max(0, a - 14) * 0.13 * noise(x, z, 30, 532) * 2);
                c.box(x, y - 2, z, x, y - 1 + h, z, DreamBlocks.STONE);
                c.put(x, y + h, z, DreamBlocks.GRASS);
                double u = unit(x, z, 533), n = noise(x, z, 11, 534);
                if (u < 0.5 + 0.3 * n) c.put(x, y + h + 1, z, u < 0.3 ? DreamBlocks.TALL_GRASS : DreamBlocks.SHORT_GRASS);
                else if (u > 0.93) c.put(x, y + h + 1, z, n > 0.5 ? DreamBlocks.WILDFLOWER : DreamBlocks.CORNFLOWER);
            }
        for (int i = 0; i < ROOMS; i++) if (unit(i, 9, 535) < 0.3) DreamTree.draw(c, cx + 26 + (int) (unit(i, 9, 536) * 26), y, i * ROOM + 7, 7);
        for (int z = Math.max(c.minZ, 0); z <= Math.min(c.maxZ, L); z++) {
            int i = Math.min(ROOMS - 1, z / ROOM), k = z - i * ROOM;
            boolean wall = k == 0 || z == L;
            c.box(cx - 6, y - 1, z, cx + 6, y - 1, z, DreamBlocks.STONE);
            c.box(cx - 6, y, z, cx + 6, y, z, DreamBlocks.CLASS_FLOOR);
            c.box(cx - 6, y + 6, z, cx + 6, y + 6, z, DreamBlocks.CEILING);
            c.box(cx - 6, y + 1, z, cx - 6, y + 5, z, DreamBlocks.PLASTER_CREAM);
            c.box(cx + 6, y + 1, z, cx + 6, y + 5, z, DreamBlocks.PLASTER_CREAM);
            if (wall) {
                c.box(cx - 5, y + 1, z, cx + 5, y + 5, z, DreamBlocks.PLASTER_CREAM);
                if (z > 0 && z < L) {
                    c.clear(cx - 3, y + 1, z, cx - 3, y + 2, z);
                    c.door(cx - 3, y + 1, z, DreamBlocks.DOOR_WHITE, Direction.SOUTH);
                    c.box(cx, y + 2, z, cx + 4, y + 3, z, DreamBlocks.CHALKBOARD);                 // (from the next room it's the back of its cupboards)
                }
                continue;
            }
            if (k >= 2 && k <= 12 && k != 7) c.box(cx + 6, y + 2, z, cx + 6, y + 4, z, DreamBlocks.PANE);
            if (k == 7 && i % 4 == 0) {                                                       // now and then a door out to the field
                c.clear(cx + 6, y + 1, z, cx + 6, y + 2, z);
                c.door(cx + 6, y + 1, z, DreamBlocks.DOOR_WHITE, Direction.EAST);
                c.clear(cx + 7, y + 1, z, cx + 7, y + 2, z);
            }
            if (k >= 3 && k <= 11) {
                c.put(cx - 5, y + 1, z, facing(DreamBlocks.CUBBY, Direction.EAST));
                if (unit(z, 1, 537) < 0.25) c.put(cx - 5, y + 2, z, unit(z, 2, 537) < 0.5 ? DreamBlocks.POT_ORANGE : DreamBlocks.POT_FERN);
            }
            if (k == 4 || k == 10) for (int s : new int[]{-3, 3}) c.put(cx + s, y + 6, z, DreamBlocks.LAMP);
            // desks in rows, chairs behind them, all facing the board; the teacher's at the front
            if (k == 5 || k == 8 || k == 11) for (int x : new int[]{-1, 1, 3}) c.put(cx + x, y + 1, z, facing(DreamBlocks.DESK, Direction.NORTH));
            if (k == 6 || k == 9 || k == 12) for (int x : new int[]{-1, 1, 3}) {
                boolean odd = unit(cx + x, z, 538) < 0.12;                                       // one or two pushed out of line
                c.put(cx + x, y + 1, z, facing(DreamBlocks.CHAIR, odd ? Direction.from2DDataValue((int) (unit(x, z, 539) * 4)) : Direction.NORTH));
            }
            if (k == 2) {
                c.put(cx + 3, y + 1, z, facing(DreamBlocks.DESK, Direction.SOUTH));
                c.put(cx + 3, y + 2, z, DreamBlocks.POT_WHITE);
            }
            // paper stars on strings
            for (int x = cx - 4; x <= cx + 5; x++) {
                double u = unit(x, z, 540);
                if (u >= 0.17 || c.get(x, y + 6, z).getBlock() == DreamBlocks.LAMP) continue;
                c.put(x, y + 5, z, u < 0.05 ? DreamBlocks.ROPE : u < 0.11 ? DreamBlocks.STARS_YELLOW : DreamBlocks.STARS_BLUE);
                if (u < 0.05) c.put(x, y + 4, z, u < 0.025 ? DreamBlocks.STARS_YELLOW : DreamBlocks.STARS_BLUE);
            }
        }
        slits(c, DreamLayout.CLASS, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER_CREAM);
    }

    // ------------------------------------------------------------------ the Cloud Railway

    private static void railway(DreamCanvas c, int cx) {
        int y = DECK;
        if (!c.touches(cx - 12, -24, cx + 8, LINE + 24)) return;
        for (int z = Math.max(c.minZ, -12); z <= Math.min(c.maxZ, LINE + 12); z++) {
            c.box(cx - 2, y, z, cx + 2, y, z, DreamBlocks.PLASTER);
            c.put(cx - 2, y + 1, z, slab(DreamBlocks.WHITE_SLAB, false));
            c.put(cx + 2, y + 1, z, slab(DreamBlocks.WHITE_SLAB, false));
            for (int q = -1; q <= 1; q++) c.put(cx + q, y + 1, z, facing(DreamBlocks.RAILS, q < 0 ? Direction.WEST : q > 0 ? Direction.EAST : Direction.NORTH));
            // white arches down into the cloud
            int k = Math.floorMod(z, 14), d = Math.min(k, 14 - k), deep = d <= 1 ? 40 : d == 2 ? 6 : d == 3 ? 4 : d == 4 ? 3 : 2;
            c.box(cx - 1, y - deep, z, cx + 1, y - 1, z, DreamBlocks.PLASTER);
            if (Math.abs(z) == 12 && z < 0 || z == LINE + 12) c.box(cx - 2, y + 2, z, cx + 2, y + 2, z, DreamBlocks.BEAM);                  // the buffers
        }
        for (int s = 0; s <= LINE / STOP; s++) station(c, cx, s * STOP, s);
        for (DreamLayout.Slit s : DreamLayout.slits())
            if (s.area() == DreamLayout.RAIL) c.box(cx - 9, y + 1, s.z(), cx - 3, y + 6, s.z(), DreamBlocks.PLASTER);
        slits(c, DreamLayout.RAIL, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
    }

    /** An empty platform on the west side, its middle at z; its top is level with the carriages' floor. */
    private static void station(DreamCanvas c, int cx, int z, int n) {
        int y = DECK + 1, x0 = cx - 9, x1 = cx - 3;
        if (!c.touches(x0 - 1, z - 13, x1 + 1, z + 13)) return;
        c.box(x0, y - 1, z - 12, x1, y, z + 12, DreamBlocks.PLASTER);
        c.box(x1, y, z - 12, x1, y, z + 12, DreamBlocks.STRIPE);
        for (int d : new int[]{-9, 9}) for (int x : new int[]{x0 + 1, x1 - 1}) c.box(x, y - 41, z + d, x, y - 2, z + d, DreamBlocks.PLASTER);
        for (int d = -12; d <= 12; d++) if (Math.abs(d) < 12) c.put(x0, y + 1, z + d, DreamBlocks.RAILING);
        // the roof over it, on white posts
        for (int d : new int[]{-8, 0, 8}) {
            c.box(x0 + 1, y + 1, z + d, x0 + 1, y + 4, z + d, DreamBlocks.WHITE_POST);
            c.put(x0 + 3, y + 4, z + d + 2, DreamBlocks.HANGING_LAMP);
        }
        c.box(x0, y + 5, z - 10, x1 - 1, y + 5, z + 10, DreamBlocks.TRIM_BLUE);
        c.box(x0 + 1, y + 6, z - 9, x1 - 2, y + 6, z + 9, slab(DreamBlocks.WHITE_SLAB, false));
        // benches, a clockless board, flowers
        for (int d : new int[]{-5, -4, 4, 5}) c.put(x0 + 1, y + 1, z + d, stairs(DreamBlocks.WOOD_STAIRS, Direction.WEST, false));
        c.box(x0 + 1, y + 2, z - 1, x0 + 1, y + 3, z + 1, n % 2 == 0 ? DreamBlocks.PLASTER_BLUE : DreamBlocks.PLASTER_PINK);              // a sign with nothing on it
        c.put(x0 + 1, y + 1, z - 7, n % 2 == 0 ? DreamBlocks.POT_ORANGE : DreamBlocks.POT_BLUE);
        c.put(x0 + 1, y + 1, z + 7, DreamBlocks.POT_WHITE);
    }

    // ------------------------------------------------------------------ the Floating Houses

    /** The island at (i, j): {top, radius}, or null. The two middle rows are always all there, so everything on them can be reached. */
    private static int[] island(int i, int j) {
        if (Math.abs(i) > 4 || Math.abs(j) > 4 || i != 0 && j != 0 && unit(i, j, 551) > 0.62) return null;
        boolean firm = i == 0 && j == 0 || j == 0 && Math.abs(i) == 4;
        return new int[]{ISLAND + (firm ? 0 : (int) (unit(i, j, 552) * 5) - 2), firm ? 12 : 9 + (int) (unit(i, j, 553) * 4)};
    }

    private static void islands(DreamCanvas c, int cx) {
        for (int i = -4; i <= 4; i++)
            for (int j = -4; j <= 4; j++) {
                int[] m = island(i, j);
                int x = cx + i * APART, z = j * APART;
                if (m == null || !c.touches(x - 13, z - 13, x + APART, z + APART)) continue;
                land(c, x, z, m[0], m[1], i, j);
                int[] e = island(i + 1, j), s = island(i, j + 1);
                if (e != null) bridge(c, x, z, m, e, true);
                if (s != null) bridge(c, x, z, m, s, false);
            }
        for (DreamLayout.Slit s : DreamLayout.slits())
            if (s.area() == DreamLayout.FLOAT) c.box(s.x() - 3, s.y() - 1, s.z(), s.x() + 3, s.y() + 4, s.z(), DreamBlocks.PLASTER);
        slits(c, DreamLayout.FLOAT, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
    }

    private static void land(DreamCanvas c, int x, int z, int top, int r, int i, int j) {
        boolean firm = i == 0 && j == 0 || j == 0 && Math.abs(i) == 4;
        for (int xx = Math.max(c.minX, x - r); xx <= Math.min(c.maxX, x + r); xx++)
            for (int zz = Math.max(c.minZ, z - r); zz <= Math.min(c.maxZ, z + r); zz++) {
                int a = xx - x, b = zz - z;
                double d = Math.hypot(a, b) / (r + 0.4);
                boolean spur = Math.abs(a) <= 1 || Math.abs(b) <= 1;                              // (where the bridges start it always reaches the edge)
                if (d > 1 || d > 0.9 && !spur && unit(xx, zz, 554) < 0.4) continue;
                int deep = 1 + (int) ((1 - d * d) * r * 1.05 + 2.5 * noise(xx, zz, 4, 555));
                for (int k = 1; k <= deep; k++) c.put(xx, top - k, zz, k < 3 ? DreamBlocks.DIRT : DreamBlocks.STONE);
                c.put(xx, top, zz, DreamBlocks.GRASS);
                if (spur || firm && (Math.abs(b) < 8 && Math.abs(a) < 4)) continue;
                double u = unit(xx, zz, 556);
                if (u < 0.22) c.put(xx, top + 1, zz, DreamBlocks.SHORT_GRASS);
                else if (u > 0.95) c.put(xx, top + 1, zz, u > 0.975 ? DreamBlocks.WILDFLOWER : DreamBlocks.POPPY);
            }
        if (Math.abs(i) == 4 && j == 0) return;
        double u = unit(i, j, 557);
        if (i == 0 && j == 0 || u < 0.62) cottage(c, x + 5, z + 5, top, i, j);
        else DreamTree.draw(c, x + 5, top, z + 5, 7);
        if (unit(i, j, 558) < 0.4 || i == 0 && j == 0) {                                          // stairs up to a little island of its own
            int ux = x - r + 2, uz = z - 5, up = 7;
            for (int k = 0; k < up; k++) c.put(ux - k, top + 1 + k, uz, stairs(DreamBlocks.WOOD_STAIRS, Direction.WEST, false));
            int mx = ux - up - 3;
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) {
                double d = Math.hypot(a, b);
                if (d > 4.3) continue;
                for (int k = 1; k <= (int) (5 - d); k++) c.put(mx + a, top + up - k, uz + b, DreamBlocks.STONE);
                c.put(mx + a, top + up, uz + b, DreamBlocks.GRASS);
                if (d > 2 && a < 3 && unit(mx + a, uz + b, 559) < 0.5) c.put(mx + a, top + up + 1, uz + b, DreamBlocks.CORNFLOWER);
            }
            c.put(mx - 1, top + up + 1, uz, stairs(DreamBlocks.WOOD_STAIRS, Direction.WEST, false));          // a chair to look out from
        }
    }

    private static void cottage(DreamCanvas c, int x, int z, int y, int i, int j) {
        Block wall = new Block[]{DreamBlocks.PLASTER, DreamBlocks.PLASTER_BLUE, DreamBlocks.PLASTER_PINK, DreamBlocks.PLASTER_CREAM}[(int) (unit(i, j, 561) * 4)];
        boolean black = unit(i, j, 562) < 0.5;
        if (!c.touches(x - 4, z - 4, x + 4, z + 4)) return;
        c.box(x - 3, y - 2, z - 2, x + 3, y - 1, z + 2, DreamBlocks.STONE);
        DreamOutdoors.gable(c, x - 3, z - 2, x + 3, z + 2, y, 3, true, wall, DreamBlocks.OAK_FLOOR, black ? DreamBlocks.ROOF_STAIRS_BLACK : DreamBlocks.ROOF_STAIRS_GRAY, black ? DreamBlocks.ROOF_BLACK : DreamBlocks.ROOF_GRAY);
        c.clear(x - 4, y + 1, z - 3, x + 4, y + 1, z - 3);
        c.door(x, y + 1, z - 2, DreamBlocks.DOOR_WHITE, Direction.SOUTH);
        for (int d : new int[]{-2, 2}) c.put(x + d, y + 2, z - 2, DreamBlocks.PANE);
        for (int s : new int[]{-3, 3}) c.put(x + s, y + 2, z, DreamBlocks.PANE);
        c.put(x, y + 2, z + 2, DreamBlocks.PANE);
        c.put(x, y + 4, z, DreamBlocks.LAMP);
        c.put(x + 2, y + 1, z + 1, DreamBlocks.POT_FERN);
        c.box(x - 2, y + 1, z + 1, x - 1, y + 1, z + 1, slab(DreamBlocks.WHITE_SLAB, false));
        c.put(x - 3, y + 1, z - 3, DreamBlocks.POT_WHITE);
        c.put(x + 3, y + 1, z - 3, DreamBlocks.POT_VIOLET);
    }

    /** Boards on ropes from one island to the next, hanging a little in the middle. */
    private static void bridge(DreamCanvas c, int x, int z, int[] m, int[] n, boolean east) {
        int from = m[1] + 1, to = APART - n[1] - 1;
        for (int k = from; k <= to; k++) {
            double t = (k - from + 1.) / (to - from + 2);
            int h = (int) Math.round(2 * (m[0] + 1 + (n[0] - m[0]) * t - 0.9 * Math.sin(Math.PI * t)));                  // in half blocks: how high you stand
            int yy = Math.floorDiv(h - 1, 2);
            boolean upper = Math.floorMod(h - 1, 2) == 1;
            for (int w = -1; w <= 1; w++) c.put(east ? x + k : x + w, yy, east ? z + w : z + k, slab(DreamBlocks.WOOD_SLAB, upper));
            for (int w : new int[]{-2, 2}) {
                int bx = east ? x + k : x + w, bz = east ? z + w : z + k;
                c.put(bx, yy, bz, slab(DreamBlocks.WOOD_SLAB, true));
                c.put(bx, yy + 1, bz, DreamBlocks.WOOD_FENCE);
            }
        }
    }

    // ------------------------------------------------------------------ the Moon Garden

    public static final int MOON_R = 42, MOON_Z = 66, MOON_Y = 262;

    private static void moon(DreamCanvas c, int cx) {
        int y = GARDEN;
        for (int x = Math.max(c.minX, cx - GARDEN_R); x <= Math.min(c.maxX, cx + GARDEN_R); x++)
            for (int z = Math.max(c.minZ, -GARDEN_R); z <= Math.min(c.maxZ, GARDEN_R); z++) {
                int a = x - cx;
                double d = Math.hypot(a, z), out = d + 3 * noise(x, z, 9, 571);
                if (out > GARDEN_R) continue;
                int deep = 2 + (int) ((GARDEN_R - out) * 0.22 + 5 * noise(x, z, 8, 572));
                c.box(x, y - deep, z, x, y - 1, z, DreamBlocks.PLASTER);
                boolean path = Math.abs(a) <= 1 || Math.abs(z) <= 1 || Math.abs(d - 30) < 1.6 || Math.abs(d - 55) < 1.6;
                if (d < 13) {                                                                   // the round pool
                    if (d > 11.5) c.put(x, y, z, DreamBlocks.PLASTER);
                    else {
                        c.put(x, y - 1, z, DreamBlocks.MOON);
                        c.put(x, y, z, Blocks.WATER);
                    }
                    if (d > 11.5) c.put(x, y + 1, z, path && d > 11.5 ? slab(DreamBlocks.WHITE_SLAB, false) : slab(DreamBlocks.CREAM_SLAB, false));
                    continue;
                }
                c.put(x, y, z, path ? DreamBlocks.FLOOR_GRAY : DreamBlocks.MOON_TURF);
                if (path || d < 15) continue;
                boolean hedge = Math.abs(d - 42) < 1.2 && Math.floorMod((int) (Math.atan2(z, a) * 12), 9) > 1;
                if (hedge) {
                    c.box(x, y + 1, z, x, y + 2, z, DreamBlocks.WHITE_LEAVES);
                    continue;
                }
                double u = unit(x, z, 573), n = noise(x, z, 10, 574);
                if (n > 0.55 && u < 0.45) c.put(x, y + 1, z, DreamBlocks.MOONFLOWER);
                else if (u < 0.30) c.put(x, y + 1, z, DreamBlocks.WHITE_GRASS);
            }
        // round white trees, and posts with lamps where the paths cross the rings
        for (int k = 0; k < 12; k++) {
            double ang = (k + 0.5) * Math.PI / 6;
            int r = (k & 1) == 0 ? 22 : 48, tx = cx + (int) Math.round(Math.cos(ang) * r), tz = (int) Math.round(Math.sin(ang) * r), h = 4 + (int) (unit(k, 1, 575) * 3);
            if (!c.touches(tx - 4, tz - 4, tx + 4, tz + 4)) continue;
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) for (int q = -4; q <= 4; q++)
                if (Math.sqrt(a * a + b * b + q * q) <= 3.3 + 0.5 * unit(tx + a, tz + b, 576 + q)) c.put(tx + a, y + h + 2 + q, tz + b, DreamBlocks.WHITE_LEAVES);
            c.box(tx, y + 1, tz, tx, y + h, tz, DreamBlocks.WHITE_POST);
        }
        for (int r : new int[]{27, 33, 52, 58}) for (int s : new int[]{-1, 1}) for (int t : new int[]{-2, 2}) {
            c.put(cx + s * r, y + 1, t, DreamBlocks.WHITE_POST);
            c.put(cx + s * r, y + 2, t, DreamBlocks.POST_LAMP);
            c.put(cx + t, y + 1, s * r, DreamBlocks.WHITE_POST);
            c.put(cx + t, y + 2, s * r, DreamBlocks.POST_LAMP);
        }
        for (DreamLayout.Slit s : DreamLayout.slits())
            if (s.area() == DreamLayout.MOON) {
                c.box(cx - 3, y, s.z(), cx + 3, y + 5, s.z(), DreamBlocks.PLASTER);
                c.box(cx - 2, y, Math.min(s.z(), s.z() + s.dir() * 6), cx + 2, y, Math.max(s.z(), s.z() + s.dir() * 6), DreamBlocks.PLASTER);
            }
        slits(c, DreamLayout.MOON, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
        // and the moon itself, hanging in the day
        if (!c.touches(cx - MOON_R, MOON_Z - MOON_R, cx + MOON_R, MOON_Z + MOON_R)) return;
        for (int x = Math.max(c.minX, cx - MOON_R); x <= Math.min(c.maxX, cx + MOON_R); x++)
            for (int z = Math.max(c.minZ, MOON_Z - MOON_R); z <= Math.min(c.maxZ, MOON_Z + MOON_R); z++)
                for (int yy = MOON_Y - MOON_R; yy <= MOON_Y + MOON_R; yy++) {
                    double a = x - cx, b = z - MOON_Z, h = yy - MOON_Y, d = Math.sqrt(a * a + b * b + h * h);
                    if (d > MOON_R || d < MOON_R - 2) continue;
                    double sea = noise(a + h * 0.7, b - h * 0.6, 17, 577) * 0.7 + noise(a - h * 0.5, b + h * 0.8, 7, 578) * 0.3;
                    c.put(x, yy, z, sea > 0.56 ? DreamBlocks.MOON_DARK : DreamBlocks.MOON);
                }
    }

    // ------------------------------------------------------------------ the Staircase in the Clouds

    private static void staircase(DreamCanvas c, int cx) {
        int foot = STAIR_FOOT, top = STAIR_TOP;
        if (!c.touches(cx - 30, -30, cx + 30, 30)) return;
        // round and round, a slab higher at a time
        for (int x = Math.max(c.minX, cx - 11); x <= Math.min(c.maxX, cx + 11); x++)
            for (int z = Math.max(c.minZ, -11); z <= Math.min(c.maxZ, 11); z++) {
                double a = x - cx, d = Math.hypot(a, z);
                if (d < 7.4 || d > 10.9) continue;
                double turn = Math.atan2(z, a) / (Math.PI * 2);
                if (turn < 0) turn++;
                for (int n = 0; n < TURNS; n++) {
                    double t = Math.max(0, (turn * 56 - 3) / 53);                                    // (a flat bit at the start of every turn)
                    int h = 2 * (foot + 1 + n * RISE) + (int) Math.floor(t * RISE * 2 + 0.001);           // in half blocks: how high you stand
                    int yy = Math.floorDiv(h - 1, 2);
                    boolean upper = Math.floorMod(h - 1, 2) == 1;
                    c.put(x, yy, z, upper ? DreamBlocks.PLASTER.defaultBlockState() : slab(DreamBlocks.WHITE_SLAB, false));
                    c.put(x, yy - 1, z, upper ? slab(DreamBlocks.WHITE_SLAB, true) : DreamBlocks.PLASTER.defaultBlockState());
                }
            }
        // the foot of it, and the round top
        for (int x = Math.max(c.minX, cx - 14); x <= Math.min(c.maxX, cx + 14); x++)
            for (int z = Math.max(c.minZ, -14); z <= Math.min(c.maxZ, 14); z++) {
                int a = x - cx;
                if (Math.hypot(a - 9, z + 2) <= 4.4) c.box(x, foot - 1, z, x, foot, z, DreamBlocks.PLASTER);
                if (Math.hypot(a, z) <= 6 || Math.abs(z) <= 1 && a > 0 && a <= 11) c.box(x, top - 1, z, x, top, z, DreamBlocks.PLASTER);
            }
        // lone windows and doors beside the stairs, joined to nothing
        for (int k = 0; k < TURNS * 5; k++) {
            double ang = (k + 0.6) * Math.PI * 2 / 5 + 0.7 * unit(k, 1, 581), r = 13.5 + 5 * unit(k, 2, 581);
            int x = cx + (int) Math.round(Math.cos(ang) * r), z = (int) Math.round(Math.sin(ang) * r), y = foot + 3 + (int) ((k + 0.6) * RISE / 5. + 3 * unit(k, 3, 581));
            if (!c.touches(x - 2, z - 2, x + 2, z + 2)) continue;
            boolean alongX = Math.abs(Math.sin(ang)) > Math.abs(Math.cos(ang));                      // it faces the stairs
            boolean door = unit(k, 4, 581) < 0.45;
            for (int q = -1; q <= 1; q++) for (int h = 0; h <= 3; h++) c.put(alongX ? x + q : x, y + h, alongX ? z : z + q, DreamBlocks.BEAM);
            if (door) {
                Block paint = new Block[]{DreamBlocks.DOOR_BLUE, DreamBlocks.DOOR_WHITE, DreamBlocks.DOOR_YELLOW, DreamBlocks.DOOR_PINK}[(int) (unit(k, 5, 581) * 4)];
                c.door(x, y + 1, z, paint, alongX ? Math.sin(ang) > 0 ? Direction.SOUTH : Direction.NORTH : Math.cos(ang) > 0 ? Direction.EAST : Direction.WEST);
            } else c.box(x, y + 1, z, x, y + 2, z, DreamBlocks.PANE);
        }
        // clouds it winds up through
        for (int k = 0; k < 16; k++) {
            double ang = unit(k, 6, 581) * Math.PI * 2, r = 15 + 8 * unit(k, 7, 581), s = 3 + 3 * unit(k, 8, 581);
            double x = cx + Math.cos(ang) * r, z = Math.sin(ang) * r, y = foot + 8 + (k + unit(k, 9, 581)) * (top - foot - 10) / 16.;
            for (int xx = Math.max(c.minX, (int) (x - s * 2)); xx <= Math.min(c.maxX, (int) (x + s * 2)); xx++)
                for (int zz = Math.max(c.minZ, (int) (z - s * 2)); zz <= Math.min(c.maxZ, (int) (z + s * 2)); zz++)
                    for (int yy = (int) (y - s); yy <= y + s; yy++) {
                        double d = Math.hypot(Math.hypot((xx - x) / 1.7, (zz - z) / 1.7), (yy - y) * 1.6) / s;
                        if (d < 1) c.putIfAir(xx, yy, zz, (d < 0.62 ? DreamBlocks.CLOUD : DreamBlocks.MIST).defaultBlockState());
                    }
        }
        c.box(cx - 3, top, 3, cx + 3, top + 4, 3, DreamBlocks.PLASTER);
        c.box(cx + 6, foot, -4, cx + 12, foot + 4, -4, DreamBlocks.PLASTER);
        slits(c, DreamLayout.STAIRS, DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
    }
}
