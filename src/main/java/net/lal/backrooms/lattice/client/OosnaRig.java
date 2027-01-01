package net.lal.backrooms.lattice.client;

import net.lal.backrooms.momo.client.LifeformRig;
import net.lal.backrooms.momo.client.BoxMesh;
import net.minecraft.util.Mth;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How Oosna holds himself (his body: tools/make_box_creatures.py): slouched, his weight on one leg and then the other, breathing; walking heavily, running bent over, dragging himself along
 * the floor, or hauled up by his tentacles. Each tentacle is one curve with fourteen bones laid along it, so it bends like something alive: feeling its way about when he's idle, leaning
 * towards you when he watches, planted and pulling when he climbs. One in flight lies along the very path the server checks against blocks, and what it catches it goes round.
 *
 * Sixteenths of a block, y up from the ground, his front at -z, his right at -x.
 */
public final class OosnaRig {
    public static final BoxMesh MESH = BoxMesh.load("oosna");
    public static final int LINKS = 14;

    private static final int PELVIS = b("pelvis"), SPINE = b("spine"), CHEST = b("chest"), NECK = b("neck"), HEAD = b("head"), ARM = b("arm_r"), FORE = b("fore_r"), HAND = b("hand_r"), FINGERS = b("fing_r"), STUB = b("stub");
    private static final int[] EYE = {b("eye_r"), b("eye_l")}, THIGH = {b("thigh_r"), b("thigh_l")}, SHIN = {b("shin_r"), b("shin_l")}, FOOT = {b("foot_r"), b("foot_l")}, TENT = {b("tent_r0"), b("tent_l0")};
    private static final float LINK = MESH.at[TENT[0] + 1].z - MESH.at[TENT[0]].z, LENGTH = LINK * LINKS;
    /** How far he goes, walking and running, between a foot's being put down and its next (sixteenths; OosnaEntity counts his strides by these), and how much of that it's on the ground. */
    private static final float DOWN = .62f;

    private OosnaRig() {}

    private static int b(String n) { return MESH.bone(n); }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    /** How high the middle of his face is, looking at you, in blocks. */
    public static float face() {
        OosnaRenderState s = new OosnaRenderState();
        s.watching = true;
        return pose(s)[HEAD].transformPosition(new Vector3f(0, 2.2f, -2)).y / 16;
    }

    /** The same, as he is now, in sixteenths. */
    public static Vector3f face(OosnaRenderState s) { return pose(s)[HEAD].transformPosition(new Vector3f(0, 2.2f, -2)); }

    /** Where all of him is, for this moment; what would go into the floor lies on it. */
    public static float[] corners(OosnaRenderState s) {
        float[] v = MESH.pose(pose(s));
        if (s.climb < .5f) for (int i = 1; i < v.length; i += 6) v[i] = Math.max(v[i], .06f);
        return v;
    }

