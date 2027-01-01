package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.collective.WallflowerSounds;
import net.lal.backrooms.collective.client.WallflowerRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Wallflower: a line down the air, the edge of a sheet of wallpaper. It turns to you and it's a page with somebody on it; the page comes off flat, unfolds, and shuts on you. */
final class WallflowerPage extends Scene {
    private static final float OPEN = 1700, END = 2500;
    private static final Track TURN = Track.from(0).hold(60).soft(640, 1), EDGE = Track.from(0).out(260, 1).hold(720).soft(1150, 0), COME = Track.from(0).hold(300).soft(1350, 1), DEEP = Track.from(1).out(160, 0).hold(1200).soft(OPEN, 1),
            NEAR = Track.from(0).hold(1420).in(OPEN, 1), FOV = Track.from(70).soft(1300, 60).in(OPEN, 76).even(END, 66), SHUT = Track.from(0).hold(OPEN + 330).in(END - 30, 1);
    private static final List<Cue> CUES = List.of(new Cue(200, WallflowerSounds.RATTLE, 1, .8f, false), new Cue(OPEN, WallflowerSounds.STRIKE, 1, 1, true));

    WallflowerPage() {
        super("Wallflower: the page", "out of a wall", "turned to a wall you passed", "a paper edge", "peels, unfolds", "a blank grey face", "flat, no shadow", "paper tearing, then nothing", "2.5 s", "the page folds shut");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return OPEN; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, COME, NEAR, FOV, SHUT); }

    @Override
    public void shoot(Shot s, float ms) {
        stand(s, Mth.lerp(COME.get(ms), far(s, 1.7f, 1.05f), 1.02f));
        s.bodyYaw += 90 * EDGE.get(ms);                                          // edge on, then the page turns
        turn(s, TURN.get(ms));
        s.lens = s.eye;
        s.key = 15;
        Vec3 f = s.point("body/chest/neck/head", 0, -4, -2.5f);
        s.look(f, .9f * Mth.clamp(TURN.get(ms), 0, 1));
        float near = NEAR.get(ms);
        if (near > 0) level(s, f, Mth.lerp(Mth.clamp((ms - OPEN) / 600, 0, 1), .56f, .42f), near);
        s.fov = FOV.get(ms);
        s.shut = SHUT.get(ms);
        s.fringe = jolt(ms, OPEN) * .5f;
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        state.shadowPieces.clear();
        if (!(state instanceof WallflowerRenderState w)) return;
        w.form = 0;
        w.hasBlock = false;
        w.tint = 0xFFFFFFFF;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float deep = DEEP.get(ms), reach = NEAR.get(ms), turned = 1 - EDGE.get(ms);
        b.root().zScale = Mth.lerp(deep, .03f, 1);
        b.at("body/chest/back_ribs").visible = b.at("body/chest/flap_r").visible = b.at("body/chest/flap_l").visible = deep > .02f;
        b.at("body/chest/flap_r").yRot = -Mth.lerp(deep, 0, 1.5f);
        b.at("body/chest/flap_l").yRot = Mth.lerp(deep, 0, 1.5f);
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "body/chest/arm_r" : "body/chest/arm_l";
            float o = i == 0 ? 1 : -1;
            b.set(n, -1.35f * deep, 0, o * Mth.lerp(deep, .06f, .75f) * turned);
            b.set(n + "/fore", -.5f * deep - .4f * reach, 0, -o * .9f * deep);
        }
        b.at("body/chest/neck/head").zRot = .5f * deep * (1 - reach);
        b.at("body/chest/neck/head").yRot = 0;
    }
}
