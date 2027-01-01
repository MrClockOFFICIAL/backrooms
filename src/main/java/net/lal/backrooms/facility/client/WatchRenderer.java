package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.facility.WatchEntity;
import net.lal.backrooms.gate.client.GateMesh;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A camera: its bracket (on a wall or hanging), the yoke that turns, the body that tips, and the red light that blinks. Drawn facing south, its joint in the middle of the mesh. */
public final class WatchRenderer implements BlockEntityRenderer<WatchEntity, WatchRenderer.State> {
    public static final class State extends BlockEntityRenderState { GateMesh mesh; float yaw, pitch, wall; Vec3 joint; boolean ceiling, on; }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(WatchEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.mesh = GateMesh.of("facility_camera", true);
        double t = e.getLevel().getGameTime() + pt;
        float[] a = e.aim(t);
        s.yaw = (float) Math.toRadians(-a[0]);
        s.pitch = (float) Math.toRadians(a[1]);
        Direction f = e.getBlockState().getValue(BlockStateProperties.FACING);
        s.ceiling = f == Direction.DOWN;
        s.wall = s.ceiling ? 0 : (float) Math.toRadians(-f.toYRot());
        s.joint = e.joint().subtract(Vec3.atLowerCornerOf(e.getBlockPos()));
        s.on = t % 30 < 16;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.mesh == null) return;
        pose.pushPose();
        pose.translate((float) s.joint.x, (float) s.joint.y, (float) s.joint.z);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.mesh.texture), (p, vc) -> {
            for (GateMesh.Group g : s.mesh.groups) {
                Matrix4f m = new Matrix4f();
                switch (g.name()) {
                    case "still" -> { if (s.ceiling) continue; m.rotationY(s.wall); }
                    case "hang" -> { if (!s.ceiling) continue; }
                    case "yoke" -> m.rotationY(s.yaw);
                    default -> m.rotationY(s.yaw).rotateX(s.pitch);
                }
                put(vc, p, m.translate(-.5f, -.5f, -.5f), g, s.lightCoords, s.on);
            }
        });
        pose.popPose();
    }

    static void put(VertexConsumer vc, PoseStack.Pose p, Matrix4f m, GateMesh.Group g, int light, boolean on) {
        Vector3f a = new Vector3f(), n = new Vector3f();
        float[] at = g.at();
        for (int q = 0; q < g.lit().length; q++) {
            m.transformDirection(n.set(g.normal()[q * 3], g.normal()[q * 3 + 1], g.normal()[q * 3 + 2]));
            boolean lit = g.lit()[q] && on;
            for (int i = 0; i < 4; i++) {
                int k = (q * 4 + i) * 7;
                m.transformPosition(a.set(at[k], at[k + 1], at[k + 2]));
                vc.addVertex(p.pose(), a.x, a.y, a.z).setColor(-1).setUv(at[k + (lit ? 5 : 3)], at[k + (lit ? 6 : 4)]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(lit ? GateMesh.FULL : light).setNormal(p, n.x, n.y, n.z);
            }
        }
    }
}
