package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.LevelSounds;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The dust storm. There's nobody in it. It pushes you round and over, brown and then grey; for a frame or two there are tall shapes standing in it, and then you can't see those either. */
final class StormWall extends Scene {
    private static final int SHAPES = 3, TALL = 15;
    private static final float ON = 1300, END = 3800;
    private static final Track TURN = Track.from(0).hold(150).soft(1100, .85f).soft(2200, .6f), PUSH = Track.from(0).hold(350).soft(1000, .3f).soft(1150, .22f).in(ON, .5f).soft(3000, 1), LEAN = Track.from(0).hold(500).soft(ON, 9).soft(1800, -13).soft(3000, -4),
            SINK = Track.from(0).hold(1700).soft(3300, 1), IN = Track.from(0).hold(150).soft(900, .35f).in(ON, .92f).even(2500, 1), FOV = Track.from(70).soft(ON, 82).soft(3000, 66);
    private static final List<Cue> CUES = List.of(new Cue(0, LevelSounds.STORM_WARNING, 1, 1, false));

    StormWall() {
        super("Dust storm: rolled over", "the wind's side", "pushed, swaying", "grit", "a wall, rolling over", "tall shapes, for a few frames", "brown, then grey", "a roar, going muffled", "3.8 s", "fades to dark");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return ON; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, PUSH, LEAN, SINK, FOV); }

    @Override
    public List<Actor> cast(ClientLevel l, Shot s) { return java.util.stream.IntStream.range(0, SHAPES * TALL).mapToObj(i -> new Actor(l, Blocks.COAL_BLOCK.defaultBlockState())).toList(); }

    @Override
    public void shoot(Shot s, float ms) {
        s.towards = s.bearing;
        stand(s, s.dist);
        Vec3 way = Shot.way(s.towards), across = Shot.way(s.towards + 90);
        turn(s, TURN.get(ms));
        float push = PUSH.get(ms), gust = shake(ms, .0042f), sink = SINK.get(ms);
        double back = Math.min(1.4, Math.max(0, s.rooms.free(s.towards + 180) - .35));
        s.lens = new Vec3(s.eye.x, Mth.lerp(sink, s.eye.y, s.floor + .7), s.eye.z).add(way.scale(-back * push)).add(across.scale(gust * .10 * push));
        s.yaw += gust * 9 * push;
        s.pitch += LEAN.get(ms) + shake(ms + 900, .0055f) * 5 * push;
        s.roll = shake(ms + 300, .0036f) * 11 * push + 12 * sink;
        s.fov = FOV.get(ms);
        float in = IN.get(ms), grey = Mth.clamp((ms - 1500) / 1300, 0, 1);
        s.fog = Mth.lerp(in, 26, 1.7f);
        s.fogColor = mix(0x8A6338, 0x77736C, grey);
        s.shade = Math.round(255 * (.62f * in + .12f * gust * in)) << 24 | mix(0x7A5228, 0x5F5C57, grey);
        s.murk = in * .8f;
        s.lights = 1 - .6f * in;
        s.close = Mth.clamp((ms - 2700) / 1050, 0, 1);
        float out = Mth.clamp((ms - 2900) / 850, 0, 1);
        s.shade = Math.round(Mth.lerp(out, s.shade >>> 24, 255)) << 24 | mix(s.shade & 0xFFFFFF, 0x050505, out);
        // tall, standing in it: a few frames each, and never in the same place
        int which = ms > 1500 && ms < 1590 ? 0 : ms > 1880 && ms < 1990 ? 1 : ms > 2240 && ms < 2330 ? 2 : -1;
        for (int i = 0; i < s.cast.size(); i++) {
            Actor a = s.cast.get(i);
            int shape = i / TALL, up = i % TALL;
            a.hidden = shape != which;
            a.size = up == TALL - 1 ? .25f : up == TALL - 2 ? .08f : up == TALL - 3 ? .34f : .24f - .004f * up;
            a.at = s.lens.add(Shot.way(s.yaw + new float[]{-17, 21, -4}[shape]).scale(new float[]{2.3f, 1.9f, 1.35f}[shape]));
            a.at = new Vec3(a.at.x + .012 * up * (shape - 1), s.floor + up * .165, a.at.z);
            a.dim = 0;
        }
        if (which >= 0) { s.shade = Math.round(255 * .34f) << 24 | s.shade & 0xFFFFFF; s.fog = 5; s.murk = .4f; }
    }

    private static int mix(int a, int b, float k) {
        return Math.round(Mth.lerp(k, a >> 16 & 255, b >> 16 & 255)) << 16 | Math.round(Mth.lerp(k, a >> 8 & 255, b >> 8 & 255)) << 8 | Math.round(Mth.lerp(k, a & 255, b & 255));
    }
}
