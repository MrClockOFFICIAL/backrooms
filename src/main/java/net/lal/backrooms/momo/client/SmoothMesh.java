package net.lal.backrooms.momo.client;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * A smooth skin made by tools/make_momo_real.py: small four-sided patches over rounded shapes that melt into each other, each corner moved by up to three bones.
 * Sixteenths of a block, y up from the ground, the front at -z; {@link #draw} turns that into what an entity's renderer draws in.
 */
public final class SmoothMesh {
    public final String[] names;
    public final int[] parent;
    /** Each bone's joint, as the skin was made. */
    public final Vector3f[] at;
    private final int corners;
    private final float[] pos, nrm, weight;
    private final byte[] bone;
    private final int[] quads;
    private final int texels, wide, high;

    private SmoothMesh(DataInputStream in) throws IOException {
        int nb = in.readInt(), nv = in.readInt(), nq = in.readInt();
        texels = in.readInt();
        wide = in.readInt();
        high = in.readInt();
        names = new String[nb];
        parent = new int[nb];
        at = new Vector3f[nb];
        for (int i = 0; i < nb; i++) {
            names[i] = new String(in.readNBytes(in.readByte()), java.nio.charset.StandardCharsets.UTF_8);
            parent[i] = in.readByte();
            at[i] = new Vector3f(in.readFloat(), in.readFloat(), in.readFloat());
        }
        corners = nv;
        pos = floats(in, nv * 3);
        nrm = floats(in, nv * 3);
        bone = in.readNBytes(nv * 3);
        weight = floats(in, nv * 3);
        floats(in, nv * 2);                                         // (only the old blob used these)
        quads = new int[nq * 4];
        for (int i = 0; i < quads.length; i++) quads[i] = in.readUnsignedShort();
    }

    private static float[] floats(DataInputStream in, int n) throws IOException {
        float[] f = new float[n];
        for (int i = 0; i < n; i++) f[i] = in.readFloat();
        return f;
    }

    public static SmoothMesh load(String name) {
        try (InputStream in = SmoothMesh.class.getResourceAsStream("/assets/backrooms/meshes/" + name + ".bin")) {
            return new SmoothMesh(new DataInputStream(new BufferedInputStream(in)));
        } catch (IOException e) {
            throw new IllegalStateException("mesh " + name, e);
        }
    }

    public int bone(String name) {
        for (int i = 0; i < names.length; i++) if (names[i].equals(name)) return i;
        throw new IllegalArgumentException(name);
    }

    /** Where every corner is, and which way it faces, with the bones where they are now ({@code now}: from each bone's own space, its joint at 0, to the entity's). */
    public float[] pose(Matrix4f[] now) {
        float[] out = new float[corners * 6];
        Matrix4f[] m = new Matrix4f[now.length];
        for (int i = 0; i < m.length; i++) m[i] = new Matrix4f(now[i]).translate(-at[i].x, -at[i].y, -at[i].z);
        Vector3f p = new Vector3f(), n = new Vector3f();
        for (int i = 0; i < corners; i++) {
            float x = 0, y = 0, z = 0, a = 0, b = 0, c = 0;
            for (int k = 0; k < 3; k++) {
                float w = weight[i * 3 + k];
                if (w < .002f) continue;
                Matrix4f t = m[bone[i * 3 + k]];
                t.transformPosition(p.set(pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2]));
                t.transformDirection(n.set(nrm[i * 3], nrm[i * 3 + 1], nrm[i * 3 + 2]));
                x += p.x * w; y += p.y * w; z += p.z * w;
                a += n.x * w; b += n.y * w; c += n.z * w;
            }
            float l = (float) Math.sqrt(a * a + b * b + c * c) + 1e-6f;
            int o = i * 6;
            out[o] = x; out[o + 1] = y; out[o + 2] = z;
            out[o + 3] = a / l; out[o + 4] = b / l; out[o + 5] = c / l;
        }
        return out;
    }

    /** The bone that moves a corner most. */
    public String mover(int corner) {
        int k = weight[corner * 3 + 1] > weight[corner * 3] ? 1 : 0;
        if (weight[corner * 3 + 2] > weight[corner * 3 + k]) k = 2;
        return names[bone[corner * 3 + k]];
    }

    /** Draws it with its corners where {@code v} says ({@link #pose}). */
    public void draw(float[] v, PoseStack.Pose p, VertexConsumer vc, int light, int overlay, int color) {
        int cols = wide / texels;
        float in = .04f;
        for (int q = 0; q < quads.length / 4; q++) {
            float u0 = (q % cols * texels + in) / wide, v0 = (q / cols * texels + in) / high, u1 = u0 + (texels - 2 * in) / wide, v1 = v0 + (texels - 2 * in) / high;
            for (int k = 3; k >= 0; k--) {                          // (y is turned over below, so the corners go round the other way)
                int o = quads[q * 4 + k] * 6;
                vc.addVertex(p, v[o] / 16, (24 - v[o + 1]) / 16, v[o + 2] / 16).setColor(color).setUv(k == 1 || k == 2 ? u1 : u0, k >= 2 ? v1 : v0).setOverlay(overlay).setLight(light).setNormal(p, v[o + 3], -v[o + 4], v[o + 5]);
            }
        }
    }
}
