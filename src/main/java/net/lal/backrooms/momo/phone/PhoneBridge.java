package net.lal.backrooms.momo.phone;

import java.util.Set;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the small mixins into the phone mod ask (no phone class is named here). The phone checks signal and the message allowance before it lets a player use
 * Messages; for the requests that concern her chat (or just reading) in a place where she can be texted, those two checks are waved through. Nothing else is: texting
 * anyone else, or anywhere else, still fails as usual.
 */
public final class PhoneBridge {
    private PhoneBridge() {}

    /** Counts how many of the mixins were applied this session (shown by /momo phone status). */
    public static volatile int mixinsSeen;

    private static final ThreadLocal<Boolean> WAVE = ThreadLocal.withInitial(() -> false);
    private static MinecraftServer server;
    private static final Set<String> READING = Set.of("LIST", "THREAD", "PROFILE");

    public static void server(MinecraftServer s) {
        server = s;
    }

    /** Start of a Messages request from a player: decides whether the signal and allowance checks are waved through for this one. */
    public static void begin(Object payload, Object ctx) {
        boolean wave = false;
        try {
            ServerPlayer player = (ServerPlayer) Class.forName("com.nathan.mobilenetworks.ModNetwork").getDeclaredMethod("sender", Class.forName("com.nathan.mobilenetworks.platform.IPayloadContext")).invoke(null, ctx);
            if (player != null && server != null && PhoneSupport.active()) {
                PhoneState.Player st = PhoneState.get(server).players.get(player.getUUID().toString());
                if (st != null && st.revealed) {
                    JsonObject o = JsonParser.parseString((String) payload.getClass().getMethod("json").invoke(payload)).getAsJsonObject();
                    String action = o.has("action") ? o.get("action").getAsString() : "";
                    String target = o.has("target") ? o.get("target").getAsString() : "";
                    if (action.equals("THREAD") && isHerChat(st, target)) PhoneTyping.opened(player);       // (anywhere: they may have left the backrooms while she was typing)
                    wave = PhoneRules.canText(server, player) && (READING.contains(action) || ("REPLY".equals(action) && isHerChat(st, target)));
                }
            }
        } catch (Throwable ignored) {
        }
        WAVE.set(wave);
    }

    public static void end() {
        WAVE.set(false);
    }

    public static boolean waving() {
        return WAVE.get();
    }

    private static boolean isHerChat(PhoneState.Player st, String chatId) {
        return !st.chat.isEmpty() && st.chat.equals(chatId);
    }

    /** The repository is about to store a player's reply: refuses it as not delivered where she can't be texted (or the chat is not hers to answer). */
    public static void checkReply(String player, String chatId) {
        if (server == null) return;
        PhoneState st = PhoneState.get(server);
        for (var e : st.players.entrySet()) {
            if (!e.getValue().chat.equals(chatId)) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(java.util.UUID.fromString(e.getKey()));
            if (p == null) return;
            if (!PhoneRules.canText(server, p)) throw new IllegalArgumentException("Not delivered");
            return;
        }
    }
}
