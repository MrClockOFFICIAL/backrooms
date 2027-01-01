package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.facility.DoorBlock;
import net.lal.backrooms.facility.ShutterEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** A shutter's curtain: slats running down out of the box, each with its curve, the bar along the bottom, the guides at the sides and the chain. */
public final class ShutterRenderer implements BlockEntityRenderer<ShutterEntity, ShutterRenderer.State> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/roller_shutter.png");
    /** Eight slats to a block, and how far each bulges. */
    private static final float SLAT = 1 / 8f, OUT = .055f;

    public static final class State extends BlockEntityRenderState { int w, h; float up, yaw; int[] front, back; }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 128; }

    @Override
    public void extractRenderState(ShutterEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.w = e.w();
        s.h = e.h();
        s.up = (float) (e.was + (e.motion().drawn() - e.was) * pt) * s.h;
        s.yaw = (float) Math.toRadians(-e.facing().toYRot());
        s.front = new int[s.w * (s.h + 1)];
        s.back = new int[s.w * (s.h + 1)];
        var r = DoorBlock.right(e.facing());
        for (int u = 0; u < s.w; u++) for (int v = 0; v <= s.h; v++) {
            BlockPos p = e.getBlockPos().relative(r, u).below(v);
            s.front[v * s.w + u] = LightCoordsUtil.getLightCoords(e.getLevel(), p.relative(e.facing()));
            s.back[v * s.w + u] = LightCoordsUtil.getLightCoords(e.getLevel(), p.relative(e.facing().getOpposite()));
        }
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        pose.pushPose();
        pose.translate(.5f, 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(-.5f, 0, -.5f);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, vc) -> {
            float bottom = -s.h + s.up;
            for (int side = 1; side >= -1; side -= 2) for (int u = 0; u < s.w; u++) {
                float x0 = u, x1 = u + 1;
                for (int i = 0; ; i++) {                                                                                  // (counted from the bottom bar, so that the slats travel with it)
                    float y0 = bottom + .16f + i * SLAT, y1 = y0 + SLAT;
                    if (y0 >= .1f) break;
                    y1 = Math.min(y1, .1f);
                    int l = light(s, u, (y0 + y1) / 2, side);
                    float m = y0 + SLAT * .45f, v0 = (i % 8) * 4 / 64f, z = .5f;
                    strip(p, vc, x0, x1, y0, Math.min(m, y1), z + side * .012f, z + side * OUT, v0 + 4 / 64f, v0 + 2 / 64f, side, -.45f, l);
                    if (m < y1) strip(p, vc, x0, x1, m, y1, z + side * OUT, z + side * .012f, v0 + 2 / 64f, v0, side, .45f, l);
                }
                strip(p, vc, x0, x1, bottom, bottom + .16f, .5f + side * .07f, .5f + side * .07f, 40 / 64f, 32 / 64f, side, 0, light(s, u, bottom + .1f, side));     // the bar
            }
            under(p, vc, s, bottom);
            for (int side = 1; side >= -1; side -= 2) for (int v = 1; v <= s.h; v++) for (int e = 0; e < 2; e++) {                                            // the guides
                float a = e == 0 ? 0 : s.w - .09f, z = .5f + side * .12f;
                int l = light(s, e == 0 ? 0 : s.w - 1, -v + .5f, side);
                quad(p, vc, a, -v, a + .09f, -v + 1, z, side, 0, 40 / 64f, 6 / 64f, 56 / 64f, l);
                float x = e == 0 ? .09f : s.w - .09f, n = e == 0 ? 1 : -1;
                v(p, vc, x, -v, .5f, 0, 56 / 64f, l, n, 0, 0); v(p, vc, x, -v, z, 6 / 64f, 56 / 64f, l, n, 0, 0); v(p, vc, x, -v + 1, z, 6 / 64f, 40 / 64f, l, n, 0, 0); v(p, vc, x, -v + 1, .5f, 0, 40 / 64f, l, n, 0, 0);
            }
            float len = Math.min(s.h - .6f, 1.9f), cx = s.w - .16f;                                                                                         // the chain, on the front: it runs as the shutter does
            for (float y = 0; y < len; y += .25f) for (int k = 0; k < 2; k++) {
                float run = (s.up * 1.7f * (k == 0 ? 1 : -1) % .25f + .25f) % .25f / .25f * 8 / 64f, b = Math.min(.25f, len - y);
                quad(p, vc, cx + k * .06f, -y - b, cx + k * .06f + .045f, -y, .66f, 1, 16 / 64f, 40 / 64f + run, 19 / 64f, 40 / 64f + run + b * .5f, light(s, s.w - 1, -y - .1f, 1));
                quad(p, vc, cx + k * .06f, -y - b, cx + k * .06f + .045f, -y, .66f, -1, 16 / 64f, 40 / 64f + run, 19 / 64f, 40 / 64f + run + b * .5f, light(s, s.w - 1, -y - .1f, 1));
            }
        });
        pose.popPose();
    }

    private static int light(State s, int u, float y, int side) { return (side > 0 ? s.front : s.back)[Math.clamp((int) Math.floor(1 - y), 0, s.h) * s.w + u]; }

    private static void v(PoseStack.Pose p, VertexConsumer c, float x, float y, float z, float u, float w, int light, float nx, float ny, float nz) {
        c.addVertex(p.pose(), x, y, z).setColor(-1).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }

    private static void strip(PoseStack.Pose p, VertexConsumer c, float x0, float x1, float y0, float y1, float z0, float z1, float v0, float v1, int side, float ny, int l) {
        float nz = side * (float) Math.sqrt(1 - ny * ny);
        if (side < 0) { float t = x0; x0 = x1; x1 = t; }
        v(p, c, x0, y0, z0, 0, v0, l, 0, ny, nz); v(p, c, x1, y0, z0, 1, v0, l, 0, ny, nz); v(p, c, x1, y1, z1, 1, v1, l, 0, ny, nz); v(p, c, x0, y1, z1, 0, v1, l, 0, ny, nz);
    }

    private static void quad(PoseStack.Pose p, VertexConsumer c, float x0, float y0, float x1, float y1, float z, int side, float u0, float v0, float u1, float v1, int l) {
        if (side < 0) { float t = x0; x0 = x1; x1 = t; }
        v(p, c, x0, y0, z, u0, v1, l, 0, 0, side); v(p, c, x1, y0, z, u1, v1, l, 0, 0, side); v(p, c, x1, y1, z, u1, v0, l, 0, 0, side); v(p, c, x0, y1, z, u0, v0, l, 0, 0, side);
    }

    private static void under(PoseStack.Pose p, VertexConsumer c, State s, float y) {
        for (int u = 0; u < s.w; u++) { int l = light(s, u, y + .05f, 1); v(p, c, u, y, .43f, 0, .6f, l, 0, -1, 0); v(p, c, u + 1, y, .43f, 1, .6f, l, 0, -1, 0); v(p, c, u + 1, y, .57f, 1, .62f, l, 0, -1, 0); v(p, c, u, y, .57f, 0, .62f, l, 0, -1, 0); }
    }
}
