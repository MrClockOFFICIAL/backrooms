package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.facility.MonitorEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** What's on a monitor: the camera's picture, its number and the time; or snow. */
public final class MonitorRenderer implements BlockEntityRenderer<MonitorEntity, MonitorRenderer.State> {
    private static final Identifier SNOW = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/monitor_snow.png");
    /** Farther off than this a screen shows what it had. */
    private static final double SEEN = 28;

    public static final class State extends BlockEntityRenderState { boolean on; int w, h, n, of; float yaw; Identifier pic; String time; long clock; }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }

    @Override
    public void extractRenderState(MonitorEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        MonitorEntity.Wall a = e.wall();
        s.on = a.mind() == e;
        if (!s.on) return;
        var f = e.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        s.w = a.w();
        s.h = a.h();
        s.yaw = (float) Math.toRadians(-f.toYRot());
        s.clock = e.getLevel().getGameTime();
        s.n = e.shown(s.clock);
        s.of = e.cams().size();
        s.pic = null;
        var r = net.lal.backrooms.facility.DoorBlock.right(f);
        Vec3 c = Vec3.atCenterOf(e.getBlockPos()).add(r.getStepX() * (s.w - 1) / 2.0, -(s.h - 1) / 2.0, r.getStepZ() * (s.w - 1) / 2.0);
        double front = (cam.x - c.x) * f.getStepX() + (cam.z - c.z) * f.getStepZ(), away = cam.distanceTo(c);
        Vec3 look = Minecraft.getInstance().getCameraEntity() == null ? Vec3.ZERO : Minecraft.getInstance().getCameraEntity().getViewVector(pt);
        if (s.n >= 0 && front > -.1 && away < SEEN * Math.max(1, s.w / 2.0) && (away < 1.6 || look.dot(c.subtract(cam)) > away * .2)) {                  // (only for somebody who can see it)
            Feeds.Feed q = Feeds.want(e.cams().get(s.n), away);
            if (q.signal && q.tex != null && q.drawn) s.pic = q.id;
        }
        long t = (e.getLevel().getOverworldClockTime() + 6000) % 24000, day = e.getLevel().getOverworldClockTime() / 24000 + 1;
        s.time = String.format(java.util.Locale.ROOT, "DAY %03d  %02d:%02d:%02d", day, t / 1000, t % 1000 * 60 / 1000, t % 1000 * 3600 / 1000 % 60);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.on) return;
        pose.pushPose();
        pose.translate(.5f, 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(-.5f, 0, -.5f);
        float b = 1.15f / 16, x0 = b, x1 = s.w - b, y1 = 1 - b, y0 = 1 - s.h + b, z = 7 / 16f + (s.w * s.h > 1 ? .012f : .003f), fw = x1 - x0, fh = y1 - y0;
        float cut = s.pic == null ? 0 : Math.max(0, 1 - fw / fh * 3 / 4) / 2, low = s.pic == null ? 0 : Math.max(0, 1 - fh / fw * 4 / 3) / 2;                                    // the picture's four to three: what doesn't fit is cut off
        float u0 = cut, u1 = 1 - cut, v0 = low, v1 = 1 - low;
        boolean snow = s.pic == null && s.n >= 0;
        if (snow) { float j = (s.clock / 2 * 37 % 64) / 64f, k = (s.clock / 2 * 23 % 64) / 64f; u0 = j; u1 = j + fw * .8f; v0 = k; v1 = k + fh * .8f; }
        int col = s.n < 0 ? 0xFF08090A : snow ? 0xFF8A8A8A : 0xFFFFFFFF, light = s.n < 0 ? s.lightCoords : LightCoordsUtil.FULL_BRIGHT;
        float a0 = u0, a1 = u1, c0 = v0, c1 = v1;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(s.pic != null ? s.pic : SNOW), (p, vc) -> {
            v(p, vc, x0, y0, z, a0, c1, col, light); v(p, vc, x1, y0, z, a1, c1, col, light); v(p, vc, x1, y1, z, a1, c0, col, light); v(p, vc, x0, y1, z, a0, c0, col, light);
        });
        if (s.n >= 0) {
            Font f = Minecraft.getInstance().font;
            float k = Math.min(.0085f * Math.min(fw, fh * 1.33f), .02f);
            text(pose, out, f, String.format(java.util.Locale.ROOT, "CAM %02d", s.n + 1), x0 + .03f * fw, y1 - .03f * fh, z, k, 0);
            if (s.pic != null) text(pose, out, f, s.time, x0 + .03f * fw, y0 + .03f * fh + 8 * k * .8f, z, k * .8f, 0);
            else text(pose, out, f, "NO SIGNAL", x0 + fw / 2, y0 + fh / 2 + 4 * k, z, k * 1.2f, .5f);
            if (s.pic != null && s.clock % 30 < 18) text(pose, out, f, "● REC", x1 - .03f * fw, y1 - .03f * fh, z, k, 1);
        }
        pose.popPose();
    }

    private static void text(PoseStack pose, SubmitNodeCollector out, Font f, String t, float x, float y, float z, float k, float align) {
        pose.pushPose();
        pose.translate(x, y, z + .003f);
        pose.scale(k, -k, k);
        out.submitText(pose, -f.width(t) * align, 0, Component.literal(t).getVisualOrderText(), false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, 0xFFE6EAE4, 0, 0);
        pose.popPose();
    }

    private static void v(PoseStack.Pose p, VertexConsumer c, float x, float y, float z, float u, float w, int col, int light) {
        c.addVertex(p.pose(), x, y, z).setColor(col).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 1, 0);
    }
}
