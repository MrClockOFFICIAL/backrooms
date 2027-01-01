package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.fun.FunSounds;
import net.lal.backrooms.fun.PartygoerEntity;
import net.lal.backrooms.fun.client.PartygoerModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Partygoer that runs: on all fours, the length of the room, and off the floor. You go over backwards under it, and it blows a party horn in your face. */
final class HunterLeap extends Scene {
    private static final String HEAD = "hips/body/neck/head";
    private static final float HIT = 1080, END = 2000;
    private static final Track TURN = Track.from(0).hold(30).soft(430, 1), FOURS = Track.from(0).out(180, 1), RUNS = Track.from(0).hold(150).in(900, 1), LEAP = Track.from(0).hold(860).in(HIT, 1),
            THROWN = Track.from(0).hold(HIT - 60).out(HIT + 230, 1), LAST = Track.from(.62f).hold(HIT).out(HIT + 120, .52f).even(END, .42f), FOV = Track.from(70).even(900, 82).in(HIT, 94).out(HIT + 110, 68).even(END, 60),
            ROLL = Track.from(0).hold(HIT - 60).out(HIT + 240, 38).even(END, 31);
    private static final List<Cue> CUES = List.of(new Cue(0, FunSounds.FAR_RUN, 1.3f, 1, false), new Cue(HIT, FunSounds.HORN, 1, 1, true));

    HunterLeap() {
        super("Hunter: the leap", "down the room, on all fours", "shaken, then thrown over", "both hands", "a gallop and a leap", "a stained grin, torn at the corners", "strobing", "running feet, then a party horn", "2.0 s", "hard cut mid-horn");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return HIT; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, RUNS, THROWN, FOV, ROLL); }

    @Override
    public void shoot(Shot s, float ms) {
        float run = RUNS.get(ms), leap = LEAP.get(ms), thrown = THROWN.get(ms);
        Vec3 way = Shot.way(s.towards);
        stand(s, Mth.lerp(run, far(s, 2.6f, 1.1f), Math.min(2.0f, far(s, 2.6f, 1.1f))));
        s.at = s.at.add(0, .10 * Math.abs(Mth.sin(ms * .017f)) * (1 - leap) * FOURS.get(ms) + .30 * leap, 0).subtract(way.scale(.72 * leap));
        s.main.pivot = .75f;
        tip(s.main, s.bodyYaw, 72 * FOURS.get(ms) * (1 - .5f * leap));
        turn(s, TURN.get(ms));
        double back = Math.min(.4, Math.max(0, s.rooms.free(s.towards + 180) - .3));
        s.lens = new Vec3(s.eye.x, Mth.lerp(thrown, s.eye.y, s.floor + .55), s.eye.z).add(way.scale(-back * thrown));
        float mad = ms < HIT ? 1 + 2 * run : 2.4f;
        s.pitch += Mth.lerp(run, 0, 12) * (1 - leap) + shake(ms, .045f) * mad;
        s.yaw += shake(ms + 400, .037f) * mad;
        s.key = 11;
        if (leap > 0) reach(s, s.point(HEAD, 0, -5, -4.75f), LAST.get(ms), Mth.clamp(leap * 1.2f - .2f, 0, 1));
        s.roll = ROLL.get(ms) + shake(ms, .05f) * mad * .6f;
        s.fov = FOV.get(ms);
        s.lights = Mth.floor(ms / 170) % 2 == 0 ? 1 : .34f;
        s.rush = ms > 700 && ms < HIT + 80 ? .8f : 0;
        s.fringe = jolt(ms, HIT);
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof PartygoerModel.State p)) return;
        p.act = PartygoerEntity.STAND;
        p.time = ms / 50;
        p.stoop = 0;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float four = FOURS.get(ms), leap = LEAP.get(ms), g = ms * .017f;
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "_r" : "_l";
            float o = i == 0 ? 1 : -1;
            b.set("hips/body/arm" + n, four * Mth.lerp(leap, -1.5f + .8f * Mth.sin(g + i * .7f), -1.75f), 0, o * Mth.lerp(leap, .12f, -.55f));
            b.set("hips/body/arm" + n + "/fore", Mth.lerp(leap, -.3f, -.35f), 0, 0);
            b.set("hips/leg" + n, four * Mth.lerp(leap, -1.1f + .8f * Mth.sin(g + 2.4f + i * .7f), .3f), 0, 0);
            b.set("hips/leg" + n + "/shin", four * Mth.lerp(leap, 1.0f, .5f), 0, 0);
        }
        b.set(HEAD, -1.1f * four * (1 - leap) + .12f * leap, 0, .25f * leap);
    }
}
