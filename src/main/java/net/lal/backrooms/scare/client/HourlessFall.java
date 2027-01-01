package net.lal.backrooms.scare.client;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.clock.ClockAudio;
import net.lal.backrooms.clock.ClockManEntity;
import net.lal.backrooms.clock.ClockMen;
import net.lal.backrooms.clock.client.ClockManRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Hourless: it comes down on you the way a hand comes down a dial, stiff, a tick at a time, until its empty face is the only thing over you. The bar off its head comes down across the empty dial and is the hand it never had, a twelfth of the way round for each tick. The thirteenth tick is every clock at once. */
final class HourlessFall extends Scene {
    private static final float FIRST = 520, EACH = 200, HIT = FIRST + 12 * EACH, END = HIT + 420;
    private static final Track TURN = Track.from(0).hold(60).soft(440, 1), DOWN = Track.from(0).hold(FIRST).soft(HIT, 1), FOV = Track.from(70).hold(FIRST).even(HIT, 62).out(END, 40), GREY = Track.from(0).soft(FIRST, .6f).even(HIT, 1);
    private static final List<Cue> CUES = new ArrayList<>();
    static {
        CUES.add(new Cue(0, ClockAudio.SPIN, 1, .9f, false));
        for (int i = 0; i < 12; i++) CUES.add(new Cue(FIRST + i * EACH, ClockMen.TICK, .62f - i * .02f, 1, false));
        CUES.add(new Cue(HIT, ClockAudio.CATCH, 1, 1, true));
    }

    HourlessFall() {
        super("Hourless: the thirteenth tick", "over you, from its full height", "pressed down on your back", "its hands, either side", "falls stiff, a tick at a time", "an empty dial", "all colour gone", "twelve ticks, then every clock at once", "3.3 s", "cut in the middle of the stroke");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return HIT; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, DOWN, FOV); }

    /** How many ticks have gone, each one a jerk that overshoots a little and is still again. */
    private static float ticks(float ms) {
        float n = (ms - FIRST) / EACH;
        if (n < 0) return 0;
        float whole = Math.min(12, Mth.floor(n)), part = n >= 13 ? 1 : (n - Mth.floor(n)) * EACH;
        return whole + Mth.clamp(part / 45, 0, 1) + (part < 130 ? .14f * Mth.sin(Mth.clamp(part / 130, 0, 1) * Mth.PI) : 0);
    }

    @Override
    public void shoot(Shot s, float ms) {
        float from = far(s, 2.7f, 1.5f), k = DOWN.get(ms);
        stand(s, from);
        s.main.size = (float) Mth.clamp((s.ceiling - s.floor - .1) / 3.7, .6, 1);                   // under a low ceiling it has to be smaller, or go through it
        turn(s, TURN.get(ms));
        s.lens = s.eye;
        double high = 2.65, most = Math.toDegrees(Math.asin(Mth.clamp((from - .5) / high, .2, .8)));
        tip(s.main, s.bodyYaw, (float) most * Math.min(1, ticks(ms) / 13));
        Vec3 face = s.point("body/plate", 0, 0, -3), front = s.point("body/plate", 0, 0, -19).subtract(face).normalize();
        s.lens = s.lens.lerp(face.add(front.scale(Mth.lerp(ms < HIT ? 0 : Mth.clamp((ms - HIT) / 300, 0, 1), .95, .5))), k);
        s.lens = new Vec3(s.lens.x, Math.max(s.lens.y, s.floor + .3), s.lens.z);
        s.look(face, TURN.get(ms) * Mth.clamp(ms / 700, .35f, 1));
        s.fov = FOV.get(ms);
        s.key = 15;
        s.dim = Math.round(Mth.lerp(GREY.get(ms), 12, 6));
        float gone = Mth.clamp((ms - HIT - 250) / 120, 0, 1);
        s.shade = gone > 0 ? Math.round(Mth.lerp(gone, 44, 255)) << 24 | (gone > .3f ? 0 : 0x7A7E82) : Math.round(44 * GREY.get(ms)) << 24 | 0x7A7E82;
        s.lights = 1 - .15f * GREY.get(ms);
        s.whip = speed(TURN, ms, Mth.wrapDegrees(s.towards - s.wasYaw));
        s.fringe = jolt(ms, HIT);
        if (ms > HIT) s.roll = 5 * shake(ms, .06f) * (1 - (ms - HIT) / (END - HIT));
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof ClockManRenderState c)) return;
        c.kind = 3;
        c.mode = ClockManEntity.STILL;
        c.hat = 0;
        c.kneel = false;
        c.lean = 0;
        c.walkAnimationSpeed = 0;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        // the bar: too fast, slower, and then down off its head and across the dial, a tick at a time
        ModelPart bar = b.at("head/bar");
        float down = Mth.clamp((ticks(ms) - .2f) / 1.8f, 0, 1);
        bar.yRot = (1 - down) * (ms < FIRST ? (FIRST - ms) * .03f : .4f);
        if (down > 0) {
            float r = 8;
            bar.y = Mth.lerp(down, bar.y, r);
            bar.z = -2.7f * Math.min(1, down * 3);
            bar.zRot = down * Mth.HALF_PI + (float) Math.toRadians(30 * Math.max(0, ticks(ms) - 2));
            bar.xScale = Mth.lerp(down, bar.xScale, .84f);
        }
        // the arms come up and round, a joint at a time
        float up = Math.min(1, ticks(ms) / 12);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1;
            String n = i == 0 ? "arm_l" : "arm_r";
            b.set(n, -1.5f * up, 0, -(.62f - .1f * up) * side);
            b.set(n + "/elbow", -.35f * up, 0, .9f * up * side);
        }
    }
}
