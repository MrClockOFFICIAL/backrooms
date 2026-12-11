package net.lal.backrooms.lodger;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Lodger's director (Level 0 only). Per player, once in about 8-15 minutes ([DEFAULT]; rarer is the author's usual wish) one
 * appears on the ceiling {@link LodgerEntity#KEEP} blocks off, unseen, and begins to follow. Never in Creative or Spectator.
 */
public final class Lodger {
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    /** Test hook: how many have been summoned. */
    public static int summoned, noCeil, blocked;

    public static void events(ServerLevel L) {
        long now = L.getGameTime();
        if (now % 40 != 0) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            Long next = NEXT.get(p.getUUID());
            if (next == null) { NEXT.put(p.getUUID(), now + 6000 + p.getRandom().nextInt(6000)); continue; }
            if (now < next) continue;
            NEXT.put(p.getUUID(), now + 9600 + p.getRandom().nextInt(8400));
            summon(L, p);
        }
    }

    public static LodgerEntity summon(ServerLevel L, ServerPlayer p) {
        if (!L.getEntitiesOfClass(LodgerEntity.class, new AABB(p.blockPosition()).inflate(64)).isEmpty()) return null;
        for (int tries = 0; tries < 60; tries++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            double rr = tries < 30 ? LodgerEntity.KEEP : 4 + p.getRandom().nextInt(6);
            double x = p.getX() + Math.cos(a) * rr, z = p.getZ() + Math.sin(a) * rr;
            LodgerEntity e = LodgerEntities.LODGER.create(L, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            if (e == null) return null;
            e.setPos(x, p.getEyeY(), z);
            e.setTarget(p);
            // find the ceiling above it
            net.minecraft.core.BlockPos.MutableBlockPos m = new net.minecraft.core.BlockPos.MutableBlockPos();
            int y0 = (int) Math.floor(p.getEyeY());
            Double c = null;
            for (int dy = 0; dy <= 8 && c == null; dy++) {
                m.set(Math.floor(x), y0 + dy, Math.floor(z));
                if (!L.getBlockState(m).getCollisionShape(L, m).isEmpty()) c = (double) (y0 + dy);
            }
            if (c == null) { noCeil++; continue; }
            e.setPos(x, c - e.getBbHeight(), z);
            if (!L.noCollision(e, e.getBoundingBox())) { blocked++; continue; }
            e.setState(0);
            L.addFreshEntity(e);
            summoned++;
            return e;
        }
        return null;
    }

    private Lodger() {}
}
