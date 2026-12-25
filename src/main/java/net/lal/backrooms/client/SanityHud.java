package net.lal.backrooms.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * The sanity meter: a thin bar in the bottom-left corner, labelled SANITY, that shows while
 * you're in the backrooms (or until it's full again once you're out). It goes from green
 * through yellow to red as it falls, and jitters about when it's nearly gone. As sanity drops
 * below 40 the view starts to sway (see {@link DiseaseShake}).
 */
public final class SanityHud {
    private static boolean inside;
    private static float shown = 100, sway, swayO;
    private static int check;

    private SanityHud() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "sanity"), (g, hudDelta) -> SanityHud.extract(g, net.minecraft.client.Minecraft.getInstance().getDeltaTracker()));
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        swayO = sway;
        if (p == null || mc.level == null) { sway = 0; return; }
        if (--check <= 0) { check = 10; inside = Sanity.place(mc.level, p) != Sanity.Place.NONE; }
        float s = Sanity.get(p);
        shown = Mth.approach(shown, s, 1.5f);
        boolean playing = !p.isCreative() && !p.isSpectator();
        sway = Mth.approach(sway, playing && s < 40 ? (40 - s) / 40f : 0, 0.02f);
    }

    /** 0 to 1: how strongly the view sways for lack of sanity. */
    public static float sway(float partialTick) {
        return Mth.lerp(partialTick, swayO, sway);
    }

    /** Test hook: whether the meter is up. */
    public static boolean visible() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && !p.isCreative() && !p.isSpectator() && (inside || Sanity.get(p) < 99.5f);
    }

    private static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!visible()) return;
        float v = Math.clamp(shown, 0, 100) / 100f;
        int w = 82, h = 5, x = 6, y = g.guiHeight() - 14;
        if (v < 0.15f && mc.player != null) {                       // nearly gone: the bar can't hold still
            int t = mc.player.tickCount;
            x += (t * 7 % 3) - 1;
            y += (t * 5 % 3) - 1;
        }
        int col = colour(v);
        g.text(mc.font, "SANITY", x, y - 10, 0xFF000000 | (v < 0.2f ? 0xe05050 : 0xd8d0b0), true);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0101010);
        g.fill(x, y, x + Math.round(w * v), y + h, col);
        g.fill(x, y, x + Math.round(w * v), y + 1, 0x40FFFFFF);       // a little sheen along the top
        String n = Integer.toString(Math.round(shown));
        g.text(mc.font, n, x + w + 5, y - 2, 0xFFd8d0b0, true);
    }

    /** Green when full, through yellow, to red when empty. */
    static int colour(float v) {
        int r, gr;
        if (v > 0.5f) { r = (int) (255 * (1 - v) * 2); gr = 210; }
        else { r = 230; gr = (int) (210 * v * 2); }
        return 0xFF000000 | r << 16 | gr << 8 | 0x30;
    }
}
