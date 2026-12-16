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
    static final float TO_LEVEL0 = 1 / 12f;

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
        Layers.Flight up = Layers.findFlight(P, r, false, Layers.FLOOR_Y, mine, ox, oz, r.nextFloat() < TO_LEVEL0);
        if (up != null) { Layers.buildFlight(L, up); mine.add(up); d.add(up.key()); }
    }

    static void fit(ServerLevel L, Layout P, RandomSource r, boolean[][] reach) {
        Level0Basement.place(L, P, r, reach);
    }
}
