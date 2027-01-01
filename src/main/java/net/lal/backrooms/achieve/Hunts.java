package net.lal.backrooms.achieve;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Who is after whom. A creature says so every tick it's after somebody ({@link #after}), and when it hasn't said so for a while (it gave up, lost them, went away or was killed)
 * and they're alive and still in that level, they've survived it. Leaving the level isn't surviving.
 */
public final class Hunts {
    private Hunts() {}

    /** A hunt shorter than this isn't one; and it's over once nothing's been heard of it for so long (ticks). */
    static final int LEAST = 40, QUIET = 60;

    private static final class Hunt { UUID who; String kind; ResourceKey<Level> where; long since, last, quiet; }
    private static final Map<UUID, Hunt> ON = new HashMap<>();

    public static void after(Entity by, String kind, LivingEntity whom) { after(by, kind, whom, QUIET); }

    /** As above, for one that stands still for so long at a time without having given up. */
    public static void after(Entity by, String kind, LivingEntity whom, int quiet) {
        if (!(whom instanceof ServerPlayer p) || !Feats.counts(p) || !p.isAlive()) return;
        long now = p.level().getServer().getTickCount();
        Hunt h = ON.get(by.getUUID());
        if (h == null || !h.who.equals(p.getUUID())) { h = new Hunt(); h.who = p.getUUID(); h.kind = kind; h.since = now; ON.put(by.getUUID(), h); }
        h.last = now;
        h.quiet = quiet;
        h.where = p.level().dimension();
    }

    static void died(ServerPlayer p) { ON.values().removeIf(h -> h.who.equals(p.getUUID())); }
    static void clear() { ON.clear(); }

    static void tick(MinecraftServer s) {
        long now = s.getTickCount();
        for (Iterator<Hunt> i = ON.values().iterator(); i.hasNext(); ) {
            Hunt h = i.next();
            ServerPlayer p = s.getPlayerList().getPlayer(h.who);
            if (p == null || !p.isAlive() || p.level().dimension() != h.where) { i.remove(); continue; }
            if (now - h.last < h.quiet) continue;
            i.remove();
            if (h.last - h.since < LEAST) continue;
            Feats.fire(Feats.SURVIVED_HUNT, p, h.kind);
            if (h.kind.equals("momo")) Feats.fire(Feats.MOMO, p, "hunts", Tally.of(p).add("visit.momo_hunts", 1));
        }
    }
}
