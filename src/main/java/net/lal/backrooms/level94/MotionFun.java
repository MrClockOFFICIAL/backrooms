package net.lal.backrooms.level94;

import static net.lal.backrooms.level94.Level94Blocks.*;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.WEST;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The castle's fun-house, far underground: one huge bright hall with a climbing frame four floors high in it, slides running down into
 * ball pits, and a row of smaller rooms along the far side, each with its own idea of fun. After the play-centre pictures.
 */
public final class MotionFun {
    private MotionFun() {}

    /** Where you stand in it. */
    public static final int FLOOR = 40;
    /** The hall, in the castle's own directions, and its height. */
    public static final int U0 = -46, U1 = 10, V0 = -26, V1 = 20, HIGH = 20;

    static void draw(MotionCanvas d) {
        MotionCanvas.Frame f = d.frame(MotionPlan.CASTLE_X, FLOOR, MotionPlan.CASTLE_Z, SOUTH, false);
        hall(f);
        frame(f, -30, -12, 6, 5);
        pits(f);
        for (int k = 0; k < 5; k++) room(f, k, U0 + 6 + k * 11, V1 + 6);
        odds(f);
    }

    private static final Block LIGHT = net.lal.backrooms.dreamworld.DreamBlocks.LAMP;

    private static void hall(MotionCanvas.Frame f) {
        for (int u = U0; u <= U1; u++)
            for (int v = V0; v <= V1; v++) {
                boolean wall = u == U0 || u == U1 || v == V0 || v == V1;
                f.set(u, -1, v, Math.floorMod(u, 7) == 3 && Math.floorMod(v, 7) == 3 ? LIGHT : (Math.floorDiv(u, 14) + Math.floorDiv(v, 14) & 1) == 0 ? MotionBlocks.CHECK_BLUE : MotionBlocks.CHECK_BLACK);
                f.set(u, HIGH, v, Math.floorMod(u, 6) == 0 && Math.floorMod(v, 6) == 0 ? LIGHT : MotionBlocks.CEILING);
                int along = u == U0 || u == U1 ? v : u;
                for (int dy = 0; dy < HIGH; dy++)
                    if (wall) f.set(u, dy, v, dy < 4 ? MotionBlocks.VINYL[Math.floorMod(Math.floorDiv(along, 4), 4)] : dy == 4 ? along % 4 == 0 ? LIGHT : MotionBlocks.TRIM : dy == 13 && Math.floorMod(along, 8) < 2 ? LIGHT : MotionBlocks.PAPERS.get(3));
                    else f.air(u, dy, v);
            }
        // striped pillars all the way up, lit
        for (int u = U0 + 8; u < U1; u += 12) for (int v : new int[]{V0 + 4, V1 - 4}) { f.box(u, 0, v, u, HIGH - 1, v, CANDY_PILLAR); for (int dy = 6; dy < HIGH; dy += 7) f.set(u, dy, v, LIGHT); }
    }

