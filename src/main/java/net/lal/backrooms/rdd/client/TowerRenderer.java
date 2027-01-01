package net.lal.backrooms.rdd.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.rdd.RddInstall;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * An electromagnetic tower, running: three copper field rings that turn about its mast (faster the harder it's driven), warning
 * lamps at its crown that blink (amber, or red when it's overdriven or fighting a mismatched field), the emitter glowing with the
 * field's strength, and arcs crackling from the emitter across to the ring it holds.
 */
public class TowerRenderer implements BlockEntityRenderer<RddInstall.TowerEntity, TowerRenderer.State> {
    static final Identifier TEX = tex("rdd_tower");
    static final int FULL = 0xF000F0;

    public static class State extends BlockEntityRenderState {
        int power, field, stage;
        boolean overload, linked;
        float rx, ry, rz, time;
        long seed;
    }

    public TowerRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RddInstall.TowerEntity t, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(t, s, crumble);
        s.power = t.power;
        s.field = t.field;
        s.stage = t.stage;
        s.overload = t.overload;
        s.linked = t.linked();
        s.rx = t.rx + 0.5f;
        s.ry = t.ry + 0.5f;
        s.rz = t.rz + 0.5f;
        s.time = (t.getLevel() == null ? 0 : t.getLevel().getGameTime()) + pt;
        s.seed = t.getBlockPos().asLong();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    /** The texture's cells (4 x 4): 0 copper, 1 dark steel, 2 lamp amber, 3 lamp red, 4 emitter, 5 arc. */
    static float[] cell(int c) {
        float u = (c % 4) * 0.25f, v = (c / 4) * 0.25f;
        return new float[]{u, v, u + 0.25f, v + 0.25f};
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        float drive = Math.min(1.2f, s.power / 100f), field = s.field / 100f;
        int light = s.lightCoords;
        // the field rings, turning
        float spin = s.time * (2 + 18 * drive);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, vc) -> {
            Matrix4f m = p.pose();
            for (int k = 0; k < 3; k++) {
                float y = 1.35f + k * 0.72f, r = 0.62f - k * 0.04f;
                ring(vc, m, 0.5f, y, 0.5f, r, r + 0.14f, 0.1f, (k % 2 == 0 ? spin : -spin * 0.8f) + k * 40, light, cell(0));
                ring(vc, m, 0.5f, y + 0.12f, 0.5f, r + 0.02f, r + 0.1f, 0.04f, (k % 2 == 0 ? spin : -spin * 0.8f) + k * 40 + 22, light, cell(1));
            }
        });
        // what glows: the crown's lamps and the emitter
        boolean on = s.power > 0;
        out.submitCustomGeometry(pose, RenderTypes.eyes(TEX), (p, vc) -> {
            Matrix4f m = p.pose();
            float rate = 0.08f + 0.35f * drive;
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + Math.PI / 4;
                boolean blink = on && Mth.sin(s.time * rate + k * 1.7f) > (s.overload ? -0.3f : 0.2f);
                int alpha = !on ? 35 : blink ? 255 : 70;
                float lx = 0.5f + 0.42f * (float) Math.cos(a), lz = 0.5f + 0.42f * (float) Math.sin(a);
                cube(vc, m, lx, 3.62f, lz, 0.07f, cell(s.overload ? 3 : 2), alpha);
            }
            float glow = on ? 0.25f + 0.75f * field * (0.8f + 0.2f * Mth.sin(s.time * 0.6f)) : 0.08f;
            cube(vc, m, 0.5f, 3.86f, 0.5f, 0.13f + 0.05f * field, cell(4), (int) (255 * glow));
            if (on) for (int k = 0; k < 3; k++)                                       // the rings' inner glow, with the field
                ring(vc, m, 0.5f, 1.4f + k * 0.72f, 0.5f, 0.5f, 0.6f, 0.05f, spin, FULL, cell(4), (int) (200 * field));
        });
        // arcs to the ring: often when it's driven hard, now and then when it's barely on; wild when overdriven
        if (on && s.linked && s.stage >= 1) {
            long tick = (long) s.time;
            float chance = 0.25f + 0.6f * Math.min(1, drive) + (s.overload ? 0.3f : 0);
            java.util.Random r = new java.util.Random(s.seed * 31 + tick / 2);
            if (r.nextFloat() < chance) {
                Vec3 from = new Vec3(0.5, 3.86, 0.5), centre = new Vec3(s.rx, s.ry, s.rz);
                Vec3 dir = from.subtract(centre);
                Vec3 to = centre.add(dir.normalize().scale(4.4));
                int arcs = s.overload ? 3 : 1 + (drive > 0.66f ? 1 : 0);
                out.submitCustomGeometry(pose, RenderTypes.eyes(TEX), (p, vc) -> {
                    for (int a = 0; a < arcs; a++) arc(vc, p.pose(), from, to, r, s.overload ? 0.65f : 0.4f, 0.035f + 0.02f * field);
                });
            }
        }
    }

    // ---------------------------------------------------------------- geometry

    /** A flat ring lying level, at height y, from r0 to r1, thickness h, turned by rotDeg (in segments, so it shows turning). */
    static void ring(VertexConsumer vc, Matrix4f m, float cx, float y, float cz, float r0, float r1, float h, float rotDeg, int light, float[] u) {
        ring(vc, m, cx, y, cz, r0, r1, h, rotDeg, light, u, -1);
    }

    static void ring(VertexConsumer vc, Matrix4f m, float cx, float y, float cz, float r0, float r1, float h, float rotDeg, int light, float[] u, int alpha) {
        int n = 16;
        int col = alpha < 0 ? -1 : (Math.max(0, Math.min(255, alpha)) << 24 | 0xFFFFFF);
        float rot = (float) Math.toRadians(rotDeg);
        for (int k = 0; k < n; k++) {
            if (alpha < 0 && k % 4 == 3) continue;                                 // gaps between the winding blocks: it shows turning
            float a0 = rot + (float) (Math.PI * 2 * k / n), a1 = rot + (float) (Math.PI * 2 * (k + 1) / n);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float y0 = y - h / 2, y1 = y + h / 2;
            // top, bottom, outside, inside
            quad(vc, m, cx + r0 * c0, y1, cz + r0 * s0, cx + r0 * c1, y1, cz + r0 * s1, cx + r1 * c1, y1, cz + r1 * s1, cx + r1 * c0, y1, cz + r1 * s0, u, light, col, 0, 1, 0);
            quad(vc, m, cx + r1 * c0, y0, cz + r1 * s0, cx + r1 * c1, y0, cz + r1 * s1, cx + r0 * c1, y0, cz + r0 * s1, cx + r0 * c0, y0, cz + r0 * s0, u, light, col, 0, -1, 0);
            quad(vc, m, cx + r1 * c0, y0, cz + r1 * s0, cx + r1 * c0, y1, cz + r1 * s0, cx + r1 * c1, y1, cz + r1 * s1, cx + r1 * c1, y0, cz + r1 * s1, u, light, col, c0, 0, s0);
            quad(vc, m, cx + r0 * c1, y0, cz + r0 * s1, cx + r0 * c1, y1, cz + r0 * s1, cx + r0 * c0, y1, cz + r0 * s0, cx + r0 * c0, y0, cz + r0 * s0, u, light, col, -c0, 0, -s0);
        }
    }

    /** A small glowing cube. */
    static void cube(VertexConsumer vc, Matrix4f m, float x, float y, float z, float h, float[] u, int alpha) {
        if (alpha <= 4) return;
        int col = Math.min(255, alpha) << 24 | 0xFFFFFF;
        float a = x - h, b = x + h, c = y - h, d = y + h, e = z - h, f = z + h;
        quad(vc, m, a, d, e, a, d, f, b, d, f, b, d, e, u, FULL, col, 0, 1, 0);
        quad(vc, m, a, c, f, a, c, e, b, c, e, b, c, f, u, FULL, col, 0, -1, 0);
        quad(vc, m, a, c, e, a, d, e, b, d, e, b, c, e, u, FULL, col, 0, 0, -1);
        quad(vc, m, b, c, f, b, d, f, a, d, f, a, c, f, u, FULL, col, 0, 0, 1);
        quad(vc, m, a, c, f, a, d, f, a, d, e, a, c, e, u, FULL, col, -1, 0, 0);
        quad(vc, m, b, c, e, b, d, e, b, d, f, b, c, f, u, FULL, col, 1, 0, 0);
    }

    /** A jagged bolt from one point to another: segments jittered sideways, drawn as two crossed ribbons. */
    static void arc(VertexConsumer vc, Matrix4f m, Vec3 from, Vec3 to, java.util.Random r, float wild, float width) {
        int n = 10;
        Vec3 d = to.subtract(from);
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-4) side = new Vec3(1, 0, 0);
        side = side.normalize();
        Vec3 up = side.cross(d).normalize();
        Vec3 prev = from;
        float[] u = cell(5);
        for (int i = 1; i <= n; i++) {
            float t = i / (float) n;
            double env = Math.sin(t * Math.PI);
            Vec3 next = i == n ? to : from.add(d.scale(t)).add(side.scale((r.nextFloat() - 0.5) * wild * env * 2)).add(up.scale((r.nextFloat() - 0.5) * wild * env * 2));
            for (Vec3 w : new Vec3[]{side.scale(width), up.scale(width)}) {
                quad(vc, m, (float) (prev.x - w.x), (float) (prev.y - w.y), (float) (prev.z - w.z), (float) (prev.x + w.x), (float) (prev.y + w.y), (float) (prev.z + w.z),
                        (float) (next.x + w.x), (float) (next.y + w.y), (float) (next.z + w.z), (float) (next.x - w.x), (float) (next.y - w.y), (float) (next.z - w.z), u, FULL, 0xF0FFFFFF, 0, 1, 0);
                quad(vc, m, (float) (next.x - w.x), (float) (next.y - w.y), (float) (next.z - w.z), (float) (next.x + w.x), (float) (next.y + w.y), (float) (next.z + w.z),
                        (float) (prev.x + w.x), (float) (prev.y + w.y), (float) (prev.z + w.z), (float) (prev.x - w.x), (float) (prev.y - w.y), (float) (prev.z - w.z), u, FULL, 0xF0FFFFFF, 0, 1, 0);
            }
            prev = next;
        }
    }

    static void quad(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                     float dx, float dy, float dz, float[] u, int light, int col, float nx, float ny, float nz) {
        vertex(vc, m, ax, ay, az, col, u[0], u[3], light, nx, ny, nz);
        vertex(vc, m, bx, by, bz, col, u[0], u[1], light, nx, ny, nz);
        vertex(vc, m, cx, cy, cz, col, u[2], u[1], light, nx, ny, nz);
        vertex(vc, m, dx, dy, dz, col, u[2], u[3], light, nx, ny, nz);
    }

    static Identifier tex(String n) { return Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "textures/entity/" + n + ".png"); }

    static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, int col, float u, float v, int light, float nx, float ny, float nz) {
        org.joml.Vector3f p = m.transformPosition(x, y, z, new org.joml.Vector3f());
        org.joml.Vector3f n = m.transformDirection(nx, ny, nz, new org.joml.Vector3f());
        if (n.lengthSquared() > 0) n.normalize();
        vc.addVertex(p.x, p.y, p.z, col, u, v, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
    }
}
