package net.lal.backrooms.fun.client;

import java.util.List;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.client.Renderers;
import net.lal.backrooms.fun.Fun;
import net.lal.backrooms.fun.FunBody;
import net.lal.backrooms.fun.FunDirector;
import net.lal.backrooms.fun.FunItems;
import net.lal.backrooms.fun.FunSmoke;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec2;

/** Level Fun on your own screen: the Rave Fuel bar, what it and the smoke do to your eyes and your feet, and the Partygoers. */
public final class FunClient {
    private FunClient() {}

    private static final Identifier[] LOOK = {id("fun_smoke_0"), id("fun_smoke_1"), id("fun_smoke_2"), id("fun_rush"), id("fun_crash"), id("fun_crash_heavy")};
    private static final List<Item> PARTY_FOOD = List.of(FunItems.RAVE_FUEL, FunItems.PUNCH, FunItems.CAKE, FunItems.CUPCAKE, FunItems.SWEETS, FunItems.COOKIE, FunItems.CRISPS, FunItems.PIZZA, FunItems.STAINED);
    private static float shown, trend, in;

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n); }

    public static void init() {
        ModelLayerRegistry.registerModelLayer(PartygoerModel.LAYER, PartygoerModel::createLayer);
        Renderers.entity(FunDirector.PARTYGOER, PartygoerRenderer::new);
        ModelLayerRegistry.registerModelLayer(PartypooperRenderer.LAYER, PartypooperRenderer::layer);
        Renderers.entity(FunDirector.PARTYPOOPER, PartypooperRenderer::new);
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, id("rave_fuel"), (g, d) -> draw(g));
        ClientTickEvents.END_CLIENT_TICK.register(FunClient::tick);
    }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) { shown = trend = in = 0; return; }
        float want = FunBody.fuel(p), was = shown;
        shown = Mth.approach(shown, want, .006f);
        if (Math.abs(shown - was) > 1e-5) trend = shown > was ? 1 : -1;
        var c = mc.gameRenderer.mainCamera().position();
        in = Mth.approach(in, Fun.in(mc.level) && FunSmoke.in(mc.level, c.x, c.y, c.z) ? 1 : 0, .12f);
    }

    // ------------------------------------------------------------------ the bar

    /** Shown while you carry something with it in, or have it in you. */
    public static boolean visible() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.isSpectator()) return false;
        if (shown > .02f || FunBody.phase(p) != 0) return true;
        for (int i = 0; i < 9; i++) if (PARTY_FOOD.contains(p.getInventory().getItem(i).getItem())) return true;
        return false;
    }

    private static void draw(GuiGraphicsExtractor g) {
        if (!visible()) return;
        Minecraft mc = Minecraft.getInstance();
        int phase = FunBody.phase(mc.player), w = 82, h = 5, x = g.guiWidth() - w - 40, y = g.guiHeight() - 14 - (net.lal.backrooms.client.ToleranceHud.visible() ? 22 : 0);
        g.text(mc.font, "RAVE FUEL", x, y - 10, phase == 1 ? 0xFFff7ad0 : phase > 1 ? 0xFF8f9484 : 0xFFf0d0e4, true);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xC0101010);
        int col = phase > 1 ? 0xFF6f7a5c : 0xFF000000 | Mth.lerpInt(shown, 0x5a, 0xff) << 16 | Mth.lerpInt(shown, 0xff, 0x3c) << 8 | Mth.lerpInt(shown, 0x8c, 0xa0);
        g.fill(x, y, x + Math.round(w * shown), y + h, col);
        g.fill(x, y, x + Math.round(w * shown), y + 1, 0x40FFFFFF);
        g.text(mc.font, Math.round(shown * 100) + "%" + (trend > 0 ? " ▲" : trend < 0 && shown > 0 ? " ▼" : ""), x + w + 5, y - 2, 0xFFf0d0e4, true);
    }

    // ------------------------------------------------------------------ your eyes

    public static Identifier look() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.isSpectator() || mc.options.screenEffectScale().get() <= 0) return null;
        float s = FunBody.smoke(p);
        if (s >= FunBody.BLUR) return LOOK[s >= FunBody.WALK ? 2 : s >= FunBody.SLOW ? 1 : 0];
        int k = FunBody.phase(p);
        return k == 0 ? null : LOOK[2 + k];
    }

    /** With your head in it you see about seven blocks. */
    public static void fog(FogData d) {
        if (in < .01f) return;
        d.color.set(Mth.lerp(in, d.color.x, .47f), Mth.lerp(in, d.color.y, .44f), Mth.lerp(in, d.color.z, .49f), d.color.w);
        float end = 60 * (float) Math.pow(7f / 60, in);
        d.environmentalStart = Math.min(d.environmentalStart, 0);
        d.renderDistanceStart = Math.min(d.renderDistanceStart, 0);
        d.environmentalEnd = Math.min(d.environmentalEnd, end);
        d.renderDistanceEnd = Math.min(d.renderDistanceEnd, end);
    }

    // ------------------------------------------------------------------ your feet

    /** How much of a turn you get for moving the mouse. */
    public static double turning() {
        LocalPlayer p = Minecraft.getInstance().player;
        float s = p == null ? 0 : FunBody.smoke(p);
        return s < FunBody.SLOW ? 1 : Mth.clampedLerp((s - FunBody.SLOW) / 10, 1, .35);
    }

    /** Which way they go, if they're going by themselves; your own keys still count for a little. */
    public static Vec2 led(Vec2 keys, boolean crouching) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || crouching || p.isSpectator() || p.getAbilities().flying) return null;
        int to = p.getAttachedOrElse(FunBody.LED, 999);
        if (to == 999) return null;
        double a = Math.toRadians(to - p.getYRot());
        return new Vec2((float) -Math.sin(a) * .6f + keys.x * .35f, (float) Math.cos(a) * .6f + keys.y * .35f);
    }
}
