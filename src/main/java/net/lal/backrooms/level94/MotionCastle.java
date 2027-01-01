package net.lal.backrooms.level94;

import static net.lal.backrooms.level94.Level94Blocks.*;
import static net.lal.backrooms.level94.MotionPlan.CASTLE_X;
import static net.lal.backrooms.level94.MotionPlan.CASTLE_Z;
import static net.lal.backrooms.level94.MotionPlan.CONE_H;
import static net.lal.backrooms.level94.MotionPlan.CONE_R;
import static net.lal.backrooms.level94.MotionPlan.CONE_TOP_R;
import static net.lal.backrooms.level94.MotionPlan.GROUND;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.WEST;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The castle on its mountain of glass, and the pit out on the hills. You climb the mountain by one long winding path, once round from the
 * south; the glass can't be seen until you're close (see {@link MountainFade}), so from the town the castle hangs in the air over a thread
 * of path. The fun-house is far below it, under the ground, down the round stair in the castle's side tower.
 */
public final class MotionCastle {
    private MotionCastle() {}

    /** Where you stand in the castle. */
    public static final int TOP = GROUND + CONE_H;
    /** The castle looks south: how far in front of its middle the gate stands, and the throne behind. */
    public static final int GATE = 18, THRONE_V = 11;
    public static final BlockPos GATE_AT = new BlockPos(CASTLE_X, TOP, CASTLE_Z + GATE), KING_AT = new BlockPos(CASTLE_X, TOP, CASTLE_Z - THRONE_V + 3);

    static void draw(MotionCanvas d, MotionPlan p) {
        if (d.touches(CASTLE_X - CONE_R - 1, CASTLE_Z - CONE_R - 1, CASTLE_X + CONE_R + 1, CASTLE_Z + CONE_R + 1)) {
            mountain(d);
            MotionCanvas.Frame f = d.frame(CASTLE_X, TOP, CASTLE_Z, SOUTH, false);
            castle(f);
            MotionFun.draw(d);
            stair(d, f);
        }
        if (d.touches(MotionPlan.PIT_X - MotionPlan.PIT_R, MotionPlan.PIT_Z - MotionPlan.PIT_R, MotionPlan.PIT_X + MotionPlan.PIT_R, MotionPlan.PIT_Z + MotionPlan.PIT_R)) pit(d);
    }

    // ------------------------------------------------------------------ the mountain

    private static double cone(double r) {
        double t = Math.max(0, Math.min(1, (CONE_R - r) / (CONE_R - CONE_TOP_R)));
        return CONE_H * (.8 * t + .2 * MotionPlan.smooth(t));
    }

    /** Where the path is at this angle (0 at the south, once round to 1): how far out. */
    private static double pathRadius(double turn) { return CONE_R - 4 - (CONE_R - CONE_TOP_R - 6) * turn; }

    private static double turn(double dx, double dz) {
        double t = Math.atan2(dx, dz) / (Math.PI * 2);                                      // 0 at the south, round by the east
        return t < 0 ? t + 1 : t;
    }

    /** How high over the land the mountain is here (0: it isn't), and whether the path runs over it. */
    static double high(double dx, double dz) {
        double r = Math.hypot(dx, dz);
        if (r >= CONE_R) return 0;
        double q = pathRadius(turn(dx, dz));
        return Math.round((Math.abs(r - q) < 2.4 ? cone(q) : cone(r)) * 8) / 8.0;
    }

    /** The lowest block of its shell here, so that there's no gap on to the next column down. */
    static int foot(double dx, double dz, double h) {
        double low = Math.min(Math.min(high(dx + 1, dz), high(dx - 1, dz)), Math.min(high(dx, dz + 1), high(dx, dz - 1)));
        return Math.max(0, Math.min((int) Math.floor(low), (int) Math.floor(h) - 1));
    }

    static boolean onPath(double dx, double dz) {
        double r = Math.hypot(dx, dz);
        return r < CONE_R && r > CONE_TOP_R && Math.abs(r - pathRadius(turn(dx, dz))) < 2.4;
    }

