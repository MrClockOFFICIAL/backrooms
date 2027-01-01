package net.lal.backrooms.facility.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.facility.CellEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** What a cell's control says on its screen: SEALED and how many are in it, or everything that's missing. */
public final class CellRenderer implements BlockEntityRenderer<CellEntity, CellRenderer.State> {
    public static final class State extends BlockEntityRenderState { List<String> lines = List.of(); boolean sealed; float yaw; }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(CellEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.yaw = (float) Math.toRadians(-e.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot());
        s.sealed = e.sealed();
        s.lines = new ArrayList<>();
        Language g = Language.getInstance();
        if (s.sealed) { s.lines.add(g.getOrDefault("cell.backrooms.sealed")); s.lines.add(String.format(Locale.ROOT, g.getOrDefault("cell.backrooms.inside"), e.held())); return; }
        s.lines.add(g.getOrDefault("cell.backrooms.not_sealed"));
        for (CellEntity.Need n : e.missing()) s.lines.add(g.getOrDefault("cell.backrooms.short_" + n.name().toLowerCase(Locale.ROOT)));
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        Font f = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(.5f, 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(0, 0, -.5f);
        float w = 11f / 16, h = 7f / 16, top = 12.4f / 16, k = h / Math.max(3.4f, s.lines.size() + 1) / 9.5f;
        for (String t : s.lines) k = Math.min(k, w / Math.max(1, f.width(t)));
        float y = top - .02f;
        for (int i = 0; i < s.lines.size(); i++) {
            float z = i == 0 ? Math.min(k * 1.6f, w / Math.max(1, f.width(s.lines.get(0)))) : k;
            pose.pushPose();
            pose.translate(i == 0 ? 0 : -w / 2, y, 2.45f / 16);
            pose.scale(z, -z, z);
            out.submitText(pose, i == 0 ? -f.width(s.lines.get(i)) / 2f : 0, 0, Component.literal(s.lines.get(i)).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, s.sealed ? 0xFF7CF08C : i == 0 ? 0xFFFF6A50 : 0xFFFFC247, 0, 0);
            pose.popPose();
            y -= z * 10;
        }
        pose.popPose();
    }
}
