package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.lattice.Oosna;
import net.lal.backrooms.lattice.client.OosnaRenderState;
import net.lal.backrooms.lattice.client.OosnaRig;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Oosna: a tentacle has you round the middle, and you go to him across the floor. The others come round the sides of what you see. There's a gap left, and he looks at you through it for as long as it's open. */
final class OosnaWrap extends Scene {
    private static final float WRAPS = 1500, GAP = 2050, END = 3400;
    private static final Track TURN = Track.from(0).hold(260).soft(820, 1), THROW = Track.from(0).hold(60).out(330, 1), LASH = Track.from(0).hold(60).soft(140, 1).hold(1380).soft(WRAPS + 60, 0),
            DRAG = Track.from(0).hold(420).soft(860, .45f).soft(940, .42f).soft(1420, 1), UP = Track.from(0).hold(900).soft(1700, 1), NEAR = Track.from(0).hold(1700).soft(GAP, .7f).even(END, 1), SHUTS = Track.from(0).hold(WRAPS).soft(GAP, .45f).hold(2350).soft(END - 60, 1),
            FOV = Track.from(70).soft(1400, 76).soft(GAP, 58).even(END, 50), ROLL = Track.from(0).hold(300).soft(620, -11).soft(1000, 6).soft(1500, -3).soft(END, 7);
    private static final List<Cue> CUES = List.of(new Cue(120, Oosna.LASH, .9f, 1, false), new Cue(GAP, Oosna.NOTICE, .55f, 1, true));

    OosnaWrap() {
        super("Oosna: wrapped", "round you, from all sides", "dragged across to him", "tentacles, round the lens", "wraps, then pulls", "his face, through a gap", "shut out by the tentacles", "his notice, very deep", "3.4 s", "the gap closes");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return GAP; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, DRAG, UP, NEAR, FOV, ROLL); }

    @Override
    public void shoot(Shot s, float ms) {
        float from = far(s, 2.4f, 1.5f), drag = DRAG.get(ms), near = NEAR.get(ms);
        stand(s, from);
        turn(s, TURN.get(ms));
        Vec3 way = Shot.way(s.towards), face = s.rig(OosnaRig.face((OosnaRenderState) Scares.now(s.main)));
        double off = Mth.lerp(drag, from, Math.min(from, 1.95));
        s.lens = new Vec3(s.at.x, s.eye.y - .35 * Mth.sin(drag * Mth.PI), s.at.z).subtract(way.scale(off));
        Vec3 to = new Vec3(face.x, face.y - .06, face.z).subtract(way.scale(Mth.lerp(near, 1.72, 1.40)));
        s.lens = s.lens.lerp(to, UP.get(ms));
        s.look(face, Math.min(1, TURN.get(ms)) * .9f);
        s.roll = ROLL.get(ms);
        s.fov = FOV.get(ms);
        s.dim = Math.round(Mth.lerp(SHUTS.get(ms), 13, 4));
        s.key = Math.round(Mth.lerp(SHUTS.get(ms), 11, 3));
        s.lights = 1 - .55f * SHUTS.get(ms);
        s.close = Mth.clamp((ms - 2400) / 960, 0, 1);
        s.whip = speed(TURN, ms, Mth.wrapDegrees(s.towards - s.wasYaw));
        s.fringe = jolt(ms, GAP) * .5f;
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof OosnaRenderState o)) return;
        o.watching = true;
        o.retract = 0;
        o.walk = o.run = o.crawl = o.climb = o.flinch = o.reach = 0;
        o.hold = 0;
        float throwing = LASH.get(ms);
        o.lash = throwing;
        o.lashSide = 0;
        if (throwing > 0) {
            Vec3 sh = net.lal.backrooms.lattice.OosnaEntity.shoulderOffset(s.bodyYaw, 0), you = new Vec3(s.lens.x, s.lens.y - .38, s.lens.z).subtract(s.at), end = sh.lerp(you, Math.min(1, THROW.get(ms)));
            o.shX = sh.x; o.shY = sh.y; o.shZ = sh.z;
            o.tipX = end.x; o.tipY = end.y; o.tipZ = end.z;
        }
        o.scare = ms < WRAPS ? -1 : 1 - SHUTS.get(ms);
    }
}
