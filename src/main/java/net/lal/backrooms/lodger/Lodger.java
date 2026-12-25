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
        LodgerConfig cfg = LodgerConfig.get();
        if (!cfg.enabled) return;
        long now = L.getGameTime();
        if (now % 40 != 0) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.isCreative() || net.lal.backrooms.Strata.at(p.getY()) != net.lal.backrooms.Strata.LEVEL0 && net.lal.backrooms.Strata.at(p.getY()) != net.lal.backrooms.Strata.OFFICES) continue;      // in Level 0's ceilings, not the layers under it
            Long next = NEXT.get(p.getUUID());
            if (next == null) { NEXT.put(p.getUUID(), now + minutes(p, cfg.firstMinMinutes, cfg.firstMaxMinutes)); continue; }
            if (now < next) continue;
            // it goes for the player who is alone: if someone is right beside them, mostly it waits
            boolean company = false;
            for (ServerPlayer q : L.players()) if (q != p && !q.isSpectator() && q.distanceToSqr(p) < 100) company = true;
            if (company && p.getRandom().nextInt(4) != 0) { NEXT.put(p.getUUID(), now + 1200); continue; }
            NEXT.put(p.getUUID(), now + minutes(p, cfg.minMinutes, cfg.maxMinutes));
            summon(L, p);
        }
    }

    private static long minutes(ServerPlayer p, double lo, double hi) {
        return (long) ((lo + p.getRandom().nextDouble() * Math.max(0, hi - lo)) * 1200);
    }

    /** Called when it has been driven off: it stays away from this player for a good while. */
    public static void drivenOff(ServerLevel L, java.util.UUID player) {
        LodgerConfig cfg = LodgerConfig.get();
        var p = L.getPlayerByUUID(player);
        double m = cfg.awayMinMinutes + (p == null ? 0.5 : p.getRandom().nextDouble()) * Math.max(0, cfg.awayMaxMinutes - cfg.awayMinMinutes);
        NEXT.put(player, L.getGameTime() + (long) (m * 1200));
    }

    public static LodgerEntity summon(ServerLevel L, ServerPlayer p) {
        if (!L.getEntitiesOfClass(LodgerEntity.class, new AABB(p.blockPosition()).inflate(64)).isEmpty()) return null;
        for (int tries = 0; tries < 60; tries++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2;
            double rr = tries < 30 ? LodgerConfig.get().followDistance : 4 + p.getRandom().nextInt(6);
            double x = p.getX() + Math.cos(a) * rr, z = p.getZ() + Math.sin(a) * rr;
            LodgerEntity e = LodgerEntities.LODGER.create(L, net.minecraft.world.entity.EntitySpawnReason.EVENT);
            if (e == null) return null;
            e.setTarget(p);
            e.setState(LodgerEntity.STALK);
            e.setPos(x, p.getEyeY(), z);
            double c = LodgerEntity.ceilingAt(L, x, z, p.getEyeY());
            if (Double.isNaN(c)) { noCeil++; continue; }
            e.setPos(x, c - e.getBbHeight(), z);
            if (Double.isNaN(e.ceilingFor(x, z))) { noCeil++; continue; }
            if (!L.noCollision(e, e.getBoundingBox())) { blocked++; continue; }
            L.addFreshEntity(e);
            summoned++;
            return e;
        }
        return null;
    }

    private Lodger() {}
}
