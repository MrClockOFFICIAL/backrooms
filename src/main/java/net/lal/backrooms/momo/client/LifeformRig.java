package net.lal.backrooms.momo.client;

import net.minecraft.util.Mth;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How the Fisher Mill Lifeform holds itself: hunched, its head hanging, its long hands down past its knees, on three legs that are put down one after another and stay where they're put.
 * Where it can't stand it goes down on its hands; and it can climb up out of the floor, hands first (out of its blob).
 */
public final class LifeformRig {
    public static final BoxMesh MESH = BoxMesh.load("lifeform");

    private static final int PELVIS = b("pelvis"), SPINE = b("spine"), CHEST = b("chest"), NECK = b("neck"), HEAD = b("head");
    private static final int[] ARM = {b("arm_r"), b("arm_l")}, FORE = {b("fore_r"), b("fore_l")}, HAND = {b("hand_r"), b("hand_l")};
    private static final int[] THIGH = {b("thigh_r"), b("thigh_l"), b("thigh_b")}, SHIN = {b("shin_r"), b("shin_l"), b("shin_b")}, FOOT = {b("foot_r"), b("foot_l"), b("foot_b")};
    /** How far it goes between one foot's being put down and its next (sixteenths), and how much of that each foot spends on the ground. */
    private static final float STRIDE = 33, DOWN = 2 / 3f;

    private LifeformRig() {}

    private static int b(String n) { return MESH.bone(n); }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    private static float span(float t, float from, float to) { return smooth((t - from) / (to - from)); }

    /** The middle of its blank face (sixteenths from its feet, its front at -z). */
    public static Vector3f face(SlimeWalkerRenderState s) { return pose(s)[HEAD].transformPosition(new Vector3f(0, 3.5f, -3)); }

    /** Every bone, for this moment. */
    public static Matrix4f[] pose(SlimeWalkerRenderState s) {
        return pose(s.ageInTicks, s.walkAnimationPos, s.walkAnimationSpeed, s.yRot, s.xRot, s.crouch, s.emerge, s.attack);
    }

