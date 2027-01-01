package net.lal.backrooms.level94;

import static net.lal.backrooms.level94.Level94Blocks.*;
import static net.minecraft.core.Direction.EAST;
import static net.minecraft.core.Direction.NORTH;
import static net.minecraft.core.Direction.SOUTH;
import static net.minecraft.core.Direction.WEST;

import net.lal.backrooms.level94.MotionPlan.Kind;
import net.lal.backrooms.level94.MotionPlan.Spot;
import net.lal.backrooms.level94.MotionPlan.Thing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** What stands on Motion's land: the square, the shops, the houses and their insides, water towers, trees, signs, cars, and the odd things. */
final class MotionTown {
    private MotionTown() {}

    /** 1 in this many houses has an odd mint-green door in its kitchen (as before the remodel: 12 in 100). */
    private static final double ODD_DOOR = .12;

    static void draw(MotionCanvas d, MotionPlan p) {
        if (d.touches(-24, -20, 24, 20)) square(d);
        for (Thing t : d.near.things) if (t.kind() != 5 && t.kind() != 6) thing(d, p, t);
        for (Spot s : d.near.spots) {
            if (!d.touches(s.x() - 24, s.z() - 24, s.x() + 24, s.z() + 24)) continue;
            switch (s.kind()) {
                case HOUSE, COTTAGE -> { yard(d, s); house(d, p, s); }
                case SHOP -> shop(d, s);
                case TOWER -> tower(d, s.x(), s.y(), s.z());
                case TREE -> tree(d, s.x(), s.y(), s.z(), 5, s.seed(), true);
                case BEDROOM -> bedroom(d, s);
                case LONE_WALL -> loneWall(d, s);
                case PARKED -> parked(d, s);
                case CELLAR -> cellar(d, s);
                case POND -> pond(d, s);
                default -> {}
            }
        }
        for (Thing t : d.near.things) if (t.kind() == 5 || t.kind() == 6) car(d, t.x(), MotionPlan.GROUND, t.z(), t.face(), t.kind() == 6, t.seed());
    }

    private static double unit(long seed, int salt) { return (MotionPlan.hash(seed, salt, 7, 11) >>> 11) * 0x1.0p-53; }

    private static int pick(long seed, int salt, int n) { return (int) (unit(seed, salt) * n); }

    private static BlockState turf(MotionCanvas d, int x, int y, int z) {
        for (int k = 1; k < 5; k++) if (d.get(x, y - k, z).getBlock() == MotionBlocks.TURF) return d.get(x, y - k, z).setValue(MotionBlocks.Layer.LAYERS, 8);
        return MotionBlocks.TURF.defaultBlockState();
    }

    /** The first whole height at or above the ground here: where something small can stand, once its ground is made level. */
    private static int stand(MotionCanvas d, int x, int z) { return (int) Math.ceil(d.near.height(x + .5, z + .5) - .3); }

    // ------------------------------------------------------------------ small things by the road

    private static void thing(MotionCanvas d, MotionPlan p, Thing t) {
        int x = t.x(), z = t.z();
        if (!d.touches(x - 5, z - 5, x + 5, z + 5)) return;
        int y = stand(d, x, z);
        if (t.kind() == 7) { tree(d, x, y, z, 3 + pick(t.seed(), 1, 3), t.seed(), false); return; }
        if (!d.in(x, z)) return;
        d.seat(x, y, z, turf(d, x, y, z));
        switch (t.kind()) {
            case 0 -> { for (int k = 0; k < 3; k++) d.put(x, y + k, z, MotionBlocks.LAMP_POST.defaultBlockState().setValue(MotionBlocks.LampPost.PART, k)); }
            case 1 -> d.put(x, y, z, MotionCanvas.facing(SIREN_POLE, t.face()));
            case 2 -> d.put(x, y, z, MotionCanvas.facing(NO_OUTLET_SIGN, t.face()));
            case 3 -> d.put(x, y, z, MotionCanvas.facing(STOP_SIGN, t.face()));
            default -> d.put(x, y, z, MotionCanvas.facing(CURVE_SIGN, t.face()));
        }
    }

    /** A car or a milk van: part 0, its front left block, is here. */
    private static void car(MotionCanvas d, int x, int y, int z, Direction nose, boolean van, long seed) {
        if (!d.touches(x - 7, z - 7, x + 7, z + 7)) return;
        VehicleBlock b = (VehicleBlock) (van ? MILK_VAN : CARS.get(pick(seed, 3, CARS.size())));
        Direction right = nose.getClockWise(), back = nose.getOpposite();
        for (int j = 0; j < b.length; j++)
            for (int i = 0; i < b.width; i++)
                d.put(x + right.getStepX() * i + back.getStepX() * j, y, z + right.getStepZ() * i + back.getStepZ() * j,
                        b.defaultBlockState().setValue(VehicleBlock.FACING, nose).setValue(b.part(), j * b.width + i));
    }

