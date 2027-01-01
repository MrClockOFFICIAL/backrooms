package net.lal.backrooms.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.potholes.PotholesData;
import net.lal.backrooms.potholes.StormPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The dust storm on the client. While it's coming, the wall of dust itself (a {@code DustWallEntity},
 * drawn by {@link DustWallRenderer}) rolls toward you across the lot, the roar growing, and billows
 * of dust run ahead of it as it closes. In it, the air turns
 * thick and brown, grit streams past, and the wind howls; down in a deep pothole or inside an
 * obelisk it's muffled and the air only hazy.
 */
public final class StormClient {
    private static final Identifier GRAIN = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/gui/film_grain.png");
    private static StormPayload last = new StormPayload(0, 999, 0, 0, false);
    private static long lastAt;
    private static float thick, thickO;
    private static LevelAmbience.Loop loop;
    /** Test hook: what the client last heard. */
    public static StormPayload last() {
        return last;
    }

    private StormClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(StormPayload.TYPE, (payload, ctx) -> {
            last = payload;
            lastAt = System.currentTimeMillis();
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dust_storm"), (g, hudDelta) -> StormClient.overlay(g, net.minecraft.client.Minecraft.getInstance().getDeltaTracker()));
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.potholes.DustStorm.WALL, DustWallRenderer::new);
        DreamRideRenderers.init();
    }

    /** How thick the dust is where you are, 0 to 1. */
    public static float thickness(float pt) {
        return Mth.lerp(pt, thickO, thick);
    }

    public static void tick(Minecraft mc) {
        thickO = thick;
        LocalPlayer p = mc.player;
        boolean here = p != null && mc.level != null && mc.level.dimension() == PotholesData.DIMENSION;
        if (!here || System.currentTimeMillis() - lastAt > 5000) last = new StormPayload(0, 999, 0, 0, false);
        StormPayload s = last;
        boolean inside = s.phase() == 2 && s.distance() <= 0;
        float want = inside ? (s.sheltered() ? 0.35f : 0.92f) : s.phase() == 2 && s.distance() < 40 ? 0.3f * (1 - s.distance() / 40f) : 0;
        thick = Mth.approach(thick, want, 0.04f);
        // the roar: faint with the warning, growing as the front comes on, loud in it, muffled in shelter
        float vol = 0;
        if (s.phase() == 1) vol = 0.05f;
        else if (s.phase() == 2) vol = inside ? (s.sheltered() ? 0.4f : 1.0f) : Math.clamp(1 - s.distance() / 600f, 0.15f, 1f) * 0.9f;
        if (vol > 0 && (loop == null || loop.isStopped())) {
            loop = new LevelAmbience.Loop(LevelSounds.STORM_LOOP, vol);
            mc.getSoundManager().play(loop);
        }
        if (loop != null) loop.target = vol;
        if (loop != null && vol == 0 && loop.isStopped()) loop = null;
        if (!here || s.phase() != 2) return;
        RandomSource r = p.getRandom();
        double px = p.getX(), py = p.getY(), pz = p.getZ();
        // the wall: across the storm's way, where the front is, as long as it's still coming
        if (s.distance() > 0 && s.distance() < 40) {
            double fx = px - s.dirX() * s.distance(), fz = pz - s.dirZ() * s.distance();
            double sx = -s.dirZ(), sz = s.dirX();
            int n = 20 + (int) (40 * (1 - s.distance() / 260));
            for (int i = 0; i < n; i++) {
                double lat = (r.nextDouble() - 0.5) * 160, up = r.nextDouble() * 48 - 4, depth = r.nextDouble() * 10;
                double x = fx + sx * lat - s.dirX() * depth, z = fz + sz * lat - s.dirZ() * depth;
                mc.level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, x, py + up, z, s.dirX() * 0.4, 0.01, s.dirZ() * 0.4);
                if (i % 3 == 0) mc.level.addAlwaysVisibleParticle(new DustParticleOptions(0x7a5630, 4.0f), true, x, py + up, z, 0, 0, 0);
            }
        }
        // in it: grit streaming past
        if (s.distance() <= 0) {
            int n = s.sheltered() ? 6 : 60;
            for (int i = 0; i < n; i++) {
                double x = px + (r.nextDouble() - 0.5) * 16 - s.dirX() * 6, z = pz + (r.nextDouble() - 0.5) * 16 - s.dirZ() * 6, y = py + r.nextDouble() * 5 - 1;
                mc.level.addParticle(new DustParticleOptions(r.nextBoolean() ? 0x7a5630 : 0x573c20, 1.5f + r.nextFloat()), x, y, z, s.dirX() * 1.4, 0, s.dirZ() * 1.4);
            }
        }
    }

    private static void overlay(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        int W = g.guiWidth(), H = g.guiHeight();
        float t = thickness(delta.getGameTimeDeltaPartialTick(false));
        if (t <= 0.01f) return;
        g.fill(0, 0, W, H, ((int) (t * 235)) << 24 | 0x5e4122);
        long frame = mc.level == null ? 0 : mc.level.getGameTime();
        int u = (int) ((frame * 37) % 256), v = (int) ((frame * 11) % 256);
        for (int x = -u; x < W; x += 256)
            for (int y = -v; y < H; y += 256)
                g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, GRAIN, x, y, 0, 0, 256, 256, 256, 256, 256, 256, ((int) (t * 140)) << 24 | 0xB08048);
    }
}
