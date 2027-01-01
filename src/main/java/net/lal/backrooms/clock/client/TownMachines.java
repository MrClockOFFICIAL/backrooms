package net.lal.backrooms.clock.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.TownPlan;
import net.lal.backrooms.clock.TownThirteen;
import net.lal.backrooms.clock.TownWorks;
import net.lal.backrooms.clock.TownWorks.Wheel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;

/** The Works, drawn: every wheel as big and at the same angle as the server thinks it is, the axles, and the mainspring. And the grey of the thirteenth hour. */
public final class TownMachines {
    private TownMachines() {}

    private static final int DIM = 0x80;
    /** How the server says it is: ticks left of the hour (-1: it isn't), how long it is, how much faster the machines go in it; and whether the tower has its second hand. */
    public static int left = -1, whole = 1;
    static double rush = 2.5;
    public static boolean mended;
    /** 0 to 1: how far the grey has come. */
    private static float grey, greyO;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(TownThirteen.Word.TYPE, (w, c) -> {
            left = w.left();
            whole = Math.max(1, w.whole());
            rush = w.rush();
            mended = w.mended();
            TownSky.thirteenth = left < 0 ? -1 : whole - left;
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(TownMachines::submit);
        Tear.init();
    }

    /** Once a tick, from {@link TownSky}. */
    static void tick(boolean here) {
        greyO = grey;
        if (!here) { left = -1; grey = 0; return; }
        if (left > 0) { left--; TownSky.thirteenth = whole - left; }
        grey += ((left >= 0 ? 1 : 0) - grey) * .06f;
    }

    static Identifier tex(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/clock/" + n + ".png"); }

    // ------------------------------------------------------------------ the grey

    private static boolean here() { Minecraft mc = Minecraft.getInstance(); return mc.level != null && mc.level.dimension() == ClockDimension.KEY; }

    /** Everything the sky does is wrung out of it: no stars, no blue, a flat light from nowhere. */
    @SuppressWarnings("unchecked")
    public static <V> V attribute(EnvironmentAttribute<V> a, V v) {
        float k = grey;
        if (k < .01f || !here()) return v;
        if (a == EnvironmentAttributes.SKY_COLOR) return (V) mix((Vector3fc) v, .30f, .31f, .32f, k);
        if (a == EnvironmentAttributes.FOG_COLOR) return (V) mix((Vector3fc) v, .36f, .37f, .38f, k);
        if (a == EnvironmentAttributes.SKY_LIGHT_COLOR) return (V) mix((Vector3fc) v, .86f, .88f, .90f, k);
        if (a == EnvironmentAttributes.AMBIENT_LIGHT_COLOR) return (V) mix((Vector3fc) v, .10f, .10f, .105f, k);
        if (a == EnvironmentAttributes.BLOCK_LIGHT_TINT) return (V) mix((Vector3fc) v, .8f, .8f, .8f, k);
        if (a == EnvironmentAttributes.SKY_LIGHT_FACTOR) return (V) (Float) ((Float) v + (.42f - (Float) v) * k);
        if (a == EnvironmentAttributes.MOON_ANGLE) return k > .3f ? (V) (Float) 180f : v;                     // there is another moon now
        if (a == EnvironmentAttributes.STAR_BRIGHTNESS) return (V) (Float) ((Float) v * (1 - k));
        if (a == EnvironmentAttributes.SUNRISE_SUNSET_COLOR || a == EnvironmentAttributes.CLOUD_COLOR) { Vector4fc c = (Vector4fc) v; return (V) new Vector4f(c.x(), c.y(), c.z(), c.w() * (1 - k)); }
        return v;
    }

    private static Vector3fc mix(Vector3fc v, float r, float g, float b, float k) { return new Vector3f(v.x() + (r - v.x()) * k, v.y() + (g - v.y()) * k, v.z() + (b - v.z()) * k); }

    public static void fog(FogData d) {
        Minecraft mc = Minecraft.getInstance();
        if (!here() || mc.player == null) return;
        double y = mc.gameRenderer.mainCamera().position().y;
        if (y < TownPlan.G - 1) {                                                             // under the street there's no sky to fade into
            float k = (float) Math.min(1, (TownPlan.G - 1 - y) / 6);
            float r = y < 110 ? .075f : .06f, g = y < 110 ? .06f : .065f, b = y < 110 ? .045f : .07f;
            d.color.set(d.color.x + (r - d.color.x) * k, d.color.y + (g - d.color.y) * k, d.color.z + (b - d.color.z) * k, d.color.w);
            d.environmentalStart = Math.min(d.environmentalStart, 200 - 194 * k);
            d.environmentalEnd = Math.min(d.environmentalEnd, 460 - (y < 110 ? 350 : 390) * k);
        } else if (grey > .01f) {
            d.environmentalStart *= 1 - grey * .9f;
            d.environmentalEnd = Math.min(d.environmentalEnd, 460 - 330 * grey);
        }
    }

    // ------------------------------------------------------------------ what turns

    /** The machines' time, the same as {@link TownWorks#time} says. */
    static double time(float pt) { return left < 0 ? TownSky.time(pt) : TownWorks.time(18000, 0, 0) + (whole - left + pt) * net.lal.backrooms.clock.TownTime.perTick() * rush; }

    private static void submit(LevelRenderContext c) {
        if (!here()) return;
        Minecraft mc = Minecraft.getInstance();
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 cam = c.levelState().cameraRenderState.pos;
        PoseStack pose = c.poseStack();
        SubmitNodeCollector out = c.submitNodeCollector();
        float g = greyO + (grey - greyO) * pt;
        if (g > .02f && cam.y > TownPlan.G - 1) moon(pose, out, g);
        if (cam.y > 112) return;
        double t = time(pt), see = Math.min(120, mc.options.getEffectiveRenderDistance() * 16);
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        for (Wheel w : TownWorks.machines(cam.x, cam.z, see - 22)) if (cam.distanceToSqr(w.x(), w.y(), w.z()) < see * see) wheel(pose, out, w, t);
        for (int k = 0; k < 12; k++) axle(pose, out, k, t, cam, see);
        if (Math.hypot(cam.x, cam.z) < see) spring(pose, out, t);
        pose.popPose();
    }

    private static void moon(PoseStack pose, SubmitNodeCollector out, float k) {
        int a = Math.round(k * 235) << 24;
        pose.pushPose();
        pose.mulPose(new Matrix4f().rotationX((float) Math.toRadians(58)));
        pose.translate(0, 0, -110);
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(tex("moon_face")), (p, vc) -> flat(vc, p.pose(), -24, -24, 24, 24, 0, a | 0xE4E8EA));
        for (int h = 0; h < 2 && k > .4f; h++) {
            pose.pushPose();
            pose.mulPose(new Matrix4f().rotationZ((float) -((whole - left) * (h == 0 ? .021 : .25) % (Math.PI * 2))));
            float len = h == 0 ? 10 : 16, w = h == 0 ? .9f : .6f, z = .4f + h * .3f;
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("metal")), (p, vc) -> flat(vc, p.pose(), -w, -3, w, len, z, 0xFF17181A));
            pose.popPose();
        }
        pose.popPose();
    }

    private static void flat(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float z, int c) {
        v(vc, m, x0, y0, z, 0, 1, c, 0xF000F0);
        v(vc, m, x1, y0, z, 1, 1, c, 0xF000F0);
        v(vc, m, x1, y1, z, 1, 0, c, 0xF000F0);
        v(vc, m, x0, y1, z, 0, 0, c, 0xF000F0);
    }

    private static void wheel(PoseStack pose, SubmitNodeCollector out, Wheel w, double time) {
        pose.pushPose();
        pose.translate(w.x(), w.y(), w.z());
        pose.mulPose(w.flat() ? new Matrix4f().rotationX((float) Math.PI / 2) : new Matrix4f().rotationY((float) -Math.toRadians(w.yaw())));
        double a = w.angle(time);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("metal")), (p, vc) -> gear(vc, p.pose(), w, a));
        pose.popPose();
    }

    /** A ring with teeth on it, five spokes and a boss, all as thick as they look. */
    static void gear(VertexConsumer vc, Matrix4f m, Wheel w, double a) {
        int each = Math.max(2, Math.round(28f / w.teeth()));
        double step = Math.PI * 2 / w.teeth(), in = w.root() * .74;
        float z = w.thick() / 2;
        for (int i = 0; i < w.teeth(); i++) {
            double c = a + i * step, half = step * w.broad() / 2;
            int cuts = Math.max(1, (int) Math.ceil(half * 2 / .16));                                    // a broad tooth follows the round of the wheel
            double lip = w.tip() - Math.min(.35, (w.tip() - w.root()) * .3);
            for (int k = 0; k < cuts; k++) {
                double e0 = c - half + half * 2 * k / cuts, e1 = c - half + half * 2 * (k + 1) / cuts;
                band(vc, m, e0, e1, in, w.root(), z, worn(i * 31 + k, 0xFFDCD2BA), false);
                band(vc, m, e0, e1, w.root(), lip, z, worn(i * 17 + k, 0xFFEDE6D4), false);
                band(vc, m, e0, e1, lip, w.tip(), z, 0xFFFFFFFF, false);                              // rubbed bright where it meets the next
            }
            for (int e = -1; e <= 1; e += 2) {
                double q = c + half * e, sn = Math.sin(q), cs = Math.cos(q), r0 = w.root(), r1 = w.tip();
                if (e < 0) quad(vc, m, sn * r1, cs * r1, z, sn * r1, cs * r1, -z, sn * r0, cs * r0, -z, sn * r0, cs * r0, z, 0xFFB8B0A0);
                else quad(vc, m, sn * r0, cs * r0, z, sn * r0, cs * r0, -z, sn * r1, cs * r1, -z, sn * r1, cs * r1, z, 0xFFB8B0A0);
            }
            double q0 = c + half, q1 = c + step - half;
            int n = Math.max(1, each - 1);
            for (int k = 0; k < n; k++) band(vc, m, q0 + (q1 - q0) * k / n, q0 + (q1 - q0) * (k + 1) / n, in, w.root(), z, worn(i * 7 + k, 0xFFD2C8B0), false);
            double rv = c + step / 2, rr = (in + w.root()) / 2, bolt = Math.min(.22, (w.root() - in) * .16);                                     // a bolt between every two teeth
            for (int e = -1; e <= 1; e += 2) { double bx = Math.sin(rv) * rr, by = Math.cos(rv) * rr, bz = e * (z + .04); double g = bolt * e; quad(vc, m, bx - g, by - bolt, bz, bx + g, by - bolt, bz, bx + g, by + bolt, bz, bx - g, by + bolt, bz, 0xFF6E6656); }
        }
        int spokes = w.root() > 6 ? 6 : 5;
        double boss = w.root() * .2;
        for (int i = 0; i < spokes; i++) {
            double c = a + i * Math.PI * 2 / spokes, wide = w.root() * .055;
            double sx = Math.sin(c), sy = Math.cos(c), px = sy * wide, py = -sx * wide;
            float s = z * .6f;
            quad(vc, m, sx * boss - px, sy * boss - py, s, sx * in - px, sy * in - py, s, sx * in + px, sy * in + py, s, sx * boss + px, sy * boss + py, s, 0xFFC9C2B0);
            quad(vc, m, sx * boss + px, sy * boss + py, -s, sx * in + px, sy * in + py, -s, sx * in - px, sy * in - py, -s, sx * boss - px, sy * boss - py, -s, 0xFFC9C2B0);
            for (int e = -1; e <= 1; e += 2) {
                double ox = px * e, oy = py * e;
                quad(vc, m, sx * boss + ox, sy * boss + oy, e * s, sx * in + ox, sy * in + oy, e * s, sx * in + ox, sy * in + oy, -e * s, sx * boss + ox, sy * boss + oy, -e * s, 0xFF8E8878);
            }
        }
        for (int k = 0; k < 10; k++) band(vc, m, a + k * Math.PI / 5, a + (k + 1) * Math.PI / 5, 0, boss * 1.35, z * 1.35f, 0xFFB9A46E, false);
    }

    /** The same metal, but no two pieces of it quite the same: some greased, some rubbed. */
    private static int worn(int i, int c) { return dim(c, .8 + .2 * net.minecraft.util.Mth.frac((float) (Math.sin(i * 12.9898) * 43758.547))); }

    /** A piece of a ring between two angles: its two faces, its outer edge, its inner one, and, for a tooth, its ends. */
    private static void band(VertexConsumer vc, Matrix4f m, double q0, double q1, double in, double out, float z, int c, boolean ends) {
        double s0 = Math.sin(q0), c0 = Math.cos(q0), s1 = Math.sin(q1), c1 = Math.cos(q1);
        quad(vc, m, s1 * in, c1 * in, z, s1 * out, c1 * out, z, s0 * out, c0 * out, z, s0 * in, c0 * in, z, c);
        quad(vc, m, s0 * in, c0 * in, -z, s0 * out, c0 * out, -z, s1 * out, c1 * out, -z, s1 * in, c1 * in, -z, c);
        int dark = dim(c, .72), darker = dim(c, .5);
        quad(vc, m, s1 * out, c1 * out, z, s1 * out, c1 * out, -z, s0 * out, c0 * out, -z, s0 * out, c0 * out, z, dark);
        if (in > 0) quad(vc, m, s0 * in, c0 * in, z, s0 * in, c0 * in, -z, s1 * in, c1 * in, -z, s1 * in, c1 * in, z, darker);
        if (!ends) return;
        quad(vc, m, s0 * out, c0 * out, z, s0 * out, c0 * out, -z, s0 * in, c0 * in, -z, s0 * in, c0 * in, z, dark);
        quad(vc, m, s1 * in, c1 * in, z, s1 * in, c1 * in, -z, s1 * out, c1 * out, -z, s1 * out, c1 * out, z, dark);
    }

    private static int dim(int c, double k) { return c & 0xFF000000 | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }

    private static void axle(PoseStack pose, SubmitNodeCollector out, int k, double t, Vec3 cam, double see) {
        double a = Math.toRadians(k * 30), dx = Math.sin(a), dz = -Math.cos(a), along = cam.x * dx + cam.z * dz;
        if (Math.abs(cam.x * -dz + cam.z * dx) > see) return;
        double s0 = Math.max(4, along - see), s1 = Math.min(602, along + see);
        if (s1 - s0 < 1) return;
        pose.pushPose();
        pose.translate(0, TownWorks.WALK + 5.3, 0);
        pose.mulPose(new Matrix4f().rotationY((float) -a));
        pose.mulPose(new Matrix4f().rotationZ((float) (t / 90 * Math.PI * 2 % (Math.PI * 2))));
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("metal")), (p, vc) -> {
            for (double s = Math.floor(s0 / 8) * 8; s < s1; s += 8) {
                float z0 = (float) -Math.max(s0, s), z1 = (float) -Math.min(s1, s + 8);
                boolean sleeve = Math.floorMod((long) (s / 8), 4) == 0;
                rod(vc, p.pose(), z0, z1, .34, 0xFFB8B2A6);
                if (sleeve) rod(vc, p.pose(), z0 - .1f, z0 - .9f, .56, 0xFFC8A65A);
            }
        });
        pose.popPose();
    }

    /** Eight-sided, lying along z from {@code z0} down to {@code z1}. */
    private static void rod(VertexConsumer vc, Matrix4f m, float z0, float z1, double r, int c) {
        for (int i = 0; i < 8; i++) {
            double q0 = i * Math.PI / 4, q1 = q0 + Math.PI / 4;
            int s = dim(c, i % 2 == 0 ? 1 : .8);
            quad(vc, m, Math.sin(q0) * r, Math.cos(q0) * r, z0, Math.sin(q0) * r, Math.cos(q0) * r, z1, Math.sin(q1) * r, Math.cos(q1) * r, z1, Math.sin(q1) * r, Math.cos(q1) * r, z0, s);
            quad(vc, m, 0, 0, z0, Math.sin(q0) * r, Math.cos(q0) * r, z0, Math.sin(q1) * r, Math.cos(q1) * r, z0, 0, 0, z0, s);
        }
    }

    private static final Wheel CROWN = new Wheel(0, TownWorks.WALK + 3.4, 0, 0, true, 4.6f, 5.4f, 24, .5f, 540, .9f, false), GREAT = new Wheel(0, TownWorks.SPRING + 13, 0, 0, true, 12, 13.2f, 48, .5f, 1080, 1.4f, false);

    /** The mainspring: seven turns of steel as high as a house, breathing in and out with the escapement, wound on the arbor that goes all the way up. */
    private static void spring(PoseStack pose, SubmitNodeCollector out, double t) {
        wheel(pose, out, CROWN, t);
        wheel(pose, out, GREAT, t);
        pose.pushPose();
        pose.mulPose(new Matrix4f().rotationX((float) Math.PI / 2));
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("metal")), (p, vc) -> { for (int y = TownWorks.SPRING; y < 108; y += 8) rod(vc, p.pose(), -y, -y - 8, 1.1, 0xFFB8B2A6); });
        pose.popPose();
        double breath = .5 + .5 * Math.sin(t / 27 * Math.PI * 2), turns = 7, power = .82 + breath * .3;
        float y0 = TownWorks.SPRING + .15f, y1 = y0 + 6.5f;
        pose.pushPose();
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("steel")), (p, vc) -> {
            int n = 190;
            double[] o = null;
            for (int i = 0; i <= n; i++) {
                double s = i / (double) n, r = 1.2 + 14.6 * Math.pow(s, power), q = (s - 1) * turns * Math.PI * 2, x = Math.sin(q) * r, z = Math.cos(q) * r, x2 = Math.sin(q) * (r + .22), z2 = Math.cos(q) * (r + .22);
                if (o != null) {
                    int c = dim(0xFFFFFFFF, .72 + .28 * Math.sin(q * 2 + .6));
                    both(vc, p.pose(), o[0], y0, o[1], x, y0, z, x, y1, z, o[0], y1, o[1], c);
                    both(vc, p.pose(), o[2], y0, o[3], x2, y0, z2, x2, y1, z2, o[2], y1, o[3], c);
                    both(vc, p.pose(), o[0], y1, o[1], x, y1, z, x2, y1, z2, o[2], y1, o[3], 0xFFFFFFFF);
                }
                o = new double[]{x, z, x2, z2};
            }
        });
        pose.popPose();
    }

    private static void both(VertexConsumer vc, Matrix4f m, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, int c) {
        quad(vc, m, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, c);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, int c) {
        v(vc, m, x0, y0, z0, .52f, .98f, c, DIM);
        v(vc, m, x1, y1, z1, .98f, .98f, c, DIM);
        v(vc, m, x2, y2, z2, .98f, .02f, c, DIM);
        v(vc, m, x3, y3, z3, .52f, .02f, c, DIM);
    }

    private static void v(VertexConsumer vc, Matrix4f m, double x, double y, double z, float u, float w, int c, int light) {
        Vector3f p = m.transformPosition((float) x, (float) y, (float) z, new Vector3f());
        vc.addVertex(p.x, p.y, p.z, c, u, w, OverlayTexture.NO_OVERLAY, light, 0, 1, 0);
    }
}
