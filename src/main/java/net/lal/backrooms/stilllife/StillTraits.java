package net.lal.backrooms.stilllife;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What is wrong with one Still Life: everything here comes from its seed, so the same one is always wrong in the same way, on every
 * screen. Two to four strong features and small ones everywhere else. Lengths are in skin pixels (16 to a block), angles in radians.
 * No game classes, so {@code tools/make_still_life.py} can use it too.
 */
public final class StillTraits {
    public enum Strong { LONG_ARMS, ONE_LONG_ARM, UNEVEN_LEGS, LONG_LEGS, TALL_BODY, SHORT_BODY, HEAD_OFF, LONG_NECK, TWO_HEADS, THIRD_ARM, WRONG_JOINT, BIG_HEAD, SMALL_HEAD, FIST, BOOT,
        INSIDE_OUT, FLAT, SHOULDER, EYES, BIG_EYE, THIRD_EYE, GRIN, DOUBLED;

        public boolean face() { return ordinal() >= EYES.ordinal(); }
    }

    /** How often each strong feature is picked, against the others. The rare ones of the brief are rare here too. */
    private static final double[] WEIGHT = {1, 1, .7, .7, .8, .7, 1, .8, .55, .25, .7, .6, .6, .9, .9, .2, .2, .7, 1.3, .8, .5, 1.5, .4};
    /** The tallest one can stand, and the shortest. */
    public static final float MAX_HEIGHT = 43, MIN_HEIGHT = 26;

    public final long seed;
    public final List<Strong> strong = new ArrayList<>();
    /** Lengths against a player's: 1 is a player's. Index 0 right, 1 left. */
    public final float[] arm = {1, 1}, leg = {1, 1}, fist = {1, 1}, boot = {1, 1}, shoulder = {0, 0};
    public final float[] armX = {0, 0}, armZ = {0, 0}, legX = {0, 0}, legZ = {0, 0};
    public float body = 1, neck, head = 1, headX, headY, headZ, headPitch, headYaw, headRoll, lean, stoop;
    public boolean twoHeads, thirdArm;
    public float h2X, h2Y, h2Z, h2Pitch, h2Yaw, h2Roll;
    public int arm3Side;
    public float arm3Y, arm3X, arm3Roll;
    /** Which limb is squashed flat, or has lost (or half lost) its outer layer: 0, 1 arms, 2, 3 legs; -1 none. */
    public int flat = -1, bare = -1;
    public boolean floating;
    // the face, in face pixels
    public final int[] eyeX = {0, 0}, eyeY = {0, 0};
    public int bigEye = -1, thirdX = -1, thirdY, grin;
    public boolean doubled;

    private StillTraits(long seed) { this.seed = seed; }

    /** Nothing wrong at all: for showing a skin as it was. */
    public static StillTraits plain() { return new StillTraits(0); }

