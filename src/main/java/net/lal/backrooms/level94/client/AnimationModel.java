package net.lal.backrooms.level94.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * An Animation: three blocks tall and thin as a drawing. A square head with soft corners, a narrow body, and arms and legs that
 * run out to points: no hands, no feet. It's made of smooth tapering tubes rather than boxes (the picture is
 * {@code tools/make_animations.py}'s; the strips of it named here must match).
 *
 * <p>It glides: long slow steps on the points of its legs, arms trailing behind. Staring, it's quite still, and its head tips
 * over, slowly. Running at you it leans right in with both arms out. Ducked, it folds up at the hips and knees.
 */
public class AnimationModel extends EntityModel<AnimationRenderState> {
    private static final float HIP = -2, THIGH = 13, SHIN = 13;

    private final Map<ModelPart, Tube> tubes;
    private final ModelPart trunk, head, armR, armL, foreR, foreL, legR, legL, shinR, shinL;

    public AnimationModel() {
        this(new Shape().build());
    }

    private AnimationModel(Built built) {
        super(built.root);
        tubes = built.tubes;
        ModelPart root = root();
        trunk = root.getChild("trunk");
        head = trunk.getChild("head");
        armR = trunk.getChild("arm_r");
        armL = trunk.getChild("arm_l");
        foreR = armR.getChild("fore");
        foreL = armL.getChild("fore");
        legR = root.getChild("leg_r");
        legL = root.getChild("leg_l");
        shinR = legR.getChild("shin");
        shinL = legL.getChild("shin");
    }

    /** One ring of a tube: how far down it is, its half width and half depth, and how square it is (2 round, more is squarer). */
    private record Ring(float y, float rx, float rz, float square) { }

    /** A smooth tube through its rings, closed at both ends. Its picture is a strip: the front down the middle, the back at both edges. */
    private static final class Tube {
        private static final int N = 28;
        private final float[][][] at, normal;
        private final float[] v;

        Tube(float v0, float v1, Ring... rings) {
            int m = rings.length;
            at = new float[m][N + 1][];
            normal = new float[m][N + 1][];
            v = new float[m];
            float y0 = rings[0].y, y1 = rings[m - 1].y;
            for (int i = 0; i < m; i++) {
                Ring r = rings[i];
                v[i] = v0 + (v1 - v0) * (r.y - y0) / (y1 - y0);
                Ring up = rings[Math.max(0, i - 1)], down = rings[Math.min(m - 1, i + 1)];
                float slope = Math.clamp((up.rx - down.rx) / Math.max(.01f, down.y - up.y), -3, 3);       // narrowing downward: the surface faces down
                // points an even way apart round the ring, from the back, round by its right, to the front, and on
                int fine = 720;
                double[][] p = new double[fine + 1][];
                double[] far = new double[fine + 1];
                for (int k = 0; k <= fine; k++) {
                    double q = Math.PI * 2 * k / fine, sx = -Math.sin(q), cz = Math.cos(q), e = 2 / r.square;
                    p[k] = new double[]{Math.signum(sx) * Math.pow(Math.abs(sx), e) * r.rx, Math.signum(cz) * Math.pow(Math.abs(cz), e) * r.rz};
                    if (k > 0) far[k] = far[k - 1] + Math.hypot(p[k][0] - p[k - 1][0], p[k][1] - p[k - 1][1]);
                }
                for (int k = 0, j = 0; k <= N; k++) {
                    while (j < fine && far[j] < far[fine] * k / N - 1e-9) j++;
                    double x = p[j][0], z = p[j][1], g = r.square - 1;
                    at[i][k] = new float[]{(float) x / 16, r.y / 16, (float) z / 16};
                    Vector3f n = new Vector3f((float) (Math.signum(x) * Math.pow(Math.abs(x) / r.rx, g) / r.rx), 0, (float) (Math.signum(z) * Math.pow(Math.abs(z) / r.rz, g) / r.rz)).normalize();
                    n.y = slope;
                    n.normalize();
                    normal[i][k] = new float[]{n.x, n.y, n.z};
                }
            }
        }

        void draw(PoseStack.Pose pose, VertexConsumer out, int light, int overlay, int color) {
            Vector3f p = new Vector3f(), n = new Vector3f();
            for (int i = 0; i + 1 < at.length; i++)
                for (int k = 0; k < N; k++) {
                    put(pose, out, i, k, p, n, light, overlay, color);
                    put(pose, out, i + 1, k, p, n, light, overlay, color);
                    put(pose, out, i + 1, k + 1, p, n, light, overlay, color);
                    put(pose, out, i, k + 1, p, n, light, overlay, color);
                }
        }

        private void put(PoseStack.Pose pose, VertexConsumer out, int i, int k, Vector3f p, Vector3f n, int light, int overlay, int color) {
            float[] a = at[i][k], b = normal[i][k];
            pose.pose().transformPosition(a[0], a[1], a[2], p);
            pose.transformNormal(b[0], b[1], b[2], n);
            n.mul(.3f).add(0, 1, 0).normalize();                              // lit almost evenly: its light and dark are painted on, like the photo's
            out.addVertex(p.x, p.y, p.z, color, k / (float) N, v[i], overlay, light, n.x, n.y, n.z);
        }
    }