    public static Matrix4f[] pose(OosnaRenderState s) {
        Matrix4f[] w = new Matrix4f[MESH.names.length];
        float t = s.ageInTicks + s.seed % 1000, run = s.run, crawl = s.crawl, climb = s.climb, walk = s.walk, move = Math.min(1, walk + run), up = 1 - Math.min(1, crawl + climb);
        float still = Mth.clamp(1 - move - crawl - climb, 0, 1), fl = s.flinch * s.flinch;
        float ph = s.stride, step = Mth.sin(ph * Mth.TWO_PI);
        // breath: slow and deep when he stands, hard when he runs
        float breath = Mth.lerp(run, Mth.sin(t * .062f), Mth.sin(ph * Mth.TWO_PI * .5f)), lean = Mth.sin(t * .0135f);
        float weight = Mth.clamp(lean * 2.2f, -1, 1) * still;                                    // his weight, slowly from one leg to the other: -1 on his right

        // ---- the trunk
        float drop = .5f * Math.abs(weight) + (1.1f + .9f * Math.abs(step)) * walk + (4.6f + 1.6f * Math.abs(step)) * run + 1.6f * fl + 18.6f * crawl - 1.5f * climb;
        w[PELVIS] = new Matrix4f().translate(weight * 1.25f + step * (.9f * walk + .7f * run), MESH.at[PELVIS].y - drop, MESH.at[PELVIS].z + 7 * crawl + 1.4f * fl)
                .rotateZ(weight * .055f + step * (.06f * walk + .07f * run) + Mth.sin(ph * Mth.TWO_PI) * .1f * crawl)
                .rotateY(-step * (.1f * walk + .2f * run))
                .rotateX(-.03f - .07f * walk - .5f * run - 1.42f * crawl + .06f * climb + .16f * fl);
        joint(w, SPINE, -.05f - .02f * breath * still - .05f * walk - .16f * run - .02f * crawl + .14f * fl, step * (.08f * walk + .16f * run), -weight * .07f - step * .03f * move);
        Matrix4f chest = joint(w, CHEST, -.06f + .022f * breath * (1 - crawl) - .06f * walk - .12f * run + .1f * crawl + .12f * fl, step * (.12f * walk + .24f * run) + .06f * weight, -weight * .035f - step * .03f * walk);
        // ---- his head: hanging a little, turning to you a moment after his eyes do, tipping over slowly to one side while he looks
        float yaw = Mth.clamp(s.yRot, -75, 75) * Mth.DEG_TO_RAD, pitch = Mth.clamp(s.xRot, -40, 40) * Mth.DEG_TO_RAD;
        float tip = (float) Math.pow(Math.max(0, Mth.sin(t * .045f)), 8) * .3f * (s.watching ? 1.5f : 1) + Mth.sin(t * .021f) * .06f, nod = Mth.sin(t * .017f) * .03f * still;
        joint(w, NECK, -.05f - .1f * walk + .22f * run + .48f * crawl + .2f * climb + .1f * fl, yaw * .35f, tip * .3f);
        joint(w, HEAD, .02f + nod + .02f * breath + .36f * run + .62f * crawl + .3f * climb - pitch * up - .2f * fl, yaw * .6f - step * .1f * run, tip + step * .03f * move);
        for (int i = 0; i < 2; i++) {                                                        // his eyes get there first, and keep darting
            float d = Mth.sin(Mth.floor(t / 17) * 12.9898f) * .09f;
            joint(w, EYE[i], Mth.sin(Mth.floor(t / 23) * 78.233f) * .05f - Mth.clamp(s.xRot * Mth.DEG_TO_RAD - pitch * .6f, -.2f, .2f), Mth.clamp(s.yRot * Mth.DEG_TO_RAD - yaw * .6f, -.32f, .32f) + d, 0);
        }

        // ---- his legs
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1, u = Mth.frac(ph + i * .5f), lift = 0, z;
            Vector3f hip = joint(w, THIGH[i], 0, 0, 0).getTranslation(new Vector3f()), home = new Vector3f(MESH.at[FOOT[i]]);
            float half = (OosnaStride.WALK * walk + OosnaStride.RUN * run) * DOWN / 2;
            if (u < DOWN) z = Mth.lerp(u / DOWN, -half, half);
            else { float k = (u - DOWN) / (1 - DOWN); z = Mth.lerp(smooth(k), half, -half); lift = Mth.sin(k * Mth.PI) * move; }
            float reach = Mth.clamp(z, -12, 12), slip = Math.abs(z) - Math.abs(reach);                       // (running, both feet leave the ground)
            Vector3f foot = new Vector3f(home.x + side * (.3f + .5f * crawl), home.y + lift * (2.6f * walk + 7.5f * run) + slip * .3f, home.z + reach - (weight * side < 0 ? 1.6f * Math.abs(weight) : 0));
            float drag = Mth.sin(ph * Mth.TWO_PI + i * Mth.PI);
            foot.lerp(new Vector3f(side * (6.6f + 1.8f * drag), 1.6f, 21 + 4.5f * drag), crawl);                                  // crawling: out behind him, pushing
            foot.lerp(new Vector3f(side * (2.6f + .5f * drag), 4 + 5.5f * Mth.sin(ph * Mth.TWO_PI + i * Mth.PI), -2.6f + 2.5f * Mth.cos(ph * Mth.TWO_PI + i * Mth.PI)), climb);       // climbing: scrabbling at nothing
            Vector3f pole = new Vector3f(side * (.12f + 1.6f * crawl), .15f * crawl, -1 + .8f * crawl);
            Vector3f end = LifeformRig.limb(MESH.at, w, THIGH[i], SHIN[i], FOOT[i], hip, foot, pole);
            float toe = u < DOWN ? -.5f * smooth((u / DOWN - .7f) / .3f) * (z > 0 ? 1 : 0) : Mth.lerp(smooth((u - DOWN) / (1 - DOWN)), -.9f, .3f);
            w[FOOT[i]] = new Matrix4f().translate(end).rotateY(-side * .13f).rotateX(toe * (.55f * walk + run) - 1.35f * crawl - .75f * climb);
        }

