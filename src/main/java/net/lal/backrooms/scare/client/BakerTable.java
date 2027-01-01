package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.fun.FunSounds;
import net.lal.backrooms.fun.PartygoerEntity;
import net.lal.backrooms.fun.client.PartygoerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Baker: you're laid down, gently, on your back. It hums. It has made you something, and it lowers it carefully, as you would to a table, icing first. Its face comes through the icing. Then the candles are blown out. */
final class BakerTable extends Scene {
    private static final String HEAD = "hips/body/neck/head";
    private static final float ICED = 2750, BLOWN = 4050, END = 4500;
    private static final Track TURN = Track.from(0).hold(80).soft(800, 1), LAID = Track.from(0).hold(450).soft(1350, 1), COME = Track.from(0).hold(300).soft(1400, 1), LEAN = Track.from(0).hold(900).soft(1800, 1), CAKE = Track.from(0).hold(1900).soft(ICED, 1),
            ICING = Track.from(0).hold(ICED - 120).soft(ICED + 40, .97f).hold(ICED + 260).soft(3650, .30f), THROUGH = Track.from(0).hold(ICED).soft(3700, 1), FOV = Track.from(70).hold(800).soft(ICED, 64).even(END, 56),
            CANDLES = Track.from(1).hold(300).soft(1300, .62f).hold(BLOWN).out(BLOWN + 330, 0);
    private static final List<Cue> CUES = List.of(new Cue(350, FunSounds.G_HUM, .8f, .9f, false), new Cue(2200, FunSounds.G_HUM, .75f, .9f, false), new Cue(BLOWN, FunSounds.G_BREATH, .8f, 1, false));

    BakerTable() {
        super("Baker: served", "over a table's edge", "laid down, facing the ceiling", "a cake, lowered", "careful, as if serving", "icing, then the grin through it", "candles only", "humming, then a soft blow", "4.5 s", "the candles are blown out");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return ICED; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, LAID, CAKE, FOV); }

    @Override public List<Actor> cast(ClientLevel l, Shot s) { return List.of(new Actor(l, Blocks.CAKE.defaultBlockState())); }

    @Override
    public void shoot(Shot s, float ms) {
        float laid = LAID.get(ms), lean = LEAN.get(ms), through = THROUGH.get(ms);
        Vec3 way = Shot.way(s.towards);
        stand(s, Mth.lerp(COME.get(ms), far(s, 1.6f, 1.0f), .86f));
        tip(s.main, s.bodyYaw, 30 * lean);
        turn(s, TURN.get(ms));
        double back = Math.min(.35, Math.max(0, s.rooms.free(s.towards + 180) - .3));
        s.lens = new Vec3(s.eye.x, Mth.lerp(laid, s.eye.y, s.floor + .82), s.eye.z).add(way.scale(-back * laid * .6));
        s.pitch = Mth.lerp(laid, s.pitch, -62);
        s.key = 12;
        // it bends over you till its face is right above yours, and stays there
        Vec3 f = s.point(HEAD, 0, -5, -4.75f), over = s.lens.add(way.scale(.46).add(0, .89, 0).scale(Mth.lerp(through, 1.2, .56)));
        s.at = s.at.add(over.subtract(f).scale(lean));
        s.look(s.point(HEAD, 0, -5, -4.75f), Math.max(.4f * laid, lean));
        // the cake, icing down
        Actor c = s.cast.get(0);
        float cake = CAKE.get(ms);
        c.hidden = ms < 1500 || ms > ICED + 60;
        c.pivot = .25f;
        c.size = .85f;
        over(c, s.towards, 180);
        Vec3 look = Vec3.directionFromRotation(s.pitch, s.yaw);
        c.at = s.lens.add(look.scale(Mth.lerp(cake, .82, .20))).add(0, Mth.lerp(cake, .2, 0) - .25, 0);
        c.key = 9;
        s.roll = 3 * Mth.sin(ms * .0014f) * laid;
        s.fov = FOV.get(ms);
        // candles: warm, and never still
        s.lights = CANDLES.get(ms) * (.86f + .14f * shake(ms, .011f));
        int icing = Math.round(255 * (ICING.get(ms)));
        s.shade = icing > 6 ? icing << 24 | 0xFFE9EE : 0x20FF9A3C;
        s.murk = ms > ICED - 60 ? .8f * (1 - through) : 0;
        s.close = .3f * laid;
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof PartygoerModel.State p)) return;
        p.act = PartygoerEntity.STAND;
        p.time = ms / 50;
        p.stoop = 0;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        if (!(state instanceof PartygoerModel.State)) return;
        float lean = LEAN.get(ms), cake = CAKE.get(ms), sway = Mth.sin(ms * .0021f);
        for (int i = 0; i < 2; i++) {
            String n = i == 0 ? "_r" : "_l";
            float o = i == 0 ? 1 : -1;
            b.set("hips/body/arm" + n, -(1.15f + .15f * cake) * lean, 0, -o * .14f * lean);
            b.set("hips/body/arm" + n + "/fore", -.35f * lean, 0, 0);
        }
        b.set("hips/body", .25f * lean, 0, sway * .05f);
        b.set(HEAD, .35f * lean, 0, sway * .16f);
    }
}
