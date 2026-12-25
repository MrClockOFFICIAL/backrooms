package net.lal.backrooms.momo.mind.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.mind.Perception;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;

/** The /momo debug panel, top left. */
public final class MomoDebugHud {
    private MomoDebugHud() {}

    public static final List<String> LINES = new ArrayList<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Perception.Debug.TYPE, (p, ctx) -> {
            LINES.clear();
            for (Tag t : p.data().getListOrEmpty("lines")) LINES.add(t.asString().orElse(""));
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "momo_debug"), (g, hudDelta) -> draw(g));
    }

    static void draw(GuiGraphicsExtractor g) {
        if (LINES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        int w = 0;
        for (String l : LINES) w = Math.max(w, mc.font.width(l));
        w = Math.min(w, mc.getWindow().getGuiScaledWidth() - 8);
        g.fill(2, 2, 8 + w, 6 + LINES.size() * 10, 0xA0000000);
        int y = 5;
        for (String l : LINES) {
            g.text(mc.font, mc.font.plainSubstrByWidth(l, w), 5, y, 0xFFFFFFFF, false);
            y += 10;
        }
    }
}
