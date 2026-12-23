package net.lal.backrooms.momo.phone;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * She calls instead of texting. The phone shows its own incoming call from her and rings; it stops before anyone answers, or the moment they try to. What is left is a
 * missed call, and often a voicemail, written out the way a phone does it. The call only exists on that player's phone: it never enters the phone mod's own calls.
 */
public final class PhoneCalls {
    private PhoneCalls() {}

    private static final Random RNG = new Random();
    /** The phone takes nine characters at most here (more, and the packet fails and throws the player out). */
    private static final String SHORT = MomoPhone.NUMBER.length() <= 9 ? MomoPhone.NUMBER : MomoPhone.NUMBER.substring(MomoPhone.NUMBER.length() - 8);

    private static final class Ringing {
        UUID id;
        long end;
        boolean voicemail;
    }

    private record Planned(UUID who, long at, boolean voicemail) {}

    private static final Map<UUID, Ringing> RINGING = new HashMap<>();
    private static final List<Planned> PLANNED = new ArrayList<>();
    /** Test hooks: calls rung, missed calls shown, voicemails left. */
    static int rung, missed, voicemails;

    private static Method toPlayer;
    private static Constructor<?> payload, view;
    private static Object incoming, ended, closed;
    private static boolean linked, works;

    static void reset() {
        RINGING.clear();
        PLANNED.clear();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean link() {
        if (linked) return works;
        linked = true;
        try {
            Class<?> st = Class.forName("com.nathan.mobilenetworks.calls.CallEngine$State"), v = Class.forName("com.nathan.mobilenetworks.calls.CallEngine$View");
            incoming = Enum.valueOf((Class<Enum>) st, "INCOMING");
            ended = Enum.valueOf((Class<Enum>) st, "ENDED");
            closed = Enum.valueOf((Class<Enum>) st, "CLOSED");
            view = v.getDeclaredConstructor(UUID.class, UUID.class, String.class, String.class, st, long.class, boolean.class);
            view.setAccessible(true);
            payload = Class.forName("com.nathan.mobilenetworks.PhoneCalls$CallStatePayload").getDeclaredConstructor(v);
            payload.setAccessible(true);
            for (Method m : Class.forName("com.nathan.mobilenetworks.ModNetwork").getDeclaredMethods()) if (m.getName().equals("sendToPlayer") && m.getParameterCount() == 2) toPlayer = m;
            toPlayer.setAccessible(true);
            works = true;
        } catch (Throwable t) {
            net.lal.backrooms.BackroomsMod.LOGGER.warn("Momo phone: calls can't be shown on this version of the phone ({}); she only leaves missed calls.", t.toString());
        }
        return works;
    }

    private static void show(ServerPlayer p, UUID id, Object state) throws Exception {
        toPlayer.invoke(null, p, payload.newInstance(view.newInstance(id, UUID.nameUUIDFromBytes("backrooms-momo-caller".getBytes()), MomoPhone.NAME, SHORT, state, 0L, false)));
    }

    /** Rings now. {@code voicemail}: whether she leaves one. */
    static void call(ServerPlayer p, boolean voicemail) throws Exception {
        if (RINGING.containsKey(p.getUUID())) return;
        Ringing r = new Ringing();
        r.id = UUID.randomUUID();
        r.voicemail = voicemail;
        long now = p.level().getServer().getTickCount();
        r.end = now + 70 + RNG.nextInt(40);
        RINGING.put(p.getUUID(), r);
        rung++;
        PhoneFx.send(p, "call", 1);                                                              // before the ring, so that a phone on silent keeps quiet
        if (link()) show(p, r.id, incoming);
        PhoneBuzz.arrived(p, true);
    }

    static void later(ServerPlayer p, long ticks, boolean voicemail) {
        PLANNED.add(new Planned(p.getUUID(), p.level().getServer().getTickCount() + ticks, voicemail));
    }

    static boolean ringing(ServerPlayer p) {
        return RINGING.containsKey(p.getUUID());
    }

    /** From the mixins: the player pressed answer or decline. If it is her call it ends right there (and it never reaches the phone's own calls). */
    public static boolean touched(UUID player, UUID callId) {
        Ringing r = RINGING.get(player);
        if (r == null || !r.id.equals(callId)) return false;
        r.end = 0;
        return true;
    }

    static void tick(MinecraftServer s) throws Exception {
        long now = s.getTickCount();
        for (Planned c : List.copyOf(PLANNED)) if (c.at <= now) {
            PLANNED.remove(c);
            ServerPlayer p = s.getPlayerList().getPlayer(c.who);
            if (p != null && PhoneRules.canText(s, p)) call(p, c.voicemail);
        }
        for (UUID id : List.copyOf(RINGING.keySet())) {
            Ringing r = RINGING.get(id);
            if (now < r.end) continue;
            RINGING.remove(id);
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p == null) continue;
            if (link()) {
                show(p, r.id, ended);
                show(p, r.id, closed);
            }
            PhoneFx.send(p, "call", 0);
            missed++;
            MomoPhone.banner(p, MomoPhone.NAME, "Missed call");
            MomoPhone.note(p, "Missed call");
            if (r.voicemail) {
                PhoneState.Player me = PhoneState.get(s).of(id);
                String l = PhoneSlots.from(p, me, me.quietUntil > 0 || System.currentTimeMillis() - me.floodedAt < 120000 ? "after_a_silence" : "voicemail", Map.of());
                if (l != null) { voicemails++; MomoPhone.send(p, l, true); }
            }
        }
    }

    /** "Voicemail (0:14): ...", as long as it would take to say. */
    static String transcript(String line) {
        int sec = Math.max(3, Math.min(59, (int) Math.round(line.split(" ").length * 0.42 + 2 + (line.contains("[silence]") ? 4 : 0) + RNG.nextInt(3))));
        return "Voicemail (0:" + (sec < 10 ? "0" : "") + sec + "): " + line;
    }
}
