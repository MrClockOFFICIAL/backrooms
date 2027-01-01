package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.gate.client.GateMesh;
import net.lal.backrooms.facility.BoxBlock;
import net.lal.backrooms.facility.LockdownEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The big red button: its cover on a hinge, and the button lit while there's a lockdown. */
public final class LockdownRenderer implements BlockEntityRenderer<LockdownEntity, LockdownRenderer.State> {
    public static final class State extends BlockEntityRenderState { GateMesh mesh; float yaw, lid; boolean lit, in; }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(LockdownEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.mesh = GateMesh.of("box_lockdown", true);
        s.yaw = (float) Math.toRadians(-e.getBlockState().getValue(BoxBlock.FACING).toYRot());
        float l = e.lidWas + (e.lid - e.lidWas) * pt;
        s.lid = l * l * (3 - 2 * l) * 1.95f;
        s.lit = e.on() && e.getLevel().getGameTime() % 20 < 12;
        s.in = e.pressed > 0;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        pose.pushPose();
        pose.translate(.5f, 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(-.5f, 0, -.5f);
        draw(s, pose, out, false);
        pose.translate(0, 12.7f / 16, 2.4f / 16);
        pose.mulPose(new Matrix4f().rotationX(-s.lid));
        pose.translate(0, -12.7f / 16, -2.4f / 16);
        draw(s, pose, out, true);
        pose.popPose();
    }

    private static void draw(State s, PoseStack pose, SubmitNodeCollector out, boolean cover) {
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.mesh.texture), (p, vc) -> {
            Vector3f n = new Vector3f();
            for (GateMesh.Group g : s.mesh.groups) {
                if (g.name().equals("cover") != cover) continue;
                boolean button = g.name().equals("button");
                float z = button && s.in ? -.8f / 16 : 0;
                for (int i = 0, v = 0; i < g.lit().length; i++) {
                    p.pose().transformDirection(g.normal()[i * 3], g.normal()[i * 3 + 1], g.normal()[i * 3 + 2], n).normalize();
                    for (int c = 0; c < 4; c++, v += 7)
                        vc.addVertex(p.pose(), g.at()[v], g.at()[v + 1], g.at()[v + 2] + z).setColor(0xFFFFFFFF).setUv(g.at()[v + 3], g.at()[v + 4]).setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(button && s.lit ? GateMesh.FULL : s.lightCoords).setNormal(n.x, n.y, n.z);
                }
            }
        });
    }
}
