package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.pools.Canvas.Area;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The ways between floors but for the plain stairs, painted. Every one has two columns of deck inside its walls on each of its floors, so whatever door leads to it, you can get round it. */
final class WayShapes {
    private WayShapes() {}

    private static final Direction E = Direction.EAST, W = Direction.WEST, S = Direction.SOUTH, N = Direction.NORTH;
    private static final BlockState AIR = Canvas.AIR, WATER = Canvas.WATER;

    private static BlockState curb() {
        return Canvas.slab(PoolStyle.COPING);
    }

    /** Two flights of sixteen steps, five or seven wide, and a landing; the stairwell's ceiling comes down with it. */
    static void grand(Canvas c) {
        int hi = c.top, lo = c.bottom, v0 = 4, v1 = c.d - 5;
        c.room(c.all(), hi, 6, 3, 7);
        c.room(c.all(), lo, 5, 3, 7);
        for (int u = 2; u <= 36; u++) {
            int k = u - 2, down = k < 16 ? k + 1 : k < 19 ? 16 : k - 2, y = hi - down;                // the height walked on
            boolean step = k < 16 || k >= 19;
            for (int v = v0 - 1; v <= v1 + 1; v++) {
                boolean wall = v < v0 || v > v1;
                if (wall) {
                    for (int q = Math.max(lo, y - 2); q <= y + 7; q++) if (q >= lo + 5 && q < hi || q < lo + 5 && y <= lo + 7 && q < y) c.set(u, q, v, (BlockState) null);
                    if (y + 6 < hi) c.set(u, hi - 1, v, (BlockState) null);
                    continue;
                }
                if (y <= lo + 7) c.fill(u, lo, v, u, y - 1, v, (BlockState) null);
                else c.fill(u, y - 4, v, u, y - 1, v, (BlockState) null);
                c.fill(u, y, v, u, Math.min(y + 6, hi + 5), v, AIR);
                if (step) c.set(u, y, v, c.stair(PoolStyle.TILE, W));
                if (!step && (v == v0 || v == v1)) c.set(u, y - 1, v, PoolStyle.COPING);
            }
            if (k % 5 == 2 && y + 7 < hi) c.set(u, y + 7, c.d / 2, c.lamp(3, Direction.DOWN));
        }
        Area hole = (u, v) -> u >= 2 && u <= 36 && v >= v0 && v <= v1 && c.open(u, hi - 1, v) || u == 2 && v >= v0 && v <= v1;
        c.parapet((u, v) -> !(u <= 1 && v >= v0 && v <= v1), hole, hi, curb());
        for (int v : new int[]{v0, v1}) for (int u = 4; u < 34; u += 3) for (int y = lo; y < hi; y++) if (c.open(u, y, v) && c.solid(u, y - 1, v)) {
            c.prop("grab_rail", u, y + 1, v, v == v0 ? S : N);
            break;
        }
    }

