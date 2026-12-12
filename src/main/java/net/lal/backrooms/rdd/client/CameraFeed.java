package net.lal.backrooms.rdd.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.MomoApparition;
import net.lal.backrooms.momo.mind.client.PerceptionClient;
import net.lal.backrooms.rdd.Cameras;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * A security camera's live picture: worked out here, from the world as this client has it, a ray for every pixel of a coarse
 * black-and-white image (what the ray hits, how far, which way the surface faces, how lit it is), redone a few times a second.
 * People show as grey figures, and she shows as a black one. Grain, a rolling bar, and, when something's wrong, much worse.
 */
public final class CameraFeed {
    private CameraFeed() {}

    public static final int W = 72, H = 44;
    static final float FOV = 70;

    static final class Frame {
        final float[] lum = new float[W * H];
        long at = -1000;
        int figures, her;
    }

    static final Map<Long, Frame> FRAMES = new HashMap<>();
    /** Test hooks: frames worked out, and how many of her pixels the last one had. */
    public static int framesRendered, lastHerPixels, lastFigurePixels;

    /** A camera's current picture (worked out again if it's old). */
    static Frame frame(ClientLevel L, BlockPos pos, long time) {
        Frame f = FRAMES.computeIfAbsent(pos.asLong(), k -> new Frame());
        if (time - f.at < 4) return f;
        f.at = time;
        if (!(L.getBlockEntity(pos) instanceof Cameras.CameraEntity cam)) {
            java.util.Arrays.fill(f.lum, -1);
            return f;
        }
        float[] aim = aim(cam, L, time);
        render(L, cam.eye(), aim[0], aim[1], f, cam.getBlockPos());
        return f;
    }

    /** Where this camera is pointing as drawn (turning smoothly toward where it wants to). */
    public static float[] aim(Cameras.CameraEntity cam, ClientLevel L, long time) {
        float[] want = cam.aim(time, L::getEntity);
        if (Float.isNaN(cam.shownYaw)) {
            cam.shownYaw = want[0];
            cam.shownPitch = want[1];
        } else if (time != cam.shownAt) {
            float step = 4f * Math.min(20, time - cam.shownAt);
            cam.shownYaw += Math.clamp(Mth.wrapDegrees(want[0] - cam.shownYaw), -step, step);
            cam.shownPitch += Math.clamp(want[1] - cam.shownPitch, -step, step);
        }
        cam.shownAt = time;
        return new float[]{cam.shownYaw, cam.shownPitch};
    }

    static void render(ClientLevel L, Vec3 eye, float yaw, float pitch, Frame f, BlockPos camPos) {
        framesRendered++;
        Vec3 fwd = Vec3.directionFromRotation(pitch, yaw);
        Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = right.cross(fwd).normalize();
        double tanH = Math.tan(Math.toRadians(FOV / 2)), tanV = tanH * H / W;
        AABB around = new AABB(eye, eye).inflate(Cameras.SIGHT * 1.25);
        List<Entity> ents = L.getEntities((Entity) null, around, e -> e instanceof LivingEntity && !e.isSpectator());
        // her, standing where she isn't, on this feed only
        AABB ghost = PerceptionClient.surveilledAt(camPos);
        int her = 0, figs = 0;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                double sx = (2 * (x + 0.5) / W - 1) * tanH, sy = (1 - 2 * (y + 0.5) / H) * tanV;
                Vec3 dir = fwd.add(right.scale(sx)).add(up.scale(sy)).normalize();
                Vec3 end = eye.add(dir.scale(Cameras.SIGHT * 1.25));
                BlockHitResult hit = L.clip(new ClipContext(eye, end, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
                double dist = hit.getType() == HitResult.Type.MISS ? Cameras.SIGHT : hit.getLocation().distanceTo(eye);
                float lum;
                if (hit.getType() == HitResult.Type.MISS) lum = 0.02f;
                else {
                    BlockPos lp = hit.getBlockPos().relative(hit.getDirection());
                    int light = Math.max(L.getBrightness(LightLayer.BLOCK, lp), L.getBrightness(LightLayer.SKY, lp) - L.getSkyDarken());
                    Direction face = hit.getDirection();
                    float shade = face == Direction.UP ? 1f : face == Direction.DOWN ? 0.55f : face.getAxis() == Direction.Axis.X ? 0.8f : 0.68f;
                    float fall = 1 - (float) (dist / Cameras.SIGHT);
                    lum = (0.12f + 0.88f * light / 15f) * shade * (0.25f + 0.75f * fall * fall);
                    // the surface's own tone: pale blocks paler
                    int col = L.getBlockState(hit.getBlockPos()).getMapColor(L, hit.getBlockPos()).col;
                    float tone = (0.299f * ((col >> 16) & 255) + 0.587f * ((col >> 8) & 255) + 0.114f * (col & 255)) / 255f;
                    lum *= 0.55f + 0.6f * tone;
                }
                // figures in front of the wall: people grey, her black
                double best = dist;
                int kind = 0;
                for (Entity e : ents) {
                    var h = e.getBoundingBox().clip(eye, end);
                    if (h.isPresent()) {
                        double d = h.get().distanceTo(eye);
                        if (d < best) { best = d; kind = e instanceof MomoEntity || e instanceof MomoApparition ? 2 : 1; }
                    }
                }
                if (ghost != null) {
                    var h = ghost.clip(eye, end);
                    if (h.isPresent() && h.get().distanceTo(eye) < best) { best = h.get().distanceTo(eye); kind = 2; }
                }
                if (kind == 1) { lum = 0.38f * (1 - (float) (best / Cameras.SIGHT)) + 0.08f; figs++; }
                else if (kind == 2) { lum = 0.015f; her++; }
                f.lum[y * W + x] = Math.min(1, lum);
            }
        }
        f.her = her;
        f.figures = figs;
        lastHerPixels = her;
        lastFigurePixels = figs;
    }

