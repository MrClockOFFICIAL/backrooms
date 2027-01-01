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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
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
    /**
     * [ANSWER 11 Dec: realistic] The chase is about 6 blocks a second (a player sprints at 5.6, sprint-jumps at 7). In this version a mob's ground pace goes with
     * the square of attribute x navigation speed (measured: 0.14 gave 0.86 blocks/s, so blocks/s = 44 x (0.3 x speed)^2); the old 1.85 was about 14 blocks/s.
     */
    public static final double RUN = 1.23;
    public static final double GRAB_RANGE = 9, HOLD_AT = 1.7, LEASH = 45;
    /** The tentacle: it leaves his shoulder at LASH_SPEED blocks a tick, goes no further than LASH_MAX, and returns at RETRACT_SPEED; a held target is pulled in at PULL blocks a tick. All [DEFAULT]. */
    public static final double LASH_FROM = 4.8, LASH_SPEED = 0.7, LASH_MAX = 5.6, RETRACT_SPEED = 0.9, PULL = 0.3;

    /** The climb out, in the lair's plan: up the standing beam at the cage's back, along under the ceiling, up the feeding shaft and through its lid, onto the roof. */
    private static final double[][] CLIMB_PATH = {{64.5, 51, 54.6}, {59.5, 51.5, 56}, {59.5, 52, 59.5}, {59.5, 80.2, 59.5}, {63.5, 80.2, 59.5}};
    /** How fast he climbs, in blocks a tick: a pull, and a moment's hang before the next. */
    private static final double HAUL = 0.17;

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
        Vec3 door = OosnaDen.at(seed, Lair.CX - 2.5, Lair.CY, Lair.CZ + 2.5);
        o.setGait(1);
        o.setRetract(100);                                                     // [ANSWER 9 Dec] tentacles drawn in when he is only walking
        walkTo(o, door, 0.9);
        bulldoze(o, L);
        if (o.position().distanceToSqr(door.x, o.getY(), door.z) < 2.5) o.phase = OosnaBrain.TO_HOLE;
    }

    private static void toHole(OosnaEntity o, ServerLevel L, long seed) {
        Vec3 base = OosnaDen.at(seed, 64.5, Lair.CY, 54.6);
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

    // ---- the climb: tentacles planted on the roof's edge, hauling him up the wall and out by the feeding shaft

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
        double sp = HAUL * (o.tickCount % 18 < 13 ? 1.2 : .35);
        float yaw = o.climbStep == 0 ? 0 : o.climbStep == 1 ? 90 : o.climbStep == 4 ? -90 : o.getYRot();                       // his front to what he's climbing
        o.setYRot(Mth.rotLerp(.2f, o.getYRot(), yaw));
        o.yBodyRot = o.getYRot();
        if (o.tickCount % 6 == 0) for (BlockPos p : BlockPos.betweenClosed(o.getBoundingBox().expandTowards(0, 1.2, 0)))
            if (OosnaDen.breakable(L.getBlockState(p))) {                                       // the shaft's lid
                L.destroyBlock(p.immutable(), false, o);
                o.twitch();
                break;
            }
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
        boolean clock = L.dimension() == net.lal.backrooms.clock.ClockDimension.KEY;                     // a visitor in the Clockwork Suburbs: no den to stay near
        Vec3 home = clock ? o.position() : OosnaDen.at(seed, 60, Lair.H, 60);
        if (o.grabCool > 0) o.grabCool--;
        Entity held = o.grabbed;
        if (held != null) {
            hold(o, L, held);
            return;
        }
        if (o.lashTarget != null) {
            lash(o, L);
            return;
        }
        LivingEntity t = o.grabCool == 0 ? find(o, L) : null;
        if (t != null && t.position().distanceToSqr(home.x, t.getY(), home.z) < LEASH * LEASH) {
            o.setGait(2);
            o.setRetract(0);
            o.getLookControl().setLookAt(t, 40f, 40f);
            if (!o.hunting) {
                o.hunting = true;
                o.playSound(Oosna.GROWL, 1.0f, 0.9f + o.getRandom().nextFloat() * 0.2f);
            }
            if (o.tickCount % 26 == 0) o.playSound(Oosna.PANT, 0.7f, 0.9f + o.getRandom().nextFloat() * 0.2f);
            int side = o.sideOf(t.position());
            Vec3 sh = o.shoulder(side);
            if (sh.distanceTo(centre(t)) <= LASH_FROM && clearLine(L, o, sh, centre(t))) {           // near enough, and nothing between: the tentacle goes out
                startLash(o, t, side);
                return;
            }
            o.getNavigation().moveTo(t, RUN);                                       // otherwise he runs at it, at a person's speed
            return;
        }
        o.hunting = false;
        // nothing to hunt: wander the roof, crawling with his tentacles drawn in, or walking with them out
        if (o.wanderTicks-- <= 0) {
            o.wanderTicks = 60 + o.getRandom().nextInt(120);
            o.crawling = o.getRandom().nextInt(3) != 0;
            Vec3 w = clock ? o.position().add(o.getRandom().nextInt(31) - 15, 0, o.getRandom().nextInt(31) - 15) : OosnaDen.at(seed, 40.5 + o.getRandom().nextInt(40), Lair.H, 40.5 + o.getRandom().nextInt(40));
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
        if (o.gait() == 3 && o.tickCount % 18 == 0) o.playSound(Oosna.CRAWL, 0.8f, 0.9f + o.getRandom().nextFloat() * 0.2f);
        o.setRetract(o.gait() == 1 || o.gait() == 3 ? 100 : 0);                    // drawn in while he only walks or crawls; out when idle or attacking
        Player near = L.getNearestPlayer(o, OosnaConfig.get().noticeRange);
        o.setWatchFromBrain(near);
        if (o.tickCount % 150 == 30 && L.getNearestPlayer(o, 28) != null) o.playSound(Oosna.BREATH, 0.6f, 0.9f + o.getRandom().nextFloat() * 0.2f);
        if (o.tickCount % 520 == 260 && L.getNearestPlayer(o, 28) != null) o.playSound(Oosna.HUM, 0.5f, 0.95f + o.getRandom().nextFloat() * 0.1f);
    }

    // ---- the tentacle: it has to travel to its target, and it cannot pass through blocks

    /** Where a body is for the tentacle to find: about the middle of it. */
    public static Vec3 centre(Entity e) {
        return e.position().add(0, e.getBbHeight() * 0.55, 0);
    }

    /** No block between two points (a tentacle is a thing in the world, not a ray). */
    static boolean clearLine(ServerLevel L, OosnaEntity o, Vec3 a, Vec3 b) {
        return L.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, o)).getType() == HitResult.Type.MISS;
    }

    /** The shoulder is free (the tentacle does not start inside a wall) and the way from it to the point is clear. */
    static boolean clearFrom(ServerLevel L, OosnaEntity o, Vec3 sh, Vec3 to) {
        return clearLine(L, o, o.position().add(0, 1.8, 0), sh) && clearLine(L, o, sh, to);
    }

    private static void startLash(OosnaEntity o, LivingEntity t, int side) {
        o.lashTarget = t;
        o.lashSide = side;
        o.lashDist = 0;
        o.lashPhase = 0;
        o.getNavigation().stop();
        o.setGait(0);
        o.setRetract(0);
        o.playSound(Oosna.LASH, 1.0f, 0.9f + o.getRandom().nextFloat() * 0.2f);
    }

    /** The tentacle in flight: out from the shoulder towards the target, a little each tick. It touches the target and grabs; it meets a block and comes back empty. */
    private static void lash(OosnaEntity o, ServerLevel L) {
        LivingEntity t = o.lashTarget;
        o.setGait(0);
        o.getNavigation().stop();
        o.setRetract(0);
        Vec3 sh = o.shoulder(o.lashSide);
        if (t == null || !t.isAlive() || t.level() != L) {
            if (o.lashPhase == 0) startRetract(o);
        }
        if (o.lashPhase == 1) {                                                     // coming back empty
            o.lashDist -= RETRACT_SPEED;
            if (o.lashDist <= 0) {
                o.lashDist = 0;
                o.lashTarget = null;
            }
            return;
        }
        // turn to face it
        double dx = t.getX() - o.getX(), dz = t.getZ() - o.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
        o.setYRot(Mth.rotLerp(0.4f, o.getYRot(), yaw));
        o.yBodyRot = o.yHeadRot = o.getYRot();
        Vec3 aim = centre(t).subtract(sh);
        double full = aim.length();
        Vec3 dir = aim.normalize();
        double before = o.lashDist;
        o.lashDist += LASH_SPEED;
        Vec3 from = sh.add(dir.scale(before)), tip = sh.add(dir.scale(o.lashDist));
        if (!clearFrom(L, o, sh, tip)) {                                            // it met a wall: it does not go through
            startRetract(o);
            return;
        }
        AABB box = t.getBoundingBox().inflate(0.15);
        if (box.contains(tip) || box.clip(from, tip).isPresent()) {                 // touched: it grabs
            seize(o, t);
            return;
        }
        if (o.lashDist >= full + 0.6 || o.lashDist > LASH_MAX) startRetract(o);     // it reached the place and found nothing, or ran out of tentacle
    }

    private static void startRetract(OosnaEntity o) {
        o.lashPhase = 1;
        o.grabCool = 30;
        o.playSound(Oosna.SLITHER, 0.9f, 0.9f + o.getRandom().nextFloat() * 0.2f);
    }

    /** It has touched the target and closed round it. */
    private static void seize(OosnaEntity o, LivingEntity t) {
        o.grabbed = t;
        o.grabTicks = 0;
        o.struggle = t instanceof ServerPlayer ? 30f : 25f;
        o.lastJump = true;
        o.setGrabId(t.getId());
        o.setRetract(0);
        o.playSound(Oosna.GRAB, 1.0f, 0.9f + o.getRandom().nextFloat() * 0.2f);
    }

    private static void hold(OosnaEntity o, ServerLevel L, Entity e) {
        LivingEntity t = (LivingEntity) e;
        o.lashTarget = t;
        o.lashPhase = 0;
        Vec3 sh = o.shoulder(o.lashSide);
        o.lashDist = sh.distanceTo(centre(t));
        if (!t.isAlive() || t.level() != L || o.lashDist > LASH_MAX + 1.5 || !clearFrom(L, o, sh, centre(t))) {     // dead, gone, too far, or round a corner: the tentacle cannot hold it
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
        // the pull: towards a point in front of his chest, at the tentacle's pace; the target's own collision stops it at a wall
        Vec3 f = Vec3.directionFromRotation(0, o.getYRot());
        Vec3 hold = o.position().add(f.x * HOLD_AT, 0.4, f.z * HOLD_AT);
        Vec3 d = hold.subtract(t.position());
        boolean there = d.length() < 0.9;
        Vec3 v = there ? Vec3.ZERO : d.normalize().scale(Math.min(PULL, d.length()));
        if (t instanceof ServerPlayer p) {
            p.setDeltaMovement(v);                                                  // the player's own client moves them, so blocks stop them
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p.getId(), v));
        } else if (!there) {
            t.move(net.minecraft.world.entity.MoverType.SELF, v);                   // collides with blocks
            t.setDeltaMovement(Vec3.ZERO);
        }
        t.fallDistance = 0;
        if (o.grabTicks % 24 == 3) o.playSound(Oosna.STRAIN, 0.8f, 0.9f + o.getRandom().nextFloat() * 0.2f);
        if (!there) return;
        // held
        if (t instanceof ServerPlayer p) {
            boolean jump = p.getLastClientInput().jump();
            if (jump && !o.lastJump) o.struggle += 11f;
            o.lastJump = jump;
            o.struggle -= 0.5f;
            int bars = Math.clamp((int) (o.struggle / 5), 0, 20);
            p.sendOverlayMessage(Component.literal("SPACE!  [" + "|".repeat(bars) + " ".repeat(20 - bars) + "]"));
            if (o.struggle >= 100f) {
                p.sendOverlayMessage(Component.literal("You tear free."));
                release(o, true);
                net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "broke_free");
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

    /** Lets go: freed (he recoils and cannot grab for a while) or finished with. The tentacle comes back. */
    private static void release(OosnaEntity o, boolean freed) {
        if (o.grabbed != null && freed) {
            Vec3 f = Vec3.directionFromRotation(0, o.getYRot());
            Vec3 fling = new Vec3(f.x * 0.9, 0.35, f.z * 0.9);
            o.grabbed.setDeltaMovement(fling);
            if (o.grabbed instanceof ServerPlayer fp) fp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(fp.getId(), fling));
            else o.grabbed.needsSync = true;
            o.flinch();
            o.playSound(Oosna.RELEASE, 1.0f, 1.0f);
        }
        boolean keep = o.grabbed != null && o.grabbed.isAlive();
        o.grabbed = null;
        o.setGrabId(-1);
        o.grabCool = freed ? 100 : 40;
        if (keep) {                                                                 // the tentacle draws back (the target is still there to draw it from)
            o.lashPhase = 1;
            o.playSound(Oosna.SLITHER, 0.9f, 1f);
        } else {
            o.lashTarget = null;
            o.lashDist = 0;
        }
    }
}
