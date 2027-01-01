package net.lal.backrooms.level94;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Motion (Level 94): endless round, mown hills with little houses on top and roads winding between
 * them, all looking hand-made; reached through the odd mint-green door found (rarely) in Level 0's
 * walls. By day it's safe: no entities at all. At nightfall the siren poles let out one long wail, and the
 * Animations come out: they wander the dark roads, and if one sees you it comes at you, fast. At
 * sunrise they're gone again. The land comes from {@link MotionGen}: one town round a fountain square, and hills for ever past it.
 */
public final class Level94 {
    public static final net.lal.backrooms.LevelLinks.Link DOOR = net.lal.backrooms.LevelLinks.way("motion_door", "level0", "motion", "A mint-green door with a round window", "about 1 section in 40", true);
    public static final net.lal.backrooms.LevelLinks.Link ODD_LOT = net.lal.backrooms.LevelLinks.way("odd_door_lot", "motion", "parking_lot", "An odd door in a house", "1 house door in 16", false);
    public static final net.lal.backrooms.LevelLinks.Link ODD_POOLS = net.lal.backrooms.LevelLinks.way("odd_door_pools", "motion", "poolrooms", "An odd door in a house", "1 house door in 16", false);

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level94"));
    /** "dimension|x|y|z": where you came through the door from, to go back to. */
    public static final AttachmentType<String> CAME_FROM = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level94_came_from"), b -> b.persistent(Codec.STRING));

    /** How many Animations can be out at once, in all, and near any one player. */
    public static final int MAX_ANIMATIONS = 12, MAX_NEAR = 4;
    /** 1 in this many chances every two seconds of night, per player, for a Male Deathmoth or a Smiler ([DEFAULT]: rare). */
    public static final int MOTH_ODDS = 150, SMILER_ODDS = 300;
    /** Test hooks. */
    public static volatile boolean noSpawns, debugSpawns;

    private static Boolean wasNight;

    private Level94() {}

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    /** Night: from dusk (13000) to dawn (23000), by the day clock. */
    public static boolean isNight(ServerLevel level) {
        long t = Math.floorMod(level.getDefaultClockTime(), 24000L);
        return t >= 13000 && t < 23000;
    }

    // ------------------------------------------------------------------ getting there and back

    /**
     * Very few of the odd doors in the houses don't lead back the way you came: about one in eight leads somewhere else that exists
     * (1 the Parking Lot, 2 the poolrooms). Fixed by where the door is. 0 for an ordinary one.
     */
    public static int exitKind(BlockPos door) {
        long h = door.asLong() * 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        if (Math.floorMod(h >>> 8, 8L) != 0) return 0;
        return 1 + (int) Math.floorMod(h >>> 20, 2L);
    }

    /** The odd door: into Level 94 from anywhere else; back out, from Level 94. */
    public static void useDoor(ServerLevel level, ServerPlayer player, BlockPos door, BlockState state) {
        if (level.dimension() == KEY) {
            switch (exitKind(door)) {
                case 1 -> { net.lal.backrooms.LevelLinks.by(player, ODD_LOT); if (net.lal.backrooms.level1.Level1.enter(player)) return; }
                case 2 -> { net.lal.backrooms.LevelLinks.by(player, ODD_POOLS); if (net.lal.backrooms.pools.Poolrooms.enter(player)) return; }
                default -> { }
            }
            net.lal.backrooms.LevelLinks.by(player, DOOR);
            leave(player);
            return;
        }
        Direction out = state.getValue(DecorBlock.FACING);
        BlockPos front = door.relative(out);
        player.setAttached(CAME_FROM, level.dimension().identifier() + "|" + front.getX() + "|" + front.getY() + "|" + front.getZ() + "|" + (int) out.toYRot());
        net.lal.backrooms.LevelLinks.by(player, DOOR);
        enter(player);
    }

    /** Into Level 94, in front of the door on the square. */
    public static boolean enter(ServerPlayer player) {
        ServerLevel L = level(player.level().getServer());
        if (L == null) {
            player.sendOverlayMessage(Component.literal("The door opens onto a painted wall."));
            return false;
        }
        BlockPos at = MotionPlan.SPAWN;
        player.addTag(TAG);
        L.playSound(null, at, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 1.2f);
        BackroomsDims.send(player, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180);   // facing the fountain
        L.playSound(null, at, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 1.2f);
        player.sendOverlayMessage(Component.literal(isNight(L)
                ? "Motion, under the stars. Everything's very still. Somewhere, something giggles."
                : "Sunshine, round green hills, little houses, a fountain. Everything looks hand-made, like a toy. Motion."));
        return true;
    }

