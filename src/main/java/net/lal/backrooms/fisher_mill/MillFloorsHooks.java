package net.lal.backrooms.fisher_mill;

import java.util.List;

import net.minecraft.core.BlockPos;

/** Test hooks: where things went in the last mill built. */
public final class MillFloorsHooks {
    private MillFloorsHooks() {}

    /** The drop holes, each the lowest corner of its two by two, in the plan's own numbers. */
    public static List<BlockPos> holes() { return MillFloors.lastHoles; }

    /** The breakers of floors 8 to 14, in the world. */
    /** The basement's rooms: name, first and last x, first and last z. */
    public static java.util.Map<String, int[]> basement() {
        java.util.Map<String, int[]> m = new java.util.LinkedHashMap<>();
        for (MillBasement.Room r : MillBasement.ROOMS) m.put(r.id(), new int[]{r.x0(), r.x1(), r.z0(), r.z1()});
        return m;
    }

    public static List<BlockPos> breakers() { return MillFloors.lastBreakers; }
}
