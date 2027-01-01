package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.panel.api.PanelNet;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The panel on this side: its key (F8 unless you change it), its tabs, and the way to the server. */
public final class PanelClient {
    public static final KeyMapping KEY = new KeyMapping("key.backrooms.panel", InputConstants.KEY_F8, KeyMapping.Category.register(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "backrooms")));
    /** The tabs, in order. */
    static final List<Supplier<Page>> PAGES = new ArrayList<>();

    private PanelClient() {}

    public static void init() {
        KeyMappingHelper.registerKeyMapping(KEY);
        ClientPlayNetworking.registerGlobalReceiver(PanelNet.Answer.TYPE, (a, ctx) -> Link.answered(a));
        ClientPlayNetworking.registerGlobalReceiver(PanelNet.Push.TYPE, (a, ctx) -> Link.pushed(a));
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> Link.hangUp());
        Link.on("open", d -> open());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { while (KEY.consumeClick()) if (mc.player != null && mc.gui.screen() == null) open(); });
        PAGES.add(OverviewPage::new);
        PAGES.add(MapPage::new);
        PAGES.add(PlayersPage::new);
        PAGES.add(CreaturesPage::new);
        PAGES.add(EventsPage::new);
        PAGES.add(ItemsPage::new);
        PAGES.add(SoundsPage::new);
        PAGES.add(SettingsPage::new);
        PAGES.add(LogPage::new);
        Lines.init();
        Hearing.init();
    }

    static void open() {
        Minecraft mc = Minecraft.getInstance();
        if (!Link.here()) { tell("This server doesn't have the panel."); return; }
        if (PanelScreen.now() == null) mc.gui.setScreen(new PanelScreen());
    }

    static void tell(String s) {
        BackroomsMod.LOGGER.info("[panel] {}", s);
        var p = Minecraft.getInstance().player;
        if (p != null) p.sendOverlayMessage(Component.literal(s));
    }
}
