package net.lal.backrooms.lattice;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The Lattice: a bright white-and-gray void with no ground, filled with beams in black, white and gray. The big ones make a lattice you can walk (a joint every 48 blocks); in and through it hang
 * others of every size, broken and tilted ones, frames in frames, long shafts, panels of slats, stairs ({@link LatticePlan}); pieces of other places are lodged in it ({@link Wreck}); and
 * somewhere there's Oosna's lair ({@link OosnaDen}). There is no way out for an ordinary survival player; creative players and operators can leave.
 * It comes out of the ground a chunk at a time ({@link LatticeGen}). Falling off the bottom lands you back near the top. See docs/plans/lattice-oosna-redo.md.
 */
public final class Lattice {
    public static final net.lal.backrooms.LevelLinks.Link BLOCK = net.lal.backrooms.LevelLinks.way("black_block", "dreamworld", "lattice", "A black block, for somebody who has walked the whole way to it", "1 section in 20,000", false).hidden();

    private Lattice() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lattice"));
    public static final int PERIOD = 48;
    /** The Lattice runs from the void at the bottom of the world to the build limit ([ANSWER 9 Dec: "Tall: -64 to 1024"]). */
    public static final int MIN_Y = -64, MAX_Y = 1024;
    /** Odds, per Dreamworld section (32 x 32), that the black block floats in it ([ANSWER 8 Dec]: 1 in 20000). */
    public static final int CORE_ODDS = 20000;
    private static final Map<UUID, Long> NEXT_WRAP = new HashMap<>();

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    public static void init() {
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, KEY.identifier(), LatticeGen.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(Lattice::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(Lattice::rebuildOnce);
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
            ServerPlayer p = h.getPlayer();
            if (p.level().dimension() != KEY || p.entityTags().contains(TAG) || !Data.get((ServerLevel) p.level()).has(REBUILT)) return;
            server.execute(() -> enter(p));                                      // you went to sleep in the old one: it isn't there any more
        });
        LatticeRoute.init();
        LatticeCore.init();
    }

    public static void clear() {
        NEXT_WRAP.clear();
        LatticeRoute.clear();
    }

    /** Operators and creative players can leave; everyone else is held. */
    public static boolean trapped(net.minecraft.world.entity.player.Player p) {
        if (p.isCreative() || p.isSpectator()) return false;
        MinecraftServer s = p.level().getServer();
        return !(p instanceof ServerPlayer sp) || s == null || !s.getPlayerList().isOp(sp.nameAndId());
    }

    // ------------------------------------------------------------------ what's put in it once it's there

    /** Has the chunks round a place there now, and what belongs in them. */
    public static void ensureAround(ServerLevel L, double x, double z, int r) {
        int cx = Math.floorDiv((int) Math.floor(x), 16), cz = Math.floorDiv((int) Math.floor(z), 16);
        for (int i = cx - r - 1; i <= cx + r + 1; i++) for (int j = cz - r - 1; j <= cz + r + 1; j++) L.getChunk(i, j);
        finish(L, cx, cz, r);
    }

    private static void finish(ServerLevel L, int cx, int cz, int r) {
        int[] o = OosnaDen.origin(L.getSeed());
        int far = (Lair.W + Lair.M) / 16 + 1 + r, dx = Math.floorDiv(o[0], 16), dz = Math.floorDiv(o[2], 16);
        if (cx - dx > -far && cx - dx < far + 1 && cz - dz > -far && cz - dz < far + 1)
            for (int i = cx - r; i <= cx + r; i++) for (int j = cz - r; j <= cz + r; j++) OosnaDen.finish(L, i, j);
        Wreck.Spot w = Wreck.nearest(L.getSeed(), cx * 16 + 8, cz * 16 + 8);
        if (Math.abs(w.x() - cx * 16 - 8) <= r * 16 + 8 && Math.abs(w.z() - cz * 16 - 8) <= r * 16 + 8) Wreck.finish(L, w);
    }

    // ------------------------------------------------------------------ the new Lattice, in an old world

    private static final String TAG = "backrooms_lattice_2", NEW = "remodel", REBUILT = "rebuilt";
    /** Test hook: how many files the once-only rebuild took away. */
    public static int rebuilt;

    /** [ANSWER 28 Dec] An old world's Lattice is cleared once, before anyone's in it, and comes back as the new one, with him in his cage. Nothing else is touched. */
    public static void rebuildOnce(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null) return;
        Data d = Data.get(L);
        Path root = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(KEY, server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT));
        if (d.has(NEW) && !(d.fresh && hasGround(root))) {
            if (d.fresh) d.setDirty();
            return;
        }
        if (L.getChunkSource().getLoadedChunksCount() > 0) {
            BackroomsMod.LOGGER.warn("The Lattice is in use: it will be rebuilt the next time this world is opened");
            return;
        }
        int n = 0;
        for (String sub : new String[]{"region", "entities", "poi"}) {
            Path dir = root.resolve(sub);
            if (!Files.isDirectory(dir)) continue;
            try (var files = Files.list(dir)) {
                for (Path f : files.toList()) {
                    String name = f.getFileName().toString();
                    if (!name.endsWith(".mca") && !name.endsWith(".mcc")) continue;
                    Files.delete(f);
                    n++;
                }
            } catch (java.io.IOException e) {
                BackroomsMod.LOGGER.warn("Couldn't clear the old Lattice: {}", dir, e);
                return;
            }
        }
        net.lal.backrooms.Landmarks.forget(server, KEY.identifier().toString());
        d.entries.clear();
        d.entries.add(NEW);
        d.entries.add(REBUILT);
        d.setDirty();
        rebuilt = n;
        BackroomsMod.LOGGER.info("The Lattice was rebuilt ({} old files cleared)", n);
    }

    private static boolean hasGround(Path root) {
        try (var files = Files.list(root.resolve("region"))) {
            return files.anyMatch(f -> f.getFileName().toString().endsWith(".mca"));
        } catch (java.io.IOException e) {
            return false;
        }
    }

    /** Test hook: makes this world look like one from before. */
    public static void pretendOld(ServerLevel L) {
        Data d = Data.get(L);
        d.entries.clear();
        d.entries.add("old");
        d.setDirty();
    }

    /** Saved with the Lattice: whether it's the new one, and which parts of the lair and which wrecks have had their things put in. */
    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> List.copyOf(d.entries));
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lattice"), Data::new, CODEC, null);
        private final Set<String> entries;
        /** Made just now, not read from the save. */
        private boolean fresh;

        public Data() {
            this(List.of(NEW));
            fresh = true;
        }

        private Data(List<String> e) { entries = new java.util.LinkedHashSet<>(e); }

        public static Data get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

        public boolean has(String k) { return entries.contains(k); }

        void add(String k) {
            entries.add(k);
            setDirty();
        }
    }

    // ------------------------------------------------------------------ in and out

    /** Puts a player on a beam in the Lattice (building round it first). */
    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        double x = 24.5, z = 6.5, y = PERIOD * 2 + 12;
        ensureAround(L, x, z, 2);
        BackroomsDims.noteEntry(p);
        BackroomsDims.send(p, L, x, y, z, 0);    // [links: the caller says]
        p.addTag(TAG);
        LatticeRoute.entered(p);
        return true;
    }

    private static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        long now = L.getGameTime();
        for (ServerPlayer p : new java.util.ArrayList<>(L.players())) {
            if (p.getY() < MIN_Y + 2 && now >= NEXT_WRAP.getOrDefault(p.getUUID(), 0L)) {     // off the bottom: back in at the top
                NEXT_WRAP.put(p.getUUID(), now + 20);
                p.teleportTo(L, p.getX(), MAX_Y - 4, p.getZ(), java.util.Set.of(), p.getYRot(), p.getXRot(), true);    // [links: stays in the level]
                p.fallDistance = 0;
            }
            if (now % 10 == 0) finish(L, Math.floorDiv((int) Math.floor(p.getX()), 16), Math.floorDiv((int) Math.floor(p.getZ()), 16), 8);
        }
    }
}
