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
 * Momo's second, when she comes from behind or beside you: you don't turn round. A breath; claws close over the edge of what you see; you shy away from them, and her head
 * leans in after them, sideways, slowly, dark against the light, and stops. Then she pulls you into one of her eyes.
 */
final class MomoCorner extends Scene {
    private static final float STILL = 1900, SNAP = 2150, HIT = 2270, END = 2950, BESIDE = 1.3f;
    // how far round you she is (degrees from where you look), how near, how far you shy away, how low your head goes
    private static final Track ROUND = Track.from(100).hold(800).soft(STILL, 31), NEAR = Track.from(1).soft(700, 0),
            SHY = Track.from(0).hold(420).out(760, -7).soft(STILL, -12), LEVEL = Track.from(0).soft(900, 1),
            ROLL = Track.from(0).hold(420).soft(STILL, 5).hold(SNAP).in(HIT, -11).out(HIT + 90, -4).even(END, -7),
            FOV = Track.from(70).hold(700).soft(STILL, 62).hold(SNAP).in(HIT, 74).out(HIT + 90, 56).even(END, 50),
            PULL = Track.from(0).hold(SNAP).in(HIT, 1), CLOSE = Track.from(.40f).hold(HIT).out(HIT + 120, .29f).even(END, .20f);
    private static final Track TILT = Track.from(.3f).hold(800).soft(STILL, 1.3f).hold(SNAP).out(HIT, .8f), JAW = Track.from(0).hold(SNAP).in(HIT, .4f),
            SLIP = Track.from(.6f).hold(900).soft(1500, 5.2f), CLAWS = Track.from(0).hold(260).out(640, 1);
    private static final List<Cue> CUES = List.of(new Cue(180, MomoSounds.WHISPER, 1, .8f, false), new Cue(HIT, MomoSounds.ATTACK_SCREAM, 1, 1, true));

    MomoCorner() {
        super("Momo 2: past your shoulder", "the side, past your shoulder", "shies away, then is pulled in", "claws on the frame's edge", "slow lean, then a yank", "one eye, too close", "the light behind her", "a breath, then the scream", "2.95 s", "hard cut");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return HIT; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(ROUND, NEAR, SHY, LEVEL, ROLL, FOV, PULL, CLOSE); }

    /** Not if you were looking at her; and one side of you has to be free. */
    @Override public boolean suits(Shot s) { return Math.abs(Mth.wrapDegrees(s.bearing - s.wasYaw)) > 65 && side(s) != 0; }

    /** 1: on your right, -1: on your left. */
    private static int side(Shot s) {
        int its = Mth.wrapDegrees(s.bearing - s.wasYaw) >= 0 ? 1 : -1;
        for (int k : new int[]{its, -its}) if (s.rooms.free(s.wasYaw + k * 95) > BESIDE + .3f && s.rooms.free(s.wasYaw + k * 60) > BESIDE + .3f && s.rooms.free(s.wasYaw + k * 28) > BESIDE + .3f) return k;
        return 0;
    }

    private static float[] hold(Shot s, float ms, int side) {
        float one = CLAWS.get(ms), two = PULL.get(ms);
        return new float[]{-side * TILT.get(ms), JAW.get(ms), 0, side > 0 ? two : one, side > 0 ? one : two,
                0, (float) (s.lens.y - s.at.y) * 16, (float) -Math.hypot(s.lens.x - s.at.x, s.lens.z - s.at.z) * 16, Mth.wrapDegrees(s.yaw - s.towards) * Mth.DEG_TO_RAD, 1 - two, 1 - two, SLIP.get(ms) * (1 - two)};
    }

    @Override
    public void shoot(Shot s, float ms) {
        int side = side(s) == 0 ? 1 : side(s);
        // her way to you, from where she was: round behind you, where you can't see her
        float was = Mth.wrapDegrees(s.bearing - s.wasYaw) * side, far = Math.min(s.dist, 5), near = NEAR.get(ms);
        if (was < 0) was += 360;
        s.towards = s.wasYaw + side * Mth.lerp(near, ROUND.get(ms), was);
        Vec3 way = Shot.way(s.towards), across = Shot.way(s.towards + 90);
        double up = s.stood != null ? Mth.lerp(near, s.floor, s.stood.y) : s.floor;
        s.at = new Vec3(s.eye.x, up, s.eye.z).add(way.scale(Mth.lerp(near, BESIDE, Math.max(BESIDE, far))));
        s.bodyYaw = s.towards + 180;
        // one of her eyes: the one that ends up on top
        Vector3f e = MomoRig.eye(new float[]{-side * TILT.get(ms), JAW.get(ms), 0, 0, 0}, ms / 50, side > 0 ? 1 : 0);
        Vec3 eye = s.at.add(way.scale(-e.z)).add(across.scale(e.x)).add(0, e.y, 0), level = new Vec3(s.eye.x, Mth.lerp(LEVEL.get(ms), s.eye.y, s.floor + Math.min(1.62, e.y - .10)), s.eye.z);
        Vec3 off = level.subtract(eye).normalize();
        float pull = PULL.get(ms);
        s.lens = level.lerp(eye.add(off.scale(CLOSE.get(ms))), pull);
        Vec3 to = eye.subtract(s.lens);
        float look = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), calm = s.wasYaw + side * SHY.get(ms);
        s.yaw = calm + Mth.wrapDegrees(look - calm) * pull;
        s.pitch = Mth.lerp(pull, s.wasPitch * (1 - LEVEL.get(ms)), (float) Math.toDegrees(Math.atan2(-to.y, Math.hypot(to.x, to.z))));
        s.roll = ROLL.get(ms) * side;
        s.fov = FOV.get(ms);
        s.dim = ms < SNAP ? 5 : Math.round(Mth.lerp(pull, 5, 13));
        s.key = ms < SNAP ? 0 : 13;
        s.rush = ms > SNAP && ms < HIT + 60 ? .8f * Mth.sin((ms - SNAP) / (HIT + 60 - SNAP) * Mth.PI) : 0;
        s.fringe = ms >= HIT ? Math.max(0, 1 - (ms - HIT) / 260) : 0;
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof MomoRenderState m)) return;
        m.scare = hold(s, ms, side(s) == 0 ? 1 : side(s));
        m.frozen = false;
        m.dance = -1;
        m.momoState = ms < SNAP ? net.lal.backrooms.momo.ai.MomoState.OBSERVING : net.lal.backrooms.momo.ai.MomoState.HUNTING;
        m.attack = ms < HIT ? 0 : 1;
    }
}