    /** Back through the door, to where you came in (or somewhere in Level 0). */
    public static void leave(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        String s = player.getAttached(CAME_FROM);
        ServerLevel to = null;
        BlockPos at = null;
        float yaw = player.getYRot();
        if (s != null) {
            String[] p = s.split("\\|");
            to = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(p[0])));
            at = new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
            if (p.length > 4) yaw = Integer.parseInt(p[4]);
        }
        if (to == null) {
            to = Level0Dimension.level(server);
            if (to == null) to = server.overworld();
            at = to.dimension() == BackroomsDims.LEVEL0 ? Level0Dimension.randomSpot(to, player.getRandom(), 25) : to.getRespawnData().pos();
        }
        player.removeAttached(CAME_FROM);
        BackroomsDims.send(player, to, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw);
        player.sendOverlayMessage(Component.literal("The door clicks shut behind you. The yellow hum again."));
    }

    // ------------------------------------------------------------------ day and night

    public static void tick(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null || L.players().isEmpty()) return;
        long now = L.getGameTime();
        MountainFade.tick(L);
        for (ServerPlayer p : new ArrayList<>(L.players()))                      // down the pit, a long way
            if (!p.isSpectator() && p.getY() < 24 && Math.hypot(p.getX() - (MotionPlan.PIT_X + 0.5), p.getZ() - (MotionPlan.PIT_Z + 0.5)) < MotionPlan.PIT_TUBE + 1) {
                p.fallDistance = 0;
                net.lal.backrooms.LevelLinks.by(p, net.lal.backrooms.dreamworld.Dreamworld.CRATER);
                net.lal.backrooms.dreamworld.Dreamworld.enter(p);
            }
        boolean night = isNight(L);
        if (wasNight != null && night != wasNight) {
            if (night) dusk(L);
            else dawn(L);
        }
        wasNight = night;
        Level94Trial.tick(L);
        Level94Weather.tick(L);
        if (now % 20 == 0) castleGate(L, night);
        if (night && !noSpawns && now % 40 == 0) {
            spawnAnimations(L);
            spawnRare(L);
        }
    }

    /** The Animated King sits before his throne; one of him, always, once someone is near. */
    private static void keepKing(ServerLevel L) {
        BlockPos at = MotionCastle.KING_AT;
        if (!L.isLoaded(at) || L.getNearestPlayer(at.getX(), at.getY(), at.getZ(), 40, false) == null) return;
        if (!L.getEntitiesOfClass(KingEntity.class, new net.minecraft.world.phys.AABB(at).inflate(12)).isEmpty()) return;
        KingEntity k = Level94Entities.KING.create(L, EntitySpawnReason.NATURAL);
        if (k == null) return;
        k.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        k.setYRot(0);
        L.addFreshEntity(k);
    }

    /** The castle's gate: iron bars across the way in by day, open at night; two Robo-Men keep it by day and stand down at night. */
    private static void castleGate(ServerLevel L, boolean night) {
        BlockPos g = MotionCastle.GATE_AT;
        if (!L.isLoaded(g) || L.getNearestPlayer(g.getX(), g.getY(), g.getZ(), 160, false) == null) return;
        BlockState want = night ? Blocks.AIR.defaultBlockState() : Level94Blocks.GATE_BARS.defaultBlockState();
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = 0; dy <= 4; dy++) {
                BlockState cur = L.getBlockState(g.offset(dx, dy, 0));
                if (night ? cur.is(Level94Blocks.GATE_BARS) : cur.isAir()) L.setBlock(g.offset(dx, dy, 0), want, 3);
            }
        keepKing(L);
        BlockPos post = g.south(4);
        if (L.getNearestPlayer(post.getX(), post.getY(), post.getZ(), 64, false) == null) return;
        List<RoboManEntity> guards = L.getEntitiesOfClass(RoboManEntity.class, new net.minecraft.world.phys.AABB(post).inflate(24));
        for (int i = guards.size(); i < 2; i++) {
            RoboManEntity e = Level94Entities.ROBO_MAN.create(L, EntitySpawnReason.NATURAL);
            if (e == null) return;
            BlockPos at = post.offset(i == 0 ? -2 : 2, 0, 0);
            e.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            e.setPost(at);
            e.setYRot(0);
            L.addFreshEntity(e);
        }
    }

    /** Nightfall: one long wail from the poles, and the Animations start to come out. */
    private static void dusk(ServerLevel L) {
        java.util.Set<BlockPos> poles = new java.util.HashSet<>();
        for (ServerPlayer p : L.players()) poles.addAll(MotionPlan.of(L).sirens(p.getX(), p.getZ(), 150));
        for (BlockPos p : poles)
            L.playSound(null, p.above(2), Level94Sounds.DUSK_SIREN, SoundSource.AMBIENT, 5.0f, 1.0f);
        for (ServerPlayer p : L.players()) p.sendOverlayMessage(Component.literal("The sirens wail. Something giggles, far off. Get inside."));
    }

    /** Sunrise: the Animations are gone, all at once, and the town is safe again. */
    private static void dawn(ServerLevel L) {
        for (ServerPlayer p : L.players())
            for (AnimationEntity a : L.getEntitiesOfClass(AnimationEntity.class, p.getBoundingBox().inflate(300))) a.fadeAway();
        for (ServerPlayer p : L.players()) {
            for (net.lal.backrooms.level1.SmilerEntity m : L.getEntitiesOfClass(net.lal.backrooms.level1.SmilerEntity.class, p.getBoundingBox().inflate(300))) m.vanish();
            for (DeathmothEntity m : L.getEntitiesOfClass(DeathmothEntity.class, p.getBoundingBox().inflate(300))) m.discard();
        }
        for (ServerPlayer p : L.players()) p.sendOverlayMessage(Component.literal("The sun comes up over the hills. Motion is quiet, and safe again."));
    }

    /** Somewhere out of sight, 24-48 blocks from a player, on open ground. */
    public static void spawnAnimations(ServerLevel L) {
        List<AnimationEntity> all = new ArrayList<>();
        for (ServerPlayer p : L.players())
            for (AnimationEntity a : L.getEntitiesOfClass(AnimationEntity.class, p.getBoundingBox().inflate(200))) if (!all.contains(a)) all.add(a);
        if (all.size() >= MAX_ANIMATIONS) return;
        RandomSource r = L.getRandom();
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            long near = all.stream().filter(a -> a.distanceTo(p) < 64).count();
            if (debugSpawns) BackroomsMod.LOGGER.info("[spawn-debug] player {} near {} all {} spectator {} creative {}", p.blockPosition().toShortString(), near, all.size(), p.isSpectator(), p.isCreative());
            if (near >= MAX_NEAR || r.nextInt(2) != 0) continue;
            for (int t = 0; t < 12; t++) {
                double a = r.nextDouble() * Math.PI * 2, dist = 24 + r.nextDouble() * 24;
                int x = (int) (p.getX() + Math.cos(a) * dist), z = (int) (p.getZ() + Math.sin(a) * dist);
                int y = surface(L, x, z);
                BlockPos at = new BlockPos(x, y, z);
                if (y < MotionPlan.GROUND - 2 || y > MotionPlan.GROUND + 40 || !open(L, at)) {
                    if (debugSpawns) BackroomsMod.LOGGER.info("[spawn-debug] no: y {} at {} {}/{}/{}", y, at.toShortString(), L.getBlockState(at), L.getBlockState(at.above()), L.getBlockState(at.above(2)));
                    continue;
                }
                AnimationEntity e = Level94Entities.ANIMATION.create(L, EntitySpawnReason.NATURAL);
                if (e == null) return;
                e.snapTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360, 0);
                e.setVariant(r.nextInt(AnimationEntity.VARIANTS));
                boolean added = L.addFreshEntity(e);
                if (debugSpawns) BackroomsMod.LOGGER.info("[spawn-debug] spawned at {} added {} removed {}", at.toShortString(), added, e.isRemoved());
                L.sendParticles(ParticleTypes.SMOKE, x + 0.5, y + 1, z + 0.5, 10, 0.3, 0.6, 0.3, 0.01);
                break;
            }
        }
    }

    /** Rarer night things, out of sight: Male Deathmoths (in the air) and Smilers (in the dark), rarely and not many. */
    public static void spawnRare(ServerLevel L) {
        RandomSource r = L.getRandom();
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            boolean moth = r.nextInt(MOTH_ODDS) == 0, smiler = !moth && r.nextInt(SMILER_ODDS) == 0;
            if (!moth && !smiler) continue;
            if (moth && L.getEntitiesOfClass(DeathmothEntity.class, p.getBoundingBox().inflate(64)).size() >= 2) continue;
            if (smiler && !L.getEntitiesOfClass(net.lal.backrooms.level1.SmilerEntity.class, p.getBoundingBox().inflate(64)).isEmpty()) continue;
            for (int t = 0; t < 10; t++) {
                double a = r.nextDouble() * Math.PI * 2, dist = 28 + r.nextDouble() * 20;
                int x = (int) (p.getX() + Math.cos(a) * dist), z = (int) (p.getZ() + Math.sin(a) * dist);
                int y = surface(L, x, z);
                BlockPos at = new BlockPos(x, y, z);
                if (y < MotionPlan.GROUND - 2 || y > MotionPlan.GROUND + 40 || !open(L, at)) continue;
                if (moth) {
                    DeathmothEntity e = Level94Entities.DEATHMOTH.create(L, EntitySpawnReason.NATURAL);
                    if (e == null) return;
                    e.snapTo(x + 0.5, y + 4, z + 0.5, r.nextFloat() * 360, 0);
                    L.addFreshEntity(e);
                } else {
                    if (net.lal.backrooms.lights.Lights.at(L, at) > 3) continue;      // in the dark only
                    var e = net.lal.backrooms.level1.Level1Entities.SMILER.create(L, EntitySpawnReason.NATURAL);
                    if (e == null) return;
                    e.snapTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360, 0);
                    L.addFreshEntity(e);
                }
                break;
            }
        }
    }

    /** Open ground: land, a road or a path underfoot (not a roof, not the glass), and room to stand on it. */
    private static boolean open(ServerLevel L, BlockPos at) {
        if (!(L.getBlockState(at.below()).getBlock() instanceof MotionBlocks.Layer)) return false;
        for (int k = 0; k < 3; k++) if (!L.getBlockState(at.above(k)).getCollisionShape(L, at.above(k)).isEmpty()) return false;
        return true;
    }

    /** Where you'd stand in a column: the first open block over the ground or whatever's on it, looking down from above the tallest hill. Trees are looked through. */
    public static int surface(ServerLevel L, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
        for (int y = MotionPlan.GROUND + 60; y >= 1; y--) {
            p.setY(y);
            BlockState st = L.getBlockState(p);
            if (!st.isAir() && st.getBlock() != MotionBlocks.LEAVES && st.getBlock() != MotionBlocks.LEAVES_PALE && !st.getCollisionShape(L, p).isEmpty()) return y + 1;
        }
        return MotionPlan.GROUND;
    }

    /** For tests and the curious: the clock. */
    public static String debug(ServerLevel L) {
        return "clock " + L.getDefaultClockTime() + " night " + isNight(L) + " game " + L.getGameTime() + " wasNight " + wasNight + " players " + L.players().size();
    }

    public static void clear() {
        MountainFade.reset();
        Level94Weather.reset();
        Level94Trial.reset();
        wasNight = null;
    }

    // ------------------------------------------------------------------ the new Motion, in an old world

    private static final String TAG = "backrooms_motion_2", NEW = "remodel", REBUILT = "rebuilt";
    /** Test hook: how many files the once-only rebuild took away. */
    public static int rebuilt;

    public static void init() {
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "motion"), MotionGen.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(Level94::rebuildOnce);
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
            ServerPlayer p = h.getPlayer();
            if (p.level().dimension() != KEY || p.entityTags().contains(TAG) || !Data.get((ServerLevel) p.level()).entries.contains(REBUILT)) return;
            server.execute(() -> enter(p));                                      // you went to sleep in the old one: it isn't there any more
        });
    }

    /** [ANSWER 27 Dec] An old world's Motion is cleared once, before anyone's in it, and comes back as the new one. Nothing else is touched. */
    public static void rebuildOnce(MinecraftServer server) {
        ServerLevel L = level(server);
        if (L == null) return;
        Data d = Data.get(L);
        Path root = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(KEY, server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT));
        if (d.entries.contains(NEW) && !(d.fresh && hasGround(root))) {
            if (d.fresh) d.setDirty();
            return;
        }
        if (L.getChunkSource().getLoadedChunksCount() > 0) {
            BackroomsMod.LOGGER.warn("Motion is in use: it will be rebuilt the next time this world is opened");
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
                BackroomsMod.LOGGER.warn("Couldn't clear the old Motion: {}", dir, e);
                return;
            }
        }
        net.lal.backrooms.Landmarks.forget(server, KEY.identifier().toString());
        d.entries.clear();
        d.entries.add(NEW);
        d.entries.add(REBUILT);
        d.setDirty();
        rebuilt = n;
        BackroomsMod.LOGGER.info("Motion was rebuilt ({} old files cleared)", n);
    }

    private static boolean hasGround(Path root) {
        try (var files = Files.list(root.resolve("region"))) {
            return files.anyMatch(f -> f.getFileName().toString().endsWith(".mca"));
        } catch (java.io.IOException e) {
            return false;
        }
    }

    /** Test hook: makes this world look like one from before the remodel. */
    public static void pretendOld(ServerLevel L) {
        Data d = Data.get(L);
        d.entries.clear();
        d.entries.add("built");
        d.entries.add("motion");
        d.setDirty();
    }

    /** Saved with Motion: whether this world has the new one. (Before the remodel it listed what had been built.) */
    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level94"), Data::new, CODEC, null);
        private final List<String> entries;
        /** Made just now, not read from the save. */
        private boolean fresh;

        public Data() {
            this(List.of(NEW));
            fresh = true;
        }

        private Data(List<String> e) { entries = new ArrayList<>(e); }

        public static Data get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }
    }
}
