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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

/**
 * The Dreamed Hills (Level 94): a little hand-made town, reached only through the odd mint-green door found (rarely)
 * in Level 0's walls. By day it's safe: no entities at all, and the siren poles play a happy,
 * cartoony tune now and then. At nightfall the music stops for good with one long wail from the
 * poles, and the Animations come out: they wander the dark streets, and if one sees you it comes
 * at you, fast. At sunrise they're gone again.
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
    /** Test hooks. */
    public static volatile boolean noSpawns, noMusic;

    private static long nextTune = -1, tuneEnds;
    /** The town being built, a little every tick, while anyone's there. */
    private static Level94Town building;
    /** Test hook: no building in the background. */
    public static volatile boolean pauseBuilding;

    /** The town's builder, picking up where it left off. */
    static Level94Town builder(ServerLevel L) {
        if (building == null) {
            building = new Level94Town(L, L.getSeed() ^ 0x94L);
            building.skipTo(Data.get(L).progress());
        }
        return building;
    }

    /** Test hook: builds the rest of the town now. */
    public static Level94Town finishBuilding(ServerLevel L) {
        Level94Town t = builder(L);
        t.runAll();
        Data.get(L).setProgress(t.done());
        for (BlockPos c : t.cellars) Data.get(L).addCellar(c);
        t.cellars.clear();
        return t;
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

    /** The odd door: into Level 94 from anywhere else; back out, from Level 94. */
    public static void useDoor(ServerLevel level, ServerPlayer player, BlockPos door, BlockState state) {
        if (level.dimension() == KEY) {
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
            t.runFirst();                                                       // the square and the streets round it, before you arrive
            d.setBuilt(t.town());
            d.setProgress(t.done());
            BackroomsMod.LOGGER.info("The Dreamed Hills (Level 94): built the middle of town in {} ms ({} of {} jobs; the rest goes up while you're there)",
                    (System.nanoTime() - t0) / 1_000_000, t.done(), t.total());
        }
        BlockPos at = d.spawn();
        L.playSound(null, at, SoundEvents.WOODEN_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 1.2f);
        BackroomsDims.send(player, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180);
        L.playSound(null, at, SoundEvents.WOODEN_DOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 1.2f);
        player.sendOverlayMessage(Component.literal(isNight(L)
                ? "The Dreamed Hills, under the stars. Everything's very still. Somewhere, something giggles."
                : "Sunshine, a little town, a fountain. Everything looks hand-made, like a toy. The Dreamed Hills."));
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
        // the rest of the town goes up while you're here, a little at a time
        if (!pauseBuilding && d.progress() >= 0 && !(building != null && building.finished())) {
            Level94Town t = builder(L);
            if (!t.finished()) {
                t.run(12_000_000L);
                for (BlockPos c : t.cellars) d.addCellar(c);
                t.cellars.clear();
                if (now % 20 == 0 || t.finished()) d.setProgress(t.done());
            }
        }
        boolean night = isNight(L);
        if (wasNight != null && night != wasNight) {
            if (night) dusk(L, d);
            else dawn(L);
        }
        wasNight = night;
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
        for (AnimationEntity a : L.getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(400))) a.fadeAway();
        for (ServerPlayer p : L.players()) p.sendOverlayMessage(Component.literal("The sun comes up over the hills. The town is quiet, and safe again."));
    }

    /** Somewhere out of sight, 24-48 blocks from a player, on open ground. */
    public static void spawnAnimations(ServerLevel L) {
        List<AnimationEntity> all = L.getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(400));
        if (all.size() >= MAX_ANIMATIONS) return;
        RandomSource r = L.getRandom();
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            long near = all.stream().filter(a -> a.distanceTo(p) < 64).count();
            if (near >= MAX_NEAR || r.nextInt(2) != 0) continue;
            for (int t = 0; t < 12; t++) {
                double a = r.nextDouble() * Math.PI * 2, dist = 24 + r.nextDouble() * 24;
                int x = (int) (p.getX() + Math.cos(a) * dist), z = (int) (p.getZ() + Math.sin(a) * dist);
                int y = L.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos at = new BlockPos(x, y, z);
                if (y < Level94Town.GROUND - 2 || y > Level94Town.GROUND + 40 || !L.getBlockState(at).isAir() || !L.getBlockState(at.above()).isAir()
                        || !L.getBlockState(at.above(2)).isAir()) continue;
                AnimationEntity e = Level94Entities.ANIMATION.create(L, EntitySpawnReason.NATURAL);
                if (e == null) return;
                e.snapTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360, 0);
                e.setVariant(r.nextInt(AnimationEntity.VARIANTS));
                L.addFreshEntity(e);
                L.sendParticles(ParticleTypes.SMOKE, x + 0.5, y + 1, z + 0.5, 10, 0.3, 0.6, 0.3, 0.01);
                break;
            }
        }
    }

    /** For tests and the curious: the clock and the music's schedule. */
    public static String debug(ServerLevel L) {
        return "clock " + L.getDefaultClockTime() + " night " + isNight(L) + " game " + L.getGameTime() + " nextTune " + nextTune + " wasNight " + wasNight
                + " built " + Data.get(L).built() + " players " + L.players().size();
    }

    public static void clear() {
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

        public boolean built() {
            return entries.contains("built");
        }

        void setBuilt(Level94Town.Town t) {
            int prog = progress();
            entries.clear();
            entries.add("built");
            entries.add("progress|" + prog);
            entries.add(enc("spawn", t.spawn()));
            entries.add(enc("door", t.door()));
            entries.add(enc("fountain", t.fountain()));
            entries.add(enc("castle", t.castle()));
            for (BlockPos p : t.sirens()) entries.add(enc("siren", p));
            if (t.ladderFoot() != null) entries.add(enc("ladder", t.ladderFoot()));
            setDirty();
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

        public int progress() {
            for (String e : entries) if (e.startsWith("progress|")) return Integer.parseInt(e.substring(9));
            return 0;
        }

        void setProgress(int n) {
            entries.removeIf(e -> e.startsWith("progress|"));
            entries.add("progress|" + n);
            setDirty();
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