    /** Round a square well once, half a step up for every block along: a curb and a view down on the well's side, or a stream in a channel. */
    static void ramp(Canvas c) {
        int hi = c.top, lo = c.bottom, m = c.w - 1;
        Area well = Canvas.box(2, 2, m - 2, m - 2), eye = Canvas.box(6, 6, m - 6, m - 6);
        c.room(c.all(), lo, 5, 3, 7);
        c.room(c.all(), hi, 7, 0, 7);
        c.fill(well, lo, hi + 6, AIR);
        c.pool(Canvas.box(7, 7, m - 7, m - 7), lo, 3, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(7, 9, E, m - 17, lo, 3);
        c.glows(lo - 2, 5);
        c.lamps(eye, hi + 7, 0, 3);
        Canvas.Turn turn = (u, v) -> {
            int a = u - 2, b = v - 2, n = m - 4;                                                    // 0..n across the well; corners of three are flat
            int l = n - 5;                                                                         // along a side, between its corners
            if (b < 3 && a < n - 2) return a < 3 ? 0 : (a - 2.0) / l * 0.25;
            if (a > n - 3 && b < n - 2) return 0.25 + (b < 3 ? 0 : (b - 2.0) / l * 0.25);
            if (b > n - 3 && a > 2) return 0.5 + (a > n - 3 ? 0 : (n - 2.0 - a) / l * 0.25);
            return 0.75 + (b > n - 3 ? 0 : (n - 2.0 - b) / l * 0.25);
        };
        c.helix((u, v) -> well.in(u, v) && !Canvas.box(5, 5, m - 5, m - 5).in(u, v), (u, v) -> Canvas.box(4, 4, m - 4, m - 4).in(u, v) && !(u == 4 && v == 4), turn, lo, hi, hi - lo, PoolStyle.TILE);
        // at the bottom the first corner is where you step on; at the top the ramp ends beside it, a step under the deck
        c.parapet((u, v) -> !(u <= 2 && v <= 5) && !(u <= 5 && v <= 1), well, hi, curb());
        c.fill(2, hi - 1, 2, 4, hi - 1, 4, PoolStyle.TILE);
        c.set(4, hi, 4, curb());
        c.set(3, hi, 4, AIR);
    }

    /** A deep square pool; a pillar at its side, and a ladder up it, out of the water and through a round hole in the ceiling. */
    static void ladder(Canvas c) {
        int hi = c.top, lo = c.bottom;
        c.room(c.all(), lo, 6, 3, 6);
        c.room(c.all(), hi, 5, 3, 6);
        c.pool(Canvas.box(3, 3, 7, 7), lo, 5, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.fill(Canvas.oval(5, 6, 1.6, 1.6), lo + 6, hi - 1, AIR);
        c.fill(5, lo, 8, 5, hi - 1, 8, PoolStyle.TILE);
        c.ladder(5, lo - 5, hi - 1, 7, N);
        for (int y = lo + 9; y < hi - 2; y += 8) c.set(5, y, 4, c.lamp(2, S));
        c.glows(lo - 3, 4);
        c.prop("sign_deep", 5, lo + 2, 9, S);
        c.parapet((u, v) -> v < 8, Canvas.oval(5, 6, 1.6, 1.6), hi, curb());
    }

    /** From the deep end of one pool, down a shaft full of water with rungs in its side, and out at the bottom of another. Halfway there is a pocket of air. */
    static void plunge(Canvas c) {
        int hi = c.top, lo = c.bottom, mid = (hi + lo) / 2;
        c.room(c.all(), hi, 6, 3, 6);
        c.room(c.all(), lo, 6, 3, 6);
        c.fill(11, lo, 2, 16, lo + 5, 8, (BlockState) null);                                      // the shaft comes down through the lower room
        c.pool(Canvas.box(3, 3, 15, 7), hi, 4, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.pool(Canvas.box(3, 3, 9, 7), lo, 5, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.fill(13, lo - 5, 4, 15, hi - 5, 6, WATER);
        c.fill(10, lo - 5, 4, 12, lo - 3, 6, WATER);
        c.set(16, mid - 1, 5, WATER);
        c.set(17, mid - 1, 5, WATER);
        c.fill(17, mid, 5, 17, mid + 1, 5, AIR);
        c.set(17, mid + 2, 5, c.lamp(2, Direction.DOWN));
        c.ladder(14, lo - 4, hi - 5, 4, S);
        for (int y = lo; y < hi - 5; y += 6) c.glow(13, y, 5, E);
        c.glows(hi - 3, 4);
        c.glows(lo - 3, 4);
        c.steps(3, 4, E, 3, hi, 4);
        c.steps(3, 4, E, 3, lo, 5);
        c.prop("sign_deep", 12, hi + 2, 0, S);
    }

    /** A flume of bright plastic, inside its tube: down round three sides, and out over a pool. */
    static void slide(Canvas c) {
        int hi = c.top, lo = c.bottom;
        Block side = PoolBlocks.SLIDES.get(c.r.nextInt(4));
        c.room(c.all(), hi, 6, 1, 6);
        c.room(c.all(), lo, 9, 3, 6);
        c.pool(Canvas.box(6, 6, 12, 12), lo, 5, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.glows(lo - 3, 4);
        List<int[]> path = new ArrayList<>();                                                     // u, v, the way it goes
        for (int u = 4; u < 14; u++) path.add(new int[]{u, 4, E.get2DDataValue()});
        for (int v = 4; v < 14; v++) path.add(new int[]{14, v, S.get2DDataValue()});
        for (int u = 14; u > 9; u--) path.add(new int[]{u, 14, W.get2DDataValue()});
        path.add(new int[]{9, 14, N.get2DDataValue()});
        path.add(new int[]{9, 13, N.get2DDataValue()});
        run(c, path, hi - 1, side);
        for (int y = lo; y < hi; y++) for (int u = 8; u <= 10; u++) if (c.get(u, y, 12) != null && !c.wet(u, y, 12) && y >= lo) c.set(u, y, 12, AIR);
        int end = hi - 1 - (path.size() - 1);
        c.fill(9, end, 12, 9, end + 2, 12, AIR);
        // its mouth, in the upper deck
        c.fill(2, hi, 4, 3, hi + 2, 4, AIR);
        c.fill(4, hi, 4, 4, hi + 2, 4, AIR);
    }

    /** Lays a flume along a path, a block down at every step from height y: its tube, the way through, and the slope you slide on. */
    static void run(Canvas c, List<int[]> path, int y, Block side) {
        for (int k = 0; k < path.size(); k++) {
            int[] p = path.get(k);
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int q = -1; q <= 4; q++) {
                BlockState old = c.get(p[0] + a, y - k + q, p[1] + b);
                if (old == null || old.isAir()) c.set(p[0] + a, y - k + q, p[1] + b, side);
            }
        }
        for (int k = 0; k < path.size(); k++) c.fill(path.get(k)[0], y - k + 1, path.get(k)[1], path.get(k)[0], y - k + 3, path.get(k)[1], AIR);
        for (int k = 0; k < path.size(); k++) {
            int[] p = path.get(k);
            c.set(p[0], y - k, p[1], PoolStyle.SLIDE.defaultBlockState().setValue(PoolStyle.SlopeBlock.FACING, c.dir(Direction.from2DDataValue(p[2]).getOpposite())));
            c.set(p[0], y - k - 1, p[1], side);
        }
    }

    /** A square hole in the deck with a low wall round it, open on one side, over a pool deep enough to fall into. */
    static void drop(Canvas c) {
        int hi = c.top, lo = c.bottom;
        c.room(c.all(), hi, 6, 1, 6);
        c.room(c.all(), lo, 8, 3, 6);
        Area hole = Canvas.box(5, 5, 9, 9);
        c.fill(hole, lo, hi + 5, AIR);
        c.pool(Canvas.box(3, 3, 11, 11), lo, 8, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(3, 5, E, 3, lo, 5);
        c.glows(lo - 5, 4);
        c.parapet((u, v) -> !(u == 4 && v >= 6 && v <= 8), hole, hi, PoolStyle.TILE.defaultBlockState());
        c.fill(5, hi - 1, 7, 6, hi - 1, 7, PoolStyle.COPING);                                     // a tongue of deck to jump from
        for (int y = lo + 11; y < hi - 3; y += 8) for (int v : new int[]{4, 10}) c.set(7, y, v, c.lamp(2, v == 4 ? S : N));
    }

    /** A trough, a weir, and a sheet of falling water down a shaft into a basin. */
    static void waterfall(Canvas c) {
        int hi = c.top, lo = c.bottom, v0 = 4, v1 = c.d - 5;
        c.room(c.all(), hi, 6, 3, 6);
        c.room(c.all(), lo, 8, 3, 6);
        Area hole = Canvas.box(8, v0, 13, v1);
        c.fill(hole, lo, hi + 5, AIR);
        c.pool(Canvas.box(3, v0, 6, v1), hi, 2, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.pool(Canvas.box(5, 3, 15, c.d - 4), lo, 6, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(5, 5, E, 3, lo, 4);
        falls(c, 7, 8, v0, v1, hi, lo, E);
        c.parapet((u, v) -> u != 7 && !(u == 14 && v >= 6 && v <= 8), hole, hi, curb());
        for (int y = lo + 11; y < hi - 3; y += 8) c.set(14, y, c.d / 2, c.lamp(2, W));
    }

    /** Water over a weir at u, down the columns at u2 to the pool at the bottom: film, sheet and foam, none of it water. */
    static void falls(Canvas c, int weir, int u2, int v0, int v1, int hi, int lo, Direction out) {
        for (int v = v0; v <= v1; v++) {
            c.set(weir, hi - 1, v, PoolStyle.COPING);
            c.set(weir, hi, v, FloorBlocks.fall(FloorBlocks.Fall.Part.FILM));
            c.fill(u2, lo, v, u2, hi - 1, v, FloorBlocks.fall(FloorBlocks.Fall.Part.COLUMN));
            c.set(u2, hi, v, FloorBlocks.fall(FloorBlocks.Fall.Part.FILM));
            for (int k = 1; k <= 2; k++) if (c.open(u2 + out.getStepX() * k, lo, v) && c.wet(u2 + out.getStepX() * k, lo - 1, v)) c.set(u2 + out.getStepX() * k, lo, v, FloorBlocks.fall(FloorBlocks.Fall.Part.FOAM));
        }
    }

    /** A hatch in the deck, a ladder down to a low service space in the slab, pipes, a grate over the room below, and a ladder down to it. */
    static void crawl(Canvas c) {
        int hi = c.top, lo = c.bottom, y = hi - 7;
        c.room(c.all(), hi, 5, 3, 7);
        c.room(c.all(), lo, 5, 3, 7);
        c.fill(3, y, 3, c.w - 4, y + 1, c.d - 4, AIR);
        for (int u = 7; u < c.w - 7; u += 4) c.fill(u, y, 5, u, y + 1, c.d - 4, (BlockState) null);     // piers: the way winds past them
        c.fill(4, y + 2, 3, 4, hi - 1, 3, AIR);
        c.ladder(4, y, hi - 1, 3, S);
        int e = c.w - 5;
        c.fill(e, lo, c.d - 4, e, y - 1, c.d - 4, AIR);
        c.fill(e, lo, c.d - 3, e, y - 1, c.d - 3, PoolStyle.TILE);                                   // (what it hangs on)
        c.ladder(e, lo, y - 1, c.d - 4, N);
        int g = c.w / 2;
        c.fill(g - 1, lo + 5, 3, g + 1, y - 2, 4, AIR);                                                // light from the room below, through the grate
        for (int u = g - 1; u <= g + 1; u++) for (int v = 3; v <= 4; v++) c.set(u, y - 1, v, PoolProps.state("grating", c.dir(E), 0, false));
        for (int u = 3; u <= c.w - 4; u++) if (c.open(u, y + 1, c.d - 4) && u != e) c.set(u, y + 1, c.d - 4, PoolStyle.PIPE.defaultBlockState().setValue(PoolStyle.Pipe.AXIS, c.dir(E).getAxis()));
        c.set(3, y + 2, c.d / 2, c.lamp(3, Direction.DOWN));
        c.parapet((u, v) -> v != 4 || u != 4, Canvas.box(4, 3, 4, 3), hi, curb());
        c.prop("sign_staff", 6, hi + 1, 0, S);
    }

    /** Glass round a narrow well: a skylight at the top, still water at the bottom. */
    static void well(Canvas c) {
        int hi = c.top, lo = c.bottom;
        Area hole = Canvas.box(3, 3, 7, 7), glass = Canvas.box(2, 2, 8, 8);
        c.fill(hole, lo, hi + 9, AIR);
        for (int f = c.f.top; f <= c.f.bottom; f++) {
            int y = c.f.stack.walk(f);
            c.room(c.ring(2), y, 4, 3, 8);
            c.fill((u, v) -> glass.in(u, v) && !hole.in(u, v), y, y + 3, PoolStyle.GLASS);
        }
        c.fill(hole, hi + 10, hi + 10, c.lamp(0, Direction.DOWN));
        c.pool(hole, lo, 4, PoolStyle.POOL_FLOOR, null);
        c.glows(lo - 3, 4);
    }

    /** The lift's car and shaft, on each of its floors: steel inside, doors that open by hand, and the panel. */
    static void lift(Canvas c) {
        for (int f = c.f.top; f <= c.f.bottom; f++) {
            int y = c.f.stack.walk(f);
            c.room(c.all(), y, 4, 3, 6);
            car(c, y, f, true);
        }
    }

    static void car(Canvas c, int y, int mark, boolean works) {
        c.fill(3, y, 3, 7, y + 3, 7, PoolStyle.TILE);
        c.fill(3, y, 3, 7, y + 2, 3, FloorBlocks.STEEL);
        c.fill(4, y - 1, 4, 6, y - 1, 6, FloorBlocks.STEEL);
        c.fill(4, y, 4, 6, y + 2, 6, AIR);
        c.set(5, y + 3, 5, c.lamp(3, Direction.DOWN));
        c.fill(5, y, 3, 5, y + 1, 3, AIR);
        c.door(FloorBlocks.LIFT_DOOR, 5, y, 3, S);
        if (works) c.set(5, y + 1, 6, FloorBlocks.LIFT_PANEL.defaultBlockState().setValue(FloorBlocks.Plate.FACING, c.dir(N)));
        c.set(5, y + 2, 2, FloorBlocks.LIFT_SIGN.defaultBlockState().setValue(FloorBlocks.Plate.FACING, c.dir(N)).setValue(FloorBlocks.LiftSign.MARK, works ? mark : FloorBlocks.MARKS));
        c.set(7, y + 1, 2, FloorBlocks.LIFT_BUTTON.defaultBlockState().setValue(FloorBlocks.Plate.FACING, c.dir(N)));
    }
}
