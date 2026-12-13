package net.lal.backrooms.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.nirvana.NirvanaEffects;
import net.lal.backrooms.nirvana.NirvanaItems;
import net.lal.backrooms.nirvana.Weed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;

/**
 * What the High looks and sounds like from inside (the rest is {@link Weed}): the view sways a little, a faint warm haze breathes over
 * the screen and the light seems to move, and far-off sounds now and then simply aren't heard. All of it grows with your tolerance (the
 * High's amplifier, 0 to 3) and none of it is strong: no flashing, no obvious indicator. Plus the TOLERANCE bar, shown only while there is
 * weed (a bud, a joint, a pipe, the bong or a brownie) in your hotbar; it creeps up as you smoke and down as the days go by.
 */
public final class WeedClient {
    /** Degrees of sway at full level (the sick shake is 1.6). */
    public static final float SWAY = 0.7f;

    private static float level, levelO, shown, trend;
    private static int amp = -1;
    private static final RandomSource R = RandomSource.create();

    private WeedClient() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "weed"), g -> draw(g));
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        levelO = level;
        if (p == null) { level = 0; amp = -1; return; }
        MobEffectInstance e = p.getEffect(NirvanaEffects.HIGH);
        amp = e == null ? -1 : e.getAmplifier();
        level = Mth.approach(level, e == null ? 0 : 0.55f + 0.15f * e.getAmplifier(), e == null ? 0.01f : 0.006f);     // in over a few seconds, out over a few more
        float tol = Weed.tolerance(p);
        float was = shown;
        shown = Mth.approach(shown, tol, 0.004f);
        if (shown != was) trend = shown > was ? 1 : -1;
        else if (Math.abs(shown - tol) < 1e-4) trend = 0;
    }

    /** 0 to about 1: how strongly the view sways. */
    public static float sway(float partialTick) {
        return Mth.lerp(partialTick, levelO, level);
    }

    public static float level() {
        return level;
    }

    /** Test hook: the High's amplifier as the client sees it (-1: not high). */
    public static int amplifier() {
        return amp;
    }

    /** Far-off sounds that are, now and then, not heard at all while you are high (so the distance goes grey). */
    public static boolean dulls(SoundInstance s) {
        if (level < 0.3f) return false;
        SoundSource c = s.getSource();
        if (c != SoundSource.AMBIENT && c != SoundSource.HOSTILE && c != SoundSource.NEUTRAL && c != SoundSource.BLOCKS) return false;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || s.isRelative()) return false;
        double d2 = p.distanceToSqr(s.getX(), s.getY(), s.getZ());
        return d2 > 18 * 18 && R.nextFloat() < 0.22f + 0.12f * Math.max(0, amp);
    }

    /** Whether there is weed in the hotbar. */
    public static boolean weedInHotbar() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        for (int i = 0; i < 9; i++) {
            Item it = p.getInventory().getItem(i).getItem();
            if (it == NirvanaItems.WEED || it == NirvanaItems.JOINT || it == NirvanaItems.BONG || it == NirvanaItems.STUFFED_PIPE
                    || it == NirvanaItems.SUSPICIOUS_PIPE || it == NirvanaItems.WEED_BROWNIE) return true;
        }
        return false;
    }

    /** Test hook: the tolerance as the bar shows it (0 to 1). */
    public static float shownTolerance() {
        return shown;
    }

    private static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.isSpectator()) return;
        int W = g.guiWidth(), H = g.guiHeight();
        float lv = Mth.lerp(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), levelO, level);
        if (lv > 0.01f) {
            // a warm haze that breathes slowly, and the corners a little dim: the light seems to move
            float t = p.tickCount / 40f;
            float breathe = 0.5f + 0.5f * Mth.sin(t * 0.9f) * Mth.sin(t * 0.37f + 1f);
            int a = (int) (lv * (6 + 12 * breathe));
            g.fill(0, 0, W, H, a << 24 | 0xC8D060);
            for (int i = 0; i < 8; i++) {                                    // the corners dim a little, softly: eight thin frames
                int ea = (int) (lv * 5 * (8 - i) / 8f) << 24;
                g.fill(i * 6, i * 6, W - i * 6, i * 6 + 6, ea);
                g.fill(i * 6, H - i * 6 - 6, W - i * 6, H - i * 6, ea);
                g.fill(i * 6, i * 6 + 6, i * 6 + 6, H - i * 6 - 6, ea);
                g.fill(W - i * 6 - 6, i * 6 + 6, W - i * 6, H - i * 6 - 6, ea);
            }
        }
        if (weedInHotbar() && !p.isCreative()) {
            int w = 82, h = 5, x = W - w - 40, y = H - 14;
            g.text(mc.font, "TOLERANCE", x, y - 10, 0xFFd8d0b0, true);
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0101010);
            int col = 0xFF000000 | (int) (110 + 130 * shown) << 16 | (int) (200 - 120 * shown) << 8 | 0x50;
            g.fill(x, y, x + Math.round(w * shown), y + h, col);
            g.fill(x, y, x + Math.round(w * shown), y + 1, 0x40FFFFFF);
            String arrow = trend > 0 ? " ▲" : trend < 0 ? " ▼" : "";
            g.text(mc.font, Math.round(shown * 100) + "%" + arrow, x + w + 5, y - 2, 0xFFd8d0b0, true);
        }
    }
}
