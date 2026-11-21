package net.lal.backrooms.momo.ai;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Whether players can see a point or are looking at Momo. "Looking at" means she is
 * near the centre of their view (within about 22 degrees of where they face) with
 * nothing solid in between; "in view" uses the whole visible cone (about 60 degrees
 * off-centre). All checks are cheap dot products plus one block raycast.
 */
public final class PlayerObservation {
    public static final double DIRECT_COS = Math.cos(Math.toRadians(22));
    public static final double FOV_COS = Math.cos(Math.toRadians(60));

    private PlayerObservation() {}

    /** Cosine between where the player faces and the direction to {@code point}. */
    public static double viewDot(Player p, Vec3 point) {
        Vec3 to = point.subtract(p.getEyePosition());
        double len = to.length();
        if (len < 1e-4) return 1;
        return p.getViewVector(1f).dot(to.scale(1 / len));
    }

    /** True if nothing solid blocks the straight line between the two points. */
    public static boolean clearLine(Level level, Vec3 from, Vec3 to, Entity context) {
        HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, context));
        return hit.getType() == HitResult.Type.MISS;
    }

    /** The player is looking straight at the entity (centre of view, unobstructed, in range). */
    public static boolean isLookingAt(Player p, LivingEntity e, double range) {
        if (p.isSpectator() || !p.isAlive() || p.distanceToSqr(e) > range * range) return false;
        Vec3 eye = e.getEyePosition(), mid = e.position().add(0, e.getBbHeight() * 0.5, 0);
        if (Math.max(viewDot(p, eye), viewDot(p, mid)) < DIRECT_COS) return false;
        return clearLine(p.level(), p.getEyePosition(), eye, p) || clearLine(p.level(), p.getEyePosition(), mid, p);
    }

    /** The point is somewhere in the player's field of view and unobstructed. */
    public static boolean inView(Player p, Vec3 point, double range) {
        if (p.getEyePosition().distanceToSqr(point) > range * range) return false;
        return viewDot(p, point) >= FOV_COS && clearLine(p.level(), p.getEyePosition(), point, p);
    }

    /** The player could see the point if they turned to face it. */
    public static boolean couldSee(Player p, Vec3 point, double range) {
        return p.getEyePosition().distanceToSqr(point) <= range * range && clearLine(p.level(), p.getEyePosition(), point, p);
    }
}
