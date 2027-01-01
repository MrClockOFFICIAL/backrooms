package net.lal.backrooms.clock.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.TownPlan;
import net.lal.backrooms.clock.TownTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * What moves in the middle of the town and is too big or too smooth for blocks: the hands on the four faces, the wheels and the pendulum
 * behind them, the light that lies along the avenue each hand points down, and the tower itself seen from further off than the game draws.
 */
public final class TownSky {
    private TownSky() {}

    private static final int Y = TownPlan.Y, FACE = Y + 105, CLOCK = Y + 88;
    private static final int DAY = 0xF00000, LIT = 0xF000F0;

    /** The time shown, run smoothly between the server's ticks; and how it was a tick ago. */
    private static double now = -1, before;
    /** Set by the server's word in the thirteenth hour: how far it has got in ticks, or -1. */
    public static int thirteenth = -1;
    private static double race;
    private static long ticks;

    static Identifier tex(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/clock/" + n + ".png"); }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(TownSky::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(TownSky::submit);
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.level.dimension() != ClockDimension.KEY) { now = -1; thirteenth = -1; race = 0; TownMachines.tick(false);
        TownClocks.tick(false); return; }
        if (mc.isPaused()) { before = now; return; }
        ticks++;
        look(mc);
        TownMachines.tick(true);
        TownClocks.tick(true);
        double real = mc.level.getDefaultClockTime();
        if (now < 0 || Math.abs(real - now) > 40) before = now = real;
        else {
            before = now;
            now += TownTime.perTick();
            now += (real + .5 - now) * .08;
            if (now < before) now = before;
        }
        if (thirteenth >= 0) race += .05;
        else race = 0;
    }

    static double time(float pt) { return before + (now - before) * pt; }

    /** Where the minute hand points, 0 to 12 round the dial. */
    public static double minute(double time) { return (Math.floorMod((long) Math.floor(time) + 6000, 1000L) + time - Math.floor(time)) / 1000.0 * 12 + race; }

    public static double hour(double time) { return ((time + 6000) % 12000 + 12000) % 12000 / 1000.0; }

    /** How brightly an avenue is lit by a hand pointing at {@code dial}. */
    public static double lit(double dial, int avenue, double soft) {
        double off = Math.abs(((dial - avenue) % 12 + 18) % 12 - 6);
        return Math.max(0, Math.min(1, 1.5 - off * soft));
    }

    private static void submit(LevelRenderContext c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || now < 0 || mc.level.dimension() != ClockDimension.KEY) return;
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double t = before + (now - before) * pt, m = minute(t), h = hour(t);
        Vec3 cam = c.levelState().cameraRenderState.pos;
        double far = Math.hypot(cam.x, cam.z), see = mc.options.getEffectiveRenderDistance() * 16;
        PoseStack pose = c.poseStack();
        SubmitNodeCollector out = c.submitNodeCollector();
        double hr = TownTime.hour((long) t);
        boolean dark = hr < 6.2 || hr > 18.4;
        boolean near = far < see - 24;
        if (cam.y > Y - 12 || near) {
            float s = near ? 1 : (float) Math.min(1, see * .8 / far);
            pose.pushPose();
            pose.scale(s, s, s);
            pose.translate(-cam.x, -cam.y, -cam.z);
            if (!near) distant(pose, out);
            for (int k = 0; k < 4; k++) face(pose, out, k, m, h, dark, near);
            if (near && far < 90) works(pose, out, (ticks + pt) / 20.0, m);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        TownClocks.draw(pose, out, t, cam);
        pose.popPose();
        if (cam.y > Y - 3) {
            pose.pushPose();
            pose.translate(-cam.x, -cam.y, -cam.z);
            for (int k = 0; k < 12; k++) {
                double a = lit(m, k, 1.6), b = lit(h, k, 2);
                double strong = dark ? .6 : .3;
                if (a > .02) beam(pose, out, k, 5, 72, 604, (float) (a * strong), 7, cam, see);
                if (b > .02) beam(pose, out, k, 11, 72, 440, (float) (b * strong), 4, cam, see);
            }
            lamps(pose, out, m, h, dark, cam);
            pose.popPose();
        }
    }

    /** The street lamps, all at one height: the ones along a lit avenue burn brighter while the hand is over them. */
    private static java.util.List<net.minecraft.core.BlockPos> lamps = new java.util.ArrayList<>(), found = new java.util.ArrayList<>();
    private static net.minecraft.core.BlockPos mid = net.minecraft.core.BlockPos.ZERO;
    private static int row;

    private static void look(Minecraft mc) {
        if (mc.player == null) return;
        if (row == 0) mid = mc.player.blockPosition();
        net.minecraft.core.BlockPos.MutableBlockPos b = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int k = 0; k < 6; k++, row++) for (int z = -72; z <= 72; z++)
            if (mc.level.getBlockState(b.set(mid.getX() + row - 72, Y + 3, mid.getZ() + z)).getBlock() instanceof net.lal.backrooms.clock.TownBlocks.Lamp) found.add(b.immutable());
        if (row > 144) { row = 0; lamps = found; found = new java.util.ArrayList<>(); }
    }

    private static void lamps(PoseStack pose, SubmitNodeCollector out, double minute, double hour, boolean dark, Vec3 cam) {
        for (net.minecraft.core.BlockPos b : lamps) {
            double x = b.getX() + .5, z = b.getZ() + .5;
            int k = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(x, -z)) / 30), 12);
            double a = Math.toRadians(k * 30), aside = Math.abs(x * Math.cos(a) + z * Math.sin(a));
            double lit = aside > 16 ? 0 : Math.max(lit(minute, k, 1.6), lit(hour, k, 2));
            if (lit < .02) continue;
            float size = (float) (1 + .8 * lit);
            int c = tint((float) (lit * (dark ? .75 : .4)));
            pose.pushPose();
            pose.translate(x, b.getY() + .5, z);
            pose.mulPose(new Matrix4f().rotationY((float) Math.atan2(cam.x - x, cam.z - z)));
            out.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(tex("halo")), (p, vc) -> quad(vc, p.pose(), -size, -size, size, size, .5f, 0, 0, 1, 1, c, LIT));
            pose.popPose();
        }
    }

    // ------------------------------------------------------------------ the faces

    private static void face(PoseStack pose, SubmitNodeCollector out, int side, double minute, double hour, boolean dark, boolean near) {
        pose.pushPose();
        pose.translate(.5, FACE + .5, .5);
        pose.mulPose(new Matrix4f().rotationY((float) (Math.PI * (1 - side * .5))));
        int light = dark ? LIT : DAY;
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("dial")), (p, vc) -> quad(vc, p.pose(), -10, -10, 10, 10, 13.55f, 0, 0, 1, 1, 0xFFFFFFFF, light));
        // the same marks from behind, through the glass
        if (near) out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("dial")), (p, vc) -> quad(vc, p.pose(), 10, -10, -10, 10, 12.45f, 1, 0, 0, 1, 0xFF9A9286, light));
        hand(pose, out, hour * 30, 5.8f, .62f, 13.75f, true);
        hand(pose, out, minute * 30, 8.9f, .38f, 14.1f, false);
        if (TownMachines.mended) hand(pose, out, (Math.floorMod(ticks, 1200) / 20) * 6, 9.3f, .16f, 14.45f, false);
        pose.popPose();
    }

    private static void hand(PoseStack pose, SubmitNodeCollector out, double degrees, float len, float wide, float z, boolean spade) {
        pose.pushPose();
        pose.mulPose(new Matrix4f().rotationZ((float) -Math.toRadians(degrees)));
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("metal")), (p, vc) -> {
            Matrix4f m = p.pose();
            box(vc, m, -wide / 2, -1.8f, z, wide / 2, len, z + .3f, 0, 0, .5f, 1, DAY);
            box(vc, m, -wide, -2.4f, z, wide, -1.3f, z + .3f, 0, 0, .5f, 1, DAY);
            if (spade) box(vc, m, -.8f, len - 2.2f, z, .8f, len - .9f, z + .3f, 0, 0, .5f, 1, DAY);
            box(vc, m, -.7f, -.7f, z, .7f, .7f, z + .45f, .5f, 0, 1, 1, DAY);
        });
        pose.popPose();
    }

    // ------------------------------------------------------------------ behind them

    /** x, y, z, how big, turns a minute, and whether it lies across the pendulum's swing. */
    private static final float[][] WHEELS = {
            {-3.5f, Y + 24, -6, 4, 1.5f}, {3.4f, Y + 27, -6.4f, 3.2f, -1.9f}, {3.6f, Y + 38, 6, 4.4f, 1.2f}, {-3.6f, Y + 41, 6.4f, 3, -1.8f}, {-2, Y + 54, -6, 5, .8f}, {4.6f, Y + 58, -6.4f, 2.8f, -1.4f}, {0, Y + 68, 6, 5, 1},
            {0, CLOCK + 6, 0, 4.4f, 2}, {0, CLOCK + 12.6f, .5f, 3, -2.9f}, {0, FACE + .5f, 0, 3.2f, 1.2f}, {2.6f, FACE + 5, .5f, 2.2f, -1.7f}, {-2.4f, FACE + 4.6f, .5f, 2, -1.9f}, {0, FACE + 12, 0, 3.6f, 3}};

    private static void works(PoseStack pose, SubmitNodeCollector out, double seconds, double minute) {
        double run = thirteenth >= 0 ? 6 : 1;
        for (float[] w : WHEELS) {
            pose.pushPose();
            pose.translate(w[0] + .5, w[1], w[2] + .5);
            pose.mulPose(new Matrix4f().rotationZ((float) (seconds * w[4] * run * Math.PI / 30 * 3 % (Math.PI * 2))));
            pose.scale(w[3], w[3], 1);
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("wheel")), (p, vc) -> {
                for (int k = -2; k <= 2; k++) {
                    int shade = Math.abs(k) == 2 ? 0xFFFFFFFF : 0xFF8A7A5C;
                    quad(vc, p.pose(), -1, -1, 1, 1, k * .11f, 0, 0, 1, 1, shade, 0x900060);
                    quad(vc, p.pose(), 1, -1, -1, 1, k * .11f - .02f, 1, 0, 0, 1, shade, 0x900060);
                }
            });
            pose.popPose();
        }
        // the axles out to the four faces
        pose.pushPose();
        pose.translate(.5, FACE + .5, .5);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("metal")), (p, vc) -> {
            box(vc, p.pose(), -13.4f, -.18f, -.18f, 13.4f, .18f, .18f, .5f, 0, 1, 1, 0x900060);
            box(vc, p.pose(), -.18f, -.18f, -13.4f, .18f, .18f, 13.4f, .5f, 0, 1, 1, 0x900060);
            box(vc, p.pose(), -.2f, -20, -.2f, .2f, 14, .2f, .5f, 0, 1, 1, 0x900060);
        });
        pose.popPose();
        // the pendulum: four seconds to each side
        pose.pushPose();
        pose.translate(.5, CLOCK - 3, .5);
        double swing = thirteenth >= 0 ? .02 * Math.sin(seconds * 9) : .075 * Math.sin(seconds * Math.PI / 4);
        pose.mulPose(new Matrix4f().rotationZ((float) swing));
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("metal")), (p, vc) -> {
            box(vc, p.pose(), -.22f, -68, -.12f, .22f, 0, .12f, .5f, 0, 1, 1, 0x900060);
            for (int k = 0; k < 7; k++) {
                float r = 3.1f, a = -r + k * r * 2 / 7, b = a + r * 2 / 7, w = (float) Math.sqrt(r * r - Math.pow((a + b) / 2, 2));
                box(vc, p.pose(), -w, -68 + a, -.5f, w, -68 + b, .5f, .5f, 0, 1, 1, 0xA00070);
            }
        });
        pose.popPose();
    }

    // ------------------------------------------------------------------ from far off, and along the ground

    private static void distant(PoseStack pose, SubmitNodeCollector out) {
        for (int k = 0; k < 4; k++) {
            pose.pushPose();
            pose.translate(.5, Y, .5);
            pose.mulPose(new Matrix4f().rotationY((float) (Math.PI / 2 * k)));
            out.submitCustomGeometry(pose, RenderTypes.entityCutout(tex("tower_far")), (p, vc) -> quad(vc, p.pose(), -16.5f, 0, 16.5f, 176, 13.4f, 0, 0, 1, 1, 0xFFFFFFFF, DAY));
            pose.popPose();
        }
    }

    private static void beam(PoseStack pose, SubmitNodeCollector out, int avenue, float wide, float from, float to, float strong, float high, Vec3 cam, double see) {
        double a = Math.toRadians(avenue * 30), dx = Math.sin(a), dz = -Math.cos(a), px = -dz, pz = dx;
        double along = cam.x * dx + cam.z * dz, aside = Math.abs(cam.x * px + cam.z * pz);
        if (aside > see) return;
        float s0 = (float) Math.max(from, along - see), s1 = (float) Math.min(to, along + see);
        if (s1 - s0 < 1) return;
        RenderType flat = RenderTypes.entityTranslucentEmissive(tex("light")), up = RenderTypes.entityTranslucentEmissive(tex("light_up"));
        float w = wide / 2;
        out.submitCustomGeometry(pose, flat, (p, vc) -> {
            for (float s = s0; s < s1; s += 16) {
                float e = Math.min(s1, s + 16), y = Y + .035f + wide * .001f;
                int c0 = tint(strong * fade(s, from, to)), c1 = tint(strong * fade(e, from, to));
                corner(vc, p.pose(), dx * s - px * w, y, dz * s - pz * w, 0, 0, c0);
                corner(vc, p.pose(), dx * s + px * w, y, dz * s + pz * w, 1, 0, c0);
                corner(vc, p.pose(), dx * e + px * w, y, dz * e + pz * w, 1, 1, c1);
                corner(vc, p.pose(), dx * e - px * w, y, dz * e - pz * w, 0, 1, c1);
            }
        });
        out.submitCustomGeometry(pose, up, (p, vc) -> {
            for (float s = s0; s < s1; s += 16) {
                float e = Math.min(s1, s + 16);
                int c0 = tint(strong * .3f * fade(s, from, to)), c1 = tint(strong * .3f * fade(e, from, to));
                for (int back = 0; back < 2; back++) {
                    float f = back == 0 ? s : e, g = back == 0 ? e : s;
                    int cf = back == 0 ? c0 : c1, cg = back == 0 ? c1 : c0;
                    corner(vc, p.pose(), dx * f, Y, dz * f, 0, 1, cf);
                    corner(vc, p.pose(), dx * g, Y, dz * g, 1, 1, cg);
                    corner(vc, p.pose(), dx * g, Y + high, dz * g, 1, 0, cg);
                    corner(vc, p.pose(), dx * f, Y + high, dz * f, 0, 0, cf);
                }
            }
        });
    }

    private static float fade(float s, float from, float to) { return Math.max(0, Math.min(1, Math.min((s - from) / 12, (to - s) / 40))); }

    private static int tint(float a) { return Math.round(Math.max(0, Math.min(1, a)) * 255) << 24 | (thirteenth >= 0 ? 0xC8CED2 : 0xFFFFFF); }

    // ------------------------------------------------------------------ corners

    private static void corner(VertexConsumer vc, Matrix4f m, double x, double y, double z, float u, float v, int c) { at(vc, m, (float) x, (float) y, (float) z, u, v, c, LIT); }

    private static void at(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, int c, int light) {
        Vector3f p = m.transformPosition(x, y, z, new Vector3f());
        vc.addVertex(p.x, p.y, p.z, c, u, v, OverlayTexture.NO_OVERLAY, light, 0, 1, 0);
    }

    static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float z, float u0, float v0, float u1, float v1, int c, int light) {
        at(vc, m, x0, y0, z, u0, v1, c, light);
        at(vc, m, x1, y0, z, u1, v1, c, light);
        at(vc, m, x1, y1, z, u1, v0, c, light);
        at(vc, m, x0, y1, z, u0, v0, c, light);
    }

    private static void box(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1, int light) {
        float[][] q = {{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, {x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, {x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}, {x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0},
                {x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0}, {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}};
        int[] shade = {0xFFE8E8E8, 0xFFE8E8E8, 0xFFB4B4B4, 0xFFB4B4B4, 0xFFFFFFFF, 0xFF808080};
        for (int k = 0; k < 6; k++) {
            float[] a = q[k];
            at(vc, m, a[0], a[1], a[2], u0, v1, shade[k], light);
            at(vc, m, a[3], a[4], a[5], u1, v1, shade[k], light);
            at(vc, m, a[6], a[7], a[8], u1, v0, shade[k], light);
            at(vc, m, a[9], a[10], a[11], u0, v0, shade[k], light);
        }
    }
}
