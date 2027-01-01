package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.facility.LampBlock;
import net.lal.backrooms.facility.LampEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** A beacon's inside: the lamp and its reflector going round, the coloured glass, and two beams while it's lit. */
public final class BeaconRenderer implements BlockEntityRenderer<LampEntity, BeaconRenderer.State> {
    private static final Identifier LIGHT = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/beacon_light.png");
    private static final int FULL = LightCoordsUtil.FULL_BRIGHT;

    public static final class State extends BlockEntityRenderState { boolean beacon, lit, red; float turn; org.joml.Quaternionf way; }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(LampEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.beacon = e.kind().beacon();
        s.red = e.kind() == LampBlock.Kind.RED_BEACON;
        s.lit = e.lit();
        s.way = e.getBlockState().getValue(LampBlock.FACING).getRotation();
        s.turn = s.lit ? (e.getLevel().getGameTime() % 24000 + pt + (e.getBlockPos().hashCode() & 31)) * .21f : .6f;       // two turns in three seconds
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.beacon) return;
        int glass = s.red ? 0xE02A1E : 0xFFA21E, hot = s.red ? 0xFF6A50 : 0xFFD27A;
        pose.pushPose();
        pose.translate(.5f, .5f, .5f);
        pose.mulPose(new Matrix4f().rotation(s.way));
        pose.translate(0, -.5f, 0);
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(LIGHT), (p, vc) -> box(p, vc, 3.1f / 16, 2.4f / 16, 8.4f / 16, (s.lit ? 0xB0000000 : 0x90000000) | glass, s.lit ? FULL : s.lightCoords));
        pose.mulPose(new Matrix4f().rotationY(s.turn));
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(LIGHT), (p, vc) -> {
            plate(p, vc, 1.9f / 16, 3 / 16f, 7.4f / 16, 0xFFC8C8C4, s.lit ? FULL : s.lightCoords);
            box(p, vc, .8f / 16, 3.4f / 16, 6.8f / 16, 0xFF000000 | (s.lit ? 0xFFF4DC : 0x9A958A), s.lit ? FULL : s.lightCoords);
        });
        if (s.lit) out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(LIGHT), (p, vc) -> { beam(p, vc, 1, hot); beam(p, vc, -1, hot); });
        pose.popPose();
    }

    private static void v(PoseStack.Pose p, VertexConsumer c, float x, float y, float z, float u, float w, int argb, int light, float nx, float ny, float nz) {
        c.addVertex(p.pose(), x, y, z).setColor(argb).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }

    /** (The picture's right-hand column of texels is plain white.) */
    private static void box(PoseStack.Pose p, VertexConsumer c, float r, float y0, float y1, int col, int light) {
        float a = 31.4f / 32, b = 31.6f / 32;
        float[][] n = {{0, 0, 1}, {1, 0, 0}, {0, 0, -1}, {-1, 0, 0}};
        for (float[] q : n) {
            float tx = q[2], tz = -q[0];
            v(p, c, q[0] * r - tx * r, y0, q[2] * r - tz * r, a, b, col, light, q[0], 0, q[2]);
            v(p, c, q[0] * r + tx * r, y0, q[2] * r + tz * r, b, b, col, light, q[0], 0, q[2]);
            v(p, c, q[0] * r + tx * r, y1, q[2] * r + tz * r, b, a, col, light, q[0], 0, q[2]);
            v(p, c, q[0] * r - tx * r, y1, q[2] * r - tz * r, a, a, col, light, q[0], 0, q[2]);
        }
        v(p, c, -r, y1, r, a, a, col, light, 0, 1, 0); v(p, c, r, y1, r, b, a, col, light, 0, 1, 0); v(p, c, r, y1, -r, b, b, col, light, 0, 1, 0); v(p, c, -r, y1, -r, a, b, col, light, 0, 1, 0);
    }

    /** The reflector: a plate behind the lamp, seen from both sides. */
    private static void plate(PoseStack.Pose p, VertexConsumer c, float r, float y0, float y1, int col, int light) {
        float a = 31.4f / 32, b = 31.6f / 32;
        for (int s = -1; s <= 1; s += 2) { v(p, c, 0, y0, -r * s, a, b, col, light, s, 0, 0); v(p, c, 0, y0, r * s, b, b, col, light, s, 0, 0); v(p, c, 0, y1, r * s, b, a, col, light, s, 0, 0); v(p, c, 0, y1, -r * s, a, a, col, light, s, 0, 0); }
    }

    private static void beam(PoseStack.Pose p, VertexConsumer c, int side, int col) {
        float x0 = .12f * side, x1 = 3.2f * side, y = 5.1f / 16, a = .1f, b = .85f, u = 30 / 32f;
        int q = 0x70000000 | col;
        for (int f = -1; f <= 1; f += 2) {
            v(p, c, x0, y, -a * f, 0, 0, q, FULL, 0, 1, 0); v(p, c, x1, y, -b * f, u, 0, q, FULL, 0, 1, 0); v(p, c, x1, y, b * f, u, 1, q, FULL, 0, 1, 0); v(p, c, x0, y, a * f, 0, 1, q, FULL, 0, 1, 0);
            v(p, c, x0, y - a * f, 0, 0, 0, q, FULL, 0, 1, 0); v(p, c, x1, y - b * f, 0, u, 0, q, FULL, 0, 1, 0); v(p, c, x1, y + b * f, 0, u, 1, q, FULL, 0, 1, 0); v(p, c, x0, y + a * f, 0, 0, 1, q, FULL, 0, 1, 0);
        }
    }
}
