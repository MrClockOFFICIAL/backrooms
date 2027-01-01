package net.lal.backrooms.dreamworld;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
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
 * The Dreamworld: nineteen bright, silent, empty places, no creatures at all. Seven of them are one open world ({@link DreamLayout}); slits lead
 * to the rest. The ground comes from {@link DreamGen}. Falling out of one in the sky drops you into another area. The great crater in the
 * Village Hills leads back to Motion.
 */
public final class Dreamworld {
    public static final net.lal.backrooms.LevelLinks.Link CRATER = net.lal.backrooms.LevelLinks.way("crater", "motion", "dreamworld", "The great crater", "one in each", true);

    private Dreamworld() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dreamworld"));
    /** Test hook: no rolling for the black block. */
    public static volatile boolean pauseBuilding;
    /** One section of ground, for that roll. */
    static final int CELL = 32;

    public static void init() {
        DreamRide.init();
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dreamworld"), DreamGen.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(Dreamworld::rebuildOnce);
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
            ServerPlayer p = h.getPlayer();
            if (p.level().dimension() != KEY || p.entityTags().contains(TAG) || !Data.get((ServerLevel) p.level()).cells.contains(REBUILT)) return;
            server.execute(() -> sendToArea(p, DreamLayout.HILLS));                 // you went to sleep in the old one: it isn't there any more
        });
    }

    private static final String TAG = "backrooms_dream_2", NEW = "remodel", REBUILT = "rebuilt";
    /** Test hook: how many files the once-only rebuild took away. */
    public static int rebuilt;

    /** [ANSWER 27 Dec] An old world's Dreamworld is cleared once, before anyone's in it, and comes back as the new one. Nothing else is touched. */
    public static void rebuildOnce(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null) return;
        Data d = Data.get(L);
        java.nio.file.Path root = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(KEY, server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT));
        // (a save with Dreamworld ground but no record of it is an old one too; from now on every world has the record)
        if (d.cells.contains(NEW) && !(d.fresh && hasGround(root))) {
            if (d.fresh) d.setDirty();
            return;
        }
        if (L.getChunkSource().getLoadedChunksCount() > 0) {
            BackroomsMod.LOGGER.warn("The Dreamworld is in use: it will be rebuilt the next time this world is opened");
            return;
        }
        int n = 0;
        for (String sub : new String[]{"region", "entities", "poi"}) {
            java.nio.file.Path dir = root.resolve(sub);
            if (!java.nio.file.Files.isDirectory(dir)) continue;
            try (var files = java.nio.file.Files.list(dir)) {
                for (java.nio.file.Path f : files.toList()) {
                    String name = f.getFileName().toString();
                    if (!name.endsWith(".mca") && !name.endsWith(".mcc")) continue;
                    java.nio.file.Files.delete(f);
                    n++;
                }
            } catch (java.io.IOException e) {
                BackroomsMod.LOGGER.warn("Couldn't clear the old Dreamworld: {}", dir, e);
                return;
            }
        }
        net.lal.backrooms.Landmarks.forget(server, KEY.identifier().toString());
        d.cells.clear();
        d.cells.add(NEW);
        d.cells.add(REBUILT);
        d.setDirty();
        rebuilt = n;
        BackroomsMod.LOGGER.info("The Dreamworld was rebuilt ({} old files cleared)", n);
    }

    private static boolean hasGround(java.nio.file.Path root) {
        try (var files = java.nio.file.Files.list(root.resolve("region"))) {
            return files.anyMatch(f -> f.getFileName().toString().endsWith(".mca"));
        } catch (java.io.IOException e) {
            return false;
        }
    }

    /** Test hook: makes this world look like one from before the remodel. */
    public static void pretendOld(ServerLevel L) {
        Data d = Data.get(L);
        d.cells.clear();
        d.add(0, 0);
        d.setDirty();
    }

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    /** Which sections of ground have had their roll ("ci,cj"), and whether this world has the new Dreamworld. */
    public static class Data extends SavedData {
        static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> new ArrayList<>(d.cells));
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dreamworld"), Data::new, CODEC, null);
        final java.util.Set<String> cells;
        /** Made just now, not read from the save. */
        boolean fresh;

        public Data() {
            this(List.of(NEW));
            fresh = true;
        }

        Data(List<String> l) {
            cells = new java.util.HashSet<>(l);
        }

        public boolean has(int ci, int cj) {
            return cells.contains(ci + "," + cj);
        }

        public void add(int ci, int cj) {
            if (cells.add(ci + "," + cj)) setDirty();
        }

        public int count() {
            return cells.size();
        }

        public void clearAll() {
            cells.removeIf(c -> c.contains(","));
            setDirty();
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }
    }

    private static final Map<UUID, Long> LINK_COOLDOWN = new HashMap<>();
    /** Test hook: how many slit and fall hops have happened. */
    public static int hops;

    /** Has every chunk within {@code r} sections of the block (x, z) there now. */
    public static void ensureAround(ServerLevel L, double x, double z, int r) {
        int ci = Math.floorDiv((int) Math.floor(x), 16), cj = Math.floorDiv((int) Math.floor(z), 16);
        for (int i = ci - r; i <= ci + r; i++) for (int j = cj - r; j <= cj + r; j++) L.getChunk(i, j);
    }

    // ------------------------------------------------------------------ getting around

    /** Puts a player down at the arrival of an area (building round it first). */
    public static boolean sendToArea(ServerPlayer p, int area) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        DreamLayout.Arrival a = DreamLayout.arrival(area);
        ensureAround(L, a.x(), a.z(), 1);
        p.addTag(TAG);
        BackroomsDims.noteEntry(p);
        p.stopRiding();
        BackroomsDims.send(p, L, a.x(), a.y(), a.z(), a.yaw());
        LINK_COOLDOWN.put(p.getUUID(), L.getGameTime() + 40);
        return true;
    }

    /** A wisp of mist coming up out of the crater's shaft. */
    private static void wisp(ServerLevel L, ServerPlayer p) {
        DreamConfig c = DreamConfig.get();
        DreamLayout.Region g = DreamLayout.region(p.getBlockX(), p.getBlockZ());
        double x = g.cx() + c.craterX, z = g.cz() + c.craterZ;
        double a = L.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(L.getRandom().nextDouble()) * 26;
        L.sendParticles(p, net.minecraft.core.particles.ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, x + Math.cos(a) * r, 28 + L.getRandom().nextInt(30), z + Math.sin(a) * r, 0, 0, 0.04, 0, 1);
    }

    /** Puts a player down on the rim of the great crater (the way back to Motion). */
    public static boolean sendToHole(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        DreamConfig c = DreamConfig.get();
        int x = c.craterX - c.craterRadius * 3 / 4, z = c.craterZ;
        ensureAround(L, x, z, 1);
        p.addTag(TAG);
        BackroomsDims.noteEntry(p);
        BackroomsDims.send(p, L, x + 0.5, DreamLayout.ground(x, z) + 1, z + 0.5, -90);
        LINK_COOLDOWN.put(p.getUUID(), L.getGameTime() + 40);
        return true;
    }

    /** Grows a dream tree on the ground block at (x, groundY, z) (tests, commands). */
    public static void growTree(ServerLevel L, int x, int groundY, int z, long seed) {
        DreamCanvas c = new DreamCanvas(L);
        DreamTree.draw(c, x, groundY, z, seed);
    }

    /** The way in, for now: the Village Hills. */
    public static boolean enter(ServerPlayer p) {
        return sendToArea(p, DreamLayout.HILLS);
    }

    /** Back to Motion, through the hole. */
    static void toMotion(ServerPlayer p) {
        net.lal.backrooms.LevelLinks.by(p, CRATER);
        if (!net.lal.backrooms.level94.Level94.enter(p)) sendToArea(p, DreamLayout.HILLS);
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        long now = L.getGameTime();
        for (ServerPlayer p : new ArrayList<>(L.players())) {
            if (p.isSpectator()) continue;
            int area = DreamLayout.areaOf(p.getX(), p.getZ());
            if (now >= LINK_COOLDOWN.getOrDefault(p.getUUID(), 0L)) {
                DreamLayout.Slit s = DreamLayout.slitAt(p.getX(), p.getY(), p.getZ());
                if (s != null) {
                    sendToArea(p, s.to());
                    hops++;
                    continue;
                }
                int door = area == DreamLayout.BEACH ? DreamWilds.through(p.getX(), p.getY(), p.getZ()) : -1;
                if (door >= 0) {
                    sendToArea(p, door);
                    hops++;
                    continue;
                }
                if (DreamLayout.falls(area) && p.getY() < DreamLayout.SKY_FALL_Y && !p.isPassenger()) {
                    int to = DreamLayout.somewhere(L.getRandom().nextDouble(), L.getRandom().nextDouble(), area);
                    p.fallDistance = 0;
                    sendToArea(p, to);
                    hops++;
                    continue;
                }
                if (area == DreamLayout.HILLS && DreamLayout.inCrater(p.getBlockX(), p.getBlockZ()) && L.getRandom().nextInt(5) == 0) wisp(L, p);
                if (area == DreamLayout.HILLS && DreamLayout.inCrater(p.getBlockX(), p.getBlockZ()) && p.getY() < DreamConfig.get().craterTriggerY) {
                    p.fallDistance = 0;
                    toMotion(p);
                    continue;
                }
                if (p.getY() < (DreamLayout.pocket(p.getX()) ? DreamLayout.SKY_FALL_Y - 12 : DreamLayout.VOID_Y)) {
                    p.fallDistance = 0;
                    sendToArea(p, area);
                    continue;
                }
            }
        }
        DreamRide.keep(L, now);
        if (!pauseBuilding) {
            Data d = Data.get(L);
            int[] next = nextCell(L, d);
            if (next != null) {
                d.add(next[0], next[1]);
                net.lal.backrooms.lattice.LatticeCore.rollFor(L, next[0], next[1], CELL);
            }
        }
    }

    /** The nearest section near somebody that's there and hasn't had its roll. */
    private static int[] nextCell(ServerLevel L, Data d) {
        int[] best = null;
        double bd = Double.MAX_VALUE;
        int R = 4;
        for (ServerPlayer p : L.players()) {
            int ci = Math.floorDiv(p.getBlockX(), CELL), cj = Math.floorDiv(p.getBlockZ(), CELL);
            for (int i = ci - R; i <= ci + R; i++)
                for (int j = cj - R; j <= cj + R; j++) {
                    if (d.has(i, j) || !L.hasChunk(i * 2, j * 2) || !L.hasChunk(i * 2 + 1, j * 2 + 1)) continue;
                    double dx = (i + 0.5) * CELL - p.getX(), dz = (j + 0.5) * CELL - p.getZ();
                    double dist = dx * dx + dz * dz;
                    if (dist < bd) { bd = dist; best = new int[]{i, j}; }
                }
        }
        return best;
    }

    public static void clear() {
        LINK_COOLDOWN.clear();
        DreamRide.clear();
    }
}