    /** @param faceless the skin has no face to change, so everything wrong is in the shape. @param much 1 as designed; less is milder, more is worse. */
    public static StillTraits of(long seed, boolean faceless, double much) {
        StillTraits t = new StillTraits(seed);
        Random r = new Random(seed * 0x9E3779B97F4A7C15L ^ 0x57111L);
        for (int i = 0; i < 3; i++) r.nextLong();
        float k = (float) Math.max(0.2, Math.min(1.5, much));
        // a little wrong everywhere
        for (int i = 0; i < 2; i++) {
            t.arm[i] = 1 + (r.nextFloat() * 0.16f - 0.03f) * k;
            t.armZ[i] = (r.nextFloat() * 0.06f + 0.02f) * (i == 0 ? 1 : -1);
            t.armX[i] = (r.nextFloat() - 0.5f) * 0.12f;
            t.shoulder[i] = (r.nextFloat() - 0.5f) * 0.8f * k;
        }
        float legs = 1 + (r.nextFloat() - 0.5f) * 0.12f * k;
        t.leg[0] = t.leg[1] = legs;
        t.body = 1 + (r.nextFloat() - 0.5f) * 0.12f * k;
        t.head = 1 + (r.nextFloat() - 0.5f) * 0.1f * k;
        t.headRoll = (r.nextFloat() - 0.5f) * 0.1f * k;
        t.lean = (r.nextFloat() - 0.5f) * 0.05f * k;
        t.stoop = r.nextFloat() * 0.06f * k;
        if (!faceless) {                                                                       // hardly anybody's eyes are quite level, or quite where they were
            int e = r.nextInt(5);
            if (e < 2) t.eyeY[e] = -1;
            else if (e == 2) t.eyeX[r.nextInt(2)] = r.nextBoolean() ? 1 : -1;
            else if (e == 3) t.grin = r.nextInt(3) == 0 ? 1 : 0;
        }
        // and badly wrong somewhere
        int n = 2 + r.nextInt(3), side = r.nextInt(2);
        for (int guard = 0; t.strong.size() < n && guard < 200; guard++) {
            Strong s = pick(r, faceless);
            if (!t.strong.contains(s) && t.fits(s)) t.strong.add(s);
        }
        for (Strong s : t.strong) {
            int i = r.nextInt(2), sg = r.nextBoolean() ? 1 : -1;
            float u = r.nextFloat();
            switch (s) {
                case LONG_ARMS -> { t.arm[0] = 1 + (0.45f + u * 0.45f) * k; t.arm[1] = 1 + (0.45f + r.nextFloat() * 0.45f) * k; }
                case ONE_LONG_ARM -> t.arm[side] = 1 + (0.6f + u * 0.5f) * k;
                case UNEVEN_LEGS -> t.leg[i] *= 1 - (0.14f + u * 0.16f) * k;
                case LONG_LEGS -> t.leg[0] = t.leg[1] = 1 + (0.35f + u * 0.35f) * k;
                case TALL_BODY -> t.body = 1 + (0.45f + u * 0.4f) * k;
                case SHORT_BODY -> { t.body = 1 - (0.3f + u * 0.15f) * Math.min(1, k); t.leg[0] *= 1.25f; t.leg[1] *= 1.25f; }
                case HEAD_OFF -> {
                    t.headX = sg * (1.2f + u * 1.6f) * k;
                    t.headY = (r.nextInt(3) - 1) * (0.8f + r.nextFloat()) * k;            // sunk into the shoulders, or floating a little above them
                    t.headZ = -r.nextFloat() * 2 * k;
                    t.headRoll = sg * r.nextFloat() * 0.35f * k;
                    t.headYaw = -sg * r.nextFloat() * 0.35f * k;
                }
                case LONG_NECK -> { t.neck = (4 + u * 5) * k; t.headRoll = sg * (0.1f + r.nextFloat() * 0.3f) * k; }
                case TWO_HEADS -> {
                    t.twoHeads = true;
                    boolean apart = r.nextInt(5) == 0;                                      // rarely side by side; else through one another
                    t.h2X = sg * (apart ? 7.6f : 2.6f + u * 2);
                    t.h2Y = -r.nextFloat() * 1.4f;
                    t.h2Z = apart ? 0 : 0.5f + r.nextFloat() * 1.2f;
                    t.h2Roll = sg * (0.12f + r.nextFloat() * 0.25f);
                    t.h2Yaw = sg * (0.25f + r.nextFloat() * 0.5f);
                    t.h2Pitch = (r.nextFloat() - 0.5f) * 0.3f;
                    t.headX -= sg * (apart ? 3.8f : 1);
                    if (apart) t.h2X = sg * 3.8f;
                }
                case THIRD_ARM -> { t.thirdArm = true; t.arm3Side = sg; t.arm3Y = 2 + u * 3; t.arm3Roll = 0.35f + r.nextFloat() * 0.6f; t.arm3X = (r.nextFloat() - 0.6f) * 0.9f; }
                case WRONG_JOINT -> {
                    if (r.nextInt(3) > 0) { t.armX[i] = (0.5f + u * 0.8f) * k; t.armZ[i] = (i == 0 ? 1 : -1) * (0.3f + r.nextFloat() * 0.6f) * k; }
                    else { t.legX[i] = 0.18f + u * 0.2f; t.legZ[i] = (i == 0 ? 1 : -1) * (0.12f + r.nextFloat() * 0.12f); }
                }
                case BIG_HEAD -> t.head = 1 + (0.2f + u * 0.2f) * k;
                case SMALL_HEAD -> t.head = 1 - (0.2f + u * 0.15f) * Math.min(1.2f, k);
                case FIST -> t.fist[side] = 1 + (0.6f + u * 0.7f) * k;
                case BOOT -> t.boot[i] = 1 + (0.45f + u * 0.5f) * k;
                case INSIDE_OUT -> { t.bare = r.nextInt(4); t.floating = r.nextBoolean(); }
                case FLAT -> t.flat = r.nextInt(4);
                case SHOULDER -> t.shoulder[i] = -(1.6f + u * 1.6f) * k;
                case EYES -> {
                    t.eyeX[0] = t.eyeX[1] = t.eyeY[0] = t.eyeY[1] = 0;
                    int kind = r.nextInt(3);
                    if (kind == 0) { t.eyeX[0] = -1; t.eyeX[1] = 1; }                       // too far apart
                    if (kind == 1) { t.eyeX[0] = 1; t.eyeX[1] = r.nextBoolean() ? 0 : -1; }  // too close
                    int up = r.nextBoolean() ? 1 : 0;                                        // and never level
                    t.eyeY[up] = -1;
                    if (kind == 2 || r.nextInt(3) == 0) t.eyeY[1 - up] = 1;
                }
                case BIG_EYE -> t.bigEye = i;
                case THIRD_EYE -> { t.thirdX = i == 0 ? 1 + r.nextInt(2) : 4 + r.nextInt(2); t.thirdY = r.nextBoolean() ? 2 : 5; }
                case GRIN -> t.grin = r.nextInt(3) == 0 ? 2 : 1;
                case DOUBLED -> t.doubled = true;
            }
        }
        t.settle();
        return t;
    }

