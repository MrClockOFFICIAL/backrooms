package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.stilllife.StillLifeSounds;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A Still Life: nothing moves. There's a frame missing, and then you're looking at somebody's face, very close, that isn't the face that goes with those clothes and doesn't move either. */
final class StillLifeCut extends Scene {
    private static final float MISSING = 470, THUD = 1540, END = 1600;
    private static final Track CUT = Track.from(0).cut(MISSING, 1), FOV = Track.from(70).cut(MISSING, 58);
    private static final List<Cue> CUES = List.of(new Cue(THUD, StillLifeSounds.THUD, 1, 1, true));

    StillLifeCut() {
        super("Still Life: the missing frame", "where you're looking", "one dropped frame", "nothing", "no movement at all", "the wrong skin's face", "unchanged", "none, then one flat thud", "1.6 s", "hard cut on the thud");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return THUD; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(CUT, FOV); }

    @Override
    public void shoot(Shot s, float ms) {
        stand(s, far(s, 1.4f, .95f));
        s.lens = s.eye;
        s.yaw = s.wasYaw;
        s.pitch = s.wasPitch;
        s.fov = FOV.get(ms);
        s.key = 7;
        if (CUT.get(ms) > 0) {
            Vec3 f = s.point("head", 0, -4, -4);
            s.lens = new Vec3(f.x, f.y + .02, f.z).subtract(Shot.way(s.towards).scale(.52));
            s.look(f, 1);
        }
        if (ms >= MISSING && ms < MISSING + 60) s.shade = 0xFF000000;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        var h = b.at("head");
        h.yRot = 0;
        h.xRot = 0;
    }
}
