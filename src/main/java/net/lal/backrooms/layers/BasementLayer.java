package net.lal.backrooms.layers;

import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * The Basement: endless, dry, dark. This is its layer-plumbing version: sections are laid out by Level 0's planner and fitted out with the
 * old basement's concrete rooms (the real Basement, with its kinds of room and the Vaults, replaces {@link #fit} in the next stage).
 * Each section has a flight down (to Water Damage), and one up (to the Abandoned Studio, or very rarely straight to Level 0).
 */
final class BasementLayer {
    private BasementLayer() {}

    /** One section in this many has its way up lead straight to Level 0 [DEFAULT]. */
    static float toLevel0() { return (float) BasementConfig.get().toLevel0; }

    static void build(ServerLevel L, Layers.Data d, int tx, int tz) {
        RandomSource r = RandomSource.create(Layers.mix(L.getSeed(), tx, tz, 0xBA5E3EL));
        Layout P = Layers.plan(L, tx, tz, 0xBA5E3E00L, r);
        int[] mid = Layers.middle(P);
        boolean[][] reach = Level0Basement.reach(P, mid[0], mid[1]);
        fit(L, P, r, reach);
        int ox = P.origin.getX(), oz = P.origin.getZ();
        d.add("o|" + tx + "|" + tz + "|" + (ox + mid[0]) + "|" + (oz + mid[1]));
        java.util.List<Layers.Flight> mine = new java.util.ArrayList<>();
        Layers.Flight dn = Layers.findFlight(P, r, true, Layers.FLOOR_Y, mine, ox, oz, false);
        if (dn != null) { Layers.buildFlight(L, dn); mine.add(dn); d.add(dn.key()); }
        boolean skip = r.nextFloat() < toLevel0();
        Layers.Flight up = skip ? Layers.findFlight(P, r, false, Layers.FLOOR_Y, mine, ox, oz, true, BasementConfig.get().skipSteps) : null;       // a very long stair that skips the Studio
        if (up == null) up = Layers.findFlight(P, r, false, Layers.FLOOR_Y, mine, ox, oz, skip);
        if (up != null) { Layers.buildFlight(L, up); mine.add(up); d.add(up.key()); }
        if (r.nextFloat() < BasementConfig.get().fakeStairs) {                                  // and now and then a stair that goes nowhere: a few steps, then a wall
            Layers.Flight f = Layers.findFlight(P, r, r.nextBoolean(), Layers.FLOOR_Y, mine, ox, oz, false);
            if (f != null) Layers.buildFlight(L, new Layers.Flight(f.x(), f.z(), f.dir(), f.down(), f.floorY(), 3 + r.nextInt(3), false));   // never registered: there is no trigger
        }
    }

    static void fit(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        Level0Basement.place(L, P, r, reach);
        districts(L, P);
        rottenPatch(L, P, r, reach);
        furnish(L, P, r, reach);
        ironDoor(L, P, r, reach);
    }

    /** One section in this many has a 3x3 patch of rotten floor somewhere in the open; it gives way and drops you into Water Damage [DEFAULT]. */
    static float patchChance() { return (float) BasementConfig.get().rottenPatch; }

