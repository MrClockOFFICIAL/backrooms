package net.lal.backrooms.momo.phone;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.mind.Director;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * "momo is typing..." and nothing sent. She types only while her chat is not on their screen: opening it stops her, and after it is shut she may start again, or
 * send what she was writing. The phone asks the server for the open chat every few seconds, and our half of the client says so too (with no signal the phone doesn't ask).
 */
final class PhoneTyping {
    private PhoneTyping() {}

    private static final class Tease {
        long until, again;
        boolean shown, looked;
        int next;
    }

    private static final Map<UUID, Tease> TEASES = new HashMap<>();
    /** When each player's phone last asked for her chat (server ticks). */
    private static final Map<UUID, Integer> OPEN = new HashMap<>();
    private static final Random RNG = new Random();
    /** The phone asks every five seconds. */
    static final int OPEN_FOR = 130;

    static void reset() {
        TEASES.clear();
        OPEN.clear();
    }

    /** From the bridge: this player's phone just asked for her chat. */
    static void opened(ServerPlayer p) {
        int now = p.level().getServer().getTickCount();
        OPEN.put(p.getUUID(), now);
        Tease t = TEASES.get(p.getUUID());
        if (t != null && t.shown) hide(p, t, now);
    }

    static boolean chatOpen(ServerPlayer p) {
        Integer at = OPEN.get(p.getUUID());
        return at != null && p.level().getServer().getTickCount() - at < OPEN_FOR;
    }

    static boolean teasing(ServerPlayer p) {
        return TEASES.containsKey(p.getUUID());
    }

    static boolean showing(ServerPlayer p) {
        Tease t = TEASES.get(p.getUUID());
        return t != null && t.shown;
    }

    static void start(ServerPlayer p) {
        MomoConfig.Phone c = MomoConfig.get().phone;
        Tease t = new Tease();
        long now = p.level().getServer().getTickCount();
        t.until = now + 20L * (c.typingMinSeconds + RNG.nextInt(Math.max(1, c.typingMaxSeconds - c.typingMinSeconds + 1)));
        TEASES.put(p.getUUID(), t);
    }

    static void stop(ServerPlayer p) {
        Tease t = TEASES.remove(p.getUUID());
        if (t != null && t.shown) PhoneFx.send(p, "typing", 0);
    }

    private static void hide(ServerPlayer p, Tease t, long now) {
        t.shown = false;
        t.looked = true;
        t.again = now + 200 + RNG.nextInt(500);
        PhoneFx.send(p, "typing", 0);
    }

    /** Every ten ticks or so. */
    static void tick(MinecraftServer s) throws Exception {
        if (TEASES.isEmpty()) return;
        long now = s.getTickCount();
        for (UUID id : java.util.List.copyOf(TEASES.keySet())) {
            Tease t = TEASES.get(id);
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p == null) { TEASES.remove(id); continue; }
            if (PhoneRules.silent(p)) { if (t.shown) PhoneFx.send(p, "typing", 0); TEASES.remove(id); continue; }
            boolean open = chatOpen(p);
            if (t.shown && open) { hide(p, t, now); continue; }
            if (t.looked && !open) {                                                               // they gave up and shut the chat
                t.looked = false;
                t.again = Math.max(t.again, now + 100 + RNG.nextInt(300));
                if (RNG.nextDouble() < MomoConfig.get().phone.typingThenSendChance) t.next = 1;       // and what she was writing comes after all
            }
            if (!t.shown && !open && now >= t.again) {
                if (t.next == 1) {
                    TEASES.remove(id);
                    PhoneState.Player me = PhoneState.get(s).of(id);
                    String l = PhoneSlots.from(p, me, "after_typing", Map.of());
                    if (l != null && PhoneRules.canText(s, p)) MomoPhone.send(p, l);
                    continue;
                }
                if (now >= t.until) { TEASES.remove(id); continue; }                               // the dots just don't come back
                t.shown = true;
                PhoneFx.send(p, "typing", 1);
                MomoPhone.banner(p, MomoPhone.NAME, "is typing...");
            }
            if (t.shown && now >= t.until) { TEASES.remove(id); PhoneFx.send(p, "typing", 0); continue; }
            if (t.shown && now % 600 < 10) Director.textedPressure(p, 200);                        // she is thinking about them
        }
    }
}