    /** Draws the feed into this box: the picture, grain, a rolling bar, its label and clock. {@code bad}: interference. */
    public static void draw(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int x, int y, int w, int h, BlockPos cam, String label, boolean bad, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(x, y, x + w, y + h, 0xFF050605);
        if (mc.level == null) return;
        long time = mc.level.getGameTime();
        Frame f = frame(mc.level, cam, time);
        boolean noise = bad || PerceptionClient.staticNow();
        int ps = Math.max(1, Math.min(w / W, h / H));
        int ox = x + (w - ps * W) / 2, oy = y + (h - ps * H) / 2;
        java.util.Random r = new java.util.Random(time * 31 + cam.asLong());
        int roll = (int) ((time * 2) % (H + 10)) - 5;
        boolean lost = f.lum[0] < 0;
        for (int yy = 0; yy < H; yy++) {
            int shift = noise && r.nextInt(6) == 0 ? r.nextInt(5) - 2 : 0;      // tearing
            for (int xx = 0; xx < W; xx++) {
                float v = lost ? r.nextFloat() * 0.6f : f.lum[yy * W + Math.clamp(xx + shift, 0, W - 1)];
                v += (r.nextFloat() - 0.5f) * (noise ? 0.45f : 0.07f);
                if (Math.abs(yy - roll) < 2) v += 0.06f;
                if (noise && r.nextInt(40) == 0) v = r.nextFloat();
                int c = Math.clamp((int) (v * 235), 0, 255);
                g.fill(ox + xx * ps, oy + yy * ps, ox + xx * ps + ps, oy + yy * ps + ps, 0xFF000000 | c << 16 | c << 8 | c);
            }
        }
        // the camera's overlay: name, REC, the clock
        g.text(font, label, ox + 3, oy + 3, 0xFFE8E8E8, true);
        if (ticks % 30 < 18) g.fill(ox + ps * W - 22, oy + 4, ox + ps * W - 18, oy + 8, 0xFFE02020);
        g.text(font, "REC", ox + ps * W - 16, oy + 3, 0xFFE8E8E8, true);
        long day = (mc.level.getDefaultClockTime() + 6000) % 24000;
        String clock = String.format("%02d:%02d:%02d", day / 1000, (day % 1000) * 60 / 1000, (time % 20) * 3);
        g.text(font, clock, ox + 3, oy + ps * H - 11, 0xFFE8E8E8, true);
        if (lost) g.text(font, "NO SIGNAL", ox + (ps * W - font.width("NO SIGNAL")) / 2, oy + ps * H / 2 - 4, 0xFFFFFFFF, true);
    }

    public static void clear() {
        FRAMES.clear();
    }
}
