package net.lal.backrooms.clock;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Momo in the clock town. Only if she was hunting you when you went through the crack does she come after you [ANSWER 29 Dec]: the residents run
 * from her, and the police and soldiers shoot. She is gone when you go back.
 */
public final class ClockVisitors {
    private record Pending(Entity e, UUID owner, long at) {}
    private static final Map<UUID, UUID> visitors = new HashMap<>();   // visitor entity -> the player it followed
    public static final double FOLLOW_RANGE = 40, FLEE_RANGE = 40;

    private ClockVisitors() {}

    /** No longer one to send back. */
    static void forget(UUID id) {
        visitors.remove(id);
    }

    /** The player stepped through a crack into the suburbs: whatever was hunting them follows. */
    public static void onEnter(ServerPlayer p, ServerLevel from) {
        long now = from.getGameTime();
        List<Pending> followers = new ArrayList<>();
        for (MomoEntity m : from.getEntitiesOfClass(MomoEntity.class, p.getBoundingBox().inflate(FOLLOW_RANGE)))
            if (m.isAlive() && p.equals(m.targetPlayer()) && m.brainState() == MomoState.HUNTING) followers.add(new Pending(m, p.getUUID(), now));
        ServerLevel L = ClockDimension.level(from.getServer());
        if (L != null) for (Pending pd : followers) arrive(L, pd);
    }

    /** The player went back: Momo is gone, Oosna returns to where they came out. */
    public static void onLeave(ServerPlayer p, ServerLevel to, BlockPos spot) {
        ServerLevel L = ClockDimension.level(to.getServer());
        if (L == null) return;
        for (UUID id : new ArrayList<>(visitors.keySet())) {
            if (!p.getUUID().equals(visitors.get(id))) continue;
            visitors.remove(id);
            Entity e = L.getEntity(id);
            if (e instanceof MomoEntity m) m.vanishNow();
        }
    }

    private static void arrive(ServerLevel L, Pending pd) {
        Entity e = pd.e;
        if (!e.isAlive()) return;
        BlockPos at = ClockDimension.freeSpot(L, ClockDimension.returnCrack());
        if (e instanceof MomoEntity old) {                       // she is never saved, so she cannot change dimension: a new Momo takes her place and the old one is gone
            ServerPlayer owner = old.targetPlayer();
            MomoEntity m = net.lal.backrooms.momo.MomoEntities.MOMO.create(L, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            if (m == null || owner == null) return;
            m.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            L.addFreshEntity(m);
            m.begin(owner, MomoState.HUNTING);
            old.discard();
            e = m;
        }
        if (!(e instanceof MomoEntity)) e.teleportTo(L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), e.getYRot(), 0f, false);    // [links: stays in the level]
        visitors.put(e.getUUID(), pd.owner);
        L.playSound(null, at, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.5f, 0.5f);
    }

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        List<MomoEntity> mom = L.getEntitiesOfClass(MomoEntity.class, new net.minecraft.world.phys.AABB(-30000, -64, -30000, 30000, 400, 30000), Entity::isAlive);
        if (mom.isEmpty()) return;
        if (now % 5 != 0) return;
        for (MomoEntity m : mom) { flee(L, m, now); shoot(L, m, now); }
    }

    private static void flee(ServerLevel L, MomoEntity m, long now) {
        for (ClockManEntity c : L.getEntitiesOfClass(ClockManEntity.class, m.getBoundingBox().inflate(FLEE_RANGE), x -> x.isAlive() && x.job() != Occupation.SOLDIER && x.job() != Occupation.POLICE)) {
            c.worshipUntil = 0;
            c.life.up();
            c.panicUntil = now + 100;
            TownLaw.runFrom(L, c, m.position(), 1.4);
            if (c.distanceTo(m) < 2.5 && c.isAlive()) c.hurtServer(L, L.damageSources().mobAttack(m), 1000f);   // [ANSWER 9 Dec] Momo kills the residents who get close
        }
    }

    private static void shoot(ServerLevel L, MomoEntity m, long now) {
        for (ClockManEntity c : L.getEntitiesOfClass(ClockManEntity.class, m.getBoundingBox().inflate(48), x -> x.isAlive() && (x.job() == Occupation.SOLDIER || x.job() == Occupation.POLICE))) {
            double range = c.job() == Occupation.SOLDIER ? 48 : 24;
            if (c.distanceTo(m) > range || !c.hasLineOfSight(m)) continue;
            c.worshipUntil = 0;
            c.life.up();
            c.chasing = true;                                                                         // stands and fights
            c.getNavigation().stop();
            c.getLookControl().setLookAt(m, 60f, 60f);
            if ((now / 5 + c.getId()) % 4 != 0) continue;                                             // about one shot a second each
            L.playSound(null, c.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6f, 2f);
            if (c.getRandom().nextFloat() >= 0.3f) m.hurtServer(L, L.damageSources().mobAttack(c), c.job() == Occupation.SOLDIER ? 4f : 3f);
        }
    }
}