    private static void rottenPatch(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        if (r.nextFloat() >= patchChance()) return;
        int S = net.lal.backrooms.BackroomsGenerator.SIZE;
        for (int tries = 0; tries < 60; tries++) {
            int x = 6 + r.nextInt(S - 12), z = 6 + r.nextInt(S - 12);
            boolean ok = true;
            for (int dx = -1; dx <= 1 && ok; dx++) for (int dz = -1; dz <= 1; dz++) if (!reach[x + dx][z + dz] || P.airTop[x + dx][z + dz] < Layers.H) { ok = false; break; }
            if (!ok) continue;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                L.setBlock(new net.minecraft.core.BlockPos(P.origin.getX() + x + dx, Layers.FLOOR_Y, P.origin.getZ() + z + dz),
                        net.lal.backrooms.level0.WaterBlocks.FLOOR_ROTTEN.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            return;
        }
    }

    /**
     * Workshops and storage closets against the walls: a run of three cells along a wall, each a vanilla fitting or one of ours. Needs open floor, two blocks of air,
     * and a wall behind. The number per section is in the config; where they land is random.
     */
    private static void furnish(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        BasementConfig cfg = BasementConfig.get();
        int S = net.lal.backrooms.BackroomsGenerator.SIZE;
        int[] want = {cfg.workshops, cfg.closets};
        int ox = P.origin.getX(), oz = P.origin.getZ(), y = Layers.FLOOR_Y + 1;
        for (int kind = 0; kind < 2; kind++)
            for (int made = 0, tries = 0; made < want[kind] && tries < 200; tries++) {
                int x = 4 + r.nextInt(S - 8), z = 4 + r.nextInt(S - 8);
                net.minecraft.core.Direction wall = net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(r);
                net.minecraft.core.Direction along = wall.getClockWise();
                net.minecraft.core.BlockPos[] cells = new net.minecraft.core.BlockPos[3];
                boolean ok = true;
                for (int i = 0; i < 3 && ok; i++) {
                    int cx = x + along.getStepX() * i, cz = z + along.getStepZ() * i;
                    if (!reach[cx][cz] || P.airTop[cx][cz] < Layers.H) { ok = false; break; }
                    net.minecraft.core.BlockPos c = new net.minecraft.core.BlockPos(ox + cx, y, oz + cz);
                    ok = L.getBlockState(c).isAir() && L.getBlockState(c.above()).isAir() && L.getBlockState(c.below()).isSolid()
                            && L.getBlockState(c.relative(wall)).isSolid() && !L.getBlockState(c.relative(wall)).is(net.lal.backrooms.BackroomsMod.PULL_CHAIN_LAMP);
                    cells[i] = c;
                }
                if (!ok) continue;
                net.minecraft.world.level.block.state.BlockState[] set = new net.minecraft.world.level.block.state.BlockState[3];
                net.minecraft.core.Direction face = wall.getOpposite();
                if (kind == 0) {
                    set[0] = net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState();
                    set[1] = net.minecraft.world.level.block.Blocks.GRINDSTONE.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.GrindstoneBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                            .setValue(net.minecraft.world.level.block.GrindstoneBlock.FACING, face);
                    set[2] = net.minecraft.world.level.block.Blocks.ANVIL.defaultBlockState().setValue(net.minecraft.world.level.block.AnvilBlock.FACING, along);
                } else {
                    set[0] = net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, net.minecraft.core.Direction.UP);
                    set[1] = net.lal.backrooms.BackroomsMod.SUPPLY_BOX.defaultBlockState();
                    set[2] = net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, face);
                }
                for (int i = 0; i < 3; i++) L.setBlock(cells[i], set[i], net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                if (kind == 1) L.setBlock(cells[0].above(), net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                made++;
            }
    }

    /** A one-way iron door set into a wall, facing the open floor in front of it. */
    static void ironDoor(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        if (r.nextFloat() >= BasementConfig.get().ironDoor) return;
        int S = net.lal.backrooms.BackroomsGenerator.SIZE, ox = P.origin.getX(), oz = P.origin.getZ(), y = Layers.FLOOR_Y + 1;
        for (int tries = 0; tries < 300; tries++) {
            int x = 4 + r.nextInt(S - 8), z = 4 + r.nextInt(S - 8);
            net.minecraft.core.Direction out = net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(r);
            if (!reach[x][z] || P.airTop[x][z] < Layers.H) continue;
            net.minecraft.core.BlockPos in = new net.minecraft.core.BlockPos(ox + x, y, oz + z), wall = in.relative(out.getOpposite());
            if (!L.getBlockState(in).isAir() || !L.getBlockState(in.above()).isAir() || !L.getBlockState(in.below()).isSolid()) continue;
            if (!L.getBlockState(wall).isSolid() || !L.getBlockState(wall.above()).isSolid()) continue;
            var door = net.lal.backrooms.BackroomsMod.BASEMENT_IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, out);
            L.setBlock(wall, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 3);
            L.setBlock(wall.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
            return;
        }
    }

    /** The kinds of place the Basement is made of, by 24-block district: 0 plain concrete, 1 panelled rooms, 2 the Vaults (brick, with piers), 3 unfinished (bare poured concrete). */
    static int kind(long seed, int wx, int wz) {
        long h = Layers.mix(seed, Math.floorDiv(wx, 24), Math.floorDiv(wz, 24), 0xD157L);
        double v = ((h >>> 11) & 0xFFFF) / 65536.0;
        BasementConfig c = BasementConfig.get();
        double t = Math.max(1e-9, c.plain + c.panelled + c.vaults + c.unfinished), a = v * t;
        return a < c.plain ? 0 : a < c.plain + c.panelled ? 1 : a < c.plain + c.panelled + c.vaults ? 2 : 3;
    }

    private static void districts(ServerLevel L, Layout P) {
        int S = net.lal.backrooms.BackroomsGenerator.SIZE;
        net.minecraft.world.level.block.state.BlockState plain = net.lal.backrooms.BackroomsMod.BASEMENT_WALL.defaultBlockState(),
                stained = net.lal.backrooms.BackroomsMod.BASEMENT_WALL_STAINED.defaultBlockState();
        net.minecraft.core.BlockPos.MutableBlockPos c = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int wx = P.origin.getX() + x, wz = P.origin.getZ() + z, k = kind(L.getSeed(), wx, wz);
                c.set(wx, Layers.FLOOR_Y + Layers.H, wz);
                if (L.getBlockState(c).isAir() && ((Layers.mix(L.getSeed(), wx, wz, 0x1A3BL) >>> 9) & 0xFFFF) < (int) (65536 * BasementConfig.get().lampChance))
                    L.setBlock(c, net.lal.backrooms.BackroomsMod.PULL_CHAIN_LAMP.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                if (k == 0) continue;
                net.minecraft.world.level.block.state.BlockState to = k == 1 ? net.lal.backrooms.BackroomsMod.BASEMENT_PANELLING.defaultBlockState()
                        : k == 2 ? ((wx % 8 == 0 && wz % 8 == 0) ? net.lal.backrooms.BackroomsMod.BASEMENT_PIER.defaultBlockState() : net.lal.backrooms.BackroomsMod.BASEMENT_VAULT_BRICK.defaultBlockState())
                        : net.lal.backrooms.BackroomsMod.BASEMENT_PIER.defaultBlockState();
                for (int y = Layers.FLOOR_Y + 1; y <= Layers.FLOOR_Y + Layers.H; y++) {
                    c.set(wx, y, wz);
                    net.minecraft.world.level.block.state.BlockState b = L.getBlockState(c);
                    if (b.is(plain.getBlock()) || b.is(stained.getBlock())) L.setBlock(c, to, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                }
            }
    }
}
