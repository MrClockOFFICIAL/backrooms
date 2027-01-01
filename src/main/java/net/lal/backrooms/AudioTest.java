package net.lal.backrooms;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * "/backrooms audio test <place>" (operators): plays every registered sound of a place near the player, one after another, each cut off after 8 seconds
 * with a one second gap and a chat line naming it. "/backrooms audio stop" ends it. [ANSWER 16 Dec]
 * A place is a list of sound-id prefixes ("a" matches "a" and "a.anything"). The sound is only tested here: nothing in the sandbox has ever heard it.
 */
public final class AudioTest {
    public static final int CUT_TICKS = 160, GAP_TICKS = 20;

    /** place name to id prefixes (within the backrooms namespace). */
    public static final Map<String, String[]> PLACES = new LinkedHashMap<>();
    static {
        PLACES.put("level0", new String[] {"ambient.backrooms.level0", "ambient.backrooms.crying", "block.backrooms.flickering_wallpaper", "block.backrooms.alloy_hum", "block.backrooms.pr", "block.backrooms.intercom"});
        PLACES.put("parking_lot", new String[] {"ambient.backrooms.level1", "ambient.backrooms.lot", "block.backrooms.l1"});
        PLACES.put("poolrooms", new String[] {"ambient.backrooms.poolrooms", "ambient.backrooms.pools"});
        PLACES.put("fisher_mill", new String[] {"ambient.backrooms.mill"});
        PLACES.put("den", new String[] {"ambient.backrooms.den"});
        PLACES.put("potholes", new String[] {"ambient.backrooms.potholes"});
        PLACES.put("motion", new String[] {"ambient.backrooms.motion", "level94"});
        PLACES.put("dreamworld", new String[] {"ambient.backrooms.dreamworld"});
        PLACES.put("collective", new String[] {"ambient.backrooms.collective"});
        PLACES.put("lattice", new String[] {"ambient.backrooms.lattice"});
        PLACES.put("studio", new String[] {"ambient.backrooms.studio"});
        PLACES.put("red_street", new String[] {"ambient.backrooms.street"});
        PLACES.put("exit", new String[] {"ambient.backrooms.exit"});
        PLACES.put("basement", new String[] {"ambient.backrooms.basement", "block.backrooms.pull_chain"});
        for (net.lal.backrooms.facility.DoorKind.Style s : net.lal.backrooms.facility.DoorKind.Style.values()) {                    // (each style's by itself: there are some two hundred and fifty of the doors' in all)
            java.util.List<String> l = new ArrayList<>(List.of("doors.bolt_" + s.id(), "doors.bolt_" + s.id() + "_far"));
            for (String e : new String[]{"slam_", "stop_"}) for (var k : net.lal.backrooms.facility.DoorKind.ALL) if (k.style() == s) for (String v : new String[]{"", "_far", "_hall"}) l.add("doors." + e + k.id() + v);
            PLACES.put("doors_" + s.id(), l.toArray(String[]::new));
        }
        PLACES.put("doors_all", new String[] {"doors"});
        PLACES.put("water_damage", new String[] {"ambient.backrooms.water"});
    }

    private static final class Session {
        final List<Identifier> ids;
        final String place;
        int index = -1, clock;
        Identifier playing;
        Session(String place, List<Identifier> ids) { this.place = place; this.ids = ids; }
    }

    private static final Map<UUID, Session> RUNNING = new ConcurrentHashMap<>();
    private static boolean registered;

    private AudioTest() {}

    public static void init() {
        if (registered) return;
        registered = true;
        ServerTickEvents.END_SERVER_TICK.register(AudioTest::tick);
    }

    /** Every registered sound of the place, sorted by id; empty for an unknown place. */
    public static List<Identifier> sounds(String place) {
        String[] prefixes = PLACES.get(place);
        List<Identifier> out = new ArrayList<>();
        if (prefixes == null) return out;
        for (Identifier id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            if (!BackroomsMod.MOD_ID.equals(id.getNamespace())) continue;
            String p = id.getPath();
            for (String pre : prefixes) if (p.equals(pre) || p.startsWith(pre + ".")) { out.add(id); break; }
        }
        out.sort(null);
        return out;
    }

    /** Starts (replacing any run of this player's); returns how many sounds will play, 0 if the place has none. */
    public static int start(ServerPlayer p, String place) {
        stop(p);
        List<Identifier> ids = sounds(place);
        if (ids.isEmpty()) return 0;
        RUNNING.put(p.getUUID(), new Session(place, ids));
        return ids.size();
    }

    public static boolean stop(ServerPlayer p) {
        Session s = RUNNING.remove(p.getUUID());
        if (s != null && s.playing != null) p.connection.send(new ClientboundStopSoundPacket(s.playing, SoundSource.MASTER));
        return s != null;
    }

    public static boolean running(ServerPlayer p) { return RUNNING.containsKey(p.getUUID()); }

    private static void tick(net.minecraft.server.MinecraftServer server) {
        if (RUNNING.isEmpty()) return;
        for (Map.Entry<UUID, Session> e : new ArrayList<>(RUNNING.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Session s = e.getValue();
            if (p == null) { RUNNING.remove(e.getKey()); continue; }
            if (s.clock-- > 0) continue;
            if (s.playing != null) {                                          // the cut: stop what is still sounding, then the gap
                p.connection.send(new ClientboundStopSoundPacket(s.playing, SoundSource.MASTER));
                s.playing = null;
                s.clock = GAP_TICKS;
                continue;
            }
            if (++s.index >= s.ids.size()) {
                RUNNING.remove(e.getKey());
                p.sendSystemMessage(Component.literal("Audio test of " + s.place + " done (" + s.ids.size() + " sounds).").withStyle(ChatFormatting.GOLD));
                continue;
            }
            Identifier id = s.ids.get(s.index);
            SoundEvent ev = BuiltInRegistries.SOUND_EVENT.getValue(id);
            if (ev != null) p.level().playSound(null, p.getX(), p.getY() + 1, p.getZ(), ev, SoundSource.MASTER, 1f, 1f);
            s.playing = id;
            s.clock = id.getPath().startsWith("doors.") ? CUT_TICKS / 2 : CUT_TICKS;
            p.sendSystemMessage(Component.literal((s.index + 1) + "/" + s.ids.size() + "  " + id.getPath()).withStyle(ChatFormatting.GRAY));
        }
    }
}