    /** A round tree on one trunk. {@code lone}: the tall one on top of a hill. */
    private static void tree(MotionCanvas d, int x, int y, int z, int trunk, long seed, boolean lone) {
        if (!d.touches(x - 5, z - 5, x + 5, z + 5)) return;
        double r = lone ? 3.6 : 2.3 + unit(seed, 5);
        if (d.in(x, z)) d.seat(x, y, z, turf(d, x, y, z));
        Block leaf = unit(seed, 6) < .3 ? MotionBlocks.LEAVES_PALE : MotionBlocks.LEAVES;
        double cy = y + trunk + r * .7;
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++)
                for (int yy = y + trunk - 1; yy < cy + r + 2; yy++) {
                    double q = Math.sqrt(dx * dx + dz * dz + (yy - cy) * (yy - cy) * .8) + unit(MotionPlan.hash(seed, dx, dz, yy), 7) * .9;
                    if (q < r + .3) d.putIfAir(x + dx, yy, z + dz, leaf.defaultBlockState());
                }
        for (int k = 0; k < trunk + 1; k++) d.put(x, y + k, z, MotionBlocks.TRUNK);
    }

    /** A white water tower: a round tank with a low dome on eight thin legs, as in both pictures. */
    private static void tower(MotionCanvas d, int cx, int y, int cz) {
        int legs = 15;
        BlockState tank = MotionBlocks.TANK.defaultBlockState(), leg = MotionBlocks.LEG.defaultBlockState();
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++) {
                int x = cx + dx, z = cz + dz;
                if (!d.in(x, z)) continue;
                double r = Math.hypot(dx, dz);
                boolean foot = Math.abs(dx) == 3 && Math.abs(dz) == 1 || Math.abs(dz) == 3 && Math.abs(dx) == 1 || dx == 0 && dz == 0;
                if (foot) {
                    d.seat(x, y, z, turf(d, x, y, z));
                    for (int k = 0; k < legs; k++) d.put(x, y + k, z, leg);
                }
                if (r < 4.4) d.put(x, y + legs, z, tank);
                if (r < 3.7) for (int k = 1; k <= 4; k++) d.put(x, y + legs + k, z, r > 2.6 || k == 4 ? tank : Blocks.AIR.defaultBlockState());
                if (r < 2.9) d.put(x, y + legs + 5, z, tank);
                if (r < 1.5) d.put(x, y + legs + 6, z, tank);
                if (r >= 3.7 && r < 4.4)                                                 // the walkway's rail, on every open side
                    d.put(x, y + legs + 1, z, MotionCanvas.facing(MotionBlocks.RAIL, MotionPlan.cardinal(dx, dz)));
            }
    }

    // ------------------------------------------------------------------ the square

    private static void square(MotionCanvas d) {
        int g = MotionPlan.GROUND;
        for (int x = -7; x <= 7; x++)
            for (int z = -7; z <= 7; z++) {
                double r = Math.hypot(x, z);
                if (r > 7.4) continue;
                d.put(x, g - 1, z, FOUNTAIN_STONE);
                if (r > 6.3) d.put(x, g, z, FOUNTAIN_STONE);
                else d.put(x, g, z, ALMOND_WATER);
                if (r <= 1.1) for (int y = g; y <= g + 2; y++) d.put(x, y, z, FOUNTAIN_STONE);           // a slim stem, a dish that widens, a second on top of it
                if (r <= 2.3) d.put(x, g + 3, z, FOUNTAIN_STONE);
                else if (r <= 3.3) d.put(x, g + 3, z, MotionCanvas.slab(MotionBlocks.STONE_SLAB, true));
                if (r <= 3.3) d.put(x, g + 4, z, r > 2.3 ? MotionCanvas.slab(MotionBlocks.STONE_SLAB, false) : MotionCanvas.layer(MotionBlocks.PAVING, 1));
                if (r <= 1.5) d.put(x, g + 6, z, MotionCanvas.slab(MotionBlocks.STONE_SLAB, false));
            }
        for (int y = g + 4; y <= g + 6; y++) d.put(0, y, 0, FOUNTAIN_STONE);
        d.put(0, g + 7, 0, FOUNTAIN_SPOUT);
        // lawns in the corners, a tree and a bench in each
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                for (int x = 9; x <= 16; x++)
                    for (int z = 5; z <= 12; z++) {
                        if (Math.hypot(x, z) < 9.5) continue;
                        boolean rim = x == 9 || x == 16 || z == 5 || z == 12;
                        d.put(sx * x, g, sz * z, rim ? MotionCanvas.layer(MotionBlocks.KERB, 2) : MotionBlocks.TURF.defaultBlockState().setValue(MotionBlocks.Layer.LAYERS, Math.hypot(x - 13, z - 9) < 1.2 ? 8 : 3));
                        if (!rim && (x * 7 + z * 5) % 11 == 0) d.put(sx * x, g + 1, sz * z, MotionBlocks.DAISIES.defaultBlockState().setValue(MotionBlocks.Tuft.SINK, 5));
                    }
                tree(d, sx * 13, g + 1, sz * 9, 4, sx * 3 + sz, false);
                d.put(sx * 12, g, sz * 3, MotionCanvas.facing(MotionBlocks.BENCH, sx < 0 ? EAST : WEST));
                for (int k = 0; k < 3; k++) d.put(sx * 8, g + k, sz * 13, MotionBlocks.LAMP_POST.defaultBlockState().setValue(MotionBlocks.LampPost.PART, k));
            }
        for (int s = -1; s <= 1; s += 2) d.put(s * (MotionPlan.SQ_X - 2), g, s * (MotionPlan.SQ_Z - 1), MotionCanvas.facing(SIREN_POLE, NORTH));
        // the door back out: a door in its own bit of clapboard wall, with nothing behind it
        BlockPos o = MotionPlan.DOOR;
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = 0; dy <= 3; dy++) d.put(o.getX() + dx, g + dy, o.getZ() + 1, dy == 3 ? MotionBlocks.BAND[0] : Math.abs(dx) == 1 || dx == 0 && dy == 2 ? MotionBlocks.TRIM : MotionBlocks.SIDING[0]);
        d.box(-2, g + 4, o.getZ() + 1, 2, g + 4, o.getZ() + 1, MotionBlocks.TRIM);
        for (int dx = -1; dx <= 1; dx += 2) for (int dy = 0; dy < 2; dy++) d.air(dx, g + dy, o.getZ());
        d.put(o.getX(), g, o.getZ(), MotionCanvas.facing(DOOR, NORTH));
        // the welcome board, at the west end
        for (int dy = 0; dy < 2; dy++) for (int dz = -2; dz <= 1; dz += 3) d.put(-MotionPlan.SQ_X + 2, g + dy, dz, POST);
        for (int row = 0; row < 2; row++)
            for (int col = 0; col < 4; col++)                                               // it looks east: the reader's left is the south end
                d.put(-MotionPlan.SQ_X + 2, g + 3 - row, 1 - col, MotionCanvas.facing(BILLBOARD, EAST).setValue(BillboardBlock.PART, row * 4 + col));
    }

    // ------------------------------------------------------------------ yards

    private static void fence(MotionCanvas d, int x, int z, Direction.Axis along) {
        if (!d.in(x, z)) return;
        int y = stand(d, x, z);
        d.seat(x, y, z, turf(d, x, y, z));
        d.put(x, y, z, PICKET_FENCE.defaultBlockState().setValue(PicketFenceBlock.AXIS, along));
    }

    /** A white picket fence round the yard, open where the path goes through; and the path to the door. */
    private static void yard(MotionCanvas d, Spot s) {
        MotionCanvas.Frame f = d.frame(s.x(), s.y(), s.z(), s.face(), (s.seed() & 1) != 0);
        int w = MotionPlan.YARD_W, dep = MotionPlan.YARD_D;
        if (Math.hypot(s.x(), s.z()) > MotionPlan.TOWN && unit(s.seed(), 20) < .5) return;  // half of the lone houses have no fence at all
        Direction.Axis ax = f.dir(EAST).getAxis(), az = f.dir(SOUTH).getAxis();
        for (int u = -w; u <= w; u++) {
            if (Math.abs(u) > 1) fence(d, f.wx(u, -dep), f.wz(u, -dep), ax);
            fence(d, f.wx(u, dep), f.wz(u, dep), ax);
        }
        for (int v = -dep + 1; v < dep; v++) {
            fence(d, f.wx(-w, v), f.wz(-w, v), az);
            fence(d, f.wx(w, v), f.wz(w, v), az);
        }
    }

    // ------------------------------------------------------------------ houses

    private static final Block[] DOORS = {MotionBlocks.DOOR_BROWN, MotionBlocks.DOOR_RED, MotionBlocks.DOOR_BLUE};

    /**
     * The walls and the roof: {@code hw} half across, from {@code v0} (the front) to {@code v1} (the back), {@code top} blocks of wall above the footing.
     * The front and back run up into the gable, the side walls stop under the eaves. The roof is one smooth slope each side.
     */
    private static void shell(MotionCanvas.Frame f, int hw, int v0, int v1, int top, int band, int front, int side, int roof) {
        f.clear(-hw, 0, v0, hw, top + hw + 1, v1);
        for (int u = -hw; u <= hw; u++)
            for (int v = v0; v <= v1; v++) {
                boolean end = v == v0 || v == v1, flank = Math.abs(u) == hw;
                if (!end && !flank) continue;
                f.set(u, -1, v, MotionBlocks.BASE);
                f.set(u, 0, v, MotionBlocks.BASE);
                int high = end ? top + hw - Math.abs(u) : top, tint = end ? front : side;
                for (int dy = 1; dy <= high; dy++) {
                    Block b = (dy == band || dy == top ? MotionBlocks.BAND : MotionBlocks.SIDING)[tint];
                    if (end && flank) f.corner(u, dy, v, b, v == v0 ? NORTH : SOUTH, u < 0 ? WEST : EAST);
                    else f.set(u, dy, v, b);
                }
            }
        for (int v = v0; v <= v1; v++) {
            Direction open = v == v0 ? NORTH : v == v1 ? SOUTH : null;
            for (int k = -1; k < hw; k++) {
                f.slope(-hw + k, top + 1 + k, v, MotionBlocks.ROOF[roof], EAST, open, front);
                f.slope(hw - k, top + 1 + k, v, MotionBlocks.ROOF[roof], WEST, open, front);
            }
            f.set(0, top + 1 + hw, v, MotionBlocks.RIDGE[roof].defaultBlockState().setValue(DecorBlock.FACING, f.dir(EAST)).setValue(MotionBlocks.Slope.BOARDS, front));
        }
        f.put_(-hw + 3, top + 5, 1, MotionBlocks.VENTS, EAST);
    }

    private static void house(MotionCanvas d, MotionPlan p, Spot s) {
        long q = s.seed();
        boolean cottage = s.kind() == Kind.COTTAGE;
        MotionCanvas.Frame f = d.frame(s.x(), s.y(), s.z(), s.face(), (q & 1) != 0);
        double u = unit(q, 1);
        int front = u < .5 ? 0 : u < .68 ? 1 : u < .8 ? 2 : u < .87 ? 3 : u < .94 ? 4 : 5, side = front == 0 ? 3 : front, roof = unit(q, 2) < .72 ? 0 : 1 + pick(q, 3, 2);   // the picture's: cream in front, tan down the side
        Block paper = MotionBlocks.PAPERS.get(pick(q, 4, 4)), paper2 = MotionBlocks.PAPERS.get(pick(q, 5, 4)), door = DOORS[pick(q, 6, 3)];
        if (cottage) cottage(f, q, front, side, roof, paper, paper2, door);
        else tall(f, q, front, side, roof, paper, paper2, door);
        for (int k = 0; k < 4; k++) {                                                       // a few weeds against the wall
            int x = f.wx(k * 3 - 5, cottage ? -7 : -9), z = f.wz(k * 3 - 5, cottage ? -7 : -9);
            if (unit(q, 30 + k) < .4 && d.get(x, s.y(), z).isAir() && d.get(x, s.y() - 1, z).getBlock() == MotionBlocks.TURF) d.put(x, s.y(), z, MotionBlocks.TUFT);
        }
    }

    /** A step up to a door, just outside it. */
    private static void step(MotionCanvas.Frame f, int u, int v) {
        f.set(u, 0, v, MotionCanvas.layer(MotionBlocks.PAVING, 4));
        f.clear(u, 1, v, u, 2, v);
        f.set(u, -1, v, MotionBlocks.PAVING);
    }

    /** The house of the picture: two floors and an attic, two windows over three. */
    private static void tall(MotionCanvas.Frame f, long q, int front, int side, int roof, Block paper, Block paper2, Block door) {
        shell(f, 6, -8, 7, 10, 5, front, side, roof);
        boolean cellar = unit(q, 7) < .4, inFront = unit(q, 8) < .45;
        // the insides of the walls, the floors and ceilings
        for (int u = -5; u <= 5; u++)
            for (int v = -7; v <= 6; v++) {
                boolean wall = Math.abs(u) == 5 || v == -7 || v == 6;
                f.set(u, 0, v, v > -1 ? MotionBlocks.LINO : MotionBlocks.FLOOR);
                f.set(u, 5, v, MotionBlocks.FLOOR);
                f.set(u, 10, v, MotionBlocks.CEILING);
                f.set(u, -1, v, MotionBlocks.BASE);
                if (wall) { f.box(u, 1, v, u, 4, v, v > -1 ? MotionBlocks.PAPER_GREEN : paper); f.box(u, 6, v, u, 9, v, v > 0 && u < 2 ? MotionBlocks.PAPER_BLUE : paper2); }
            }
        for (int u = -4; u <= 4; u++) {
            if (u == -1 || u == 0) { f.box(u, 4, -1, u, 4, -1, paper); }
            else f.box(u, 1, -1, u, 4, -1, paper);
            if (u == 2) f.box(u, 9, -1, u, 9, -1, paper2);
            else f.box(u, 6, -1, u, 9, -1, paper2);
        }
        f.clear(4, 1, -1, 4, 3, -1);                                                         // through to the stairs
        // the stairs up, along the east wall; under them, in some houses, the ones down to the cellar
        for (int k = 0; k < 5; k++) {
            f.air(4, 5, 5 - k);
            f.stairs(4, 1 + k, 5 - k, MotionBlocks.STAIRS, NORTH);
            if (cellar) { f.clear(4, -4 + k, 5 - k, 4, k == 0 ? 0 : k, 5 - k); f.stairs(4, -4 + k, 5 - k, MotionBlocks.STAIRS, NORTH); }
        }
        f.box(3, 1, 1, 3, 4, 4, paper);
        f.clear(3, 1, 5, 3, 3, 5);
        f.box(2, 6, 1, 2, 9, 5, MotionBlocks.PAPER_BLUE);
        for (int v = 2; v <= 5; v++) f.put_(3, 6, v, MotionBlocks.RAIL, EAST);
        f.air(2, 6, 1);
        f.air(2, 7, 1);
        f.box(-4, 6, 0, 1, 9, 0, MotionBlocks.PAPER_BLUE);
        if (cellar) basement(f, q);
        // up to the attic
        for (int dy = 6; dy <= 10; dy++) f.set(3, dy, 0, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, f.dir(SOUTH)));
        attic(f, q, 11, 6);
        // windows: two over three in front, and some down the sides and at the back
        for (int u : new int[]{-3, 3}) hole(f, u, 7, -8, NORTH, false);
        for (int u : new int[]{-3, 0, 3}) if (u != 0 || !inFront) hole(f, u, 2, -8, NORTH, false);
        for (int v : new int[]{-5, 3}) { hole(f, -6, 2, v, WEST, true); hole(f, -6, 7, v, WEST, true); }
        hole(f, 6, 7, -5, EAST, true);
        hole(f, -2, 2, 7, SOUTH, false);
        hole(f, -2, 7, 7, SOUTH, false);
        if (inFront) {
            f.box(0, 1, -7, 0, 2, -7, Blocks.AIR);
            f.set(0, 0, -8, MotionBlocks.TRIM);
            f.door(0, 1, -8, door, SOUTH, true);
            f.box(-1, 1, -8, -1, 3, -8, MotionBlocks.TRIM);
            f.box(1, 1, -8, 1, 3, -8, MotionBlocks.TRIM);
            f.set(0, 3, -8, MotionBlocks.TRIM);
            step(f, 0, -9);
        } else {
            f.box(5, 1, -4, 5, 2, -4, Blocks.AIR);
            f.set(6, 0, -4, MotionBlocks.TRIM);
            f.door(6, 1, -4, door, WEST, true);
            f.set(6, 3, -4, MotionBlocks.TRIM);
            step(f, 7, -4);
            for (int v = -9; v <= -4; v++) for (int u = 7; u <= 8; u++) if (!(u == 7 && v == -4)) f.set(u, -1, v, MotionBlocks.PATH);
            for (int u = 1; u <= 8; u++) f.set(u, -1, -10, MotionBlocks.PATH);
        }
        rooms(f, q, inFront);
        lamps(f);
        if (unit(q, 9) < ODD_DOOR) f.put_(-4, 1, 5, DOOR, NORTH);
    }

    private static void lamps(MotionCanvas.Frame f) {
        for (int[] l : new int[][]{{-2, 4, -4}, {2, 4, -4}, {-1, 4, 3}, {0, 9, -4}, {-2, 9, 3}, {3, 9, 1}}) f.thing(l[0], l[1], l[2], CEILING_LAMP, NORTH);
    }

    /** A window through both skins of the wall. {@code side}: in a side wall. */
    private static void hole(MotionCanvas.Frame f, int u, int dy, int v, Direction out, boolean side) {
        f.window(u, dy, v, out);
        int iu = side ? u + (u < 0 ? 1 : -1) : u, iv = side ? v : v + (v < 0 ? 1 : -1);
        f.box(iu, dy, iv, iu, dy + 1, iv, Blocks.AIR);
    }

    /** What's in the rooms. Most are lived in; some have been put together by somebody who had only heard about houses. */
    private static void rooms(MotionCanvas.Frame f, long q, boolean inFront) {
        double odd = unit(q, 10);
        if (odd < .08) return;                                                              // nothing at all in it
        if (odd < .13) {                                                                    // every chair in the house, looking at one wall
            for (int u = -4; u <= 3; u += 2) for (int v = -6; v <= -3; v += 2) if (u != 0 || v != -6) f.thing(u, 1, v, ARMCHAIR, WEST);
            f.thing(-1, 1, 3, RADIO, NORTH);
            f.thing(0, 6, -4, ARMCHAIR, WEST);
            return;
        }
        if (odd < .17) {                                                                    // the same room again upstairs
            living(f, q, 1, false);
            living(f, q, 6, false);
            kitchen(f, q);
            return;
        }
        if (odd < .20) {                                                                    // beds, wall to wall
            for (int dy : new int[]{1, 6}) for (int u = -4; u <= 4; u += 2) for (int v = -6; v <= -2; v += 2) if (!(dy == 1 && (u == 0 || u == 4))) f.thing(u, dy, v, BED, NORTH);
            kitchen(f, q);
            return;
        }
        living(f, q, 1, inFront);
        kitchen(f, q);
        // upstairs: a bedroom in front, a smaller one or a bathroom behind
        f.thing(-3, 6, -6, BED, NORTH);
        f.thing(-4, 6, -6, NIGHTSTAND, SOUTH);
        if (unit(q, 11) < .5) { f.thing(-2, 6, -6, BED, NORTH); f.thing(-1, 6, -6, NIGHTSTAND, SOUTH); }
        f.thing(4, 6, -4, DRESSER, WEST);
        f.thing(4, 6, -2, BOOKSHELF, WEST);
        f.thing(1, 6, -6, unit(q, 12) < .5 ? ARMCHAIR : RADIO, SOUTH);
        f.thing(0, 6, -4, RUG, NORTH);
        f.thing(0, 8, -6, PICTURE, SOUTH);
        if (unit(q, 13) < .6) {
            f.thing(-4, 6, 5, BATHTUB, EAST);
            f.thing(-1, 6, 5, TOILET, NORTH);
            f.thing(1, 6, 5, PEDESTAL_SINK, NORTH);
            f.thing(1, 8, 5, PICTURE, NORTH);
        } else {
            f.thing(-4, 6, 5, BED, SOUTH);
            f.thing(-3, 6, 5, NIGHTSTAND, NORTH);
            f.thing(0, 6, 5, DRESSER, NORTH);
            f.thing(-2, 6, 3, STAR_RUG, NORTH);
        }
    }

    private static void living(MotionCanvas.Frame f, long q, int dy, boolean inFront) {
        f.thing(-4, dy, -4, FIREPLACE, EAST);
        f.thing(-4, dy, -6, STANDING_LAMP, SOUTH);
        f.thing(-4, dy, -2, unit(q, 14) < .5 ? BOOKSHELF : RADIO, EAST);
        f.thing(-2, dy, -4, RUG, NORTH);
        f.thing(-1, dy, -5, ARMCHAIR, WEST);
        f.thing(-2, dy, -2, SOFA, NORTH);
        f.thing(3, dy, -2, unit(q, 15) < .35 ? PIANO : BOOKSHELF, NORTH);
        f.thing(4, dy, -6, unit(q, 16) < .5 ? DRESSER : RADIO, SOUTH);
        f.thing(-3, dy + 2, -6, PICTURE, SOUTH);
        f.thing(2, dy + 2, -2, WALL_CLOCK, NORTH);
        if (!inFront) f.thing(1, dy, -6, STANDING_LAMP, SOUTH);
    }

    private static void kitchen(MotionCanvas.Frame f, long q) {
        Block[] row = {null, SINK_COUNTER, STOVE, CUPBOARD, ICEBOX, SINK_COUNTER};
        for (int k = 1; k < row.length; k++) f.thing(-4 + k, 1, 5, row[k], NORTH);
        f.thing(-3, 1, 2, ROUND_TABLE, NORTH);
        f.thing(-4, 1, 2, ARMCHAIR, EAST);
        f.thing(-2, 1, 2, ARMCHAIR, WEST);
        f.thing(2, 1, 1, CUPBOARD, WEST);
        f.thing(-4, 3, 1, WALL_CLOCK, EAST);
    }

    private static void attic(MotionCanvas.Frame f, long q, int dy, int hw) {
        f.thing(-2, dy, 4, BARREL, NORTH);
        f.thing(-1, dy, 4, chest(q), NORTH);
        f.thing(2, dy, -5, BOOKSHELF, SOUTH);
        f.thing(-2, dy, -5, ARMCHAIR, SOUTH);
        f.thing(0, dy, -3, STANDING_LAMP, SOUTH);
        if (unit(q, 18) < .15) for (int v = -5; v <= 4; v += 2) f.thing(hw - 5, dy, v, SUIT_OF_ARMOR, WEST);
    }

    private static Block chest(long q) { return unit(q, 17) < .3 ? DRESSER : BARREL; }

    /** The cellar under a house: brick, shelves of preserves, a workbench. */
    private static void basement(MotionCanvas.Frame f, long q) {
        for (int u = -6; u <= 5; u++)
            for (int v = -8; v <= 6; v++) {
                boolean wall = u == -6 || u == 5 || v == -8 || v == 6;
                for (int dy = -5; dy <= -1; dy++) {
                    if (dy == -5) f.set(u, dy, v, MotionBlocks.PAVING);
                    else if (wall) f.set(u, dy, v, BRICK);
                    else if (dy == -1) { if (!(u == 4 && v >= 1 && v <= 5)) f.set(u, dy, v, MotionBlocks.FLOOR); }
                    else if (u != 4 || v < 1 || v > 5) f.air(u, dy, v);
                }
            }
        for (int v = -6; v <= 4; v += 2) f.thing(-5, -4, v, unit(q, 40 + v + 8) < .4 ? PRESERVES_SHELF : BARREL, EAST);
        f.thing(-2, -4, -7, WORKBENCH, SOUTH);
        f.thing(0, -4, -7, PRESERVES_SHELF, SOUTH);
        f.thing(3, -4, -7, BARREL, SOUTH);
        if (unit(q, 19) < .2) { f.thing(-1, -4, 1, ARMCHAIR, SOUTH); f.thing(-1, -4, 5, RADIO, NORTH); }     // somebody sits down here
        f.thing(-1, -2, -3, LANTERN, NORTH);
        f.thing(-1, -2, 2, LANTERN, NORTH);
    }

    /** A small one: one floor under a steep roof. */
    private static void cottage(MotionCanvas.Frame f, long q, int front, int side, int roof, Block paper, Block paper2, Block door) {
        shell(f, 5, -6, 5, 5, 0, front, side, roof);
        for (int u = -4; u <= 4; u++)
            for (int v = -5; v <= 4; v++) {
                f.set(u, -1, v, MotionBlocks.BASE);
                f.set(u, 0, v, v > 0 ? MotionBlocks.LINO : MotionBlocks.FLOOR);
                f.set(u, 5, v, MotionBlocks.CEILING);
                if (Math.abs(u) == 4 || v == -5 || v == 4) f.box(u, 1, v, u, 4, v, v > 0 ? MotionBlocks.PAPER_GREEN : paper);
            }
        f.box(-3, 1, 0, 3, 4, 0, paper);
        f.clear(1, 1, 0, 1, 3, 0);
        for (int u : new int[]{-3, 3}) hole(f, u, 2, -6, NORTH, false);
        hole(f, -5, 2, -3, WEST, true);
        hole(f, 5, 2, -2, EAST, true);
        hole(f, -2, 2, 5, SOUTH, false);
        f.box(0, 1, -5, 0, 2, -5, Blocks.AIR);
        f.set(0, 0, -6, MotionBlocks.TRIM);
        f.door(0, 1, -6, door, SOUTH, true);
        f.box(-1, 1, -6, -1, 3, -6, MotionBlocks.TRIM);
        f.box(1, 1, -6, 1, 3, -6, MotionBlocks.TRIM);
        f.set(0, 3, -6, MotionBlocks.TRIM);
        step(f, 0, -7);
        for (int dy = 1; dy <= 5; dy++) f.set(3, dy, 3, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, f.dir(WEST)));
        f.thing(-1, 6, 3, BARREL, NORTH);
        f.thing(-1, 6, -3, chest(q), SOUTH);
        double odd = unit(q, 10);
        for (int[] l : new int[][]{{0, 4, -3}, {-1, 4, 2}}) f.thing(l[0], l[1], l[2], CEILING_LAMP, NORTH);
        if (odd < .1) return;
        f.thing(-3, 1, -1, FIREPLACE, NORTH);
        f.thing(-3, 1, -4, BED, NORTH);
        f.thing(-2, 1, -4, NIGHTSTAND, SOUTH);
        f.thing(-1, 1, -2, RUG, NORTH);
        f.thing(3, 1, -4, unit(q, 14) < .5 ? DRESSER : RADIO, SOUTH);
        f.thing(3, 1, -1, unit(q, 15) < .5 ? ARMCHAIR : BOOKSHELF, NORTH);
        f.thing(-1, 1, -1, ARMCHAIR, WEST);
        Block[] row = {STOVE, SINK_COUNTER, ICEBOX, CUPBOARD};
        for (int k = 0; k < 4; k++) f.thing(-3 + k, 1, 3, row[k], NORTH);
        f.thing(-3, 1, 1, ROUND_TABLE, NORTH);
        f.thing(-2, 1, 1, ARMCHAIR, WEST);
        if (unit(q, 9) < ODD_DOOR) f.put_(3, 1, 1, DOOR, WEST);
    }

    // ------------------------------------------------------------------ shops

    /** One of the shops on the square: a big window, a striped awning, a made-up sign, and one room behind. */
    private static void shop(MotionCanvas d, Spot s) {
        int kind = (int) s.seed();
        MotionCanvas.Frame f = d.frame(s.x(), s.y(), s.z(), s.face(), false);
        int tint = new int[]{1, 4, 0, 2, 5, 3, 0, 1}[kind], sign = new int[]{0, 1, 2, 3, 4, 5, -1, -1}[kind];
        int hw = 6, v0 = -7, v1 = 7, top = 6 + (kind % 3 == 1 ? 1 : 0);
        f.clear(-hw, 0, v0 - 2, hw, top + 4, v1);
        for (int u = -hw; u <= hw; u++)
            for (int v = v0; v <= v1; v++) {
                boolean end = v == v0 || v == v1, flank = Math.abs(u) == hw;
                f.set(u, -1, v, (u + v & 1) == 0 && kind % 2 == 0 ? MotionBlocks.LINO : MotionBlocks.FLOOR);
                if (end || flank) {
                    f.set(u, 0, v, MotionBlocks.BASE);
                    for (int dy = 1; dy <= top + 1; dy++) {
                        Block b = (dy == top + 1 || dy == 5 ? MotionBlocks.BAND : MotionBlocks.SIDING)[tint];
                        if (end && flank) f.corner(u, dy, v, b, v == v0 ? NORTH : SOUTH, u < 0 ? WEST : EAST);
                        else f.set(u, dy, v, b);
                    }
                    f.set(u, top + 2, v, MotionBlocks.TRIM);
                } else {
                    f.set(u, 5, v, MotionBlocks.CEILING);
                    f.set(u, top + 1, v, ROOF_SLATE);
                    if (Math.abs(u) == hw - 1 || v == v1 - 1 || v == v0 + 1 && Math.abs(u) == 5) f.box(u, 0, v, u, 4, v, MotionBlocks.PAPERS.get(kind % 4));
                }
            }
        // the front: windows either side of the door
        for (int u = -4; u <= 4; u++) {
            if (Math.abs(u) == 1) { f.box(u, 0, v0, u, 3, v0, MotionBlocks.TRIM); continue; }
            if (u == 0) continue;
            for (int dy = 1; dy <= 3; dy++) f.put_(u, dy, v0, MotionBlocks.SHOPFRONT, NORTH);
        }
        f.set(0, 2, v0, MotionBlocks.TRIM);
        f.set(0, 3, v0, MotionBlocks.TRIM);
        f.door(0, 0, v0, DOORS[kind % 3], SOUTH, true);
        for (int u = -4; u <= 4; u++) f.put_(u, 4, v0 - 1, MotionBlocks.AWNING, SOUTH);
        if (sign >= 0) for (int k = 0; k < 3; k++) f.set(1 - k, 5, v0 - 1, MotionBlocks.SHOP_SIGN.defaultBlockState().setValue(DecorBlock.FACING, f.dir(NORTH)).setValue(MotionBlocks.ShopSign.KIND, sign).setValue(MotionBlocks.ShopSign.PART, k));
        for (int u = -3; u <= 3; u += 3) for (int v = -3; v <= 3; v += 6) f.thing(u, 4, v, CEILING_LAMP, NORTH);
        // inside
        switch (sign) {
            case 0 -> { counter(f); for (int v = -4; v <= 4; v += 2) f.thing(-4, 0, v, CUPBOARD, EAST); f.thing(3, 0, 5, STOVE, NORTH); f.thing(2, 0, 5, STOVE, NORTH); }
            case 1 -> { counter(f); for (int k = 0; k < 4; k++) f.box(-4, 0, -4 + k * 2, -4, k & 1, -4 + k * 2, MotionBlocks.VINYL[k]); f.thing(3, 0, -4, STAR_RUG, NORTH); f.thing(4, 0, 0, SUIT_OF_ARMOR, WEST); }
            case 2 -> {                                                                    // the picture house: rows of seats and a white screen
                f.box(-4, 1, 5, 4, 3, 5, MotionBlocks.TRIM);
                for (int v = -4; v <= 2; v += 2) for (int u = -4; u <= 4; u++) if (u != 0) f.thing(u, 0, v, ARMCHAIR, SOUTH);
            }
            case 3 -> { counter(f); for (int v = -4; v <= 4; v++) f.thing(-4, 0, v, BOOKSHELF, EAST); f.thing(4, 0, -3, DRESSER, WEST); }
            case 4 -> { counter(f); for (int v = -4; v <= 4; v += 2) f.thing(-4, 0, v, v % 4 == 0 ? PRESERVES_SHELF : BARREL, EAST); f.thing(4, 0, -4, ICEBOX, WEST); f.thing(4, 0, -3, ICEBOX, WEST); }
            case 5 -> { counter(f); for (int v = -4; v <= 4; v += 2) { f.thing(-4, 0, v, RADIO, EAST); f.thing(4, 0, v, RADIO, WEST); } }
            default -> {                                                                   // a tea room, and one that's shut and quite empty
                if (kind == 6) for (int u = -3; u <= 3; u += 3) for (int v = -3; v <= 3; v += 3) { f.thing(u, 0, v, ROUND_TABLE, NORTH); f.thing(u, 0, v + 1, ARMCHAIR, NORTH); }
            }
        }
    }

    private static void counter(MotionCanvas.Frame f) {
        for (int u = -2; u <= 3; u++) f.thing(u, 0, 3, SINK_COUNTER, NORTH);
        f.thing(3, 0, -5, STANDING_LAMP, NORTH);
    }

    // ------------------------------------------------------------------ things that make no sense, out on the hills

    /** A bedroom with no house: a square of floorboards, a bed, a lamp that's on. */
    private static void bedroom(MotionCanvas d, Spot s) {
        MotionCanvas.Frame f = d.frame(s.x(), s.y(), s.z(), s.face(), (s.seed() & 1) != 0);
        f.clear(-4, 0, -4, 4, 4, 4);
        f.box(-3, -1, -3, 3, -1, 3, MotionBlocks.FLOOR);
        f.thing(0, 0, 3, BED, SOUTH);
        f.thing(-1, 0, 3, NIGHTSTAND, NORTH);
        f.thing(1, 0, 3, NIGHTSTAND, NORTH);
        f.thing(-3, 0, 0, DRESSER, EAST);
        f.thing(3, 0, -1, ARMCHAIR, WEST);
        f.thing(3, 0, 1, STANDING_LAMP, WEST);
        f.thing(0, 0, 0, RUG, NORTH);
        f.set(0, 0, -3, MotionBlocks.TRIM);
        f.door(0, 0, -3, MotionBlocks.DOOR_RED, SOUTH, true);                                 // and a door, shut
    }

    /** One wall of a room, papered, with its pictures up and the furniture against it. */
    private static void loneWall(MotionCanvas d, Spot s) {
        MotionCanvas.Frame f = d.frame(s.x(), s.y(), s.z(), s.face(), (s.seed() & 1) != 0);
        f.clear(-5, 0, -4, 5, 5, 4);
        f.box(-5, 0, 2, 5, 4, 2, MotionBlocks.PAPERS.get(pick(s.seed(), 2, 4)));
        f.box(-5, 0, 3, 5, 4, 3, MotionBlocks.SIDING[0]);
        f.box(-5, 5, 2, 5, 5, 3, MotionBlocks.TRIM);
        f.window(3, 1, 3, SOUTH);
        f.box(3, 1, 2, 3, 2, 2, Blocks.AIR);
        f.thing(0, 0, 1, FIREPLACE, NORTH);
        f.thing(-2, 0, 0, ARMCHAIR, EAST);
        f.thing(2, 0, 0, ARMCHAIR, WEST);
        f.thing(-4, 0, 1, PIANO, NORTH);
        f.thing(0, 0, -1, RUG, NORTH);
        f.thing(-2, 2, 1, PICTURE, NORTH);
        f.thing(0, 2, 1, WALL_CLOCK, NORTH);
        f.thing(-5, 0, 1, STANDING_LAMP, NORTH);
    }

    /** Cars in rows in the grass, all nose to tail, nowhere near a road. */
    private static void parked(MotionCanvas d, Spot s) {
        for (int i = -1; i <= 1; i++)
            for (int j = -1; j <= 0; j++) {
                int x = s.x() + i * 5, z = s.z() + j * 7 + 3;
                for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 5; dz++) if (d.in(x + dx, z + dz)) for (int y = s.y(); y < s.y() + 3; y++) d.air(x + dx, y, z + dz);
                car(d, x, s.y(), z, NORTH, false, i * 7L + j + s.seed());
            }
    }

    private static void pond(MotionCanvas d, Spot s) {
        for (int dx = -17; dx <= 17; dx++)
            for (int dz = -13; dz <= 13; dz++) {
                int x = s.x() + dx, z = s.z() + dz;
                if (!d.in(x, z)) continue;
                double a = Math.atan2(dz, dx), r = Math.hypot(dx / 15.0, dz / 11.0) + .06 * Math.sin(a * 3 + s.seed() % 6) + .04 * Math.sin(a * 5);
                if (r >= 1) continue;
                int deep = r < .55 ? 3 : r < .8 ? 2 : 1;
                for (int y = s.y(); y < s.y() + 3; y++) d.air(x, y, z);
                for (int k = 1; k <= deep; k++) d.put(x, s.y() - k, z, Blocks.WATER);
                d.put(x, s.y() - deep - 1, z, MotionBlocks.PATH);
            }
    }

    /** A cellar dug into the top of a hill: a hatch of brick, steps down, a room full of preserves. */
    private static void cellar(MotionCanvas d, Spot s) {
        MotionCanvas.Frame f = d.frame(s.x(), s.y(), s.z(), s.face(), false);
        f.clear(-2, 0, -5, 2, 3, 3);
        f.box(-4, -7, 0, 4, -2, 8, BRICK);
        f.box(-3, -6, 1, 3, -3, 7, Blocks.AIR);
        f.box(-3, -7, 1, 3, -7, 7, MotionBlocks.PAVING);
        for (int k = 0; k < 6; k++) {                                                       // down from the front to the back
            f.box(-1, -1 - k - 1, -4 + k, 1, k > 3 ? 2 : -1, -4 + k, BRICK);
            f.clear(0, -k, -4 + k, 0, k > 3 ? 1 : 2, -4 + k);
            f.stairs(0, -1 - k, -4 + k, ROOF_RED_STAIRS, NORTH);
        }
        f.clear(0, -6, 0, 0, -4, 1);
        f.box(-1, 0, 0, 1, 2, 2, BRICK);
        f.box(-1, 3, 0, 1, 3, 2, ROOF_RED_SLAB);
        for (int u = -3; u <= 3; u += 2) f.thing(u, -6, 7, u % 3 == 0 ? BARREL : PRESERVES_SHELF, NORTH);
        f.thing(3, -6, 4, WORKBENCH, WEST);
        f.thing(-3, -6, 4, PRESERVES_SHELF, EAST);
        f.thing(0, -3, 4, LANTERN, NORTH);
    }

}