    /** The climbing frame: padded poles every four blocks, a deck on every floor, nets round the sides, and ways up from each to the next. */
    private static void frame(MotionCanvas.Frame f, int u0, int v0, int nu, int nv) {
        int w = nu * 4, dep = nv * 4;
        for (int l = 1; l <= 4; l++) {
            int y = l * 4 - 1;                                                               // each deck is a smaller one than the last
            int in = (l - 1) * 2;
            for (int u = in; u <= w - in; u++)
                for (int v = in; v <= dep - in; v++) {
                    f.set(u0 + u, y, v0 + v, MotionBlocks.VINYL[Math.floorMod(u / 4 + v / 4 + l, 4)]);
                    boolean eu = u == in || u == w - in, ev = v == in || v == dep - in;
                    if (u % 4 == 0 && v % 4 == 0) for (int dy = y - 3; dy < y; dy++) f.put_(u0 + u, dy, v0 + v, MotionBlocks.POLE[Math.floorMod(u / 4 + v / 4, 4)], NORTH);
                    else if ((eu || ev) && l > 1 && Math.floorMod(u + v, 8) > 1) for (int dy = y - 3; dy < y - 1; dy++) if (f.at(u0 + u, dy, v0 + v).isAir()) f.put_(u0 + u, dy, v0 + v, MotionBlocks.NET, ev ? NORTH : EAST);
                }
            // lit from under each deck
            for (int u = in + 2; u < w - in; u += 8) for (int v = in + 2; v < dep - in; v += 8) f.set(u0 + u, y, v0 + v, LIGHT);
        }
        for (int l = 0; l < 4; l++) {                                                        // a ladder up a padded post, from each floor to the next, at a different end each time
            int u = u0 + (l % 2 == 0 ? 9 : w - 9), v = v0 + (l < 2 ? 9 : dep - 9), y = l * 4;
            f.box(u, y, v, u, y + 2, v, MotionBlocks.VINYL[l]);
            for (int dy = 0; dy <= 3; dy++) f.set(u, y + dy, v - 1, MotionCastle.ladder(f.dir(NORTH)));
            f.set(u, y + 3, v, MotionBlocks.VINYL[l]);
        }
        // soft steps up to the first deck, for anybody who doesn't like ladders
        for (int k = 0; k < 4; k++) f.box(u0 + w + 1 + k, 0, v0 + 6, u0 + w + 1 + k, 2 - k, v0 + 10, MotionBlocks.VINYL[(k + 1) % 4]);
        // the slides: from the first, second and third decks, down past everything else
        slide(f, u0 + 6, v0, 4, 0, NORTH);
        slide(f, u0 + 14, v0 + 2, 8, 1, NORTH);
        slide(f, u0 + 19, v0 + 4, 12, 2, NORTH);
        slide(f, u0 + 10, v0 + dep, 4, 3, SOUTH);
        slide(f, u0, v0 + 12, 4, 1, WEST);
        slide(f, u0 + 2, v0 + 6, 8, 0, WEST);
    }

    /** A straight slide two wide, from a deck's edge ({@code high} up) down to the floor, that way. */
    private static void slide(MotionCanvas.Frame f, int u, int v, int high, int colour, Direction way) {
        for (int w = 0; w < 2; w++) {
            int su = way.getAxis() == Direction.Axis.Z ? w : 0, sv = way.getAxis() == Direction.Axis.Z ? 0 : w;
            for (int k = 0; k < high; k++) {
                int uu = u + su + way.getStepX() * (k + 1), vv = v + sv + way.getStepZ() * (k + 1), y = high - 1 - k;
                Direction up = way.getOpposite(), side = way.getAxis() == Direction.Axis.Z ? w == 0 ? WEST : EAST : w == 0 ? NORTH : SOUTH;
                for (int dy = 0; dy <= 3; dy++) f.air(uu, y + dy, vv);
                f.set(uu, y, vv, MotionBlocks.SLIDE[colour].defaultBlockState().setValue(DecorBlock.FACING, f.dir(up))
                        .setValue(MotionBlocks.Slide.EDGE, f.dir(side) == f.dir(up).getCounterClockWise() ? MotionBlocks.Edge.LEFT : MotionBlocks.Edge.RIGHT));
                if (y > 0 && k % 4 == 3) for (int dy = 0; dy < y; dy++) if (f.at(uu, dy, vv).isAir()) f.put_(uu, dy, vv, MotionBlocks.POLE[(colour + 1) % 4], NORTH);
            }
            for (int dy = 0; dy < 3; dy++) f.air(u + su, high + dy, v + sv);                  // no net across the top of it
        }
    }

