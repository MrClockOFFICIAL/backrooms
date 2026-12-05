package net.lal.backrooms.rdd.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.rdd.RddController;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a finished machine's ring, smooth, round its opening, and the rift in it: the ring band in its tier's build, its moving
 * parts (an inner ring that turns as the coils synchronise; on the advanced machine two rings turning against each other and
 * light strips chasing round), the four coil pods (the advanced ones clamp in as it opens), the core at the crown, and the round
 * window onto the far side, which grows from a pinpoint as the rift forms. Drawn from the computer, which knows where its ring is.
 */
public class RddRingRenderer implements BlockEntityRenderer<RddController, RddRingRenderer.State> {
    static final Identifier[] RING = {tex("rdd_ring_t1"), tex("rdd_ring_t2"), tex("rdd_ring_t3")};
    static final Identifier WINDOW_IN = tex("rdd_window_in"), WINDOW_OUT = tex("rdd_window_out"), WINDOW_GLITCH = tex("rdd_window_glitch");
    static final int WINDOW_FRAMES = 16;
    static final int FULL = 0xF000F0;
    /** The ring's radii (blocks, from the middle of the ring's 9 x 9 square). */
    static final float R_IN = 3.45f, R_OUT = 4.95f;

    static Identifier tex(String n) {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/" + n + ".png");
    }

    public static class State extends BlockEntityRenderState {
        boolean formed, outward;
        float ox, oy, oz;
        Direction.Axis axis;
        int tier, stage, power;
        float stageT, stageProgress, time;
        /** How unsettled the window looks: 0 calm, up to 1 when the power and field are badly off, or it's overdriven. */
        float glitch;
        boolean cradled;
    }

