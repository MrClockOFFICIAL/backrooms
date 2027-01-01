package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.fisher_mill.MomolingEntity;
import net.lal.backrooms.momo.client.MomoRenderState;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The momolings: you're pulled down to the floor, and they pour in from every side and climb over each other to look at you. */
final class Swarm extends Scene {
    private static final float ALL = 1750, END = 2400;
    private static final int OTHERS = 20;
    /** How low you lie. */
    private static final double LOW = .46;
    private static final Track TURN = Track.from(0).hold(80).soft(760, 1), SINK = Track.from(0).hold(180).in(520, 1.06f).soft(640, 1), ROLL = Track.from(0).hold(180).soft(540, 21).soft(1200, 9).even(END, 13),
            FOV = Track.from(70).hold(500).soft(ALL, 74).even(END, 66);
    private static final List<Cue> CUES = List.of(new Cue(60, MomoSounds.MOMOLING_SQUEAK, 0.85f, .9f, false), new Cue(420, MomoSounds.MOMOLING_SQUEAK, 0.94f, .9f, false), new Cue(700, MomoSounds.MOMOLING_SQUEAK, 1.03f, .9f, false), new Cue(920, MomoSounds.MOMOLING_ANGRY, 1.12f, .9f, false), new Cue(1100, MomoSounds.MOMOLING_SQUEAK, 1.21f, .9f, false), new Cue(1260, MomoSounds.MOMOLING_SQUEAK, 1.3f, .9f, false), new Cue(1400, MomoSounds.MOMOLING_SQUEAK, 1.39f, .9f, false), new Cue(1520, MomoSounds.MOMOLING_ANGRY, 1.48f, .9f, false), new Cue(1630, MomoSounds.MOMOLING_SQUEAK, 1.57f, .9f, false), new Cue(1740, MomoSounds.MOMOLING_SQUEAK, 1.66f, .9f, false), new Cue(1850, MomoSounds.MOMOLING_SQUEAK, 1.75f, .9f, false), new Cue(1960, MomoSounds.MOMOLING_ANGRY, 1.84f, .9f, false), new Cue(2070, MomoSounds.MOMOLING_SQUEAK, 1.93f, .9f, false), new Cue(2180, MomoSounds.MOMOLING_SQUEAK, 2.02f, .9f, false));

    Swarm() {
        super("Momolings: the swarm", "every side, low", "pulled down to the floor", "one of them, then all", "pouring over each other", "many tiny faces", "the room's, covered up", "squeaks, rising", "2.4 s", "the squeaks stop dead");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return ALL; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, SINK, ROLL, FOV); }

    @Override
    public List<Actor> cast(ClientLevel l, Shot s) {
        return java.util.stream.IntStream.range(0, OTHERS).mapToObj(i -> {
            Actor a = another(l, s.creature.getType());
            ((MomolingEntity) a.entity).setHeightBlocks(.34 + .16 * (i * 7 % 5) / 4);
            return a;
        }).toList();
    }

    /** From its own place on the floor to its place in the heap before your face; {@code face}: how high its face is. */
    private static Vec3 way(Shot s, Vec3 from, int i, float ms, double face) {
        float there = i == 0 ? ALL : 760 + i * 48, k = Mth.clamp((ms - there + 640) / 640, 0, 1), press = Mth.clamp((ms - ALL) / (END - ALL), 0, 1);
        k = k * k * (3 - 2 * k);
        int row = (i - 1) / 5, col = (i - 1) % 5;
        double near = i == 0 ? .66 - .12 * press : .86 + .05 * (i * 7 % 4) + .05 * row - .14 * press, yaw = s.towards + (i == 0 ? 0 : (col - 2) * 21 + (row % 2) * 10 - 5), up = i == 0 ? .02 : -.16 + .2 * row;
        Vec3 to = new Vec3(s.eye.x, s.floor + LOW + up - face, s.eye.z).add(Shot.way((float) yaw).scale(near));
        return from.lerp(new Vec3(to.x, Math.max(s.floor, to.y), to.z), k).add(0, Math.abs(Mth.sin(k * 9 + i)) * .07 * (1 - k) + Mth.sin(k * Mth.PI) * .12 * Math.max(0, row), 0);
    }

    @Override
    public void shoot(Shot s, float ms) {
        stand(s, far(s, 1.4f, .7f));
        double face = s.point("body/neck/head", 0, -4, 0).y - s.at.y;
        s.at = way(s, s.at, 0, ms, face);
        turn(s, TURN.get(ms));
        s.pitch = Mth.lerp(SINK.get(ms), s.pitch, -5) + shake(ms, .021f) * 1.8f * SINK.get(ms) + 24 * Mth.sin(Mth.clamp(ms / 900, 0, 1) * Mth.PI);
        s.lens = new Vec3(s.eye.x, Mth.lerp(SINK.get(ms), s.eye.y, s.floor + LOW), s.eye.z);
        s.roll = ROLL.get(ms) + shake(ms, .017f) * 2;
        s.fov = FOV.get(ms);
        s.whip = speed(TURN, ms, Mth.wrapDegrees(s.towards - s.wasYaw));
        s.key = 9;
        s.close = Mth.clamp((ms - 1700) / 700, 0, 1) * .3f;
        for (int i = 0; i < s.cast.size(); i++) {
            Actor a = s.cast.get(i);
            // out of everywhere you weren't looking
            float yaw = s.wasYaw + 180 + ((i * 53) % 190 - 95), far = Math.min(1.5f + i * 7 % 5 * .4f, Math.max(.5f, s.rooms.free(yaw) - .2f));
            a.at = way(s, new Vec3(s.eye.x, s.floor, s.eye.z).add(Shot.way(yaw).scale(far)), i + 1, ms, face * a.entity.getBbHeight() / s.creature.getBbHeight());
            Vec3 d = s.lens.subtract(a.at);
            a.yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            a.key = 7;
        }
    }

    private static void run(EntityRenderState state, float ms, int i) {
        if (!(state instanceof MomoRenderState m)) return;
        m.momoState = net.lal.backrooms.momo.ai.MomoState.HUNTING;
        m.frozen = false;
        m.seed = i * 5;
        m.walkAnimationPos = ms * .021f + i * 2;
        m.walkAnimationSpeed = 1;
        m.attack = .25f + .25f * Mth.sin(ms * .02f + i);
    }

    @Override public void pose(EntityRenderState state, Shot s, float ms) { run(state, ms, 0); }
    @Override public void pose(EntityRenderState state, Actor a, Shot s, float ms) { run(state, ms, s.cast.indexOf(a) + 1); }
}
