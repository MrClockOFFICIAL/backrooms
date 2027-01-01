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
public final class BasementLayer {
    private BasementLayer() {}

    static void build(ServerLevel L, Layers.Data d, int tx, int tz) {
        RandomSource r = RandomSource.create(Layers.mix(L.getSeed(), tx, tz, 0xBA5E3EL));
        Layout P = Layers.plan(L, Layers.BASEMENT, tx, tz, 0xBA5E3E00L, r);
        int[] mid = Layers.middle(P);
        boolean[][] reach = Level0Basement.reach(P, mid[0], mid[1]);
        int[] patch = fit(L, P, r, reach);
        int ox = P.origin.getX(), oz = P.origin.getZ();
        d.add("o|" + tx + "|" + tz + "|" + (ox + mid[0]) + "|" + (oz + mid[1]));
        int fy = net.lal.backrooms.Strata.BASEMENT_FLOOR;
        java.util.List<Layers.Flight> mine = new java.util.ArrayList<>();
        // two stairwells down to Water Damage (their upper halves are here, their lower halves in the Water section under this one)
        for (int k = 0; k < 2; k++) {
            int[] c = Shaft.position(L.getSeed(), tx, tz, Shaft.SALT_BW + k);
            net.lal.backrooms.Landmarks.add(L, "l0:water_stair", new net.minecraft.core.BlockPos(c[0], fy + 1, c[1]));
            Shaft.place(L, c[0], c[1], net.lal.backrooms.Strata.WATER_FLOOR, fy, net.lal.backrooms.Strata.WATER_TOP, fy + 4);
            net.minecraft.core.BlockPos hd = Shaft.headDoor(c[0], c[1], net.lal.backrooms.Strata.WATER_FLOOR, fy);
            Shaft.open(L, hd, Shaft.topOut(net.lal.backrooms.Strata.WATER_FLOOR, fy), fy, Layers.H - 1, net.lal.backrooms.BackroomsMod.BASEMENT_FLOOR.defaultBlockState(), 60);
        }
        // the one stairwell up, to the Abandoned Studio (the Studio builds its upper half); now and then its foot is the one-way iron door
        int[] c = Shaft.cellCenter(L.getSeed(), tx, tz, Shaft.SALT_SB);
        Shaft.place(L, c[0], c[1], fy, net.lal.backrooms.Strata.STUDIO_FLOOR, fy, net.lal.backrooms.Strata.BASEMENT_TOP - 1);
        net.minecraft.core.BlockPos fd = Shaft.footDoor(c[0], c[1], fy);
        Shaft.open(L, fd, Shaft.bottomOut(), fy, Layers.H - 1, net.lal.backrooms.BackroomsMod.BASEMENT_FLOOR.defaultBlockState(), 60);
        if (r.nextFloat() < BasementConfig.get().ironDoor) ironDoorAt(L, fd);
        if (r.nextFloat() < BasementConfig.get().fakeStairs) {                                  // and now and then a stair that goes nowhere: a few steps, then a wall
            Layers.Flight f = Layers.findFlight(P, r, r.nextBoolean(), fy, mine, ox, oz, false);
            if (f != null) net.lal.backrooms.Landmarks.add(L, "l0:stairs_to_nowhere", new net.minecraft.core.BlockPos(f.x(), fy + 1, f.z()).relative(f.dir(), -2));
            if (f != null) Layers.buildFlight(L, new Layers.Flight(f.x(), f.z(), f.dir(), f.down(), f.floorY(), 3 + r.nextInt(3), false));   // never registered: there is no trigger
        }
        if (patch != null) rottenChute(L, d, patch[0], patch[1]);
    }

    /** Fits a plan out as the Basement; returns where its rotten patch is (centre x, z), if it has one. */
    static int[] fit(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        Level0Basement.place(L, P, r, reach);
        districts(L, P);
        int[] patch = rottenPatch(L, P, r, reach);
        furnish(L, P, r, reach);
        passages(L, P, r, reach);
        pierNumbers(L, P);
        return patch;
    }

