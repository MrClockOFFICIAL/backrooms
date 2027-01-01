package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.scare.ScareSounds;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Deathmoth: it goes up to the light, and your eyes go up after it, and dust comes down. Then it lets itself fall, and opens, and there's no light left: only the eyes on it. */
final class MothLamp extends Scene {
    private static final float ON = 1900, END = 3000, BODY = .44f;
    private static final Track TURN = Track.from(0).hold(60).soft(560, 1), RISE = Track.from(0).hold(60).soft(900, 1), UP = Track.from(0).hold(260).soft(1000, 1), DOWN = Track.from(0).hold(1450).in(ON, 1), LAST = Track.from(1.02f).hold(ON).even(END, .74f),
            OPEN = Track.from(0).hold(1450).soft(ON, 1), FOV = Track.from(70).hold(1000).soft(1700, 64).in(ON, 80).even(END, 70), SWAY = Track.from(0).soft(800, 6).soft(1500, -5).in(ON, 8).soft(END, 2);
    private static final List<Cue> CUES = List.of(new Cue(120, ScareSounds.WINGS, 1, .7f, false), new Cue(700, ScareSounds.WINGS, .95f, .8f, false), new Cue(1240, ScareSounds.WINGS, 1.05f, .9f, false), new Cue(ON, ScareSounds.CHOKE, 1, 1, true));

    MothLamp() {
        super("Deathmoth: the lamp", "out of the light", "tips up to the lamp", "dust", "a flutter, then it opens", "painted eyes on wings", "the light swings and is blotted out", "wings, and a choke", "2.9 s", "dust covers the lens");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return ON; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, UP, FOV, DOWN, SWAY); }

    @Override
    public void shoot(Shot s, float ms) {
        float rise = RISE.get(ms), down = DOWN.get(ms);
        stand(s, far(s, 1.6f, .9f));
        Vec3 top = new Vec3(s.eye.x, Math.min(s.ceiling, s.eye.y + 2.4) - 1.45, s.eye.z).add(Shot.way(s.towards).scale(Math.min(.8, s.room - .3)));
        s.lens = new Vec3(s.eye.x, s.eye.y - .3 * UP.get(ms), s.eye.z);
        turn(s, TURN.get(ms));
        s.pitch = Mth.lerp(UP.get(ms), s.pitch, -47);
        Vec3 look = Vec3.directionFromRotation(s.pitch, s.yaw), on = s.lens.add(look.scale(LAST.get(ms))).subtract(0, BODY, 0);
        double wing = Mth.sin(ms * .021f) * .10 * (1 - down);
        s.at = s.at.lerp(top, rise).lerp(on, down).add(Shot.way(s.towards + 90).scale(Mth.sin(ms * .006f) * .22 * rise * (1 - down))).add(0, wing, 0);
        s.main.pivot = BODY;
        tip(s.main, s.bodyYaw, -20 * rise * (1 - down) - 43 * down);                      // (the underside of it, square on: the eyes on its wings)
        s.main.size = 1 + .25f * down;
        s.fov = FOV.get(ms);
        s.roll = SWAY.get(ms) + shake(ms, .008f) * 1.5f;
        s.lights = Mth.lerp(Math.min(1, rise), 1, .76f + .24f * Mth.sin(ms * .0105f) * (1 - down) + .24f * down);
        s.key = ms < 1450 ? 8 : 15;
        s.murk = Mth.clamp((ms - 700) / 6000, 0, .2f);
        int dust = Math.round(255 * (.10f * Mth.clamp((ms - 500) / 900, 0, 1) + .84f * Mth.clamp((ms - ON - 520) / 420, 0, 1)));
        s.shade = dust << 24 | 0x9B8C74;
        s.fringe = jolt(ms, ON) * .6f;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float open = OPEN.get(ms), beat = Mth.sin(ms * .021f) * .8f * (1 - open), fold = 1.15f * Mth.clamp((ms - 1150) / 250, 0, 1) * (1 - open), quiver = open * Mth.sin(ms * .05f) * .03f;
        float in = 1 - .8f * Math.max(open, Mth.clamp((ms - 1150) / 250, 0, 1) * .4f);
        for (int i = 0; i < 3; i++) for (String side : new String[]{"r", "l"}) {      // (its legs drawn in, out of the way of the eyes)
            var leg = b.at("body/leg_" + side + i);
            leg.xScale = leg.yScale = leg.zScale = in;
        }
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "_r" : "_l";
            float o = i == 0 ? 1 : -1;
            b.set("body/fore" + n, 0, 0, o * (beat + fold + quiver));
            b.set("body/fore" + n + "/fore" + n + "_tip", 0, 0, o * (beat * .5f + fold * .4f));
            b.set("body/hind" + n, 0, 0, o * (beat * .8f + fold + quiver));
            b.set("body/hind" + n + "/hind" + n + "_tip", 0, 0, o * (beat * .4f + fold * .4f));
        }
    }
}
