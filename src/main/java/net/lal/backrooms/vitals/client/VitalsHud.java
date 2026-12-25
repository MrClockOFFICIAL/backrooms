package net.lal.backrooms.vitals.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.vitals.Vitals;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** The THIRST and STAMINA bars, above the sanity bar, in every level of the backrooms (the thirst bar used to be the Parking Lot's alone). Out of stamina you cannot sprint. */
public final class VitalsHud {
    private static float thirstShown = 100, staminaShown = 100;
    private static boolean exhausted;

    private VitalsHud() {}

    public static void init() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "vitals"), (g, hudDelta) -> VitalsHud.draw(g, net.minecraft.client.Minecraft.getInstance().getDeltaTracker()));
        ClientTickEvents.END_CLIENT_TICK.register(VitalsHud::tick);
    }

    /** Test hook: whether the bars are up. */
    public static boolean visible() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        return p != null && mc.level != null && !p.isCreative() && !p.isSpectator() && BackroomsDims.isBackrooms(mc.level);
    }

    public static boolean exhausted() {
        return exhausted;
    }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        thirstShown = Mth.approach(thirstShown, Thirst.get(p), 1.5f);
        float st = Vitals.stamina(p);
        staminaShown = Mth.approach(staminaShown, st, 6f);
        exhausted = visible() && Vitals.exhausted(p);
        if (exhausted && p.isSprinting()) p.setSprinting(false);          // (the server stops it too)
    }

    private static void bar(GuiGraphicsExtractor g, Minecraft mc, String label, float shown, int x, int y, int fill, int labelCol, boolean low, int numCol) {
        float v = Math.clamp(shown, 0, 100) / 100f;
        int w = 82, h = 5;
        g.text(mc.font, label, x, y - 10, 0xFF000000 | (low ? 0xe05050 : labelCol), true);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0101010);
        g.fill(x, y, x + Math.round(w * v), y + h, low ? 0xFFd05040 : fill);
        g.fill(x, y, x + Math.round(w * v), y + 1, 0x40FFFFFF);
        g.text(mc.font, Integer.toString(Math.round(shown)), x + w + 5, y - 2, 0xFF000000 | numCol, true);
    }

    private static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!visible()) return;
        int H = g.guiHeight();
        bar(g, mc, "THIRST", thirstShown, 6, H - 40, 0xFF3c8ce0, 0xb8d0e8, thirstShown < 25, 0xb8d0e8);
        double t = net.lal.backrooms.longstair.client.StairClient.degrees();                  // the endless staircase alone: how hot or cold it is
        if (!Double.isNaN(t)) g.text(mc.font, Math.round(t) + " \u00b0C", 6, H - 92, 0xFF000000 | (t < -4 ? 0x9cc8f0 : t > 35 ? 0xf0905a : 0xd8d8d4), true);
        boolean flash = exhausted && (mc.player.tickCount / 4) % 2 == 0;
        bar(g, mc, "STAMINA", staminaShown, 6, H - 66, 0xFFd8c040, 0xe8e0b0, flash || staminaShown < 25, 0xe8e0b0);
    }
}
