package net.lal.backrooms.rdd.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.rdd.Cameras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** A security camera's head, on its bracket, turned to wherever it's looking (sweeping, staring, or following someone), and its red lamp. */
public class CameraRenderer implements BlockEntityRenderer<Cameras.CameraEntity, CameraRenderer.State> {
    static final Identifier TEX = RddRingRenderer.tex("security_camera");

    public static class State extends BlockEntityRenderState {
        float yaw, pitch, time;
        float ex, ey, ez;
    }

    public CameraRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(Cameras.CameraEntity c, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(c, s, crumble);
        var L = Minecraft.getInstance().level;
        long time = L == null ? 0 : L.getGameTime();
        float[] a = L == null ? new float[]{c.facing().toYRot(), 18} : CameraFeed.aim(c, L, time);
        s.yaw = a[0];
        s.pitch = a[1];
        s.time = time + pt;
        Vec3 e = c.eye().subtract(Vec3.atLowerCornerOf(c.getBlockPos()));
        s.ex = (float) e.x;
        s.ey = (float) e.y;
        s.ez = (float) e.z;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        pose.pushPose();
        pose.translate(s.ex, s.ey, s.ez);
        pose.mulPose(new Matrix4f().rotationY((float) Math.toRadians(-s.yaw)));
        pose.mulPose(new Matrix4f().rotationX((float) Math.toRadians(s.pitch)));
        int light = s.lightCoords;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(TEX), (p, vc) -> {
            Matrix4f m = p.pose();
            // the body, its hood, the lens (looking along +z)
            box(vc, m, -0.15f, -0.12f, -0.28f, 0.15f, 0.12f, 0.2f, TowerRenderer.cell(0), light);
            box(vc, m, -0.18f, 0.12f, -0.3f, 0.18f, 0.15f, 0.26f, TowerRenderer.cell(0), light);
            box(vc, m, -0.09f, -0.07f, 0.2f, 0.09f, 0.07f, 0.23f, TowerRenderer.cell(2), light);
            box(vc, m, -0.04f, -0.04f, -0.36f, 0.04f, 0.04f, -0.28f, TowerRenderer.cell(1), light);
        });
        if (((long) s.time) % 40 < 24)
            out.submitCustomGeometry(pose, RenderTypes.eyes(TEX), (p, vc) -> TowerRenderer.cube(vc, p.pose(), -0.11f, 0.08f, 0.205f, 0.018f, TowerRenderer.cell(3), 255));
        pose.popPose();
    }

    static void box(VertexConsumer vc, Matrix4f m, float a, float c, float e, float b, float d, float f, float[] u, int light) {
        TowerRenderer.quad(vc, m, a, d, e, a, d, f, b, d, f, b, d, e, u, light, -1, 0, 1, 0);
        TowerRenderer.quad(vc, m, a, c, f, a, c, e, b, c, e, b, c, f, u, light, -1, 0, -1, 0);
        TowerRenderer.quad(vc, m, a, c, e, a, d, e, b, d, e, b, c, e, u, light, -1, 0, 0, -1);
        TowerRenderer.quad(vc, m, b, c, f, b, d, f, a, d, f, a, c, f, u, light, -1, 0, 0, 1);
        TowerRenderer.quad(vc, m, a, c, f, a, d, f, a, d, e, a, c, e, u, light, -1, -1, 0, 0);
        TowerRenderer.quad(vc, m, b, c, e, b, d, e, b, d, f, b, c, f, u, light, -1, 1, 0, 0);
    }
}
