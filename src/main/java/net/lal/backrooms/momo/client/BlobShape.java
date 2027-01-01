package net.lal.backrooms.momo.client;

import net.lal.backrooms.fisher_mill.SlimeBlobEntity;
import net.minecraft.util.Mth;

/**
 * The blob: a stepped wet heap of slime, all boxes, with a skirt spread over the mud, strands stuck to the floor, and roots growing out of it. It beats like a heart, a big beat and a smaller one
 * just after, and the beat runs out along the roots. When it's burst it splits down the middle, and sinks.
 */
public final class BlobShape {
    public static final BoxMesh MESH = BoxMesh.load("blob");

    private BlobShape() {}

    /** The beat, 0 to 1: a big swell, then a smaller one straight after. */
    public static float beat(float age) {
        float p = Mth.positiveModulo(age, SlimeBlobEntity.BEAT) / SlimeBlobEntity.BEAT;
        if (p < 0.14f) return Mth.sin(Mth.PI * p / 0.14f);
        if (p > 0.2f && p < 0.32f) return 0.65f * Mth.sin(Mth.PI * (p - 0.2f) / 0.12f);
        return 0;
    }

    /** Every corner of it, for this moment. {@code grown} 0 to 1; {@code split} 0 whole, to 1 gone. */
    public static float[] pose(float age, float grown, float split) {
        BoxMesh m = MESH;
        float[] out = new float[m.corners * 6];
        boolean beats = grown >= 1 && split <= 0;
        float g = Math.max(.04f, grown), quiver = beats ? 0 : .15f * Mth.sin(age * .3f);
        float[] late = new float[41];
        for (int i = 0; i < late.length; i++) late[i] = beats ? beat(age - i * .3f) : quiver;                       // the beat, further and further out
        float open = Mth.clamp(split / .3f, 0, 1), sink = Mth.clamp((split - .12f) / .75f, 0, 1), gone = Mth.clamp((split - .7f) / .3f, 0, 1);
        open = open * open * (3 - 2 * open);
        for (int i = 0; i < m.corners; i += BoxMesh.BOX) {                         // each box moves as one, and stays a box
            float cx = 0, cy = 0, cz = 0;
            for (int k = i; k < i + BoxMesh.BOX; k++) { cx += m.pos[k * 3]; cy += m.pos[k * 3 + 1]; cz += m.pos[k * 3 + 2]; }
            cx /= BoxMesh.BOX; cy /= BoxMesh.BOX; cz /= BoxMesh.BOX;
            float swell = m.extra[i / 2], d = m.extra[i / 2 + 1], b = late[Math.min(40, (int) d)];
            float fat = 1 + .22f * b * (1 - swell);                                // the roots only thicken
            // the roots reach out as it grows
            float r = grown >= 1 ? 1 : g * (d > 14 ? Mth.lerp(Mth.clamp((d - 14) / 20, 0, 1), 1, .6f + .4f * g) : 1);
            float wide = r * (1 + .10f * b * swell), high = g * (1 + .24f * b * swell) * (1 + .015f * Mth.sin(age * .05f + cx * .2f)), aside = 0, down = 0;
            if (split > 0) {                                                       // torn open along its length, the halves slumping aside, then down into the mud
                float tear = Mth.clamp(1 - Math.abs(cx) / 10, 0, 1) * Mth.clamp(1 - Math.abs(cz) / 13, 0, 1);
                aside = (cx < 0 ? -1 : 1) * open * (6.5f * tear + 2.5f * swell);
                high *= (1 - .85f * open * tear) * (1 - .72f * sink * swell) * (1 - gone * .97f);
                wide *= 1 - .25f * gone;
                down = gone * .6f;
            }
            for (int k = i; k < i + BoxMesh.BOX; k++) {
                float x = cx + (m.pos[k * 3] - cx) * fat, y = Math.max(0, cy + (m.pos[k * 3 + 1] - cy) * fat), z = cz + (m.pos[k * 3 + 2] - cz) * fat;
                int o = k * 6, n = k / 4 * 3;
                out[o] = x * wide + aside; out[o + 1] = y * high - down; out[o + 2] = z * wide;
                out[o + 3] = m.nrm[n]; out[o + 4] = m.nrm[n + 1]; out[o + 5] = m.nrm[n + 2];
            }
        }
        return out;
    }
}
