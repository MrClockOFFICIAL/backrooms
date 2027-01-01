package net.lal.backrooms.level1.halls;

import java.util.Random;

import net.lal.backrooms.camp.CampGear;
import net.lal.backrooms.level0.HomeBlocks;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.level94.Level94Blocks;
import net.lal.backrooms.offices.OfficeProps;
import net.lal.backrooms.rdd.RddLab;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

/**
 * A settlement, between the pillars that were there: a wall of whatever could be carried, a gate, somewhere to sleep, somewhere to eat, a store, a radio, a
 * generator; and what each group has besides: the Wayfinders a room with the map, the Even Trade their stalls and strongroom, the Ward its beds and bench.
 */
final class Camp {
    static final int W = Bases.W, D = Bases.D;
    private static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, WE = Direction.WEST;
    private final Region g;
    private final Bases.Base a;
    private final Random r;
    private final int y;

    private Camp(Region g, Bases.Base a) { this.g = g; this.a = a; y = a.y(); r = g.dice(a.group(), 541); }

    static void place(Region g) {
        for (Bases.Base a : g.spec.near()) if (a.ri() == g.spec.ri() && a.rj() == g.spec.rj()) new Camp(g, a).build();
    }

    private boolean pillar(int u, int v) { BlockState s = g.get(a.x() + u, y, a.z() + v); return s.is(HallBlocks.PILLAR) || s.is(HallBlocks.SHAFT); }
    private void set(int u, int up, int v, BlockState s) { g.set(a.x() + u, y + up, a.z() + v, s); }
    private boolean air(int u, int up, int v) { return g.air(a.x() + u, y + up, a.z() + v); }
    /** If there's nothing there yet. */
    private boolean put(int u, int up, int v, BlockState s) { if (u < 1 || v < 1 || u >= W - 1 || v >= D - 1 || !air(u, up, v)) return false; set(u, up, v, s); return true; }
    private static BlockState face(Block b, Direction d) { return b.defaultBlockState().setValue(DecorBlock.FACING, d); }
    private static BlockState of(Block b, Direction d) { return Halls.facing(b, d); }
    private void post(String role, int u, int v) {
        for (int q = 0; q < 9; q++) { int x = u + (q + 1) / 2 * ((q & 1) == 0 ? 1 : -1); if (air(x, 0, v) && air(x, 1, v)) { g.mark("post " + role, a.x() + x, y, a.z() + v); return; } }
    }

    /** One of the offices' things, of so many parts: all of it or none. */
    private void thing(String n, Direction d, int u, int up, int v) {
        var spec = OfficeProps.spec(n);
        for (var p : spec.parts()) { BlockPos o = StudioProps.offset(p, d); if (!air(u + o.getX(), up + o.getY(), v + o.getZ()) || pillar(u + o.getX(), v + o.getZ())) return; }
        for (int k = 0; k < spec.parts().size(); k++) { BlockPos o = StudioProps.offset(spec.parts().get(k), d); set(u + o.getX(), up + o.getY(), v + o.getZ(), OfficeProps.state(n, d, k)); }
    }

