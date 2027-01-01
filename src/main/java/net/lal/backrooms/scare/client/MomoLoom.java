package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.momo.client.MomoRenderState;
import net.lal.backrooms.momo.client.MomoRig;
import net.lal.backrooms.momo.sound.MomoSounds;
import org.joml.Vector3f;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Momo's third, when she's behind you: something tips your head back, and back, until you see her upside down, standing over you, her hair hanging down past your face. She comes down slowly, smiling the wrong way up. */
final class MomoLoom extends Scene {
    private static final float SNAP = 2860, BITE = 3040, END = 3100;
    private static final Track TIP = Track.from(0).hold(320).soft(900, .34f).soft(1000, .32f).soft(1750, 1), NEAR = Track.from(0).hold(60).soft(800, 1), SINK = Track.from(0).hold(320).soft(1750, 1),
            FOV = Track.from(70).hold(1500).soft(SNAP, 58).in(BITE, 80), DROP = Track.from(0).hold(1250).soft(2100, .9f).even(SNAP, .96f).in(BITE, 1), LAST = Track.from(.50f).hold(SNAP).in(BITE, .16f);
    private static final Track TILT = Track.from(0).hold(1500).soft(SNAP, .12f), JAW = Track.from(0).hold(1900).soft(2500, .16f).hold(SNAP).in(BITE, .62f), LEAN = Track.from(0).hold(500).soft(1700, .42f).soft(SNAP, .55f);
    private static final List<Cue> CUES = List.of(new Cue(150, MomoSounds.STALK, 1, 1, false));

    MomoLoom() {
        super("Momo 3: looking down", "above, over your shoulder", "tips back until it's upside down", "her hair, hanging", "a slow drop", "her smile, wrong way up", "dim, only her face", "clucking, then nothing", "3.1 s", "hard cut on the bite");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return BITE; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TIP, NEAR, SINK, FOV, DROP, LAST); }

    /** Only from behind, with room there for her. */
    @Override public boolean suits(Shot s) { return Math.abs(Mth.wrapDegrees(s.bearing - s.wasYaw)) > 115 && s.rooms.free(s.bearing) > 1.2; }

    private static float[] how(float ms) { return new float[]{TILT.get(ms), JAW.get(ms), LEAN.get(ms), 0, 0}; }

    @Override
    public void shoot(Shot s, float ms) {
        s.towards = s.bearing;
        stand(s, Mth.lerp(NEAR.get(ms), far(s, 1.6f, .9f), .78f));
        Vector3f f = MomoRig.face(how(ms), ms / 50);
        Vec3 way = Shot.way(s.towards), face = s.at.add(way.scale(-f.z)).add(Shot.way(s.towards + 90).scale(f.x)).add(0, f.y, 0);
        s.lens = new Vec3(s.eye.x, Mth.lerp(SINK.get(ms), s.eye.y, s.floor + .95), s.eye.z);
        Vec3 off = way.scale(-.86).add(0, -.5, 0).normalize();                    // (up at her, from under her chin of hair)
        s.lens = s.lens.lerp(face.add(off.scale(LAST.get(ms))), DROP.get(ms));
        // looking away from her the whole time, only further and further back
        float up = (float) Math.toDegrees(Math.atan2(face.y - s.lens.y, Math.max(.05, Math.hypot(face.x - s.lens.x, face.z - s.lens.z))));
        s.yaw = s.wasYaw + Mth.wrapDegrees(s.towards + 180 - s.wasYaw) * Math.min(1, TIP.get(ms) * 1.6f);
        s.pitch = Mth.lerp(TIP.get(ms), s.wasPitch, up - 180);
        s.roll = 4 * Mth.sin(ms * .0022f) * TIP.get(ms);
        s.fov = FOV.get(ms);
        s.dim = 9;
        s.key = 10;
        s.close = .32f * TIP.get(ms);
        s.rush = ms > SNAP ? (ms - SNAP) / (END - SNAP) * .8f : 0;
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof MomoRenderState m)) return;
        m.scare = how(ms);
        m.frozen = false;
        m.dance = -1;
        m.momoState = net.lal.backrooms.momo.ai.MomoState.OBSERVING;
        m.attack = ms < SNAP ? 0 : 1;
    }
}