    private static Ring ring(float y, float rx, float rz, float square) {
        return new Ring(y, rx, rz, square);
    }

    private record Built(ModelPart root, Map<ModelPart, Tube> tubes) { }

    private static final class Shape {
        private final Map<ModelPart, Tube> tubes = new IdentityHashMap<>();

        private ModelPart part(float x, float y, float z, Map<String, ModelPart> children, Tube tube) {
            ModelPart p = new ModelPart(List.of(), children);
            if (tube != null) tubes.put(p, tube);
            p.setInitialPose(PartPose.offset(x, y, z));
            p.resetPose();
            return p;
        }

        private Built build() {
            Map<String, ModelPart> onTrunk = new HashMap<>(), onRoot = new HashMap<>();
            onTrunk.put("head", part(0, -14.4f, 0, Map.of(),
                    new Tube(0, .25f, ring(-8.2f, .1f, .1f, 5), ring(-8.1f, 3, 2.1f, 5), ring(-7.8f, 3.55f, 2.6f, 5), ring(-7.1f, 3.9f, 2.95f, 6), ring(-4.2f, 4, 3, 7),
                            ring(-1.5f, 3.9f, 2.95f, 6), ring(-.8f, 3.5f, 2.6f, 5), ring(-.5f, 2.9f, 2.1f, 4), ring(-.4f, .1f, .1f, 3))));
            for (int s = 0; s < 2; s++) {
                float side = s == 0 ? -1 : 1;
                ModelPart fore = part(0, 16.5f, 0, Map.of(),
                        new Tube(.75f, 1, ring(-1.1f, .1f, .1f, 2), ring(-.7f, .85f, .85f, 2), ring(0, .97f, .95f, 2), ring(3, 1.02f, .98f, 2), ring(8, .7f, .68f, 2), ring(13, .34f, .33f, 2), ring(16.5f, .03f, .03f, 2)));
                onTrunk.put(s == 0 ? "arm_r" : "arm_l", part(side * 2.9f, -12.2f, 0, Map.of("fore", fore),
                        new Tube(.5f, .75f, ring(-1.3f, .1f, .1f, 2), ring(-.9f, .9f, .9f, 2), ring(0, 1.15f, 1.1f, 2), ring(5, .95f, .92f, 2), ring(12, .84f, .82f, 2), ring(16.5f, .95f, .95f, 2), ring(17.4f, .7f, .7f, 2), ring(17.7f, .05f, .05f, 2))));
                ModelPart shin = part(0, THIGH, 0, Map.of(),
                        new Tube(.75f, 1, ring(-1.2f, .1f, .1f, 2), ring(-.8f, .9f, .9f, 2), ring(0, 1.1f, 1.1f, 2), ring(3, 1.08f, 1.08f, 2), ring(8, .66f, .66f, 2), ring(11, .34f, .34f, 2), ring(SHIN, .06f, .06f, 2)));
                onRoot.put(s == 0 ? "leg_r" : "leg_l", part(side * 1.3f, HIP, 0, Map.of("shin", shin),
                        new Tube(.5f, .75f, ring(-1.6f, .1f, .1f, 2), ring(-1.1f, .9f, .9f, 2), ring(0, 1.3f, 1.3f, 2), ring(5, 1.4f, 1.35f, 2), ring(10, 1.12f, 1.12f, 2), ring(THIGH, 1.1f, 1.1f, 2), ring(THIGH + .9f, .8f, .8f, 2), ring(THIGH + 1.2f, .05f, .05f, 2))));
            }
            onRoot.put("trunk", part(0, HIP, 0, onTrunk,
                    new Tube(.25f, .5f, ring(-16, .9f, .9f, 2), ring(-14.6f, .95f, .95f, 2), ring(-13.7f, 1.5f, 1.2f, 2.2f), ring(-12.9f, 3, 1.55f, 2.4f), ring(-11.8f, 3.4f, 1.75f, 2.6f), ring(-8, 2.95f, 1.75f, 2.5f),
                            ring(-4, 2.45f, 1.55f, 2.4f), ring(-1, 2.55f, 1.5f, 2.4f), ring(.3f, 2.2f, 1.35f, 2.2f), ring(1, 1.2f, .9f, 2), ring(1.3f, .05f, .05f, 2))));
            return new Built(part(0, 0, 0, onRoot, null), tubes);
        }
    }

    /** Draws it as posed. The parts themselves are empty: the tubes are drawn from here, so nothing that redraws the game's boxes its own way (Sodium) can lose them. */
    void draw(PoseStack.Pose at, VertexConsumer out, int light, int overlay, int color) {
        PoseStack pose = new PoseStack();
        pose.last().set(at);
        root().translateAndRotate(pose);
        limb(trunk, pose, out, light, overlay, color, head, null, armR, foreR, armL, foreL);
        limb(legR, pose, out, light, overlay, color, shinR, null);
        limb(legL, pose, out, light, overlay, color, shinL, null);
    }

