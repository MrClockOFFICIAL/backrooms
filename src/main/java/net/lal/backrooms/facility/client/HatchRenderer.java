package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.facility.HatchEntity;
import net.lal.backrooms.gate.client.GateMesh;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A hatch: its rim, the lid on its hinge, and the wheel on both faces of it. */
public final class HatchRenderer implements BlockEntityRenderer<HatchEntity, HatchRenderer.State> {
    public static final class State extends BlockEntityRenderState { GateMesh mesh; float at, turn, yaw; boolean top; int over, under; }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }

    @Override
    public void extractRenderState(HatchEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.mesh = GateMesh.of("pressure_hatch", true);
        s.at = (float) (e.was + (e.motion().drawn() - e.was) * pt);
        s.turn = (float) (e.wasBolts + (e.motion().bolts - e.wasBolts) * pt);
        s.yaw = (float) Math.toRadians(180 - e.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot());
        s.top = e.getBlockState().getValue(BlockStateProperties.HALF) == Half.TOP;
        s.over = LightCoordsUtil.max(s.lightCoords, LightCoordsUtil.getLightCoords(e.getLevel(), e.getBlockPos().above()));
        s.under = LightCoordsUtil.max(s.lightCoords, LightCoordsUtil.getLightCoords(e.getLevel(), e.getBlockPos().below()));
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.mesh == null) return;
        pose.pushPose();
        pose.translate(.5f, s.top ? 11 / 16f : 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(-.5f, 0, -.5f);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.mesh.texture), (p, vc) -> {
            for (GateMesh.Group g : s.mesh.groups) {
                Matrix4f m = new Matrix4f();
                if (!g.name().equals("still")) m.translate(.5f, 4.2f / 16, 1.6f / 16).rotateX((float) Math.toRadians(-104 * s.at)).translate(-.5f, -4.2f / 16, -1.6f / 16);   // (its hinge, at the back)
                if (g.name().startsWith("wheel")) m.translate(.5f, 0, .5f).rotateY((float) Math.toRadians(540) * s.turn).translate(-.5f, 0, -.5f);
                put(vc, p, m, g, s);
            }
        });
        pose.popPose();
    }

    private static void put(VertexConsumer vc, PoseStack.Pose p, Matrix4f m, GateMesh.Group g, State s) {
        Vector3f a = new Vector3f(), n = new Vector3f();
        float[] at = g.at();
        for (int q = 0; q < g.lit().length; q++) {
            m.transformDirection(n.set(g.normal()[q * 3], g.normal()[q * 3 + 1], g.normal()[q * 3 + 2]));
            int l = g.lit()[q] ? GateMesh.FULL : n.y < -.4f ? s.under : s.over;
            for (int i = 0; i < 4; i++) {
                int k = (q * 4 + i) * 7;
                m.transformPosition(a.set(at[k], at[k + 1], at[k + 2]));
                vc.addVertex(p.pose(), a.x, a.y, a.z).setColor(-1).setUv(at[k + 3], at[k + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(p, n.x, n.y, n.z);
            }
        }
    }
}
