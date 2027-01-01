package net.lal.backrooms.momo.spawn;

import java.util.List;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.momo.MomoApparition;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.LurkPointFinder;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.encounter.EncounterProgression;
import net.lal.backrooms.momo.encounter.EncounterTracker;
import net.lal.backrooms.momo.sound.MomoSoundDirector;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * Decides when and where Momo turns up. Runs once per level tick but only does work on
 * each player's spawn roll (every {@code spawnCheckIntervalTicks}, staggered per player)
 * and for due comebacks. She only ever appears to players standing inside generated
 * backrooms, preferably where several sections connect, never closer than
 * {@code minSpawnDistance}, never inside their field of view at close range, and never
 * twice in the same spot in a row.
 */
public final class MomoSpawner {
    private MomoSpawner() {}

    public static void tick(ServerLevel level) {
        MomoSoundDirector.tickQueue(level);
        net.lal.backrooms.fisher_mill.MomoDen.tick(level);
        long now = level.getGameTime();
        MomoConfig cfg = MomoConfig.get();
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;
        int interval = Math.max(20, cfg.spawnCheckIntervalTicks);

        for (ServerPlayer player : players) {
            boolean comebackCheck = now % 20 == 0;
            boolean rollCheck = (now + (player.getUUID().hashCode() & 0x7fff)) % interval == 0;
            if (!comebackCheck && !rollCheck) continue;
            boolean mill = net.lal.backrooms.fisher_mill.FisherMills.inMill(level, player);
            if (player.isSpectator() || !player.isAlive() || !(mill || inLayers(level, player) || inBackrooms(level, player))) continue;
            EncounterTracker tracker = EncounterTracker.get(level);

            if (comebackCheck) {
                EncounterTracker.Comeback c = tracker.dueComeback(player.getUUID(), now);
                if (c != null && hasRoomFor(level, player) && spawnMomo(level, player, c.state(), false) != null)
                    tracker.clearComeback(player.getUUID());
            }
            if (rollCheck) roll(level, player, tracker, now, level.getRandom(), mill);
            if (rollCheck && mill && net.lal.backrooms.fisher_mill.FisherMills.inBasement(level, player)) basementRoll(level, player, tracker, now, level.getRandom());
        }
    }

    /** Down in the mill basements, now and then (this chance a roll, at most once every {@link #TRAIL_COOLDOWN} ticks), she trails you at about {@link #TRAIL_DISTANCE} blocks. */
    public static final double TRAIL_CHANCE = 0.06, TRAIL_DISTANCE = 20;
    public static final int TRAIL_COOLDOWN = 7200;
    private static final java.util.Map<java.util.UUID, Long> lastTrail = new java.util.HashMap<>();

    private static void basementRoll(ServerLevel level, ServerPlayer player, EncounterTracker tracker, long now, RandomSource r) {
        Long last = lastTrail.get(player.getUUID());
        if (last != null && now - last < TRAIL_COOLDOWN) return;
        if (r.nextDouble() >= TRAIL_CHANCE || tracker.hasComeback(player.getUUID()) || !hasRoomFor(level, player)) return;
        if (trail(level, player) != null) lastTrail.put(player.getUUID(), now);
    }

    /** She turns up out of sight and trails the player at about {@link #TRAIL_DISTANCE} blocks (tests use this directly). */
    public static MomoEntity trail(ServerLevel level, ServerPlayer player) {
        MomoEntity m = spawnMomo(level, player, MomoState.STALKING, true);
        if (m != null) m.trail(TRAIL_DISTANCE);
        return m;
    }

    /** The Fisher Mill is hers: there she's likelier to turn up (per roll), and back sooner after each encounter. */
    public static final double FISHER_MILL_CHANCE = 1.6, FISHER_MILL_COOLDOWN = 0.75;
    /** In Level 0 (1.16) she's four times rarer than she was: a quarter the chance a roll, four times the wait after each encounter or sighting (about every 15 minutes). */
    public static double LEVEL0_CHANCE = 0.25, LEVEL0_COOLDOWN = 4;

