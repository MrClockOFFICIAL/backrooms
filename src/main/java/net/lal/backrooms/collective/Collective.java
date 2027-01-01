package net.lal.backrooms.collective;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.collective.plan.Gen;
import net.lal.backrooms.collective.plan.Vox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The Collective: an endless brutalist megastructure under (or over) the yellow rooms, that seems to build itself. Worked out by
 * {@link Gen} and written down by {@link CollectiveGen}. In: a rudimentary or intermediate device's rift now and then
 * misfires here (landing anywhere), or the concrete stair-shafts in the Potholes. Out: the stairwells up to a steel door into
 * Level 0, only.
 */
public final class Collective {
    public static final net.lal.backrooms.LevelLinks.Link SHAFT = net.lal.backrooms.LevelLinks.way("stair_shaft", "potholes", "collective", "A concrete stair-shaft on the asphalt", "rare", false).hidden();
    public static final net.lal.backrooms.LevelLinks.Link DOOR = net.lal.backrooms.LevelLinks.way("steel_door", "collective", "level0", "A stairwell with a steel door at the top", "rare", false).hidden();

    private Collective() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "collective"));
    /** The survey notes are documents NOTE_BASE.. in RddDocs. */
    public static final int NOTE_BASE = 12, NOTES = 12;

    /** A survey note as a document. The last four are about the code on no wall, and two of those say something different in every world. */
    public static int note(ServerLevel L, int n) {
        int c = gen(L).missing();
        n = Math.floorMod(n, NOTES);
        return n < 8 ? NOTE_BASE + n : net.lal.backrooms.rdd.RddDocs.CLUES + (n < 10 ? n - 8 : n == 10 ? 2 + (c >> 3) : 10 + (c & 7));
    }

    /** Whether a place is inside the first room. Nothing in here comes into it. */
    public static boolean inFirstRoom(ServerLevel L, BlockPos p) {
        if (L.dimension() != KEY || p.getY() < Gen.MAIN || p.getY() > Gen.MAIN + 5) return false;
        int[] f = gen(L).firstRoom(Math.floorDiv(p.getX(), Gen.SECTOR), Math.floorDiv(p.getZ(), Gen.SECTOR));
        return f != null && p.getX() >= f[0] && p.getX() <= f[0] + 8 && p.getZ() >= f[1] && p.getZ() <= f[1] + 8;
    }

    /** Somebody has the little room: it's gone from the floor of the first one, by whichever door you come to it. */
    static void littleTaken(ServerLevel L) {
        if (L.dimension() != KEY) return;
        Data d = Data.get(L);
        if (d.notes.add("little|taken")) d.setDirty();
        littleGone(L);
    }

    private static void littleGone(ServerLevel L) {
        if (!Data.get(L).notes.contains("little|taken")) return;
        for (ServerPlayer p : L.players()) {
            int[] f = gen(L).firstRoom(Math.floorDiv(p.getBlockX(), Gen.SECTOR), Math.floorDiv(p.getBlockZ(), Gen.SECTOR));
            if (f == null) continue;
            BlockPos q = new BlockPos(f[0] + 4, Gen.MAIN + 1, f[1] + 4);
            if (!L.hasChunkAt(q)) continue;
            var s = L.getBlockState(q);
            if (s.is(CollectiveBlocks.LITTLE_ROOM) && s.getValue(CollectiveBlocks.LittleRoom.FIRST)) L.removeBlock(q, false);
        }
    }

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    /** What's remembered about the level: how often it has been cleared, and who has been moved since. */
    public static class Data extends SavedData {
        static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> new ArrayList<>(d.notes));
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "collective"), Data::new, CODEC, null);
        final java.util.Set<String> notes;

        public Data() {
            this(List.of());
        }

        Data(List<String> l) {
            notes = new java.util.HashSet<>(l);
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }
    }

    /** The note that says this world has the level as it is now. */
    static final String REBUILT = "rebuilt 1.3";
    /** Test hook: how many files the once-only clearing took away. */
    public static int cleared;

    /** For tests: as if this world had been made before the redo. */
    public static void pretendOld(ServerLevel L) {
        Data d = Data.get(L);
        d.notes.remove(REBUILT);
        d.setDirty();
    }

    /** [ANSWER 30 Dec] An old world's Collective is cleared once, before anyone's in it. Nothing else is touched. */
    public static void rebuildOnce(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null) return;
        Data d = Data.get(L);
        CollectiveGen.told = g -> Growing.load(L, g);
        CollectiveGen.forget();
        if (d.notes.contains(REBUILT)) return;
        if (L.getChunkSource().getLoadedChunksCount() > 0) {
            BackroomsMod.LOGGER.warn("The Collective is in use: it will be rebuilt the next time this world is opened");
            return;
        }
        java.nio.file.Path root = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(KEY, server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT));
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
                BackroomsMod.LOGGER.warn("Couldn't clear the old Collective: {}", dir, e);
                return;
            }
        }
        if (n > 0) net.lal.backrooms.Landmarks.forget(server, KEY.identifier().toString());
        d.notes.clear();                                                               // (the old list of what was built)
        d.notes.add(REBUILT);
        if (n > 0) d.notes.add("cleared");
        d.setDirty();
        cleared = n;
        if (n > 0) BackroomsMod.LOGGER.info("The Collective was rebuilt ({} old files cleared)", n);
    }

    /** Somebody who was in there when it was cleared: somewhere they can stand, near where they were. */
    private static void joined(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel L) || L.dimension() != KEY) return;
        Data d = Data.get(L);
        if (!d.notes.contains("cleared") || !d.notes.add("moved " + p.getUUID())) return;
        d.setDirty();
        BlockPos at = spotNear(L, p.getBlockX(), p.getBlockZ());
        p.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0f, false);
    }

    /** What works the level out. */
    public static Gen gen(ServerLevel L) {
        return CollectiveGen.of(L.getSeed());
    }

    /** What /backrooms locate can look for in here, besides the kinds of area. */
    private static final java.util.List<String> THINGS = java.util.List.of("way_out", "camp", "endless_stair", "cylinder_plaza", "hall_of_doors", "endless_hall", "well");

    public static java.util.List<String> things() {
        java.util.List<String> out = new java.util.ArrayList<>(THINGS);
        for (Gen.Area a : Gen.Area.values()) out.add(a.name().toLowerCase(java.util.Locale.ROOT));
        return out;
    }

    /** The nearest of something, worked out from the seed (whether it has been built yet or not), or null. */
    public static BlockPos nearest(ServerLevel L, String thing, BlockPos from) {
        Gen g = gen(L);
        int cx = Math.floorDiv(from.getX(), Gen.SECTOR), cz = Math.floorDiv(from.getZ(), Gen.SECTOR);
        boolean area = !THINGS.contains(thing);
        BlockPos best = null;
        for (int d = 0; d <= 14; d++) {
            for (int x = -d; x <= d; x++) for (int z = -d; z <= d; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != d) continue;
                int sx = cx + x, sz = cz + z, mx = sx * Gen.SECTOR + 128, mz = sz * Gen.SECTOR + 128;
                BlockPos at = null;
                if (area || thing.equals("endless_hall")) {
                    if (area ? g.area(sx, sz).name().equalsIgnoreCase(thing) : g.endless(sx, sz)) at = new BlockPos(mx, Gen.MAIN + 1, mz);
                } else {
                    int[] q = switch (thing) {
                        case "way_out" -> g.exit(sx, sz);
                        case "camp" -> g.camp(sx, sz);
                        case "endless_stair" -> g.loop(sx, sz);
                        case "cylinder_plaza" -> g.cylinders(sx, sz);
                        case "hall_of_doors" -> g.doors(sx, sz);
                        default -> g.well(sx, sz);
                    };
                    if (q != null) at = new BlockPos(q[0], (thing.equals("cylinder_plaza") ? Gen.UPPER : Gen.MAIN) + 1, q[1]);
                }
                if (at != null && (best == null || at.distSqr(from) < best.distSqr(from))) best = at;
            }
            if (best != null) return best;
        }
        return null;
    }

    /** When each player next hears her cry, far off (game time). */
    static final java.util.Map<java.util.UUID, Long> NEXT_CRY = new java.util.HashMap<>();
    /** Between cries: 5 to 15 minutes. Test hooks: how many, and force the next one now. */
    public static int CRY_MIN = 6000, CRY_MAX = 18000, cries;
    public static boolean cryNow;

    /** Now and then, somewhere far off in the dark: someone crying. Only you hear it, from somewhere out of sight. */
    static void cries(ServerLevel L) {
        long now = L.getGameTime();
        NEXT_CRY.keySet().removeIf(u -> L.getPlayerByUUID(u) == null);
        for (ServerPlayer p : L.players()) {
            long due = NEXT_CRY.computeIfAbsent(p.getUUID(), u -> now + CRY_MIN + L.getRandom().nextInt(CRY_MAX - CRY_MIN));
            if (now < due && !cryNow || inFirstRoom(L, p.blockPosition())) continue;
            NEXT_CRY.put(p.getUUID(), now + CRY_MIN + L.getRandom().nextInt(CRY_MAX - CRY_MIN));
            net.lal.backrooms.momo.sound.Crying.farOff(L, p);
            cries++;
        }
        cryNow = false;
    }

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L != null && !L.players().isEmpty()) { cries(L); Wallflowers.tick(L); if (L.getGameTime() % 40 == 0) { stashes(L); littleGone(L); } Growing.tick(L); }
    }

    /** The camps' chests are filled the first time anyone comes near. */
    static void stashes(ServerLevel L) {
        for (ServerPlayer p : L.players()) {
            int[] at = gen(L).camp(Math.floorDiv(p.getBlockX(), Gen.SECTOR), Math.floorDiv(p.getBlockZ(), Gen.SECTOR));
            if (at == null || p.distanceToSqr(at[0], Gen.MAIN + 1, at[1]) > 32 * 32) continue;
            BlockPos q = new BlockPos(at[0], Gen.MAIN + 1, at[1]);
            Data d = Data.get(L);
            if (!L.getBlockState(q).is(net.lal.backrooms.camp.CampGear.STASH) || !d.notes.add("stash|" + at[0] + "|" + at[1])) continue;
            d.setDirty();
            fillStash(L, q);
        }
    }

    static void fillStash(ServerLevel L, BlockPos at) {
        if (!(L.getBlockEntity(at) instanceof net.minecraft.world.Container c)) return;
        for (int k = 0; k < 4; k++) c.setItem(k * 2, net.lal.backrooms.rdd.Rdd.document(note(L, (k * 5 + Math.floorMod(at.getX() * 7 + at.getZ(), NOTES)) % NOTES)));
        c.setItem(9, new net.minecraft.world.item.ItemStack(net.lal.backrooms.sanity.SanityItems.ALMOND_WATER, 2));
        c.setItem(12, new net.minecraft.world.item.ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.WALL_CHALK));
        java.util.List<net.minecraft.world.item.ItemStack> extra = new java.util.ArrayList<>();
        net.lal.backrooms.cassette.Cassettes.maybe(L.getRandom(), extra);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.COLLECTIVE, L.getRandom(), extra);
        if (!extra.isEmpty()) c.setItem(14, extra.get(0));
    }

    /** Somewhere to stand on the main level near (x, z): worked out first, then looked at as it is now. */
    public static BlockPos spotNear(ServerLevel L, int x, int z) {
        for (int far = 24; ; far *= 2) {
            Vox v = gen(L).vox(x - far, z - far, x + far, z + far);
            for (int r = 0; r <= far; r++)
                for (int dx = -r; dx <= r; dx++)
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r || !v.stand(x + dx, Gen.MAIN + 1, z + dz) || v.result(x + dx, Gen.MAIN + 1, z + dz) != 0) continue;
                        BlockPos q = new BlockPos(x + dx, Gen.MAIN + 1, z + dz);
                        if (L.getBlockState(q).isAir() && L.getBlockState(q.above()).isAir() && L.getBlockState(q.below()).isFaceSturdy(L, q.below(), Direction.UP)) return q;
                    }
            if (far > 300) return new BlockPos(x, Gen.MAIN + 1, z);
        }
    }

    /** A misfired rift: anywhere at all. */
    public static BlockPos misfireArrival(ServerLevel L, RandomSource r) {
        int x = r.nextInt(40000) - 20000, z = r.nextInt(40000) - 20000;
        return spotNear(L, x, z);
    }

    /** Down the Potholes' stair-shaft: arrives where the shaft is, in The Collective's own coordinates. */
    public static void enterFromShaft(ServerPlayer p, BlockPos shaft) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) {
            p.sendOverlayMessage(Component.literal("The stairs go down a long way, and stop at a wall."));
            return;
        }
        BlockPos at = spotNear(L, shaft.getX(), shaft.getZ());
        net.lal.backrooms.LevelLinks.by(p, SHAFT);
        BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot());
        L.playSound(null, at, net.lal.backrooms.Snd.STONE_STEP, SoundSource.PLAYERS, 1f, 0.6f);
        p.sendOverlayMessage(Component.translatable("collective.backrooms.arrive_shaft"));
    }

    /** Through the steel door at the top of a stairwell: out into Level 0. */
    public static void leave(ServerPlayer p) {
        ServerLevel L0 = Level0Dimension.level(p.level().getServer());
        if (L0 == null) return;
        BlockPos at = BlockPos.containing(p.getX() / 8, 65, p.getZ() / 8);
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "out_of_there");
        net.lal.backrooms.LevelLinks.by(p, DOOR);
        Level0Dimension.enter(p, at, p.getRandom());
        p.sendOverlayMessage(Component.translatable("collective.backrooms.leave"));
    }

    /** The endless stair: from its top landing, back to the identical landing below (a flight down, a flight back), seamlessly. */
    public static void loopStair(ServerLevel L, BlockPos loop, ServerPlayer p) {
        p.teleportTo(L, p.getX(), p.getY() - 8, p.getZ() - 8, java.util.Set.of(), p.getYRot(), p.getXRot(), false);
    }

    /** Sends a player in at a chosen spot (commands, tests). */
    public static boolean enter(ServerPlayer p) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        return enter(p, p.getRandom().nextInt(4000) - 2000, p.getRandom().nextInt(4000) - 2000);
    }

    /** The same, near a place. */
    public static boolean enter(ServerPlayer p, int x, int z) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return false;
        BlockPos at = spotNear(L, x, z);
        BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
        return true;
    }

    public static void clear() {
        CollectiveGen.forget();
    }

    public static void init() {
        CollectiveBlocks.init();
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "collective"), CollectiveGen.CODEC);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Collective::rebuildOnce);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, x, server) -> joined(h.player));
    }
}
