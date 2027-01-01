package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.fisher_mill.BlobSounds;
import net.lal.backrooms.momo.client.BlobRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The blob: your view is tipped down at the floor, at it, and the floor gives. It comes up over you like milk boiling over, and you're in it. */
final class BlobSurge extends Scene {
    private static final float IN = 1430, END = 2300;
    private static final Track TURN = Track.from(0).hold(60).soft(620, 1), DOWN = Track.from(0).hold(160).soft(760, 1).hold(1050).soft(IN, .7f), SINK = Track.from(0).hold(560).soft(1000, .55f).soft(1080, .5f).in(IN, 1).soft(END, 1.25f),
            SURGE = Track.from(0).hold(800).in(IN, 1), SWELL = Track.from(0).hold(150).soft(300, .12f).soft(560, 0).soft(900, .15f).in(IN, 1).soft(END, 1.5f), FOV = Track.from(70).hold(900).in(IN, 86).even(END, 96),
            ROLL = Track.from(0).hold(560).soft(1050, -7).in(IN, 6).soft(END, 14);
    private static final List<Cue> CUES = List.of(new Cue(150, BlobSounds.HEARTBEAT, 1, 1, false), new Cue(760, BlobSounds.HEARTBEAT, .85f, 1, false), new Cue(IN, BlobSounds.BURST, .6f, 1, true));

    BlobSurge() {
        super("Blob: swallowed", "the floor", "tips down and sinks", "slime, over the lens", "one surge", "grey slime, wall to wall", "dims, as if through milk", "a muffled heartbeat, then a thump", "2.3 s", "your view is swallowed");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return IN; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, DOWN, SINK, FOV, ROLL); }

    @Override
    public void shoot(Shot s, float ms) {
        float surge = SURGE.get(ms), from = far(s, 1.4f, 1.0f);
        stand(s, Mth.lerp(surge, from, .30f));
        s.main.size = 1 + SWELL.get(ms) * .9f;
        turn(s, TURN.get(ms));
        float sink = SINK.get(ms);
        s.lens = new Vec3(s.eye.x, Mth.lerp(sink, s.eye.y, s.floor + .55), s.eye.z);
        float down = (float) Math.toDegrees(Math.atan2(s.lens.y - s.floor - .35 * s.main.size, Math.max(.45, Mth.lerp(surge, from, .5f))));
        s.pitch = Mth.lerp(DOWN.get(ms), s.pitch, down);
        s.roll = ROLL.get(ms);
        s.fov = FOV.get(ms);
        s.key = 7;
        s.murk = Mth.clamp((ms - 900) / (IN - 900), 0, 1);
        int milk = Math.round(255 * (.62f * Mth.clamp((ms - IN + 90) / 130, 0, 1) + .2f * Mth.clamp((ms - IN) / 700, 0, 1)));
        s.shade = milk << 24 | 0xA9A89C;
        s.close = Mth.clamp((ms - IN) / (END - IN), 0, 1);
        s.lights = 1 - .6f * Mth.clamp((ms - 900) / 900, 0, 1);
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof BlobRenderState b)) return;
        b.grown = 1;
        b.split = 0;
        b.ageInTicks = ms / 50 * 1.8f;
    }
}
