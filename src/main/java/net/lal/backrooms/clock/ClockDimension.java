package net.lal.backrooms.clock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.OosnaDen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * The Clock Dimension (backrooms:clock): a round town laid out as a clock face, with a tower in the middle of it ({@link TownPlan}).
 * Reached by the crack that Shielded Anomalous Alloy leaves when it is broken ({@link ClockBlocks}); one crack stands where you arrive, and
 * it leads back to where you came in (or Oosna's den).
 */
public final class ClockDimension {
    public static final net.lal.backrooms.LevelLinks.Link CRACK = net.lal.backrooms.LevelLinks.way("clock_crack", "lattice", "clock", "A crack behind the metal wall of the lair", "one", true).hidden();
    public static final net.lal.backrooms.LevelLinks.Link GATE = net.lal.backrooms.LevelLinks.way("clock_gate", "clock", "overworld", "The machine under the Base, once it's been started", "one", false).hidden();

    private ClockDimension() {}

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock"));
    /** Where your feet are in the streets ({@link TownPlan}). */
    public static final int FLOOR_Y = TownPlan.Y;
    public static final int WANT = 7, SPAWN_MIN = 14, SPAWN_MAX = 34, FORGET = 90;
    /** Where you came from: "dimension|x|y|z". */
    public static final AttachmentType<String> RETURN = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_return"), b -> b.persistent(Codec.STRING));
    /** Test hook: no building in the background. */
    public static volatile boolean pauseBuilding;
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    public static ServerLevel level(MinecraftServer s) {
        return s.getLevel(KEY);
    }

    public static void init() {
        ClockAudio.init();
        TownTime.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(x -> { TownLives.stop(); TownNight.stop(); TownThirteen.stop(); TownOdd.stop(); TownLaw.stop(); TownWorks.stop(); ClockAudio.stop(); });
        TownBlocks.init();
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_town"), TownGen.CODEC);
        ClockBlocks.init();
        ClockMen.init();
        ClockRdd.init();
        TownBunker.init();
        TownGate.init();
        TownWorks.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(ClockDimension::rebuildOnce);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, x, server) -> joined(h.player));
        TownThirteen.init();
        TownTalk.init();
        ServerTickEvents.END_SERVER_TICK.register(ClockDimension::tick);
    }

    /** How often it has been cleared, all told: for the round town, and once more for its tunnels [ANSWER 30 Dec: "Yes, clear it once"]. */
    public static final int CLEARS = 2;

    /** Test hook: how many files the once-only clearing took away. */
    public static int cleared;

    /** [ANSWER 28 Dec] An old world's Clock Dimension is cleared once, before anyone's in it: the round town takes the place of the old suburb. Nothing else is touched. */
    public static void rebuildOnce(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null) return;
        TownData d = TownData.get(L);
        if (d.s.version >= CLEARS) return;
        if (L.getChunkSource().getLoadedChunksCount() > 0) {
            BackroomsMod.LOGGER.warn("The Clock Dimension is in use: it will be rebuilt the next time this world is opened");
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
                BackroomsMod.LOGGER.warn("Couldn't clear the old Clock Dimension: {}", dir, e);
                return;
            }
        }
        if (n > 0) net.lal.backrooms.Landmarks.forget(server, KEY.identifier().toString());
        d.s.version = CLEARS;
        d.s.notes.keySet().removeIf(k -> k.startsWith("here:") || k.startsWith("portal"));                 // whoever was in there isn't any more
        if (n > 0) d.s.notes.put("cleared", 1);
        d.setDirty();
        cleared = n;
        if (n > 0) BackroomsMod.LOGGER.info("The Clock Dimension was rebuilt ({} old files cleared)", n);
    }

    /** Somebody who was standing in the old suburb when it went: they are at the XII now. */
    private static void joined(ServerPlayer p) {
        if (!(p.level() instanceof ServerLevel L) || L.dimension() != KEY) return;
        TownData d = TownData.get(L);
        if (!d.s.notes.containsKey("cleared") || d.s.notes.put("here:" + p.getUUID(), 1) != null) return;
        d.setDirty();
        BlockPos in = arrival();
        L.getChunk(in);
        p.teleportTo(L, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, java.util.Set.of(), 0f, 0f, false);
    }

    /** Just inside the rim, at the XII, looking down the avenue at the tower. */
    public static BlockPos arrival() {
        return new BlockPos(0, FLOOR_Y, -596);
    }

    /** The way back, against the gate you have your back to. */
    public static BlockPos returnCrack() {
        return new BlockPos(0, FLOOR_Y, -603);
    }

    /** A player has walked into a crack: in the Clock Dimension it takes them home, anywhere else it takes them in. */
    public static void step(ServerPlayer p, ServerLevel from, BlockPos crack) {
        long now = from.getGameTime();
        Long last = COOLDOWN.get(p.getUUID());
        if (last != null && now - last < 60) return;
        COOLDOWN.put(p.getUUID(), now);
        if (from.dimension() == KEY) {
            if (TownGate.owns(from, crack)) {                            // the machine under the Base: home, to where you'd wake
                BlockPos at = null;
                ServerLevel O = p.level().getServer().overworld();
                var own = p.getRespawnConfig();
                if (own != null && own.respawnData().dimension() == Level.OVERWORLD) at = own.respawnData().pos();
                if (at == null) at = O.getRespawnData().pos();
                O.getChunk(at.getX() >> 4, at.getZ() >> 4);
                BlockPos spot = freeSpot(O, at);
                COOLDOWN.put(p.getUUID(), O.getGameTime());
                net.lal.backrooms.LevelLinks.by(p, GATE);
                p.teleportTo(O, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0f, false);
                ClockVisitors.onLeave(p, O, spot);
            } else leave(p);
        } else {
            boolean above = from.getBlockState(crack.above()).is(ClockBlocks.CLOCK_CRACK), below = from.getBlockState(crack.below()).is(ClockBlocks.CLOCK_CRACK);
            if (above || below) {                                         // two, one on the other, is what an old clockwork ring left behind: it closes
                for (BlockPos q : new BlockPos[]{crack, crack.above(), crack.below()}) if (from.getBlockState(q).is(ClockBlocks.CLOCK_CRACK)) from.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                return;
            }
            enter(p, from, crack);
        }
    }

    public static void enter(ServerPlayer p, ServerLevel from, BlockPos crack) {
        ServerLevel L = level(p.level().getServer());
        if (L == null) return;
        net.lal.backrooms.LevelLinks.by(p, CRACK);
        p.setAttached(RETURN, from.dimension().identifier() + "|" + crack.getX() + "|" + crack.getY() + "|" + crack.getZ());
        // held as a portal holds its far side: getChunk alone keeps the ground for one tick, and a Momo who came in ahead of a slow player went with it (she is never saved)
        L.getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.PORTAL, net.minecraft.world.level.ChunkPos.containing(arrival()), 2);
        BlockPos rc = returnCrack(), in = arrival();
        L.getChunk(in);
        L.getChunk(rc);
        if (!L.getBlockState(rc).is(ClockBlocks.CLOCK_CRACK)) L.setBlock(rc, ClockBlocks.CLOCK_CRACK.defaultBlockState(), 3);
        COOLDOWN.put(p.getUUID(), L.getGameTime());
        TownData.get(L).s.notes.put("here:" + p.getUUID(), 1);
        TownData.get(L).setDirty();
        ClockVisitors.onEnter(p, from);                       // before the player moves: who is hunting them here?
        p.teleportTo(L, in.getX() + 0.5, in.getY(), in.getZ() + 0.5, java.util.Set.of(), 0f, 0f, false);
    }

    /** Out of the Clock Dimension: to where the player came in, or to Oosna's den if that is not known. */
    public static void leave(ServerPlayer p) {
        MinecraftServer server = p.level().getServer();
        String rp = p.getAttached(RETURN);
        ServerLevel to = null;
        BlockPos at = null;
        if (rp != null) {
            String[] a = rp.split("\\|");
            to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(a[0])));
            if (to != null) at = new BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
        }
        if (to == null || to.dimension() == KEY) {
            to = Lattice.level(server);
            if (to == null) to = server.overworld();
            else at = OosnaDen.doorSpot(to.getSeed());
        }
        if (at == null) at = to.getRespawnData().pos();
        BlockPos spot = freeSpot(to, at);
        COOLDOWN.put(p.getUUID(), to.getGameTime());
        net.lal.backrooms.LevelLinks.by(p, CRACK);
        p.teleportTo(to, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0f, false);
        ClockVisitors.onLeave(p, to, spot);
    }

    /** A place to stand near the crack you came through (not inside it): two blocks of room and something under the feet. */
    static BlockPos freeSpot(ServerLevel L, BlockPos near) {
        for (int r = 1; r <= 3; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy = 0; dy >= -1; dy--) {
                        BlockPos f = near.offset(dx, dy, dz);
                        if (L.getBlockState(f).getCollisionShape(L, f).isEmpty() && L.getBlockState(f.above()).getCollisionShape(L, f.above()).isEmpty()
                                && !L.getBlockState(f.below()).getCollisionShape(L, f.below()).isEmpty() && !L.getBlockState(f).is(ClockBlocks.CLOCK_CRACK))
                            return f;
                    }
                }
        return near;
    }

    private static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        BlockPos rc = returnCrack();                                  // the way back is always there
        if (L.hasChunkAt(rc) && !L.getBlockState(rc).is(ClockBlocks.CLOCK_CRACK)) L.setBlock(rc, ClockBlocks.CLOCK_CRACK.defaultBlockState(), 3);
        TownLives.tick(L);
        TownThirteen.tick(L);
        TownNight.tick(L);
        TownLaw.tick(L);
        TownTalk.tick(L);
        TownOdd.tick(L);
        TownCars.tick(L);
        TownWorks.tick(L);
        TownGate.tick(L);
        ClockVisitors.tick(L);
        ClockAudio.tick(L);
    }
}