        // ---- the arm he has: hanging, turning a little, its fingers never quite still; held out ahead of him when he runs
        Vector3f sh = joint(w, ARM, 0, 0, 0).getTranslation(new Vector3f());
        float idle = Mth.sin(t * .037f), swing = -Mth.sin(ph * Mth.TWO_PI + .25f);
        Vector3f hand = new Vector3f(sh.x - 1.7f + .35f * idle, sh.y - 17.4f, sh.z - 1.3f + .5f * idle), dir = new Vector3f(.06f, -1, -.16f);
        hand.add(0, .8f * Math.abs(swing) * walk, swing * 5.5f * walk);
        hand.lerp(new Vector3f(sh.x - .5f - 1.5f * swing, sh.y - 6.5f + 3 * swing, sh.z - 12.5f + 4.5f * swing), run);
        dir.lerp(new Vector3f(.25f, -.3f, -1), run);
        float pull = Mth.frac(ph), out = pull < .6f ? Mth.lerp(pull / .6f, 1, -1) : Mth.lerp(smooth((pull - .6f) / .4f), -1, 1), rise = pull < .6f ? 0 : Mth.sin((pull - .6f) / .4f * Mth.PI);
        hand.lerp(new Vector3f(-8.4f, 1.7f + 3.4f * rise, sh.z - 9.5f - 6 * out), crawl);
        dir.lerp(new Vector3f(.05f, -.16f, -1), crawl);
        hand.lerp(new Vector3f(sh.x - .6f, sh.y + 13.5f + 3 * out, sh.z - 6), climb);
        dir.lerp(new Vector3f(.15f, 1, -.35f), climb);
        hand.lerp(new Vector3f(sh.x + 3, sh.y - 8, sh.z - 8), fl * .8f * up);
        Vector3f end = LifeformRig.limb(MESH.at, w, ARM, FORE, HAND, sh, hand, new Vector3f(-.45f - .5f * crawl, .5f * crawl - .2f * climb, 1 - .8f * crawl));
        w[HAND] = new Matrix4f().translate(end).rotate(new Quaternionf().rotationTo(new Vector3f(MESH.at[FINGERS]).sub(MESH.at[HAND]).normalize(), dir.normalize())).rotateY(.5f * run);
        joint(w, FINGERS, 0, 0, .16f + .1f * Mth.sin(t * .051f) + .28f * (float) Math.pow(Math.max(0, Mth.sin(t * .029f)), 6) - .3f * run + .75f * fl - .12f * crawl);
        // ---- and the stub, which still tries to do what the arm does
        joint(w, STUB, .05f * Mth.sin(t * .07f + 1) + .5f * step * walk + (.7f - .5f * swing) * run + (1.1f + .4f * out) * crawl + (2.2f - .2f * out) * climb + .7f * fl, 0, -.04f + .05f * Mth.sin(t * .043f) - .4f * fl);

