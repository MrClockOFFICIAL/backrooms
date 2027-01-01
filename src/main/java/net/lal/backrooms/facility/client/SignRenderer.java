package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.facility.SignBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The words on a stencilled sign: as big as fit on its plate, one line under another. */
public final class SignRenderer implements BlockEntityRenderer<SignBlock.Entity, SignRenderer.State> {
    public static final class State extends BlockEntityRenderState { String[] lines; float yaw; int ink; }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(SignBlock.Entity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.lines = e.lines();
        s.yaw = (float) Math.toRadians(-e.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot());
        s.ink = ink(((SignBlock) e.getBlockState().getBlock()).style);
    }

    static int ink(SignBlock.Style s) { return switch (s) { case YELLOW -> 0xFF1C1A16; case RED -> 0xFFF0E8DC; case GREEN -> 0xFFEAF2E6; case STEEL -> 0xFF22262A; }; }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.lines.length == 0) return;
        Font f = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(.5f, 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(-.5f, 0, -.5f);
        float w = 13.4f / 16, h = 6.2f / 16, row = h / s.lines.length, top = 8.05f / 16 + h / 2, k = row / 8.6f;
        for (String t : s.lines) k = Math.min(k, w / Math.max(1, f.width(t)));
        for (int i = 0; i < s.lines.length; i++) {
            pose.pushPose();
            pose.translate(.5f, top - row * (i + .5f), .82f / 16 + .002f);
            pose.scale(k, -k, k);
            out.submitText(pose, -f.width(s.lines[i]) / 2f, -3.5f, Component.literal(s.lines[i]).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, s.lightCoords, s.ink, 0, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
