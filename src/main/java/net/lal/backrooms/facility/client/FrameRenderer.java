package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.facility.DoorKind;
import net.lal.backrooms.facility.FrameBlock;
import net.lal.backrooms.facility.FrameEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * The panels in a big frame, whatever size that is: each leaf a plate two hands thick with a heavy border, bars across it and up it, hazard paint where it
 * meets the other, and the locks across the join. Everything's cut off at the edge of the opening, so the leaves go into the wall. 32 dots to a block.
 */
public final class FrameRenderer implements BlockEntityRenderer<FrameEntity, FrameRenderer.State> {
    /** Bits of the sheet: across, down (in blocks), and how much of it there is before it comes round again. */
    private static final float[] PLATE = {0, 0, 2, 2}, TRIM = {0, 2, 2, .5f}, HAZARD = {0, 2.5f, 2, .5f}, RIB = {2, 0, .5f, 2}, EDGE = {2.5f, 0, .625f, 2}, LOCK = {2, 2, 1, .5f}, DOOR = {2, 2.5f, 1, 1.5f};
    private static final float Z0 = (float) FrameBlock.Z0, Z1 = (float) FrameBlock.Z1, OUT = .07f;

    public static final class State extends BlockEntityRenderState { int w, h, door; float at, bolts, small, yaw; double[][] leaves; FrameEntity.Way way; DoorKind.Style style; int[] front, back; }

    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 160; }

    @Override
    public void extractRenderState(FrameEntity e, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(e, s, crumble);
        s.w = e.w();
        s.h = e.h();
        s.at = (float) (e.was + (e.motion().drawn() - e.was) * pt);
        s.bolts = (float) (e.wasBolts + (e.motion().bolts - e.wasBolts) * pt);
        s.small = (float) (e.smallWas + (e.small.drawn() - e.smallWas) * pt);
        s.leaves = e.at(s.at);
        s.way = e.way();
        s.style = e.style();
        s.door = e.door();
        s.yaw = (float) Math.toRadians(-e.facing().toYRot());
        s.front = new int[s.w * s.h];
        s.back = new int[s.w * s.h];
        for (int v = 0; v < s.h; v++) for (int u = 0; u < s.w; u++) {
            BlockPos p = FrameBlock.cell(e.getBlockPos(), e.facing(), u, v);
            s.front[v * s.w + u] = LightCoordsUtil.getLightCoords(e.getLevel(), p.relative(e.facing()));
            s.back[v * s.w + u] = LightCoordsUtil.getLightCoords(e.getLevel(), p.relative(e.facing().getOpposite()));
        }
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.at >= 1) return;
        pose.pushPose();
        pose.translate(.5f, 0, .5f);
        pose.mulPose(new Matrix4f().rotationY(s.yaw));
        pose.translate(-.5f, 0, -.5f);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/frame_" + s.style.name().toLowerCase(java.util.Locale.ROOT) + ".png")), (p, vc) -> new Drawing(s, p, vc).all());
        pose.popPose();
    }

    /** One going over of it. */
    private record Drawing(State s, PoseStack.Pose p, VertexConsumer c) {
        void all() {
            for (int i = 0; i < s.leaves.length; i++) leaf(s.leaves[i], i);
            if (s.way == FrameEntity.Way.SIDEWAYS || s.way == FrameEntity.Way.SPLIT) locks();
        }

        void leaf(double[] q, int i) {
            float x = (float) q[0], y = (float) q[1], w = (float) (q[2] - q[0]), h = (float) (q[3] - q[1]);
            boolean hole = s.door >= 0;
            float b = .5f;
            for (int side = 1; side >= -1; side -= 2) {
                if (hole) {
                    flat(x, y, 0, 0, s.door, h, 0, side, PLATE); flat(x, y, s.door + 1, 0, w, h, 0, side, PLATE); flat(x, y, s.door, 2, s.door + 1, h, 0, side, PLATE);
                } else flat(x, y, 0, 0, w, h, 0, side, PLATE);
                boolean seamR = s.way == FrameEntity.Way.SIDEWAYS && i == 0, seamL = s.way == FrameEntity.Way.SIDEWAYS && i == 1, seamT = s.way == FrameEntity.Way.SPLIT && i == 0, seamB = s.way == FrameEntity.Way.SPLIT && i == 1;
                bar(x, y, 0, h - b, w, h, side, seamT ? HAZARD : TRIM);
                if (hole) { bar(x, y, 0, 0, s.door - .25f, b, side, HAZARD); bar(x, y, s.door + 1.25f, 0, w, b, side, HAZARD); }
                else bar(x, y, 0, 0, w, b, side, seamB || s.way == FrameEntity.Way.LIFT || s.way == FrameEntity.Way.SIDEWAYS ? HAZARD : TRIM);
                bar(x, y, 0, b, b, h - b, side, RIB);
                bar(x, y, w - b, b, w, h - b, side, RIB);
                if (seamR || seamL) { float a = seamR ? w - .75f : b, z = seamR ? w - b : .75f; bar(x, y, a, b, z, h - b, side, RIB); }
                for (float u = 3; u < w - 2; u += 3) if (!hole || u > s.door + 1.5f || u + .5f < s.door - .5f) bar(x, y, u, b, u + .5f, h - b, side, RIB);              // up it
                for (float v = 3; v < h - 1.5f; v += 3) bar(x, y, b, v, w - b, v + .5f, side, TRIM, .02f);                                                               // across
                if (hole) {                                                                                                                                             // round the small door
                    bar(x, y, s.door - .25f, 0, s.door, 2.25f, side, RIB, .03f); bar(x, y, s.door + 1, 0, s.door + 1.25f, 2.25f, side, RIB, .03f); bar(x, y, s.door, 2, s.door + 1, 2.25f, side, TRIM, .03f);
                }
            }
            thick(x, y, 0, h, true, -1); thick(x + w, y, 0, h, true, 1);
            thick(y, x, 0, w, false, -1); thick(y + h, x, 0, w, false, 1);
            if (!hole) return;
            float d = s.door, a = s.small;
            for (float e = 0; e < 1; e++) { inside(x + d, y, 2, 1); inside(x + d + 1, y, 2, -1); }
            if (a < 1) {
                float z = .34f, x0 = x + d + a;                                                                                                                         // it goes into the leaf: cut at the hole's side
                for (int side = 1; side >= -1; side -= 2) quad(x0, y, x + d + 1, y + 2, .5f + side * (.5f - z), side, DOOR[0], DOOR[1], DOOR[0] + 1 - a, DOOR[1] + 1.5f, light(d, .5f, side));
                int l = light(d, .5f, 1);
                v(x0, y, z, 2.5f, 0, l, -1, 0, 0); v(x0, y, 1 - z, 2.8f, 0, l, -1, 0, 0); v(x0, y + 2, 1 - z, 2.8f, 2, l, -1, 0, 0); v(x0, y + 2, z, 2.5f, 2, l, -1, 0, 0);
            }
            int l = light(d, 2, 1);
            v(x + d, y + 2, Z0, 2.5f, 0, l, 0, -1, 0); v(x + d + 1, y + 2, Z0, 2.5f, 1, l, 0, -1, 0); v(x + d + 1, y + 2, Z1, 3.1f, 1, l, 0, -1, 0); v(x + d, y + 2, Z1, 3.1f, 0, l, 0, -1, 0);
        }

        /** The bars across the join, that draw back into the leaves first. */
        void locks() {
            boolean across = s.way == FrameEntity.Way.SIDEWAYS;
            int n = Math.max(2, (across ? s.h : s.w) / 3);
            float mid = across ? s.w / 2f : s.h / 2f, go = (float) (s.at * mid), len = .75f * (1 - s.bolts) + .12f;
            for (int i = 0; i < n; i++) {
                float t = ((i + .5f) * (across ? s.h : s.w)) / n;
                for (int e = -1; e <= 1; e += 2) for (int side = 1; side >= -1; side -= 2) {
                    float m = mid + e * go, a = e < 0 ? m - .95f : m + .35f, b = a + .6f;                                                                                // the housing
                    if (across) box(a, t - .3f, b, t + .3f, side, .09f + OUT, LOCK); else box(t - .3f, a, t + .3f, b, side, .09f + OUT, LOCK);
                    if (s.at > 0 || e > 0) continue;
                    if (across) box(m - .4f, t - .12f, m - .4f + len, t + .12f, side, .06f + OUT, TRIM); else box(t - .12f, m - .4f, t + .12f, m - .4f + len, side, .06f + OUT, RIB);
                }
            }
        }

        private void bar(float ox, float oy, float x0, float y0, float x1, float y1, int side, float[] r) { bar(ox, oy, x0, y0, x1, y1, side, r, 0); }

        private void bar(float ox, float oy, float x0, float y0, float x1, float y1, int side, float[] r, float more) {
            flat(ox, oy, x0, y0, x1, y1, OUT + more, side, r);
            sides(ox + x0, oy + y0, ox + x1, oy + y1, OUT + more, side);
        }

        private void box(float x0, float y0, float x1, float y1, int side, float out, float[] r) {
            float a = Math.max(0, x0), b = Math.min(s.w, x1), d = Math.max(0, y0), e = Math.min(s.h, y1);
            if (b - a < .01f || e - d < .01f) return;
            float k = r == LOCK ? 1 / .6f : 1, m = r == LOCK ? .5f / .6f : 1;
            quad(a, d, b, e, side > 0 ? Z1 + out : Z0 - out, side, r[0] + Math.min(r[2], (a - x0) * k), r[1], r[0] + Math.min(r[2], (b - x0) * k), r[1] + Math.min(r[3], (e - d) * m), light((a + b) / 2, (d + e) / 2, side));
            sides(x0, y0, x1, y1, out, side);
        }

        /** A bar's four narrow sides. */
        private void sides(float x0, float y0, float x1, float y1, float out, int side) {
            float a = Math.max(0, x0), b = Math.min(s.w, x1), d = Math.max(0, y0), e = Math.min(s.h, y1), z = side > 0 ? Z1 : Z0, o = z + side * out;
            if (b - a < .01f || e - d < .01f) return;
            float u0 = 2.52f, u1 = 2.52f + out;
            for (float t = a; t < b; t++) {
                float t1 = Math.min(b, t + 1);
                int lo = light(t + .1f, d, side), hi = light(t + .1f, e - .01f, side);
                v(t, d, z, u0, 0, lo, 0, -1, 0); v(t1, d, z, u0, 1, lo, 0, -1, 0); v(t1, d, o, u1, 1, lo, 0, -1, 0); v(t, d, o, u1, 0, lo, 0, -1, 0);
                v(t, e, z, u0, 0, hi, 0, 1, 0); v(t1, e, z, u0, 1, hi, 0, 1, 0); v(t1, e, o, u1, 1, hi, 0, 1, 0); v(t, e, o, u1, 0, hi, 0, 1, 0);
            }
            for (float t = d; t < e; t++) {
                float t1 = Math.min(e, t + 1);
                int lo = light(a, t + .1f, side), hi = light(b - .01f, t + .1f, side);
                v(a, t, z, u0, 0, lo, -1, 0, 0); v(a, t1, z, u0, 1, lo, -1, 0, 0); v(a, t1, o, u1, 1, lo, -1, 0, 0); v(a, t, o, u1, 0, lo, -1, 0, 0);
                v(b, t, z, u0, 0, hi, 1, 0, 0); v(b, t1, z, u0, 1, hi, 1, 0, 0); v(b, t1, o, u1, 1, hi, 1, 0, 0); v(b, t, o, u1, 0, hi, 1, 0, 0);
            }
        }

        /** Part of a leaf's face, tiled from the leaf's own corner so that it travels with it, cut to the opening and into blocks (for the light). */
        private void flat(float ox, float oy, float x0, float y0, float x1, float y1, float out, int side, float[] r) {
            float z = side > 0 ? Z1 + out : Z0 - out, sx = Math.min(1, r[2]), sy = Math.min(1, r[3]);
            boolean nx = r[2] < 1, ny = r[3] < 1;                                                                                                                       // a strip starts where it starts
            float bx = nx ? x0 : 0, by = ny ? y0 : 0;
            for (float y = by + (float) Math.floor((y0 - by) / sy) * sy; y < y1 - 1e-4f; y += sy) for (float x = bx + (float) Math.floor((x0 - bx) / sx) * sx; x < x1 - 1e-4f; x += sx) {
                float a = Math.max(Math.max(x, x0), -ox), b = Math.min(Math.min(x + sx, x1), s.w - ox), d = Math.max(Math.max(y, y0), -oy), e = Math.min(Math.min(y + sy, y1), s.h - oy);
                if (b - a < 1e-3f || e - d < 1e-3f) continue;
                float u = ((x - bx) % r[2] + r[2]) % r[2], w = ((y - by) % r[3] + r[3]) % r[3];
                quad(ox + a, oy + d, ox + b, oy + e, z, side, r[0] + u + a - x, r[1] + r[3] - (w + e - y), r[0] + u + b - x, r[1] + r[3] - (w + d - y), light(ox + (a + b) / 2, oy + (d + e) / 2, side));
            }
        }

        /** A leaf's edge, front to back: at {@code x} going up, or (not {@code up}) at that height going across. */
        private void thick(float x, float from, float a, float b, boolean up, int n) {
            float most = up ? s.w : s.h, end = up ? s.h : s.w;
            if (x < -.001f || x > most + .001f) return;
            for (float t = a; t < b; t++) {
                float t0 = Math.max(0, from + t), t1 = Math.min(end, from + Math.min(b, t + 1));
                if (t1 - t0 < 1e-3f) continue;
                float at = Math.clamp(x + n * .3f, 0, most - .01f), v0 = t % 2, v1 = v0 + t1 - t0;
                int l = up ? Math.max(light(at, t0, 1), light(at, t0, -1)) : Math.max(light(t0, at, 1), light(t0, at, -1));
                if (up) { v(x, t0, Z0, 2.5f, v0, l, n, 0, 0); v(x, t0, Z1, 3.125f, v0, l, n, 0, 0); v(x, t1, Z1, 3.125f, v1, l, n, 0, 0); v(x, t1, Z0, 2.5f, v1, l, n, 0, 0); }
                else { v(t0, x, Z0, 2.5f, v0, l, 0, n, 0); v(t0, x, Z1, 3.125f, v0, l, 0, n, 0); v(t1, x, Z1, 3.125f, v1, l, 0, n, 0); v(t1, x, Z0, 2.5f, v1, l, 0, n, 0); }
            }
        }

        private void inside(float x, float y, float h, int n) {
            int l = light(x, y + .5f, 1);
            v(x, y, Z0, 2.5f, 0, l, n, 0, 0); v(x, y, Z1, 3.125f, 0, l, n, 0, 0); v(x, y + h, Z1, 3.125f, 2, l, n, 0, 0); v(x, y + h, Z0, 2.5f, 2, l, n, 0, 0);
        }

        private int light(float x, float y, int side) { return (side > 0 ? s.front : s.back)[Math.clamp((int) Math.floor(y), 0, s.h - 1) * s.w + Math.clamp((int) Math.floor(x), 0, s.w - 1)]; }

        private void quad(float x0, float y0, float x1, float y1, float z, int side, float u0, float v0, float u1, float v1, int l) {
            if (side < 0) { float t = x0; x0 = x1; x1 = t; t = u0; u0 = u1; u1 = t; }
            v(x0, y0, z, u0, v1, l, 0, 0, side); v(x1, y0, z, u1, v1, l, 0, 0, side); v(x1, y1, z, u1, v0, l, 0, 0, side); v(x0, y1, z, u0, v0, l, 0, 0, side);
        }

        private void v(float x, float y, float z, float u, float w, int light, float nx, float ny, float nz) {
            c.addVertex(p.pose(), x, y, z).setColor(-1).setUv(u / 4, w / 4).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        }
    }
}