        for (int i = 0; i < 2; i++) tentacle(w, s, i, t, chest);
        chest.scale(1 + .012f * breath * (1 + run), 1 + .004f * breath, 1 + .026f * breath * (1 + run));             // (last: nothing hung on it swells with it)
        return w;
    }

    // ------------------------------------------------------------------ the tentacles

    private static Vector3f v(float x, float y, float z) { return new Vector3f(x, y, z); }

    private static void tentacle(Matrix4f[] w, OosnaRenderState s, int i, float t, Matrix4f chest) {
        float side = i == 0 ? -1 : 1, ph = s.stride + i * .5f, still = 1 - Math.min(1, s.walk + s.run + s.crawl + s.climb);
        Vector3f root = joint(w, TENT[i], 0, 0, 0).getTranslation(new Vector3f()), back = chest.transformDirection(v(side * .18f, .1f, 1)).normalize();
        Vector3f[] p = new Vector3f[7];
        // ---- idle: his right one is held out, and its end feels about: it goes to a place, taps it, and goes on to another
        float n = t / 74, k = smooth(Mth.frac(n) * 1.7f), tap = Mth.frac(n) > .6f ? Math.abs(Mth.sin((Mth.frac(n) - .6f) * Mth.PI * 5)) * 2.4f : 0;
        float a = Mth.lerp(k, spot(Mth.floor(n), 0), spot(Mth.floor(n) + 1, 0)), r = Mth.lerp(k, spot(Mth.floor(n), 1), spot(Mth.floor(n) + 1, 1)), up = Mth.sin(k * Mth.PI);
        if (i == 0) {
            float ex = -(33 + 9 * r), ez = -26 + 38 * a;
            set(p, v(-9, 37, 10), v(-19, 39 + 2 * up, 11), v(-32, 33 + 4 * up, 6 + 6 * a), v(-41, 21 + 6 * up, ez * .4f), v(ex - 3, 8 + 9 * up, ez * .8f), v(ex, 1.4f + 10 * up + tap, ez));
        } else {                                                                             // his left one lies along the floor in a slack curve, only its end moving
            float e = Mth.sin(t * .031f) * 3;
            set(p, v(5, 32, 10), v(10, 18, 15), v(17, 4, 19), v(25, 1.2f, 9), v(20, 1.2f, -7 + e * .4f), v(9 + e, 1.2f + Math.max(0, e), -17));
        }
        // ---- walking (when they're out at all) they trail; running they stream back in slow waves
        blend(p, s.walk, v(side * 6, 32, 11), v(side * 9, 18, 21), v(side * 10, 5, 31), v(side * 7, 1.4f, 44), v(side * 10, 1.4f, 58), v(side * 8, 1.4f, 74));
        float wave = Mth.sin(ph * Mth.TWO_PI) * 4, wave2 = Mth.sin(ph * Mth.TWO_PI - 1.6f) * 6;
        blend(p, s.run, v(root.x + side * 5, root.y + 4, root.z + 9), v(side * 12, root.y + 3 + wave, root.z + 20), v(side * 15, 29 - wave, root.z + 34), v(side * 13, 25 + wave2, root.z + 48), v(side * 15, 21 - wave2, root.z + 63), v(side * 12, 20 + wave, root.z + 78));
        // ---- crawling: both reach past him over the floor, take hold, and he pulls himself up to them, one and then the other
        float u = Mth.frac(ph), on = u < .6f ? Mth.lerp(u / .6f, -1, 1) : Mth.lerp(smooth((u - .6f) / .4f), 1, -1), off = u < .6f ? 0 : Mth.sin((u - .6f) / .4f * Mth.PI);
        blend(p, s.crawl, v(side * 6, root.y + 7, root.z + 3), v(side * 15, root.y + 8, root.z - 5), v(side * 21, 10 + 3 * off, -22 + 3 * on), v(side * 20, 3 + 7 * off, -34 + 6 * on), v(side * 16, 1.4f + 5 * off, -44 + 8 * on), v(side * 11, 1.2f + 2 * off, -51 + 8 * on));
        // ---- climbing: hooked over the edge above him; they shorten in turn, let go, and take hold higher up
        blend(p, s.climb, v(side * 6, root.y + 5, root.z + 5), v(side * 11, root.y + 16, root.z), v(side * 12 - side * 2 * on, root.y + 29 - 3 * on, -4), v(side * 11, root.y + 43 - 8 * on, -8 - 4 * off), v(side * 11, root.y + 51 - 8 * on, -14 - 2 * off), v(side * 12, root.y + 47 - 8 * on, -22));
        // ---- watching someone: both lift off, come round his sides and lean at them, and stop short
        float reach = smooth(s.reach) * still;
        if (reach > 0) {
            float dx = -Mth.sin(s.relYaw), dz = -Mth.cos(s.relYaw), ox = -dz * side, oz = dx * side, h = Mth.clamp(30 + 30 * Mth.sin(s.relPitch), 10, 44), q = Mth.sin(t * .052f + i * 2) * 2.2f, g = Mth.sin(t * .037f + i) * 2.5f;
            blend(p, reach, v(side * 9, 37, 8), v(side * 20, 37 + q * .4f, 2), v(ox * 23 + dx * 12, 32 + q, oz * 23 + dz * 12), v(ox * 17 + dx * 25, h - 6 + g, oz * 17 + dz * 25), v(ox * 10 + dx * 35, h - 5 + q, oz * 10 + dz * 35), v(ox * (7 + g) + dx * 42, h + 1 + g + q, oz * (7 + g) + dz * 42));
        }
        if (s.scare >= 0) {
            float o = Mth.lerp(s.scare, .15f, 1), q = Mth.sin(t * .35f + i * 2) * 1.2f, lift = i == 0 ? 3 : -2;
            set(p, v(side * 9, 38, 8), v(side * 19, 42 + lift, 0), v(side * (6 + 12 * o), 49 + lift + q, -12), v(side * (1 + 8 * o), 47 + lift, -20), v(side * (-3 + 11 * o) + q, 40 + lift, -24), v(side * (-6 + 17 * o), 34 + lift + q, -27));
        }
        Vector3f[] c = curve(root, back, p, LENGTH, s.climb < .5f);
        // ---- never quite still, and least of all at its end
        float jerk = i == 0 ? s.twitch : 0;
        for (int j = 2; j <= LINKS; j++) {
            float f = j / (float) LINKS, amp = (.25f + 1.5f * f * f) * (1 - .6f * s.crawl) + 3.2f * s.flinch * f, y0 = c[j].y;
            c[j].add(Mth.sin(t * .057f + j * .55f + i * 2.1f) * amp * .7f, Mth.sin(t * .071f - j * .48f + i) * amp + Mth.sin(jerk * 15 - j * .8f) * jerk * 5 * f, Mth.cos(t * .049f + j * .5f + i) * amp * .7f);
            if (s.climb < .5f) c[j].y = y0 < 2.2f && jerk == 0 ? y0 : Math.max(c[j].y, 1.2f);
        }
        // ---- in flight, or holding on: from his back, over his shoulder, straight to where it has got to, and round what it has caught
        if (s.lash > 0 && s.lashSide == i) {
            Vector3f over = world(s, s.shX, s.shY, s.shZ), tip = world(s, s.tipX, s.tipY, s.tipZ), d = new Vector3f(tip).sub(over);
            float far = d.length();
            Vector3f[] q = new Vector3f[7];
            if (far < .5f) d.set(0, 0, -1); else d.div(far);
            Vector3f across = v(-d.z, 0, d.x).normalize();
            if (s.hold > 0) {                                                                // round and round its middle
                float g0 = (float) Math.atan2(-d.z, -d.x), rad = s.girth + 1.6f;
                Vector3f[] l = new Vector3f[LINKS + 1], out = curve(root, back, set(new Vector3f[7], over(root, over), over, lerp(over, tip, .3f), lerp(over, tip, .6f), at(tip, d, -rad * 1.3f), at(tip, d, -rad)), 1e6f, false);
                for (int j = 0; j <= LINKS; j++) {
                    int free = 6;
                    if (j <= free) l[j] = sample(out, j / (float) free);
                    else {
                        float g = (j - free) / (float) (LINKS - free);
                        float ang = g0 + side * g * 6.6f;
                        l[j] = v(tip.x + Mth.cos(ang) * rad, tip.y - 3.6f + 7.2f * g + Mth.sin(t * .4f + j) * .25f, tip.z + Mth.sin(ang) * rad);
                    }
                }
                float in = smooth(s.hold) * smooth(s.lash);
                Vector3f[] straight = curve(root, back, path(q, root, over, tip, across, 0), 1e6f, false);
                for (int j = 0; j <= LINKS; j++) c[j].lerp(straight[j].lerp(l[j], in), smooth(s.lash));
            } else {
                float whip = Mth.sin(t * .9f) * Math.min(3, far * .05f);                       // (the middle of it whips; its end goes where it goes)
                Vector3f[] l = curve(root, back, path(q, root, over, tip, across, whip), 1e6f, false);
                for (int j = 0; j <= LINKS; j++) c[j].lerp(l[j], smooth(s.lash));
            }
        }
        // ---- the bones along it; drawn into his back it's small, and then it isn't there
        float sc = 1 - .985f * smooth(s.retract * 1.03f);
        Quaternionf q = chest.getNormalizedRotation(new Quaternionf());
        Vector3f was = q.transform(v(0, 0, 1));
        for (int j = 0; j < LINKS; j++) {
            Vector3f d = new Vector3f(c[j + 1]).sub(c[j]);
            float l = d.length();
            if (l > 1e-3f) {
                d.div(l);
                q = new Quaternionf().rotationTo(was, d).mul(q);
                was = d;
            }
            Vector3f at = new Vector3f(c[j]).sub(root).mul(sc).add(root);
            float thin = Mth.clamp(LINK / Math.max(l, .5f), .8f, 1.12f);                       // stretched it thins, bunched up it thickens
            w[TENT[i] + j] = new Matrix4f().translate(at).rotate(q).scale(sc * thin, sc * thin, sc * Math.max(.12f, l / LINK));
        }
    }

    /** Somewhere for its end to feel next (0..1), always the same for the same count. */
    private static float spot(int n, int which) {
        float x = Mth.sin(n * 12.9898f + which * 78.233f) * 437.585f;
        return x - Mth.floor(x);
    }

    private static Vector3f lerp(Vector3f a, Vector3f b, float t) { return new Vector3f(a).lerp(b, t); }

    private static Vector3f at(Vector3f a, Vector3f d, float f) { return new Vector3f(d).mul(f).add(a); }

    /** Between his back and his shoulder: up and over. */
    private static Vector3f over(Vector3f root, Vector3f sh) { return lerp(root, sh, .55f).add(0, 3.5f, 2.5f); }

    private static Vector3f[] path(Vector3f[] q, Vector3f root, Vector3f sh, Vector3f tip, Vector3f across, float whip) {
        return set(q, over(root, sh), new Vector3f(sh), lerp(sh, tip, .25f).add(at(new Vector3f(), across, whip * .8f)), lerp(sh, tip, .5f).add(at(new Vector3f(), across, -whip)), lerp(sh, tip, .75f).add(at(new Vector3f(), across, whip * .6f)), new Vector3f(tip));
    }

    private static Vector3f[] set(Vector3f[] p, Vector3f... to) {
        System.arraycopy(to, 0, p, 1, 6);
        return p;
    }

    private static void blend(Vector3f[] p, float f, Vector3f... to) {
        if (f > 0) for (int i = 0; i < 6; i++) p[i + 1].lerp(to[i], Math.min(1, f));
    }

    /** A smooth line from {@code root} (leaving along {@code back}) through the six points, cut off at {@code longest}, as fifteen points an equal way apart. */
    private static Vector3f[] curve(Vector3f root, Vector3f back, Vector3f[] p, float longest, boolean floor) {
        p[0] = root;
        Vector3f before = new Vector3f(back).mul(-root.distance(p[1])).add(p[1]).lerp(new Vector3f(root).sub(back), .5f), after = new Vector3f(p[6]).mul(2).sub(p[5]);
        int per = 10;
        Vector3f[] fine = new Vector3f[6 * per + 1];
        for (int i = 0; i < 6; i++) {
            Vector3f a = i == 0 ? before : p[i - 1], b = p[i], c = p[i + 1], d = i == 5 ? after : p[i + 2];
            for (int j = 0; j < per; j++) fine[i * per + j] = spline(a, b, c, d, j / (float) per);
        }
        fine[6 * per] = new Vector3f(p[6]);
        if (floor) for (Vector3f f : fine) f.y = Math.max(f.y, 1.2f);
        float[] far = new float[fine.length];
        for (int i = 1; i < far.length; i++) far[i] = far[i - 1] + fine[i].distance(fine[i - 1]);
        float all = Math.min(longest, far[far.length - 1]);
        Vector3f[] out = new Vector3f[LINKS + 1];
        for (int i = 0, k = 1; i <= LINKS; i++) {
            float at = all * i / LINKS;
            while (k < far.length - 1 && far[k] < at) k++;
            out[i] = lerp(fine[k - 1], fine[k], Mth.clamp((at - far[k - 1]) / Math.max(1e-4f, far[k] - far[k - 1]), 0, 1));
        }
        return out;
    }

    private static Vector3f sample(Vector3f[] c, float t) {
        float f = Mth.clamp(t, 0, 1) * (c.length - 1);
        int i = Math.min(c.length - 2, (int) f);
        return lerp(c[i], c[i + 1], f - i);
    }

    private static Vector3f spline(Vector3f a, Vector3f b, Vector3f c, Vector3f d, float t) {
        float t2 = t * t, t3 = t2 * t, wa = -.5f * t3 + t2 - .5f * t, wb = 1.5f * t3 - 2.5f * t2 + 1, wc = -1.5f * t3 + 2 * t2 + .5f * t, wd = .5f * t3 - .5f * t2;
        return new Vector3f(a.x * wa + b.x * wb + c.x * wc + d.x * wd, a.y * wa + b.y * wb + c.y * wc + d.y * wd, a.z * wa + b.z * wb + c.z * wc + d.z * wd);
    }

    /** An offset from his feet in the world's axes (blocks), in his own (sixteenths, his front at -z). */
    private static Vector3f world(OosnaRenderState s, double x, double y, double z) {
        double b = Math.toRadians(s.bodyRot);
        return new Vector3f((float) ((x * Math.cos(b) + z * Math.sin(b)) * 16), (float) (y * 16), (float) (-(-x * Math.sin(b) + z * Math.cos(b)) * 16));
    }

    /** A bone on its parent, turned from how it was made. */
    private static Matrix4f joint(Matrix4f[] w, int i, float x, float y, float z) {
        int p = MESH.parent[i];
        return w[i] = new Matrix4f(w[p]).translate(MESH.at[i].x - MESH.at[p].x, MESH.at[i].y - MESH.at[p].y, MESH.at[i].z - MESH.at[p].z).rotateZ(z).rotateY(y).rotateX(x);
    }
}