    public RddRingRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RddController c, State s, float pt, Vec3 cam, ModelFeatureRenderer.CrumblingOverlay crumble) {
        BlockEntityRenderState.extractBase(c, s, crumble);
        BlockPos o = c.ringOrigin();
        s.formed = o != null;
        if (!s.formed) return;
        BlockPos b = c.getBlockPos();
        s.axis = c.ringAxis();
        s.ox = o.getX() - b.getX();
        s.oy = o.getY() - b.getY();
        s.oz = o.getZ() - b.getZ();
        s.tier = Math.max(1, Math.min(3, c.tier()));
        s.stage = c.stage();
        long now = c.getLevel() == null ? 0 : c.getLevel().getGameTime();
        s.time = now + pt;
        s.stageT = Math.max(0, now - c.stageStart() + pt);
        s.stageProgress = c.stageLength() <= 0 ? 1 : Math.min(1, s.stageT / c.stageLength());
        s.outward = c.outward();
        s.cradled = c.cradled();
        int pw = c.powerPct(), fd = c.fieldPct();
        s.power = pw;
        float mis = Math.abs(fd - Math.min(100, pw)) + Math.max(0, pw - 100) * 1.5f;
        s.glitch = c.stage() == 0 ? 0.3f : Math.min(1, 0.08f + mis / 60f);
        if (c.getLevel() != null) {
            BlockPos top = o.offset(s.axis == Direction.Axis.X ? 4 : 0, 10, s.axis == Direction.Axis.X ? 0 : 4);
            s.lightCoords = net.minecraft.util.LightCoordsUtil.pack(c.getLevel().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, top),
                    c.getLevel().getBrightness(net.minecraft.world.level.LightLayer.SKY, top));
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.formed) return;
        pose.pushPose();
        // to the middle of the ring; local x runs along the ring, y up, z through it
        if (s.axis == Direction.Axis.X) pose.translate(s.ox + 4.5f, s.oy + 4.5f, s.oz + 0.5f);
        else {
            pose.translate(s.ox + 0.5f, s.oy + 4.5f, s.oz + 4.5f);
            pose.mulPose(new Matrix4f().rotationY((float) Math.toRadians(-90)));
        }
        int t = s.tier, light = s.lightCoords;
        float power = switch (s.stage) {                                          // how lit it is: off, warming, up through the stages
            case 0 -> 0.15f;
            case 1 -> 0.3f + 0.3f * s.stageProgress;
            case 2 -> 0.6f;
            case 3 -> 0.75f;
            case 4 -> 0.9f;
            default -> 1f;
        };
        boolean syncing = s.stage >= 2;
        float spin = syncing ? (s.stage == 2 ? s.stageProgress * s.stageProgress * 40 : 40 + (s.time * 0.6f) % 360) : 0;
        Identifier ring = RING[t - 1];
        float depth = t == 1 ? 0.8f : t == 2 ? 1.0f : 1.15f;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(ring), (p, vc) -> {
            Matrix4f m = p.pose();
            annulus(vc, m, R_IN, R_OUT, depth, 64, 0, light, 0, 0);
            if (t >= 2) annulus(vc, m, R_OUT - 0.05f, R_OUT + 0.3f, depth * 0.6f, 64, 0, light, 4, 0);             // the hazard band
            if (t >= 2) annulus(vc, m, R_IN - 0.3f, R_IN + 0.02f, depth * 0.5f, 48, spin, light, 1, 1);         // the inner turning ring
            if (t == 3) annulus(vc, m, R_IN - 0.55f, R_IN - 0.28f, depth * 0.35f, 48, -spin * 1.6f, light, 2, 1); // and its counter-ring
            // bolted plates (homemade) or riveted segments, round the ring
            int plates = t == 1 ? 9 : 16;
            for (int k = 0; k < plates; k++) {
                float a = (float) (Math.PI * 2 * (k + (t == 1 ? 0.37f * (k % 3) : 0)) / plates);
                float w = t == 1 ? 0.8f + 0.25f * (k % 3) : 0.55f;
                box(vc, m, a, R_IN + 0.25f, R_OUT - 0.25f, w, depth / 2 + 0.06f, depth / 2 + (t == 1 ? 0.18f : 0.1f), light, t == 1 ? 5 : 7);
                box(vc, m, a, R_IN + 0.25f, R_OUT - 0.25f, w, -depth / 2 - (t == 1 ? 0.18f : 0.1f), -depth / 2 - 0.06f, light, t == 1 ? 5 : 7);
            }
            // the coil pods at the diagonals (the advanced ones clamp inward as the rift opens)
            float clamp = t == 3 ? (s.stage == 5 ? 1 : s.stage == 4 ? s.stageProgress : 0) : 0;
            for (int k = 0; k < 4; k++) {
                float a = (float) Math.toRadians(45 + 90 * k);
                float r0 = R_IN + 0.1f - 0.45f * clamp, r1 = R_OUT + 0.35f - 0.45f * clamp;
                float w = t == 1 ? 1.2f : t == 2 ? 1.45f : 1.6f;
                box(vc, m, a, r0, r1, w, -depth / 2 - 0.3f, depth / 2 + 0.3f, light, t == 1 ? 6 : 5);
                if (t == 1) for (int q = 0; q < 3; q++)                                                  // copper windings round the drum
                    box(vc, m, a, r0 + 0.25f + q * 0.4f, r0 + 0.5f + q * 0.4f, w + 0.12f, -depth / 2 - 0.36f, depth / 2 + 0.36f, light, 6);
            }
            // the cradle it sits in: curved arms hugging its lower curve front and back, ribs down to the floor, braces, plates
            if (s.cradled) cradle(vc, m, t, depth, light);
            // the core's housing at the crown
            float ca = (float) Math.toRadians(90);
            box(vc, m, ca, R_OUT - 0.4f, R_OUT + (t == 3 ? 1.0f : 0.8f), t == 3 ? 1.5f : 1.3f, -depth / 2 - 0.25f, depth / 2 + 0.25f, light, 2);
        });
        // what glows: coil lamps, the core, the advanced machine's light strips
        float pulse = 0.75f + 0.25f * Mth.sin(s.time * 0.25f);
        out.submitCustomGeometry(pose, RenderTypes.eyes(ring), (p, vc) -> {
            Matrix4f m = p.pose();
            int a = (int) (255 * power * pulse);
            for (int k = 0; k < 4; k++) {
                float ang = (float) Math.toRadians(45 + 90 * k);
                boolean flick = t == 1 && ((int) (s.time / 3 + k * 7) % 11 == 0);
                if (flick && s.stage > 0) continue;
                lamp(vc, m, ang, R_OUT + 0.05f, 0.35f, depth / 2 + 0.31f, a);
                lamp(vc, m, ang, R_OUT + 0.05f, 0.35f, -depth / 2 - 0.31f, a);
            }
            lamp(vc, m, (float) Math.toRadians(90), R_OUT + 0.2f, 0.6f, depth / 2 + 0.26f, (int) (255 * Math.min(1, power + 0.1f)));
            lamp(vc, m, (float) Math.toRadians(90), R_OUT + 0.2f, 0.6f, -depth / 2 - 0.26f, (int) (255 * Math.min(1, power + 0.1f)));
            if (t == 3) {                                                                                // strips chasing round
                int n = 32;
                for (int k = 0; k < n; k++) {
                    float ang = (float) (Math.PI * 2 * k / n);
                    float on = s.stage >= 3 ? (((k - (int) (s.time * 0.8f)) % 8 + 8) % 8 < 2 ? 1 : 0.25f) : power * 0.5f;
                    lamp(vc, m, ang, (R_IN + R_OUT) / 2 + 0.55f, 0.12f, depth / 2 + 0.02f, (int) (255 * on));
                    lamp(vc, m, ang, (R_IN + R_OUT) / 2 + 0.55f, 0.12f, -depth / 2 - 0.02f, (int) (255 * on));
                }
            }
        });
        // the window: a pinpoint as the rift forms, growing to fill the ring, then held open
        float size = switch (s.stage) {
            case 3 -> 0.05f + 0.1f * s.stageProgress * (0.6f + 0.4f * Mth.sin(s.time * 0.9f));
            case 4 -> {                                                           // (held short of the power the opening needs, it stays a small unsteady window: not open yet)
                float grow = 0.15f + 0.85f * (float) Math.pow(s.stageProgress, 1.6);
                yield s.power < RddController.powerFor(RddController.OPEN) ? Math.min(grow, 0.5f) : grow;
            }
            case 5 -> 1f;
            default -> s.stage == 0 ? 1f : 0f;                                     // powered down: a faint residue still flickers there
        };
        if (size > 0 && (s.stage != 1 && s.stage != 2)) {
            int frame = (int) (s.time / 2) % WINDOW_FRAMES;
            float r = (R_IN - 0.02f) * size, time = s.time, glitch = s.glitch;
            // the window: a shifting yellow, torn and flickering; when it's off, only a ghost of it, now and then
            java.util.Random fl = new java.util.Random((long) (s.time / 3) * 7919L);
            int alpha = s.stage == 0 ? (fl.nextInt(5) == 0 ? 50 + fl.nextInt(40) : 18 + fl.nextInt(10))
                    : (int) ((s.stage == 5 ? 235 : 205) * (fl.nextFloat() < glitch * 0.3f ? 0.55f : 1f));
            out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(WINDOW_GLITCH), (p, vc) -> disc(vc, p.pose(), r, frame, time, alpha, glitch));
        }
        pose.popPose();
    }

    // ---------------------------------------------------------------- geometry (in the ring's plane: angle from +x, counter-clockwise; z through it)

    /** The texture's 16 x 16 cells (4 x 4 grid): 0 ring face, 1 inner ring, 2 dark, 3 glow, 4 band, 5 plates, 6 copper, 7 rivets. */
    static float[] cell(int c) {
        float u = (c % 4) * 0.25f, v = (c / 4) * 0.25f;
        return new float[]{u, v, u + 0.25f, v + 0.25f};
    }

    static void annulus(VertexConsumer vc, Matrix4f m, float r0, float r1, float depth, int n, float rotDeg, int light, int faceCell, int edgeCell) {
        float rot = (float) Math.toRadians(rotDeg), z = depth / 2;
        float[] f = cell(faceCell), e = cell(edgeCell);
        for (int k = 0; k < n; k++) {
            float a0 = rot + (float) (Math.PI * 2 * k / n), a1 = rot + (float) (Math.PI * 2 * (k + 1) / n);
            float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
            float uA = f[0] + (f[2] - f[0]) * (k % 4) / 4f, uB = uA + (f[2] - f[0]) / 4f;
            // front (+z) and back (-z)
            quad(vc, m, r0 * c0, r0 * s0, z, r1 * c0, r1 * s0, z, r1 * c1, r1 * s1, z, r0 * c1, r0 * s1, z, uA, f[1], uB, f[3], light, 0, 0, 1);
            quad(vc, m, r0 * c1, r0 * s1, -z, r1 * c1, r1 * s1, -z, r1 * c0, r1 * s0, -z, r0 * c0, r0 * s0, -z, uA, f[1], uB, f[3], light, 0, 0, -1);
            // outer and inner rims
            quad(vc, m, r1 * c0, r1 * s0, z, r1 * c0, r1 * s0, -z, r1 * c1, r1 * s1, -z, r1 * c1, r1 * s1, z, e[0], e[1], e[2], e[3], light, c0, s0, 0);
            quad(vc, m, r0 * c1, r0 * s1, z, r0 * c1, r0 * s1, -z, r0 * c0, r0 * s0, -z, r0 * c0, r0 * s0, z, e[0], e[1], e[2], e[3], light, -c0, -s0, 0);
        }
    }

    /** A box sitting on the ring at an angle: from radius r0 to r1, w wide, between z0 and z1. */
    static void box(VertexConsumer vc, Matrix4f m, float a, float r0, float r1, float w, float z0, float z1, int light, int cellNo) {
        float c = Mth.cos(a), s = Mth.sin(a), tx = -s * w / 2, ty = c * w / 2;
        float[][] p = new float[8][];
        int i = 0;
        for (float r : new float[]{r0, r1})
            for (float side : new float[]{-1, 1})
                for (float z : new float[]{z0, z1}) p[i++] = new float[]{r * c + side * tx, r * s + side * ty, z};
        float[] u = cell(cellNo);
        // faces: inner, outer, the two sides, front, back
        int[][] faces = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {1, 5, 7, 3}, {0, 2, 6, 4}};
        float[][] normals = {{-c, -s, 0}, {c, s, 0}, {s, -c, 0}, {-s, c, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int f = 0; f < 6; f++) {
            float[] A = p[faces[f][0]], B = p[faces[f][1]], C = p[faces[f][2]], D = p[faces[f][3]];
            quad(vc, m, A[0], A[1], A[2], B[0], B[1], B[2], C[0], C[1], C[2], D[0], D[1], D[2], u[0], u[1], u[2], u[3], light, normals[f][0], normals[f][1], normals[f][2]);
        }
    }

    /** The cradle (in the ring's plane: the floor is at y -3.5 from the ring's middle; the cradle's blocks stood at x -3, -2, 2, 3). */
    static void cradle(VertexConsumer vc, Matrix4f m, int t, float depth, int light) {
        float floor = -3.5f, z0 = depth / 2 + 0.12f, z1 = depth / 2 + 0.62f;
        int beam = t == 2 ? 4 : 5, rib = t == 1 ? 6 : 7;
        for (int side = 0; side < 2; side++) {
            float a0 = side == 0 ? 192 : 306, a1 = side == 0 ? 234 : 348;
            for (float a = a0; a < a1; a += 6) {                              // the curved arm, both faces
                float rad = (float) Math.toRadians(a + 3);
                box(vc, m, rad, R_OUT + 0.02f, R_OUT + 0.4f, 0.62f, z0, z1, light, beam);
                box(vc, m, rad, R_OUT + 0.02f, R_OUT + 0.4f, 0.62f, -z1, -z0, light, beam);
            }
            for (float a : side == 0 ? new float[]{198, 222} : new float[]{318, 342}) {
                float rad = (float) Math.toRadians(a), r = R_OUT + 0.25f;
                float x = r * Mth.cos(rad), y = r * Mth.sin(rad);
                aabb(vc, m, x - 0.13f, floor, z0 + 0.1f, x + 0.13f, y, z1 - 0.1f, light, rib);      // ribs down to the floor
                aabb(vc, m, x - 0.13f, floor, -z1 + 0.1f, x + 0.13f, y, -z0 - 0.1f, light, rib);
                aabb(vc, m, x - 0.1f, y - 0.35f, -z1, x + 0.1f, y - 0.1f, z1, light, 2);              // a brace through, front to back
            }
        }
        for (float x : new float[]{-3, -2, 2, 3}) {                           // plates bolted to the floor under it
            aabb(vc, m, x - 0.45f, floor, z0 - 0.05f, x + 0.45f, floor + 0.12f, z1 + 0.3f, light, 2);
            aabb(vc, m, x - 0.45f, floor, -z1 - 0.3f, x + 0.45f, floor + 0.12f, -z0 + 0.05f, light, 2);
        }
    }

    /** An axis-aligned box (in the ring's plane). */
    static void aabb(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int light, int cellNo) {
        float[] u = cell(cellNo);
        quad(vc, m, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u[0], u[1], u[2], u[3], light, 0, 1, 0);
        quad(vc, m, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u[0], u[1], u[2], u[3], light, 0, -1, 0);
        quad(vc, m, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, u[0], u[1], u[2], u[3], light, 0, 0, -1);
        quad(vc, m, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, u[0], u[1], u[2], u[3], light, 0, 0, 1);
        quad(vc, m, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, u[0], u[1], u[2], u[3], light, -1, 0, 0);
        quad(vc, m, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, u[0], u[1], u[2], u[3], light, 1, 0, 0);
    }

    /** A small glowing square facing out of the ring's face, at angle a, radius r. */
    static void lamp(VertexConsumer vc, Matrix4f m, float a, float r, float size, float z, int alpha) {
        if (alpha <= 4) return;
        float cx = r * Mth.cos(a), cy = r * Mth.sin(a), h = size / 2;
        float[] u = cell(3);
        int col = Math.min(255, alpha) << 24 | 0xFFFFFF;
        float nz = z >= 0 ? 1 : -1;
        if (nz > 0) quadC(vc, m, cx - h, cy - h, z, cx + h, cy - h, z, cx + h, cy + h, z, cx - h, cy + h, z, u, col, nz);
        else quadC(vc, m, cx - h, cy + h, z, cx + h, cy + h, z, cx + h, cy - h, z, cx - h, cy - h, z, u, col, nz);
    }

    /** The window: a round sheet, the far side's picture rippling across it, faint at the rim; both faces. */
    static void disc(VertexConsumer vc, Matrix4f m, float r, int frame, float time, int alpha, float glitch) {
        int n = 48, rings = 6;
        float v0 = (float) frame / WINDOW_FRAMES, vh = 1f / WINDOW_FRAMES;
        for (int ri = 0; ri < rings; ri++) {
            float ra = r * ri / rings, rb = r * (ri + 1) / rings;
            int aa = (int) (alpha * (1 - 0.35f * ri / rings)), ab = (int) (alpha * (1 - 0.35f * (ri + 1) / rings));
            for (int k = 0; k < n; k++) {
                float a0 = (float) (Math.PI * 2 * k / n), a1 = (float) (Math.PI * 2 * (k + 1) / n);
                float[] p00 = pt(ra, a0, r, time, glitch), p01 = pt(ra, a1, r, time, glitch), p10 = pt(rb, a0, r, time, glitch), p11 = pt(rb, a1, r, time, glitch);
                for (int side = 0; side < 2; side++) {
                    float z = side == 0 ? 0.01f : -0.01f, nz = side == 0 ? 1 : -1;
                    float[][] q = side == 0 ? new float[][]{p00, p10, p11, p01} : new float[][]{p01, p11, p10, p00};
                    int[] al = side == 0 ? new int[]{aa, ab, ab, aa} : new int[]{aa, ab, ab, aa};
                    for (int vI = 0; vI < 4; vI++) {
                        float[] P = q[vI];
                        float u = 0.5f + P[2] * (side == 0 ? 0.5f : -0.5f), v = v0 + vh * (0.5f - P[3] * 0.5f);
                        vertex(vc, m, P[0], P[1], z, al[vI] << 24 | 0xFFFFFF, u, v, FULL, 0, 0, nz);
                    }
                }
            }
        }
    }

    /** A point on the window: where it is, and where in the picture (rippled). */
    static float[] pt(float rad, float a, float rMax, float time, float glitch) {
        float x = rad * Mth.cos(a), y = rad * Mth.sin(a);
        float nx = rMax == 0 ? 0 : x / rMax, ny = rMax == 0 ? 0 : y / rMax;
        float d = (float) Math.sqrt(nx * nx + ny * ny);
        float w = 0.025f * Mth.sin(d * 14 - time * 0.2f) * (0.3f + d);                           // slow rings of ripple, stronger at the edge
        // tearing: bands across the window jump sideways for a moment (more of them, further, the less settled it is)
        int band = (int) ((ny + 1) * 9);
        long tick = (long) (time / 2);
        java.util.Random br = new java.util.Random(band * 92821L + tick * 68917L);
        float tear = br.nextFloat() < 0.12f + 0.5f * glitch ? (br.nextFloat() - 0.5f) * (0.15f + 0.6f * glitch) : 0;
        return new float[]{x, y, nx * (1 + w) + 0.012f * Mth.sin(time * 0.13f + ny * 9) + tear, ny * (1 + w)};
    }

    static void quad(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                     float dx, float dy, float dz, float u0, float v0, float u1, float v1, int light, float nx, float ny, float nz) {
        vertex(vc, m, ax, ay, az, -1, u0, v1, light, nx, ny, nz);
        vertex(vc, m, bx, by, bz, -1, u1, v1, light, nx, ny, nz);
        vertex(vc, m, cx, cy, cz, -1, u1, v0, light, nx, ny, nz);
        vertex(vc, m, dx, dy, dz, -1, u0, v0, light, nx, ny, nz);
    }

    static void quadC(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                      float dx, float dy, float dz, float[] u, int col, float nz) {
        vertex(vc, m, ax, ay, az, col, u[0], u[3], FULL, 0, 0, nz);
        vertex(vc, m, bx, by, bz, col, u[2], u[3], FULL, 0, 0, nz);
        vertex(vc, m, cx, cy, cz, col, u[2], u[1], FULL, 0, 0, nz);
        vertex(vc, m, dx, dy, dz, col, u[0], u[1], FULL, 0, 0, nz);
    }

    static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, int col, float u, float v, int light, float nx, float ny, float nz) {
        Vector3f p = m.transformPosition(x, y, z, new Vector3f());
        Vector3f n = m.transformDirection(nx, ny, nz, new Vector3f());
        if (n.lengthSquared() > 0) n.normalize();
        vc.addVertex(p.x, p.y, p.z, col, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
    }
}
