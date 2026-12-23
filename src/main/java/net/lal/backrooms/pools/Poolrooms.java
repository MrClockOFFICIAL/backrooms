package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The poolrooms dimension: the real poolrooms, of which the pools under Level 0 are only the top. Endless: one great main floor (the deck), with partial floors over and under
 * it here and there, built around you a cell at a time ({@link PoolBuilder}, {@link DeckLayout}, {@link DeckFloors}). The way in is the deep drain at the bottom of the old
 * pools under Level 0 (or {@code /backrooms go deep_pools}); the way out, a ladder up to a manhole, one in every 8 x 8 regions. Between the floors: stairs, ladders,
 * waterfalls, slides and deep basins. Ground built before the redesign keeps its old five levels.
 */
public final class Poolrooms {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "poolrooms"));
    public static final AttachmentType<String> CAME_FROM = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "poolrooms_came_from"), b -> b.persistent(Codec.STRING));
    /** Cells are built this many cells out from anyone, on their level and the levels next to it. */
    public static final int BUILD_RADIUS = 1;
    public static volatile boolean pauseBuilding;

    private static PoolBuilder building;
    private static final Map<UUID, Long> MOVED = new HashMap<>();

    private Poolrooms() {}

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(PoolPayload.TYPE, PoolPayload.CODEC);
        PoolBlocks.init();
        PoolStyle.init();
        PoolProps.init();
        PoolItems.init();
        PoolSounds.init();
    }

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    public static PoolBuilder builder(ServerLevel L) {
        if (building == null || building.level() != L) building = new PoolBuilder(L, L.getSeed() ^ 0x37L);
        return building;
    }

    /**
     * Whether this cell (all its heights) is on the new main floor: yes if it was started that way; no if anything of it was built the old way (old worlds keep what
     * they have); otherwise decided now, by the config ({@code layout}), and kept.
     */
    /** Which kind of zone a region of the main floor is (0 pool hall, 1 flooded hall, 2 court); for tests. */
    public static int zoneOf(ServerLevel L, int rx, int rz) {
        return DeckLayout.zone(builder(L), rx, rz);
    }

    public static boolean isDeck(ServerLevel L, int i, int j) {
        Data d = Data.get(L);
        if (d.isDeck(i, j)) return true;
        if (d.isOld(i, j) || !PoolConfig.newLayout()) return false;
        if (PoolConfig.mazeLayout())                                                        // (before it counts as built)
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) builder(L).note(Math.floorDiv(i, 2) + x, Math.floorDiv(j, 2) + z);
        d.addDeck(i, j, PoolConfig.mazeLayout());
        builder(L).forgetVersion(i, j);
        return true;
    }

    /** Builds a cell of a level now, if it isn't yet (a cell of the new main floor is one piece: its level is ignored). */
    public static void ensure(ServerLevel L, int i, int j, int lv) {
        Data d = Data.get(L);
        if (isDeck(L, i, j)) lv = PoolBuilder.MAIN;
        if (d.has(i, j, lv)) return;
        builder(L).build(i, j, lv);
        d.add(i, j, lv);
    }

    /** Test hook: every cell within this many cells of (x, z), on these levels, now. */
    public static PoolBuilder buildAround(ServerLevel L, int x, int z, int radius, int... levels) {
        int ci = PoolBuilder.cellOf(x), cj = PoolBuilder.cellOf(z);
        for (int lv : levels)
            for (int i = ci - radius; i <= ci + radius; i++)
                for (int j = cj - radius; j <= cj + radius; j++) ensure(L, i, j, lv);
        return builder(L);
    }

    private static int[] next(ServerLevel L, Data d) {
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (ServerPlayer p : L.players()) {
            int pl = PoolBuilder.levelOf(p.getY()), ci = PoolBuilder.cellOf(p.getX()), cj = PoolBuilder.cellOf(p.getZ());
            for (int i = ci - BUILD_RADIUS; i <= ci + BUILD_RADIUS; i++)
                for (int j = cj - BUILD_RADIUS; j <= cj + BUILD_RADIUS; j++) {
                    double dx = (i + 0.5) * PoolBuilder.CELL - p.getX(), dz = (j + 0.5) * PoolBuilder.CELL - p.getZ();
                    if (isDeck(L, i, j)) {                                       // the new main floor: one piece a cell
                        if (d.has(i, j, PoolBuilder.MAIN)) continue;
                        double cost = dx * dx + dz * dz;
                        if (cost < bd) { bd = cost; best = new int[]{i, j, PoolBuilder.MAIN}; }
                        continue;
                    }
                    for (int lv = Math.max(0, pl - 1); lv <= Math.min(PoolBuilder.LEVELS - 1, pl + 1); lv++) {
                        if (d.has(i, j, lv)) continue;
                        double cost = dx * dx + dz * dz + Math.abs(lv - pl) * 6000;
                        if (cost < bd) { bd = cost; best = new int[]{i, j, lv}; }
                    }
                }
        }
        return best;
    }

    // ------------------------------------------------------------------ getting in, about, and out

    /** Somewhere to stand on a level near (x, z): dry floor if there is any; in the water if wet is wanted and there's a pool. */
    public static BlockPos spot(ServerLevel L, int lv, int x, int z, boolean wet) {
        PoolBuilder b = builder(L);
        BlockPos dry = null;
        for (int r = 0; r <= 72; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    PoolBuilder.Col c = b.column(isDeck(L, PoolBuilder.cellOf(x + dx), PoolBuilder.cellOf(z + dz)) ? PoolBuilder.MAIN : lv, x + dx, z + dz);
                    if (c.kind != PoolBuilder.Col.OPEN || c.ceil - c.floor < 4) continue;
                    if (wet && c.water != Integer.MIN_VALUE && c.water - c.floor >= 2) return new BlockPos(x + dx, c.water, z + dz);
                    if ((c.water == Integer.MIN_VALUE || c.water - c.floor <= 1) && dry == null) {
                        dry = new BlockPos(x + dx, c.floor + 1, z + dz);
                        if (!wet) return dry;
                    }
                }
        return dry != null ? dry : new BlockPos(x, PoolBuilder.WALK[lv], z);
    }

    /** Where you come in: the bright pool halls on the top level. */
    public static BlockPos arrival(ServerLevel L) {
        return spot(L, 0, 20, 20, isDeck(L, PoolBuilder.cellOf(20), PoolBuilder.cellOf(20)));      // on the new main floor you come up in a pool (the way in is the doorway at the bottom of an old one)
    }

    /** From the deep drain at the bottom of the old pools under Level 0. */
    public static void enterFromDrain(ServerLevel from, ServerPlayer p, BlockPos drain) {
        if (!cooled(p)) return;
        p.setAttached(CAME_FROM, from.dimension().identifier() + "|" + drain.getX() + "|" + (drain.getY() + 3) + "|" + drain.getZ());
        enter(p);
    }

    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) {
            p.sendOverlayMessage(Component.literal("The drain gurgles. Nothing else."));
            return false;
        }
        for (int i = -1; i <= 0; i++)
            for (int j = -1; j <= 0; j++) ensure(L, i, j, 0);
        BlockPos at = arrival(L);
        L.playSound(null, at, PoolSounds.DRAIN, SoundSource.BLOCKS, 1.2f, 0.8f);
        BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -45);
        p.sendOverlayMessage(Component.literal("The water pulls you down, and down, and lets you go somewhere bright. White tile, still water, the hum. The poolrooms, the real ones."));
        return true;
    }

    /** A drain or a slide: down to the level below, into its water if it has any near. */
    public static void down(ServerLevel L, ServerPlayer p, BlockPos from, String how) {
        if (L.dimension() != KEY || !cooled(p)) return;
        if (isDeck(L, PoolBuilder.cellOf(from.getX()), PoolBuilder.cellOf(from.getZ()))) {      // (the new main floor has no levels under it, and its own ways down)
            p.sendOverlayMessage(Component.literal("It doesn't go any further down."));
            return;
        }
        int lv = PoolBuilder.levelOf(from.getY() + 1);
        if (lv + 1 >= PoolBuilder.LEVELS) {
            p.sendOverlayMessage(Component.literal("It doesn't go any further down."));
            return;
        }
        int i = PoolBuilder.cellOf(from.getX()), j = PoolBuilder.cellOf(from.getZ());
        for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) ensure(L, i + di, j + dj, lv + 1);
        BlockPos at = spot(L, lv + 1, from.getX(), from.getZ(), true);
        L.playSound(null, from, how.equals("slide") ? PoolSounds.SLIDE : PoolSounds.DRAIN, SoundSource.BLOCKS, 1.4f, 1.0f);
        p.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0, false);
        L.playSound(null, at, net.minecraft.sounds.SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.0f, 1.0f);
        p.sendOverlayMessage(Component.literal((how.equals("slide") ? "Down the slide, round and round in the dark, and out with a splash into "
                : "The drain sucks you down a long pipe, and spits you out into ") + PoolBuilder.AREA_TITLES[builder(L).area(lv + 1, at.getX(), at.getZ())] + "."));
    }

    /** Where in the poolrooms a player is, in words ({@code /backrooms where}). */
    public static String areaOf(ServerLevel L, ServerPlayer p) {
        PoolBuilder b = builder(L);
        if (!isDeck(L, PoolBuilder.cellOf(p.getX()), PoolBuilder.cellOf(p.getZ())))
            return PoolBuilder.AREA_TITLES[b.area(PoolBuilder.levelOf(p.getY()), p.getBlockX(), p.getBlockZ())];
        int under = b.under(p.getBlockX(), p.getY(), p.getBlockZ());
        String own = under == 0 ? b.placeName(p.getBlockX(), p.getBlockZ()) : null;
        if (own != null) return own;
        return under < 0 ? "a deep basin" : under > 0 ? DeckFloors.LOWER_TITLES[under]
                : DeckLayout.title(DeckLayout.zone(b, Math.floorDiv(p.getBlockX(), PoolBuilder.REGION), Math.floorDiv(p.getBlockZ(), PoolBuilder.REGION)));
    }

    private static boolean cooled(ServerPlayer p) {
        long now = p.level().getGameTime();
        Long last = MOVED.get(p.getUUID());
        if (last != null && now - last < 40 && now >= last) return false;
        MOVED.put(p.getUUID(), now);
        return true;
    }

    /** Up the ladder and out through the manhole: back where you came in, or somewhere in Level 0. */
    public static void leave(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        String s = p.getAttached(CAME_FROM);
        ServerLevel to = null;
        BlockPos at = null;
        if (s != null) {
            String[] q = s.split("\\|");
            to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(q[0])));
            at = new BlockPos(Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3]));
        }
        if (to == null) {
            to = Level0Dimension.level(server);
            if (to == null) to = server.overworld();
            at = to.dimension() == BackroomsDims.LEVEL0 ? Level0Dimension.randomSpot(to, p.getRandom(), 25) : to.getRespawnData().pos();
        }
        p.removeAttached(CAME_FROM);
        BackroomsDims.send(p, to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot());
        p.sendOverlayMessage(Component.literal("You shove the manhole cover aside and climb out, dripping."));
    }

    // ------------------------------------------------------------------ every tick

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        long now = server.getTickCount();
        if (L != null && !L.players().isEmpty()) {
            Data d = Data.get(L);
            PoolBuilder b = builder(L);
            if (!pauseBuilding) {
                if (!b.busy()) {
                    int[] c = next(L, d);
                    if (c != null && net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.cell(c[0], c[1], PoolBuilder.CELL))) b.start(c[0], c[1], c[2]);
                }
                if (b.busy()) {
                    int[] c = b.current();
                    if (b.run(12_000_000L)) d.add(c[0], c[1], c[2]);
                }
            }
            if (now % 20 == 0)
                for (ServerPlayer p : L.players()) {
                    boolean deck = isDeck(L, PoolBuilder.cellOf(p.getX()), PoolBuilder.cellOf(p.getZ()));
                    int lv = deck ? PoolBuilder.MAIN : PoolBuilder.levelOf(p.getY());
                    int under = deck ? b.under(p.getBlockX(), p.getY(), p.getBlockZ()) : 0;
                    ServerPlayNetworking.send(p, new PoolPayload(under != 0 ? DeckFloors.area(under) : deck && b.ambience(p.getBlockX(), p.getBlockY(), p.getBlockZ()) >= 0 ? b.ambience(p.getBlockX(), p.getBlockY(), p.getBlockZ()) : b.area(lv, p.getBlockX(), p.getBlockZ()), deck ? 0 : lv,
                            deck && DeckFloors.inBasin(b, p.getBlockX(), p.getY(), p.getBlockZ()) ? 4 : under >= DeckFloors.UNDERCROFT ? 3 : under > 0 ? 2
                                    : deck && b.tint(p.getBlockX(), p.getBlockY(), p.getBlockZ()) != 0 ? b.tint(p.getBlockX(), p.getBlockY(), p.getBlockZ()) : deck && zoneOf(L, Math.floorDiv(p.getBlockX(), 128), Math.floorDiv(p.getBlockZ(), 128)) == DeckLayout.MINT ? 1 : 0));
                }
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            PoolItems.tickFloat(p);
            if (now % 20 == 0) PoolItems.second(p);
        }
    }

    public static boolean firstAidUsed(ServerLevel L, BlockPos p) {
        return L.dimension() == KEY ? Data.get(L).entries.contains("aid|" + p.asLong()) : USED_ELSEWHERE.contains(p.asLong());
    }

    private static final Set<Long> USED_ELSEWHERE = new HashSet<>();

    public static void useFirstAid(ServerLevel L, BlockPos p) {
        if (L.dimension() != KEY) {
            USED_ELSEWHERE.add(p.asLong());
            return;
        }
        Data d = Data.get(L);
        d.entries.add("aid|" + p.asLong());
        d.setDirty();
    }

    /** Whether something that gives what it holds only once (a bag, a shelf, a logbook) has been gone through. */
    static boolean used(ServerLevel L, BlockPos p) {
        return firstAidUsed(L, p);
    }

    static void use(ServerLevel L, BlockPos p) {
        useFirstAid(L, p);
    }

    /** For tests. */
    public static void forgetUsed(ServerLevel L, BlockPos p) {
        USED_ELSEWHERE.remove(p.asLong());
    }

    public static void clear() {
        building = null;
        MOVED.clear();
    }

    // ------------------------------------------------------------------ what's built

    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "poolrooms_dim"), Data::new, CODEC, null);
        final List<String> entries;
        private Set<String> units;

        public Data() {
            this(new ArrayList<>());
        }

        private Data(List<String> e) {
            entries = new ArrayList<>(e);
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }

        private Set<String> units() {
            if (units == null) {
                units = new HashSet<>();
                for (String e : entries) if (e.startsWith("u|")) units.add(e);
            }
            return units;
        }

        private Set<String> decks;

        private Set<String> decks() {
            if (decks == null) {
                decks = new HashSet<>();
                for (String e : entries) if (e.startsWith("v2|") || e.startsWith("v3|")) decks.add(e);
            }
            return decks;
        }

        /** Whether this cell column was started on the new main floor. */
        public boolean isDeck(int i, int j) {
            return decks().contains("v2|" + i + "|" + j) || decks().contains("v3|" + i + "|" + j);
        }

        /** How a cell was built, or would be now: 1 the old five levels, 2 the open main floor, 3 the maze. */
        int version(int i, int j) {
            if (decks().contains("v3|" + i + "|" + j)) return 3;
            if (decks().contains("v2|" + i + "|" + j)) return 2;
            return isOld(i, j) || !PoolConfig.newLayout() ? 1 : PoolConfig.mazeLayout() ? 3 : 2;
        }

        private Map<String, String> notes;

        private Map<String, String> notes() {
            if (notes == null) {
                notes = new HashMap<>();
                for (String e : entries) if (e.startsWith("m|") || e.startsWith("o|")) note(e);
            }
            return notes;
        }

        private void note(String e) {
            int k = e.lastIndexOf('|') + 1;
            notes.put(e.substring(0, k), e.substring(k));
        }

        /** What was written down under a key ("m|x|z|": a region of the maze; "o|x|z|": whether it is an open one), or null. */
        String find(String key) {
            return notes().get(key);
        }

        void write(String e) {
            notes();
            note(e);
            entries.add(e);
            setDirty();
        }

        boolean isMaze(int i, int j) {
            return decks().contains("v3|" + i + "|" + j);
        }

        void addDeck(int i, int j, boolean maze) {
            String v = maze ? "v3|" : "v2|";
            if (decks().add(v + i + "|" + j)) {
                entries.add(v + i + "|" + j);
                setDirty();
            }
        }

        /** Whether any of the old five levels of this cell column was built. */
        public boolean isOld(int i, int j) {
            for (int lv = 0; lv < PoolBuilder.LEVELS; lv++) if (has(i, j, lv)) return true;
            return false;
        }

        public boolean has(int i, int j, int lv) {
            return units().contains("u|" + i + "|" + j + "|" + lv);
        }

        void add(int i, int j, int lv) {
            String k = "u|" + i + "|" + j + "|" + lv;
            if (units().add(k)) {
                entries.add(k);
                setDirty();
            }
        }

        public int count() {
            return units().size();
        }
    }
}
