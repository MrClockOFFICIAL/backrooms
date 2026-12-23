package net.lal.backrooms.studio.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.studio.StudioConfig;
import net.lal.backrooms.studio.StudioFigure;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.lal.backrooms.studio.StudioNet;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** The Studio on the client: which room the server says you are in, and the tape look of the rooms with a ring of speakers. (Its sounds are in {@code LevelAmbience}.) */
public final class StudioClient {
    private StudioClient() {}

    private static final StudioNet.Here NOWHERE = new StudioNet.Here(StudioNet.NONE, 0, 0);
    /** How many steps the look fades in, and how long that takes, in ticks. */
    private static final int STEPS = 8, FADE = 32, TEAR = 9;
    private static final Identifier[] LOOK = new Identifier[STEPS + 1];
    private static final Identifier TORN = id("studio_vhs_tear");
    private static StudioNet.Here here = NOWHERE;
    private static int level, tear;
    private static float dark;

    static {
        for (int k = 1; k <= STEPS; k++) LOOK[k] = id("studio_vhs_" + k);
    }

    private static Identifier id(String p) {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, p);
    }

    public static StudioNet.Here here() {
        return here;
    }

    /** 0 to 1: how much of the tape look there is just now. */
    public static float level() {
        return level / (float) FADE;
    }

    /** 0 to 1: how much of the Studio's own light is gone, in a room whose lights are off. */
    public static float dark() {
        return dark;
    }

    public static boolean torn() {
        return tear > 0;
    }

    /** The post effect to draw this frame with, or null. */
    public static Identifier look() {
        if (level <= 0) return null;
        if (tear > 0) return TORN;
        return LOOK[Math.clamp((level * STEPS + FADE - 1) / FADE, 1, STEPS)];
    }

    public static void init() {
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(StudioFigureRenderer.LAYER, StudioFigureRenderer.Body::createLayer);
        net.lal.backrooms.client.Renderers.entity(StudioFigure.TYPE, StudioFigureRenderer::new);
        net.lal.backrooms.client.StudioSongClient.init();
        ClientPlayNetworking.registerGlobalReceiver(StudioNet.Here.TYPE, (h, ctx) -> {
            if (h.tears() > here.tears() && here.is(Kind.VHS)) tear = TEAR;
            here = h;
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> reset());
        ClientTickEvents.END_CLIENT_TICK.register(StudioClient::tick);
    }

    private static void reset() {
        here = NOWHERE;
        level = tear = 0;
        dark = 0;
    }

    private static int looks;

    private static void tick(Minecraft mc) {
        int n = net.lal.backrooms.studio.StudioTapes.looks;
        if (n != looks && !(mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen)) {
            looks = n;
            net.lal.backrooms.mixin.CreativeTabsMixin.backrooms$setCached(null);
        }
        if (mc.player == null || mc.level == null) { reset(); return; }
        if (mc.isPaused()) return;
        if (!net.lal.backrooms.studio.Studio.in(mc.level, mc.player.getY())) here = new StudioNet.Here(StudioNet.NONE, 0, here.tears());
        boolean on = here.is(Kind.VHS) && StudioConfig.get().vhsEffect;
        level = Math.clamp(level + (on ? 1 : -1), 0, FADE);
        if (tear > 0) tear--;
        dark = Math.clamp(dark + ((here.flags() & StudioNet.DARK) != 0 ? 0.3f : -0.3f), 0, 0.82f);                   // a switch: all but at once, and never quite black
    }
}
