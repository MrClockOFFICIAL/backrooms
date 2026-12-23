package net.lal.backrooms.layers;

import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.level0.WaterDamage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * Level 0.11 Water Damage, the bottom layer: endless, built a section at a time with Level 0's planner and {@link WaterDamage#place}, which
 * rots everything in four stages towards a sump (the furthest walkable cell from the middle of the section, so a few hundred blocks between
 * sumps). Narrow stairs up ("U" flights) lead to the Basement.
 */
final class WaterLayer {
    private WaterLayer() {}

    static void build(ServerLevel L, Layers.Data d, int tx, int tz) {
        RandomSource r = RandomSource.create(Layers.mix(L.getSeed(), tx, tz, 0xA7E5D4L));
        Layout P = Layers.plan(L, Layers.WATER, tx, tz, 0x5eedba5eL, r);
        int[] mid = Layers.middle(P);
        boolean[][] reach = Level0Basement.reach(P, mid[0], mid[1]);
        WaterDamage.place(L, P, r, reach, mid[0], mid[1]);
        int ox = P.origin.getX(), oz = P.origin.getZ();
        d.add("o|" + tx + "|" + tz + "|" + (ox + mid[0]) + "|" + (oz + mid[1]));
        bedrooms(L, P, r, reach);
        int fw = net.lal.backrooms.Strata.WATER_FLOOR, fb = net.lal.backrooms.Strata.BASEMENT_FLOOR;
        for (int k = 0; k < 2; k++) {                                   // the lower halves of the two stairwells up (the Basement section over this one builds the upper halves)
            int[] c = Shaft.position(L.getSeed(), tx, tz, Shaft.SALT_BW + k);
            Shaft.place(L, c[0], c[1], fw, fb, fw, net.lal.backrooms.Strata.WATER_TOP - 1);
            net.minecraft.core.BlockPos fd = Shaft.footDoor(c[0], c[1], fw);
            Shaft.open(L, fd, Shaft.bottomOut(), fw, Layers.H - 1, net.lal.backrooms.level0.WaterBlocks.FLOOR_WET.defaultBlockState(), 60);
            wetFoot(L, c[0], c[1], fw);
        }
    }

    /** The lowest steps of the way up are slick: a film of water on the first stretch of floor outside the foot, and an arrow on the wall [ANSWER 16 Dec: wet lowest steps]. */
    static void wetFoot(ServerLevel L, int cx, int cz, int fw) {
        net.minecraft.core.BlockPos fd = Shaft.footDoor(cx, cz, fw);
        for (int k = 0; k <= 2; k++) {
            net.minecraft.core.BlockPos at = fd.west(k);
            if (L.getBlockState(at).isAir() && L.getBlockState(at.below()).isSolid())
                L.setBlock(at, net.lal.backrooms.level0.WaterBlocks.FILM.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    /** The lowest steps of a way up are slick: a film of water over the first three steps, and a painted arrow on each wall pointing up the flight [ANSWER 16 Dec: wet lowest steps]. */
    static void wetSteps(ServerLevel L, Layers.Flight f) {
        net.minecraft.core.Direction dir = f.dir(), side = dir.getClockWise();
        for (int k = 1; k <= 3; k++)
            for (int q = 0; q <= 1; q++) {
                int x = f.x() + dir.getStepX() * k + side.getStepX() * q, z = f.z() + dir.getStepZ() * k + side.getStepZ() * q;
                net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(x, f.floorY() + k + 1, z);
                if (L.getBlockState(at).isAir()) L.setBlock(at, net.lal.backrooms.level0.WaterBlocks.FILM.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
        for (int q = -1; q <= 2; q += 3) {                                                     // the two side walls, at the third step
            int x = f.x() + dir.getStepX() * 3 + side.getStepX() * q, z = f.z() + dir.getStepZ() * 3 + side.getStepZ() * q;
            net.minecraft.core.Direction inward = q == -1 ? side : side.getOpposite();
            net.minecraft.core.BlockPos in = new net.minecraft.core.BlockPos(x + inward.getStepX(), f.floorY() + 5, z + inward.getStepZ());
            if (L.getBlockState(in).isAir())
                L.setBlock(in, net.lal.backrooms.level0.WaterBlocks.ARROW.defaultBlockState().setValue(net.lal.backrooms.fisher_mill.WallDecalBlock.FACING, inward),
                        net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Sodden bedrooms, rare [ANSWER 16 Dec]: a bed (the dead colour of old bedding), a wardrobe against the wall, a candle on the floor. One section in four has one,
     * on a 3 x 4 patch of open floor.
     */
    static void bedrooms(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        if (r.nextFloat() >= BasementConfig.get().bedrooms) return;
        int S = net.lal.backrooms.BackroomsGenerator.SIZE, ox = P.origin.getX(), oz = P.origin.getZ(), y = net.lal.backrooms.Strata.WATER_FLOOR + 1;
        for (int tries = 0; tries < 300; tries++) {
            int x = 4 + r.nextInt(S - 10), z = 4 + r.nextInt(S - 10);
            boolean ok = true;
            for (int dx = 0; dx < 3 && ok; dx++) for (int dz = 0; dz < 4; dz++) {
                net.minecraft.core.BlockPos c = new net.minecraft.core.BlockPos(ox + x + dx, y, oz + z + dz);
                if (!reach[x + dx][z + dz] || !L.getBlockState(c).isAir() || !L.getBlockState(c.above()).isAir() || !L.getBlockState(c.below()).isSolid()) { ok = false; break; }
            }
            if (!ok) continue;
            net.minecraft.core.BlockPos foot = new net.minecraft.core.BlockPos(ox + x, y, oz + z), head = foot.south();
            var bed = net.minecraft.world.level.block.Blocks.STRAW_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.SOUTH);
            L.setBlock(foot, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT), 3);
            L.setBlock(head, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 3);
            var wd = net.lal.backrooms.level0.HomeBlocks.WARDROBE.defaultBlockState();
            if (wd.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)) wd = wd.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.WEST);
            L.setBlock(foot.east(2).south(2), wd, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            L.setBlock(foot.east(2), net.minecraft.world.level.block.Blocks.CANDLE.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            return;
        }
    }
}
