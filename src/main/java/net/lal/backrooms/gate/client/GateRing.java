package net.lal.backrooms.gate.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.gate.GateBlocks;
import net.lal.backrooms.gate.GateMachine;
import net.lal.backrooms.gate.GateSim.Phase;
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
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/**
 * A finished ring, drawn whole (tools/gate_ring.py): slabs, wound magnets, hoses, the core at the crown, warning lights, dials that follow
 * the four needles, a collar that turns, beams out to the scaffolding, and cables hanging from the coil towers [ANSWER 31 Dec]; and
 * in the middle, only when it really is open, a hole [ANSWER 30 Dec: "near-black, pulling dust and light in, with only its edge glowing"].
 */
public final class GateRing implements BlockEntityRenderer<GateMachine, GateRing.State> {
    static final Identifier HOLE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/block/gate_hole.png");
    static final int FULL = 0xF000F0;

    static Identifier cable(int t) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/gate/cable_" + t + ".png"); }

    public static class State extends BlockEntityRenderState {
        boolean whole, x, hole, wild, live;
        int tier = 1, light, burnt;
        float ox, oy, oz, open, strain;
        double time, turned;
        final float[] at = new float[4];
        Vec3 eye = Vec3.ZERO;
        /** The coil towers' crowns, from the middle of the ring, along it and across it. */
        final java.util.List<Vector3f> towers = new java.util.ArrayList<>();
    }

    private static final java.util.Map<BlockPos, Long> SINCE = new java.util.HashMap<>();

    @Override
    public State createRenderState() { return new State(); }

    @Override
    public boolean shouldRenderOffScreen() { return true; }

    @Override
    public int getViewDistance() { return 96; }