    private static void mountain(MotionCanvas d) {
        for (int x = d.minX; x <= d.maxX; x++)
            for (int z = d.minZ; z <= d.maxZ; z++) {
                double dx = x + .5 - CASTLE_X - .5, dz = z + .5 - CASTLE_Z - .5, r = Math.hypot(dx, dz);
                double h = high(dx, dz);
                if (h <= 0) continue;
                if (r <= CONE_TOP_R) {                                                      // the lawn on top
                    d.put(x, TOP - 3, z, DIRT);
                    if (Math.floorMod(x, 9) == 4 && Math.floorMod(z, 9) == 4)              // (nothing seen: daylight, where the lawn would throw a black shadow through the glass)
                        for (int y : new int[]{GROUND + 3, GROUND + 14, GROUND + 26, TOP - 5}) d.put(x, y, z, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 13));
                    for (int k = 1; k <= 2; k++) d.put(x, TOP - k, z, MotionBlocks.TURF.defaultBlockState().setValue(MotionBlocks.Turf.TONE, 1));
                    continue;
                }
                int full = (int) Math.floor(h), part = (int) Math.round((h - full) * 8), from = foot(dx, dz, h);
                boolean path = onPath(dx, dz);
                BlockState glass = MotionBlocks.GLASS.defaultBlockState(), pave = MotionBlocks.PAVING.defaultBlockState();
                for (int y = from; y < full; y++) d.put(x, GROUND + y, z, path && y == full - 1 ? pave : glass);
                if (part > 0) d.put(x, GROUND + full, z, (path ? pave : glass).setValue(MotionBlocks.Layer.LAYERS, part));
                // a low kerb on the path's outer side
                if (path && r - pathRadius(turn(dx, dz)) > 1.5) {
                    int y = GROUND + full;
                    d.put(x, y, z, MotionBlocks.KERB.defaultBlockState().setValue(MotionBlocks.Layer.LAYERS, Math.min(8, part + 3)));
                }
            }
    }

    // ------------------------------------------------------------------ the castle

    private static void round(MotionCanvas.Frame f, int cu, int cv, double r, int from, int high, Block roof, boolean hollow) {
        int n = (int) Math.ceil(r) + 1;
        for (int u = -n; u <= n; u++)
            for (int v = -n; v <= n; v++) {
                double q = Math.hypot(u, v);
                if (q <= r) for (int dy = from; dy < high; dy++) {
                    if (hollow && q <= r - 1.4 && dy >= 0) { f.air(cu + u, dy, cv + v); continue; }
                    boolean band = dy == high - 3 || dy == 0;
                    f.set(cu + u, dy, cv + v, band ? MotionBlocks.CASTLE_DARK : MotionBlocks.CASTLE);
                }
                if (q <= r + .9) f.set(cu + u, high, cv + v, MotionBlocks.CASTLE_DARK);
                if (roof != null) for (int k = 0; k < r * 2 + 2; k++) if (q <= r + .9 - k * .5) f.set(cu + u, high + 1 + k, cv + v, roof);
            }
        for (int dy = Math.max(4, from + 3); dy < high - 3; dy += 5)
            for (Direction s : Direction.Plane.HORIZONTAL) f.put_(cu + s.getStepX() * (int) r, dy, cv + s.getStepZ() * (int) r, MotionBlocks.ARROWSLIT, s);
        if (roof != null) { f.set(cu, high + (int) (r * 2) + 3, cv, POST); f.set(cu, high + (int) (r * 2) + 4, cv, POST); f.put_(cu + 1, high + (int) (r * 2) + 4, cv, TAPESTRY, NORTH); }
    }

    private static void castle(MotionCanvas.Frame f) {
        int W = 18;
        // the yard
        for (int u = -W; u <= W; u++)
            for (int v = -W; v <= W; v++) f.set(u, -1, v, Math.abs(u) <= 2 || (u * u + (v + 11) * (v + 11) < 30) ? MotionBlocks.PAVING : MotionBlocks.TURF);
        for (int u = -2; u <= 2; u++) for (int v = -CONE_TOP_R; v < -W; v++) f.set(u, -1, v, MotionBlocks.PAVING);
        // the wall round it, two thick, with a walk along the top
        for (int a = -W; a <= W; a++)
            for (int t = 0; t < 2; t++)
                for (int side = 0; side < 4; side++) {
                    int u = side == 0 ? a : side == 1 ? a : side == 2 ? -W + t : W - t, v = side == 0 ? -W + t : side == 1 ? W - t : a;
                    f.box(u, 0, v, u, 7, v, MotionBlocks.CASTLE);
                    f.set(u, 7, v, MotionBlocks.CASTLE_DARK);
                    if (t == 0) { f.set(u, 8, v, MotionBlocks.CASTLE); if (Math.floorMod(a, 3) != 0) f.set(u, 9, v, MotionBlocks.CASTLE); }
                }
        for (int su = -1; su <= 1; su += 2) for (int sv = -1; sv <= 1; sv += 2) round(f, su * W, sv * W, 4.3, -1, 15, CASTLE_ROOF, false);
        // steps up to the walk, inside the west wall
        for (int k = 0; k < 8; k++) { f.box(-W + 2, 0, 2 - k, -W + 3, k, 2 - k, MotionBlocks.CASTLE); f.stairs(-W + 2, k, 2 - k, MotionBlocks.CASTLE_STAIRS, NORTH); f.stairs(-W + 3, k, 2 - k, MotionBlocks.CASTLE_STAIRS, NORTH); }
        // the gatehouse
        for (int s = -1; s <= 1; s += 2) round(f, s * 5, -W, 2.6, -1, 13, CASTLE_ROOF, false);
        f.box(-3, 0, -W, 3, 10, -W + 1, MotionBlocks.CASTLE);
        f.box(-3, 11, -W, 3, 11, -W + 1, MotionBlocks.CASTLE_DARK);
        f.clear(-1, 0, -W, 1, 4, -W + 1);
        f.put_(0, 7, -W - 1, WALL_CLOCK, NORTH);
        for (int s = -1; s <= 1; s += 2) f.put_(s * 2, 4, -W - 1, TAPESTRY, NORTH);
        gate(f, true);
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 3; k++) f.set(s * 4, k, -W + 4, MotionBlocks.LAMP_POST.defaultBlockState().setValue(MotionBlocks.LampPost.PART, k));
        keep(f);
    }

    /** The bars across the gate, or none (they go up at night: {@link Level94}). */
    private static void gate(MotionCanvas.Frame f, boolean shut) {
        for (int u = -1; u <= 1; u++) for (int dy = 0; dy <= 4; dy++) f.set(u, dy, -GATE, shut ? GATE_BARS : Blocks.AIR);
    }

    private static void keep(MotionCanvas.Frame f) {
        int hw = 10, v0 = -6, v1 = 14, high = 21;
        for (int u = -hw; u <= hw; u++)
            for (int v = v0; v <= v1; v++) {
                boolean wall = Math.abs(u) >= hw - 1 || v <= v0 + 1 || v >= v1 - 1, out = Math.abs(u) == hw || v == v0 || v == v1;
                for (int dy = -1; dy <= high; dy++) {
                    Block b = dy == -1 ? u % 7 == 0 ? MotionBlocks.CHECK_BLACK : MotionBlocks.CHECK_BLUE : wall ? dy == 11 || dy == high ? MotionBlocks.CASTLE_DARK : MotionBlocks.CASTLE
                            : dy == 11 || dy == high ? MotionBlocks.FLOOR : Blocks.AIR;
                    f.set(u, dy, v, b);
                }
                if (out) { f.set(u, high + 1, v, MotionBlocks.CASTLE); if (Math.floorMod(u + v, 3) != 0) f.set(u, high + 2, v, MotionBlocks.CASTLE); }
            }
        for (int su = -1; su <= 1; su += 2) for (int v : new int[]{v0, v1}) round(f, su * hw, v, 2.6, 8, high + 6, CASTLE_ROOF, false);
        // tall windows, two rows
        for (int dy : new int[]{3, 14}) {
            for (int v = v0 + 4; v <= v1 - 4; v += 3)
                for (int s = -1; s <= 1; s += 2) { if (s > 0 && v > 0 && v < 9 && dy < 11) continue; for (int k = 0; k < 4; k++) { f.put_(s * hw, dy + k, v, MotionBlocks.ARROWSLIT, s < 0 ? WEST : EAST); f.air(s * (hw - 1), dy + k, v); } }
            for (int u = -6; u <= 6; u += 4) for (int k = 0; k < 4; k++) { if (dy < 11 && Math.abs(u) < 3) continue; f.put_(u, dy + k, v0, MotionBlocks.ARROWSLIT, NORTH); f.air(u, dy + k, v0 + 1); }
        }
        // the way in
        f.clear(-1, 0, v0, 1, 3, v0 + 1);
        f.box(-2, 4, v0 - 1, 2, 4, v0 - 1, MotionBlocks.CASTLE_DARK);
        // the throne room
        for (int v = v0; v <= THRONE_V; v++) for (int u = -1; u <= 1; u++) f.put_(u, 0, v, MotionBlocks.CARPET, NORTH);
        f.box(-3, 0, THRONE_V - 1, 3, 0, 12, MotionBlocks.CASTLE_DARK);
        for (int u = -3; u <= 3; u++) f.stairs(u, 0, THRONE_V - 2, MotionBlocks.CASTLE_STAIRS, SOUTH);
        f.put_(0, 1, THRONE_V, THRONE, NORTH);
        f.put_(0, 0, 4, STAR_RUG, NORTH);
        for (int s = -1; s <= 1; s += 2) {
            f.put_(s * 2, 1, THRONE_V, CANDELABRA, NORTH);
            for (int v = -2; v <= 7; v += 3) {
                f.box(s * 4, 0, v, s * 4, 10, v, CANDY_PILLAR);
                f.thing(s * 4, 0, v + 1, SUIT_OF_ARMOR, s < 0 ? EAST : WEST);
                f.thing(s * 3, 4, v, LANTERN, NORTH);
            }
            for (int u = 1; u <= 3; u++) f.thing(s * u, 5, 12, TAPESTRY, NORTH);
        }
        for (int u = -6; u <= 6; u += 3) for (int v = -2; v <= 10; v += 4) f.thing(u, 10, v, CEILING_LAMP, NORTH);
        // the stairs to the great hall, up the west wall
        for (int k = 0; k <= 11; k++)
            for (int u = -8; u <= -7; u++) {
                f.stairs(u, k, k, MotionBlocks.CASTLE_STAIRS, SOUTH);
                for (int dy = 0; dy < k; dy++) f.set(u, dy, k, MotionBlocks.CASTLE);
                if (k >= 5) f.air(u, 11, k);
                if (k == 11) f.stairs(u, 11, k, MotionBlocks.CASTLE_STAIRS, SOUTH);
            }
        for (int k = 5; k <= 11; k++) f.put_(-6, 12, k, MotionBlocks.RAIL, WEST);
        // the great hall: the long table, books down one side, arms and coffers down the other
        int h = 12;
        for (int v = -2; v <= 9; v++) { f.put_(0, h, v, BANQUET_TABLE, NORTH); if (v % 2 == 0) { f.thing(-1, h, v, ARMCHAIR, EAST); f.thing(1, h, v, ARMCHAIR, WEST); } if (v % 4 == 0) f.thing(0, h + 1, v, CANDELABRA, NORTH); }
        for (int v = -4; v <= 3; v++) for (int k = 0; k < 2; k++) if (Math.floorMod(v - v0 - 4, 3) != 0 || k == 0) f.thing(-8, h + k, v, BOOKSHELF, EAST);
        for (int v = -3; v <= 11; v += 2) f.thing(8, h, v, v % 4 == 1 ? COFFER : v % 4 == 3 ? WEAPON_RACK : SUIT_OF_ARMOR, WEST);
        for (int u = 2; u <= 6; u += 2) f.thing(u, h, 12, u == 4 ? COFFER : SUIT_OF_ARMOR, NORTH);
        f.thing(-3, h, 12, FIREPLACE, NORTH);
        f.thing(-2, h, 12, FIREPLACE, NORTH);
        for (int u = -4; u <= 4; u += 4) for (int v = -3; v <= 11; v += 4) f.thing(u, 20, v, CEILING_LAMP, NORTH);
        for (int u = -6; u <= 6; u += 3) f.thing(u, h + 4, 12, TAPESTRY, NORTH);
    }

    // ------------------------------------------------------------------ the round stair down to the fun-house

    /** The stair tower's middle, in the castle's own directions; its ring of steps is two out from that. */
    public static final int STAIR_U = 14, STAIR_V = 4;

    private static void stair(MotionCanvas d, MotionCanvas.Frame f) {
        int cu = STAIR_U, cv = STAIR_V, down = TOP - MotionFun.FLOOR;
        for (int u = -3; u <= 3; u++)
            for (int v = -3; v <= 3; v++) {
                int m = Math.max(Math.abs(u), Math.abs(v));
                for (int dy = -down - 1; dy <= 17; dy++) {
                    if (m == 3 && dy < -3 && dy >= -CONE_H) f.set(cu + u, dy, cv + v, MotionBlocks.GLASS);                // hanging in the middle of the mountain: clear, like it
                    else if (m == 3) f.set(cu + u, dy, cv + v, dy == 17 || Math.abs(u) == 3 && Math.abs(v) == 3 ? MotionBlocks.CASTLE_DARK : MotionBlocks.CASTLE);
                    else if (m == 0) f.set(cu + u, dy, cv + v, Math.floorMod(dy, 4) == 2 ? DREAM_LIGHT : MotionBlocks.CASTLE_DARK);
                    else if (m == 1) f.set(cu + u, dy, cv + v, dy < -3 && dy >= -CONE_H ? MotionBlocks.GLASS : Math.floorMod(dy, 6) == 2 && Math.abs(u) + Math.abs(v) == 1 ? DREAM_LIGHT : MotionBlocks.CASTLE_DARK);
                    else f.air(cu + u, dy, cv + v);
                }
                for (int k = 0; k <= 5; k++) if (m <= 4 - k) f.set(cu + u, 18 + k, cv + v, CASTLE_ROOF);
                if (m == 2) { f.set(cu + u, -down - 1, cv + v, MotionBlocks.CHECK_BLUE); f.set(cu + u, 7, cv + v, MotionBlocks.CASTLE_DARK); }
            }
        int n = down * 2, u = -2, v = 0;                                                    // from the door on the keep's side, round and round
        for (int k = 0; k < n; k++) {
            boolean top = k % 2 == 0;
            f.set(cu + u, top ? -k / 2 - 1 : -(k + 1) / 2, cv + v, MotionCanvas.slab(MotionBlocks.CASTLE_SLAB, top));
            int nu = u, nv = v;
            if (u == -2 && v < 2) nv++;
            else if (v == 2 && u < 2) nu++;
            else if (u == 2 && v > -2) nv--;
            else nu--;
            u = nu;
            v = nv;
        }
        for (int dy = 0; dy <= 2; dy++) for (int q = 9; q <= 11; q++) f.air(q, dy, cv);
        f.set(10, -1, cv, MotionBlocks.PAVING);
        f.set(11, -1, cv, MotionBlocks.PAVING);
        for (int dy = 0; dy <= 2; dy++) { f.air(cu - 3, -down + dy, cv); f.air(cu - 4, -down + dy, cv); }
        f.put_(9, 3, cv, WALL_CLOCK, WEST);
    }

    private static final Block DREAM_LIGHT = net.lal.backrooms.dreamworld.DreamBlocks.LAMP;

    // ------------------------------------------------------------------ the pit

    /** How far the pit's wall has dropped, this far from the middle: shallow at the rim, steepening to the shaft. */
    static int depth(double r) {
        if (r <= MotionPlan.PIT_TUBE) return 400;
        if (r >= MotionPlan.PIT_R) return 0;
        return (int) Math.round(58 * Math.pow(1 - (r - MotionPlan.PIT_TUBE) / (MotionPlan.PIT_R - MotionPlan.PIT_TUBE), 2.4));
    }

    private static void pit(MotionCanvas d) {
        for (int x = d.minX; x <= d.maxX; x++)
            for (int z = d.minZ; z <= d.maxZ; z++) {
                double r = Math.hypot(x - MotionPlan.PIT_X, z - MotionPlan.PIT_Z);
                if (r >= MotionPlan.PIT_R) continue;
                int top = (int) Math.floor(d.near.height(x + .5, z + .5)) - 1, floor = Math.max(1, top - depth(r));
                if (r > MotionPlan.PIT_R - 1.2 && floor == top) continue;
                for (int y = floor + 1; y <= top + 4; y++) d.air(x, y, z);
                for (int y = r <= MotionPlan.PIT_TUBE + 2 ? 1 : Math.max(1, floor - 9); y <= floor; y++)
                    d.put(x, y, z, MotionBlocks.TURF.defaultBlockState().setValue(MotionBlocks.Turf.TONE, Math.floorMod(y / 3, 2) + (y < 30 ? 0 : 1)));
                if (r <= MotionPlan.PIT_TUBE) for (int y = 0; y <= top + 4; y++) d.air(x, y, z);
            }
    }

    /** Rungs, for the fun-house. */
    static BlockState ladder(Direction out) { return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out); }
}
