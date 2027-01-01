package net.lal.backrooms.bacteria;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.momo.ai.LurkPointFinder;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * Brings The Bacteria to players standing in Level 0 (generated backrooms only; never
 * the poolrooms below them). It always appears out of sight, with room for its height,
 * and immediately starts coming for the player. Cooldowns are kept in memory only.
 */
public final class BacteriaSpawner {
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private BacteriaSpawner() {}

    public static void tick(ServerLevel level) {
        BacteriaConfig cfg = BacteriaConfig.get();
        long now = level.getGameTime();
        int interval = Math.max(20, cfg.spawnCheckIntervalTicks);
        for (ServerPlayer player : level.players()) {
            if ((now + (player.getUUID().hashCode() >>> 3 & 0x7fff) + interval / 2) % interval != 0) continue;
            if (player.isSpectator() || player.isCreative() || !lives(level, player)) continue;   // never in the poolrooms
            if (now - LAST.getOrDefault(player.getUUID(), Long.MIN_VALUE / 2) < cfg.cooldownTicks) continue;
            if (level.getRandom().nextDouble() >= cfg.spawnChance) continue;
            if (spawnFor(level, player) != null) LAST.put(player.getUUID(), now);
        }
    }

    /** Where they live: Level 0 itself. Momo counts the Office Floors and Pipe Dreams as hers too; they don't. */
    public static boolean lives(ServerLevel level, ServerPlayer player) {
        return !net.lal.backrooms.pipes.PipeDreams.in(level) && !net.lal.backrooms.offices.Offices.in(level, player.getY()) && MomoSpawner.inBackrooms(level, player);
    }

    /** Room for something three blocks tall. */
    static boolean roomy(ServerLevel level, BlockPos feet) {
        for (int dy = 0; dy < 3; dy++)
            if (!level.getBlockState(feet.above(dy)).getCollisionShape(level, feet.above(dy)).isEmpty()) return false;
        return true;
    }

    public static BacteriaEntity spawnFor(ServerLevel level, ServerPlayer player) {
        return spawnFor(level, player, false);
    }

    /**
     * Spawns one out of the player's sight, far away (at least the configured minimum): it walks in
     * as if it had wandered this way, or, with {@code hunt}, comes straight for them (the op shortcut).
     */
    public static BacteriaEntity spawnFor(ServerLevel level, ServerPlayer player, boolean hunt) {
        BacteriaConfig cfg = BacteriaConfig.get();
        List<? extends BacteriaEntity> active = level.getEntities(BacteriaEntities.BACTERIA, e -> e.isAlive());
        if (active.size() >= cfg.maxActive) return null;
        RandomSource r = level.getRandom();
        BlockPos at = null;
        if (!hunt && cfg.nests && r.nextDouble() < cfg.nestSpawnChance) {                  // out of a nest, if one is far enough and unseen
            for (BlockPos n : BacteriaNests.get(level).all()) {
                double d = Math.sqrt(n.distSqr(player.blockPosition()));
                if (d < cfg.minSpawnDistance || d > cfg.maxSpawnDistance + 32 || !roomy(level, n)) continue;
                if (PlayerObservation.couldSee(player, Vec3.atBottomCenterOf(n).add(0, 2.5, 0), 80)) continue;
                if (FootRoute.reaches(level, player, n, FootRoute.STAND)) { at = n; break; }
            }
        }
        for (int tries = 0; tries < 10 && at == null; tries++) {
            BlockPos p = LurkPointFinder.find(level, player, player.position(), cfg.minSpawnDistance, cfg.maxSpawnDistance,
                    LurkPointFinder.Visibility.HIDDEN, null, r);
            // only somewhere it could actually walk to them from (it can't fit 2-high doorways)
            if (p != null && roomy(level, p) && FootRoute.reaches(level, player, p, FootRoute.STAND)) at = p;
        }
        if (at == null) at = FootRoute.hiddenWalkable(level, player, (int) cfg.minSpawnDistance, (int) cfg.maxSpawnDistance + 16, FootRoute.STAND, cfg.minSpawnDistance, r);
        if (at == null) return null;
        Vec3 pos = Vec3.atBottomCenterOf(at);
        if (PlayerObservation.couldSee(player, pos.add(0, 2.5, 0), 80)) return null;
        BacteriaEntity b = BacteriaEntities.BACTERIA.create(level, EntitySpawnReason.EVENT);
        if (b == null) return null;
        float yaw = (float) (Math.toDegrees(Math.atan2(player.getZ() - pos.z, player.getX() - pos.x)) - 90);
        b.snapTo(pos.x, pos.y, pos.z, yaw, 0);
        level.addFreshEntity(b);
        if (hunt) b.hunt(player); else b.brain.walkIn(player.position());
        return b;
    }

    public static void clear() {
        LAST.clear();
    }
}
