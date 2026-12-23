package net.lal.backrooms.level94;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Level0Dimension;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

/**
 * Motion (Level 94): endless round, mown hills with little houses on top and roads winding between
 * them, all looking hand-made; reached through the odd mint-green door found (rarely) in Level 0's
 * walls. By day it's safe: no entities at all, and the siren poles and water towers play a happy,
 * cartoony tune now and then. At nightfall the music stops for good with one long wail, and the
 * Animations come out: they wander the dark roads, and if one sees you it comes at you, fast. At
 * sunrise they're gone again. The land is built a cell at a time around wherever anyone is.
 */
public final class Level94 {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level94"));
    /** "dimension|x|y|z": where you came through the door from, to go back to. */
    public static final AttachmentType<String> CAME_FROM = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level94_came_from"), b -> b.persistent(Codec.STRING));

    /** Ticks between the tunes, by day (a tune lasts about half a minute). */
    public static final int TUNE_MIN = 1800, TUNE_MAX = 4200, TUNE_LENGTH = 640;
    /** How many Animations can be out at once, in all, and near any one player. */
    public static final int MAX_ANIMATIONS = 12, MAX_NEAR = 4;
    /** 1 in this many chances every two seconds of night, per player, for a Male Deathmoth or a Smiler ([DEFAULT]: rare). */
    public static final int MOTH_ODDS = 150, SMILER_ODDS = 300;
    /** Test hooks. */
    public static volatile boolean noSpawns, noMusic, debugSpawns;

    private static long nextTune = -1, tuneEnds;
    /** The land being built, a cell at a time, around wherever anyone is. */
    private static Level94Town building;
    /** Test hook: no building in the background. */
    public static volatile boolean pauseBuilding;
    /** Cells are built this many cells out from anyone (so about 240 blocks ahead of you). */
    public static final int BUILD_RADIUS = 2;

    /** The builder. */
    public static Level94Town builder(ServerLevel L) {
        if (building == null || building.level() != L) building = new Level94Town(L, L.getSeed() ^ 0x94L);
        return building;
    }

    /** Test hook: builds every cell within this many cells of (x, z) now. */
    public static Level94Town buildAround(ServerLevel L, int x, int z, int radius) {
        Level94Town t = builder(L);
        Data d = Data.get(L);
        int ci = Level94Town.cellOf(x), cj = Level94Town.cellOf(z);
        for (int i = ci - radius; i <= ci + radius; i++)
            for (int j = cj - radius; j <= cj + radius; j++)
                if (!d.hasCell(i, j)) {
                    t.buildCell(i, j);
                    d.addCell(i, j);
                }
        drain(t, d);
        return t;
    }

    private static void drain(Level94Town t, Data d) {
        for (BlockPos c : t.cellars) d.addCellar(c);
        for (BlockPos c : t.sirens) d.addSiren(c);
        t.cellars.clear();
        t.sirens.clear();
    }