    /** Two pits of balls, sunk into the floor where the slides come down: a big one in front, a round one at the side. */
    private static void pits(MotionCanvas.Frame f) {
        for (int u = -30; u <= -4; u++)
            for (int v = -25; v <= -17; v++) {
                boolean rim = u == -30 || u == -4 || v == -25;
                if (f.at(u, 0, v).getBlock() instanceof MotionBlocks.Slide || !f.at(u, 0, v).isAir()) continue;
                f.set(u, -2, v, MotionBlocks.VINYL[1]);
                f.set(u, -1, v, rim ? MotionBlocks.VINYL[Math.floorMod(u + v, 4)] : BALL_PIT);
            }
        for (int u = -45; u <= -35; u++)
            for (int v = -6; v <= 6; v++) {
                double r = Math.hypot(u + 40, v * .85);
                if (r > 5.4 || !f.at(u, 0, v).isAir()) continue;
                f.set(u, -2, v, MotionBlocks.VINYL[2]);
                f.set(u, -1, v, r > 4.6 ? MotionBlocks.VINYL[0] : BALL_PIT);
            }
    }

    /** Big soft shapes about the floor, tables, a carousel with nobody on it. */
    private static void odds(MotionCanvas.Frame f) {
        for (int k = 0; k < 5; k++) f.box(1 + k % 2 * 3, 0, -22 + k * 3, 2 + k % 2 * 3, 1 - k % 2, -21 + k * 3, MotionBlocks.VINYL[k % 4]);
        for (int u = 1; u <= 7; u += 3) for (int v = 9; v <= 14; v += 4) { f.thing(u, 0, v, ROUND_TABLE, NORTH); f.thing(u + 1, 0, v, ARMCHAIR, WEST); }
        int cu = -39, cv = 13;                                                               // the carousel
        for (int u = -5; u <= 5; u++)
            for (int v = -5; v <= 5; v++) {
                double r = Math.hypot(u, v);
                if (r > 5.3) continue;
                f.set(cu + u, 0, cv + v, r > 4.5 ? MotionCanvas.slab(MotionBlocks.FLOOR_SLAB, false) : MotionBlocks.FLOOR.defaultBlockState());
                if (r > 4.5) continue;
                f.set(cu + u, 5, cv + v, MotionBlocks.VINYL[Math.floorMod((int) Math.floor(Math.atan2(v, u) * 8 / Math.PI), 2) * 2]);
                if (r < 3) f.set(cu + u, 6, cv + v, MotionBlocks.VINYL[0]);
                if (r < 1.5) f.set(cu + u, 7, cv + v, MotionBlocks.VINYL[2]);
            }
        f.box(cu, 1, cv, cu, 4, cv, CANDY_PILLAR);
        for (int k = 0; k < 6; k++) {
            int u = cu + (int) Math.round(Math.cos(k * Math.PI / 3) * 3), v = cv + (int) Math.round(Math.sin(k * Math.PI / 3) * 3);
            f.set(u, 1, v, MotionBlocks.VINYL[k % 4]);
            for (int dy = 2; dy <= 4; dy++) f.put_(u, dy, v, MotionBlocks.POLE[(k + 1) % 4], NORTH);
        }
    }

    // ------------------------------------------------------------------ the rooms down the far side

