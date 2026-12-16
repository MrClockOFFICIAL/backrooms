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
        Layout P = Layers.plan(L, tx, tz, 0x5eedba5eL, r);
        int[] mid = Layers.middle(P);
        boolean[][] reach = Level0Basement.reach(P, mid[0], mid[1]);
        WaterDamage.place(L, P, r, reach, mid[0], mid[1]);
        int ox = P.origin.getX(), oz = P.origin.getZ();
        d.add("o|" + tx + "|" + tz + "|" + (ox + mid[0]) + "|" + (oz + mid[1]));
        java.util.List<Layers.Flight> mine = new java.util.ArrayList<>();
        for (int n = 0; n < 2; n++) {                                   // two ways up per section
            Layers.Flight f = Layers.findFlight(P, r, false, Layers.FLOOR_Y, mine, ox, oz, false);
            if (f == null) break;
            Layers.buildFlight(L, f);
            wetSteps(L, f);
            mine.add(f);
            d.add(f.key());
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
}