    /** A part, then what hangs from it, in pairs: a child and that child's own child. */
    private void limb(ModelPart p, PoseStack pose, VertexConsumer out, int light, int overlay, int color, ModelPart... on) {
        pose.pushPose();
        p.translateAndRotate(pose);
        tubes.get(p).draw(pose.last(), out, light, overlay, color);
        for (int i = 0; i < on.length; i += 2) {
            if (on[i + 1] == null) limb(on[i], pose, out, light, overlay, color);
            else limb(on[i], pose, out, light, overlay, color, on[i + 1], null);
        }
        pose.popPose();
    }

    private static float odd(int variant, int k) {
        int h = (variant + 1) * 0x9E3779B9 + k * 0x85EBCA6B;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        return ((h ^ h >>> 13) & 1023) / 1023f;
    }

    /** How tall this one is, against the usual. */
    static float tall(int variant) {
        return .92f + .12f * odd(variant, 0);
    }

    @Override
    public void setupAnim(AnimationRenderState s) {
        super.setupAnim(s);
        root().getAllParts().forEach(ModelPart::resetPose);
        float t = s.ageInTicks + (s.seed & 255) * 11, stand = 1 - s.duck, rush = s.rush;
        float speed = Math.min(1, s.walkAnimationSpeed * 1.6f), step = s.walkAnimationPos * Mth.lerp(rush, .34f, .5f);
        float yaw = s.yRot * Mth.DEG_TO_RAD, pitch = s.xRot * Mth.DEG_TO_RAD, breath = Mth.sin(t * .045f);
        float reach = .9f + .2f * odd(s.variant, 1), tilt = (odd(s.variant, 2) - .5f) * .5f;

        // the legs: long slow steps; folded right up when it ducks
        float stride = Mth.lerp(rush, .42f, .8f) * speed * (1 - .55f * s.duck);
        float swing = Mth.cos(step) * stride;
        leg(legR, shinR, 1, swing, Math.max(0, Mth.sin(step)) * stride, s.duck, stand);
        leg(legL, shinL, -1, -swing, Math.max(0, -Mth.sin(step)) * stride, s.duck, stand);
        // the hips are as high as the straighter leg allows, so its points stay on the ground
        float high = Math.max(tip(legR, shinR), tip(legL, shinL)), hip = 24 - high;
        legR.y = legL.y = trunk.y = hip;

        trunk.xRot = .04f * breath * (1 - s.stare) + .1f * speed * (1 - rush) + .38f * rush * stand + 1.0f * s.duck;
        trunk.zRot = Mth.sin(step) * .05f * speed;
        trunk.yRot = Mth.cos(step) * .08f * speed;
        head.xRot = pitch * .8f - trunk.xRot * .9f;
        head.yRot = yaw * .8f;
        head.zRot = tilt * (.4f + .6f * (1 - rush)) + Math.signum(tilt) * .3f * s.stare + breath * .03f * (1 - s.stare);

        // the arms: hanging a little out from its sides, trailing as it glides; both out at you when it runs
        for (int k = 0; k < 2; k++) {
            ModelPart arm = k == 0 ? armR : armL, fore = k == 0 ? foreR : foreL;
            float out = k == 0 ? 1 : -1, wave = Mth.sin(t * .06f + k * 1.7f) * (1 - s.stare);
            float hangX = .55f * speed + Mth.cos(step + (k == 0 ? Mth.PI : 0)) * .16f * speed + wave * .03f, hangZ = .47f + .03f * wave;
            float grabX = -1.75f - .1f * k + Mth.sin(t * .23f + k * 2.1f) * .14f, grabZ = .22f;
            arm.xRot = Mth.lerp(Math.max(rush, s.duck), hangX, grabX - .75f * s.duck);
            arm.zRot = out * Mth.lerp(rush, hangZ, grabZ);
            fore.xRot = Mth.lerp(rush, -.12f - .1f * speed, -.35f + Mth.sin(t * .31f + k) * .12f);
            fore.zRot = out * Mth.lerp(rush, -.36f, -.12f);
            if (s.grab > 0) {
                float w = Mth.sin(t * .7f + k * 2) * .12f;
                arm.xRot = -1.15f + w;
                arm.zRot = out * 1.05f;
                fore.xRot = -1.0f - w;
                fore.zRot = -out * 1.0f;
            }
            arm.yScale = reach;
        }
        net.lal.backrooms.scare.client.Scares.bend(s, root());
    }

    private static void leg(ModelPart leg, ModelPart shin, float out, float swing, float lift, float duck, float stand) {
        leg.xRot = swing * (duck > 0 ? .8f : 1) - 1.25f * duck - lift * .5f;
        leg.zRot = out * .19f * stand + out * .22f * duck;
        shin.xRot = lift * 1.1f + 2.2f * duck;
        shin.zRot = -out * .05f;
    }

    /** How far below the hip the point of a leg is. */
    private static float tip(ModelPart leg, ModelPart shin) {
        return (THIGH * Mth.cos(leg.xRot) + SHIN * Mth.cos(leg.xRot + shin.xRot)) * Mth.cos(leg.zRot * .8f);
    }
}