    /** A stretch of wall: what it's made of changes every few blocks, and it isn't all one height. */
    private void wall(int u0, int v0, int u1, int v1, int high) {
        boolean along = v0 == v1;
        int look = r.nextInt(4), h = high, left = 0;
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) {
            if (left-- <= 0) { left = 2 + r.nextInt(4); look = (look + 1 + r.nextInt(3)) % 4; h = high + r.nextInt(3) - 1; }
            if (pillar(u, v)) continue;
            for (int up = 0; up < 5; up++) { if (up < h && !g.get(a.x() + u, y + up, a.z() + v).is(HallBlocks.VAULT)) set(u, up, v, Halls.wall(HallBlocks.SCRAP_WALL, a.x() + u, a.z() + v, up, along, look)); }
        }
    }

    private void door(int u, int v, int wide, boolean along) { for (int q = 0; q < wide; q++) for (int up = 0; up < 3; up++) { int x = along ? u + q : u, z = along ? v : v + q; if (!pillar(x, z)) set(x, up, z, null); } }

    private void bed(Block b, int u, int v) {
        for (int k = 0; k < 2; k++) if (u < 1 || !air(u, 0, v + k) || !air(u, 1, v + k)) return;
        BlockState s = b.defaultBlockState().setValue(AbstractBedBlock.FACING, N).setValue(HallBlocks.GROUP, a.group());
        set(u, 0, v, s.setValue(AbstractBedBlock.PART, BedPart.HEAD));
        set(u, 0, v + 1, s.setValue(AbstractBedBlock.PART, BedPart.FOOT));
        g.mark("bunk", a.x() + u, y, a.z() + v);
    }

    private void lights(int v, int u0, int u1) { for (int u = u0; u <= u1; u++) put(u, 3, v, Level1Blocks.STRING_LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X).setValue(Level1Blocks.Tube.LIT, true)); }

    private void table(int u, int v, boolean lamp) {
        put(u, 0, v, of(HallBlocks.TABLE, N)); put(u + 1, 0, v, of(HallBlocks.TABLE, N));
        put(u + r.nextInt(2), 0, v + 1, of(HallBlocks.CHAIR, N)); put(u + r.nextInt(2), 0, v - 1, of(HallBlocks.CHAIR, S));
        if (lamp && g.get(a.x() + u, y, a.z() + v).is(HallBlocks.TABLE)) put(u, 1, v, face(CampGear.CAMP_LANTERN, N));
    }

    private void build() {
        int G = a.group();
        for (int u = 0; u < W; u++) for (int v = 0; v < D + 4; v++) {                                          // nothing left but the pillars (and what's over them)
            if (v >= D && (u < 24 || u > 38)) continue;
            for (int up = 0; up < 5; up++) { BlockState s = g.get(a.x() + u, y + up, a.z() + v); if (!s.isAir() && !s.is(HallBlocks.PILLAR) && !s.is(HallBlocks.SHAFT) && !s.is(HallBlocks.VAULT) && !(s.getBlock() instanceof HallBlocks.Overhead) && !(s.is(HallBlocks.BULKHEAD))) set(u, up, v, null); }
        }
        g.take(a.x(), a.z(), a.x() + W - 1, a.z() + D - 1, a.f(), true);
        g.take(a.x() - 2, a.z() - 2, a.x() + W + 1, a.z() + D + 3, a.f(), false);
        wall(0, 0, W - 1, 0, 4); wall(0, D - 1, W - 1, D - 1, 4); wall(0, 1, 0, D - 2, 4); wall(W - 1, 1, W - 1, D - 2, 4);
        for (int u = 0; u < W; u++) if (Halls.tall(g.get(a.x() + u, y, a.z() - 2)) >= 1 && g.air(a.x() + u, y, a.z() - 1))          // (no nook left behind it)
            for (int up = 0; up < 5; up++) if (g.air(a.x() + u, y + up, a.z() - 1)) g.set(a.x() + u, y + up, a.z() - 1, Halls.wall(HallBlocks.SCRAP_WALL, a.x() + u, a.z() - 1, up, true, 1));
        door(29, D - 1, 4, true);
        for (int u : new int[]{27, 34}) if (!pillar(u, D - 1)) { for (int up = 0; up < 4; up++) set(u, up, D - 1, Halls.wall(HallBlocks.SCRAP_WALL, a.x() + u, a.z() + D - 1, up, true, 1)); if (g.air(a.x() + u, y + 3, a.z() + D)) g.set(a.x() + u, y + 3, a.z() + D, of(HallBlocks.FLAG, S).setValue(HallBlocks.GROUP, G)); }
        for (int u : new int[]{26, 35}) if (air(u, 0, D)) g.set(a.x() + u, y, a.z() + D, face(CampGear.CAMP_LANTERN, S));
        // where they sleep
        wall(17, 1, 17, 13, 3); wall(1, 13, 17, 13, 3); door(8, 13, 3, true);
        for (int u = 2; u <= 15; u += 2) bed(HallBlocks.BUNK, u, 1);
        for (int u = 3; u <= 15; u += 3) bed(HallBlocks.HAMMOCK, u, 6);
        for (int u = 1; u <= 16; u += 5) put(u, 0, 11, face(Level1Blocks.LOCKER, S));
        put(16, 0, 10, face(CampGear.CAMP_LANTERN, WE));
        // the store
        wall(47, 1, 47, 11, 3); wall(47, 11, W - 2, 11, 3); door(52, 11, 3, true);
        for (int v = 2; v <= 8; v += 3) for (int u = 49; u <= 59; u++) if (put(u, 0, v, Crates.RACK.defaultBlockState().setValue(HallBlocks.AXIS, Direction.Axis.X)) && r.nextInt(3) > 0) put(u, 1, v, Crates.state(r.nextInt(6), r.nextInt(3), Direction.from2DDataValue(r.nextInt(4))));
        for (int v = 1; v <= 9; v += 2) put(60, 0, v, r.nextBoolean() ? of(HallBlocks.SACK_STACK, WE) : face(Level94Blocks.BARREL, WE));
        // the yard: somewhere to eat, the notices, the radio, the generator
        for (int u = 3; u <= 19; u += 5) { table(u, 16, u % 2 == 1); table(u, 23, u % 2 == 0); }
        put(1, 0, 17, face(Level94Blocks.STOVE, E)); put(1, 0, 18, of(HallBlocks.TABLE, E)); put(1, 1, 18, face(CampGear.CAN_STOVE, E)); put(1, 0, 20, face(Level94Blocks.BARREL, E)); put(1, 0, 21, of(HallBlocks.SACK_STACK, E));
        wall(22, 14, 25, 14, 3);
        for (int up = 0; up < 3; up++) for (int u = 22; u <= 25; u++) if (!pillar(u, 14)) set(u, up, 14, Halls.wall(HallBlocks.SCRAP_WALL, a.x() + u, a.z() + 14, up, true, 1));
        put(23, 1, 15, of(HallBlocks.BOARD, S)); g.mark("board", a.x() + 23, y, a.z() + 16);
        put(25, 2, 15, of(HallBlocks.FLAG, S).setValue(HallBlocks.GROUP, G));
        put(56, 0, 14, of(HallBlocks.TABLE, S)); put(57, 0, 14, of(HallBlocks.TABLE, S)); put(56, 1, 14, face(Level94Blocks.RADIO, S)); put(56, 0, 15, of(HallBlocks.CHAIR, N)); put(57, 1, 14, face(CampGear.CAMP_LANTERN, S)); g.mark("radio", a.x() + 56, y, a.z() + 14);
        put(58, 0, 23, of(HallBlocks.SET, WE)); put(60, 0, 23, face(Level94Blocks.BARREL, WE)); put(60, 0, 22, face(Level94Blocks.BARREL, WE)); g.mark("generator", a.x() + 58, y, a.z() + 23);
        for (int u = 42; u <= 52; u += 5) if (r.nextInt(3) > 0) put(u, 0, 24, Crates.state(r.nextInt(6), 2, S));
        // rugs out of somebody's house, with something to sit on round them; what's come in and hasn't been put away
        Block[] rugs = {net.minecraft.world.level.block.Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.GREEN), net.minecraft.world.level.block.Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.BROWN), net.minecraft.world.level.block.Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.CYAN)};
        for (int u0 : new int[]{37, 48}) {
            int v0 = u0 == 37 ? 20 : 16;
            put(u0 + 2, 0, v0 + 1, Crates.state(r.nextInt(6), 0, S)); put(u0 + 2, 1, v0 + 1, face(CampGear.CAMP_LANTERN, S));
            put(u0, 0, v0 + 1, face(Level94Blocks.ARMCHAIR, E)); put(u0 + 4, 0, v0 + 1, face(Level94Blocks.ARMCHAIR, WE)); put(u0 + 2, 0, v0 + 3, of(HallBlocks.CHAIR, N)); put(u0 + 3, 0, v0 + 3, of(HallBlocks.CHAIR, N));
            for (int u = u0; u < u0 + 5; u++) for (int v = v0; v < v0 + 4; v++) put(u, 0, v, rugs[G].defaultBlockState());
        }
        for (int u = 27; u <= 45; u += 9) for (int k = 0; k < 3; k++) if (put(u + k, 0, 14, k == 1 && r.nextBoolean() ? of(HallBlocks.SACK_STACK, S) : Crates.state(r.nextInt(6), 2, S)) && r.nextInt(3) == 0) put(u + k, 1, 14, Crates.state(r.nextInt(6), r.nextInt(2), S));
        door(30, 14, 4, true);
        switch (G) {
            case Bases.WAYFINDERS -> {                                                                         // the room with the map
                wall(19, 12, 45, 12, 3); door(30, 12, 4, true); wall(45, 1, 45, 11, 3);
                for (int up = 0; up < 4; up++) for (int u = 29; u <= 35; u++) if (!pillar(u, 0)) set(u, up, 0, Halls.wall(HallBlocks.SCRAP_WALL, a.x() + u, a.z(), up, true, 1));
                put(32, 1, 1, of(HallBlocks.BIG_MAP, S)); g.mark("map", a.x() + 32, y, a.z() + 3);
                put(37, 1, 1, of(HallBlocks.BOARD, S));
                for (int v = 5; v <= 9; v += 2) for (int u = 28; u <= 36; u += 2) put(u, 0, v, of(HallBlocks.CHAIR, N));
                put(27, 0, 2, of(HallBlocks.TABLE, S)); put(26, 0, 2, of(HallBlocks.TABLE, S)); put(26, 1, 2, face(CampGear.CAMP_LANTERN, S));
                for (int v = 2; v <= 10; v++) if (v != 6) { put(18, 0, v, face(Level1Blocks.LOCKER, E)); put(44, 0, v, face(Level1Blocks.LOCKER, WE)); }
                post("leader", 30, 3); post("member", 23, 6); post("member", 40, 6);
            }
            case Bases.EVEN_TRADE -> {                                                                         // stalls, and a strongroom
                for (int k = 0; k < 4; k++) { int u = 19 + k * 5 + (k > 1 ? 1 : 0); for (int q = 0; q < 3; q++) put(u + 2 - q, 0, 9, of(HallBlocks.STALL, S).setValue(HallBlocks.GROUP, k % 3).setValue(HallBlocks.THIRD, q)); post("trader", u + 1, 7); }
                BlockState steel = RddLab.PANEL_RIVETED.defaultBlockState();
                for (int u = 28; u <= 40; u++) for (int v = 1; v <= 5; v++) for (int up = 0; up < 3; up++) if ((u == 28 || u == 40 || v == 5) && !pillar(u, v) && !(v == 5 && u >= 33 && u <= 34)) put(u, up, v, v == 5 && up == 1 ? net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState().setValue(net.minecraft.world.level.block.IronBarsBlock.EAST, true).setValue(net.minecraft.world.level.block.IronBarsBlock.WEST, true) : steel);
                for (int u = 29; u <= 39; u += 2) put(u, 0, 1, face(HomeBlocks.SAFE, S));
                for (int u = 30; u <= 39; u += 3) put(u, 0, 3, Crates.state(r.nextInt(6), 2, S));
                g.mark("strongroom", a.x() + 34, y, a.z() + 3);
                post("leader", 34, 7); post("member", 44, 5);
            }
            default -> {                                                                                       // beds, a medicine shelf, and the bench
                wall(19, 12, 45, 12, 3); door(30, 12, 4, true); wall(45, 1, 45, 11, 3);
                for (int u = 20; u <= 36; u += 3) { thing("exam_bed", S, u, 0, 2); thing("exam_bed", N, u, 0, 9); }
                for (int u = 19; u <= 36; u += 3) if (!pillar(u, 0)) { set(u, 2, 0, Halls.wall(HallBlocks.SCRAP_WALL, a.x() + u, a.z(), 2, true, 1)); thing("medicine", S, u, 2, 1); }
                for (int v = 2; v <= 8; v++) put(44, 0, v, of(HallBlocks.TABLE, WE));
                put(44, 1, 3, face(RddLab.OSCILLOSCOPE, WE)); put(44, 1, 6, face(CampGear.CAMP_LANTERN, WE)); put(43, 0, 4, of(HallBlocks.CHAIR, E));
                g.mark("bench", a.x() + 43, y, a.z() + 5);
                post("medic", 28, 6); post("medic", 38, 6); post("leader", 42, 4); post("member", 24, 6);
            }
        }
        lights(7, 1, 60); lights(18, 1, 60); lights(24, 20, 44);
        for (int u = 4; u < 60; u += 8) if (air(u, 4, 10)) set(u, 4, 10, Halls.batten(true, true));
        post("guard", 28, 24); post("guard", 34, 24); post("member", 11, 17); post("member", 16, 21); post("member", 54, 16); post("member", 40, 18); post("member", 46, 21);
        g.mark("settlement", a.x() + 31, y, a.z() + D - 2);
    }

    // ------------------------------------------------------------------ their colours, out in the Halls

    /** Tied to a pillar here and there, on a settlement's own floor and one other, the more of it the nearer; with something left under it, and a note. */
    static void cloths(Region g) {
        for (Bases.Base a : g.spec.near()) {
            int far = Math.max(Math.abs(a.ri() - g.spec.ri()), Math.abs(a.rj() - g.spec.rj()));
            Random r = g.dice(a.group(), a.x(), a.z(), 542);
            for (int k = 0, n = far == 0 ? 3 : far == 1 ? 2 : 1; k < n; k++) {
                int f = k > 0 && r.nextInt(2) == 0 ? Halls.LOW + r.nextInt(Halls.FLOORS) : a.f();
                if (g.motif(f).upper) f--;
                for (int t = 0; t < 200; t++) {
                    int x = g.x0 + 2 + r.nextInt(Halls.SIZE - 4), z = g.z0 + 2 + r.nextInt(Halls.SIZE - 4), y = Halls.floorY(f);
                    Direction d = Direction.from2DDataValue(r.nextInt(4));
                    BlockState on = g.get(x, y + 1, z);
                    int X = x + d.getStepX(), Z = z + d.getStepZ();
                    if (!on.is(HallBlocks.PILLAR) && !on.is(HallBlocks.SHAFT) || !g.in(X + d.getStepX(), Z + d.getStepZ()) || g.old(X, Z) || a.has(X, y, Z, 3)) continue;
                    if (!g.air(X, y, Z) || !g.air(X, y + 1, Z) || !g.air(X, y + 2, Z) || !g.stand(X + d.getStepX(), Z + d.getStepZ(), f) || g.taken(X, Z, f)) continue;
                    g.set(X, y + 1, Z, Halls.facing(HallBlocks.CLOTH, d).setValue(HallBlocks.GROUP, a.group()));
                    g.set(X, y, Z, Halls.facing(HallBlocks.PARCEL, d).setValue(HallBlocks.GROUP, a.group()).setValue(HallBlocks.FULL, true));
                    g.take(X, Z, X, Z, f, false);
                    g.mark("cloth " + a.group(), X, y, Z);
                    break;
                }
            }
        }
    }
}