    private static void roll(ServerLevel level, ServerPlayer player, EncounterTracker tracker, long now, RandomSource r, boolean mill) {
        if (net.lal.backrooms.shop.EndShops.lit(level, player.blockPosition())) return;                    // the shop, while its lights are on
        MomoConfig cfg = MomoConfig.get();
        boolean layers = inLayers(level, player);
        int connected = connectedSections(level, player);
        if (!mill && !layers && connected < cfg.minConnectedSections) return;
        // prefers large, interconnected backrooms: up to 1.5x as likely deep inside a big area
        double chance = layers ? cfg.spawnChance * LAYER_CHANCE : mill ? cfg.spawnChance * FISHER_MILL_CHANCE : cfg.spawnChance * Math.min(1.5, 0.6 + 0.15 * connected) * LEVEL0_CHANCE;
        chance *= net.lal.backrooms.momo.mind.Director.attention(level, player);
        if (net.lal.backrooms.pipes.PipeDreams.in(level)) chance *= net.lal.backrooms.pipes.PipeConfig.get().momo;     // groups mostly left alone; the one she's fixed on, more
        if (r.nextDouble() >= chance) return;
        EncounterTracker.Record rec = tracker.get(player.getUUID());
        if (tracker.hasComeback(player.getUUID())) return;
        if (r.nextDouble() < cfg.apparitionChance) {
            if (now - rec.lastApparition() >= (mill ? cfg.apparitionCooldownTicks : layers ? (long) (cfg.apparitionCooldownTicks * LAYER_COOLDOWN) : cfg.apparitionCooldownTicks * LEVEL0_COOLDOWN)) spawnApparition(level, player);
            return;
        }
        long cooldown = mill ? (long) (cfg.encounterCooldownTicks * FISHER_MILL_COOLDOWN) : layers ? (long) (cfg.encounterCooldownTicks * LAYER_COOLDOWN) : (long) (cfg.encounterCooldownTicks * LEVEL0_COOLDOWN);
        if (now - rec.lastEncounter() < cooldown || !hasRoomFor(level, player)) return;
        MomoState open = EncounterProgression.openingState(rec, r);
        if (open == MomoState.HUNTING && !net.lal.backrooms.momo.mind.Bonds.tempered(true, true, player, r)) open = MomoState.STALKING;    // someone she likes is followed instead, mostly
        spawnMomo(level, player, open, true);
    }

    /** Momo's rates in the Basement and Water Damage, under Level 0 (20 Dec, author: "increase momos spawn rate"; amount [DEFAULT]: as in the Fisher Mill, about 6 times Level 0's chance and its encounters 5 times sooner). */
    public static final double LAYER_CHANCE = 1.6, LAYER_COOLDOWN = 0.75;

    /** In the Level 0 dimension, down in the Basement or Water Damage (their floors are not Level 0 sections, so {@link #inBackrooms} does not know them). */
    public static boolean inLayers(ServerLevel level, ServerPlayer player) {
        if (!net.lal.backrooms.Strata.isLevel0Dim(level)) return false;
        int b = net.lal.backrooms.Strata.at(player.getBlockY());
        return b == net.lal.backrooms.Strata.BASEMENT || b == net.lal.backrooms.Strata.WATER;
    }

    /** Standing on the floor of a generated section. */
    public static boolean inBackrooms(ServerLevel level, ServerPlayer player) {
        if (net.lal.backrooms.pipes.PipeDreams.in(level)) return net.lal.backrooms.pipes.PipeConfig.get().momo > 0;           // (Pipe Dreams: as often as on Level 0 [ANSWER 25 Dec])
        if (net.lal.backrooms.offices.Offices.in(level, player.getY())) return true;                      // (the Office Floors: as on Level 0)
        BackroomsTiles tiles = BackroomsTiles.get(level);
        int tx = Math.floorDiv(player.getBlockX(), BackroomsGenerator.TILE), tz = Math.floorDiv(player.getBlockZ(), BackroomsGenerator.TILE);
        return tiles.floorAt(tx, tz, player.getY()) != null;
    }