    /** {@code t} its age in ticks; {@code crouch}, {@code e} (how far it has climbed out) and {@code attack} as in {@link SlimeWalkerRenderState}. */
    public static Matrix4f[] pose(float t, float walk, float speed, float yRot, float xRot, float crouch, float e, float attack) {
        Matrix4f[] w = new Matrix4f[MESH.names.length];
        float move = Math.min(1, speed * 2.5f), c = Mth.clamp(crouch, 0, 1);
        float ph = walk * 4 / STRIDE;                 // (its walk's own count goes up by four for each block)
        float out = 1 - span(e, .1f, .62f);                           // 1: all of it still under the floor
        float low = Math.max(c, e < 1 ? .62f * (1 - span(e, .6f, 1)) : 0);
        float hit = attack > 0 ? Mth.sin(attack * Mth.PI) : 0;
        float sway = Mth.sin(ph * Mth.TWO_PI) * move, breath = Mth.sin(t * .055f);

        // ---- the trunk
        float bend = .5f * low + .75f * low * low, drop = 17.5f * low + 3.6f * move * (1 - low) + .7f * Math.abs(Mth.sin(ph * Mth.PI * 3)) * move + .4f * breath * (1 - low);
        w[PELVIS] = new Matrix4f().translate(sway * 1.1f, MESH.at[PELVIS].y - drop - 47 * out, MESH.at[PELVIS].z + 5 * low)
                .rotateZ(sway * .06f).rotateY(sway * .1f).rotateX(-.36f * bend - .05f * move);
        joint(w, SPINE, -.34f * bend - .06f * move + .015f * breath, -sway * .1f, Mth.sin(t * .031f) * .025f);
        joint(w, CHEST, -.3f * bend - .08f * move - .3f * hit + .02f * breath, -sway * .12f, -sway * .05f);
        // ---- the head hangs and lolls, and turns slowly to you; low down it's lifted to see where it's going
        float look = Mth.clamp(yRot, -65, 65) * Mth.DEG_TO_RAD, twitch = Mth.sin(t * .37f) > .985f ? .16f : 0;
        joint(w, NECK, .62f * bend + .12f * hit - .04f * breath, look * .3f, Mth.sin(t * .027f) * .07f);
        joint(w, HEAD, .75f * bend + .3f * hit + .1f * move - xRot * Mth.DEG_TO_RAD * .35f + Mth.sin(t * .041f) * .05f, look * .4f * (1 - .4f * low), Mth.sin(t * .03f) * .16f + twitch + look * .12f);

        // ---- the legs: two out of three are always down
        for (int i = 0; i < 3; i++) {
            Vector3f hip = joint(w, THIGH[i], 0, 0, 0).getTranslation(new Vector3f());
            Vector3f home = new Vector3f(MESH.at[FOOT[i]]);
            if (i < 2) home.x *= 1 + .45f * low; else home.z = Mth.lerp(move, home.z, 6) + 3 * low;
            float u = Mth.frac(ph + i / 3f), half = STRIDE * DOWN / 2 * (1 - .35f * low) * move, lift = 0, z;
            if (u < DOWN) z = Mth.lerp(u / DOWN, -half, half);
            else { float k = (u - DOWN) / (1 - DOWN); z = Mth.lerp(smooth(k), half, -half); lift = Mth.sin(k * Mth.PI) * move; }
            float step = e < 1 ? span(e, .5f + .1f * i, .72f + .1f * i) : 1;            // climbing out: the feet come up onto the floor last, one by one
            Vector3f foot = new Vector3f(home.x, home.y + lift * 5.5f, home.z + z);
            if (step < 1) foot.lerp(new Vector3f(home.x * .6f, home.y - 26, home.z * .5f), 1 - step).add(0, Mth.sin(step * Mth.PI) * 5, 0);
            Vector3f pole = i == 2 ? new Vector3f(-.35f, .15f * low, 1) : new Vector3f((i == 0 ? -1 : 1) * (.32f + .9f * low), .5f * low, -1);
            Vector3f end = limb(w, THIGH[i], SHIN[i], FOOT[i], hip, foot, pole);
            float toe = i == 2 ? -.55f * lift : -.45f * lift + (u < DOWN ? 0 : .25f * lift);
            w[FOOT[i]] = new Matrix4f().translate(end).rotateY(i == 2 ? .25f * low : (i == 0 ? .16f : -.16f) * (1 + low)).rotateX(toe * move - .8f * (1 - step));
        }

        // ---- the arms: hanging, swinging out of step; or on the floor ahead of it, hand over hand
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1 : 1, len = i == 0 ? 1 : 1.06f;
            Vector3f sh = joint(w, ARM[i], 0, 0, 0).getTranslation(new Vector3f());
            float sw = Mth.sin(ph * Mth.TWO_PI + (i == 0 ? 0 : Mth.PI)) * move, idle = Mth.sin(t * .043f + i * 2.1f);
            Vector3f hang = new Vector3f(sh.x + side * (2.6f + .5f * idle), sh.y - 27.5f * len, sh.z - 3.5f - 3 * move - sw * 8 + idle * .7f);
            Vector3f dir = new Vector3f(side * .05f, -1, -.12f - .2f * sw);
            hang.y = Math.max(hang.y, 14.5f);                                                                  // (its fingers clear of the floor)
            float u = Mth.frac(ph + (i == 0 ? .1f : .6f)), reach = u < .6f ? Mth.lerp(u / .6f, 8, -8) : Mth.lerp(smooth((u - .6f) / .4f), -8, 8), up = u < .6f ? 0 : Mth.sin((u - .6f) / .4f * Mth.PI) * 5;
            float floor = Mth.clamp((c - .55f) / .4f, 0, 1);
            if (floor > 0) {                                                                                  // crawling
                hang.lerp(new Vector3f(side * 9.5f, 3.2f + up * move, sh.z - 9 - reach * move), floor);
                dir.lerp(new Vector3f(side * .12f, -.1f, -1), floor);
            } else hang.z -= 5 * c;
            if (e < 1) {                                                                                      // climbing out: one hand comes up and down onto the floor, then the other, and they push
                float a = e - (i == 0 ? 0 : .1f), rise = span(a, 0, .1f), plant = span(a, .06f, .2f), go = span(e, .66f + .08f * i, .92f + .08f * i);
                Vector3f hold = new Vector3f(side * Mth.lerp(plant, 5, 14.5f), Mth.lerp(plant, -16 + 30 * rise, 2.6f), Mth.lerp(plant, -3, -9));
                hang.lerp(hold, 1 - go);
                dir.lerp(new Vector3f(side * .35f, Mth.lerp(plant, .8f, -.12f), -1), 1 - go);
            }
            if (hit > 0) {                                                                                    // it takes a swing at you with both, the left a little after
                hang.lerp(new Vector3f(side * (9 - 7 * hit), sh.y - 6 + 5 * (1 - hit), sh.z - 21), Math.min(1, hit * (i == 0 ? 1 : .8f)));
                dir.lerp(new Vector3f(-side * .35f, -.35f, -1), hit * .9f);
            }
            Vector3f end = limb(w, ARM[i], FORE[i], HAND[i], sh, hang, new Vector3f(side * (.55f + .5f * low), .35f * low + .1f, .8f - .5f * low));
            w[HAND[i]] = new Matrix4f().translate(end).rotate(turn(sub(HAND[i], FORE[i]), dir.normalize()));
        }
        return w;
    }

    /** A bone on its parent, turned from how it was made. */
    private static Matrix4f joint(Matrix4f[] w, int i, float x, float y, float z) {
        int p = MESH.parent[i];
        return w[i] = new Matrix4f(w[p]).translate(MESH.at[i].x - MESH.at[p].x, MESH.at[i].y - MESH.at[p].y, MESH.at[i].z - MESH.at[p].z).rotateZ(z).rotateY(y).rotateX(x);
    }

    private static Vector3f sub(int a, int b) { return new Vector3f(MESH.at[a]).sub(MESH.at[b]); }

    private static Quaternionf turn(Vector3f from, Vector3f to) { return new Quaternionf().rotationTo(from, to); }

    /** A limb of two bones from {@code a} to {@code b}, its middle joint towards {@code pole}. Returns where its end really is. */
    private static Vector3f limb(Matrix4f[] w, int one, int two, int three, Vector3f a, Vector3f b, Vector3f pole) { return limb(MESH.at, w, one, two, three, a, b, pole); }

    public static Vector3f limb(Vector3f[] at, Matrix4f[] w, int one, int two, int three, Vector3f a, Vector3f b, Vector3f pole) {
        Vector3f d1 = new Vector3f(at[two]).sub(at[one]), d2 = new Vector3f(at[three]).sub(at[two]), to = new Vector3f(b).sub(a);
        float l1 = d1.length(), l2 = d2.length(), l = Mth.clamp(to.length(), Math.abs(l1 - l2) + .2f, (l1 + l2) * .995f);
        to.normalize();
        Vector3f end = new Vector3f(to).mul(l).add(a), side = new Vector3f(pole).sub(new Vector3f(to).mul(pole.dot(to))).normalize();
        float along = (l1 * l1 + l * l - l2 * l2) / (2 * l), off = Mth.sqrt(Math.max(0, l1 * l1 - along * along));
        Vector3f mid = new Vector3f(a).add(new Vector3f(to).mul(along)).add(side.mul(off));
        w[one] = new Matrix4f().translate(a).rotate(turn(d1, new Vector3f(mid).sub(a)));
        w[two] = new Matrix4f().translate(mid).rotate(turn(d2, new Vector3f(end).sub(mid)));
        return end;
    }
}
