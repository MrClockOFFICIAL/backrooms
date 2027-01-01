package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.level94.Level94Sounds;
import net.lal.backrooms.level94.client.AnimationRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Its second, when it's behind you: nothing. You can't move. The light goes down. And it folds over you from behind, at the waist, until its face hangs upside down in front of yours. */
final class AnimationFold extends Scene {
    private static final float CRY = 2840, END = 3600;
    private static final Track STILL = Track.from(0).hold(300).soft(1500, 1), COME = Track.from(0).hold(80).soft(1250, 1), SINK = Track.from(0).hold(500).soft(1900, 1), DIM = Track.from(1).hold(350).soft(1500, .45f).soft(2600, .36f),
            FOLD = Track.from(0).hold(1150).soft(2500, 1), NEAR = Track.from(0).hold(2500).soft(CRY - 60, .25f).in(CRY, 1), FOV = Track.from(70).hold(1300).soft(2700, 62).hold(CRY - 60).in(CRY, 74).even(END, 60);
    private static final List<Cue> CUES = List.of(new Cue(CRY, Level94Sounds.ANIMATION_SHRIEK, .8f, 1, true));

    AnimationFold() {
        super("Animation 2: the bend", "behind, unseen", "held dead still", "its hands, hanging down", "folds down over you from its waist", "a blank face, upside down", "its glow, all else dimming", "silence, then a shriek", "3.6 s", "the glow whites it out");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return CRY; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(STILL, SINK, NEAR, FOV); }

    @Override public boolean suits(Shot s) { return Math.abs(Mth.wrapDegrees(s.bearing - s.wasYaw)) > 115 && s.rooms.free(s.bearing + 180) > 1.25f; }

    @Override
    public void shoot(Shot s, float ms) {
        s.towards = s.bearing;
        float come = COME.get(ms), fold = FOLD.get(ms);
        stand(s, Mth.lerp(come, far(s, 1.8f, .9f), .34f));
        s.at = s.at.add(0, .32 * fold, 0);
        s.yaw = s.wasYaw + Mth.wrapDegrees(s.towards + 180 - s.wasYaw) * STILL.get(ms);
        s.pitch = Mth.lerp(SINK.get(ms), s.wasPitch, -6);
        s.lens = new Vec3(s.eye.x, Mth.lerp(SINK.get(ms), s.eye.y, s.floor + 1.42), s.eye.z);
        float near = NEAR.get(ms);
        if (fold > .3f) {
            Vec3 f = s.point("trunk/head", 0, -4.2f, -3);
            s.look(f, Mth.clamp((fold - .3f) * 1.3f, 0, 1) * .85f);
            if (near > 0) reach(s, f, .30f, near);
        }
        s.fov = FOV.get(ms);
        s.lights = DIM.get(ms);
        s.key = 15;
        s.fringe = jolt(ms, CRY) * .8f;
        s.roll = ms > CRY ? shake(ms, .07f) * 1.2f : 0;
        int white = Math.round(255 * Mth.clamp((ms - CRY - 260) / 380, 0, 1));
        s.shade = white << 24 | 0xF2FFE9;
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof AnimationRenderState a)) return;
        a.duck = a.rush = a.stare = a.grab = 0;
        a.walkAnimationSpeed = .2f * (1 - COME.get(ms));
        a.walkAnimationPos = ms * .004f;
        a.lightCoords = net.minecraft.util.LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float k = FOLD.get(ms), sway = Mth.sin(ms * .0031f) * .05f;
        if (k <= 0) return;
        b.set("trunk", 1.95f * k, 0, sway * .4f);
        b.set("trunk/head", 1.08f * k, 0, .1f * Mth.sin(ms * .0017f));
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "trunk/arm_r" : "trunk/arm_l";
            float o = i == 0 ? 1 : -1;
            b.set(n, -2.02f * k + sway, 0, o * (.42f - .85f * k));
            b.set(n + "/fore", -.1f, 0, -o * .12f * (1 - k));
        }
    }
}
