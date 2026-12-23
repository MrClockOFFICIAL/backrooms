package net.lal.backrooms.dreamworld;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The Dreamworld: eight bright, silent, empty places a long way apart, no creatures at all. Built a cell at a time round whoever's
 * there ({@link DreamBuilder}). Between areas: slits, one-block gaps in walls that chain from one to the next. Falling off the Sky
 * Platform drops you into another area. The terraced hole in the Village Hills leads back to Motion. For now it is entered by
 * op command ({@code /backrooms go dreamworld}); the hole in the rebuilt Motion will join it later.
 */
public final class Dreamworld {
    private Dreamworld() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dreamworld"));
    public static volatile boolean pauseBuilding;

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    /** Which cells are built: "ci,cj". */
    public static class Data extends SavedData {
        static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> new ArrayList<>(d.cells));
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dreamworld"), Data::new, CODEC, null);
        final java.util.Set<String> cells;

        public Data() {
            this(List.of());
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
            cells.clear();
            setDirty();
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }
    }

    private static DreamBuilder builder;
    private static ServerLevel builderLevel;
    private static final Map<UUID, Long> LINK_COOLDOWN = new HashMap<>();
    private static final Map<UUID, Long> NEXT_CHIME = new HashMap<>();
    /** Test hook: how many slit and fall hops have happened. */
    public static int hops;

    static DreamBuilder builder(ServerLevel L) {
        if (builder == null || builderLevel != L) {
            builder = new DreamBuilder(L);
            builderLevel = L;
        }
        return builder;
    }

    /** Builds a cell now (if it isn't built already). */
    public static void ensure(ServerLevel L, int ci, int cj) {
        Data d = Data.get(L);
        if (d.has(ci, cj)) return;
        builder(L).build(ci, cj);
        d.add(ci, cj);
        net.lal.backrooms.lattice.LatticeCore.rollFor(L, ci, cj, DreamCanvas.CELL);
    }

    /** Builds every cell within {@code r} cells of the block (x, z), now. */
    public static void ensureAround(ServerLevel L, double x, double z, int r) {
        int ci = Math.floorDiv((int) Math.floor(x), DreamCanvas.CELL), cj = Math.floorDiv((int) Math.floor(z), DreamCanvas.CELL);
        for (int i = ci - r; i <= ci + r; i++) for (int j = cj - r; j <= cj + r; j++) ensure(L, i, j);
    }

    // ------------------------------------------------------------------ getting around

    /** Puts a player down at the arrival of an area (building round it first). */
    public static boolean sendToArea(ServerPlayer p, int area) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        DreamLayout.Arrival a = DreamLayout.arrival(area);
        ensureAround(L, a.x(), a.z(), 2);
        BackroomsDims.noteEntry(p);
        BackroomsDims.send(p, L, a.x(), a.y(), a.z(), a.yaw());
        LINK_COOLDOWN.put(p.getUUID(), L.getGameTime() + 40);
        return true;
    }

    /** Puts a player down on the rim of the terraced hole (the way back to Motion). */
    public static boolean sendToHole(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        DreamConfig c = DreamConfig.get();
        int x = c.pitX + c.pitRadius + 2, z = c.pitZ;
        ensureAround(L, x, z, 2);
        BackroomsDims.noteEntry(p);
        BackroomsDims.send(p, L, x + 0.5, DreamLayout.natural(x, z) + 1, z + 0.5, 90);
        LINK_COOLDOWN.put(p.getUUID(), L.getGameTime() + 40);
        return true;
    }

    /** Grows a dream tree on the ground block at (x, groundY, z) (tests, commands). */
    public static void growTree(ServerLevel L, int x, int groundY, int z, long seed) {
        DreamCanvas c = new DreamCanvas(L);
        c.unbounded();
        DreamTree.draw(c, x, groundY, z, seed);
    }

    /** The way in, for now: the Village Hills. */
    public static boolean enter(ServerPlayer p) {
        return sendToArea(p, DreamLayout.HILLS);
    }

    /** Back to Motion, through the hole. */
    static void toMotion(ServerPlayer p) {
        if (!net.lal.backrooms.level94.Level94.enter(p)) sendToArea(p, DreamLayout.HILLS);
    }

    /** The slit {@code p} is standing in, or null. */
    static DreamLayout.Slit slitAt(ServerPlayer p) {
        for (DreamLayout.Slit s : DreamLayout.slits()) {
            if (Math.abs(p.getX() - (s.x() + 0.5)) < 0.8 && p.getZ() > s.z() + 0.9 && p.getZ() < s.z() + 2.9 && p.getY() > s.y() - 1 && p.getY() < s.y() + 2.5) return s;
        }
        return null;
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        long now = L.getGameTime();
        for (ServerPlayer p : new ArrayList<>(L.players())) {
            if (p.isSpectator()) continue;
            int area = DreamLayout.areaOf(p.getX());
            if (now >= LINK_COOLDOWN.getOrDefault(p.getUUID(), 0L)) {
                DreamLayout.Slit s = slitAt(p);
                if (s != null) {
                    sendToArea(p, s.to());
                    hops++;
                    continue;
                }
                if (area == DreamLayout.SKY && p.getY() < DreamLayout.SKY_FALL_Y) {
                    int to = (area + 1 + L.getRandom().nextInt(DreamLayout.AREAS - 1)) % DreamLayout.AREAS;
                    p.fallDistance = 0;
                    sendToArea(p, to);
                    hops++;
                    continue;
                }
                if (area == DreamLayout.HILLS && DreamLayout.inPit((int) Math.floor(p.getX()), (int) Math.floor(p.getZ())) && p.getY() < DreamConfig.get().pitTriggerY) {
                    p.fallDistance = 0;
                    toMotion(p);
                    continue;
                }
                if (p.getY() < DreamLayout.VOID_Y) {
                    p.fallDistance = 0;
                    sendToArea(p, area);
                    continue;
                }
            }
            // (the far-off chime is gone: the Dreamworld has a soft breeze instead, played on the client)
        }
        if (!pauseBuilding) {
            Data d = Data.get(L);
            int[] next = nextCell(L, d);
            if (next != null && net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.cell(next[0], next[1], DreamCanvas.CELL))) {
                builder(L).build(next[0], next[1]);
                d.add(next[0], next[1]);
            }
        }
    }

    private static int[] nextCell(ServerLevel L, Data d) {
        int[] best = null;
        double bd = Double.MAX_VALUE;
        int R = DreamConfig.get().buildRadius;
        for (ServerPlayer p : L.players()) {
            int ci = Math.floorDiv(p.getBlockX(), DreamCanvas.CELL), cj = Math.floorDiv(p.getBlockZ(), DreamCanvas.CELL);
            for (int i = ci - R; i <= ci + R; i++)
                for (int j = cj - R; j <= cj + R; j++) {
                    if (d.has(i, j)) continue;
                    double dx = (i + 0.5) * DreamCanvas.CELL - p.getX(), dz = (j + 0.5) * DreamCanvas.CELL - p.getZ();
                    double dist = dx * dx + dz * dz;
                    if (dist < bd) { bd = dist; best = new int[]{i, j}; }
                }
        }
        return best;
    }

    /** Now and then, a far-off chime. Mostly it is silent. */
    private static void chime(ServerLevel L, ServerPlayer p, long now) {
        DreamConfig k = DreamConfig.get();
        long due = NEXT_CHIME.computeIfAbsent(p.getUUID(), u -> now + k.chimeMin + L.getRandom().nextInt(Math.max(1, k.chimeMax - k.chimeMin)));
        if (now < due) return;
        NEXT_CHIME.put(p.getUUID(), now + k.chimeMin + L.getRandom().nextInt(Math.max(1, k.chimeMax - k.chimeMin)));
        double a = L.getRandom().nextDouble() * Math.PI * 2;
        BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * 40, p.getY() + 6, p.getZ() + Math.sin(a) * 40);
        L.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 1.5f, 0.5f + L.getRandom().nextFloat() * 0.5f);
    }

    public static void clear() {
        builder = null;
        builderLevel = null;
        LINK_COOLDOWN.clear();
        NEXT_CHIME.clear();
    }
}
