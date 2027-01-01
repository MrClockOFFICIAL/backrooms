package net.lal.backrooms.panel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.panel.api.PanelApi;
import net.lal.backrooms.panel.api.PanelNet;
import net.minecraft.nbt.CompoundTag;

/** The admin panel, "Backrooms Control": puts the operations in place and carries them to and from the game's own screen. */
public final class Panel {
    private Panel() {}

    /** Test hook: how many requests have been turned away. */
    public static int refused;
    /** Who has it open, and the last time their panel said anything. */
    static final Map<UUID, Long> OPEN = new HashMap<>();

    public static void init() {
        PayloadTypeRegistry.serverboundPlay().register(PanelNet.Ask.TYPE, PanelNet.Ask.CODEC);
        PayloadTypeRegistry.clientboundPlay().registerLarge(PanelNet.Answer.TYPE, PanelNet.Answer.CODEC, 16 << 20);
        PayloadTypeRegistry.clientboundPlay().registerLarge(PanelNet.Push.TYPE, PanelNet.Push.CODEC, 4 << 20);
        ServerPlayNetworking.registerGlobalReceiver(PanelNet.Ask.TYPE, (a, ctx) -> {
            var p = ctx.player();
            PanelApi.ask(PanelApi.Caller.of(p), a.version(), a.op(), a.args(), (e, d) -> {
                if (e.equals("refused")) refused++;
                if (ServerPlayNetworking.canSend(p, PanelNet.Answer.TYPE)) ServerPlayNetworking.send(p, new PanelNet.Answer(a.id(), e.length() > 250 ? e.substring(0, 250) : e, d));
            });
        });
        ServerLifecycleEvents.SERVER_STARTED.register(PanelLog::open);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { PanelLog.close(); PanelApi.forget(); OPEN.clear(); });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> OPEN.remove(h.player.getUUID()));
        Search.init();
        basics();
        Overview.init();
        Graph.init();
        net.lal.backrooms.panel.map.Maps.init();
        Actions.init();
        People.init();
        Creatures.init();
        Doings.init();
        Happen.init();
        World.init();
        Things.init();
        Sounds.init();
        Tuning.init();
    }

    private static void basics() {
        PanelApi.op("hello", Rank.VIEWER, "Opens the panel: your rank, the mod's version, and the levels you may know of.", (w, a) -> {
            CompoundTag d = new CompoundTag();
            d.putString("rank", w.rank().name());
            d.putString("name", w.name());
            d.putBoolean("secrets", w.rank().secrets());
            d.putString("version", net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(BackroomsMod.MOD_ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?"));
            if (w.id() != null) OPEN.put(w.id(), System.currentTimeMillis());
            return d;
        });
        PanelApi.op("bye", Rank.VIEWER, "The panel's been closed.", (w, a) -> { OPEN.remove(w.id()); return new CompoundTag(); });
        PanelApi.op("search", Rank.VIEWER, "Looks for {text} in everything there is.", (w, a) -> Search.find(w, a.getStringOr("text", ""), Math.clamp(a.getIntOr("n", 24), 1, 60)));
        PanelApi.op("log", Rank.MODERATOR, "What admins have done, newest first: {kind}, {find}, from entry {from}, {n} of them.",
                (w, a) -> PanelLog.read(a.getStringOr("kind", ""), a.getStringOr("find", ""), Math.max(0, a.getIntOr("from", 0)), Math.clamp(a.getIntOr("n", 50), 1, 200)));
        PanelApi.op("log.undo", Rank.ADMIN, "Takes back entry {id}, if it can be.", (w, a) -> PanelLog.undo(w, a.getLongOr("id", 0)));
    }
}
