package net.lal.backrooms;

import net.minecraft.world.level.Level;

/**
 * The layers of the Level 0 dimension, top to bottom [ANSWER 20 Dec: everything in one dimension, stacked, no teleports]: Level 0 (and its
 * upper floors, cellars and pits) from the old floor of the world up; then, deeper than the old world went (below y = -64, so no old build can
 * be overwritten), the Abandoned Studio, the Basement and Level 0.11 Water Damage. The bands below are [DEFAULT] heights: the floor of each
 * and the y that divides it from the one above.
 */
public final class Strata {
    public static final int LEVEL0 = 0, STUDIO = 1, BASEMENT = 2, WATER = 3;
    /** The y of each lower layer's floor block [DEFAULT]. */
    public static final int STUDIO_FLOOR = -200, BASEMENT_FLOOR = -400, WATER_FLOOR = -600;
    /** Where a layer starts, going down: a y below this is in the layer [DEFAULT]. */
    public static final int STUDIO_TOP = -140, BASEMENT_TOP = -300, WATER_TOP = -500;
    public static final String[] NAMES = {"Level 0", "The Abandoned Studio", "The Basement", "Level 0.11 Water Damage"};

    private Strata() {}

    /**
     * The falls you are meant to survive (the rotten patch in the Basement, the deep pit in Level 0): a square hole, centre and half-width, whose bottom was
     * built to land on. Falling in one costs nothing. Saved with the world.
     */
    public static final class Chutes extends net.minecraft.world.level.saveddata.SavedData {
        private static final com.mojang.serialization.Codec<Chutes> CODEC = com.mojang.serialization.Codec.STRING.listOf().xmap(Chutes::new, c -> c.entries);
        private static final net.minecraft.world.level.saveddata.SavedDataType<Chutes> TYPE = new net.minecraft.world.level.saveddata.SavedDataType<>(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "strata_chutes"), Chutes::new, CODEC, null);
        final java.util.List<String> entries;
        private java.util.List<int[]> list;

        public Chutes() { this(new java.util.ArrayList<>()); }

        private Chutes(java.util.List<String> e) { entries = new java.util.ArrayList<>(e); }

        public static Chutes get(net.minecraft.server.level.ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

        private java.util.List<int[]> list() {
            if (list == null) {
                list = new java.util.ArrayList<>();
                for (String e : entries) { String[] q = e.split("\\|"); list.add(new int[]{Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2])}); }
            }
            return list;
        }

        public void add(int x, int z, int half) {
            entries.add(x + "|" + z + "|" + half);
            list().add(new int[]{x, z, half});
            setDirty();
        }

        public boolean contains(double px, double pz) {
            for (int[] c : list()) if (Math.abs(px - (c[0] + 0.5)) <= c[2] + 1 && Math.abs(pz - (c[1] + 0.5)) <= c[2] + 1) return true;
            return false;
        }
    }

    /** Every tick: a player falling in a chute is unhurt. */
    public static void tick(net.minecraft.server.MinecraftServer server) {
        net.minecraft.server.level.ServerLevel L = Level0Dimension.level(server);
        if (L == null) return;
        for (net.minecraft.server.level.ServerPlayer p : L.players())
            if (p.fallDistance > 2 && Chutes.get(L).contains(p.getX(), p.getZ())) p.fallDistance = 0;
    }

    public static int floorOf(int layer) {
        return switch (layer) { case STUDIO -> STUDIO_FLOOR; case BASEMENT -> BASEMENT_FLOOR; case WATER -> WATER_FLOOR; default -> 64; };
    }

    /** The layer at height y (only meaningful in the Level 0 dimension). */
    public static int at(double y) {
        return y >= STUDIO_TOP ? LEVEL0 : y >= BASEMENT_TOP ? STUDIO : y >= WATER_TOP ? BASEMENT : WATER;
    }

    public static boolean isLevel0Dim(Level l) {
        return l.dimension() == BackroomsDims.LEVEL0;
    }

    /** The layer a thing standing in {@code l} at height y is in, or -1 if {@code l} is not the Level 0 dimension. */
    public static int of(Level l, double y) {
        return isLevel0Dim(l) ? at(y) : -1;
    }
}
