package net.lal.backrooms.pools;

import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.pools.Canvas.Area;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The new rooms that each floor leans towards [BRIEF 23 Dec, 4b and 4c], painted: every one keeps a walkway inside its walls, so any door leads into it. */
final class AreaShapes {
    private AreaShapes() {}

    private static final Direction E = Direction.EAST, W = Direction.WEST, S = Direction.SOUTH, N = Direction.NORTH;
    private static final BlockState AIR = Canvas.AIR, WATER = Canvas.WATER;

    private static BlockState tile() {
        return PoolStyle.TILE.defaultBlockState();
    }

    private static void floor(Canvas c, Area in, int y, Block b) {
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) if (in.in(u, v) && c.solid(u, y - 1, v)) c.set(u, y - 1, v, b);
    }

    private static void chair(Canvas c, int u, int y, int v, Direction f) {
        if (c.open(u, y, v) && c.solid(u, y - 1, v)) c.set(u, y, v, PoolBlocks.DECK_CHAIR.defaultBlockState().setValue(DecorBlock.FACING, c.dir(f)));
    }

    private static void column(Canvas c, int u, int v, int y0, int y1) {
        c.fill(u, y0, v, u, y1, v, PoolStyle.plan(PoolStyle.Plan.COLUMN_FAT));
    }

    /** Ladders on both long sides of a pool, a third of the way along. */
    private static void ladders(Canvas c, int u0, int u1, int v0, int v1, int y, int depth) {
        int n = Math.min(4, depth);
        c.ladder(u0 + (u1 - u0) / 3, y - n, y - 1, v0, S);
        c.ladder(u1 - (u1 - u0) / 3, y - n, y - 1, v1, N);
    }

    // ------------------------------------------------------------------ the big ones

    /** A round pool, tiers of seats all round it, spotlights on it, and a table for the judges. */
    static void theatre(Canvas c) {
        int y = c.bottom;
        double cu = (c.w - 1) / 2.0, cv = (c.d - 1) / 2.0, k = Math.min(cu, cv);
        c.room(c.all(), y, 11, 2, 9);
        for (int t = 0; t < 4; t++) {
            Area out = c.disc(k - 2 - 0), in = c.disc(k - 6 + t);
            c.fill((u, v) -> out.in(u, v) && !in.in(u, v) && Math.abs(u - cu) > 2 && Math.abs(v - cv) > 2, y + t, y + t, PoolStyle.TILE);
        }
        c.pool(c.disc(k - 8.4), y, 7, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.glows(y - 5, 3);
        int a = (int) cu;
        c.ladder(a, y - 4, y - 1, top(c, a, y), S);
        for (int s = 0; s < 8; s++) {
            double q = s * Math.PI / 4 + Math.PI / 8;
            int u = (int) Math.round(cu + (k - 7) * Math.cos(q)), v = (int) Math.round(cv + (k - 7) * Math.sin(q));
            c.prop("spotlight", u, y, v, Math.abs(u - cu) > Math.abs(v - cv) ? u > cu ? W : E : v > cv ? N : S);
        }
        if (c.prop("desk", a, y, (int) (cv + k - 5), N)) c.prop("judge_cards", a, y + 1, (int) (cv + k - 5), N);
        c.prop("scoreboard", 2, y + 5, 0, S);
    }

    /** The first column of water along a line of the pool. */
    private static int top(Canvas c, int u, int y) {
        for (int v = 0; v < c.d; v++) if (c.wet(u, y - 1, v)) return v;
        return c.d / 2;
    }

    /** A racing pool two floors high, with bleachers up one side of it to the gallery of the floor above, and a dead scoreboard. */
    static void spectators(Canvas c) {
        int hi = c.top, lo = c.bottom, a = c.w - 4;
        Area hole = Canvas.box(3, 3, a, c.d - 4);
        c.galleries(hole, 5, 12);
        c.crown(hole, hi + 12);
        c.pool(Canvas.box(6, 5, a - 3, 12), lo, 5, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        for (int u = 6; u <= a - 3; u++) for (int v : new int[]{6, 9, 11}) c.set(u, lo - 6, v, FloorBlocks.NAVY);
        c.glows(lo - 3, 6);
        ladders(c, 6, a - 3, 5, 12, lo, 5);
        int far = c.d - 4;
        for (int t = 0; t < 8; t++) for (int v = 15 + t; v <= far; v++) for (int u = 5; u <= a - 2; u++) {              // the tiers, and steps up between them
            boolean aisle = u % 9 == 0;
            c.set(u, lo + t, v, aisle && v == 15 + t ? c.stair(PoolStyle.TILE, S) : tile());
        }
        for (int u = 8; u < a - 3; u += 5) c.prop("starting_block", 5, lo, 6 + (u - 8) / 5, E);
        c.prop("scoreboard", c.w / 2 - 1, lo + 8, 2, S);
        c.fill(c.w / 2 - 4, lo + 7, 3, c.w / 2 + 4, lo + 11, 3, PoolStyle.TILE);
        c.prop("scoreboard", c.w / 2 - 1, lo + 8, 4, S);
        c.rails(hole, tile());
    }

    /** A long sheet of still water between two rows of columns. */
    static void reflecting(Canvas c) {
        int y = c.bottom, m = c.d / 2, high = c.f.top == 0 ? 14 : 10;
        c.room(c.all(), y, high, -1, 1);
        c.lamps((u, v) -> Math.abs(v - m) <= 1, y + high, 0, 4);
        c.pool(Canvas.box(5, m - 3, c.w - 6, m + 3), y, 1, FloorBlocks.WHITE, PoolStyle.COPING);
        for (int u = 5; u < c.w - 5; u += 4) for (int v : new int[]{m - 6, m + 6}) if (v > 1 && v < c.d - 2) column(c, u, v, y, y + high - 1);
    }

    /** A square with a tiered fountain in the middle and benches round it. */
    static void plaza(Canvas c) {
        int y = c.bottom, m = c.w / 2, n = c.d / 2, high = c.f.top == 0 ? 20 : 13;
        c.room(c.all(), y, high, -1, 1);
        c.fill(Canvas.box(2, 2, c.w - 3, c.d - 3), y + high, y + high, FloorBlocks.SKY);
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) if (Math.floorMod(u - m, 6) == 0 || Math.floorMod(v - n, 6) == 0) c.set(u, y - 1, v, FloorBlocks.MOSAIC);
        Area rim = Canvas.oval(m, n, 6.4, 6.4), basin = Canvas.oval(m, n, 5.4, 5.4);
        c.pool(basin, y, 2, PoolStyle.POOL_FLOOR, null);
        c.fill((u, v) -> rim.in(u, v) && !basin.in(u, v), y, y, PoolStyle.COPING);
        c.glows(y - 1, 5);
        double[] r = {2.7, 1.6, 0.6};
        for (int t = 0; t < 3; t++) {
            int h = y + 2 + t * 2;
            c.fill(m, y - 2, n, m, h, n, PoolStyle.TILE);
            Area dish = Canvas.oval(m, n, r[t], r[t]);
            c.fill(dish, h, h, PoolStyle.COPING);
            c.fill(dish, h + 1, h + 1, FloorBlocks.fall(FloorBlocks.Fall.Part.FILM));
            for (int u = m - 4; u <= m + 4; u++) for (int v = n - 4; v <= n + 4; v++) if (!dish.in(u, v) && (dish.in(u - 1, v) || dish.in(u + 1, v) || dish.in(u, v - 1) || dish.in(u, v + 1)) && (u + v) % 2 == 0) c.fall(u, h, v);
        }
        c.set(m, y + 7, n, PoolBlocks.ROCK_FOUNTAIN);
        for (int k = -1; k <= 1; k += 2) {
            c.prop("tile_bench", m + 9 * k, y, n, k > 0 ? W : E);
            c.prop("tile_bench", m, y, n + 9 * k, k > 0 ? N : S);
            for (int q = -1; q <= 1; q += 2) c.prop(c.pick("palm", "fern"), m + 9 * k, y, n + 9 * q, N);
        }
    }

    /** A pool under a glass roof, palms and ferns in planters, and warm haze. */
    static void greenhouse(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        for (int v = 0; v <= b; v++) {
            int h = 7 + Math.min(Math.min(v, b - v), 9);
            for (int u = 0; u <= a; u++) {
                c.fill(u, y, v, u, y + h - 1, v, AIR);
                c.set(u, y + h, v, u % 5 == 0 ? PoolStyle.COPING : PoolStyle.GLASS);
                c.set(u, y + h + 1, v, c.lamp(0, Direction.DOWN));
            }
        }
        c.pool(Canvas.box(7, 7, a - 7, b - 7), y, 4, PoolStyle.POOL_FLOOR, FloorBlocks.MOSAIC);
        c.steps(7, b - 7, E, b - 13, y, 4);
        c.steps(7, 7, E, b - 13, y, 4);
        for (int u = 4; u < a - 3; u += 3) for (int v : new int[]{4, b - 4}) c.prop(u % 2 == 0 ? "palm" : c.pick("fern", "plant", "palm"), u, y, v, c.any());
        chair(c, a - 4, y, b / 2, W);
        chair(c, a - 4, y, b / 2 + 3, W);
    }

    /** The nearest thing to outside: a deck and a pool under a painted sky, and more of it past a low wall. */
    static void rooftop(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.fill(c.all(), y, y + 23, AIR);
        c.fill(c.all(), y + 24, y + 24, FloorBlocks.SKY);
        Area in = Canvas.box(5, 5, a - 5, b - 5);
        c.room(c.ring(3), y, 4, 3, 8);
        c.fill(c.ring(3), y + 5, y + 23, (BlockState) null);
        for (int u = 3; u <= a - 3; u++) for (int v = 3; v <= b - 3; v++) if (u == 3 || v == 3 || u == a - 3 || v == b - 3) {
            boolean way = Math.abs(u - a / 2) <= 1 || Math.abs(v - b / 2) <= 1;
            c.fill(u, y, v, u, y + 23, v, FloorBlocks.SKY);
            if (way) c.fill(u, y, v, u, y + 2, v, AIR);
        }
        for (int u = 5; u <= a - 5; u++) for (int v = 5; v <= b - 5; v++) if ((u == 5 || v == 5 || u == a - 5 || v == b - 5) && Math.abs(u - a / 2) > 1 && Math.abs(v - b / 2) > 1) c.set(u, y, v, tile());
        c.pool(Canvas.box(10, 10, a - 10, b - 10), y, 4, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(10, 10, E, Math.min(6, b - 19), y, 4);
        c.ladder(a - 13, y - 4, y - 1, 10, S);
        for (int u = 8; u < a - 7; u += 5) {
            chair(c, u, y, 7, S);
            c.prop("umbrella", u + 2, y, 7, S);
            chair(c, u, y, b - 7, N);
        }
        int h = a - 8;                                                                       // the bar's hut
        for (int v = b / 2 + 3; v <= b / 2 + 6; v++) c.prop("counter", h, y, v, W);
        c.prop("coffee_machine", h, y + 1, b / 2 + 4, W);
        for (int v = b / 2 + 2; v <= b / 2 + 7; v++) for (int u = h - 1; u <= h + 2; u++) c.set(u, y + 4, v, Canvas.slab(FloorBlocks.PARQUET));
        for (int v : new int[]{b / 2 + 2, b / 2 + 7}) for (int u : new int[]{h - 1, h + 2}) c.fill(u, y, v, u, y + 3, v, PoolStyle.plan(PoolStyle.Plan.COLUMN_SLIM));
    }

    /** Dark but for the lights under the water, and a ceiling full of stars. */
    static void night(Canvas c) {
        int y = c.bottom;
        c.fill(c.all(), y, y + 11, AIR);
        c.fill(c.all(), y + 12, y + 12, FloorBlocks.STARS);
        c.pool(Canvas.oval((c.w - 1) / 2.0, (c.d - 1) / 2.0, c.w / 2.0 - 4, c.d / 2.0 - 4), y, 5, PoolBlocks.BLUE_GLOW, FloorBlocks.NAVY);
        c.glows(y - 3, 3);
        AtriumShapes.ladders(c, y);
        for (int u = 6; u < c.w - 5; u += 8) chair(c, u, y, 2, S);
    }

    /** A pool in a hotel: carpet, loungers, plants, and numbered doors that go nowhere. */
    static void hotel(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 5, 3, 6);
        floor(c, c.all(), y, FloorBlocks.CARPET);
        c.pool(Canvas.box(8, 7, a - 8, b - 7), y, 3, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(8, 7, E, b - 13, y, 3);
        c.glows(y - 2, 5);
        for (int u = 4; u < a - 3; u++) for (int v : new int[]{3, b - 3}) {                           // a wall of doors on both sides, and a corridor behind it
            boolean gap = u < 6 || u > a - 6;
            if (!gap) c.fill(u, y, v, u, y + 4, v, FloorBlocks.PLASTER);
        }
        for (int u = 7; u < a - 6; u += 3) {
            c.prop("hotel_door_" + (1 + c.r.nextInt(4)), u, y, 4, S);
            c.prop("hotel_door_" + (1 + c.r.nextInt(4)), u, y, b - 4, N);
        }
        for (int u = 9; u < a - 8; u += 4) {
            chair(c, u, y, 5, S);
            chair(c, u + 1, y, b - 5, N);
        }
        for (int v = 8; v < b - 7; v += 5) {
            c.prop("plant", 5, y, v, E);
            c.prop("fern", a - 5, y, v, W);
        }
        c.prop("laundry_cart", 4, y, b / 2, E);
    }

    /** Half a school gym, half a pool: the floor runs down into it, and the ropes hang in the water. */
    static void gym(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1, m = a / 2;
        c.room(c.all(), y, 11, 2, 7);
        floor(c, Canvas.box(2, 2, m + 2, b - 2), y, FloorBlocks.GYM);
        for (int u = 3; u <= m; u++) for (int v = 3; v <= b - 3; v++) {
            double q = Math.hypot(u - 4, v - b / 2.0);
            if (u == 3 || v == 3 || v == b - 3 || u == m || Math.abs(q - 7) < 0.5 || u <= 9 && Math.abs(v - b / 2.0) >= 2 && Math.abs(v - b / 2.0) < 3) c.set(u, y - 1, v, FloorBlocks.GYM_LINE);
        }
        c.fill(2, y, b / 2, 2, y + 6, b / 2, PoolStyle.plan(PoolStyle.Plan.COLUMN_SLIM));
        c.fill(3, y + 3, b / 2, 3, y + 5, b / 2, FloorBlocks.PARQUET);
        c.prop("hoop", 4, y + 3, b / 2, E);
        c.pool(Canvas.box(m + 3, 4, a - 3, b - 4), y, 5, FloorBlocks.GYM, FloorBlocks.PARQUET);
        c.steps(m + 3, 4, E, b - 7, y, 5);
        for (int u = m + 8; u < a - 3; u += 4) for (int v = 6; v < b - 5; v += 4) {
            c.fill(u, y + 1, v, u, y + 10, v, PoolProps.state("rope_climb", N, 0, false));
            c.set(u, y, v, PoolProps.state("rope_knot", N, 0, false));
        }
        c.prop("polo_ball", m + 5, y, b / 2, N);
        for (int u = 4; u < m; u += 3) c.prop("bench", u, y, 1, S);
        c.prop("scoreboard", 6, y + 5, 0, S);
    }

    /** A deep pool with goals afloat at both ends, a ball or two, and a score that stopped. */
    static void polo(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 9, 1, 7);
        c.pool(Canvas.box(4, 4, a - 4, b - 4), y, 7, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        for (int v = 4; v <= b - 4; v++) for (int u : new int[]{6, a / 2, a - 6}) c.set(u, y - 8, v, FloorBlocks.RED);
        c.glows(y - 4, 5);
        ladders(c, 4, a - 4, 4, b - 4, y, 7);
        c.prop("polo_goal", 5, y, b / 2 - 1, E);
        c.prop("polo_goal", 5, y, b / 2 + 1, E);
        c.prop("polo_goal", a - 5, y, b / 2 + 1, W);
        c.prop("polo_goal", a - 5, y, b / 2 - 1, W);
        for (int k = 0; k < 3; k++) c.prop("polo_ball", 9 + c.r.nextInt(a - 18), y, 5 + c.r.nextInt(b - 10), N);
        c.prop("scoreboard_polo", a / 2 - 1, y + 3, 0, S);
        for (int u = 5; u < a - 4; u += 6) c.prop("bench", u, y, b - 1, N);
    }

    /** A dry ballroom whose ceiling is the glass bottom of a pool on the floor above. */
    static void ballroom(Canvas c) {
        int hi = c.top, lo = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), hi, 7, 1, 7);
        Area over = Canvas.box(4, 4, a - 4, b - 4);
        c.pool(over, hi, 12, null, PoolStyle.COPING);
        for (int u = 4; u <= a - 4; u++) for (int v = 4; v <= b - 4; v++) c.fill(u, hi - 14, v, u, hi - 13, v, PoolStyle.GLASS);
        c.glows(hi - 4, 6);
        c.glows(hi - 10, 6);
        ladders(c, 4, a - 4, 4, b - 4, hi, 12);
        c.fill(c.all(), lo, hi - 15, AIR);
        for (int u = 0; u <= a; u++) for (int v = 0; v <= b; v++) if (!over.in(u, v)) c.fill(u, hi - 18, v, u, hi - 15, v, (BlockState) null);
        floor(c, c.all(), lo, FloorBlocks.PARQUET);
        for (int u : new int[]{a / 3, a - a / 3}) for (int q = hi - 17; q > lo + 7; q--) c.set(u, q, b / 2, PoolProps.state("cable", N, 0, false));
        for (int u : new int[]{a / 3, a - a / 3}) for (int k = 0; k < 2; k++) c.set(u, lo + 6 + k, b / 2, PoolProps.state("chandelier", N, k, false));
        for (int u = 5; u < a - 3; u += 6) for (int v : new int[]{5, b - 5}) {
            if (!c.prop("round_table", u, lo, v, N)) continue;
            c.prop("cafe_chair", u + 2, lo, v, W);
            c.prop("cafe_chair", u - 2, lo, v, E);
        }
        for (int u = 2; u < a; u += 7) for (int v : new int[]{0, b}) c.set(u, lo + 3, v, c.lamp(2, v == 0 ? S : N));
    }

    /** Rooms opening into rooms, all of them waist deep. */
    static void flooded(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 4, 3, 7);
        c.pool(Canvas.box(3, 3, a - 3, b - 3), y, 1, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        for (int u = 9; u < a - 5; u += 8) walls(c, u, true, y, b);
        for (int v = 9; v < b - 5; v += 8) walls(c, v, false, y, a);
        for (int k = 0; k < 6; k++) c.prop(c.pick("ring_adrift", "noodle_adrift", "polo_ball"), 4 + c.r.nextInt(a - 8), y, 4 + c.r.nextInt(b - 8), c.any());
    }

    /** One wall of the flooded or the drained rooms, all the way across, with a doorway into every room. */
    private static void walls(Canvas c, int at, boolean across, int y, int far) {
        for (int k = 3; k <= far - 3; k++) {
            boolean door = Math.floorMod(k - 1, 8) >= 3 && Math.floorMod(k - 1, 8) <= 5;
            int u = across ? at : k, v = across ? k : at;
            c.fill(u, y - 1, v, u, y + 3, v, (BlockState) null);
            if (door) {
                c.fill(u, y, v, u, y + 2, v, AIR);
                c.set(u, y - 1, v, WATER);
            }
        }
    }

    /** Pools that were drained, one after another. */
    static void dry(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1, n = 0;
        c.room(c.all(), y, 6, 3, 8);
        for (int u = 4; u + 8 <= a - 3; u += 12) for (int v = 4; v + 7 <= b - 3; v += 11) {
            int deep = 3 + c.r.nextInt(3), u1 = u + 8, v1 = v + 7;
            for (int i = u; i <= u1; i++) for (int j = v; j <= v1; j++) {
                c.fill(i, y - deep, j, i, y - 1, j, AIR);
                c.set(i, y - deep - 1, j, c.r.nextInt(7) == 0 ? PoolStyle.CRACKED : PoolStyle.STAINED);
            }
            c.ladder(u + 4, y - deep, y - 1, v, S);
            c.prop("drain_cover", u + 4, y - deep, v + 4, N);
            if (n++ % 2 == 0) c.prop(c.pick("goggles_sunk", "key", "coin"), u + 2, y - deep, v + 5, N);
        }
        c.prop("hose_reel", 2, y, b - 2, N);
        c.prop("wet_floor_sign", a - 2, y, 3, W);
    }

    /** Rows of huge columns standing in black water, so far that you cannot see the other side. */
    static void cistern(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 14, -1, 1);
        c.pool(Canvas.box(3, 3, a - 3, b - 3), y, 14, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        for (int u = 7; u < a - 6; u += 8) for (int v = 7; v < b - 6; v += 8) {
            Area col = Canvas.oval(u + 0.5, v + 0.5, 1.7, 1.7);
            c.fill(col, y - 14, y + 13, PoolStyle.TILE);
        }
        c.glows(y - 9, 11);
        c.fill((u, v) -> Math.floorMod(u, 16) == 11 && Math.floorMod(v, 16) == 11, y + 14, y + 14, c.lamp(1, Direction.DOWN));
        ladders(c, 3, a - 3, 3, b - 3, y, 14);
    }

    // ------------------------------------------------------------------ the small ones

    /** Rounded tile like rock, low, with pools in it lit from below. */
    static void grotto(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        double p = c.r.nextDouble() * 6;
        for (int u = 0; u <= a; u++) for (int v = 0; v <= b; v++) {
            double q = Math.sin(u * 0.55 + p) + Math.cos(v * 0.6 - p) + Math.sin((u + v) * 0.31);
            int h = Math.max(3, (int) Math.round(4.2 + q));
            c.fill(u, y, v, u, y + h - 1, v, AIR);
            c.set(u, y + h, v, PoolBlocks.GROTTO);
            c.set(u, y - 1, v, PoolBlocks.GROTTO);
            if (c.ring(2).in(u, v)) continue;
            if (q > 1.5 && (u + v) % 2 >= 0 && !c.ring(4).in(u, v)) c.fill(u, y, v, u, y + h, v, PoolBlocks.GROTTO);        // pillars of it
        }
        for (int k = 0; k < 4; k++) {
            int u = 6 + c.r.nextInt(a - 11), v = 6 + c.r.nextInt(Math.max(1, b - 11));
            double r = 2.2 + c.r.nextDouble() * 1.4;
            Area s = Canvas.oval(u, v, r, r), in = (i, j) -> s.in(i, j) && !c.ring(3).in(i, j) && (c.open(i, y, j) || c.wet(i, y - 1, j));
            c.pool(in, y, 3, PoolBlocks.BLUE_GLOW, PoolBlocks.GROTTO);
        }
        c.set(1, y + 2, b / 2, c.lamp(3, Direction.DOWN));
    }

    /** A dome with stars cut in it, over a warm slab, basins round the walls. */
    static void hammam(Canvas c) {
        int y = c.bottom;
        double m = (c.w - 1) / 2.0, k = m - 1.5;
        c.fill(c.all(), y, y + 3, AIR);
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) {
            double q = Math.hypot(u - m, v - m);
            if (q >= k) {
                if (q < k + 1 && (u + v) % 3 == 0) c.fill(u, y, v, u, y + 3, v, PoolStyle.plan(PoolStyle.Plan.COLUMN_SLIM));
                continue;
            }
            int h = 4 + (int) Math.round(Math.sqrt(Math.max(0, k * k - q * q)));
            c.fill(u, y, v, u, y + h - 1, v, AIR);
            c.set(u, y + h, v, (Math.floorMod(u - (int) m, 3) == 0 && Math.floorMod(v - (int) m, 3) == 0) ? c.lamp(3, Direction.DOWN) : FloorBlocks.MOSAIC.defaultBlockState());
        }
        Area slab = (u, v) -> Math.abs(u - m) + Math.abs(v - m) <= 5 && Math.max(Math.abs(u - m), Math.abs(v - m)) <= 3.5;
        c.fill(slab, y, y, Canvas.slab(FloorBlocks.WHITE));
        for (int q = 4; q < c.w - 3; q += 4) {
            c.prop("sink", q, y, 0, S);
            c.prop("sink", q, y, c.d - 1, N);
        }
        for (int u : new int[]{2, c.w - 3}) for (int v : new int[]{2, c.d - 3}) c.set(u, y + 4, v, c.lamp(3, Direction.DOWN));
    }

    /** Frost on the tiles, a pale light, and a cold pool that you should not stay in. */
    static void ice(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 5, 2, 5);
        for (int u = 0; u <= a; u++) for (int v = 0; v <= b; v++) {
            c.set(u, y - 1, v, FloorBlocks.FROST);
            if (c.get(u, y + 5, v) == null) c.set(u, y + 5, v, FloorBlocks.FROST);
        }
        c.pool(Canvas.box(4, 4, a - 4, b - 4), y, 6, FloorBlocks.FROST, FloorBlocks.FROST);
        c.glows(y - 3, 3);
        c.ladder(a / 2, y - 4, y - 1, 4, S);
        c.prop("thermometer", 3, y + 1, 0, S);
        c.prop("bench", a - 3, y, b, N);
    }

    /** Wooden cabins along a corridor: benches, a stove, a bucket, and a window in each door. */
    static void saunas(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 4, 3, 6);
        for (int u = 3; u + 5 <= a - 2; u += 6) {
            c.fill(u, y, 3, u + 5, y + 3, b - 2, FloorBlocks.SAUNA);
            c.fill(u + 1, y, 4, u + 4, y + 2, b - 3, AIR);
            c.fill(u + 1, y - 1, 4, u + 4, y - 1, b - 3, FloorBlocks.SAUNA);
            c.set(u + 3, y + 3, 5, c.lamp(3, Direction.DOWN));
            c.fill(u + 1, y, 3, u + 1, y + 1, 3, AIR);
            c.door(PoolProps.DOOR, u + 1, y, 3, S);
            c.set(u + 2, y + 1, 3, PoolStyle.GLASS);
            for (int k = 2; k <= 4; k++) c.prop("sauna_bench", u + k, y, b - 3, N);
            c.prop("stove", u + 4, y, 4, W);
            c.prop("ladle_bucket", u + 3, y, 4, W);
        }
    }

    /** Round tubs in alcoves, and passages winding between them. */
    static void spa(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 4, 3, 5);
        Area in = Canvas.box(3, 3, a - 3, b - 3);
        for (int u = 6; u <= a - 5; u += 6) for (int v = 6; v <= b - 5; v += 6) {
            Area tub = Canvas.oval(u, v, 1.6, 1.6), wall = Canvas.oval(u, v, 3.1, 3.1), hollow = Canvas.oval(u, v, 2.4, 2.4);
            int way = c.r.nextInt(4);
            for (int i = u - 4; i <= u + 4; i++) for (int j = v - 4; j <= v + 4; j++) {
                if (!in.in(i, j)) continue;
                boolean gap = way == 0 && i > u + 1 && Math.abs(j - v) <= 1 || way == 1 && i < u - 1 && Math.abs(j - v) <= 1 || way == 2 && j > v + 1 && Math.abs(i - u) <= 1 || way == 3 && j < v - 1 && Math.abs(i - u) <= 1;
                if (wall.in(i, j) && !hollow.in(i, j) && !gap) c.fill(i, y, j, i, y + 3, j, FloorBlocks.MOSAIC);
            }
            c.pool(tub, y, 1, PoolBlocks.JET, PoolStyle.COPING);
        }
    }

    /** Nozzles in a dry floor that throw up jets by turns, among painted fish. */
    static void splash(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 7, 1, 6);
        for (int u = 2; u <= a - 2; u++) for (int v = 2; v <= b - 2; v++) {
            double q = Math.sin(u * 0.7) + Math.sin(v * 0.8 + u * 0.3);
            c.set(u, y - 1, v, q > 0.9 ? FloorBlocks.MOSAIC : q < -1 ? FloorBlocks.YELLOW : FloorBlocks.WHITE);
            if (u % 3 == 0 && v % 3 == 0 && !c.ring(3).in(u, v)) c.set(u, y - 1, v, FloorBlocks.SPOUT);
            else if (c.r.nextInt(17) == 0) c.set(u, y - 1, v, PoolProps.ANIMALS.get(c.r.nextInt(4)));
        }
        c.prop("drain_cover", a / 2 + 1, y, b / 2 + 1, N);
        c.prop("towel_heap", 1, y, 1, S);
    }

    /** Warm, shallow, with rails to hold on to, a slope in, and a chair on a crane. */
    static void hydro(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 5, 2, 6);
        c.pool(Canvas.box(4, 4, a - 4, b - 4), y, 2, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(4, b / 2 + 1, E, 3, y, 2);
        c.steps(4, b / 2 - 1, E, 1, y, 2);
        for (int u = 8; u <= a - 5; u++) for (int v : new int[]{6, b - 6}) c.set(u, y - 1, v, PoolProps.state("rail_hand", E, 0, true));
        c.prop("hoist_chair", a / 2, y, 2, S);
        for (int k = 0; k < 3; k++) c.prop("physio_ball", 2 + c.r.nextInt(a - 4), y, k % 2 == 0 ? b - 2 : 1, N);
        c.glows(y - 1, 4);
    }

    /** A balcony with a counter and tables, over a pool. */
    static void cafe(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1, m = b / 2 + 1;
        c.room(c.all(), y, 6, 2, 6);
        Area pit = Canvas.box(3, 3, a - 3, m - 2);
        c.fill(pit, y - 5, y - 1, AIR);
        c.pool(pit, y - 5, 6, PoolStyle.POOL_FLOOR, null);
        c.ladder(4, y - 7, y - 1, 3, S);
        c.parapet((u, v) -> !(u >= 3 && u <= 5 && v == 2), pit, y, PoolStyle.GLASS.defaultBlockState());
        for (int u = 3; u <= a - 3; u += 5) c.set(u, y - 2, m - 1, c.lamp(2, N));
        for (int u = a / 2 - 3; u <= a / 2 + 3; u++) c.prop("counter", u, y, b - 2, N);
        c.prop("coffee_machine", a / 2 - 2, y + 1, b - 2, N);
        c.prop("till", a / 2 + 2, y + 1, b - 2, N);
        c.prop("menu_board", a / 2, y + 2, b, N);
        for (int u = 4; u < a - 3; u += 4) if (c.prop("cafe_table", u, y, m + 2, N)) {
            c.prop("cafe_chair", u - 1, y, m + 2, E);
            c.prop("cafe_chair", u + 1, y, c.r.nextBoolean() ? m + 2 : m + 3, W);
        }
    }

    /** Lift doors, a lit button, and a sign that has stopped between two floors. */
    static void lobby(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 4, 3, 5);
        for (int u = 3; u + 4 <= a - 2; u += 5) {
            c.fill(u, y, 3, u + 4, y + 3, 7, PoolStyle.TILE);
            c.fill(u + 1, y, 4, u + 3, y + 2, 6, AIR);
            c.set(u + 2, y + 3, 5, c.lamp(3, Direction.DOWN));
            c.fill(u, y, 3, u + 4, y + 2, 3, FloorBlocks.STEEL);
            c.fill(u + 2, y, 3, u + 2, y + 1, 3, AIR);
            c.door(FloorBlocks.LIFT_DOOR, u + 2, y, 3, S);
            c.set(u + 2, y + 2, 2, FloorBlocks.LIFT_SIGN.defaultBlockState().setValue(FloorBlocks.Plate.FACING, c.dir(N)).setValue(FloorBlocks.LiftSign.MARK, FloorBlocks.MARKS));
            c.set(u + 4, y + 1, 2, FloorBlocks.LIFT_BUTTON.defaultBlockState().setValue(FloorBlocks.Plate.FACING, c.dir(N)));
            c.set(u + 2, y + 1, 6, FloorBlocks.LIFT_PANEL.defaultBlockState().setValue(FloorBlocks.Plate.FACING, c.dir(N)));
        }
        c.prop("plant", a - 1, y, 1, W);
        c.prop("tile_bench", 1, y, b, N);
    }

    /** A wall of pipes, from thin ones to huge ones, that sound now and then. */
    static void organ(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 12, 3, 8);
        for (int u = 3; u <= a - 3; u++) {
            double q = Math.abs(u - a / 2.0) / (a / 2.0 - 3);
            int kind = q < 0.34 ? 1 : q < 0.68 ? 2 : 3, h = 4 + (int) Math.round(6 * q);
            for (int v = b - 3; v <= b - 2; v++) {
                c.set(u, y, v, PoolStyle.COPING);
                for (int t = 1; t <= h; t++) c.set(u, y + t, v, PoolProps.state("organ_" + kind + (t == h ? "_top" : t == 1 && v == b - 3 ? "_mouth" : ""), c.dir(N), 0, false));
            }
        }
        c.pool(Canvas.box(5, 4, a - 5, b - 8), y, 2, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.prop("tile_bench", a / 2, y, b - 5, S);
    }

    /** A tunnel of glass through the middle of a deep pool. */
    static void tunnel(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1, m = b / 2;
        // the pool's hall stands over it: you walk in at the deck, and the water is all round you, up to a floor of its own behind glass
        c.room(c.all(), y, 4, 3, 8);
        c.fill(3, y - 3, 3, a - 3, y + 8, b - 3, WATER);
        for (int u = 2; u <= a - 2; u++) for (int v = 2; v <= b - 2; v++) if (u == 2 || v == 2 || u == a - 2 || v == b - 2) c.fill(u, y - 4, v, u, y + 9, v, u % 6 == 0 || v % 6 == 0 ? PoolStyle.COPING : PoolStyle.GLASS);
        for (int u = 0; u <= a; u++) for (int v = 0; v <= b; v++) if (c.ring(2).in(u, v)) c.fill(u, y + 4, v, u, y + 9, v, c.get(u, y + 4, v) == null ? null : c.get(u, y + 4, v));
        for (int u = 0; u <= a; u++) for (int v = 0; v <= b; v++) if (c.ring(2).in(u, v)) c.fill(u, y + 5, v, u, y + 9, v, (BlockState) null);
        c.fill(3, y + 9, 3, a - 3, y + 9, b - 3, FloorBlocks.WHITE);
        c.fill(3, y - 4, 3, a - 3, y - 4, b - 3, PoolStyle.POOL_FLOOR);
        for (int u = 2; u <= a - 2; u++) {
            c.fill(u, y - 1, m - 2, u, y + 3, m + 2, PoolStyle.GLASS);
            c.fill(u, y - 1, m - 1, u, y - 1, m + 1, PoolStyle.TILE);
            c.fill(u, y, m - 1, u, y + 2, m + 1, AIR);
        }
        for (int u = 6; u < a - 4; u += 5) for (int v : new int[]{4, b - 4}) c.set(u, y + 9, v, c.lamp(0, Direction.DOWN));
        c.glows(y - 2, 5);
        c.glows(y + 6, 7);
    }

    /** A tower to climb, and a long window onto a pool hall lower down. */
    static void tower(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1, m = 7;
        c.room(c.all(), y, 7, 2, 6);
        Area pit = Canvas.box(3, m, a - 3, b - 3);
        c.fill(pit, y - 7, y + 5, AIR);
        c.pool(Canvas.box(4, m + 1, a - 4, b - 4), y - 7, 4, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.glows(y - 9, 3);
        for (int u = 3; u <= a - 3; u++) for (int v = m; v <= b - 3; v++) if (u == 3 || v == m || u == a - 3 || v == b - 3) c.fill(u, y, v, u, y + 6, v, PoolStyle.GLASS);
        c.prop("lifeguard_tower", a / 2, y, 4, S);
        c.prop("desk", a - 4, y, 1, S);
        c.prop("logbook", a - 4, y + 1, 1, S);
        c.prop("whistle_hook", 3, y + 1, 0, S);
    }

    /** Racks of goggles and caps, a till, and everything faded to one colour. */
    static void shop(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 4, 3, 4);
        for (int u = 3; u <= a - 3; u++) c.fill(u, y, 4, u, y + 2, 4, FloorBlocks.PLASTER);
        for (int u = 3; u <= a - 3; u++) {
            c.prop(u % 2 == 0 ? "goggle_rack" : "cap_rack", u, y, 3, N);
            c.prop(u % 2 == 0 ? "cap_rack" : "goggle_rack", u, y, 5, S);
        }
        c.prop("cream_stand", a - 3, y, 7, N);
        c.prop("cream_stand", a - 3, y, 1, N);
        for (int u = 3; u <= 5; u++) c.prop("counter", u, y, 8, N);
        c.prop("till", 4, y + 1, 8, N);
        c.prop("price_tag", 5, y + 1, 8, N);
    }

    /** The first pool ever built here: small, plain, cracked. */
    static void first(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 3, -1, 1);
        for (int u = 0; u <= a; u++) for (int v = 0; v <= b; v++) {
            c.set(u, y - 1, v, FloorBlocks.FIRST);
            c.set(u, y + 3, v, FloorBlocks.FIRST);
        }
        c.set(a / 2, y + 3, b / 2, c.lamp(3, Direction.DOWN));
        c.pool(Canvas.box(5, 5, a - 5, b - 5), y, 3, FloorBlocks.FIRST, FloorBlocks.FIRST);
        c.glow(5, y - 2, b / 2, E);
    }

    // ------------------------------------------------------------------ the author's five pictures

    /** Blue tile, water all over the floor, and arch after arch after arch. */
    static void arches(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 7, 3, 12);
        c.pool(Canvas.box(3, 3, a - 3, b - 3), y, 1, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        for (int u = 5; u <= a - 5; u++) for (int v = 5; v <= b - 5; v++) {
            boolean i = u % 6 == 5, j = v % 6 == 5;
            if (!i && !j) continue;
            if (i && j) c.fill(u, y - 1, v, u, y + 6, v, (BlockState) null);
            else {
                double x = i ? Math.floorMod(v - 5, 6) - 3 : Math.floorMod(u - 5, 6) - 3;
                int h = 3 + (int) Math.floor(Math.sqrt(Math.max(0, 6.9 - x * x)));
                c.fill(u, y + h, v, u, y + 6, v, (BlockState) null);
            }
        }
        c.glows(y - 1, 9);
    }

    /** A tunnel of rough plaster, a band of blue mosaic, and a channel of water down the middle of it. */
    static void plaster(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1, m = b / 2;
        for (int u = 0; u <= a; u++) for (int v = 0; v <= b; v++) {
            double q = (v - b / 2.0) / (b / 2.0 + 0.8);
            int h = c.ring(2).in(u, v) && (u < 2 || u > a - 2) ? 4 : 3 + (int) Math.round(4.4 * Math.sqrt(Math.max(0, 1 - q * q)));
            c.fill(u, y, v, u, y + h - 1, v, AIR);
            c.set(u, y + h, v, u % 9 == 4 && v == m ? c.lamp(3, Direction.DOWN) : FloorBlocks.PLASTER.defaultBlockState());
            c.set(u, y - 1, v, FloorBlocks.MOSAIC);
            if (h <= 4 && u % 9 == 0) c.set(u, y + h, v, FloorBlocks.MOSAIC);
        }
        c.pool(Canvas.box(3, m - 1, a - 3, m + 1), y, 2, FloorBlocks.MOSAIC, FloorBlocks.MOSAIC);
        c.glows(y - 1, 7);
    }

    /** White tile, a wall that is a great drum, and a round door into it like a moon. */
    static void drum(Canvas c) {
        int y = c.bottom;
        double m = (c.w - 1) / 2.0, k = m - 2.6;
        c.room(c.all(), y, 8, 1, 7);
        Area out = c.disc(k), in = c.disc(k - 1.2);
        int q = (int) m;
        for (int u = 0; u < c.w; u++) for (int v = 0; v < c.d; v++) if (out.in(u, v) && !in.in(u, v)) {
            for (int h = 0; h < 8; h++) {
                double near = Math.min(Math.abs(u - m), Math.abs(v - m));
                boolean door = near * near + (h - 1.6) * (h - 1.6) <= 7.5;
                if (!door) c.set(u, y + h, v, PoolStyle.TILE);
            }
        }
        c.pool(c.disc(k - 3.4), y, 4, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.glows(y - 2, 3);
        c.steps(q - 1, top(c, q, y), S, 1, y, 3);
        c.fill(c.disc(2.2), y + 8, y + 8, c.lamp(0, Direction.DOWN));
        if (c.f.top == 0) c.fill(c.disc(2.2), y + 8, y + 8, FloorBlocks.SKY);
    }

    /** Round windows of blue light in the walls, fountains like palms, and a window that somebody could watch from. */
    static void portholes(Canvas c) {
        int y = c.bottom, a = c.w - 1, b = c.d - 1;
        c.room(c.all(), y, 11, 1, 7);
        c.pool(Canvas.box(4, 4, a - 4, b - 4), y, 3, PoolStyle.POOL_FLOOR, PoolStyle.COPING);
        c.steps(4, 4, E, b - 7, y, 3);
        c.glows(y - 2, 4);
        for (int u = 9; u < a - 5; u += 8) {
            c.fill(u, y - 3, b / 2, u, y + 3, b / 2, PoolStyle.plan(PoolStyle.Plan.COLUMN_SLIM));
            c.set(u, y + 4, b / 2, PoolStyle.COPING);
            for (Direction q : Direction.Plane.HORIZONTAL) {
                c.set(u + q.getStepX(), y + 4, b / 2 + q.getStepZ(), FloorBlocks.fall(FloorBlocks.Fall.Part.FILM));
                c.set(u + q.getStepX(), y + 3, b / 2 + q.getStepZ(), Canvas.topSlab(PoolStyle.COPING));
                int i = u + q.getStepX() * 2, j = b / 2 + q.getStepZ() * 2;
                c.fall(i, y + 4, j);
            }
        }
        // the band of round windows: over the walkway, which is a colonnade under it
        for (int u = 2; u <= a - 2; u++) for (int v : new int[]{2, b - 2}) {
            c.fill(u, y + 4, v, u, y + 10, v, (BlockState) null);
            double x = Math.floorMod(u - 2, 6) - 2.5;
            for (int h = 5; h <= 8; h++) if (x * x + (h - 6.5) * (h - 6.5) <= 2.6) c.set(u, y + h, v, PoolBlocks.BLUE_GLOW);
        }
        for (int u = 0; u <= a; u++) for (int v = 0; v <= b; v++) if (v < 2 || v > b - 2) c.fill(u, y + 4, v, u, y + 11, v, u % 6 == 3 && v % 3 == 1 ? c.lamp(3, Direction.DOWN) : null);
        c.fill(a / 2 - 2, y + 5, b - 2, a / 2 + 2, y + 8, b - 2, PoolStyle.GLASS);                   // the dark window
        c.fill(a / 2 - 2, y + 5, b - 1, a / 2 + 2, y + 8, b, AIR);
    }
}
