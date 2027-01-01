package net.lal.backrooms.level94.client;

import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Entities;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Level 94 on the client: the Animations' renderer, and a home-video date stamp in the corner while you're there.
 */
public final class Level94Client {

    private Level94Client() {}

    public static void init() {
        net.lal.backrooms.client.Renderers.entity(Level94Entities.ANIMATION, AnimationRenderer::new);
        net.lal.backrooms.client.Renderers.entity(Level94Entities.KING, KingRenderer::new);
        ModelLayerRegistry.registerModelLayer(KingModel.LAYER, KingModel::createLayer);
        ModelLayerRegistry.registerModelLayer(DeathmothModel.LAYER, DeathmothModel::createLayer);
        net.lal.backrooms.client.Renderers.entity(Level94Entities.DEATHMOTH, DeathmothRenderer::new);
        ModelLayerRegistry.registerModelLayer(RoboManModel.LAYER, RoboManModel::createLayer);
        net.lal.backrooms.client.Renderers.entity(Level94Entities.ROBO_MAN, RoboManRenderer::new);
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level94_film"), (g, hudDelta) -> Level94Client.stamp(g, net.minecraft.client.Minecraft.getInstance().getDeltaTracker()));
    }

    private static void stamp(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level94.KEY) return;
        int H = g.guiHeight();
        // a home-video camera's date stamp in the corner: the time of day, and a day in 1994
        long t = Math.floorMod(mc.level.getDefaultClockTime() + 6000, 24000L);  // 0 = midnight
        int hour = (int) (t / 1000), min = (int) (t % 1000 * 60 / 1000);
        long day = Math.floorDiv(mc.level.getDefaultClockTime(), 24000L);
        java.time.LocalDate date = java.time.LocalDate.of(1994, 6, 4).plusDays(day);
        String time = String.format(java.util.Locale.ROOT, "%s %2d:%02d", hour < 12 ? "AM" : "PM", hour % 12 == 0 ? 12 : hour % 12, min);
        String when = String.format(java.util.Locale.ROOT, "%s. %02d %d", date.getMonth().getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ROOT).toUpperCase(java.util.Locale.ROOT),
                date.getDayOfMonth(), date.getYear());
        int x = 14, y = H - 34;
        g.text(mc.font, time, x, y, 0xE6F4F0E8, true);
        g.text(mc.font, when, x, y + 11, 0xE6F4F0E8, true);
    }
}
