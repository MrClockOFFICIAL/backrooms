package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.momo.client.MomoRenderState;
import net.lal.backrooms.momo.client.MomoRig;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Momo's first. She's where she was when she got you, and never jumps to anywhere else: one foot comes round your head, and she hauls your view round to her with it, in two pulls,
 * across the floor. She holds you there, on one leg, staring, her head tipping over too far. Then the other foot takes hold too and she pulls you into her face.
 */
final class MomoClamp extends Scene {
    private static final float GRAB = 240, SNAP = 1680, HIT = 1800, END = 2650;
    // how far you've been turned to her (one pull, it gives a little, another); how much of the way across the floor; how high; the knock at the end
    private static final Track TURN = Track.from(0).hold(GRAB - 20).soft(620, .5f).soft(710, .46f).soft(1080, 1.03f).soft(1200, 1),
            HAUL = Track.from(0).hold(GRAB + 60).soft(620, .35f).soft(710, .33f).soft(1120, 1),
            DOWN = Track.from(0).hold(GRAB).soft(1150, 1),
            ROLL = Track.from(0).hold(GRAB - 60).out(GRAB + 50, 4).soft(560, 9).soft(710, 4).soft(960, 8).soft(1200, 0).hold(SNAP).in(HIT, -7).out(HIT + 60, 4).soft(HIT + 130, 0),
            JERK = Track.from(0).hold(GRAB - 60).out(GRAB + 20, 3).soft(480, -5).soft(710, 1).soft(940, -4).soft(1200, 0),
            FOV = Track.from(70).hold(1100).even(SNAP, 64).in(HIT, 78).out(HIT + 90, 62).even(END, 58),
            KNOCK = Track.from(0).hold(HIT - 20).out(HIT + 25, .10f).soft(HIT + 110, 0),
            CLOSE = Track.from(0).hold(SNAP).in(HIT, 1), LAST = Track.from(.54f).hold(HIT).out(HIT + 120, .48f).even(END, .40f);
    private static final Track TILT = Track.from(.05f).hold(1080).soft(1620, 1.15f).hold(SNAP).out(HIT, .12f).even(END, .2f),
            JAW = Track.from(0).hold(SNAP).in(HIT, .46f).even(END, .56f), LEAN = Track.from(0).hold(SNAP).in(HIT, .3f),
            FIRST = Track.from(0).soft(GRAB, 1), SECOND = Track.from(0).hold(SNAP - 30).out(HIT - 25, 1);
    private static final List<Cue> CUES = List.of(new Cue(HIT, MomoSounds.ATTACK_SCREAM, 1, 1, true));

    MomoClamp() {
        super("Momo 1: the head clamp", "where she stood", "hauled round to her, then clamped still", "one foot round your head", "two pulls, still, then a snap", "eyes and jaw", "the room's", "her scream, once", "2.65 s", "hard cut");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return HIT; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, HAUL, DOWN, ROLL, JERK, FOV, KNOCK, CLOSE, LAST); }

    private static float[] hold(Shot s, float ms) {
        float live = ms > HIT ? 1 : 0, one = FIRST.get(ms), two = SECOND.get(ms);
        boolean right = Mth.wrapDegrees(s.towards - s.wasYaw) >= 0;             // (round the far side of your head: that's what it pulls on)
        return new float[]{TILT.get(ms), JAW.get(ms) + live * .05f * Mth.sin(ms * .045f), LEAN.get(ms), right ? one : two, right ? two : one,
                0, (float) (s.lens.y - s.at.y) * 16, (float) -Math.hypot(s.lens.x - s.at.x, s.lens.z - s.at.z) * 16, (s.yaw - s.towards) * Mth.DEG_TO_RAD, 1 - CLOSE.get(ms)};
    }

    @Override
    public void shoot(Shot s, float ms) {
        Vec3 way = Shot.way(s.towards);
        Vector3f face = MomoRig.face(new float[]{TILT.get(ms), JAW.get(ms), LEAN.get(ms), 0, 0}, ms / 50);       // (blocks from her feet: across, up, in front)
        // her place: her own (if she was touching you, half a step back, so there's a picture)
        float from = s.stood != null ? s.dist : 1.9f;
        from = Math.min(Math.max(from, 1.3f), Math.max(.9f, s.room - .3f));
        s.at = new Vec3(s.eye.x, s.stood != null ? s.stood.y : s.floor, s.eye.z).add(way.scale(from));
        float stare = Math.min(from, 1.75f + face.z), away = Mth.lerp(CLOSE.get(ms), Mth.lerp(HAUL.get(ms), from, stare), LAST.get(ms) + face.z) + KNOCK.get(ms);
        double up = s.at.y + face.y + .02 - .15 * CLOSE.get(ms);                  // (at the end from a little below, looking up at her)
        s.lens = new Vec3(s.at.x, Mth.lerp(DOWN.get(ms), s.eye.y, up), s.at.z).subtract(way.scale(away));
        s.bodyYaw = s.towards + 180;
        float span = Mth.wrapDegrees(s.towards - s.wasYaw), turn = TURN.get(ms), pulled = Math.min(1, Math.abs(span) / 70), side = span < 0 ? -1 : 1;
        s.yaw = s.wasYaw + span * turn;
        float aim = (float) Math.toDegrees(Math.atan2(s.lens.y - (s.at.y + face.y - .035f), Math.max(.2f, away - face.z)));
        s.pitch = Mth.lerp(Math.min(1, turn), s.wasPitch, aim) + JERK.get(ms);
        s.roll = ROLL.get(ms) * side * (ms < SNAP ? .4f + .6f * pulled : 1);
        s.fov = FOV.get(ms);
        s.key = ms < SNAP ? 6 : 12;
        s.whip = ms > GRAB && ms < 1150 ? Mth.clamp(Math.abs(TURN.get(ms + 8) - TURN.get(ms - 8)) * Math.abs(span) / 16, 0, .6f) : 0;
        s.rush = ms > SNAP && ms < HIT + 60 ? Mth.sin((ms - SNAP) / (HIT + 60 - SNAP) * Mth.PI) : 0;
        s.fringe = ms >= HIT ? Math.max(0, 1 - (ms - HIT) / 260) : 0;
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof MomoRenderState m)) return;
        m.scare = hold(s, ms);
        m.frozen = false;
        m.dance = -1;
        m.momoState = ms < SNAP ? net.lal.backrooms.momo.ai.MomoState.OBSERVING : net.lal.backrooms.momo.ai.MomoState.HUNTING;     // (for her two rare looks, which have no pose of their own for this)
        m.attack = ms < HIT ? 0 : 1;
    }
}
