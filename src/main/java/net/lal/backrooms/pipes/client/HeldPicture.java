package net.lal.backrooms.pipes.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pipes.PipeNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** The way in and out of Pipe Dreams: what you last saw stays on the screen in place of the loading screen, then gives way to the same view in the other level. */
public final class HeldPicture {
    private HeldPicture() {}

    private static final Identifier ID = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "held_picture");
    /** How long it may take in all, and how long the picture takes to go once the level is there (milliseconds). */
    private static final long LONGEST = 10_000, STAY = 120, FADE = 380;
    private static long asked, closed, before, gone;
    private static int w, h;
    /** Test hooks: how many loading screens it has stood in for, and the longest one took. */
    public static int stoodIn;
    public static long longest;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(PipeNet.Hold.TYPE, (m, c) -> {
            Minecraft mc = c.client();
            w = h = 0;
            asked = System.currentTimeMillis();
            closed = 0;
            Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), img -> {
                int iw = img.getWidth(), ih = img.getHeight();
                mc.getTextureManager().register(ID, new DynamicTexture(() -> "held picture", img));
                w = iw; h = ih;
            });
        });
    }

    private static boolean on() { return asked != 0 && System.currentTimeMillis() - asked < LONGEST; }

    /** In place of the loading screen. False: there's no picture to show, and the usual one is right. */
    public static boolean instead(GuiGraphicsExtractor g) {
        if (!on()) return false;
        if (closed == 0) stoodIn++;
        closed = before = System.currentTimeMillis();
        gone = 0;
        longest = Math.max(longest, closed - asked);
        draw(g, 255);
        return true;
    }

    /** Over the new level's first moments, while the rest of it is being drawn up. */
    public static void over(GuiGraphicsExtractor g) {
        if (asked == 0 || closed == 0) return;
        if (Minecraft.getInstance().gui.screen() instanceof net.minecraft.client.gui.screens.LevelLoadingScreen) return;   // (still loading: a slow frame must not end it)
        long now = System.currentTimeMillis();
        gone += Math.min(60, now - before);                                                                    // (nor may one skip the fading)
        before = now;
        long t = gone;
        if (t > STAY + FADE) { asked = closed = 0; Minecraft.getInstance().getTextureManager().release(ID); return; }
        draw(g, t < STAY ? 255 : (int) (255 * (1 - (t - STAY) / (double) FADE)));
    }

    private static void draw(GuiGraphicsExtractor g, int a) {
        if (w == 0) { g.fill(0, 0, g.guiWidth(), g.guiHeight(), a << 24); return; }
        g.blit(RenderPipelines.GUI_TEXTURED, ID, 0, 0, 0, 0, g.guiWidth(), g.guiHeight(), w, h, w, h, a << 24 | 0xFFFFFF);
    }
}
