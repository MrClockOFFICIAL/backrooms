package net.lal.backrooms.clock;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The tower in the middle of the town: 27 square and 150 tall. One stair winds up round the pendulum's shaft from the hall at the bottom to
 * the keeper's rooms, the clock room with the four faces seen from behind, the locked room behind the XII, and the bells. The wheels, the
 * pendulum and the hands turn, so the client draws them ({@code client/TownWorksRenderer}); everything that stands still is here.
 */
final class TownTower {
    private TownTower() {}

    static final int Y = TownPlan.Y, HALF = 13;
    /** Storey floors (where your feet are): the keeper's rooms, the clock room, the bells. The faces' middle, and how big they are. */
    static final int KEEPER = Y + 78, CLOCK = Y + 88, BELLS = Y + 122, FACE = Y + 105, RADIUS = 10, TOP = Y + 150;
    /** The locked room behind the XII: its floor. */
    static final int SECRET = FACE + 8;
    /** The second hand's axle in it, and the number its door answers to. */
    static final net.minecraft.core.BlockPos SPINDLE = new net.minecraft.core.BlockPos(0, SECRET, -10);
    static final int DOOR = -12;

    private static BlockState B(String n) { return TownCanvas.B(n); }

    static void draw(TownCanvas d) {
        if (!d.touches(-HALF - 4, -HALF - 4, HALF + 4, HALF + 4)) return;
        BlockState wall = B("ashlar"), pale = B("limestone"), brass = B("brass");
        for (int x = Math.max(d.minX, -HALF - 3); x <= Math.min(d.maxX, HALF + 3); x++) for (int z = Math.max(d.minZ, -HALF - 3); z <= Math.min(d.maxZ, HALF + 3); z++) {
            int q = Math.max(Math.abs(x), Math.abs(z)), lo = Math.min(Math.abs(x), Math.abs(z));
            if (q <= HALF) d.put(x, Y - 1, z, floor(x, z));
            if (q <= HALF && q > HALF - 2) for (int y = Y; y < BELLS + 14; y++) d.put(x, y, z, wall);
            // buttresses at the corners, set back twice on the way up
            if (lo >= HALF - 3 && q <= HALF + 2 && lo <= HALF + 2) {
                int up = q == HALF + 2 || lo == HALF + 2 ? 30 : q == HALF + 1 || lo == HALF + 1 ? 74 : 0;
                if (q > HALF) for (int y = Y; y < Y + up; y++) d.put(x, y, z, y == Y + up - 1 || (y - Y) % 15 == 0 ? pale : wall);
            }
            if (q <= HALF + 1 && lo < HALF - 3 && q > HALF) for (int y = Y; y < Y + 3; y++) d.put(x, y, z, B("basalt"));
            // string courses
            for (int y : new int[]{Y + 12, Y + 30, Y + 52, Y + 74, CLOCK + 2, BELLS - 2, BELLS + 13}) if (q == HALF + 1) d.put(x, y, z, TownCanvas.slab("limestone", y % 2 == 0));
        }
        floors(d);
        stair(d, 10, Y, 0, 3, KEEPER);
        stair(d, 6, KEEPER, 1, 3, BELLS);
        faces(d);
        openings(d);
        hall(d);
        keeper(d);
        clockRoom(d);
        bells(d);
        spire(d);
    }

    /** The hall's floor: a dial. */
    private static BlockState floor(int x, int z) {
        double r = TownPlan.far(x, z), a = TownPlan.dial(x, z);
        if (r > 9.5 && r <= 10.5) return B("brass");
        if (r > 6.5 && r < 9 && Math.abs((a + .5) % 1 - .5) < .1) return B("numeral");
        return r <= 9.5 ? B("marble") : B("basalt");
    }

    /** The three floors; the pendulum's rod comes through the keeper's in a railed hole. */
    private static void floors(TownCanvas d) {
        int in = HALF - 2;
        for (int y : new int[]{KEEPER, CLOCK, BELLS}) d.box(-in, y - 1, -in, in, y - 1, in, B(y == KEEPER ? "floorboards" : "iron"));
        d.clear(-1, KEEPER - 1, -1, 1, KEEPER - 1, 1);
        for (int k = -1; k <= 1; k++) {
            d.put(k, KEEPER, -2, rail(Direction.SOUTH));
            d.put(k, KEEPER, 2, rail(Direction.NORTH));
            d.put(-2, KEEPER, k, rail(Direction.EAST));
            d.put(2, KEEPER, k, rail(Direction.WEST));
        }
    }

