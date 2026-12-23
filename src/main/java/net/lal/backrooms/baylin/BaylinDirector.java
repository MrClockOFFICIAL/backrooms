package net.lal.backrooms.baylin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

/**
 * Decides when Baylin turns up. Level 0 [ANSWER 12 Dec, replaces the earlier 1 in 10000]: each player has a timer that counts the time
 * they spend in Level 0 and goes off at a random point between 1 hour and 12 hours of it; Baylin then appears within {@link #MAX_DIST}
 * blocks of them and the timer is drawn again. The timer is saved with the player. The Clockwork Suburbs keep the old roll: every
 * {@link #EVERY} ticks each player there rolls 1 in {@link #SUBURBS_ONE_IN} [DEFAULT]. One Baylin at a time near a player.
 */
public final class BaylinDirector {
    public static final int EVERY = 200;
    public static int SUBURBS_ONE_IN = 1000;
    /** Level 0 play time before he comes: between one and twelve hours, in ticks. */
    public static final int MIN_TICKS = 20 * 3600, MAX_TICKS = 20 * 3600 * 12;
    public static final int MAX_DIST = 100;
    /** Saved per player: {time spent in Level 0, the time at which he comes}. */
    public static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<java.util.List<Integer>> TIMER = net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.createPersistent(
            net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "baylin_timer"), com.mojang.serialization.Codec.INT.listOf());
    /** Test hook. */
    public static int spawned;

    public static int draw(net.minecraft.util.RandomSource r) {
        return MIN_TICKS + r.nextInt(MAX_TICKS - MIN_TICKS + 1);
    }

    public static void level0(ServerLevel L) {
        if (L.getGameTime() % EVERY != 0) return;
        for (ServerPlayer p : L.players()) if (!p.isSpectator() && net.lal.backrooms.Strata.at(p.getY()) == net.lal.backrooms.Strata.LEVEL0) step(L, p);
    }

    /** One 10-second step of a player's Level 0 timer; true if he came. */
    public static boolean step(ServerLevel L, ServerPlayer p) {
        java.util.List<Integer> t = p.getAttached(TIMER);
        int spent = t == null ? 0 : t.get(0), target = t == null ? draw(p.getRandom()) : t.get(1);
        spent += EVERY;
        boolean came = false;
        if (spent >= target && summon(L, p) != null) {            // no floor yet: try again in 10 s
            came = true;
            spent = 0;
            target = draw(p.getRandom());
        }
        p.setAttached(TIMER, java.util.List.of(spent, target));
        return came;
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

    /** Puts one Baylin on open floor within {@link #MAX_DIST} blocks of the player (20 to 100), if there is one nearby. */
    public static BaylinEntity summon(ServerLevel L, ServerPlayer p) {
        if (!L.getEntitiesOfClass(BaylinEntity.class, new AABB(p.blockPosition()).inflate(96)).isEmpty()) return null;
        for (int t = 0; t < 300; t++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, d = 20 + p.getRandom().nextDouble() * (MAX_DIST - 20);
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