    private static Strong pick(Random r, boolean faceless) {
        double sum = 0;
        for (Strong s : Strong.values()) if (!faceless || !s.face()) sum += WEIGHT[s.ordinal()];
        double x = r.nextDouble() * sum;
        for (Strong s : Strong.values()) if ((!faceless || !s.face()) && (x -= WEIGHT[s.ordinal()]) < 0) return s;
        return Strong.LONG_ARMS;
    }

    /** Some undo or hide one another. */
    private boolean fits(Strong s) {
        return switch (s) {
            case LONG_ARMS -> !has(Strong.ONE_LONG_ARM);
            case ONE_LONG_ARM -> !has(Strong.LONG_ARMS);
            case UNEVEN_LEGS -> !has(Strong.LONG_LEGS) && !has(Strong.BOOT);
            case LONG_LEGS -> !has(Strong.UNEVEN_LEGS) && !has(Strong.TALL_BODY) && !has(Strong.SHORT_BODY);
            case TALL_BODY -> !has(Strong.LONG_LEGS) && !has(Strong.SHORT_BODY);
            case SHORT_BODY -> !has(Strong.LONG_LEGS) && !has(Strong.TALL_BODY);
            case HEAD_OFF -> !has(Strong.LONG_NECK) && !has(Strong.TWO_HEADS);
            case LONG_NECK -> !has(Strong.HEAD_OFF) && !has(Strong.TWO_HEADS);
            case TWO_HEADS -> !has(Strong.HEAD_OFF) && !has(Strong.LONG_NECK) && !has(Strong.BIG_HEAD);
            case BIG_HEAD -> !has(Strong.SMALL_HEAD) && !has(Strong.TWO_HEADS);
            case SMALL_HEAD -> !has(Strong.BIG_HEAD);
            case BOOT -> !has(Strong.UNEVEN_LEGS);
            case DOUBLED -> !has(Strong.GRIN) && !has(Strong.THIRD_EYE) && !has(Strong.BIG_EYE);
            case GRIN, THIRD_EYE, BIG_EYE -> !has(Strong.DOUBLED);
            default -> true;
        };
    }

    public boolean has(Strong s) { return strong.contains(s); }

    /** Wrong, not monstrous: it still has to read as a person and stand in an ordinary room. */
    private void settle() {
        for (int i = 0; i < 2; i++) { arm[i] = clamp(arm[i], 0.85f, 2.6f); leg[i] = clamp(leg[i], 0.62f, 1.8f); fist[i] = clamp(fist[i], 1, 2.4f); boot[i] = clamp(boot[i], 1, 2.1f); }
        body = clamp(body, 0.55f, 1.9f);
        head = clamp(head, 0.62f, 1.45f);
        neck = clamp(neck, 0, 10);
        float over = height() - MAX_HEIGHT;
        if (over > 0 && neck > 0) { float c = Math.min(over, neck - Math.min(neck, 3.5f)); neck -= c; over -= c; }
        if (over > 0) { float c = Math.min(over, 12 * body - 13); if (c > 0) { body -= c / 12; over -= c; } }
        if (over > 0) { float f = 1 - over / (12 * Math.max(leg[0], leg[1])); leg[0] *= f; leg[1] *= f; }
        // an arm may touch the floor but not go through it
        for (int i = 0; i < 2; i++) {
            float room = (hip() + 12 * body - 2 - shoulder[i] * 0) / 10f, fistDrop = (fist[i] - 1) * 4 / 10f;
            arm[i] = Math.min(arm[i], Math.max(0.85f, room - fistDrop));
        }
    }

    public float hip() { return 12 * Math.max(leg[0], leg[1]); }

    /** From the floor to the top of the head, in skin pixels (a player is 32). */
    public float height() { return hip() + 12 * body + neck + 8 * head + Math.max(0, -headY); }

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }

    /** For telling two of them apart in a test. */
    public String print() {
        return String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f %.2f %.2f %.1f %.2f %.1f %.1f %.2f %.2f %.2f %.2f %b %b %d %d %d%d%d%d %d %d %d %b", arm[0], arm[1], leg[0], leg[1], body, neck, head, headX, headY,
                fist[0], fist[1], boot[0], boot[1], twoHeads, thirdArm, flat, bare, eyeX[0], eyeX[1], eyeY[0], eyeY[1], bigEye, thirdX, grin, doubled);
    }
}
