package net.lal.backrooms.achieve;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Something that comes, and goes: those who were there when it came, stayed in that level and are alive when it goes have been through it. */
public final class Through {
    private Through() {}

    private static final Map<String, Set<UUID>> IN = new HashMap<>();

    public static void joined(String event, ServerPlayer p) { if (Feats.counts(p) && p.isAlive()) IN.computeIfAbsent(event, k -> new HashSet<>()).add(p.getUUID()); }
    public static boolean in(String event, ServerPlayer p) { Set<UUID> s = IN.get(event); return s != null && s.contains(p.getUUID()); }

    /** It has gone, for one of them. */
    public static void over(String event, ServerPlayer p) {
        Set<UUID> s = IN.get(event);
        if (s != null && s.remove(p.getUUID()) && p.isAlive()) Feats.fire(Feats.EVENT_SURVIVED, p, event);
    }

    /** It has gone, for everybody in that level; anybody who isn't there missed it. */
    public static void over(String event, ServerLevel L) {
        for (ServerPlayer p : L.players()) over(event, p);
        IN.remove(event);
    }

    /** They died, or left the level. */
    static void lost(ServerPlayer p) { IN.values().forEach(s -> s.remove(p.getUUID())); }
    static void clear() { IN.clear(); }
}
