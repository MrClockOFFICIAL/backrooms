package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.scare.ScareSounds;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Animated King: he's simply there, on his own ground, and he doesn't hurry. You go down on your knees. He leans over you, smiling the same smile, until the film sticks in the gate and burns. */
final class KingLean extends Scene {
    private static final float NEAR = 3700, BURNS = 3950, END = 4900;
    private static final Track TURN = Track.from(0).hold(100).soft(1000, 1), KNEES = Track.from(0).hold(900).soft(1500, .7f).soft(1600, .66f).soft(2100, 1), LEAN = Track.from(0).hold(1900).soft(NEAR, 1),
            IN = Track.from(0).hold(2100).soft(NEAR, .8f).even(END, 1), FOV = Track.from(70).hold(1000).soft(NEAR, 56).even(END, 53);
    private static final List<Cue> CUES = List.of(new Cue(300, ScareSounds.PROJECTOR, 1, .7f, false), new Cue(2100, ScareSounds.KING, 1, 1, false));

    KingLean() {
        super("The King: he leans in", "straight on, already there", "turned to him, sinks to its knees", "his crown", "a slow lean, no lunge", "his painted smile", "a projector's beam", "a projector; \"Everyone stays.\"", "4.9 s", "the film burns white, then black");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return NEAR; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, KNEES, LEAN, IN, FOV); }

    @Override
    public void shoot(Shot s, float ms) {
        float far = far(s, 1.7f, 1.25f), knees = KNEES.get(ms);
        stand(s, far);
        tip(s.main, s.bodyYaw, 27 * LEAN.get(ms));
        turn(s, TURN.get(ms));
        float bob = Mth.sin(Mth.clamp((ms - 900) / 900, 0, 1) * Mth.PI * 3) * .05f * (1 - knees);
        s.lens = new Vec3(s.eye.x, Mth.lerp(knees, s.eye.y, s.floor + .92) + bob, s.eye.z);
        Vec3 f = s.point("head", 0, -4.5f, -5);
        s.look(f, Math.min(1, TURN.get(ms)) * .92f);
        if (IN.get(ms) > 0) s.lens = s.lens.lerp(f.add(s.lens.subtract(f).normalize().scale(.58)), IN.get(ms));
        s.fov = FOV.get(ms);
        // the projector: a flutter in the light, and the picture never quite steady
        int frame = (int) (ms / 42);
        s.lights = .80f + .2f * Mth.frac(Mth.sin(frame * 12.9898f) * 43758.5f);
        s.lens = s.lens.add(0, (Mth.frac(Mth.sin(frame * 78.233f) * 9631.7f) - .5f) * .006f, 0);
        s.key = 15;
        s.close = .22f * Mth.clamp(ms / 700, 0, 1);
        s.burn = Mth.clamp((ms - BURNS) / (END - BURNS - 120), 0, 1);
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float k = LEAN.get(ms), t = Math.min(ms, BURNS) * .0032f;
        b.set("head", .30f * k, 0, Mth.sin(t) * .10f * (1 - k) + .16f * k);
        b.set("arm_r", -.35f - .5f * k, 0, .18f);
        b.set("arm_l", -.2f - .9f * k, 0, -.55f + .2f * k);
    }
}
