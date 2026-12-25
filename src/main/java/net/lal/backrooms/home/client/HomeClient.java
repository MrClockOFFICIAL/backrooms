package net.lal.backrooms.home.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.client.Renderers;
import net.lal.backrooms.home.HomeDoors;
import net.lal.backrooms.home.HomeProps;
import net.minecraft.resources.Identifier;

/** Liminal Home's client side. */
public final class HomeClient {
    private HomeClient() {}

    public static void init() {
        Renderers.blockEntity(HomeProps.DRAWN, DrawnRenderer::new);
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "home_white"), (g, hudDelta) -> {
            int a = (int) (255 * white(System.currentTimeMillis() - HomeDoors.white));
            if (a > 3) g.fill(0, 0, g.guiWidth(), g.guiHeight(), a << 24 | 0xF6FAFF);
        });
    }

    /** How white it is, so many milliseconds after the Front Door was opened: up fast, held, and slowly away. */
    public static double white(long t) { return t < 0 || t > 3200 ? 0 : t < 250 ? t / 250. : t < 1500 ? 1 : (3200 - t) / 1700.; }
}