    private static int connectedSections(ServerLevel level, ServerPlayer player) {
        if (net.lal.backrooms.offices.Offices.in(level, player.getY()) || net.lal.backrooms.pipes.PipeDreams.in(level)) return 9;
        BackroomsTiles tiles = BackroomsTiles.get(level);
        int tx = Math.floorDiv(player.getBlockX(), BackroomsGenerator.TILE), tz = Math.floorDiv(player.getBlockZ(), BackroomsGenerator.TILE);
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (tiles.has(tx + dx, tz + dz)) n++;
        return n;
    }

    /** Far enough off, and never popping into existence right in front of someone at close range. */
    private static boolean goodSpot(ServerPlayer player, BlockPos at, MomoConfig cfg) {
        if (at == null) return false;
        ServerLevel level = player.level();
        if (net.lal.backrooms.level1.halls.Bases.in(player) != null || net.lal.backrooms.level1.halls.Bases.in(level, at)) return false;                               // nor to anyone in a settlement
        if (net.lal.backrooms.fisher_mill.FisherMills.inMill(level, player) && !net.lal.backrooms.fisher_mill.FisherMills.get(level).inRoom(at)) return false;   // never on a roof, or between the walls
        Vec3 pos = Vec3.atBottomCenterOf(at);
        double d = pos.distanceTo(player.position());
        return d >= cfg.minSpawnDistance && !(d < 28 && PlayerObservation.inView(player, pos.add(0, 1.35, 0), 64));
    }

