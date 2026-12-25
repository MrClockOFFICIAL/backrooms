package net.lal.backrooms.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.nirvana.NirvanaItems;
import net.lal.backrooms.nirvana.Tolerance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;

/** The TOLERANCE bar: shown only while weed (a bud, a joint, a pipe, the bong or a brownie) is in the hotbar; it goes up as you smoke and down with time, with an arrow for which way. */
public final class ToleranceHud {
    private static float shown, trend;

    private ToleranceHud() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "tolerance"), (g, hudDelta) -> ToleranceHud.draw(g));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(ToleranceHud::tick);
    }

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) { shown = 0; trend = 0; return; }
        float want = Tolerance.get(p), was = shown;
        shown = Mth.approach(shown, want, 0.004f);
        if (shown != was) trend = shown > was ? 1 : -1;
        else if (Math.abs(shown - want) < 1e-4) trend = 0;
    }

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

    public static boolean visible() {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && !p.isSpectator() && weedInHotbar();
    }

    public static float shown() {
        return shown;
    }

    private static void draw(GuiGraphicsExtractor g) {
        if (!visible()) return;
        Minecraft mc = Minecraft.getInstance();
        int W = g.guiWidth(), H = g.guiHeight(), w = 82, h = 5, x = W - w - 40, y = H - 14;
        g.text(mc.font, "TOLERANCE", x, y - 10, 0xFFd8d0b0, true);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0101010);
        int col = 0xFF000000 | (int) (110 + 130 * shown) << 16 | (int) (200 - 120 * shown) << 8 | 0x50;
        g.fill(x, y, x + Math.round(w * shown), y + h, col);
        g.fill(x, y, x + Math.round(w * shown), y + 1, 0x40FFFFFF);
        g.text(mc.font, Math.round(shown * 100) + "%" + (trend > 0 ? " ▲" : trend < 0 ? " ▼" : ""), x + w + 5, y - 2, 0xFFd8d0b0, true);
    }
}
