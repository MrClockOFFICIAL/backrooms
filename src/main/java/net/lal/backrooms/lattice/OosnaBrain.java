package net.lal.backrooms.lattice;

import java.util.List;

import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Oosna once his cage has been broken open [ANSWERS 9 Dec]: he walks to the door and breaks the bars and blocks round it, walks the
 * corridor to the hole in the roof and lifts himself out of it with his tentacles, then stays round the den: wandering (crawling, tentacles
 * drawn into his back, or walking), running at what he notices and grabbing it with a tentacle. A grab pulls the target in and kills it;
 * a player must spam Space to break free (a bar fills with each press), Momo breaks free by herself after a while. Mobs are killed in a second.
 * All numbers are [DEFAULT]s. (Phases: 0 caged, 1 breaking out, 2 to the hole, 3 climbing, 4 out.)
 */
public final class OosnaBrain {
    private OosnaBrain() {}

    public static final int CAGED = 0, BREAKING = 1, TO_HOLE = 2, CLIMB = 3, OUT = 4;
    public static final double RUN = 1.85;
    public static final double GRAB_RANGE = 9, HOLD_AT = 1.7, LEASH = 45;

    /** Waypoints of the climb out, in the den's plan (rx, ry, rz): up the corridor end, over the pile, up the shaft, onto the roof. */
    private static final double[][] CLIMB_PATH = {{9.5, 6.5, 6.0}, {6.0, 6.5, 6.0}, {6.0, 12.4, 6.0}, {9.5, 12.4, 6.0}};

    public static void tick(OosnaEntity o, ServerLevel L) {
        long seed = L.getSeed();
        switch (o.phase) {
            case OosnaBrain.BREAKING -> breakOut(o, L, seed);
            case OosnaBrain.TO_HOLE -> toHole(o, L, seed);
            case OosnaBrain.CLIMB -> climb(o, L, seed);
            default -> out(o, L, seed);
        }
    }

    // ---- breaking out: walk to the door, taking down whatever is in the way

    private static void bulldoze(OosnaEntity o, ServerLevel L) {
        if (o.tickCount % 6 != 0) return;
        Vec3 f = Vec3.directionFromRotation(0, o.getYRot());
        for (int dy = 0; dy < 3; dy++)
            for (double d = 0.6; d <= 1.6; d += 0.5) {
                BlockPos p = BlockPos.containing(o.getX() + f.x * d, o.getY() + dy, o.getZ() + f.z * d);
                if (OosnaDen.breakable(L.getBlockState(p))) {
                    L.destroyBlock(p, false, o);
                    o.twitch();
                    return;
                }
            }
    }