    @Override
    public void extractRenderState(GateMachine m, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(m, s, crumble);
        var l = m.getLevel();
        s.whole = m.frame.whole && m.frame.origin != null && l != null;
        s.hole = m.sim.hole() && m.frame.origin != null && l != null;
        if (!s.whole && !s.hole) return;
        BlockPos o = m.frame.origin, b = m.getBlockPos();
        s.x = m.frame.axis == Direction.Axis.X;
        s.ox = o.getX() - b.getX() + (s.x ? 4.5f : .5f);
        s.oy = o.getY() - b.getY() + 4.5f;
        s.oz = o.getZ() - b.getZ() + (s.x ? .5f : 4.5f);
        s.tier = m.frame.tier;
        s.time = l.getGameTime() % 240000 + (double) pt;
        s.wild = m.sim.wild;
        s.live = m.sim.live() || m.sim.phase == Phase.ALARM;
        s.strain = (float) m.sim.strain / 100;
        double now = l.getGameTime() + pt, dt = m.looked <= 0 ? 0 : Math.clamp(now - m.looked, 0, 10), to = s.live ? 1 : 0;
        m.rate = m.looked <= 0 ? to : m.rate + (to - m.rate) * (1 - Math.exp(-dt / 40));
        m.turned = (m.turned + dt * m.rate) % 100000;
        m.looked = now;
        s.turned = m.turned;
        for (int k = 0; k < 4; k++) s.at[k] = s.live ? (float) m.sim.at[k] / 100 + .01f * Mth.sin((float) (now * 1.7 + k)) : 0;
        Vec3 e = cam.subtract(b.getX() + s.ox, b.getY() + s.oy, b.getZ() + s.oz);
        s.eye = s.x ? e : new Vec3(e.z, e.y, -e.x);
        s.towers.clear();
        for (BlockPos q : m.frame.towers) {
            float dx = q.getX() + .5f - b.getX() - s.ox, dy = q.getY() + 3.5f - b.getY() - s.oy, dz = q.getZ() + .5f - b.getZ() - s.oz;
            s.towers.add(s.x ? new Vector3f(dx, dy, dz) : new Vector3f(dz, dy, -dx));
        }
        if (!s.hole) SINCE.remove(b);
        else s.open = Math.min(1, (l.getGameTime() - SINCE.computeIfAbsent(b.immutable(), k -> l.getGameTime()) + pt) / 24);
        s.burnt = 0;
        int[][] c = net.lal.backrooms.gate.GateRingShape.COILS;
        for (int k = 0; k < 5; k++) {
            var st = l.getBlockState(k == 4 ? m.frame.at(4, 8) : m.frame.at(c[k][0], c[k][1]));
            if (st.hasProperty(GateBlocks.BURNT) && st.getValue(GateBlocks.BURNT)) s.burnt |= 1 << k;
        }
        BlockPos up = m.frame.at(4, 4).relative(s.x ? Direction.SOUTH : Direction.EAST), up2 = m.frame.at(4, 4).relative(s.x ? Direction.NORTH : Direction.WEST);
        s.light = LightCoordsUtil.pack(Math.max(l.getBrightness(LightLayer.BLOCK, up), l.getBrightness(LightLayer.BLOCK, up2)), Math.max(l.getBrightness(LightLayer.SKY, up), l.getBrightness(LightLayer.SKY, up2)));
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.whole && !s.hole) return;
        pose.pushPose();
        pose.translate(s.ox, s.oy, s.oz);
        if (!s.x) pose.mulPose(new Matrix4f().rotationY((float) Math.toRadians(-90)));
        if (s.whole) {
            GateMesh mesh = GateMesh.of("ring_" + s.tier, true);
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(mesh.texture), (p, vc) -> { for (GateMesh.Group g : mesh.groups) piece(vc, p.pose(), s, g); });
            if (!s.towers.isEmpty()) out.submitCustomGeometry(pose, RenderTypes.entityCutout(cable(s.tier)), (p, vc) -> { for (Vector3f w : s.towers) hang(vc, p.pose(), s, w); });
            if (s.live && !s.towers.isEmpty()) out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(HOLE), (p, vc) -> { for (int k = 0; k < s.towers.size(); k++) arcs(vc, p.pose(), s, s.towers.get(k), k); });
        }
        if (s.hole) hole(out, pose, s.open, 3.3f, (float) (s.time % 24000), s.wild ? 1 : s.strain, s.wild);
        pose.popPose();
    }

    private static final double TAU = Math.PI * 2;

    /** One group of the ring's faces: what it does depends on what it's called. */
    private static void piece(VertexConsumer vc, Matrix4f m, State s, GateMesh.Group g) {
        String n = g.name();
        Vector3f eye = s.eye.toVector3f();
        boolean on = s.live;
        int tint = GateMesh.WHITE;
        if (n.equals("spin")) { g.draw(vc, g.moved(m, s.turned), s.light, on, tint, null); return; }
        if (n.startsWith("dial")) {                                                 // power, field, cooling, alignment: the same four needles as on the screen
            float a = lean(n, s);
            g.draw(vc, g.turned(new Matrix4f(m), a), s.light, false, tint, null);
            return;
        }
        if (n.startsWith("run")) {                                                  // tier 3's line of light, with a brighter piece going round it
            int k = Integer.parseInt(n.substring(3));
            on = s.live && (s.strain < .5f || (int) (s.time / 5) % 2 == 0);
            if (on && Math.floorMod(k + (int) (s.time * .4), 24) >= 5) tint = 0xFFB4B8BE;
        } else if (n.startsWith("warn")) {
            int k = n.charAt(4) - '0';
            boolean red = s.wild || s.strain >= .8f;
            on = (s.live && s.strain >= .5f || s.wild) && (int) (s.time / (red ? 4 : 8) + k) % 2 == 0;
        } else if (n.startsWith("mag") || n.equals("core")) {
            int k = n.equals("core") ? 4 : n.charAt(3) - '0';
            if ((s.burnt >> k & 1) == 1) { on = false; tint = GateMesh.CHARRED; }
            else if (on && s.tier == 1) on = (int) (s.time / 2 + k * 5) % 23 != 0;          // (scrap: it flickers)
        }
        g.draw(vc, m, s.light, on, tint, eye);
    }

    private static float lean(String n, State s) {
        float a = GateParts.lean(s.at[n.charAt(4) - '0']);
        return n.endsWith("n") ? a : -a;                                              // (the two faces are looked at from opposite sides)
    }

    // ---------------------------------------------------------------- what hangs from the towers

    /** Three thick cables from a tower's crown: to the magnet above, to the core, and to the magnet below. */
    private static void hang(VertexConsumer vc, Matrix4f m, State s, Vector3f w) {
        float e = Math.signum(w.x), k = s.tier == 3 ? .75f : 1;
        rope(vc, m, w.x - e * .3f, w.y, w.z, e * 3.95f, 3.7f, 0, .9f, .085f * k, s.light);
        rope(vc, m, w.x - e * .1f, w.y + .12f, w.z + .15f, e * .95f, 5.55f, .3f, 1.5f, .06f * k, s.light);
        rope(vc, m, w.x - e * .3f, w.y - .25f, w.z - .2f, e * 4.05f, -3.35f, -.55f, .8f, .085f * k, s.light);
    }

    /** A cable between two points, hanging. */
    private static void rope(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float sag, float r, int light) {
        int n = 18, round = 6;
        Vector3f[] p = new Vector3f[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n;
            p[i] = new Vector3f(Mth.lerp(t, x0, x1), Mth.lerp(t, y0, y1) - sag * 4 * t * (1 - t), Mth.lerp(t, z0, z1));
        }
        Vector3f side = new Vector3f(z0 - z1, 0, x1 - x0).normalize();
        Vector3f[][] c = new Vector3f[n + 1][round];
        for (int i = 0; i <= n; i++) {
            Vector3f d = new Vector3f(p[Math.min(n, i + 1)]).sub(p[Math.max(0, i - 1)]).normalize(), up = new Vector3f(side).cross(d);
            for (int k = 0; k < round; k++) { float a = (float) (TAU * k / round); c[i][k] = new Vector3f(side).mul(Mth.cos(a)).add(new Vector3f(up).mul(Mth.sin(a))); }
        }
        float v = 0;
        for (int i = 0; i < n; i++) {
            float v1 = v + p[i].distance(p[i + 1]) * 3;
            for (int k = 0; k < round; k++) {
                Vector3f a = c[i][k], b = c[i][(k + 1) % round], d = c[i + 1][(k + 1) % round], f = c[i + 1][k], o = new Vector3f(a).add(b).normalize();
                quad(vc, m, p[i].x + a.x * r, p[i].y + a.y * r, p[i].z + a.z * r, p[i].x + b.x * r, p[i].y + b.y * r, p[i].z + b.z * r, p[i + 1].x + d.x * r, p[i + 1].y + d.y * r, p[i + 1].z + d.z * r, p[i + 1].x + f.x * r, p[i + 1].y + f.y * r, p[i + 1].z + f.z * r,
                        0, v, 1, v1, light, 0xFFFFFFFF, o.x, o.y, o.z);
            }
            v = v1 % 1;
        }
    }

    /** Now and then, a crackle from a tower's crown across to the ring: more of them as the strain builds. */
    private static void arcs(VertexConsumer vc, Matrix4f m, State s, Vector3f w, int k) {
        java.util.Random r = new java.util.Random((long) (s.time / 2) * 31 + k * 7919L);
        if (r.nextFloat() > .1f + .5f * s.strain) return;
        float e = Math.signum(w.x), a = (r.nextFloat() - .5f) * 1.6f, x1 = e * 5.1f * Mth.cos(a), y1 = 5.1f * Mth.sin(a);
        Vector3f p = new Vector3f(w.x, w.y + .35f, w.z);
        int n = 9, col = argb(s.strain > .5f ? 0xFFB070 : 0xCFE4FF, .9f);
        for (int i = 1; i <= n; i++) {
            float t = i / (float) n, j = Mth.sin((float) Math.PI * t) * .55f;
            Vector3f q = new Vector3f(Mth.lerp(t, w.x, x1) + (r.nextFloat() - .5f) * j, Mth.lerp(t, w.y + .35f, y1) + (r.nextFloat() - .5f) * j * 2, Mth.lerp(t, w.z, 0) + (r.nextFloat() - .5f) * j * 2);
            float h = .022f;
            for (int f = -1; f <= 1; f += 2) {
                quad(vc, m, p.x, p.y - h * f, p.z, p.x, p.y + h * f, p.z, q.x, q.y + h * f, q.z, q.x, q.y - h * f, q.z, .7f, .7f, .8f, .8f, FULL, col, 0, 0, f);
                quad(vc, m, p.x, p.y, p.z - h * f, p.x, p.y, p.z + h * f, q.x, q.y, q.z + h * f, q.x, q.y, q.z - h * f, .7f, .7f, .8f, .8f, FULL, col, 0, f, 0);
            }
            p = q;
        }
    }

    // ---------------------------------------------------------------- the hole

    private static float rnd(int a, int b) { return Mth.frac(Mth.sin(a * 12.9898f + b * 78.233f) * 43758.547f); }

    /** How far out the black reaches at an angle: torn, and never quite still. */
    private static float torn(int k, int n, float r, float time, float strain) {
        float a = (float) (TAU * k / n);
        return r * (.955f + .02f * Mth.sin(a * 5 + time * .05f) + (.015f + .035f * strain) * Mth.sin(a * 13 - time * (.11f + .2f * strain))) - (k % 3 == 0 ? rnd(k % n, 4) * .16f : 0);
    }

    static void hole(SubmitNodeCollector out, PoseStack pose, float open, float full, float time, float strain, boolean wild) {
        float o = 1 - (1 - open) * (1 - open) * (1 - open), r = full * o;
        if (r < .02f) return;
        int n = 72;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(HOLE), (p, vc) -> {               // black, whatever light falls on it
            Matrix4f m = p.pose();
            for (int k = 0; k < n; k++) {
                float a = (float) (TAU * k / n), b = (float) (TAU * (k + 1) / n), ra = torn(k, n, r, time, strain), rb = torn((k + 1) % n, n, r, time, strain);
                for (int e = -1; e <= 1; e += 2) {
                    float ax = Mth.cos(a) * ra, ay = Mth.sin(a) * ra, bx = Mth.cos(b) * rb, by = Mth.sin(b) * rb, z = e * .05f;
                    if (e > 0) quad(vc, m, 0, 0, z, ax, ay, z, bx, by, z, 0, 0, z, .05f, .05f, .2f, .2f, 0, 0xFF000000, 0, 0, 1);
                    else quad(vc, m, 0, 0, z, bx, by, z, ax, ay, z, 0, 0, z, .05f, .05f, .2f, .2f, 0, 0xFF000000, 0, 0, -1);
                }
            }
        });
        int edge = wild ? 0xFF5038 : strain > .5f ? 0xFFA850 : 0xFFE9C8;
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(HOLE), (p, vc) -> {
            Matrix4f m = p.pose();
            float beat = .85f + .15f * Mth.sin(time * (wild ? .5f : .12f));
            for (int k = 0; k < n; k++) {
                float a = (float) (TAU * k / n), b = (float) (TAU * (k + 1) / n), ra = torn(k, n, r, time, strain), rb = torn((k + 1) % n, n, r, time, strain), f = .55f + .45f * rnd(k, (int) (time / 5));
                band(vc, m, a, b, ra - .045f, ra + .03f, rb - .045f, rb + .03f, .058f, argb(edge, beat), argb(edge, beat));                   // the edge itself
                band(vc, m, a, b, ra, ra + .34f, rb, rb + .34f, .054f, argb(edge, .75f * beat * f), argb(edge, 0));                               // and what it throws outwards
                band(vc, m, a, b, ra - .3f, ra, rb - .3f, rb, .062f, argb(edge, 0), argb(edge, .5f * beat * f));
            }
            for (int i = 0; i < 34; i++) {                                         // light going in: streaks that wind down to the middle and go out
                float life = Mth.frac(time / (70 + 50 * rnd(i, 1)) + rnd(i, 2)), q = 1 - life, turn = (float) (rnd(i, 3) * TAU + life * life * 3.2), rr = r * .93f * q * q, r2 = Math.min(r * .95f, rr + .14f + .3f * q * o), c = .3f * Mth.sin((float) Math.PI * life);
                float a2 = turn - .13f - .1f * life;
                for (int e = -1; e <= 1; e += 2) {
                    float x0 = Mth.cos(turn) * rr, y0 = Mth.sin(turn) * rr, x1 = Mth.cos(a2) * r2, y1 = Mth.sin(a2) * r2, wx = -Mth.sin(a2) * .022f, wy = Mth.cos(a2) * .022f, z = e * .066f;
                    streak(vc, m, x0, y0, x1 + wx, y1 + wy, x1 - wx, y1 - wy, z, argb(edge, 0), argb(edge, c));
                }
            }
        });
    }

    static int argb(int c, float a) { return Math.round(Mth.clamp(a, 0, 1) * 255) << 24 | c; }

    private static void band(VertexConsumer vc, Matrix4f m, float a, float b, float a0, float a1, float b0, float b1, float z, int in, int outer) {
        for (int e = -1; e <= 1; e += 2) {
            float[][] q = {{Mth.cos(a) * a0, Mth.sin(a) * a0}, {Mth.cos(a) * a1, Mth.sin(a) * a1}, {Mth.cos(b) * b1, Mth.sin(b) * b1}, {Mth.cos(b) * b0, Mth.sin(b) * b0}};
            int[] c = {in, outer, outer, in};
            for (int i = 0; i < 4; i++) { int k = e > 0 ? i : 3 - i; put(vc, m, q[k][0], q[k][1], e * z, c[k], .75f, .75f, FULL, 0, 0, e); }
        }
    }

    private static void streak(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float x2, float y2, float z, int tip, int tail) {
        float e = Math.signum(z);
        float[][] q = {{x0, y0}, {x1, y1}, {x2, y2}, {x0, y0}};
        int[] c = {tip, tail, tail, tip};
        for (int i = 0; i < 4; i++) { int k = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0) > 0 == e > 0 ? i : 3 - i; put(vc, m, q[k][0], q[k][1], z, c[k], .75f, .75f, FULL, 0, 0, e); }
    }

    // ---------------------------------------------------------------- shapes

    static void put(VertexConsumer vc, Matrix4f m, float x, float y, float z, int c, float u, float v, int light, float nx, float ny, float nz) {
        org.joml.Vector3f n = m.transformDirection(nx, ny, nz, new org.joml.Vector3f());
        vc.addVertex(m, x, y, z).setColor(c).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
    }

    static void quad(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u0, float v0, float u1, float v1, int light, int col, float nx, float ny, float nz) {
        put(vc, m, ax, ay, az, col, u0, v1, light, nx, ny, nz);
        put(vc, m, bx, by, bz, col, u0, v0, light, nx, ny, nz);
        put(vc, m, cx, cy, cz, col, u1, v0, light, nx, ny, nz);
        put(vc, m, dx, dy, dz, col, u1, v1, light, nx, ny, nz);
    }

    /** The far end: the same hole, small, standing in the air and turning to face you. */
    public static final class Far implements BlockEntityRenderer<GateBlocks.FarEntity, Far.S> {
        public static class S extends BlockEntityRenderState { float time, yaw; }

        @Override
        public S createRenderState() { return new S(); }

        @Override
        public void extractRenderState(GateBlocks.FarEntity b, S s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
            BlockEntityRenderState.extractBase(b, s, crumble);
            s.time = (b.getLevel() == null ? 0 : b.getLevel().getGameTime() % 240000) + pt;
            Vec3 e = cam.subtract(Vec3.atCenterOf(b.getBlockPos()));
            s.yaw = (float) Math.atan2(e.x, e.z);
        }

        @Override
        public boolean shouldRenderOffScreen() { return true; }

        @Override
        public void submit(S s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
            pose.pushPose();
            pose.translate(.5f, 1.12f, .5f);
            pose.mulPose(new Matrix4f().rotationY(s.yaw).scale(.78f, 1.05f, 1));
            hole(out, pose, 1, 1.02f, s.time, .15f, false);
            pose.popPose();
        }
    }
}
