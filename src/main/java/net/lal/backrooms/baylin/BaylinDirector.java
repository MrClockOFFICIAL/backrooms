package net.lal.backrooms.baylin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

/**
 * Decides when Baylin turns up. Every {@link #EVERY} ticks (10 s) each player in Level 0 rolls 1 in {@link #LEVEL0_ONE_IN}, and each
 * player in the Clockwork Suburbs 1 in {@link #SUBURBS_ONE_IN}. [DEFAULT] The author gave "1 in 10000 in Level 0" and "more likely in the
 * suburbs", chose a per-player timer, but no number for the suburbs. One Baylin at a time near a player.
 */
public final class BaylinDirector {
    public static final int EVERY = 200;
    public static int LEVEL0_ONE_IN = 10000, SUBURBS_ONE_IN = 1000;
    /** Test hook. */
    public static int spawned;

    public static void level0(ServerLevel L) {
        roll(L, LEVEL0_ONE_IN, false);
    }

    public static void suburbs(ServerLevel L) {
        roll(L, SUBURBS_ONE_IN, true);
    }

    private static void roll(ServerLevel L, int oneIn, boolean suburbs) {
        if (L.getGameTime() % EVERY != 0) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            if (suburbs && p.getY() < net.lal.backrooms.clock.Suburb.GROUND - 4) continue;       // not down in the tunnels
            if (p.getRandom().nextInt(Math.max(1, oneIn)) != 0) continue;
            summon(L, p);
        }
    }

    /** Puts one Baylin on open floor 14 to 30 blocks from the player, if there is one nearby. */
    public static BaylinEntity summon(ServerLevel L, ServerPlayer p) {
        if (!L.getEntitiesOfClass(BaylinEntity.class, new AABB(p.blockPosition()).inflate(96)).isEmpty()) return null;
        for (int t = 0; t < 80; t++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, d = 14 + p.getRandom().nextDouble() * 16;
            int x = (int) Math.floor(p.getX() + Math.cos(a) * d), z = (int) Math.floor(p.getZ() + Math.sin(a) * d);
            for (int dy = 3; dy >= -3; dy--) {
                BlockPos at = new BlockPos(x, (int) Math.floor(p.getY()) + dy, z);
                if (!L.hasChunkAt(at)) continue;
                if (L.getBlockState(at.below()).getCollisionShape(L, at.below()).isEmpty()) continue;
                BaylinEntity e = BaylinEntities.BAYLIN.create(L, EntitySpawnReason.EVENT);
                if (e == null) return null;
                e.setPos(x + 0.5, at.getY(), z + 0.5);
                if (!L.noCollision(e, e.getBoundingBox())) continue;
                e.setYRot(p.getRandom().nextFloat() * 360f);
                L.addFreshEntity(e);
                spawned++;
                return e;
            }
        }
        return null;
    }

    private BaylinDirector() {}
}
