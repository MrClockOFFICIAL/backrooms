package net.lal.backrooms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.dreamworld.DreamRide;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Draws the Dreamworld's train and its loose balloons as boxes in one texture (tools/make_dream_places.py lays it out), and the balloon's cloth block by block. */
public final class DreamRideRenderers {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/dream_ride.png");
    /** Where each material is in the texture, 8 by 2 squares of 16 pixels. */
    private static final int RED = 0, YELLOW = 1, BLUE = 2, WHITE = 3, WICKER = 4, ROPE = 5, FLAME = 6, METAL = 7, CREAM = 8, GREEN = 9, SEAT = 10, FLOOR = 11, WHEEL = 12, LAMP = 13, ROOF = 14, BRASS = 15;

    private DreamRideRenderers() {}

    public static void init() {
        Renderers.entity(DreamRide.TRAIN, Train::new);
        Renderers.entity(DreamRide.BALLOON, Balloon::new);
    }

    public static class State extends EntityRenderState {
        int kind, light;
        float time;
        boolean burning;
    }

    /** Boxes, in blocks, written out as they come. */
    private record Pen(PoseStack.Pose pose, VertexConsumer vc, int light) {
        void face(int tex, float shade, float[][] p, float u, float v) {
            float u0 = (tex % 8) / 8f, v0 = (tex / 8) / 2f, e = 0.0005f;
            int g = (int) (255 * shade), col = 0xFF000000 | g << 16 | g << 8 | g, l = tex == LAMP || tex == FLAME ? 0xF000F0 : light;
            float[][] uv = {{0, v}, {u, v}, {u, 0}, {0, 0}};
            for (int k = 0; k < 4; k++)
                vc.addVertex(pose, p[k][0], p[k][1], p[k][2]).setColor(col).setUv(u0 + e + uv[k][0] * (1 / 8f - 2 * e), v0 + e + uv[k][1] * (1 / 2f - 2 * e)).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(pose, 0, 1, 0);
        }