    private static void walkTo(OosnaEntity o, Vec3 to, double speed) {
        if (!o.getNavigation().moveTo(to.x, to.y, to.z, speed) || o.getNavigation().isDone())
            o.getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);                 // no path (bars in the way): straight at it, breaking what blocks
        o.getLookControl().setLookAt(to.x, to.y + 1.5, to.z);
        double dx = to.x - o.getX(), dz = to.z - o.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
        o.setYRot(Mth.rotLerp(0.3f, o.getYRot(), yaw));
        o.yBodyRot = o.getYRot();
    }

    private static void breakOut(OosnaEntity o, ServerLevel L, long seed) {
        Vec3 door = OosnaDen.at(seed, 24.5, 2, 5.5);
        o.setGait(1);
        o.setRetract(100);                                                     // [ANSWER 9 Dec] tentacles drawn in when he is only walking
        walkTo(o, door, 0.9);
        bulldoze(o, L);
        if (o.position().distanceToSqr(door.x, o.getY(), door.z) < 2.5) o.phase = OosnaBrain.TO_HOLE;
    }

    private static void toHole(OosnaEntity o, ServerLevel L, long seed) {
        Vec3 base = OosnaDen.at(seed, 9.5, 2, 6.0);
        o.setGait(2);
        o.setRetract(100);
        walkTo(o, base, RUN);
        bulldoze(o, L);
        if (o.position().distanceToSqr(base.x, o.getY(), base.z) < 1.2) {
            o.phase = OosnaBrain.CLIMB;
            o.climbStep = 0;
            o.setNoGravity(true);
            o.getNavigation().stop();
            o.setDeltaMovement(Vec3.ZERO);
        }
    }

    // ---- the climb: tentacles planted on the roof's edge, hauling him up through the hole

    private static void climb(OosnaEntity o, ServerLevel L, long seed) {
        o.setGait(4);
        o.setRetract(0);
        if (o.climbStep >= CLIMB_PATH.length) {
            o.setNoGravity(false);
            o.phase = OosnaBrain.OUT;
            o.setGait(0);
            return;
        }
        double[] w = CLIMB_PATH[o.climbStep];
        Vec3 to = OosnaDen.at(seed, w[0], w[1], w[2]);
        Vec3 d = to.subtract(o.position());
        double sp = o.climbStep == 1 || o.climbStep == 3 ? 0.1 : 0.07;
        if (d.length() < sp * 1.5) {
            o.setPos(to);
            o.climbStep++;
            return;
        }
        o.setPos(o.position().add(d.normalize().scale(sp)));
        o.setDeltaMovement(Vec3.ZERO);
        o.fallDistance = 0;
        if (o.tickCount % 18 == 0) o.playSound(Oosna.BARS, 0.8f, 0.7f + o.getRandom().nextFloat() * 0.2f);
    }

    // ---- out: wander round the den, notice, run, grab

    private static boolean valid(OosnaEntity o, Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive() || e == o || e instanceof OosnaEntity) return false;
        if (e instanceof ServerPlayer p) return !p.isCreative() && !p.isSpectator();
        if (e instanceof MomoEntity) return true;
        return e instanceof Mob && !net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("backrooms");
    }

    private static LivingEntity find(OosnaEntity o, ServerLevel L) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : L.getEntitiesOfClass(LivingEntity.class, o.getBoundingBox().inflate(OosnaConfig.get().noticeRange * 2), x -> valid(o, x))) {
            double d = e.distanceToSqr(o);
            if (e instanceof MomoEntity) d *= 0.25;                               // her first
            if (d < bd && (o.hasLineOfSight(e) || d < 36)) { bd = d; best = e; }
        }
        return best;
    }

    private static void out(OosnaEntity o, ServerLevel L, long seed) {
        o.setNoGravity(false);
        boolean clock = o.rampage || L.dimension() == net.lal.backrooms.clock.ClockDimension.KEY;                     // a visitor in the Clockwork Suburbs: no den to stay near
        Vec3 home = clock ? o.position() : OosnaDen.at(seed, 22, 12, 6);
        if (o.grabCool > 0) o.grabCool--;
        if (o.ringTicks > 0 && o.ringTarget != null && o.grabbed == null) {                  // the Clock RDD is open: he makes for it
            o.ringTicks--;
            o.setGait(2);
            o.setRetract(0);
            walkTo(o, o.ringTarget, RUN);
            return;
        }
        Entity held = o.grabbed;
        if (held != null) {
            hold(o, L, held);
            return;
        }
        LivingEntity t = o.grabCool == 0 ? find(o, L) : null;
        if (t != null && t.position().distanceToSqr(home.x, t.getY(), home.z) < LEASH * LEASH) {
            o.setGait(2);
            o.setRetract(0);
            o.getLookControl().setLookAt(t, 40f, 40f);
            double d = o.distanceTo(t);
            if (d > GRAB_RANGE * 0.5) o.getNavigation().moveTo(t, RUN);
            else o.getNavigation().stop();
            if (d <= GRAB_RANGE) seize(o, t);
            return;
        }
        if (o.rampage && t == null) {                                                    // raising hell: any player in range is the next one
            Player far = L.getNearestPlayer(o, 160);
            if (far != null && !far.isCreative() && !far.isSpectator()) {
                o.setGait(2);
                o.setRetract(0);
                o.getNavigation().moveTo(far, RUN);
                o.getLookControl().setLookAt(far, 40f, 40f);
                return;
            }
        }
        // nothing to hunt: wander the roof, crawling with his tentacles drawn in, or walking with them out
        if (o.wanderTicks-- <= 0) {
            o.wanderTicks = 60 + o.getRandom().nextInt(120);
            o.crawling = o.getRandom().nextInt(3) != 0;
            Vec3 w = clock ? o.position().add(o.getRandom().nextInt(31) - 15, 0, o.getRandom().nextInt(31) - 15) : OosnaDen.at(seed, 10 + o.getRandom().nextInt(25), 12, 3 + o.getRandom().nextInt(7));
            o.wanderTo = w;
        }
        if (o.wanderTo != null) {
            double d2 = o.position().distanceToSqr(o.wanderTo.x, o.getY(), o.wanderTo.z);
            if (d2 > 2.0) {
                o.getNavigation().moveTo(o.wanderTo.x, o.wanderTo.y, o.wanderTo.z, o.crawling ? 0.55 : 0.8);
                o.setGait(o.crawling ? 3 : 1);
            } else {
                o.wanderTo = null;
                o.getNavigation().stop();
                o.setGait(0);
            }
        }
        o.setRetract(o.gait() == 1 || o.gait() == 3 ? 100 : 0);                    // drawn in while he only walks or crawls; out when idle or attacking
        Player near = L.getNearestPlayer(o, OosnaConfig.get().noticeRange);
        o.setWatchFromBrain(near);
    }

    /** The tentacle lunges: the target is caught and starts to be pulled in. */
    private static void seize(OosnaEntity o, LivingEntity t) {
        o.grabbed = t;
        o.grabTicks = 0;
        o.struggle = t instanceof ServerPlayer ? 30f : 25f;
        o.lastJump = true;
        o.setGrabId(t.getId());
        o.setRetract(0);
        o.playSound(Oosna.TWITCH, 1.0f, 0.6f);
    }

    private static void hold(OosnaEntity o, ServerLevel L, Entity e) {
        LivingEntity t = (LivingEntity) e;
        if (!t.isAlive() || t.level() != L || t.distanceTo(o) > GRAB_RANGE * 2.5) {
            release(o, false);
            return;
        }
        o.grabTicks++;
        o.setGait(0);
        o.getNavigation().stop();
        double dx = t.getX() - o.getX(), dz = t.getZ() - o.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
        o.setYRot(Mth.rotLerp(0.5f, o.getYRot(), yaw));
        o.yBodyRot = o.yHeadRot = o.getYRot();
        // the pull: to a point in front of his chest
        Vec3 f = Vec3.directionFromRotation(0, o.getYRot());
        Vec3 hold = o.position().add(f.x * HOLD_AT, 1.1, f.z * HOLD_AT);
        Vec3 d = hold.subtract(t.position());
        boolean there = d.length() < 0.9;
        Vec3 v = there ? Vec3.ZERO : d.normalize().scale(Math.min(0.6, d.length()));
        t.setDeltaMovement(v);
        t.needsSync = true;
        if (t instanceof ServerPlayer p) p.connection.teleport(p.getX() + v.x, p.getY() + v.y, p.getZ() + v.z, p.getYRot(), p.getXRot());
        t.fallDistance = 0;
        if (!there) return;
        // held
        if (t instanceof ServerPlayer p) {
            boolean jump = p.getLastClientInput().jump();
            if (jump && !o.lastJump) o.struggle += 11f;
            o.lastJump = jump;
            o.struggle -= 0.5f;
            int bars = Mth.clamp((int) (o.struggle / 5), 0, 20);
            p.sendOverlayMessage(Component.literal("SPACE!  [" + "|".repeat(bars) + " ".repeat(20 - bars) + "]"));
            if (o.struggle >= 100f) {
                p.sendOverlayMessage(Component.literal("You tear free."));
                release(o, true);
            } else if (o.struggle <= 0f || o.grabTicks > 240) {
                var src = L.damageSources().mobAttack(o);
                p.hurtServer(L, src, Float.MAX_VALUE);
                if (p.isAlive()) {                                                  // a totem doesn't save you from this either
                    p.setHealth(0);
                    p.die(src);
                }
                release(o, false);
            }
        } else if (t instanceof MomoEntity) {
            o.struggle += o.getRandom().nextFloat() < 0.1f ? 11f : 0f;              // effort: she breaks free after a while
            o.struggle -= 0.5f;
            if (o.grabTicks % 20 == 0) t.hurtServer(L, L.damageSources().mobAttack(o), (float) OosnaConfig.get().rivalDamage);
            if (o.struggle >= 100f || !t.isAlive()) release(o, o.struggle >= 100f);
        } else if (o.grabTicks > 25) {                                              // a mob: killed in a second
            t.hurtServer(L, L.damageSources().mobAttack(o), 1000f);
            release(o, false);
        }
    }

    /** Lets go: freed (he recoils and cannot grab for a while) or finished with. */
    private static void release(OosnaEntity o, boolean freed) {
        if (o.grabbed != null && freed) {
            Vec3 f = Vec3.directionFromRotation(0, o.getYRot());
            o.grabbed.setDeltaMovement(f.x * 0.9, 0.35, f.z * 0.9);
            o.grabbed.needsSync = true;
            o.flinch();
        }
        o.grabbed = null;
        o.setGrabId(-1);
        o.grabCool = freed ? 100 : 40;
    }
}
