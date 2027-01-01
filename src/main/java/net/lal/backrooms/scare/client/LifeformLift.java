package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.fisher_mill.BlobSounds;
import net.lal.backrooms.momo.client.LifeformRig;
import net.lal.backrooms.momo.client.SlimeWalkerRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Fisher Mill Lifeform: it's in no hurry. It walks up, takes you in both hands, and lifts you up the length of itself, past its chest, to a head that has no face, and turns that to you. */
final class LifeformLift extends Scene {
    private static final float FACE = 3700, END = 4800;
    private static final Track TURN = Track.from(0).hold(100).soft(1000, 1), WALK = Track.from(0).hold(100).soft(1600, 1), GRAB = Track.from(0).hold(1450).soft(2150, 1), LIFT = Track.from(0).hold(2150).soft(2700, .45f).soft(2800, .42f).soft(3500, 1),
            NEAR = Track.from(0).hold(2900).soft(4300, 1), LOOK = Track.from(0).hold(2700).soft(FACE, 1), FOV = Track.from(70).hold(2000).soft(4300, 60), SWING = Track.from(0).hold(2100).soft(2500, -5).soft(3000, 5).soft(3500, 0),
            CLOSE = Track.from(0).hold(2200).even(4150, .3f).soft(END - 80, 1);
    private static final List<Cue> CUES = List.of(new Cue(80, BlobSounds.WALKER_STEP, .8f, .9f, false), new Cue(700, BlobSounds.WALKER_STEP, .75f, .9f, false), new Cue(1350, BlobSounds.WALKER_STEP, .7f, .9f, false), new Cue(2050, BlobSounds.WALKER_AMBIENT, .7f, 1, false));

    LifeformLift() {
        super("Lifeform: lifted", "straight on, slowly", "lifted up its body", "a hand round you", "slow, wet, heavy", "a blank head, turning to you", "the room's, closing from the edges", "low and wet, no scream", "4.8 s", "the dark closes in");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return FACE; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, LIFT, NEAR, FOV, SWING); }

    @Override
    public void shoot(Shot s, float ms) {
        float from = far(s, 2, 1.45f), walk = WALK.get(ms), lift = LIFT.get(ms);
        stand(s, Mth.lerp(walk, from, Math.min(from, 1.5f)));
        turn(s, TURN.get(ms));
        Vec3 face = s.rig(LifeformRig.face((SlimeWalkerRenderState) Scares.now(s.main)));
        s.lens = s.eye.add(0, -.42 * GRAB.get(ms) * (1 - lift), 0);
        // held out in front of it, and carried up
        Vec3 held = new Vec3(s.at.x, Mth.lerp(lift, s.lens.y, face.y + .05), s.at.z).add(Shot.way(s.towards).scale(-(Mth.lerp(NEAR.get(ms), 1.15, .72) + .8 * (1 - Mth.smoothstep(Mth.clamp((lift - .7f) / .3f, 0, 1)))) - Math.max(0, face.subtract(s.at).dot(Shot.way(s.bodyYaw)))));
        s.lens = s.lens.lerp(held, Math.min(1, GRAB.get(ms)));
        s.look(face, (.30f + .70f * lift) * Mth.clamp(TURN.get(ms), 0, 1));
        s.roll = SWING.get(ms) + Mth.sin(ms * .0019f) * 2.2f * GRAB.get(ms);
        s.fov = FOV.get(ms);
        s.key = 8;
        s.close = CLOSE.get(ms);
        s.murk = .2f * NEAR.get(ms);
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof SlimeWalkerRenderState w)) return;
        w.emerge = 1;
        w.crouch = Mth.clamp((float) (4 - s.ceiling + s.floor) * .5f, 0, .6f);   // (it stoops under a low ceiling)
        w.attack = .5f * GRAB.get(ms);
        w.walkAnimationSpeed = .4f * Mth.sin(Mth.clamp(ms / 1500, 0, 1) * Mth.PI);
        w.walkAnimationPos = WALK.get(ms) * 5;
        w.yRot = -58 * (1 - LOOK.get(ms));
        w.xRot = 0;
    }
}
