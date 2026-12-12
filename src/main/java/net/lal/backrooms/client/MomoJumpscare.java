package net.lal.backrooms.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * When your sanity is under {@link #THRESHOLD}, now and then Momo's face lunges at you out of
 * nowhere: it fills the screen for a moment, rushing closer and shaking, with a scream, then it's
 * gone. Nothing is really there. The lower your sanity, the sooner the next one comes (every
 * half a minute to two minutes or so, at 25; every quarter to one minute, near 0). Only you see
 * it: it's drawn on your own screen, nothing happens in the world.
 */
public final class MomoJumpscare {
    public static final float THRESHOLD = 25;
    /** How long one lasts, in ticks. */
    public static final int LENGTH = 16;
    private static final Identifier FACE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/gui/momo_jumpscare.png");
    private static final int TEX = 512;

    private static int left;           // ticks left of the one showing, 0 if none
    private static int wait = -1;      // ticks until the next one may come, -1 if not counting
    private static long seed;
    /** Test hook: how many have been shown. */
    public static int shown;
    /** Test hook: the waits between scares this many times shorter. */
    public static volatile int hurry = 1;
    /** Test hook: when 0 or more, shows the scare frozen at this many ticks in (for filming it frame by frame). */
    public static volatile float film = -1;
    /** Test hook: no scares at all. */
    public static volatile boolean paused;

    private MomoJumpscare() {}

    public static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_jumpscare"), g -> MomoJumpscare.extract(g, net.minecraft.client.Minecraft.getInstance().getDeltaTracker()));
    }

    /** Ticks until the next one, at this sanity: shorter the lower it is. */
    static int nextWait(float sanity, RandomSource r) {
        float f = Math.clamp(sanity / THRESHOLD, 0, 1);                       // 1 at the threshold, 0 when gone
        int lo = (int) Mth.lerp(f, 300, 600), hi = (int) Mth.lerp(f, 1200, 2400);
        return (lo + r.nextInt(hi - lo)) / Math.max(1, hurry);
    }

    public static void tick(Minecraft mc) {
        if (left > 0) left--;
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        boolean can = !paused && !p.isCreative() && !p.isSpectator() && p.isAlive() && Sanity.get(p) < THRESHOLD;
        if (!can) {
            wait = -1;
            return;
        }
        if (wait < 0) wait = nextWait(Sanity.get(p), p.getRandom());
        if (left == 0 && --wait <= 0) {
            trigger();
            wait = nextWait(Sanity.get(p), p.getRandom());
        }
    }

    /** Shows one now (it's also what the timer calls). */
    public static void trigger() {
        Minecraft mc = Minecraft.getInstance();
        left = LENGTH;
        seed = mc.level != null ? mc.level.getGameTime() * 31 + shown : shown;
        shown++;
        if (mc.player != null) {
            float pitch = 0.9f + (seed % 7) * 0.03f;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(MomoSounds.ATTACK_SCREAM), pitch, 1.0f));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(MomoSounds.STINGER), 1.0f, 0.8f));
        }
    }

    public static boolean showing() {
        return left > 0;
    }

    private static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (left <= 0 && film < 0) return;
        float age = film >= 0 ? film : LENGTH - left + delta.getGameTimeDeltaPartialTick(false);        // 0 .. LENGTH
        float k = Math.clamp(age / LENGTH, 0, 1);
        int W = g.guiWidth(), H = g.guiHeight();
        // a black flash first, then her face rushing in, then gone
        float in = Math.clamp(age / 2.5f, 0, 1), out = Math.clamp((LENGTH - age) / 3f, 0, 1);
        float alpha = Math.min(in, out);
        int dark = (int) (alpha * 235);
        g.fill(0, 0, W, H, dark << 24);
        float size = Math.max(W, H) * (0.75f + 0.65f * k * k);                       // closer and closer
        RandomSource r = RandomSource.create(seed + (long) (age * 2));
        float shake = 3 + 9 * k;
        int sx = (int) ((r.nextFloat() - 0.5f) * 2 * shake), sy = (int) ((r.nextFloat() - 0.5f) * 2 * shake);
        int s = (int) size, x = (W - s) / 2 + sx, y = (H - s) / 2 + sy - (int) (s * 0.04f);
        int a = (int) (alpha * 255);
        g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, FACE, x, y, 0, 0, s, s, TEX, TEX, TEX, TEX, a << 24 | 0xFFFFFF);
        // a red pulse over it, and scratchy lines across, like a bad signal
        g.fill(0, 0, W, H, ((int) (alpha * 50 * (0.5f + 0.5f * Mth.sin(age * 2.2f)))) << 24 | 0x900000);
        for (int i = 0; i < 6; i++) {
            int ly = r.nextInt(Math.max(1, H));
            g.fill(0, ly, W, ly + 1 + r.nextInt(3), ((int) (alpha * 90)) << 24 | (r.nextBoolean() ? 0x000000 : 0xFFFFFF));
        }
    }
}
