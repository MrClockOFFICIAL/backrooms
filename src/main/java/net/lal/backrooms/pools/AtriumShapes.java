package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.pools.Canvas.Area;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The atriums and tall halls: voids through two to six floors, with a gallery round them on each [BRIEF 23 Dec, 3 and 4a]. */
final class AtriumShapes {
    private AtriumShapes() {}

    private static final Direction E = Direction.EAST, W = Direction.WEST, S = Direction.SOUTH, N = Direction.NORTH;
    private static final BlockState AIR = Canvas.AIR, WATER = Canvas.WATER;

    private static BlockState wall() {
        return PoolStyle.TILE.defaultBlockState();
    }

    private static BlockState glass() {
        return PoolStyle.GLASS.defaultBlockState();
    }

    /** How far over the top gallery the void goes on: high under the roof, less elsewhere. */
    private static int crown(Canvas c) {
        return c.f.top == 0 ? 22 : 13;
    }

    /** The bottom of an atrium: water to its edge, less this much. */
    private static int deep(Canvas c, int at) {
        return c.f.bottom == c.f.stack.count - 1 ? at + 8 : Math.min(12, at);
    }

    /** Lamps on the walls of the void between the galleries, one to a side, dimmer the further down. */
    private static void sconces(Canvas c, Area hole) {
        for (int y : c.decks()) if (y != c.bottom) for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) {
            if (hole.in(u, v) || c.get(u, y - 9, v) != null || (u + v) % 6 != 0) continue;
            for (Direction q : Direction.Plane.HORIZONTAL) if (hole.in(u + q.getStepX(), v + q.getStepZ()) && c.open(u + q.getStepX(), y - 9, v + q.getStepZ())) {
                c.set(u, y - 9, v, c.lamp(2, q));
                break;
            }
        }
    }

    // ------------------------------------------------------------------ the plain atrium

    /** Square, round, oval, eight-sided, or two of them run together; a ramp winding down its edge or a round stair in the middle with bridges to it. */
    static void atrium(Canvas c) {
        double cu = (c.w - 1) / 2.0, cv = (c.d - 1) / 2.0, ru = cu - 3, rv = cv - 3;
        int form = c.r.nextInt(5);
        boolean round = form == 1 || form == 2;
        double k = Math.min(ru, rv);
        Area hole = switch (form) {
            case 0 -> Canvas.box(4, 4, c.w - 5, c.d - 5);
            case 1 -> Canvas.oval(cu, cv, k, k);
            case 2 -> Canvas.oval(cu, cv, ru, rv);
            case 3 -> (u, v) -> Math.abs(u - cu) <= ru && Math.abs(v - cv) <= rv && Math.abs(u - cu) / ru + Math.abs(v - cv) / rv <= 1.45;
            default -> {
                Area a = Canvas.oval(cu - ru * .25, cv - rv * .2, ru * .75, rv * .8), b = Canvas.box((int) cu, (int) cv - 2, c.w - 5, c.d - 5);
                yield (u, v) -> a.in(u, v) || b.in(u, v);
            }
        };
        double hu = form == 1 ? k : ru, hv = form == 1 ? k : rv;
        boolean winding = round && Math.min(hu, hv) >= 11.5;
        int crown = crown(c);
        c.galleries(hole, 5, crown);
        c.crown(hole, c.top + crown);
        // the bottom
        int foot = c.r.nextInt(4);
        Area pool = winding ? Canvas.oval(cu, cv, hu - 5.5, hv - 5.5) : inset(hole, 2);
        if (!winding) {
            Area in = pool;
            pool = (u, v) -> in.in(u, v) && Math.max(Math.abs(u - (int) cu), Math.abs(v - (int) cv)) > 5;
        }
        if (foot == 1) mosaic(c, inset(hole, 1), c.r.nextInt(4));
        else {
            int depth = deep(c, foot == 2 ? 3 : 7);
            c.pool(pool, c.bottom, depth, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
            c.glows(c.bottom - 2, 6);
            ladders(c, c.bottom);
        }
        // how you get down
        if (winding) {
            Area band = (u, v) -> hole.in(u, v) && !Canvas.oval(cu, cv, hu - 4, hv - 4).in(u, v), curb = (u, v) -> !Canvas.oval(cu, cv, hu - 2.7, hv - 2.7).in(u, v) ? false : true;
            for (int k2 = 0; k2 + 1 < c.decks().length; k2++) c.helix(band, curb, (u, v) -> (Math.atan2(v - cv, u - cu) / (2 * Math.PI) + 1) % 1, c.decks()[k2 + 1], c.decks()[k2], 32, PoolStyle.TILE);
        } else {
            int mu = (int) cu, mv = (int) cv;
            c.tower(mu, mv, c.bottom, c.top, c.r.nextBoolean());
            for (int y : c.decks()) if (y != c.bottom) landing(c, hole, mu, mv, y, c.r.nextInt(2));
        }
        // light on long cables, and water from under the galleries into the pool
        for (int n = 0; n < 6; n++) {
            int u = 5 + c.r.nextInt(c.w - 10), v = 5 + c.r.nextInt(c.d - 10);
            if (inset(hole, winding ? 6 : 2).in(u, v)) c.hang(u, c.bottom + 9 + c.r.nextInt(Math.max(1, c.top - c.bottom - 6)), v, c.top + crown);
        }
        if (foot != 1 && !winding) spouts(c, hole, pool);
        sconces(c, hole);
        c.rails(hole, c.r.nextBoolean() ? wall() : glass());
        if (foot == 3) arches(c, hole);
    }

    /** What is left of an area when it is drawn in by so many columns. */
    static Area inset(Area a, int n) {
        return (u, v) -> {
            for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) if (!a.in(u + i, v + j)) return false;
            return true;
        };
    }

    /** Chrome ladders out of a pool, in the middle of its first and last sides. */
    static void ladders(Canvas c, int y) {
        int n = 0;
        for (int v = 0; v < c.d && n < 2; v += 1) for (int u = c.w / 2 + 6; u < c.w - 2; u++)
            if (c.wet(u, y - 1, v) && !c.wet(u, y - 1, v - 1) && c.solid(u, y - 1, v - 1) && (v < c.d / 3 && n == 0 || v > c.d / 2 && n == 1)) {
                int q = y - 1;
                while (c.wet(u, q - 1, v) && c.solid(u, q - 1, v - 1) && q > y - 5) q--;
                c.ladder(u, q, y - 1, v, S);
                n++;
                break;
            }
    }

    /** A platform round the stair at a floor's height, and bridges from it to the gallery: along and across, or only one way. */
    private static void landing(Canvas c, Area hole, int cu, int cv, int y, int way) {
        Area stair = Canvas.box(cu - 3, cv - 3, cu + 3, cv + 3), plate = (u, v) -> Canvas.box(cu - 5, cv - 5, cu + 5, cv + 5).in(u, v) && !stair.in(u, v);
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) {
            if (!hole.in(u, v) || stair.in(u, v)) continue;
            boolean on = plate.in(u, v) || Math.abs(v - cv) <= 2 && (way == 0 || u < cu) || Math.abs(u - cu) <= 2 && (way == 1 || v < cv);
            if (!on) continue;
            c.set(u, y - 1, v, PoolStyle.TILE);
            c.set(u, y - 2, v, PoolStyle.TILE);
        }
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) {                              // a curb wherever it ends in the air
            if (!hole.in(u, v) || stair.in(u, v) || !c.open(u, y, v) || !c.solid(u, y - 1, v)) continue;
            for (Direction q : Direction.Plane.HORIZONTAL) if (hole.in(u + q.getStepX(), v + q.getStepZ()) && !stair.in(u + q.getStepX(), v + q.getStepZ()) && c.open(u + q.getStepX(), y - 1, v + q.getStepZ())) {
                c.set(u, y, v, Canvas.slab(PoolStyle.COPING));
                break;
            }
        }
    }

    /** Water out of the wall just under a gallery, three across, all the way down into the pool. */
    private static void spouts(Canvas c, Area hole, Area pool) {
        int left = 1 + c.r.nextInt(3);
        for (int t = 0; t < 60 && left > 0; t++) {
            int u = 5 + c.r.nextInt(c.w - 10), y = c.decks()[c.r.nextInt(c.decks().length - 1)] - 3;
            for (int v = 1; v < c.d - 1; v++) {
                if (!hole.in(u, v) || !hole.in(u - 1, v) || !hole.in(u + 1, v)) continue;
                boolean good = true;
                for (int i = -1; i <= 1; i++) {
                    good &= !hole.in(u + i, v - 1);
                    for (int q = c.bottom; q <= y; q++) good &= c.open(u + i, q, v);
                }
                if (!good) break;
                for (int i = -1; i <= 1; i++) {
                    for (int j = 0; j < 3; j++) if (!c.wet(u + i, c.bottom - 1, v + j)) for (int q = 1; q <= 3; q++) c.set(u + i, c.bottom - q, v + j, WATER);
                    c.set(u + i, c.bottom - 4, v, c.wet(u + i, c.bottom - 4, v) ? WATER : PoolStyle.POOL_FLOOR.defaultBlockState());
                    c.fall(u + i, y, v);
                    c.foam(u + i, c.bottom, v + 1);
                    c.set(u + i, y + 1, v, PoolStyle.COPING);
                }
                left--;
                break;
            }
        }
    }

    /** The ring of lit arches round the foot of a dark pool [the author's fifth picture]. */
    private static void arches(Canvas c, Area hole) {
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) {
            if (hole.in(u, v)) continue;
            boolean by = false;
            for (Direction q : Direction.Plane.HORIZONTAL) by |= hole.in(u + q.getStepX(), v + q.getStepZ());
            if (!by) continue;
            if (Math.floorMod(u, 5) == 2 && Math.floorMod(v, 5) == 2 || Math.floorMod(u, 5) == 2 && !hole.in(u - 1, v) && !hole.in(u + 1, v) || Math.floorMod(v, 5) == 2 && !hole.in(u, v - 1) && !hole.in(u, v + 1))
                c.fill(u, c.bottom, v, u, c.bottom + 4, v, PoolStyle.plan(PoolStyle.Plan.COLUMN_FAT));
            else {
                c.set(u, c.bottom + 4, v, wall());
                if (c.open(u, c.bottom + 3, v)) for (Direction q : Direction.Plane.HORIZONTAL) if (hole.in(u + q.getStepX(), v + q.getStepZ())) c.set(u, c.bottom + 4, v, c.lamp(3, Direction.DOWN));
            }
        }
    }

    // ------------------------------------------------------------------ the mosaic

    /** A picture in coloured tile on the floor of a void: a sun, a wave, an eye, a fish. Only from above can you see what it is. */
    static void mosaic(Canvas c, Area in, int what) {
        double cu = (c.w - 1) / 2.0, cv = (c.d - 1) / 2.0, k = Math.min(cu, cv) - 4;
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) {
            if (!in.in(u, v)) continue;
            double x = (u - cu) / k, y = (v - cv) / k, q = Math.hypot(x, y), a = Math.atan2(y, x);
            Block b = switch (what) {
                case 0 -> q < .34 ? FloorBlocks.YELLOW : q < .42 ? FloorBlocks.ORANGE : q < .95 && Math.cos(a * 12) > (q - .42) * 1.7 - .1 ? (Math.cos(a * 6) > 0 ? FloorBlocks.YELLOW : FloorBlocks.ORANGE) : q < 1.02 ? FloorBlocks.MOSAIC : FloorBlocks.WHITE;
                case 1 -> {
                    double h = y - .34 * Math.sin(x * 4.2) * (1 - .2 * x);
                    yield Math.hypot(x - .55, y + .62) < .24 ? FloorBlocks.RED : h > .5 ? FloorBlocks.NAVY : h > .16 ? FloorBlocks.MOSAIC : h > .04 ? FloorBlocks.WHITE : h > -.04 ? FloorBlocks.MOSAIC : FloorBlocks.WHITE;
                }
                case 2 -> {
                    double lid = .62 * Math.cos(Math.clamp(x, -1, 1) * Math.PI / 2), e = Math.abs(y) - lid;
                    yield Math.abs(x) > 1 || e > .1 ? FloorBlocks.WHITE : e > -.02 ? FloorBlocks.NAVY : q < .16 ? FloorBlocks.BLACK : q < .44 ? (q > .38 ? FloorBlocks.NAVY : FloorBlocks.MOSAIC) : FloorBlocks.WHITE;
                }
                default -> {
                    double e = (x + .15) * (x + .15) / .42 + y * y / .17;
                    boolean tail = x > .4 && x < .92 && Math.abs(y) < (x - .38) * .85;
                    yield Math.hypot(x + .5, y + .1) < .07 ? FloorBlocks.BLACK : e < 1 ? (Math.sin(x * 16) > .55 ? FloorBlocks.YELLOW : FloorBlocks.ORANGE) : tail ? FloorBlocks.RED : Math.sin(y * 13 + Math.sin(x * 5)) > .75 ? FloorBlocks.MOSAIC : FloorBlocks.WHITE;
                }
            };
            c.set(u, c.bottom - 1, v, b);
        }
    }

    static void mosaicAtrium(Canvas c) {
        Area hole = Canvas.box(4, 4, c.w - 5, c.d - 5);
        int crown = crown(c);
        c.galleries(hole, 6, crown);
        c.crown(hole, c.top + crown);
        mosaic(c, hole, c.r.nextInt(4));
        for (int u : new int[]{4, c.w - 5}) for (int v : new int[]{4, c.d - 5}) c.fill(u, c.bottom, v, u, c.top + crown - 1, v, PoolStyle.plan(PoolStyle.Plan.COLUMN_FAT));
        sconces(c, hole);
        c.rails(hole, glass());
    }

    // ------------------------------------------------------------------ the ones with names

    /** Platforms at one, three, five and ten over a very deep pool, and one from every gallery. */
    static void diving(Canvas c) {
        Area hole = Canvas.box(4, 4, c.w - 5, c.d - 5);
        int crown = crown(c), lo = c.bottom;
        c.galleries(hole, 5, crown);
        c.crown(hole, c.top + crown);
        c.fill((u, v) -> v == 2 || v == 3, lo, lo + 12, AIR);                                     // (room over the ladders)
        c.pool(inset(hole, 1), lo, deep(c, 12), PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.glows(lo - 3, 5);
        c.glows(lo - 9, 5);
        ladders(c, lo);
        int[] high = {1, 3, 5, 10};
        for (int k = 0; k < 4; k++) {
            int u = 6 + k * 6, y = lo + high[k];
            c.fill(u - 1, lo, 4, u + 1, y - 1, 5, PoolStyle.TILE);
            c.fill(u - 1, y - 1, 4, u + 1, y - 1, 7, PoolStyle.TILE);
            if (high[k] > 1) c.ladder(u, lo, y - 1, 3, N);
            else c.set(u, lo, 3, c.stair(PoolStyle.TILE, S));
            board(c, u, y, 8, S);
        }
        int n = 0;
        for (int y : c.decks()) if (y != lo) {
            boolean west = n++ % 2 == 0;
            int m = c.d / 2, u = west ? 4 : c.w - 5;
            c.fill(west ? u : u - 3, y - 1, m - 1, west ? u + 3 : u, y - 1, m + 1, PoolStyle.TILE);
            board(c, west ? u + 4 : u - 4, y, m, west ? E : W);
        }
        sconces(c, hole);
        c.rails(hole, wall());
        for (int y : c.decks()) c.prop("sign_dive", c.w / 2, y + 2, 0, S);
    }

    /** A diving board, two blocks of it, off the edge of a platform. */
    private static void board(Canvas c, int u, int y, int v, Direction out) {
        for (int k = 0; k < 2; k++) c.set(u + out.getStepX() * k, y - 1, v + out.getStepZ() * k, FloorBlocks.BOARD.defaultBlockState().setValue(FloorBlocks.Board.FACING, c.dir(out)).setValue(FloorBlocks.Board.TIP, k == 1));
    }

    /** Pools stepping down from floor to floor, each over its weir into the next, and steps beside them. */
    static void cascade(Canvas c) {
        int hi = c.top, lo = c.bottom, run = hi - lo, crown = crown(c), v0 = 9, v1 = c.d - 5;
        Area hole = Canvas.box(3, 3, c.w - 4, c.d - 4);
        c.galleries(hole, 5, crown);
        c.crown(hole, hi + crown);
        for (int u = 3; u < 3 + run; u++) {
            int down = u - 3, k = down / 8, t = hi - 8 * k;                                            // the terrace's own height
            for (int v = 3; v <= c.d - 4; v++) {
                boolean lane = v <= 6;
                int y = lane ? hi - down - 1 : t;
                c.fill(u, lo, v, u, y - 1, v, (BlockState) null);
                if (lane) c.set(u, y, v, c.stair(PoolStyle.TILE, W));
                else if (v >= v0 && v <= v1 && down % 8 != 7) c.fill(u, t - 2, v, u, t - 1, v, WATER);
            }
            if (down % 8 == 7) for (int v = v0; v <= v1; v++) {
                c.set(u, t - 1, v, PoolStyle.COPING);
                c.set(u, t, v, FloorBlocks.fall(FloorBlocks.Fall.Part.FILM));
                c.fill(u + 1, t - 8, v, u + 1, t - 1, v, FloorBlocks.fall(FloorBlocks.Fall.Part.COLUMN));
                c.set(u + 1, t, v, FloorBlocks.fall(FloorBlocks.Fall.Part.FILM));
            }
            if (down % 8 == 4) c.set(u, t - 1, 7, c.lamp(2, N));
        }
        int end = 3 + run;
        c.pool(Canvas.box(end, v0, c.w - 5, v1), lo, 4, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        for (int u = 3; u < c.w - 4; u++) for (int v = v0; v <= v1; v++) for (int y = lo; y <= hi; y++) if (c.wet(u, y - 1, v) && c.get(u - 1, y, v) != null && c.get(u - 1, y, v).is(FloorBlocks.FALL) && c.open(u, y, v)) c.foam(u, y, v);
        c.glows(lo - 2, 5);
        c.rails(hole, wall());
    }

    /** A river in a channel that winds down round an atrium, a floor for every turn: no real water in it, so it can run downhill for ever and never get out. */
    static void river(Canvas c) {
        double cu = (c.w - 1) / 2.0, cv = (c.d - 1) / 2.0, k = Math.min(cu, cv) - 3;
        Area hole = Canvas.oval(cu, cv, k, k), eye = Canvas.oval(cu, cv, k - 4.4, k - 4.4);
        int crown = crown(c);
        c.galleries(hole, 5, crown);
        c.crown(hole, c.top + crown);
        c.pool(Canvas.oval(cu, cv, k - 5.5, k - 5.5), c.bottom, deep(c, 5), PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.glows(c.bottom - 2, 6);
        ladders(c, c.bottom);
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) {
            if (!hole.in(u, v) || eye.in(u, v)) continue;
            double a = (Math.atan2(v - cv, u - cu) / (2 * Math.PI) + 1) % 1;
            boolean curb = Canvas.oval(cu, cv, k - 3.1, k - 3.1).in(u, v);
            double tu = Math.sin(a * 2 * Math.PI), tv = -Math.cos(a * 2 * Math.PI);                 // the way it runs: down, which is back round
            Direction to = Math.abs(tu) > Math.abs(tv) ? tu > 0 ? E : W : tv > 0 ? S : N;
            for (int n = 0; n + 1 < c.decks().length; n++) {
                int y = c.decks()[n + 1] + (int) Math.floor(a * 32);
                c.fill(u, Math.max(c.bottom, y - 2), v, u, y - 1, v, PoolStyle.POOL_FLOOR);
                if (curb) c.fill(u, y, v, u, y + 1, v, PoolStyle.COPING);
                else if (y > c.bottom) c.set(u, y, v, FloorBlocks.RIVER.defaultBlockState().setValue(FloorBlocks.River.FACING, c.dir(to)));
            }
        }
        sconces(c, hole);
        c.rails(hole, glass());
        for (int y : c.decks()) for (int u = c.w / 2; u < c.w - 1; u++) for (int v = (int) cv - 3; v <= (int) cv + 1; v++) if (y != c.bottom && !hole.in(u, v) && c.get(u, y, v) != null && c.get(u, y, v).is(PoolStyle.GLASS)) c.set(u, y, v, AIR);
    }

    /** Two channels carried high across a hall on arches, a ledge along each to walk on. */
    static void aqueduct(Canvas c) {
        int hi = c.top, lo = c.bottom, crown = crown(c);
        Area hole = Canvas.box(3, 3, c.w - 4, c.d - 4);
        c.galleries(hole, 6, crown);
        c.crown(hole, hi + crown);
        c.pool(Canvas.box(6, 6, c.w - 7, c.d - 7), lo, 3, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(6, c.d / 2 - 2, E, 4, lo, 3);
        c.glows(lo - 2, 6);
        for (int u0 : new int[]{9, c.w - 17}) {
            for (int v = 3; v <= c.d - 4; v++) {
                double x = Math.floorMod(v - 3, 8) - 3.5;                                              // arches of eight, piers between
                int soffit = (int) Math.round(hi - 5 - 4 + Math.sqrt(Math.max(0, 16 - x * x)));
                boolean pier = Math.floorMod(v - 3, 8) == 7 || v == 3 || v == c.d - 4;
                for (int u = u0; u < u0 + 7; u++) {
                    c.fill(u, pier && u > u0 + 1 && u < u0 + 6 ? lo - 4 : Math.min(soffit, hi - 4), v, u, hi - 1, v, PoolStyle.TILE);
                    if (u == u0 + 3 || u == u0 + 4) if (v > 4 && v < c.d - 5) c.set(u, hi - 1, v, WATER);
                    if (u == u0 + 2 || u == u0 + 5 || u == u0 + 6) c.set(u, hi - 1, v, PoolStyle.COPING);
                }
            }
        }
        c.rails(hole, wall());
    }

    /** Tubes out of the walls at every height, all pointing at one pool. One of them still lets you through. */
    static void flumes(Canvas c) {
        int hi = c.top, lo = c.bottom, crown = crown(c), m = c.w - 5;
        Area hole = Canvas.box(4, 4, m, c.d - 5);
        c.galleries(hole, 5, crown);
        c.crown(hole, hi + crown);
        c.pool(inset(hole, 3), lo, 6, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.glows(lo - 3, 5);
        ladders(c, lo);
        for (int n = 0; n < 11; n++) {
            Direction in = c.any();
            int at = 8 + c.r.nextInt(c.d - 16), y = lo + 8 + c.r.nextInt(hi - lo - 14), len = 3 + c.r.nextInt(4);
            Block b = PoolBlocks.SLIDES.get(c.r.nextInt(4));
            boolean shut = c.r.nextInt(3) == 0;
            for (int k = 0; k < len; k++) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                int u = in == E ? 4 + k : in == W ? m - k : at + i, v = in == S ? 4 + k : in == N ? c.d - 5 - k : at + i;
                if (hole.in(u, v) && (i != 0 || j != 0 || shut && k == len - 2)) c.set(u, y + j, v, b);
            }
        }
        List<int[]> path = new ArrayList<>();
        for (int u = 4; u < m - 2; u++) path.add(new int[]{u, 6, E.get2DDataValue()});
        for (int v = 6; path.size() < 26; v++) path.add(new int[]{m - 2, v, S.get2DDataValue()});
        int v = path.getLast()[1] + 1;
        for (int k = 0; k < 2; k++) path.add(new int[]{m - 2 - k, v, W.get2DDataValue()});
        WayShapes.run(c, path, hi - 1, PoolBlocks.SLIDES.get(c.r.nextInt(4)));
        int y = hi - path.size();
        for (int k = 2; k < 5; k++) for (int i = -1; i <= 1; i++) for (int q = y - 2; q < y + 5; q++) if (c.get(m - 2 - k, q, v + i) != null && !c.wet(m - 2 - k, q, v + i) && c.solid(m - 2 - k, q, v + i)) c.set(m - 2 - k, q, v + i, AIR);
        c.rails(hole, wall());
        c.fill(2, hi, 6, 4, hi + 2, 6, AIR);
    }

    /** Narrow bridges at every floor, along and across by turns, some of them broken off, and a pool far below. */
    static void bridges(Canvas c) {
        int crown = crown(c), lo = c.bottom, a = c.w - 4, b = c.d - 4;
        Area hole = Canvas.box(3, 3, a, b);
        c.galleries(hole, 5, crown);
        c.crown(hole, c.top + crown);
        c.pool(inset(hole, 1), lo, deep(c, 10), PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.glows(lo - 4, 7);
        ladders(c, lo);
        int n = c.r.nextInt(2);
        for (int y : c.decks()) {
            if (y != lo) {
                if (n++ % 2 == 0) {
                    int v = 6 + c.r.nextInt(b - 11);
                    c.bridge(3, v, a, v + 2, y, false);
                } else for (int u : new int[]{6 + c.r.nextInt(5), a - 9 - c.r.nextInt(4)}) c.bridge(u, 3, u + 2, b, y, false);
            }
            if (y == c.top) continue;                                                                 // broken ones, from walls that have no doors
            boolean far = c.r.nextBoolean();
            int q = y + 14 + c.r.nextInt(5), len = 5 + c.r.nextInt(6), v = 6 + c.r.nextInt(b - 11);
            for (int k = 0; k < len; k++) for (int i = 0; i < 3; i++) if (k < len - 3 || c.r.nextInt(3) > 0) c.fill(far ? a - k : 3 + k, q - 2 + (k > len - 3 ? 1 : 0), v + i, far ? a - k : 3 + k, q - 1, v + i, PoolStyle.TILE);
        }
        sconces(c, hole);
        c.rails(hole, wall());
    }

    /** Escalators, stopped, there and back between each floor and the next. */
    static void escalators(Canvas c) {
        int crown = crown(c), lo = c.bottom, a = 4, b = c.w - 5;
        Area hole = Canvas.box(a, 4, b, c.d - 5);
        c.galleries(hole, 6, crown);
        c.crown(hole, c.top + crown);
        int[] y = c.decks();
        for (int n = 0; n + 1 < y.length; n++) {
            boolean west = n % 2 == 0;
            int v1 = west ? 6 : 8, v2 = v1 + 8;
            for (int k = 0; k < 16; k++) {
                flight(c, west ? a + k : b - k, y[n] - 1 - k, v1, west ? W : E);                      // away from the gallery, and down
                flight(c, west ? a + k : b - k, y[n + 1] + k, v2, west ? E : W);                      // and back under it
            }
            int u0 = west ? a + 16 : b - 20, mid = y[n] - 16;
            c.fill(u0, mid - 2, v1 - 1, u0 + 4, mid - 1, v2 + 3, FloorBlocks.STEEL);
            for (int u = u0; u <= u0 + 4; u++) for (int v = v1 - 1; v <= v2 + 3; v++) if (v == v1 - 1 || v == v2 + 3 || u == (west ? u0 + 4 : u0) || u == (west ? u0 : u0 + 4) && v > v1 + 2 && v < v2) c.set(u, mid, v, glass());
            c.fill(u0 + 2, lo, (v1 + v2) / 2 + 1, u0 + 2, mid - 3, (v1 + v2) / 2 + 1, PoolStyle.plan(PoolStyle.Plan.COLUMN_FAT));
        }
        c.prop("plant", b - 2, lo, c.d - 7, N);
        sconces(c, hole);
        c.rails(hole, glass());
    }

    /** One step of a stopped escalator, three wide, its sides and handrails; it rises towards {@code up}. */
    private static void flight(Canvas c, int u, int y, int v, Direction up) {
        for (int t = -1; t <= 3; t++) {
            boolean side = t < 0 || t > 2;
            c.set(u, y - 1, v + t, FloorBlocks.STEEL);
            c.set(u, y, v + t, side ? FloorBlocks.STEEL.defaultBlockState() : FloorBlocks.ESCALATOR.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, c.dir(up)));
            for (int q = 1; q <= 4; q++) c.set(u, y + q, v + t, AIR);
            if (side) c.set(u, y + 1, v + t, FloorBlocks.HANDRAIL.defaultBlockState().setValue(FloorBlocks.Plate.FACING, c.dir(up)));
        }
    }

    /** One whole wall of an atrium with water sheeting down it into a trough. */
    static void waterWall(Canvas c) {
        int crown = crown(c), lo = c.bottom, a = c.w - 5, b = c.d - 5;
        Area hole = Canvas.box(4, 5, a, b);
        c.galleries(hole, 5, crown);
        c.crown(hole, c.top + crown);
        for (int u = 3; u <= a + 1; u++) c.fill(u, lo, 4, u, c.top + crown, 4, FloorBlocks.MOSAIC);             // the gallery behind it is shut off
        c.pool(Canvas.box(4, 5, a, 9), lo, 3, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(4, 8, E, 2, lo, 3);
        for (int u = 4; u <= a; u++) {
            c.fall(u, c.top + crown - 3, 5);
            c.set(u, c.top + crown - 2, 5, PoolStyle.COPING);
            c.foam(u, lo, 6);
            if (u % 3 != 0) c.foam(u, lo, 7);
        }
        c.glows(lo - 2, 4);
        for (int u = 8; u < a - 4; u += 7) c.prop("tile_bench", u, lo, b - 1, N);
        sconces(c, hole);
        c.rails(hole, wall());
    }

    /** Inside a round tank as tall as three floors: a catwalk at each, ladders between them, and the water a long way down. */
    static void tank(Canvas c) {
        double cu = (c.w - 1) / 2.0, cv = (c.d - 1) / 2.0;
        int mu = (int) cu, mv = (int) cv, lo = c.bottom, crown = Math.min(crown(c), 13);
        Area in = c.disc(11.6), wall = c.disc(12.9), eye = c.disc(9.2);
        c.fill(in, lo - 11, c.top + crown - 1, AIR);
        c.fill(in, lo - 11, lo - 6, WATER);
        c.fill(in, lo - 12, lo - 12, PoolStyle.POOL_FLOOR);
        for (int y : c.decks()) {
            c.room(Canvas.not(wall), y, 4, 3, 8);
            for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) if (in.in(u, v) && !eye.in(u, v)) {
                c.set(u, y - 1, v, PoolProps.state("grating", c.dir(E), 0, false));
                if (c.disc(10.3).in(u, v)) c.set(u, y, v, PoolProps.state("rail_low", N, 0, false));
            }
            for (int s = -1; s <= 1; s += 2) c.fill(mu + (s < 0 ? -13 : 11), y, mv - 1, mu + (s < 0 ? -11 : 13), y + 2, mv + 1, AIR);
            c.set(mu - 12, y + 6, mv, c.lamp(2, E));
            c.set(mu + 12, y + 6, mv, c.lamp(2, W));
        }
        int v = mv - 11;                                                                              // the ladder, on the tank's own wall
        c.fill(mu, lo - 11, v - 1, mu, c.top, v - 1, PoolStyle.TILE);
        c.ladder(mu, lo - 10, c.top - 1, v, S);
        for (int y : c.decks()) c.set(mu, y, v, AIR);
        for (int y : c.decks()) if (y != c.top) c.ladder(mu, y, y, v, S);
        for (int a = 0; a < 8; a++) c.set((int) Math.round(cu + 8 * Math.cos(a * Math.PI / 4)), c.top + crown, (int) Math.round(cv + 8 * Math.sin(a * Math.PI / 4)), c.lamp(1, Direction.DOWN));
        c.glows(lo - 9, 5);
    }

    /** A round shaft, and a wide stair winding down it about a glass column full of still water, lit from inside. */
    static void spiralHall(Canvas c) {
        int mu = c.w / 2, mv = c.d / 2, crown = crown(c);
        Area hole = Canvas.oval(mu, mv, 8.6, 8.6);
        c.galleries(hole, 5, crown);
        c.crown(hole, c.top + crown);
        c.tower(mu, mv, c.bottom, c.top, true);
        c.fill(Canvas.box(mu - 1, mv - 1, mu + 1, mv + 1), c.top + 2, c.top + 2, PoolStyle.COPING);
        for (int y : c.decks()) if (y != c.bottom) landing(c, hole, mu, mv, y, c.r.nextInt(2));
        sconces(c, hole);
        c.rails(hole, wall());
    }

    // ------------------------------------------------------------------ the halls

    /** A pool hall two floors high, with a balcony round it on the upper one. */
    static void twin(Canvas c) {
        int hi = c.top, lo = c.bottom, crown = c.f.top == 0 ? 14 : 10, a = c.w - 5, b = c.d - 5;
        Area hole = Canvas.box(4, 4, a, b);
        c.galleries(hole, 5, crown);
        c.crown(hole, hi + crown);
        c.pool(Canvas.box(7, 7, a - 3, b - 3), lo, 5, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(7, 7, E, b - 9, lo, 5);
        c.glows(lo - 3, 6);
        ladders(c, lo);
        for (int u = 5; u <= a - 1; u += 6) for (int v : new int[]{4, b}) c.fill(u, lo, v, u, hi - 2, v, PoolStyle.plan(PoolStyle.Plan.COLUMN_FAT));
        for (int u = 10; u < a - 4; u += 8) {
            c.prop("bench", u, lo, 1, S);
            c.prop(c.pick("life_ring", "rescue_hook", "sign_run"), u + 2, lo + 1, 0, S);
        }
        sconces(c, hole);
        c.rails(hole, c.r.nextBoolean() ? wall() : glass());
    }

    /** One room twenty-five to sixty blocks high, with nothing in it but the floor and the far ceiling; the floors it passes only have windows onto it. */
    static void tall(Canvas c) {
        int lo = c.bottom, crown = c.f.top == 0 ? 14 : 9, a = c.w - 4, b = c.d - 4;
        Area hole = Canvas.box(3, 3, a, b);
        c.fill(hole, lo, c.top + crown - 1, AIR);
        c.crown(hole, c.top + crown);
        for (int y : c.decks()) c.room(c.ring(y == lo ? 3 : 2), y, 4, 3, 8);
        for (int y : c.decks()) if (y != lo) for (int u = 3; u <= a; u++) for (int v = 3; v <= b; v++) if (c.f.edge(u, v) == 3 || true) {
            if (u == 3 && v % 6 / 2 == 1) c.fill(2, y + 1, v, 2, y + 2, v, PoolStyle.GLASS);
            if (u == a && v % 6 / 2 == 1) c.fill(a + 1, y + 1, v, a + 1, y + 2, v, PoolStyle.GLASS);
            if (v == 3 && u % 6 / 2 == 1) c.fill(u, y + 1, 2, u, y + 2, 2, PoolStyle.GLASS);
            if (v == b && u % 6 / 2 == 1) c.fill(u, y + 1, b + 1, u, y + 2, b + 1, PoolStyle.GLASS);
        }
        if (c.r.nextInt(3) > 0) {
            c.pool(Canvas.oval((c.w - 1) / 2.0, (c.d - 1) / 2.0, c.w / 2.0 - 7, c.d / 2.0 - 7), lo, 2, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
            c.glows(lo - 1, 5);
        }
        for (int u : new int[]{5, a - 2}) for (int v : new int[]{5, b - 2}) c.fill(u, lo, v, u, c.top + crown - 1, v, PoolStyle.plan(PoolStyle.Plan.COLUMN_FAT));
    }
}