    /** Ten by ten, seven high, behind a doorway in the hall's back wall; {@code cu, cv} is its middle. */
    private static void room(MotionCanvas.Frame f, int kind, int cu, int cv) {
        f.box(cu - 5, -1, cv - 5, cu + 5, 8, cv + 5, MotionBlocks.PAPERS.get(kind % 4));
        f.box(cu - 5, -1, cv - 5, cu + 5, -1, cv + 5, kind % 2 == 0 ? MotionBlocks.CHECK_BLACK : MotionBlocks.CHECK_BLUE);
        f.box(cu - 5, 8, cv - 5, cu + 5, 8, cv + 5, MotionBlocks.CEILING);
        f.clear(cu - 4, 0, cv - 4, cu + 4, 7, cv + 4);
        f.clear(cu - 1, 0, V1, cu + 1, 3, cv - 5);
        for (int s = -1; s <= 1; s += 2) f.box(cu + s * 2, 0, V1 - 1, cu + s * 2, 3, V1 - 1, CANDY_PILLAR);
        for (int s = -3; s <= 3; s += 3) for (int t = -3; t <= 3; t += 3) f.set(cu + s, 8, cv + t, LIGHT);
        for (int s = -5; s <= 5; s += 10) for (int t = -3; t <= 3; t += 3) f.set(cu + s, 4, cv + t, LIGHT);
        switch (kind) {
            case 0 -> {                                                                    // the studio: Motion itself, very small, on a table
                for (int u = -3; u <= 3; u++)
                    for (int v = -2; v <= 3; v++) {
                        f.put_(cu + u, 0, cv + v, WORKBENCH, NORTH);
                        boolean road = u == 0 || v == 0;
                        int hill = road ? 1 : Math.max(1, 6 - Math.abs(Math.abs(u) - 2) * 2 - Math.abs(Math.abs(v) - 2));
                        f.set(cu + u, 1, cv + v, road ? MotionBlocks.ROAD.defaultBlockState().setValue(MotionBlocks.Layer.LAYERS, 1) : MotionBlocks.TURF.defaultBlockState().setValue(MotionBlocks.Layer.LAYERS, hill));
                    }
                f.put_(cu - 4, 0, cv + 4, STANDING_LAMP, NORTH);
                f.put_(cu + 4, 0, cv + 4, BOOKSHELF, NORTH);
            }
            case 1 -> {                                                                    // padding, with a burrow through it one block high
                for (int u = -4; u <= 4; u++) for (int v = -3; v <= 4; v++) for (int dy = 0; dy < 4; dy++) f.set(cu + u, dy, cv + v, MotionBlocks.VINYL[Math.floorMod(Math.floorDiv(u, 2) + Math.floorDiv(v, 2) + dy / 2, 4)]);
                for (int u = -4; u <= 4; u++) f.air(cu + u, 0, cv);
                for (int v = -3; v <= 0; v++) f.air(cu, 0, cv + v);
                for (int v = 0; v <= 3; v++) { f.air(cu - 4, 0, cv + v); f.air(cu + 3, 0, cv + v); }
                f.box(cu - 1, 0, cv + 2, cu + 1, 1, cv + 3, Blocks.AIR);
                f.box(cu - 4, 0, cv + 3, cu - 2, 0, cv + 3, Blocks.AIR);
                f.set(cu, 1, cv + 4, LIGHT);
            }
            case 2 -> {                                                                    // a stage, an empty throne on it, chairs looking at it
                f.box(cu - 4, 0, cv + 2, cu + 4, 0, cv + 4, MotionBlocks.VINYL[0]);
                f.put_(cu, 1, cv + 3, THRONE, NORTH);
                for (int u = -4; u <= 4; u += 2) f.thing(cu + u, 4, cv + 4, TAPESTRY, NORTH);
                for (int u = -3; u <= 3; u += 2) for (int v = -3; v <= 0; v += 2) f.thing(cu + u, 0, cv + v, ARMCHAIR, SOUTH);
            }
            case 3 -> {                                                                    // a room in the room, and a smaller one in that
                for (int r = 4; r >= 2; r -= 2)
                    for (int u = -r; u <= r; u++)
                        for (int v = -r; v <= r; v++) {
                            if (Math.max(Math.abs(u), Math.abs(v)) != r || r == 4 && v == -4) continue;
                            boolean way = u == 0 && v == (r == 4 ? -4 : r);
                            for (int dy = way ? 2 : 0; dy < r + 1; dy++) f.set(cu + u, dy, cv + v, r == 4 ? MotionBlocks.PAPER_ROSE : MotionBlocks.PAPER_GREEN);
                        }
                f.box(cu - 2, 3, cv - 2, cu + 2, 3, cv + 2, MotionBlocks.CEILING);
                f.put_(cu, 0, cv, STAR_RUG, NORTH);
                f.thing(cu, 2, cv, LANTERN, NORTH);
            }
            default -> {                                                                   // mirrors
                for (int u = -4; u <= 4; u += 2) for (int v = -3; v <= 4; v++) if (Math.floorMod(v * 3 + u, 5) != 0) f.box(cu + u, 0, cv + v, cu + u, 3, cv + v, MIRROR);
                f.clear(cu - 1, 0, cv - 4, cu + 1, 3, cv - 3);
            }
        }
    }
}