    /**
     * Service passages: a straight 1-wide, 2-high cut through solid wall from one open cell to another open cell up to passageLen blocks off, kept only where both
     * flanks are solid the whole way (so it never breaks into a room). Pipes run along the roof and a pull-chain lamp hangs every ninth block.
     */
    static void passages(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        BasementConfig cfg = BasementConfig.get();
        int S = net.lal.backrooms.BackroomsGenerator.SIZE, ox = P.origin.getX(), oz = P.origin.getZ(), y = net.lal.backrooms.Strata.BASEMENT_FLOOR + 1;
        net.minecraft.core.BlockPos.MutableBlockPos m = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int made = 0, tries = 0; made < cfg.passages && tries < 4000; tries++) {
            int x = 3 + r.nextInt(S - 6), z = 3 + r.nextInt(S - 6);
            net.minecraft.core.Direction d = net.minecraft.core.Direction.Plane.HORIZONTAL.getRandomDirection(r);
            if (!reach[x][z] || P.airTop[x][z] < Layers.H) continue;
            int len = 0;
            boolean ok = false;
            for (int k = 1; k <= cfg.passageLen; k++) {
                int cx = x + d.getStepX() * k, cz = z + d.getStepZ() * k;
                if (cx < 2 || cz < 2 || cx >= S - 2 || cz >= S - 2) break;
                if (reach[cx][cz] && P.airTop[cx][cz] >= Layers.H) { ok = k >= 3; len = k; break; }
                boolean solid = L.getBlockState(m.set(ox + cx, y, oz + cz)).isSolid() && L.getBlockState(m.set(ox + cx, y + 1, oz + cz)).isSolid()
                        && L.getBlockState(m.set(ox + cx, y + 2, oz + cz)).isSolid() && L.getBlockState(m.set(ox + cx, y - 1, oz + cz)).isSolid();
                if (!solid) break;
            }
            if (!ok) continue;
            for (int k = 1; k < len; k++) {
                int cx = ox + x + d.getStepX() * k, cz = oz + z + d.getStepZ() * k;
                L.setBlock(m.set(cx, y, cz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                L.setBlock(m.set(cx, y + 1, cz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                net.minecraft.world.level.block.state.BlockState roof = k % 9 == 4 ? net.lal.backrooms.BackroomsMod.PULL_CHAIN_LAMP.defaultBlockState()
                        : net.lal.backrooms.BackroomsMod.YELLOW_PIPE.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, d.getAxis());
                L.setBlock(m.set(cx, y + 2, cz), roof, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
            made++;
        }
    }

    /**
     * Numbers on the Vault piers [ANSWER 16 Dec: numbers that skip or repeat]: a stencilled number on one open face of each pier, counting along its row of piers,
     * except that now and then a pier has none, repeats its neighbour's number, or is out of order. Never explained.
     */
    static void pierNumbers(ServerLevel L, Layout P) {
        int S = net.lal.backrooms.BackroomsGenerator.SIZE, ox = P.origin.getX(), oz = P.origin.getZ(), y = net.lal.backrooms.Strata.BASEMENT_FLOOR + 2;
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int wx = ox + x, wz = oz + z;
                if (wx % 8 != 0 || wz % 8 != 0 || kind(L.getSeed(), wx, wz) != 2) continue;
                net.minecraft.core.BlockPos pier = new net.minecraft.core.BlockPos(wx, y, wz);
                if (!L.getBlockState(pier).is(net.lal.backrooms.BackroomsMod.BASEMENT_PIER)) continue;
                long h = Layers.mix(L.getSeed(), wx, wz, 0x4E0B3AL);
                int n = Math.floorMod(wx / 8, 60) + 1, roll = (int) ((h >>> 20) % 100);
                if (roll < 12) continue;                                           // no number
                if (roll < 22) n = Math.max(1, n - 1);                             // the same as the one before
                else if (roll < 30) n += 2 + (int) ((h >>> 40) % 5);              // out of order
                for (net.minecraft.core.Direction f : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    net.minecraft.core.BlockPos at = pier.relative(f);
                    if (!L.getBlockState(at).isAir() || !L.getBlockState(at.below()).isAir()) continue;
                    L.setBlock(at, net.minecraft.world.level.block.Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(net.minecraft.world.level.block.WallSignBlock.FACING, f), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                    if (L.getBlockEntity(at) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign) {
                        sign.setText(new net.minecraft.world.level.block.entity.SignText(java.util.List.of(net.minecraft.network.chat.Component.empty(), net.minecraft.network.chat.Component.literal(String.valueOf(n)), net.minecraft.network.chat.Component.empty(), net.minecraft.network.chat.Component.empty()),
                                java.util.Collections.nCopies(4, net.minecraft.network.chat.Component.empty()), net.minecraft.world.item.DyeColor.BLACK, false), net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
                    }
                    break;
                }
            }
    }

    /** One section in this many has a 3x3 patch of rotten floor somewhere in the open; it gives way and drops you into Water Damage [DEFAULT]. */
    static float patchChance() { return (float) BasementConfig.get().rottenPatch; }

    private static int[] rottenPatch(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        if (r.nextFloat() >= patchChance()) return null;
        int S = net.lal.backrooms.BackroomsGenerator.SIZE;
        for (int tries = 0; tries < 60; tries++) {
            int x = 6 + r.nextInt(S - 12), z = 6 + r.nextInt(S - 12);
            boolean ok = true;
            for (int dx = -1; dx <= 1 && ok; dx++) for (int dz = -1; dz <= 1; dz++) if (!reach[x + dx][z + dz] || P.airTop[x + dx][z + dz] < Layers.H) { ok = false; break; }
            if (!ok) continue;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                L.setBlock(new net.minecraft.core.BlockPos(P.origin.getX() + x + dx, net.lal.backrooms.Strata.BASEMENT_FLOOR, P.origin.getZ() + z + dz),
                        net.lal.backrooms.level0.WaterBlocks.FLOOR_ROTTEN.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            return new int[]{P.origin.getX() + x, P.origin.getZ() + z};
        }
        return null;
    }

    /**
     * The rotten patch is a real fall now: a 3 x 3 chute from under the patch down to Water Damage, with a landing built for it (the Water section under this
     * one is built first if it is not yet). The fall does not hurt: the chute is registered and {@link net.lal.backrooms.Strata#tick} wipes the fall in it.
     */
    private static void rottenChute(ServerLevel L, Layers.Data d, int wx, int wz) {
        int tx = Math.floorDiv(wx, Layers.TILE), tz = Math.floorDiv(wz, Layers.TILE);
        Layers.ensureTile(L, Layers.WATER, tx, tz);
        net.lal.backrooms.Landmarks.add(L, "l0:rotten_patch", new net.minecraft.core.BlockPos(wx, net.lal.backrooms.Strata.BASEMENT_FLOOR + 1, wz));
        int fy = net.lal.backrooms.Strata.BASEMENT_FLOOR, fw = net.lal.backrooms.Strata.WATER_FLOOR;
        Shaft.chute(L, wx, wz, 1, fw, fy, fw + 1, fy - 1, Layers.H + 1);
        net.lal.backrooms.Strata.Chutes.get(L).add(wx, wz, 1);
        Shaft.connect(L, wx + 2, wz, fw, Layers.H - 1, net.minecraft.core.Direction.EAST, net.lal.backrooms.level0.WaterBlocks.FLOOR_WET.defaultBlockState(), 60);
    }

    /**
     * Workshops and storage closets against the walls: a run of three cells along a wall, each a vanilla fitting or one of ours. Needs open floor, two blocks of air,
     * and a wall behind. The number per section is in the config; where they land is random.
     */
    private static void furnish(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        BasementConfig cfg = BasementConfig.get();
        int S = net.lal.backrooms.BackroomsGenerator.SIZE;
        int[] want = {cfg.workshops, cfg.closets};
        int ox = P.origin.getX(), oz = P.origin.getZ(), y = net.lal.backrooms.Strata.BASEMENT_FLOOR + 1;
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

    /** The foot of the stairwell up is a one-way iron door (it closes and is a wall again behind whoever goes through). */
    static void ironDoorAt(ServerLevel L, net.minecraft.core.BlockPos at) {
        var door = net.lal.backrooms.BackroomsMod.BASEMENT_IRON_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, net.minecraft.core.Direction.WEST);
        L.setBlock(at, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER), 3);
        L.setBlock(at.above(), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER), 3);
    }

    /** The kinds of place the Basement is made of, by 24-block district: 0 plain concrete, 1 panelled rooms, 2 the Vaults (brick, with piers), 3 unfinished (bare poured concrete). */
    public static int kind(long seed, int wx, int wz) {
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
                c.set(wx, net.lal.backrooms.Strata.BASEMENT_FLOOR + Layers.H, wz);
                if (L.getBlockState(c).isAir() && ((Layers.mix(L.getSeed(), wx, wz, 0x1A3BL) >>> 9) & 0xFFFF) < (int) (65536 * BasementConfig.get().lampChance))
                    L.setBlock(c, net.lal.backrooms.BackroomsMod.PULL_CHAIN_LAMP.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                if (k == 0) continue;
                net.minecraft.world.level.block.state.BlockState to = k == 1 ? net.lal.backrooms.BackroomsMod.BASEMENT_PANELLING.defaultBlockState()
                        : k == 2 ? ((wx % 8 == 0 && wz % 8 == 0) ? net.lal.backrooms.BackroomsMod.BASEMENT_PIER.defaultBlockState() : net.lal.backrooms.BackroomsMod.BASEMENT_VAULT_BRICK.defaultBlockState())
                        : net.lal.backrooms.BackroomsMod.BASEMENT_PIER.defaultBlockState();
                for (int y = net.lal.backrooms.Strata.BASEMENT_FLOOR + 1; y <= net.lal.backrooms.Strata.BASEMENT_FLOOR + Layers.H; y++) {
                    c.set(wx, y, wz);
                    net.minecraft.world.level.block.state.BlockState b = L.getBlockState(c);
                    if (b.is(plain.getBlock()) || b.is(stained.getBlock())) L.setBlock(c, to, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                }
            }
    }
}