        /** Long faces are cut into whole blocks so the texture never stretches. */
        void box(int tex, double ax, double ay, double az, double bx, double by, double bz) {
            for (double x = ax; x < bx - 1e-4; x += 1) for (double z = az; z < bz - 1e-4; z += 1) {
                float x0 = (float) x, x1 = (float) Math.min(bx, x + 1), z0 = (float) z, z1 = (float) Math.min(bz, z + 1), u = x1 - x0, v = z1 - z0, y0 = (float) ay, y1 = (float) by;
                face(tex, 1, new float[][]{{x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}, {x0, y1, z0}}, u, v);
                face(tex, 0.6f, new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}}, u, v);
            }
            for (double y = ay; y < by - 1e-4; y += 1) {
                float y0 = (float) y, y1 = (float) Math.min(by, y + 1), v = y1 - y0;
                for (double x = ax; x < bx - 1e-4; x += 1) {
                    float x0 = (float) x, x1 = (float) Math.min(bx, x + 1), u = x1 - x0, z0 = (float) az, z1 = (float) bz;
                    face(tex, 0.82f, new float[][]{{x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}}, u, v);
                    face(tex, 0.82f, new float[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}}, u, v);
                }
                for (double z = az; z < bz - 1e-4; z += 1) {
                    float z0 = (float) z, z1 = (float) Math.min(bz, z + 1), u = z1 - z0, x0 = (float) ax, x1 = (float) bx;
                    face(tex, 0.7f, new float[][]{{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}}, u, v);
                    face(tex, 0.7f, new float[][]{{x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}}, u, v);
                }
            }
        }
    }

    private abstract static class Base<T extends DreamRide> extends EntityRenderer<T, State> {
        Base(EntityRendererProvider.Context ctx) { super(ctx); }

        @Override
        public State createRenderState() { return new State(); }

        @Override
        public void extractRenderState(T e, State s, float pt) {
            super.extractRenderState(e, s, pt);
            s.kind = Math.floorMod(e.i() * 5 + e.j() * 3 + e.k(), 4);
            s.time = e.tickCount + pt;
            s.burning = e.rising() >= 0;
            s.light = s.lightCoords;
        }

        @Override
        public boolean shouldRender(T e, Frustum f, double x, double y, double z, float pt) { return true; }      // (far bigger than the box you can click)
    }

    static class Balloon extends Base<DreamRide.Balloon> {
        Balloon(EntityRendererProvider.Context ctx) { super(ctx); }

        @Override
        public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
            ps.pushPose();
            ps.mulPose(new org.joml.Matrix4f().rotationZ((float) Math.sin(s.time * 0.03) * 0.025f).rotateX((float) Math.sin(s.time * 0.023) * 0.025f));
            out.submitCustomGeometry(ps, RenderTypes.entityCutout(TEX), (p, vc) -> {
                Pen q = new Pen(p, vc, s.light);
                q.box(WICKER, -1.3, 0, -1.3, 1.3, 0.2, 1.3);
                q.box(WICKER, -1.3, 0.2, -1.3, 1.3, 1.2, -1.1);
                q.box(WICKER, -1.3, 0.2, 1.1, 1.3, 1.2, 1.3);
                q.box(WICKER, -1.3, 0.2, -1.1, -1.1, 1.2, 1.1);
                q.box(WICKER, 1.1, 0.2, -1.1, 1.3, 1.2, 1.1);
                for (int a : new int[]{-1, 1}) for (int b : new int[]{-1, 1}) q.box(ROPE, a * 1.2 - 0.06, 1.2, b * 1.2 - 0.06, a * 1.2 + 0.06, DreamRide.mouth(), b * 1.2 + 0.06);
                q.box(METAL, -0.35, 3.4, -0.35, 0.35, 3.7, 0.35);
                double f = s.burning ? 1.1 + 0.25 * Math.sin(s.time * 0.9) : 0.35 + 0.06 * Math.sin(s.time * 0.5);
                q.box(FLAME, -0.18, 3.7, -0.18, 0.18, 3.7 + f, 0.18);
                double m = DreamRide.mouth();
                for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = 0; y < DreamRide.layers(); y++) {
                    int c = DreamRide.cloth(s.kind, x, y, z);
                    if (c >= 0) q.box(c, x - 0.5, m + y, z - 0.5, x + 0.5, m + y + 1, z + 0.5);
                }
            });
            ps.popPose();
        }
    }

    static class Train extends Base<DreamRide.Train> {
        Train(EntityRendererProvider.Context ctx) { super(ctx); }

        private static void wheels(Pen q, double z) {
            for (int a : new int[]{-1, 1}) q.box(WHEEL, a * 1.05 - 0.12, 0.17, z - 0.35, a * 1.05 + 0.12, 0.87, z + 0.35);
        }

        @Override
        public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
            out.submitCustomGeometry(ps, RenderTypes.entityCutout(TEX), (p, vc) -> {
                Pen q = new Pen(p, vc, s.light);
                // two cabs exactly alike, one at either end (it never turns round), and an open carriage between them
                for (int e : new int[]{-1, 1}) {
                    double a = Math.min(e * 3.2, e * 6.9), b = Math.max(e * 3.2, e * 6.9);
                    q.box(METAL, -1.2, 0.55, a, 1.2, 0.8, b);
                    double na = Math.min(e * 5.2, e * 6.8), nb = Math.max(e * 5.2, e * 6.8), ca = Math.min(e * 3.4, e * 5.2), cb = Math.max(e * 3.4, e * 5.2);
                    q.box(BLUE, -1, 0.8, na, 1, 1.9, nb);
                    q.box(WHITE, -1.02, 1.3, na - 0.02, 1.02, 1.5, nb + 0.02);
                    q.box(BRASS, -0.2, 1.9, e * 6.1 - 0.2, 0.2, 2.5, e * 6.1 + 0.2);
                    q.box(BRASS, -0.3, 2.5, e * 6.1 - 0.3, 0.3, 2.65, e * 6.1 + 0.3);
                    q.box(LAMP, -0.25, 1.5, Math.min(e * 6.8, e * 6.95), 0.25, 1.95, Math.max(e * 6.8, e * 6.95));
                    q.box(BLUE, -1.2, 0.8, ca, 1.2, 1.7, cb);
                    for (int x : new int[]{-1, 1}) for (double z : new double[]{ca + 0.1, cb - 0.1}) q.box(CREAM, x * 1.1 - 0.1, 1.7, z - 0.1, x * 1.1 + 0.1, 2.9, z + 0.1);
                    q.box(ROOF, -1.4, 2.9, ca - 0.15, 1.4, 3.1, cb + 0.15);
                    q.box(METAL, -0.15, 0.55, Math.min(e * 2.9, e * 3.3), 0.15, 0.7, Math.max(e * 2.9, e * 3.3));
                    wheels(q, e * 4.1);
                    wheels(q, e * 6);
                    wheels(q, e * 1.9);
                }
                q.box(FLOOR, -1.3, 0.6, -2.9, 1.3, 0.8, 2.9);
                for (int x : new int[]{-1, 1}) q.box(RED, Math.min(x * 1.3, x * 1.2), 0.8, -2.9, Math.max(x * 1.3, x * 1.2), 1.35, 2.9);
                for (int z = -1; z <= 1; z++) {
                    q.box(SEAT, -1.1, 0.8, z * 2 - 0.5, 1.1, 1.2, z * 2 + 0.2);
                    q.box(SEAT, -1.1, 1.2, z * 2 - 0.65, 1.1, 1.9, z * 2 - 0.5);
                }
                for (int x : new int[]{-1, 1}) for (double z : new double[]{-2.8, 0.9, 2.8}) q.box(CREAM, x * 1.2 - 0.07, 1.35, z - 0.07, x * 1.2 + 0.07, 3.1, z + 0.07);
                q.box(ROOF, -1.5, 3.1, -3.1, 1.5, 3.25, 3.1);
                q.box(WHITE, -1.1, 3.25, -2.9, 1.1, 3.4, 2.9);
                for (int k = -3; k < 3; k++) for (int x : new int[]{-1, 1}) q.box((k & 1) == 0 ? YELLOW : WHITE, x * 1.5 - 0.03, 2.85, k + 0.03, x * 1.5 + 0.03, 3.1, k + 0.97);
            });
        }
    }
}
