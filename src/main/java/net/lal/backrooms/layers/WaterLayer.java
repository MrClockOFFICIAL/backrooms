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
            mine.add(f);
            d.add(f.key());
        }
    }
}
