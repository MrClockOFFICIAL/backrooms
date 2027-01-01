package net.lal.backrooms;

import net.minecraft.world.level.Level;

/**
 * The layers of the Level 0 dimension, top to bottom [ANSWER 20 Dec: everything in one dimension, stacked, no teleports]: Level 0 (and its
 * upper floors, cellars and pits) from the old floor of the world up; then, deeper than the old world went (below y = -64, so no old build can
 * be overwritten), the Abandoned Studio, the Basement and Level 0.11 Water Damage. The bands below are [DEFAULT] heights: the floor of each
 * and the y that divides it from the one above.
 */
public final class Strata {
    public static final int LEVEL0 = 0, STUDIO = 1, BASEMENT = 2, WATER = 3, OFFICES = 4;
    /** The y of each lower layer's floor block [DEFAULT]. */
    public static final int STUDIO_FLOOR = -200, BASEMENT_FLOOR = -400, WATER_FLOOR = -600;
    /** Where a layer starts, going down: a y below this is in the layer [DEFAULT]. */
    public static final int STUDIO_TOP = -140, BASEMENT_TOP = -300, WATER_TOP = -500;
    /** The highest y there was before the roof was raised for the Office Floors [ANSWER 23 Dec]: nothing of Level 0's was ever built over it, and nothing is now. */
    public static final int OLD_ROOF = 319;
    /** The Office Floors: the first floor's y, how far one is over the next [DEFAULT], how many [ANSWER 23 Dec: 6], and where their band starts. */
    public static final int OFFICE_FLOOR = 336, OFFICE_PITCH = 7, OFFICE_COUNT = 6, OFFICES_FROM = OLD_ROOF + 1;
    public static final String[] NAMES = {"Level 0", "The Abandoned Studio", "The Basement", "Level 0.11 Water Damage", "The Office Floors"};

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

        /** All of them: {x, z, half}. */
        public java.util.List<int[]> all() { return list(); }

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

    /** Falling down a chute never hurts, however far the game thinks it was: several movements in one tick can add up to more than {@link #tick} has had the chance to take off. */
    public static void init() {
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) ->
                !(source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) && e instanceof net.minecraft.server.level.ServerPlayer p && p.level() == Level0Dimension.level(p.level().getServer())
                        && (Chutes.get(p.level()).contains(p.getX(), p.getZ()) || net.lal.backrooms.offices.Offices.underHole(p.level(), p.blockPosition(), p.fallDistance))));
    }

    /** Every tick: a player falling in a chute is unhurt. */
    public static void tick(net.minecraft.server.MinecraftServer server) {
        net.minecraft.server.level.ServerLevel L = Level0Dimension.level(server);
        if (L == null) return;
        for (net.minecraft.server.level.ServerPlayer p : L.players())
            if (p.fallDistance > 2 && Chutes.get(L).contains(p.getX(), p.getZ())) p.fallDistance = 0;
    }

    public static int floorOf(int layer) {
        return switch (layer) { case STUDIO -> STUDIO_FLOOR; case BASEMENT -> BASEMENT_FLOOR; case WATER -> WATER_FLOOR; case OFFICES -> OFFICE_FLOOR; default -> 64; };
    }

    /** The layer at height y (only meaningful in the Level 0 dimension). */
    public static int at(double y) {
        return y >= OFFICES_FROM ? OFFICES : y >= STUDIO_TOP ? LEVEL0 : y >= BASEMENT_TOP ? STUDIO : y >= WATER_TOP ? BASEMENT : WATER;
    }

    /** The highest y Level 0's builders may use: as it always was, under the Office Floors. */
    public static int roof(Level l) {
        return isLevel0Dim(l) ? Math.min(OLD_ROOF, l.getMaxY()) : l.getMaxY();
    }

    public static boolean isLevel0Dim(Level l) {
        return l.dimension() == BackroomsDims.LEVEL0;
    }

    /** The layer a thing standing in {@code l} at height y is in, or -1 if {@code l} is not the Level 0 dimension. */
    public static int of(Level l, double y) {
        return isLevel0Dim(l) ? at(y) : -1;
    }

    /** What to call one of them, for people. */
    public static String title(int stratum) {
        return stratum == OFFICES ? "the Office Floors" : stratum == STUDIO ? "the Abandoned Studio" : stratum == BASEMENT ? "the Basement" : stratum == WATER ? "Water Damage" : "Level 0";
    }
}