    /**
     * The mill is one big open floor with few hallways or doorways to lurk in: somewhere on
     * the player's floor 18-40 blocks off, out of view if possible, else at least far off.
     */
    private static BlockPos millSpot(ServerLevel level, ServerPlayer player, RandomSource r) {
        var mills = net.lal.backrooms.fisher_mill.FisherMills.get(level);
        BlockPos far = null;
        for (int i = 0; i < 80; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 18 + r.nextDouble() * 22;
            BlockPos p = BlockPos.containing(player.getX() + Math.cos(a) * d, player.getY(), player.getZ() + Math.sin(a) * d);
            if (!mills.inRoom(p)) continue;
            if (!level.getBlockState(p.below()).isSolidRender()) continue;
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                    || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                    || !level.getBlockState(p.above(2)).getCollisionShape(level, p.above(2)).isEmpty()) continue;
            Vec3 c = Vec3.atBottomCenterOf(p);
            if (!PlayerObservation.inView(player, c.add(0, 1.35, 0), 64)) return p;
            if (far == null && c.distanceTo(player.position()) >= 28) far = p;
        }
        return far;
    }

    /** At most {@code maxActiveMomo} in the level, and never two for the same player. */
    public static boolean hasRoomFor(ServerLevel level, ServerPlayer player) {
        List<? extends MomoEntity> active = level.getEntities(MomoEntities.MOMO, e -> e.isAlive());
        if (active.size() >= MomoConfig.get().maxActiveMomo) return false;
        for (MomoEntity m : active) if (player.equals(m.targetPlayer())) return false;
        return true;
    }

    /**
     * Brings Momo to this player in the given state. {@code countsAsEncounter} is false for
     * a comeback (it continues the previous encounter). Returns null if no spot was found.
     */
    public static MomoEntity spawnMomo(ServerLevel level, ServerPlayer player, MomoState state, boolean countsAsEncounter) {
        RandomSource r = level.getRandom();
        EncounterTracker tracker = EncounterTracker.get(level);
        EncounterTracker.Record rec = tracker.get(player.getUUID());
        MomoConfig cfg = MomoConfig.get();
        MomoConfig.Stage stage = EncounterProgression.stage(rec);
        BlockPos at = null;

        if (state == MomoState.OBSERVING) {
            // the far end of a hallway, ideally one the player isn't facing
            for (int i = 0; i < 3 && at == null; i++) {
                BlockPos end = LurkPointFinder.hallwayEnd(level, player, stage.observeMinDistance, stage.observeMaxDistance, r);
                if (end != null && !tracker.spawnedNear(player.getUUID(), end, 10)) at = end;
            }
            if (at == null)
                at = LurkPointFinder.find(level, player, player.position(), stage.observeMinDistance, stage.observeMaxDistance,
                        LurkPointFinder.Visibility.PEEK, null, r);
            if (at == null)   // no doorway to watch from: somewhere out of sight at the same distance
                at = LurkPointFinder.find(level, player, player.position(), stage.observeMinDistance, stage.observeMaxDistance,
                        LurkPointFinder.Visibility.HIDDEN, null, r);
        } else {
            at = LurkPointFinder.find(level, player, player.position(), Math.max(cfg.minSpawnDistance, 18), 30,
                    LurkPointFinder.Visibility.HIDDEN, null, r);
        }
        if (!goodSpot(player, at, cfg) && net.lal.backrooms.fisher_mill.FisherMills.inMill(level, player)) at = millSpot(level, player, r);
        if (!goodSpot(player, at, cfg)) return null;
        // never anywhere near a ward candle, nor near anyone sheltering by one
        if (net.lal.backrooms.fisher_mill.WardCandleBlock.wardNear(level, at) || net.lal.backrooms.fisher_mill.WardCandleBlock.wardNear(level, player.blockPosition())) return null;
        Vec3 pos = Vec3.atBottomCenterOf(at);

        MomoEntity momo = MomoEntities.MOMO.create(level, EntitySpawnReason.EVENT);
        if (momo == null) return null;
        float yaw = (float) (Math.toDegrees(Math.atan2(player.getZ() - pos.z, player.getX() - pos.x)) - 90);
        momo.snapTo(pos.x, pos.y, pos.z, yaw, 0);
        momo.setYHeadRot(yaw);
        level.addFreshEntity(momo);
        momo.begin(player, state);
        if (countsAsEncounter) tracker.startEncounter(player.getUUID(), at, level.getGameTime());
        return momo;
    }

    /** A false sighting at a distance, visible only to this player. */
    public static MomoApparition spawnApparition(ServerLevel level, ServerPlayer player) {
        RandomSource r = level.getRandom();
        BlockPos at = LurkPointFinder.hallwayEnd(level, player, 26, 45, r);
        if (at == null) at = LurkPointFinder.find(level, player, player.position(), 24, 40, LurkPointFinder.Visibility.PEEK, null, r);
        if (at == null && net.lal.backrooms.fisher_mill.FisherMills.inMill(level, player)) at = millSpot(level, player, r);
        if (at == null || net.lal.backrooms.fisher_mill.FisherMills.inMill(level, player) && !net.lal.backrooms.fisher_mill.FisherMills.get(level).inRoom(at)) return null;
        Vec3 pos = Vec3.atBottomCenterOf(at);
        if (PlayerObservation.inView(player, pos.add(0, 1.35, 0), 30)) return null;
        MomoApparition ghost = MomoEntities.MOMO_APPARITION.create(level, EntitySpawnReason.EVENT);
        if (ghost == null) return null;
        float yaw = (float) (Math.toDegrees(Math.atan2(player.getZ() - pos.z, player.getX() - pos.x)) - 90);
        ghost.snapTo(pos.x, pos.y, pos.z, yaw, 0);
        ghost.bind(player, 160 + r.nextInt(240), 14 + r.nextInt(6));
        ghost.syncState(MomoState.OBSERVING);
        level.addFreshEntity(ghost);
        EncounterTracker.get(level).noteApparition(player.getUUID(), level.getGameTime());
        return ghost;
    }
}
