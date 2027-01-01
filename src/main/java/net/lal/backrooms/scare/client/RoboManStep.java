package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.scare.ScareSounds;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Robo-Man: one step, and you're flat on your back. Everything he does is by the numbers: the head comes over you, against the light; the arm goes up; the arm comes down. */
final class RoboManStep extends Scene {
    private static final float DOWN = 830, CLANG = 1720, OFF = 2180, END = 2600;
    private static final Track TURN = Track.from(0).hold(60).soft(420, 1), STEP = Track.from(0).hold(420).even(640, 1), FALL = Track.from(0).hold(640).in(DOWN, 1),
            KNOCK = Track.from(0).hold(DOWN).out(DOWN + 60, .12f).soft(DOWN + 170, 0).hold(CLANG - 10).out(CLANG + 20, -.10f).soft(CLANG + 140, 0), BEND = Track.from(0).hold(900).even(1500, 1),
            ARM = Track.from(0).hold(430).even(640, -1.5f).hold(1000).even(1400, -3.0f).hold(CLANG - 70).in(CLANG, -1.32f),
            FOV = Track.from(70).hold(DOWN - 150).soft(DOWN + 60, 84).soft(1500, 72).hold(CLANG - 60).in(CLANG, 60).even(END, 57), ROLL = Track.from(0).hold(650).out(DOWN + 60, 13).soft(1100, 6).hold(CLANG - 20).out(CLANG + 30, -6).soft(CLANG + 170, 3);
    private static final List<Cue> CUES = List.of(new Cue(120, ScareSounds.BEEP, 1, .8f, false), new Cue(CLANG - 760, ScareSounds.SERVO, 1, .8f, false), new Cue(CLANG, ScareSounds.CLANG, 1, 1, true));

    RoboManStep() {
        super("Robo-Man: one step", "straight on, one step", "knocked flat on its back", "a steel claw", "stiff, by the numbers", "a dented head against the light", "the lamp behind it", "a servo, then a clang", "2.6 s", "the power goes, the picture dips");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return CLANG; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, FALL, KNOCK, FOV, ROLL); }

    /** In steps: it stops at each. */
    private static float ticked(float ms) { float q = ms / 110, i = Mth.floor(q), f = q - i; return (i + Math.min(1, f * 2.6f)) * 110; }

    @Override
    public void shoot(Shot s, float ms) {
        float t = ticked(ms), fall = FALL.get(ms), far = far(s, 1.6f, 1.1f);
        Vec3 way = Shot.way(s.towards);
        stand(s, Mth.lerp(STEP.get(t), far, .86f));
        tip(s.main, s.bodyYaw, 24 * BEND.get(t));
        turn(s, TURN.get(ms));
        double back = Math.min(.45, Math.max(0, s.rooms.free(s.towards + 180) - .3));
        s.lens = new Vec3(s.eye.x, Mth.lerp(fall, s.eye.y, s.floor + .34) + KNOCK.get(ms), s.eye.z).add(way.scale(-back * fall));
        s.pitch = Mth.lerp(Math.min(1, fall), s.pitch, -40);
        if (fall >= 1) s.look(s.point("head", 0, -3, -3), .9f * Mth.clamp((ms - DOWN) / 200, 0, 1));
        s.roll = ROLL.get(ms);
        s.fov = FOV.get(ms);
        s.dim = ms < DOWN ? 15 : 8;                                              // (against the light)
        s.key = 9;
        s.rush = speed(FALL, ms, 150) * .8f;
        s.fringe = Math.max(jolt(ms, DOWN) * .8f, jolt(ms, CLANG));
        s.lights = ms < OFF ? 1 : Math.max(.03f, 1 - (ms - OFF) / 260) * (Mth.floor(ms / 45) % 3 == 1 ? .5f : 1);
        s.murk = jolt(ms, DOWN) * .5f;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float t = ticked(ms), step = STEP.get(t);
        b.set("arm_r", ARM.get(ms > CLANG - 60 ? ms : t), -.42f * Mth.clamp((ms - CLANG + 70) / 70, 0, 1), -.12f);
        b.set("arm_l", -.5f * step, 0, -.1f);
        b.set("head", .35f * BEND.get(t), (Mth.floor(t / 110) % 2 == 0 ? .06f : -.06f) * step, 0);
        float walk = Mth.sin(step * Mth.PI) * .7f;
        b.set("leg_r", -walk, 0, 0);
        b.set("leg_l", walk, 0, 0);
    }
}
