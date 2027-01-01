package net.lal.backrooms.gate.client;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Machinery that moves, and the finished ring: groups of painted faces (tools/gatebake.py writes them), each turning or sliding its own way. */
public final class GateMesh {
    public static final int FULL = 0xF000F0, WHITE = 0xFFFFFFFF, CHARRED = 0xFF38302B;

    /** {@code speed} is degrees a tick; {@code amp} how far it slides, in blocks (rocking: degrees, over 16). */
    public record Group(String name, float px, float py, float pz, int axis, float speed, float amp, boolean[] lit, float[] normal, float[] at) {
        /** Where it is once the machine has run {@code turned} ticks' worth. */
        Matrix4f moved(Matrix4f m, double turned) {
            float a = (float) Math.toRadians(turned * speed % 360);
            Matrix4f o = new Matrix4f(m);
            if (name.startsWith("slide")) { float d = amp * (float) Math.sin(a); return o.translate(axis == 0 ? d : 0, axis == 1 ? d : 0, axis == 2 ? d : 0); }
            return turned(o, name.startsWith("rock") ? (float) (Math.toRadians(amp * 16) * Math.sin(a)) : a);
        }

        Matrix4f turned(Matrix4f o, float a) { return o.translate(px, py, pz).rotate(a, axis == 0 ? 1 : 0, axis == 1 ? 1 : 0, axis == 2 ? 1 : 0).translate(-px, -py, -pz); }

        /** {@code eye}: where it's seen from, in this group's own space, to leave out what faces away (or null). */
        void draw(VertexConsumer vc, Matrix4f m, int light, boolean on, int tint, Vector3f eye) {
            Vector3f n = new Vector3f();
            for (int q = 0, v = 0; q < lit.length; q++, v += 28) {
                float nx = normal[q * 3], ny = normal[q * 3 + 1], nz = normal[q * 3 + 2];
                if (eye != null && (eye.x - at[v]) * nx + (eye.y - at[v + 1]) * ny + (eye.z - at[v + 2]) * nz <= 0) continue;
                boolean g = on && lit[q];
                m.transformDirection(nx, ny, nz, n).normalize();
                for (int c = 0; c < 4; c++) {
                    int i = v + c * 7;
                    vc.addVertex(m, at[i], at[i + 1], at[i + 2]).setColor(tint).setUv(at[i + (g ? 5 : 3)], at[i + (g ? 6 : 4)]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(g ? FULL : light).setNormal(n.x, n.y, n.z);
                }
            }
        }
    }

    public final Identifier texture;
    public final List<Group> groups = new ArrayList<>();

    private static final Map<String, GateMesh> ALL = new HashMap<>();

    public static GateMesh of(String name, boolean entity) { return ALL.computeIfAbsent(name, k -> new GateMesh(k, entity)); }

    private GateMesh(String name, boolean entity) {
        texture = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/" + (entity ? "entity" : "block") + "/gate/" + name + ".png");
        try (InputStream f = GateMesh.class.getResourceAsStream("/assets/backrooms/meshes/gate/" + name + ".bin")) {
            if (f == null) throw new IOException("missing");
            DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(f));
            for (int k = in.readInt(); k > 0; k--) {
                String id = new String(in.readNBytes(in.readUnsignedShort()), StandardCharsets.UTF_8);
                float[] h = new float[6];
                for (int i = 0; i < 6; i++) h[i] = in.readFloat();
                int n = in.readInt();
                boolean[] lit = new boolean[n];
                float[] no = new float[n * 3], at = new float[n * 28];
                for (int q = 0; q < n; q++) {
                    for (int i = 0; i < 3; i++) no[q * 3 + i] = in.readFloat();
                    lit[q] = in.readBoolean();
                    for (int i = 0; i < 28; i++) at[q * 28 + i] = in.readFloat();
                }
                groups.add(new Group(id, h[0], h[1], h[2], (int) h[3], h[4], h[5], lit, no, at));
            }
        } catch (IOException e) {
            BackroomsMod.LOGGER.error("RDD mesh {} can't be read", name, e);
        }
    }

    static Vector3f eye(Matrix4f local, float x, float y, float z) { return new Matrix4f(local).invert().transformPosition(x, y, z, new Vector3f()); }
}