    /**
     * A stair up inside the walls, three wide, turning clockwise: its middle line is a square {@code mid} from the axis. Each side climbs
     * eight and runs level the rest of the way; from {@code from} (a floor) up to {@code to} (a floor, which it breaks through).
     */
    private static void stair(TownCanvas d, int mid, int from, int first, int wide, int to) {
        Direction[] way = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
        int len = 2 * mid, climb = mid > 8 ? 8 : 6, side = first, y = from;
        BlockState stone = B(mid > 8 ? "limestone" : "iron");
        String stairs = mid > 8 ? "limestone" : "iron";
        while (y < to) {
            Direction w = way[side % 4], out = w.getCounterClockWise();
            int sx = -w.getStepX() * mid + out.getStepX() * mid, sz = -w.getStepZ() * mid + out.getStepZ() * mid, up = Math.min(climb, to - y);
            for (int k = -1; k <= len - 2; k++)
                for (int s = -1; s <= 1; s++) {
                    int x = sx + w.getStepX() * k + out.getStepX() * s, z = sz + w.getStepZ() * k + out.getStepZ() * s;
                    int step = k - 2, h = y + Math.max(0, Math.min(up, step + 1));
                    boolean climbing = step >= 0 && step < up;
                    if (climbing) d.put(x, h - 1, z, net.lal.backrooms.dreamworld.DreamCanvas.stairs(TownBlocks.get(stairs + "_stairs"), w, false));
                    else if (h - 1 >= from) d.put(x, h - 1, z, stone);
                    for (int a = h; a < h + 4; a++) if (d.in(x, z)) d.air(x, a, z);
                    if (s == -1 && h > from && (k > 1 && k < len - 2)) d.put(x - out.getStepX(), h, z - out.getStepZ(), rail(out.getOpposite()));
                }
            y += up;
            side++;
        }
        // where it comes out: the hole's edges railed by the floor's own drawing
    }

