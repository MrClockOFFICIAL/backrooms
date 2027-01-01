package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.fun.FunSounds;
import net.lal.backrooms.fun.PartygoerEntity;
import net.lal.backrooms.fun.client.PartygoerModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Partygoer that follows you: you look round, and it's there, standing. You look away. You look round. It never moves; it's only nearer. The third time it's all there is, and it brought a balloon. */
final class StalkerTurns extends Scene {
    private static final String HEAD = "hips/body/neck/head";
    private static final float LAST = 2750, POPS = 3650, END = 3700;
    /** 0: looking at it, 1: looking away. */
    private static final Track LOOK = Track.from(1).hold(80).soft(600, 0).hold(950).soft(1250, 1).hold(1450).soft(1800, 0).hold(2060).soft(2330, 1).hold(2420).soft(LAST, 0), NEARER = Track.from(0).cut(1300, 1).cut(2360, 2),
            FOV = Track.from(70).hold(LAST).even(POPS, 48);
    private static final List<Cue> CUES = List.of(new Cue(0, FunSounds.PARTY, .9f, .8f, false), new Cue(1500, FunSounds.PARTY_STOP, .8f, 1, false), new Cue(POPS, FunSounds.POP, .8f, 1, true));

    StalkerTurns() {
        super("Stalker: three looks back", "behind, each time you turn", "looks round three times by itself", "a balloon", "nearer at every look, never moving", "the = ) alone, huge", "coloured party lights", "a party song, slowing down", "3.7 s", "the balloon bursts");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return POPS; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(LOOK, NEARER, FOV); }

    @Override
    public void shoot(Shot s, float ms) {
        float from = far(s, 2.8f, 1.2f), k = NEARER.get(ms);
        stand(s, k < .5f ? from : k < 1.5f ? Math.max(1.0f, from * .5f) : .74f);
        // to it; away; to it; away; to it
        float look = LOOK.get(ms), start = Mth.wrapDegrees(s.wasYaw - s.towards), side = start < 0 ? -1 : 1, away = Math.abs(start) > 90 ? start : side * 165;
        s.yaw = s.towards + (ms < 700 ? start : away) * look;
        s.lens = s.eye;
        s.pitch = s.wasPitch * look;
        s.key = 10;
        Vec3 f = s.point(HEAD, 0, -5, -4.75f);
        if (look < 1) s.pitch = Mth.lerp(look, (float) Math.toDegrees(Math.atan2(s.lens.y - f.y, Math.max(.3, Math.hypot(f.x - s.lens.x, f.z - s.lens.z)))), s.wasPitch);
        if (ms > LAST) { level(s, f, .42f, Mth.clamp((ms - LAST) / (POPS - LAST), 0, 1)); s.look(f, 1 - look); }
        s.fov = FOV.get(ms);
        s.whip = speed(LOOK, ms, 165);
        int[] lamps = {0xFF3B5C, 0x35C8FF, 0xFFD23B, 0x59F07A, 0xC45BFF};
        float q = ms / 620;
        int a = lamps[(int) q % 5], b = lamps[((int) q + 1) % 5];
        float m = Mth.clamp((Mth.frac(q) - .6f) / .4f, 0, 1);
        s.shade = Math.round(56 * Mth.clamp(ms / 600, 0, 1)) << 24 | mix(a >> 16 & 255, b >> 16 & 255, m) << 16 | mix(a >> 8 & 255, b >> 8 & 255, m) << 8 | mix(a & 255, b & 255, m);
        s.lights = 1 - .28f * Mth.clamp(ms / 600, 0, 1);
    }

    private static int mix(int a, int b, float k) { return Math.round(Mth.lerp(k, a, b)); }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof PartygoerModel.State p)) return;
        p.act = PartygoerEntity.STAND;
        p.time = 0;
        p.stoop = 0;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        b.at(HEAD).zRot = 0;
        // a balloon, on the second look and the third
        var string = b.at("hips/body/arm_l/fore/hand/string");
        string.visible = NEARER.get(ms) > .5f;
        if (string.visible) {
            b.set("hips/body/arm_l", -1.0f, 0, -.35f);
            b.set("hips/body/arm_l/fore", -.5f, 0, 0);
            string.xRot = 1.44f;
            string.zRot = .3f;
        }
    }
}
