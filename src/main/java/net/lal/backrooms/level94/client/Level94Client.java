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
 * Level 94 on the client: the Animations' renderer, and the look of the place. While you're there,
 * the picture has a film grain over it that jumps about twelve times a second, a warm sepia cast
 * and a soft vignette, like an old stop-motion reel, and a home-video date stamp in the corner.
 */
public final class Level94Client {
    private static final Identifier GRAIN = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/gui/film_grain.png");
    private static final Identifier VIGNETTE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/gui/film_vignette.png");
    private static final int TEX = 256;

    private Level94Client() {}

    public static void init() {
        ModelLayerRegistry.registerModelLayer(AnimationModel.LAYER, AnimationModel::createLayer);
        net.lal.backrooms.client.Renderers.entity(Level94Entities.ANIMATION, AnimationRenderer::new);
        net.lal.backrooms.client.Renderers.entity(Level94Entities.KING, AnimationRenderer::new);
        ModelLayerRegistry.registerModelLayer(DeathmothModel.LAYER, DeathmothModel::createLayer);
        net.lal.backrooms.client.Renderers.entity(Level94Entities.DEATHMOTH, DeathmothRenderer::new);
        ModelLayerRegistry.registerModelLayer(RoboManModel.LAYER, RoboManModel::createLayer);
        net.lal.backrooms.client.Renderers.entity(Level94Entities.ROBO_MAN, RoboManRenderer::new);
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level94_film"), (g, hudDelta) -> Level94Client.film(g, net.minecraft.client.Minecraft.getInstance().getDeltaTracker()));
    }

    private static void film(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level.dimension() != Level94.KEY) return;
        int W = g.guiWidth(), H = g.guiHeight();
        long frame = mc.level.getGameTime() / 2;                               // the grain jumps on twos
        int u = (int) ((frame * 97) % TEX), v = (int) ((frame * 57) % TEX);
        // the grain, tiled over the screen at an offset that changes every frame
        for (int x = -u; x < W; x += TEX)
            for (int y = -v; y < H; y += TEX)
                g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, GRAIN, x, y, 0, 0, TEX, TEX, TEX, TEX, TEX, TEX, 0x4CFFFFFF);
        g.fill(0, 0, W, H, 0x14704010);                                         // a warm, sepia cast
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, VIGNETTE, 0, 0, 0, 0, W, H, TEX, TEX, TEX, TEX, 0xFFFFFFFF);
        // now and then the whole frame flickers a touch brighter, as an old projector does
        if ((frame * 2654435761L >>> 7) % 23 == 0) g.fill(0, 0, W, H, 0x10FFF0D0);
        // and a home-video camera's date stamp in the corner: the time of day, and a day in 1994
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
