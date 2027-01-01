package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.level94.Level94Sounds;
import net.lal.backrooms.level94.client.AnimationRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Its third: you're spun round to it, and there it is. Then there's nothing there. You're spun on, all the way, and it's standing with its points on either side of your face; and it's nearer each time the light comes back on in it. */
final class AnimationStop extends Scene {
    private static final float GONE = 560, THERE = 1100, END = 1900;
    private static final Track SPIN = Track.from(0).hold(40).soft(380, 1).hold(620).soft(THERE - 20, 2), HIDE = Track.from(0).cut(430, 1).cut(475, 0).cut(GONE - 10, 1).cut(THERE, 0).cut(1340, 1).cut(1400, 0).cut(1540, 1).cut(1590, 0).cut(1650, 1).cut(1680, 0),
            AWAY = Track.from(.15f).cut(1370, .5f).cut(1565, .8f).cut(1665, 1).even(END, 1.08f), FOV = Track.from(70).hold(THERE).cut(1370, 64).cut(1665, 78).even(END, 72);
    private static final List<Cue> CUES = List.of(new Cue(0, Level94Sounds.ANIMATION_GIGGLE, .6f, .8f, false), new Cue(THERE, Level94Sounds.ANIMATION_HURT, .7f, 1, true));

    AnimationStop() {
        super("Animation 3: the stop", "behind, then in front", "spun round twice", "its pointed hands", "isn't there, then is", "the glow down its middle", "flickers out and back", "a hum, cut off", "1.9 s", "hard cut");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return THERE; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(SPIN, FOV, AWAY); }

    @Override
    public void shoot(Shot s, float ms) {
        float span = Mth.wrapDegrees(s.towards - s.wasYaw), dir = span < 0 ? -1 : 1, spin = SPIN.get(ms);
        // once to it; and once more, all the way round
        float other = s.rooms.free(s.towards + 180) > 1.2f ? 180 : 360, first = Math.min(1, spin), second = Math.max(0, spin - 1);
        s.yaw = s.wasYaw + span * first + dir * other * second;
        s.pitch = Mth.lerp(first, s.wasPitch, -12);
        s.lens = s.eye;
        boolean here = ms < GONE, off = HIDE.get(ms) > .5f;
        if (here) stand(s, far(s, 1.8f, .9f));
        else {
            float a = s.towards + dir * other;
            s.at = new Vec3(s.eye.x, s.floor, s.eye.z).add(Shot.way(a).scale(Math.min(1.75f, s.rooms.free(a) - .3f)));
            s.bodyYaw = a + 180;
        }
        s.main.hidden = off;
        s.key = 14;
        if (!here && ms >= THERE) {
            Vec3 f = s.point("trunk/head", 0, -4.3f, -2);
            float k = AWAY.get(ms);
            s.look(f, 1);
            s.lens = s.lens.lerp(f.add(s.lens.subtract(f).normalize().scale(.36)), k);
        } else if (here && ms > 330) s.look(s.point("trunk/head", 0, -4.3f, 0), .6f * Mth.clamp((ms - 330) / 90, 0, 1));
        s.fov = FOV.get(ms);
        s.whip = Mth.clamp(speed(SPIN, ms, 200) * 1.4f, 0, 1);
        s.lights = off && ms > THERE ? .25f : 1;
        s.fringe = jolt(ms, THERE);
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof AnimationRenderState a)) return;
        a.duck = ms < GONE ? 0 : .35f;
        a.stare = a.rush = a.grab = 0;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        b.set("trunk/head", ms < GONE ? .12f : -.55f, 0, ms < GONE ? 0 : ms < 1380 ? .3f : ms < 1560 ? -.35f : 0);
        if (ms < GONE) return;
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "trunk/arm_r" : "trunk/arm_l";
            float o = i == 0 ? 1 : -1;
            b.set(n, -2.15f, 0, -o * .34f);
            b.set(n + "/fore", -.12f, 0, o * .1f);
        }
    }
}
