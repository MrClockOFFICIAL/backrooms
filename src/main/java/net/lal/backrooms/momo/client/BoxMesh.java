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
 * A creature made of many small boxes (tools/make_box_creatures.py), each fixed to one bone: six faces a box, four corners a face, always in that order.
 * Sixteenths of a block, y up from the ground, the front at -z; {@link #draw} turns that into what an entity's renderer draws in.
 */
public final class BoxMesh {
    /** Corners in a box. */
    public static final int BOX = 24;

    public final String[] names;
    public final int[] parent;
    /** Each bone's joint, as it was made. */
    public final Vector3f[] at;
    final int corners;
    final float[] pos, nrm, extra;
    private final int[] bone;
    private final float[] uv;
    private final boolean[] film;

    private BoxMesh(DataInputStream in) throws IOException {
        int nb = in.readInt(), boxes = in.readInt(), nq = in.readInt();
        if (nq != boxes * 6) throw new IOException(boxes + " boxes with " + nq + " faces");
        names = new String[nb];
        parent = new int[nb];
        at = new Vector3f[nb];
        for (int i = 0; i < nb; i++) {
            names[i] = new String(in.readNBytes(in.readByte()), java.nio.charset.StandardCharsets.UTF_8);
            parent[i] = in.readByte();
            at[i] = new Vector3f(in.readFloat(), in.readFloat(), in.readFloat());
        }
        corners = nq * 4;
        pos = new float[corners * 3];
        nrm = new float[nq * 3];
        extra = new float[nq * 2];
        bone = new int[nq];
        film = new boolean[nq];
        uv = new float[nq * 4];
        for (int q = 0; q < nq; q++) {
            bone[q] = in.readUnsignedByte();
            film[q] = in.readByte() != 0;
            fill(in, extra, q, 2);
            fill(in, nrm, q, 3);
            fill(in, pos, q, 12);
            fill(in, uv, q, 4);
        }
    }

    private static void fill(DataInputStream in, float[] f, int i, int n) throws IOException {
        for (int k = 0; k < n; k++) f[i * n + k] = in.readFloat();
    }

    public static BoxMesh load(String name) {
        try (InputStream in = BoxMesh.class.getResourceAsStream("/assets/backrooms/meshes/" + name + ".bin")) {
            return new BoxMesh(new DataInputStream(new BufferedInputStream(in)));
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
        for (int q = 0; q < bone.length; q++) {
            Matrix4f t = m[bone[q]];
            t.transformDirection(n.set(nrm[q * 3], nrm[q * 3 + 1], nrm[q * 3 + 2])).normalize();
            for (int k = q * 4; k < q * 4 + 4; k++) {
                t.transformPosition(p.set(pos[k * 3], pos[k * 3 + 1], pos[k * 3 + 2]));
                int o = k * 6;
                out[o] = p.x; out[o + 1] = p.y; out[o + 2] = p.z;
                out[o + 3] = n.x; out[o + 4] = n.y; out[o + 5] = n.z;
            }
        }
        return out;
    }

    /** The bone that moves a corner. */
    public String mover(int corner) { return names[bone[corner / 4]]; }

    /** Draws it with its corners where {@code v} says ({@link #pose}): its own boxes, or only the half-clear slime ones over them. {@code lift}: how far out from where they are. */
    public void draw(float[] v, PoseStack.Pose p, VertexConsumer vc, int light, int overlay, int color, boolean slime, float lift) {
        for (int q = 0; q < film.length; q++) {
            if (film[q] != slime) continue;
            for (int k = 3; k >= 0; k--) {                          // (y is turned over below, so the corners go round the other way)
                int o = (q * 4 + k) * 6;
                float x = (v[o] + v[o + 3] * lift) / 16, y = (24 - v[o + 1] - v[o + 4] * lift) / 16, z = (v[o + 2] + v[o + 5] * lift) / 16;
                vc.addVertex(p, x, y, z).setColor(color).setUv(uv[q * 4 + (k == 1 || k == 2 ? 2 : 0)], uv[q * 4 + (k >= 2 ? 3 : 1)]).setOverlay(overlay).setLight(light).setNormal(p, v[o + 3], -v[o + 4], v[o + 5]);
            }
        }
    }
}
