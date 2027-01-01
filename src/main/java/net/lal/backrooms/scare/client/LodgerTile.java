package net.lal.backrooms.scare.client;

import java.util.List;

import net.lal.backrooms.lodger.LodgerSounds;
import net.lal.backrooms.lodger.client.LodgerRenderState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Lodger: it's up in the ceiling again before you've turned. Dust trickles down, and you're drawn up to look. It lets itself down, stops short, its face the wrong way up in front of yours, and opens its jaw. */
final class LodgerTile extends Scene {
    private static final String HEAD = "body/abdomen/chest/neck/neck2/head";
    private static final float FALLS = 1450, HIT = 2380, END = 3000;
    private static final Track TURN = Track.from(0).hold(60).soft(560, 1), CLIMB = Track.from(0).hold(110).soft(480, 1), UP = Track.from(0).hold(420).soft(1300, 1), DROPS = Track.from(0).hold(FALLS).in(FALLS + 130, .62f).out(FALLS + 260, .52f).soft(FALLS + 380, .55f),
            JAW = Track.from(0).hold(1750).soft(HIT - 60, .7f).in(HIT, 1), NEAR = Track.from(0).hold(1700).soft(HIT - 100, .35f).in(HIT, 1).even(END, 1.05f), FOV = Track.from(70).soft(1300, 66).hold(HIT - 100).in(HIT, 82).even(END, 70),
            ROLL = Track.from(0).hold(420).soft(1300, -4).out(FALLS + 160, 3).soft(HIT, 0);
    private static final List<Cue> CUES = List.of(new Cue(80, LodgerSounds.SCRAMBLE, 1, .9f, false), new Cue(620, LodgerSounds.DUST, 1, .9f, false), new Cue(1050, LodgerSounds.CLICK, .9f, 1, false), new Cue(1420, LodgerSounds.CLACK, 1, 1, false), new Cue(HIT, LodgerSounds.SHRIEK, 1, 1, true));

    LodgerTile() {
        super("Lodger: the tile", "a ceiling tile", "drawn up to the gap", "trickling dust", "drops, stops short", "a face upside down, its jaw opening", "a dark gap over a lit room", "joints clicking, a dry shriek", "3.0 s", "a thud, and black");
    }

    @Override public float length() { return END; }
    @Override public float contact() { return HIT; }
    @Override public List<Cue> cues() { return CUES; }
    @Override public List<Track> path() { return List.of(TURN, UP, NEAR, FOV, ROLL); }

    @Override
    public List<Actor> cast(ClientLevel l, Shot s) {
        var tile = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("backrooms", "level0_ceiling_tile")).defaultBlockState();
        return java.util.stream.IntStream.range(0, 14).mapToObj(i -> new Actor(l, tile)).toList();
    }

    @Override
    public void shoot(Shot s, float ms) {
        float climb = CLIMB.get(ms), up = UP.get(ms);
        double top = Math.min(s.ceiling, s.eye.y + 2);
        stand(s, far(s, 1.7f, .95f));
        float near = NEAR.get(ms);
        boolean above = s.from.y > s.floor + .4 && s.dist < 5;                         // (it's up there already)
        s.at = above ? new Vec3(s.from.x, top, s.from.z) : s.at;
        over(s.main, s.bodyYaw, above ? 180 : 180 * climb);
        turn(s, TURN.get(ms));
        s.lens = new Vec3(s.eye.x, Mth.lerp(up, s.eye.y, top - 1.28), s.eye.z);
        // where its face is: under the ceiling a little way off, then down in front of yours, and nearer
        Vec3 way = Shot.way(s.towards), up2 = new Vec3(s.lens.x, top - .42, s.lens.z).add(way.scale(Math.min(1.65, s.room - .3)));
        Vec3 down = s.lens.add(way.scale(Math.min(s.room - .2, ms < HIT ? Mth.lerp(Mth.clamp(near, 0, 1), .95, .36) : Mth.lerp((ms - HIT) / (END - HIT), .36, .30)))).add(0, .02, 0);
        s.at = s.at.add(up2.lerp(down, Mth.clamp(DROPS.get(ms) / DROPS.get(HIT), 0, 1)).subtract(s.point(HEAD, 0, -3, -3)).scale(climb));
        s.look(s.point(HEAD, 0, -3, -3), up);
        s.fov = FOV.get(ms);
        s.roll = ROLL.get(ms) + (ms > HIT ? shake(ms, .07f) * 1.3f : 0);
        s.dim = ms < FALLS ? 4 : 12;
        s.key = ms < FALLS ? 0 : 9;
        s.fringe = jolt(ms, HIT);
        s.rush = ms > HIT - 120 && ms < HIT + 60 ? .7f : 0;
        for (int i = 0; i < s.cast.size(); i++) {                                     // crumbs of tile
            Actor a = s.cast.get(i);
            float t = (ms - 560 - i * 75) / 1000;
            a.hidden = t < 0 || t > .62f;
            a.size = .022f + .012f * (i % 4);
            double fall = 4.6 * Math.max(0, t) * Math.max(0, t);
            a.at = new Vec3(s.eye.x, top - .05 - fall, s.eye.z).add(Shot.way(s.towards).scale(.45 + .05 * (i * 5 % 7))).add(Shot.way(s.towards + 90).scale(.055 * (i * 3 % 9 - 4)));
            a.key = 8;
        }
    }

    @Override
    public void pose(EntityRenderState state, Shot s, float ms) {
        if (!(state instanceof LodgerRenderState l)) return;
        l.isUpsideDown = false;                                                   // (turned over by the scene)
        l.flinch = false;
        l.prevMode = -1;
        l.mode = ms < 60 ? 4 : ms < FALLS ? 1 : 2;
        l.stateAge = ms < FALLS ? 20 : (int) (6 + 20 * JAW.get(ms));
        l.speed = ms < 560 ? .1f : 0;
        l.crawl = ms * .006f;
    }

    @Override
    public void bend(EntityRenderState state, Bones b, Actor a, Shot s, float ms) {
        float down = Mth.clamp((ms - FALLS) / 380, 0, 1);
        if (down > 0) {                                                             // however the rest of it hangs, its face is square to yours
            float hangs = 0;
            for (String at = HEAD.substring(0, HEAD.lastIndexOf('/')); ; at = at.substring(0, at.lastIndexOf('/'))) {
                hangs += b.at(at).xRot;
                if (at.indexOf('/') < 0) break;
            }
            var head = b.at(HEAD);
            head.xRot = Mth.lerp(down, head.xRot, -hangs);
            head.yRot *= 1 - down;
            head.zRot = Mth.lerp(down, head.zRot, .12f);
        }
        if (ms > FALLS) b.at(HEAD + "/jaw").xRot = .06f + 1.15f * JAW.get(ms) + (ms > HIT ? shake(ms, .1f) * .06f : 0);
    }
}
