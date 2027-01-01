package net.lal.backrooms.scare.client;

import java.util.List;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/**
 * One creature's own jumpscare: everything about it is said here, and {@link Scares} only plays it. There is no scene to fall back on.
 * What makes each one its own is in {@link #board()}, a row of docs/jumpscares/storyboards.md: any two must differ in at least {@link #APART} of the nine.
 */
public abstract class Scene {
    public static final String[] BOARD = {"comes from", "camera", "reaches you first", "how it moves", "fills the frame", "light", "sound", "length", "ends"};
    public static final int APART = 4;

    /** A sound at a moment (ms): on the frame something happens. {@code hit}: the one that lands as it reaches the lens. */
    public record Cue(float ms, SoundEvent sound, float pitch, float volume, boolean hit) {}

    public final String name;
    private final String[] board;

    protected Scene(String name, String... board) {
        if (board.length != BOARD.length) throw new IllegalArgumentException(name);
        this.name = name;
        this.board = board;
    }

    public String[] board() { return board.clone(); }

    /** When it cuts to black (ms), and when it reaches the lens. */
    public abstract float length();
    public abstract float contact();
    public abstract List<Cue> cues();
    /** The camera's path, as it was written down: no other creature's is the same. */
    public abstract List<Track> path();
    /** Whether there's room for it here, and it came from the right side. (A creature with several has at least one that always is.) */
    public boolean suits(Shot s) { return true; }
    /** Fills in this moment. */
    public abstract void shoot(Shot s, float ms);
    /** What else is in it, besides the creature. */
    public List<Actor> cast(ClientLevel l, Shot s) { return List.of(); }
    /** Puts the creature in its pose for this moment: its own animation, not one it has in the world. */
    public void pose(EntityRenderState state, Shot s, float ms) {}
    /** The same for the others in it. */
    public void pose(EntityRenderState state, Actor a, Shot s, float ms) {}
    /** Bends its model by the joints, after its own pose. */
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {}

    // ------------------------------------------------------------------ what most of them need

    /** How far off it really was: at least {@code min}, and no further than there's room. */
    protected static float far(Shot s, float otherwise, float min) { return Math.min(Math.max(s.stood != null ? s.dist : otherwise, min), Math.max(.9f, s.room - .3f)); }

    /** Stands it there, on its own side of you, facing you. */
    protected static void stand(Shot s, float far) {
        s.at = new Vec3(s.eye.x, s.stood != null ? s.stood.y : s.floor, s.eye.z).add(Shot.way(s.towards).scale(far));
        s.bodyYaw = s.towards + 180;
    }

    /** From where you were looking round to it, {@code k} of the way. */
    protected static void turn(Shot s, float k) {
        s.yaw = s.wasYaw + Mth.wrapDegrees(s.towards - s.wasYaw) * k;
        s.pitch = Mth.lerp(Mth.clamp(k, 0, 1), s.wasPitch, 0);
    }

    /** Brings the lens to {@code dist} blocks from a place, straight at it, {@code k} of the way; and looks at it that much. */
    protected static void reach(Shot s, Vec3 to, float dist, float k) {
        Vec3 off = s.lens.subtract(to);
        s.lens = s.lens.lerp(to.add(off.normalize().scale(dist)), k);
        s.look(to, k);
    }

    /** The same, but level with it instead of from below. */
    protected static void level(Shot s, Vec3 to, float dist, float k) {
        Vec3 off = s.lens.subtract(to).multiply(1, 0, 1);
        s.lens = s.lens.lerp(to.add(off.normalize().scale(dist)), k);
        s.look(to, k);
    }

    /** Tips a thing forward onto its face, about its pivot (degrees; {@code yaw}: the way it faces). */
    protected static void tip(Actor a, float yaw, float degrees) {
        Vec3 f = Shot.way(yaw);
        a.turn.rotationAxis(degrees * Mth.DEG_TO_RAD, (float) f.z, 0, (float) -f.x);
    }

    /** And over onto its side. */
    protected static void over(Actor a, float yaw, float degrees) {
        Vec3 f = Shot.way(yaw);
        a.turn.rotationAxis(degrees * Mth.DEG_TO_RAD, (float) f.x, 0, (float) f.z);
    }

    /** How fast a turn is going, for the smear of it (0 to .7). */
    protected static float speed(Track turn, float ms, float degrees) { return Mth.clamp(Math.abs(turn.get(ms + 8) - turn.get(ms - 8)) * Math.abs(degrees) / 16, 0, .7f); }

    /** The colours come apart as it lands, for a quarter of a second. */
    protected static float jolt(float ms, float hit) { return ms >= hit ? Math.max(0, 1 - (ms - hit) / 260) : 0; }

    /** A shake that's the same each time. */
    protected static float shake(float ms, float a) { return Mth.sin(ms * a) * .6f + Mth.sin(ms * a * 2.37f + 1.3f) * .4f; }

    /** Another of its kind. */
    protected static Actor another(ClientLevel l, EntityType<?> type) { return new Actor(type.create(l, EntitySpawnReason.LOAD)); }

    /** A model's parts by name: "torso/head". */
    public record Bones(ModelPart root) {
        public ModelPart at(String path) {
            ModelPart p = root;
            for (String n : path.split("/")) p = p.getChild(n);
            return p;
        }
        public void set(String path, float x, float y, float z) { ModelPart p = at(path); p.xRot = x; p.yRot = y; p.zRot = z; }
    }
}
