package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.level94.Level94Sounds;
import net.lal.backrooms.level94.client.AnimationRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** An Animation's first: it slides round you, far too fast, and your eyes go after it, too late every time. Then it's coming back. It stops beside you, side on, and turns its blank face. */
final class AnimationSlide extends Scene {
    private static final float FACES = 1640, END = 2200;
    /** How far round you it is; how near; which way it's going (1, then back); how far your eyes have gone after it; its head turning to you. */
    private static final Track ROUND = Track.from(0).hold(40).even(330, 170).even(470, 235).out(650, 262).soft(1080, 176), IN = Track.from(0).soft(300, 1), FORTH = Track.from(1).hold(600).soft(760, -1),
            SEES = Track.from(0).hold(150).soft(420, 1), CLOSE = Track.from(0).hold(1080).soft(1500, .55f).hold(FACES - 90).in(FACES, 1), TURN = Track.from(0).hold(1280).soft(FACES, 1),
            FOV = Track.from(70).soft(400, 84).soft(1200, 70).hold(FACES - 90).in(FACES, 60).even(END, 52);
    private static final List<Cue> CUES = List.of(new Cue(40, Level94Sounds.ANIMATION_STEP, 1.5f, .8f, false), new Cue(FACES, Level94Sounds.ANIMATION_SHRIEK, 1, 1, true));

    AnimationSlide() {
        super("Animation 1: the slide", "the side, far too fast", "whips after it, too late", "a smear", "glides past, comes back", "a blank face, side on, turning", "its own pale glow", "a shriek", "2.2 s", "hard cut mid-shriek");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return FACES; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(ROUND, SEES, CLOSE, FOV); }

    @Override
    public void shoot(Shot s, float ms) {
        float side = Mth.wrapDegrees(s.bearing - s.wasYaw) >= 0 ? -1 : 1, a = s.towards + side * ROUND.get(ms), in = IN.get(ms);
        float far = Mth.lerp(in, far(s, 1.8f, .9f), 1.15f);
        stand(s, far);
        if (in > 0) s.at = new Vec3(s.eye.x, s.at.y, s.eye.z).add(Shot.way(a).scale(Math.min(far, Math.max(.75f, s.rooms.free(a) - .4f))));
        s.bodyYaw = Mth.lerp(Math.min(1, in * 3), s.towards + 180, a + side * 90 * FORTH.get(ms));
        // always where it was a moment ago
        float start = Mth.wrapDegrees(s.wasYaw - s.towards), late = side * ROUND.get(ms - 190);
        s.yaw = s.towards + Mth.lerp(SEES.get(ms), start, late);
        s.pitch = Mth.lerp(SEES.get(ms), s.wasPitch, -14);
        s.lens = s.eye;
        float close = CLOSE.get(ms);
        if (close > 0) {
            Vec3 f = s.point("trunk/head", 0, -4.3f, 0);
            s.look(f, Math.min(1, close * 1.4f));
            level(s, f, .62f, close);
        }
        s.fov = FOV.get(ms);
        s.roll = side * 14 * speed(SEES, ms, 160) + side * (ms < 1000 ? 5 * Mth.sin(ms * .006f) : 0);
        s.whip = ms < 1050 ? Mth.clamp(Math.abs(ROUND.get(ms - 182) - ROUND.get(ms - 198)) / 16 + speed(SEES, ms, 120), 0, 1) : 0;
        s.key = 13;
        s.fringe = jolt(ms, FACES) * .7f;
        s.rush = ms > FACES ? .35f : 0;
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof AnimationRenderState a)) return;
        a.duck = .9f * Math.min(1, IN.get(ms) * 2);
        a.rush = a.stare = a.grab = 0;
        a.walkAnimationSpeed = .25f;
        a.walkAnimationPos = ms * .004f;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float side = Mth.wrapDegrees(s.bearing - s.wasYaw) >= 0 ? -1 : 1;
        var head = b.at("trunk/head");
        head.yRot = side * 1.5f * FORTH.get(ms) * TURN.get(ms);
        head.xRot *= 1 - TURN.get(ms);
        head.zRot = 0;
    }
}