    /** The nearest unbuilt cell to anyone, within reach; null if they're all built. */
    private static int[] nextCell(ServerLevel L, Data d) {
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (ServerPlayer p : L.players()) {
            int ci = Level94Town.cellOf(p.getX()), cj = Level94Town.cellOf(p.getZ());
            for (int i = ci - BUILD_RADIUS; i <= ci + BUILD_RADIUS; i++)
                for (int j = cj - BUILD_RADIUS; j <= cj + BUILD_RADIUS; j++) {
                    if (d.hasCell(i, j)) continue;
                    double dx = (i + 0.5) * Level94Town.CELL - p.getX(), dz = (j + 0.5) * Level94Town.CELL - p.getZ();
                    double dist = dx * dx + dz * dz;
                    if (dist < bd) { bd = dist; best = new int[]{i, j}; }
                }
        }
        return best;
    }
    private static Boolean wasNight;
    /** Test hook: how many tunes have started. */
    public static int tunesPlayed;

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
                case 1 -> { if (net.lal.backrooms.level1.Level1.enter(player)) return; }
                case 2 -> { if (net.lal.backrooms.pools.Poolrooms.enter(player)) return; }
                default -> { }
            }
            leave(player);
            return;
        }
        Direction out = state.getValue(DecorBlock.FACING);
        BlockPos front = door.relative(out);
        player.setAttached(CAME_FROM, level.dimension().identifier() + "|" + front.getX() + "|" + front.getY() + "|" + front.getZ() + "|" + (int) out.toYRot());
        enter(player);
    }

    /** Into Level 94, in front of the door on the square (the town is built the first time). */
    public static boolean enter(ServerPlayer player) {
        ServerLevel L = level(player.level().getServer());
        if (L == null) {
            player.sendOverlayMessage(Component.literal("The door opens onto a painted wall."));
            return false;
        }
        Data d = Data.get(L);
        Level94Town t = builder(L);
        if (!d.built()) {
            long t0 = System.nanoTime();
            d.setBuilt(t.town());
            for (int i = -1; i <= 0; i++)                                      // the four cells round the plaza, before you arrive
                for (int j = -1; j <= 0; j++) {
                    t.buildCell(i, j);
                    d.addCell(i, j);
                }
            drain(t, d);
            BackroomsMod.LOGGER.info("Motion: built round the plaza in {} ms; the rest goes up around you as you go",
                    (System.nanoTime() - t0) / 1_000_000);
        }
        BlockPos at = d.spawn();
        L.playSound(null, at, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 1.2f);
        BackroomsDims.send(player, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, -45);   // facing the fountain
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
        Data d = Data.get(L);
        if (!d.built()) return;
        long now = L.getGameTime();
        // the land goes up around you, a cell at a time, a little every tick
        if (!pauseBuilding) {
            Level94Town t = builder(L);
            if (!t.busy()) {
                int[] c = nextCell(L, d);
                if (c != null && net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.cell(c[0], c[1], Level94Town.CELL))) t.startCell(c[0], c[1]);
            }
            if (t.busy()) {
                int[] c = t.current();
                if (t.run(12_000_000L)) {
                    d.addCell(c[0], c[1]);
                    drain(t, d);
                }
            }
        }
        Level94Town pit = builder(L);
        int[] cc = pit.castleCenter();
        MountainFade.tick(L, cc[0], cc[1]);
        int[] pc = pit.pitCenter();
        for (ServerPlayer p : new java.util.ArrayList<>(L.players()))
            if (!p.isSpectator() && p.getY() < Level94Town.GROUND - 4 && Math.hypot(p.getX() - (pc[0] + 0.5), p.getZ() - (pc[1] + 0.5)) < Level94Town.PIT_TUBE - 0.5 && d.hasCell(Level94Town.PIT_I, Level94Town.PIT_J)) {
                p.fallDistance = 0;
                net.lal.backrooms.dreamworld.Dreamworld.enter(p);
            }
        boolean night = isNight(L);
        if (wasNight != null && night != wasNight) {
            if (night) dusk(L, d);
            else dawn(L);
        }
        wasNight = night;
        Level94Trial.tick(L);
        Level94Weather.tick(L);
        if (now % 20 == 0 && d.hasCell(Level94Town.CASTLE_I, Level94Town.CASTLE_J)) castleGate(L, cc, night);
        if (!night) {
            if (nextTune < 0) nextTune = now + 200;
            if (now >= nextTune && !noMusic) {
                for (BlockPos p : d.sirens())                                   // the poles anyone can hear
                    if (L.getNearestPlayer(p.getX(), p.getY(), p.getZ(), 120, false) != null)
                        L.playSound(null, p.above(2), Level94Sounds.SIREN_TUNE, SoundSource.RECORDS, 5.0f, 1.0f);
                tuneEnds = now + TUNE_LENGTH;
                nextTune = tuneEnds + TUNE_MIN + L.getRandom().nextInt(TUNE_MAX - TUNE_MIN);
                tunesPlayed++;
            }
        } else if (!noSpawns && now % 40 == 0) {
            spawnAnimations(L);
            spawnRare(L);
        }
    }

    /** The Animated King sits before his throne; one of him, always, once someone is near. */
    private static void keepKing(ServerLevel L, int[] cc) {
        BlockPos at = new BlockPos(cc[0], Level94Town.GROUND + Level94Town.CONE_H, cc[1] - 2);
        if (!L.isLoaded(at) || L.getNearestPlayer(at.getX(), at.getY(), at.getZ(), 40, false) == null) return;
        if (!L.getEntitiesOfClass(KingEntity.class, new net.minecraft.world.phys.AABB(at).inflate(12)).isEmpty()) return;
        KingEntity k = Level94Entities.KING.create(L, EntitySpawnReason.NATURAL);
        if (k == null) return;
        k.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        k.setYRot(0);
        L.addFreshEntity(k);
    }

    /** The castle's gate: iron bars across the way in by day, open at night; two Robo-Men keep it by day and stand down at night. */
    private static void castleGate(ServerLevel L, int[] cc, boolean night) {
        int gx = cc[0] + 3, gz = cc[1] + Level94Town.CONE_R - 2;
        BlockPos g = new BlockPos(gx, Level94Town.GROUND, gz);
        if (!L.isLoaded(g)) return;
        net.minecraft.world.level.block.state.BlockState want = night ? Blocks.AIR.defaultBlockState() : Level94Blocks.GATE_BARS.defaultBlockState();
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos q = g.above(dy);
            net.minecraft.world.level.block.state.BlockState cur = L.getBlockState(q);
            if (night ? cur.is(Level94Blocks.GATE_BARS) : cur.isAir()) L.setBlock(q, want, 3);
        }
        keepKing(L, cc);
        BlockPos post = new BlockPos(gx, Level94Town.GROUND, gz + 5);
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

    /** Nightfall: one long wail from the poles, the music stops, and the Animations start to come out. */
    private static void dusk(ServerLevel L, Data d) {
        for (ServerPlayer p : L.players()) p.connection.send(new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(Level94Sounds.SIREN_TUNE.location(), SoundSource.RECORDS));
        for (BlockPos p : d.sirens())
            if (L.getNearestPlayer(p.getX(), p.getY(), p.getZ(), 160, false) != null)
                L.playSound(null, p.above(2), Level94Sounds.DUSK_SIREN, SoundSource.AMBIENT, 5.0f, 1.0f);
        for (ServerPlayer p : L.players()) p.sendOverlayMessage(Component.literal("The music stops. Something giggles, far off. Get inside."));
        nextTune = -1;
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
                if (y < Level94Town.GROUND - 2 || y > Level94Town.GROUND + 40 || !L.getBlockState(at).isAir() || !L.getBlockState(at.above()).isAir()
                        || !L.getBlockState(at.above(2)).isAir()) {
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
                if (y < Level94Town.GROUND - 2 || y > Level94Town.GROUND + 40 || !L.getBlockState(at).isAir() || !L.getBlockState(at.above()).isAir() || !L.getBlockState(at.above(2)).isAir()) continue;
                if (moth) {
                    DeathmothEntity e = Level94Entities.DEATHMOTH.create(L, EntitySpawnReason.NATURAL);
                    if (e == null) return;
                    e.snapTo(x + 0.5, y + 4, z + 0.5, r.nextFloat() * 360, 0);
                    L.addFreshEntity(e);
                } else {
                    if (L.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, at) > 3) continue;      // in the dark only
                    var e = net.lal.backrooms.level1.Level1Entities.SMILER.create(L, EntitySpawnReason.NATURAL);
                    if (e == null) return;
                    e.snapTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360, 0);
                    L.addFreshEntity(e);
                }
                break;
            }
        }
    }

    /**
     * Where you'd stand in a column: the first open block over the ground, looking down from well
     * above the tallest hill. (Not the height map: Motion's ground is laid down over the old flat
     * world's, and the height map doesn't always keep up.)
     */
    public static int surface(ServerLevel L, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, Level94Town.GROUND + 48, z);
        for (int y = Level94Town.GROUND + 48; y >= Level94Town.GROUND - 4; y--) {
            p.setY(y);
            BlockState st = L.getBlockState(p);
            if (!st.isAir() && !st.is(Level94Blocks.LEAVES) && !st.getCollisionShape(L, p).isEmpty()) return y + 1;
        }
        return Level94Town.GROUND;
    }

    /** For tests and the curious: the clock and the music's schedule. */
    public static String debug(ServerLevel L) {
        return "clock " + L.getDefaultClockTime() + " night " + isNight(L) + " game " + L.getGameTime() + " nextTune " + nextTune + " wasNight " + wasNight
                + " built " + Data.get(L).built() + " cells " + Data.get(L).cellCount() + " players " + L.players().size();
    }

    public static void clear() {
        MountainFade.reset();
        Level94Weather.reset();
        Level94Trial.reset();
        building = null;
        nextTune = -1;
        tuneEnds = 0;
        wasNight = null;
    }

    // ------------------------------------------------------------------ what's been built

    /** Saved with Level 94: whether the town's built, where you arrive, where the siren poles are. */
    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.entries);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level94"), Data::new, CODEC, null);
        private final List<String> entries;

        public Data() {
            this(new ArrayList<>());
        }

        private Data(List<String> e) {
            entries = new ArrayList<>(e);
        }

        public static Data get(ServerLevel L) {
            return L.getDataStorage().computeIfAbsent(TYPE);
        }

        /** Built (as Motion: a world from before the remodel is built afresh, round the plaza). */
        public boolean built() {
            return entries.contains("built") && entries.contains("motion");
        }

        void setBuilt(Level94Town.Town t) {
            entries.clear();
            cells = null;
            entries.add("built");
            entries.add("motion");
            entries.add(enc("spawn", t.spawn()));
            entries.add(enc("door", t.door()));
            entries.add(enc("fountain", t.fountain()));
            entries.add(enc("castle", t.castle()));
            if (t.ladderFoot() != null) entries.add(enc("ladder", t.ladderFoot()));
            setDirty();
        }

        /** The cells built so far ("cell|i|j"), as a set for quick looking-up. */
        private java.util.Set<Long> cells;

        private java.util.Set<Long> cells() {
            if (cells == null) {
                cells = new java.util.HashSet<>();
                for (String e : entries)
                    if (e.startsWith("cell|")) {
                        String[] s = e.split("\\|");
                        cells.add(key(Integer.parseInt(s[1]), Integer.parseInt(s[2])));
                    }
            }
            return cells;
        }

        private static long key(int i, int j) {
            return ((long) i << 32) | (j & 0xffffffffL);
        }

        public boolean hasCell(int i, int j) {
            return cells().contains(key(i, j));
        }

        public int cellCount() {
            return cells().size();
        }

        void addCell(int i, int j) {
            if (cells().add(key(i, j))) {
                entries.add("cell|" + i + "|" + j);
                setDirty();
            }
        }

        void addSiren(BlockPos p) {
            String e = enc("siren", p);
            if (!entries.contains(e)) {
                entries.add(e);
                setDirty();
            }
        }

        private static String enc(String k, BlockPos p) {
            return k + "|" + p.getX() + "|" + p.getY() + "|" + p.getZ();
        }

        private List<BlockPos> all(String k) {
            List<BlockPos> out = new ArrayList<>();
            for (String e : entries)
                if (e.startsWith(k + "|")) {
                    String[] s = e.split("\\|");
                    out.add(new BlockPos(Integer.parseInt(s[1]), Integer.parseInt(s[2]), Integer.parseInt(s[3])));
                }
            return out;
        }

        public BlockPos spawn() {
            List<BlockPos> s = all("spawn");
            return s.isEmpty() ? new BlockPos(0, Level94Town.GROUND, 6) : s.getFirst();
        }

        public BlockPos door() {
            List<BlockPos> s = all("door");
            return s.isEmpty() ? null : s.getFirst();
        }

        public BlockPos fountain() {
            List<BlockPos> s = all("fountain");
            return s.isEmpty() ? BlockPos.ZERO : s.getFirst();
        }

        public BlockPos castle() {
            List<BlockPos> s = all("castle");
            return s.isEmpty() ? null : s.getFirst();
        }


        void addCellar(BlockPos p) {
            String e = enc("cellar", p);
            if (!entries.contains(e)) {
                entries.add(e);
                setDirty();
            }
        }

        public List<BlockPos> cellars() {
            return all("cellar");
        }

        public BlockPos ladderFoot() {
            List<BlockPos> s = all("ladder");
            return s.isEmpty() ? null : s.getFirst();
        }

        public List<BlockPos> sirens() {
            return all("siren");
        }
    }

    public static void init() {}
}
