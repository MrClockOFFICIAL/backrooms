package net.lal.backrooms.longstair.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.lal.backrooms.longstair.StairBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** The number over a lift's doors, running while it does. */
public class LiftRenderer implements BlockEntityRenderer<StairBlocks.Shown, LiftRenderer.State> {
    public static class State extends BlockEntityRenderState { float turn; String text = ""; }

    private final Font font;

    public LiftRenderer(BlockEntityRendererProvider.Context ctx) { font = Minecraft.getInstance().font; }

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(StairBlocks.Shown t, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(t, s, crumble);
        s.turn = 180 - t.getBlockState().getValue(StairBlocks.Turned.FACING).toYRot();
        s.text = StairClient.display(t.getBlockPos(), pt);
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.text.isEmpty()) return;
        float k = Math.min(.021f, 1.5f / Math.max(1, font.width(s.text)));                   // (nineteen digits have to fit)
        ps.pushPose();
        ps.translate(.5, 8 / 16., .5);
        ps.rotateDegrees(Axis.YP, s.turn);
        ps.translate(0, 0, 14.1 / 16 - .5);
        ps.rotateDegrees(Axis.YP, 180);
        ps.scale(k, -k, k);
        out.submitText(ps, -font.width(s.text) / 2f, -4, Component.literal(s.text).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, 0xFFF4F4EC, 0, 0);
        ps.popPose();
    }
}
