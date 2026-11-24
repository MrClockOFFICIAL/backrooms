package net.lal.backrooms.level1.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Payload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Level 1 on the client: the thirst meter and the thermometer (only down here), the fog (the air
 * going grey and thick, wisps drifting past), the heat (the edges of your sight going orange and
 * wavering), and the dark of a blackout.
 */
public final class Level1Client {
    private static Level1Payload last = new Level1Payload(100, Level1.COOL, 0, false, 0);
    private static long lastAt;
    private static float fog, fogO, heat, heatO, thirstShown = 100;

    private Level1Client() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Level1Payload.TYPE, (payload, ctx) -> {
            last = payload;
            lastAt = System.currentTimeMillis();
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level1_air"), Level1Client::air);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level1_thirst"), Level1Client::meters);
        ClientTickEvents.END_CLIENT_TICK.register(Level1Client::tick);
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(WorkerRenderer.LAYER, WorkerRenderer::createLayer);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(net.lal.backrooms.level1.Level1Entities.WORKER, WorkerRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(SmilerModel.LAYER, SmilerModel::createLayer);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(net.lal.backrooms.level1.Level1Entities.SMILER, SmilerRenderer::new);
    }

    /** Test hook: what the client last heard. */
    public static Level1Payload last() {
        return last;
    }

    public static boolean here() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == Level1.KEY && System.currentTimeMillis() - lastAt < 4000;
    }

    public static boolean blackout() {
        return here() && last.blackout();
    }

    private static void tick(Minecraft mc) {
        fogO = fog;
        heatO = heat;
        boolean in = here();
        fog = Mth.approach(fog, in ? last.fog() : 0, 0.02f);
        heat = Mth.approach(heat, in ? Mth.clamp((last.temperature() - 34) / 14f, 0, 1) : 0, 0.02f);
        thirstShown = Mth.approach(thirstShown, last.thirst(), 1.5f);
        Level1.clientHeat = in ? last.temperature() : Level1.COOL;
        Level1.clientFog = fog;
        LocalPlayer p = mc.player;
        if (p == null || !in || fog < 0.05f) return;
        RandomSource r = p.getRandom();                                        // wisps drifting past, low down
        int n = (int) (fog * 14);
        for (int i = 0; i < n; i++) {
            double x = p.getX() + (r.nextDouble() - 0.5) * 14, z = p.getZ() + (r.nextDouble() - 0.5) * 14, y = p.getY() + r.nextDouble() * 2.5;
            mc.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, (r.nextDouble() - 0.5) * 0.02, 0.004, (r.nextDouble() - 0.5) * 0.02);
        }
    }

    private static void air(GuiGraphicsExtractor g, DeltaTracker delta) {
        float pt = delta.getGameTimeDeltaPartialTick(false);
        int W = g.guiWidth(), H = g.guiHeight();
        float f = Mth.lerp(pt, fogO, fog), h = Mth.lerp(pt, heatO, heat);
        if (f > 0.01f) g.fill(0, 0, W, H, ((int) (f * 135)) << 24 | 0x8c9196);
        if (h > 0.01f) {                                                       // the heat: an orange haze, thickest at the edges, wavering
            Minecraft mc = Minecraft.getInstance();
            long t = mc.level == null ? 0 : mc.level.getGameTime();
            float wob = 0.85f + 0.15f * (float) Math.sin((t + pt) / 3.0);
            g.fill(0, 0, W, H, ((int) (h * 40 * wob)) << 24 | 0xff7a20);
            int band = Math.max(8, W / 10);
            for (int i = 0; i < band; i += 2) {
                int a = (int) (h * 90 * wob * (1 - i / (float) band));
                int c = a << 24 | 0xff6010;
                g.fill(i, 0, i + 2, H, c);
                g.fill(W - i - 2, 0, W - i, H, c);
                g.fill(0, i, W, i + 2, c);
                g.fill(0, H - i - 2, W, H - i, c);
            }
        }
    }

    private static void meters(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.isCreative() || p.isSpectator() || !here()) return;
        float v = Mth.clamp(thirstShown, 0, 100) / 100f;
        int w = 82, h = 5, x = 6, y = g.guiHeight() - 40;
        int col = v < 0.25f ? 0xFFd05040 : 0xFF3c8ce0;
        g.text(mc.font, "THIRST", x, y - 10, 0xFF000000 | (v < 0.25f ? 0xe05050 : 0xb8d0e8), true);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0101010);
        g.fill(x, y, x + Math.round(w * v), y + h, col);
        g.fill(x, y, x + Math.round(w * v), y + 1, 0x40FFFFFF);
        g.text(mc.font, Integer.toString(Math.round(thirstShown)), x + w + 5, y - 2, 0xFFb8d0e8, true);
        float t = last.temperature();
        int tc = t >= 42 ? 0xFFff5030 : t >= 34 ? 0xFFffa040 : 0xFFd8d0b0;
        g.text(mc.font, String.format("%.0f°C", t), x + 44, y - 10, tc, true);
    }
}
