package net.lal.backrooms.scare.client;

import java.util.List;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** One moment of a jumpscare. The first half is what the scene has to work with; the rest it fills in: where the lens is, where the creature is, and what's done to the picture. */
public final class Shot {
    /** Where your eyes were, and where they looked, when you died; and the floor under you. */
    public Vec3 eye = Vec3.ZERO;
    public float wasYaw, wasPitch;
    public double floor;
    /** Where it really was, whether or not that will do. */
    public Vec3 from = Vec3.ZERO;
    /** And the ceiling over you (or a few blocks up, under the sky). */
    public double ceiling;
    /** Which way the creature is (or, with no room there, the nearest way that has some), and how many blocks are free that way. */
    public float towards, room;
    /** Where it really stood when it got you, and how far that is from you; or null, if you couldn't have seen it there. */
    public Vec3 stood;
    public float dist;
    /** Which way it was from you, room or not; and how many blocks are free another way. */
    public float bearing;
    public Room rooms = yaw -> 6;
    public interface Room { float free(float yaw); }
    /** It got you from behind. */
    public boolean behind;
    public Entity creature;
    /** The creature itself, and whatever else is in the scene ({@link Scene#cast}); and this moment. */
    public Actor main;
    public List<Actor> cast = List.of();
    public float ms;

    public Vec3 lens = Vec3.ZERO, at = Vec3.ZERO;
    public float yaw, pitch, roll, fov, bodyYaw;
    /** The light on its face, at least this much (0 to 15). */
    public int key;
    /** And at most this much. */
    public int dim = 15;
    /** Smearing outwards from the middle, smearing sideways, and colours coming apart: 0 to 1 each. */
    public float rush, whip, fringe;
    /** The dark coming in from the edges, the film burning through from the middle, and seeing as through slime: 0 to 1 each. */
    public float close, burn, murk;
    /** All the light in the place, times this; a colour over the whole picture (ARGB); and a fog this many blocks off (0: none), in this colour. */
    public float lights = 1, fog;
    /** Shutting like a book, from both sides: 0 to 1. */
    public float shut;
    public int shade, fogColor;

    /** Where a point of the creature is now, in the world: a part ("torso/head"), and a point in that part's own space (sixteenths; its front is -z, down is +y). */
    public Vec3 point(String part, float x, float y, float z) { return point(main, part, x, y, z); }

    public Vec3 point(Actor a, String part, float x, float y, float z) {
        sync();
        return Scares.point(a, part, x, y, z);
    }

    /** Where a point of a rig is (Momo's kind: sixteenths from its feet, its front at -z), in the world. */
    public Vec3 rig(org.joml.Vector3f p) { return at.add(way(bodyYaw).scale(-p.z / 16)).add(way(bodyYaw - 90).scale(p.x / 16)).add(0, p.y / 16, 0); }

    void sync() {
        if (main == null) return;
        main.at = at; main.yaw = bodyYaw; main.key = key; main.dim = dim;
    }

    /** Turns the lens to a place, all or part of the way from where it's turned now. */
    public void look(Vec3 to, float much) {
        Vec3 d = to.subtract(lens);
        float y = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), p = (float) Math.toDegrees(Math.atan2(-d.y, Math.hypot(d.x, d.z)));
        yaw += net.minecraft.util.Mth.wrapDegrees(y - yaw) * much;
        pitch += (p - pitch) * much;
    }

    public static Vec3 way(float yaw) {
        double a = Math.toRadians(yaw);
        return new Vec3(-Math.sin(a), 0, Math.cos(a));
    }
}