    private static BlockState rail(Direction side) { return TownBlocks.get("railing").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side); }

    /** The four faces: a disc of lit glass with a rim of brass and the marks for the hours; the numerals and the hands are drawn on it. */
    private static void faces(TownCanvas d) {
        for (int side = 0; side < 4; side++) for (int t = -RADIUS - 1; t <= RADIUS + 1; t++) for (int h = -RADIUS - 1; h <= RADIUS + 1; h++) {
            double r = Math.sqrt(t * t + h * h);
            if (r > RADIUS + 1.4) continue;
            for (int k = HALF - 1; k <= HALF; k++) {
                int x = side == 0 ? t : side == 1 ? k : side == 2 ? -t : -k, z = side == 0 ? -k : side == 1 ? t : side == 2 ? k : -t;
                boolean rim = r > RADIUS - .4;
                if (rim) d.put(x, FACE + h, z, B("brass"));
                else if (k == HALF) d.put(x, FACE + h, z, B("dial_glass"));
                else d.air(x, FACE + h, z);
            }
        }
    }

    private static void openings(TownCanvas d) {
        // doors north and south; tall windows up the shaft
        for (int m : new int[]{-1, 1}) {
            int z = m * HALF;
            for (int x = -2; x <= 2; x++) for (int y = Y; y < Y + 7; y++) for (int k = 0; k < 2; k++) {
                boolean arch = y - Y > 4 + (2 - Math.abs(x));
                if (!arch) d.air(x, y, z - m * k);
            }
            for (int x = -2; x <= 2; x++) for (int y = Y; y < Y + 3; y++) d.air(x, y, z + m);              // through the plinth
            for (int k = 0; k < 2; k++) for (int x = -2; x <= 2; x++) d.put(x, Y - 1, z - m * k, B("marble"));
            for (int x : new int[]{-3, 3}) for (int y = 0; y < 6; y++) d.put(x, Y + y, z + m, TownBlocks.COLUMN.defaultBlockState().setValue(TownBlocks.Column.PART, y == 0 ? 0 : y == 5 ? 2 : 1));
            for (int x = -4; x <= 4; x++) d.put(x, Y + 7, z + m, B("limestone"));
        }
        for (int y0 = Y + 15; y0 < KEEPER - 8; y0 += 11) for (int t : new int[]{-6, 0, 6}) for (int y = y0; y < y0 + 6; y++) for (int s = 0; s < 4; s++) {
            int x = s % 2 == 0 ? t : s == 1 ? HALF : -HALF, z = s % 2 == 1 ? t : s == 0 ? -HALF : HALF;
            Direction out = s == 0 ? Direction.NORTH : s == 1 ? Direction.EAST : s == 2 ? Direction.SOUTH : Direction.WEST;
            d.put(x, y, z, TownBlocks.get("steel_window").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out));
            d.air(x - out.getStepX(), y, z - out.getStepZ());
        }
        for (int s = 0; s < 4; s++) for (int t : new int[]{-6, -2, 2, 6}) for (int y = KEEPER + 1; y < KEEPER + 4; y++) {
            int x = s % 2 == 0 ? t : s == 1 ? HALF : -HALF, z = s % 2 == 1 ? t : s == 0 ? -HALF : HALF;
            Direction out = s == 0 ? Direction.NORTH : s == 1 ? Direction.EAST : s == 2 ? Direction.SOUTH : Direction.WEST;
            d.put(x, y, z, TownBlocks.get("steel_window").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out));
            d.air(x - out.getStepX(), y, z - out.getStepZ());
        }
    }

    private static void hall(TownCanvas d) {
        for (int s = 0; s < 4; s++) for (int t : new int[]{-5, 5}) d.put(s % 2 == 0 ? t : s == 1 ? 7 : -7, Y, s % 2 == 1 ? t : s == 0 ? -7 : 7, TownBlocks.any("home_bench").defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, s == 0 ? Direction.SOUTH : s == 1 ? Direction.WEST : s == 2 ? Direction.NORTH : Direction.EAST));
        for (int y = Y + 8; y < KEEPER - 4; y += 9) for (int s = 0; s < 4; s++) {
            Direction out = s == 0 ? Direction.NORTH : s == 1 ? Direction.EAST : s == 2 ? Direction.SOUTH : Direction.WEST;
            for (int t : new int[]{-9, 3}) d.put(s % 2 == 0 ? t : s == 1 ? 11 : -11, y, s % 2 == 1 ? t : s == 0 ? -11 : 11, TownBlocks.WALL_LAMP.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, out.getOpposite()));
        }
    }

    /** Where the keeper lives: one round of small rooms with no doors, in the way of nobody who climbs. */
    private static void keeper(TownCanvas d) {
        TownCanvas.Frame f = d.frame(0, KEEPER, 0, Direction.NORTH);
        f.prop("l94_bed", -10, 0, 9, Direction.NORTH);
        f.mark(TownCanvas.BED, "keeper", -10, 0, 9, Direction.NORTH);
        f.prop("home_wardrobe", -8, 0, 11, Direction.NORTH);
        f.prop("l94_nightstand", -9, 0, 11, Direction.NORTH);
        f.prop("lh_stove", 10, 0, 11, Direction.NORTH);
        f.prop("lh_sink_oak", 9, 0, 11, Direction.NORTH);
        f.prop("lh_counter_oak", 8, 0, 11, Direction.NORTH);
        f.prop("home_octagonal_table", 7, 0, 8, Direction.NORTH);
        f.prop("dream_chair", 7, 0, 9, Direction.NORTH);
        f.mark(TownCanvas.SEAT, "keeper", 7, 0, 9, Direction.NORTH);
        f.prop("lh_armchair_brown", -4, 0, 10, Direction.NORTH);
        for (int k = 0; k < 4; k++) f.prop("home_bookshelf", -2 + k, 0, 11, Direction.NORTH);
        f.prop("fisher_mill_workbench", 11, 0, -4, Direction.WEST);
        f.prop("fisher_mill_workbench", 11, 0, -5, Direction.WEST);
        f.mark(TownCanvas.WORK, "keeper", 10, 0, -4, Direction.EAST);
        f.mark(TownCanvas.DOOR, "", 0, 0, 0, Direction.SOUTH);
        for (int u : new int[]{-8, 0, 8}) for (int v : new int[]{-9, 9}) f.ceilingLamp(u, 8, v);
    }

    /** A gallery round the faces, and the way into the room behind the XII: a ladder, and a door that is always locked. */
    private static void clockRoom(TownCanvas d) {
        TownCanvas.Frame f = d.frame(0, 0, 0, Direction.NORTH);
        // the room: seven wide, over the top of the north face
        f.box(-4, SECRET - 1, -11, 4, SECRET - 1, -8, "brass_dark");
        f.walls(-4, SECRET, -11, 4, SECRET + 3, -8, B("brass_dark"));
        f.box(-4, SECRET + 4, -11, 4, SECRET + 4, -8, "brass_dark");
        f.clear(-3, SECRET, -11, 3, SECRET + 1, -11);
        f.door(3, SECRET, -8, "steel", Direction.NORTH, true, true);
        f.box(2, SECRET - 1, -7, 4, SECRET - 1, -7, "brass_dark");
        BlockState ladder = TownBlocks.get("brass_ladder").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        for (int y = CLOCK; y < SECRET; y++) { f.set(5, y, -7, "brass_dark"); f.set(4, y, -7, ladder); }
        f.set(4, SECRET - 1, -7, ladder);
        f.prop("dream_desk", -2, SECRET, -9, Direction.SOUTH);
        d.put(SPINDLE.getX(), SPINDLE.getY(), SPINDLE.getZ(), TownWorks.SPINDLE.defaultBlockState());
        for (int k : new int[]{-3, 1}) d.put(k, SECRET, -9, ClockBlocks.PAPER.defaultBlockState());
        for (int u : new int[]{-9, 9}) for (int v : new int[]{-9, 9}) { f.wallLamp(u, CLOCK + 4, v < 0 ? -11 : 11, v < 0 ? Direction.SOUTH : Direction.NORTH); }
    }

    private static void bells(TownCanvas d) {
        // open arches on every side, and the balcony outside them
        for (int s = 0; s < 4; s++) for (int t = -8; t <= 8; t++) {
            int b = Math.floorMod(t + 8, 6);
            boolean pier = b == 5;
            for (int y = BELLS; y < BELLS + 9; y++) for (int k = HALF - 1; k <= HALF; k++) {
                int x = s % 2 == 0 ? t : s == 1 ? k : -k, z = s % 2 == 1 ? t : s == 0 ? -k : k;
                if (!pier && y - BELLS < 7 + (b == 2 ? 1 : 0)) d.air(x, y, z);
            }
        }
        for (int x = -HALF - 3; x <= HALF + 3; x++) for (int z = -HALF - 3; z <= HALF + 3; z++) {
            int q = Math.max(Math.abs(x), Math.abs(z));
            if (q > HALF) d.put(x, BELLS - 1, z, B("limestone"));
            if (q == HALF + 1) d.put(x, BELLS - 2, z, B("limestone"));
            if (q == HALF + 3) d.put(x, BELLS, z, rail(Math.abs(x) == q ? x < 0 ? Direction.EAST : Direction.WEST : z < 0 ? Direction.SOUTH : Direction.NORTH));
        }
        for (int x = -11; x <= 11; x++) for (int s : new int[]{-1, 1}) { d.put(x, BELLS + 11, s * 4, B("dark_boards")); }
        for (int k : new int[]{-7, 0, 7}) bell(d, k, BELLS + 10, k == 0 ? 3 : 2);
    }

    private static void bell(TownCanvas d, int x, int top, int r) {
        d.box(x, top + 1, -4, x, top + 1, 4, B("iron"));
        for (int k = 0; k < r * 2; k++) {
            double q = r * (.45 + .55 * Math.pow(k / (double) (r * 2 - 1), 1.6));
            for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
                double e = Math.sqrt(a * a + b * b);
                if (e <= q + .3 && (e > q - .8 || k == 0)) d.put(x + a, top - k, b, B(k == r * 2 - 1 ? "brass" : "brass_dark"));
            }
        }
        d.put(x, top - r * 2, 0, B("iron"));
    }

    private static void spire(TownCanvas d) {
        int y0 = BELLS + 14;
        for (int k = 0; y0 + k < TOP + 6; k++) {
            int q = HALF + 1 - k;
            if (q < 0) break;
            for (int x = -q; x <= q; x++) for (int z = -q; z <= q; z++) {
                int e = Math.max(Math.abs(x), Math.abs(z));
                if (e == q || k == 0) d.put(x, y0 + k, z, B("copper"));
            }
        }
        for (int k = 0; k < 8; k++) d.put(0, y0 + HALF + 1 + k, 0, B(k == 3 ? "brass" : "iron"));
        for (int a = -2; a <= 2; a++) d.put(a, y0 + HALF + 7, 0, B("brass"));                       // the bar on top: one of them
    }
}
