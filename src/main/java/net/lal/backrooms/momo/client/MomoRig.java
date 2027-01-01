package net.lal.backrooms.momo.client;

import net.lal.backrooms.momo.MomoDance;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.util.Mth;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How Momo holds herself in her real look (tools/make_momo_real.py), doing what {@link MomoModel} does in the other: rigid while she watches, a stop-motion bird's
 * stride while she follows, low and stretched out when she hunts. Her eyes turn by themselves, her jaw drops when she bites, and her hair hangs straight down whatever her head does.
 */
public final class MomoRig {
    public static final SmoothMesh MESH = SmoothMesh.load("momo");

    private static final int BODY = b("body"), CHEST = b("chest"), NECK = b("neck"), HEAD = b("head"), JAW = b("jaw");
    private static final int[] EYE = {b("eye_r"), b("eye_l")}, HAIR = {b("hair_r"), b("hair_l"), b("hair_b")}, TIPS = {b("hair_r2"), b("hair_l2"), b("hair_b2")};
    private static final int[] THIGH = {b("thigh_r"), b("thigh_l")}, SHIN = {b("shin_r"), b("shin_l")}, FOOT = {b("foot_r"), b("foot_l")};
    private static final float DOWN = .6f;

    private MomoRig() {}

    private static int b(String n) { return MESH.bone(n); }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    /** 0 most of the time; a quick 0..1..0 spike every few seconds, offset per entity. */
    private static float twitch(float t, int seed, float period) {
        float phase = (t + (seed * 37 % 1000)) % period;
        return phase < 3 ? Mth.sin(phase / 3f * Mth.PI) : 0;
    }

    /** Where all of her is, for this moment. Hair that would go into the floor lies on it. */
    public static float[] corners(Matrix4f[] pose) {
        float[] v = MESH.pose(pose);
        for (int i = 1; i < v.length; i += 6) v[i] = Math.max(v[i], .05f);
        return v;
    }

    /** How high the middle of her face is when she bites, in blocks. */
    public static float biting() {
        return pose(MomoState.HUNTING, false, 0, 0, 1, 0, 8, 1, -1, 0)[HEAD].transformPosition(new Vector3f(0, 1.4f, -3)).y / 16;
    }

    /** Where the middle of her face is in a jumpscare's pose, in blocks from her feet: across, up, in front. */
    public static Vector3f face(float[] scare, float t) {
        Vector3f p = scare(scare, t)[HEAD].transformPosition(new Vector3f(0, .9f, -3));
        return new Vector3f(p.x / 16, p.y / 16, -p.z / 16);
    }

    /** The same for one of her eyes. */
    public static Vector3f eye(float[] scare, float t, int i) {
        Vector3f p = scare(scare, t)[EYE[i]].getTranslation(new Vector3f());
        return new Vector3f(p.x / 16, p.y / 16, -p.z / 16);
    }

