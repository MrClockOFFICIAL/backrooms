package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.bacteria.BacteriaSounds;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Bacteria: it goes up over you before you've turned, and your view is wrenched straight up after it. It hangs there spread out, still, four claws in the corners. Then it lets go. */
final class BacteriaDrop extends Scene {
    private static final float DROPS = 1650, HIT = 1880, END = 2800, MIDDLE = 1.75f;
    private static final Track TURN = Track.from(0).hold(60).soft(480, 1), CLIMB = Track.from(0).hold(110).soft(520, 1), UP = Track.from(0).hold(260).in(560, 1.07f).out(680, .97f).soft(800, 1),
            DROP = Track.from(0).hold(DROPS).in(HIT, 1), LAST = Track.from(.62f).hold(HIT).out(HIT + 130, .52f).even(END, .40f),
            FOV = Track.from(70).hold(700).soft(DROPS, 82).in(HIT, 92).out(HIT + 100, 66).even(END, 60), ROLL = Track.from(0).hold(280).soft(620, -9).even(DROPS, -4).in(HIT, 12).out(HIT + 120, 5);
    private static final List<Cue> CUES = List.of(new Cue(620, BacteriaSounds.AMBIENT, 1.2f, .8f, false), new Cue(HIT, BacteriaSounds.SCREECH, 1, 1, true));

    BacteriaDrop() {
        super("Bacteria: the ceiling", "the ceiling", "wrenched straight up", "limbs at all four corners", "still, then drops and rights itself", "its lump of a head: no face", "a wet shine on black", "a click, a pause, its screech", "2.8 s", "hard cut");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return HIT; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, UP, CLIMB, DROP, LAST, FOV, ROLL); }

    @Override
    public void shoot(Shot s, float ms) {
        float climb = CLIMB.get(ms), drop = DROP.get(ms), top = (float) (s.ceiling - s.floor) - .3f;
        stand(s, far(s, 1.7f, 1));
        Vec3 from = s.at, over = new Vec3(s.eye.x, s.floor + top - MIDDLE, s.eye.z).add(Shot.way(s.towards).scale(.75)), down = new Vec3(s.eye.x, s.floor, s.eye.z).add(Shot.way(s.towards).scale(Math.min(1.05, s.room - .3)));
        s.at = from.lerp(over, climb).lerp(down, drop);
        s.main.pivot = MIDDLE;
        tip(s.main, s.bodyYaw, Mth.lerp(drop, 90 * climb, 17));
        turn(s, TURN.get(ms));
        s.pitch = Mth.lerp(UP.get(ms), s.pitch, -86);
        s.lens = new Vec3(s.eye.x, Mth.lerp(UP.get(ms), s.eye.y, s.floor + 1.25), s.eye.z);
        if (drop > 0) level(s, s.point("body/torso/head", 0, -5, -3), LAST.get(ms), drop);
        s.roll = ROLL.get(ms) + (ms > HIT ? shake(ms, .06f) * 1.4f : 0);
        s.fov = FOV.get(ms);
        s.key = 15;
        s.whip = speed(UP, ms, 90);
        s.rush = ms > DROPS && ms < HIT + 60 ? Mth.sin((ms - DROPS) / (HIT + 60 - DROPS) * Mth.PI) : 0;
        s.fringe = jolt(ms, HIT);
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float hang = CLIMB.get(ms) * (1 - DROP.get(ms)), grab = DROP.get(ms), jerk = ms > HIT ? shake(ms, .09f) * .05f : 0;
        if (CLIMB.get(ms) <= 0) return;
        for (int i = 0; i < 2; i++) {
            float o = i == 0 ? 1 : -1;
            b.set("body/torso/arm" + i, -.25f * hang - 1.5f * grab, 0, o * (1.75f * hang + .25f * grab));
            b.set("body/torso/arm" + i + "/fore", -.35f * hang - .5f * grab, 0, o * (.35f * hang - .45f * grab));
            b.set("body/leg" + i, -.2f * hang, 0, o * 1.05f * hang);
            b.set("body/leg" + i + "/shin", .25f * hang, 0, -o * .3f * hang);
        }
        b.set("body/torso", .06f * hang + .1f * grab, 0, 0);
        // its head, coming round to you in clicks
        b.set("body/torso/head", jerk, Mth.floor(Mth.clamp((ms - 700) / 700, 0, 1) * 4) / 4f * .5f * hang + jerk, Mth.floor(Mth.clamp((ms - 700) / 700, 0, 1) * 4) / 4f * .7f * hang - .22f * grab);
    }
}
