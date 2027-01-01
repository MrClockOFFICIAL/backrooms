package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.level1.Level1Sounds;
import net.lal.backrooms.level1.client.SmilerRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Smilers: every light goes. Nothing, and nothing, and then a grin, a long way off, in no hurry to be anything else. Then it isn't a long way off. */
final class SmilerDark extends Scene {
    private static final float OUT = 430, SHOWS = 1150, RUSH = 2050, HIT = 2290, SHUT = 2400, END = 3100;
    private static final Track LIGHTS = Track.from(1).cut(110, .25f).cut(170, .9f).cut(250, .15f).cut(290, .6f).cut(OUT, 0), TURN = Track.from(0).hold(80).soft(OUT + 200, 1), FAR = Track.from(1).hold(RUSH).in(HIT, 0), JAW = Track.from(0).hold(RUSH).out(RUSH + 90, 1).hold(HIT + 60).in(SHUT, 0),
            FOV = Track.from(70).hold(SHOWS).even(RUSH, 58).in(HIT, 88).out(HIT + 110, 70).even(END, 62);
    private static final List<Cue> CUES = List.of(new Cue(HIT, Level1Sounds.SMILER_SCREAM, 1, 1, true), new Cue(SHUT, Level1Sounds.SMILER_CHATTER, 1.1f, .8f, false));

    SmilerDark() {
        super("Smiler: the dark", "the dark, far off", "held dead still", "nothing", "one straight rush", "eyes and a grin, nothing else", "none: the grin is the light", "total silence, then its scream", "3.1 s", "its teeth shut, and the grin goes out");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return HIT; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(LIGHTS, TURN, FAR, JAW, FOV); }

    @Override
    public void shoot(Shot s, float ms) {
        float back = Math.max(far(s, 2, 1), Math.min(5.6f, s.room - .4f)), was = far(s, 2, .95f);
        stand(s, ms < OUT ? was : Mth.lerp(FAR.get(ms), 1.1f, back));
        s.main.hidden = ms > OUT && ms < SHOWS || ms > END - 170;
        turn(s, TURN.get(ms));
        s.lens = s.eye;
        s.lights = LIGHTS.get(ms);
        s.key = 0;
        s.dim = ms < OUT ? 15 : 0;
        if (ms > OUT) {
            Vec3 f = s.point("head", 0, -6.4f, -6);
            s.look(f, 1);
            if (ms > RUSH) reach(s, f, Mth.lerp(Mth.clamp((ms - HIT) / 700, 0, 1), .62f, .47f), Mth.clamp((ms - RUSH) / (HIT - RUSH), 0, 1));
            s.fog = 14;
            s.fogColor = 0;
        }
        s.fov = FOV.get(ms);
        s.roll = ms > HIT ? shake(ms, .08f) * 1.6f : 0;
        s.rush = ms > RUSH && ms < HIT + 80 ? Mth.sin((ms - RUSH) / (HIT + 80 - RUSH) * Mth.PI) : 0;
        s.fringe = jolt(ms, HIT);
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof SmilerRenderState m)) return;
        m.chasing = ms > RUSH;
        m.seed = 0;
        m.open = JAW.get(ms);
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        // it tips its head over, the whole time it's looking at you; and straightens it to come
        if (ms > OUT) {
            b.set("arm_r", 0, 0, .05f);                                        // (nothing between you and its face)
            b.set("arm_l", 0, 0, -.05f);
        }
        b.set("head", 0, 0, ms > RUSH ? 0 : .62f * Mth.clamp((ms - SHOWS) / (RUSH - SHOWS), 0, 1));
    }
}