    /**
     * How she is in a jumpscare: standing, {@code how} = how far her head has tipped over, how wide her jaw is, how far she leans in, and how much her talons (one, then the other) have hold of you;
     * then where the lens is (from her feet, in sixteenths) how far it's turned away from her, how much further in front of it they are, how much they close over the picture from its edge, and how far down.
     * They come up on either side of the lens, soles inward, claws past it. (Her legs stretch to get there; they're below the picture.)
     */
    public static Matrix4f[] scare(float[] how, float t) {
        Matrix4f[] w = pose(MomoState.OBSERVING, true, t, 0, 0, 0, 0, 0, -1, 0);
        float tilt = how[0], jaw = how[1], lean = how[2], grip = Math.max(how[3], how[4]);
        w[BODY] = new Matrix4f().translate(MESH.at[BODY]).rotateX(-.04f - lean);
        joint(w, CHEST, -.1f * lean, 0, 0);
        joint(w, NECK, -.5f * lean, 0, -tilt * .22f);
        Vector3f at = joint(w, HEAD, 0, 0, 0).getTranslation(new Vector3f());
        w[HEAD] = new Matrix4f().translate(at).rotateZ(-tilt).rotateX(.16f * Math.min(1, jaw));
        joint(w, JAW, -jaw, 0, 0);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1, jump = grip > .9f ? .05f * Mth.sin(t * 9 + i * 2) * Mth.sin(t * 2.3f) : 0;
            joint(w, EYE[i], jump * .6f, -side * .1f + jump, 0);
        }
        for (int i = 0; i < 3; i++) {                                                 // her hair hangs straight, however far her head goes over
            Vector3f from = w[HEAD].transformPosition(new Vector3f(MESH.at[HAIR[i]]).sub(MESH.at[HEAD]));
            Quaternionf q = w[HEAD].getNormalizedRotation(new Quaternionf());
            q.slerp(new Quaternionf(), .85f);
            w[HAIR[i]] = new Matrix4f().translate(from).rotate(q);
            joint(w, TIPS[i], 0, 0, 0);
        }
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1;
            Vector3f hip = joint(w, THIGH[i], 0, 0, 0).getTranslation(new Vector3f()), home = new Vector3f(MESH.at[FOOT[i]]);
            grip = how[3 + i];
            // on either side of the lens, a little in front of it, whichever way it's turned
            Vector3f hold = how.length < 10 ? home : new Vector3f(side * (6.4f + .4f * how[9]), .5f + side * .7f - 1.2f * how[9] - (how.length < 12 ? 0 : how[11]), 6.5f + 3.5f * how[9]).rotateY(how[8]).add(how[5], how[6], how[7]);
            Vector3f foot = new Vector3f(home).lerp(hold, grip);
            limb(w, THIGH[i], SHIN[i], FOOT[i], hip, foot, new Vector3f(side * .6f, .1f, 1));
            w[FOOT[i]] = new Matrix4f().translate(foot).rotateY((how.length < 10 ? 0 : how[8] * grip) + side * (-.32f + (how.length < 11 ? 0 : 1.6f * how[10])) * grip).rotateZ(side * 1.45f * grip).rotateX(-.15f * grip);
        }
        return w;
    }

    public static Matrix4f[] pose(MomoRenderState s) {
        if (s.scare != null) return scare(s.scare, s.ageInTicks);
        return pose(s.momoState, s.frozen, s.ageInTicks, s.walkAnimationPos, s.walkAnimationSpeed, s.yRot, s.xRot, s.attack, s.dance, s.seed);
    }

    public static Matrix4f[] pose(MomoState state, boolean frozen, float t, float walk, float speed, float yRot, float xRot, float attack, float dance, int seed) {
        Matrix4f[] w = new Matrix4f[MESH.names.length];
        boolean rigid = frozen || state == MomoState.OBSERVING, hunt = state == MomoState.HUNTING;
        float move = rigid ? 0 : Math.min(1, speed * 2.5f);
        if (state == MomoState.STALKING) walk = Mth.floor(walk * 1.5f) / 1.5f;       // stop-motion: she jumps from pose to pose
        float yaw = Mth.clamp(yRot, -80, 80) * Mth.DEG_TO_RAD, pitch = xRot * Mth.DEG_TO_RAD;
        float lean = .04f, neck = 0, tilt = .2f, stride = 15, jaw = 0;       // (neck: how far it's stretched forward)
        switch (state) {
            case STALKING -> { lean = .16f; neck = .3f; tilt = .34f; }
            case HUNTING -> {
                lean = .42f; neck = .75f; stride = 26; jaw = .16f + .05f * Mth.sin(t * .9f);
                yaw += Mth.sin(t * 1.3f) * .05f;
                pitch += Mth.sin(t * 1.9f + 1) * .03f;
                tilt = .16f + Mth.sin(t * .8f) * .08f;
            }
            case VANISHING -> { lean = -.05f; pitch = -.9f; tilt = .75f; jaw = .3f; }
            default -> { }
        }
        float ph = walk * 4 / stride, jab = Mth.sin(ph * Mth.TWO_PI * 2) * move;       // (her walk's own count goes up by four for each block)
        float bite = attack > 0 ? Mth.sin(attack * Mth.PI) : 0;
        if (attack >= 1) bite = 1;                                                    // (held there, in the picture of her that kills you)
        lean += bite * .2f;
        neck += bite * .3f + jab * .1f;
        jaw += bite * .5f;

        // the quick twitches, and now and then a sudden owl-like turn of the head
        float tw = twitch(t, seed, 47) + twitch(t, seed * 7 + 13, 71) * .7f, sp = (t + seed * 53 % 400) % 260;
        float snap = sp < 14 ? (sp < 2 ? sp / 2 : sp > 12 ? (14 - sp) / 2 : 1) : 0, nod = 0, roll = 0;
        if (hunt) { tw *= .25f; snap = 0; }
        if (dance >= 0) {                                                            // listening to her song: a slow sway and a deep nod on every beat
            tw = snap = 0;
            nod = MomoDance.nod(dance);
            float sway = MomoDance.sway(dance);
            roll = sway * .07f;
            tilt = .1f + sway * .18f;
        }
        yaw += tw * .4f + snap * ((seed & 1) == 0 ? 1.2f : -1.2f);
        tilt += tw * .55f + snap * .35f;

        float bob = Math.abs(Mth.sin(ph * Mth.TWO_PI)) * move, breath = rigid ? 0 : Mth.sin(t * .07f) * .12f;
        w[BODY] = new Matrix4f().translate(0, MESH.at[BODY].y - .9f * move - (hunt ? 1.1f : 0) + .5f * bob + breath, MESH.at[BODY].z).rotateZ(-roll + Mth.sin(ph * Mth.TWO_PI) * .05f * move).rotateX(-lean);
        joint(w, CHEST, -.15f * neck, 0, 0);
        joint(w, NECK, -.55f * neck, yaw * .25f, 0);
        // her head is held level, whatever it's on the end of
        Vector3f at = joint(w, HEAD, 0, 0, 0).getTranslation(new Vector3f());
        w[HEAD] = new Matrix4f().translate(at).rotateY(yaw).rotateZ(-tilt).rotateX(-pitch - nod * .4f + .06f * neck);
        joint(w, JAW, -jaw, 0, 0);
        for (int i = 0; i < 2; i++) {                                                 // each eye looks where it likes, more or less at you
            float side = i == 0 ? -1 : 1, d = Mth.sin(t * .013f + i * 1.9f) * Mth.sin(t * .031f + i);
            joint(w, EYE[i], rigid ? 0 : .06f * d, -side * .1f + (rigid ? 0 : .12f * d) + twitch(t, seed * 5 + i * 311, 97) * .3f * side, 0);
        }
        for (int i = 0; i < 3; i++) {                                                 // hair: from her head, but hanging down, and a little behind her as she goes
            Vector3f from = w[HEAD].transformPosition(new Vector3f(MESH.at[HAIR[i]]).sub(MESH.at[HEAD]));
            float side = i == 0 ? -1 : i == 1 ? 1 : 0, sw = rigid ? 0 : Mth.sin(t * .05f + i * 1.7f) * .02f + jab * .05f, back = i == 2 ? -Math.min(1.25f, 2.1f * neck * neck) : -.12f * move;       // (stretched out, it lies along her back)
            Quaternionf q = w[HEAD].getNormalizedRotation(new Quaternionf()), down = new Quaternionf().rotateY(yaw * .8f);
            q.slerp(down, .85f);
            w[HAIR[i]] = new Matrix4f().translate(from).rotate(q).rotateX(back + sw).rotateZ(side * .02f + Mth.sin(ph * Mth.TWO_PI) * .05f * move);
            joint(w, TIPS[i], (i == 2 ? -back * .15f : back * .3f) + sw * 1.4f, 0, Mth.sin(ph * Mth.TWO_PI - .8f) * .06f * move);
        }

        for (int i = 0; i < 2; i++) {
            Vector3f hip = joint(w, THIGH[i], 0, 0, 0).getTranslation(new Vector3f()), home = MESH.at[FOOT[i]];
            float u = Mth.frac(ph + i * .5f), half = stride * DOWN / 2 * move, z, lift = 0;
            if (u < DOWN) z = Mth.lerp(u / DOWN, -half, half);
            else { float k = (u - DOWN) / (1 - DOWN); z = Mth.lerp(smooth(k), half, -half); lift = Mth.sin(k * Mth.PI) * move; }
            float reach = Mth.clamp(z, -6.5f, 6.5f), slip = Math.abs(z) - Math.abs(reach);     // (a longer step than her legs are leaves the floor at its ends)
            Vector3f foot = new Vector3f(home.x * (1 - .15f * move), home.y + lift * 3.4f + Math.max(0, slip) * .4f, home.z + reach);
            Vector3f end = limb(w, THIGH[i], SHIN[i], FOOT[i], hip, foot, new Vector3f((i == 0 ? -1 : 1) * .25f, .1f, 1));
            w[FOOT[i]] = new Matrix4f().translate(end).rotateX(-.7f * lift - Math.max(0, z > 0 ? slip : -slip) * .1f);
        }
        return w;
    }

    /** A bone on its parent, turned from how it was made. */
    private static Matrix4f joint(Matrix4f[] w, int i, float x, float y, float z) {
        int p = MESH.parent[i];
        return w[i] = new Matrix4f(w[p]).translate(MESH.at[i].x - MESH.at[p].x, MESH.at[i].y - MESH.at[p].y, MESH.at[i].z - MESH.at[p].z).rotateZ(z).rotateY(y).rotateX(x);
    }

    private static Vector3f limb(Matrix4f[] w, int one, int two, int three, Vector3f a, Vector3f b, Vector3f pole) { return LifeformRig.limb(MESH.at, w, one, two, three, a, b, pole); }
}
