package net.lal.backrooms.panel;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.panel.api.PanelApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;

/** What has been going on: who died and of what, who went where, whom Momo went for, what was found; and what the mod has had to say for itself in the game's log. */
public final class Doings {
    private Doings() {}

    private record Doing(long at, String kind, String what, boolean secret) {}
    private record Warning(long at, String what, int times) {}

    private static final Deque<Doing> ALL = new ArrayDeque<>();
    private static final Deque<Warning> WARNINGS = new ArrayDeque<>();
    private static final int MOST = 200, SLOW = 200;
    private static final Map<UUID, UUID> HUNTED = new HashMap<>();
    private static LevelLinks.Trip last;
    private static long slowAt;

    public static void add(String kind, String what, boolean secret) {
        synchronized (ALL) { ALL.addFirst(new Doing(System.currentTimeMillis(), kind, what, secret)); while (ALL.size() > MOST) ALL.removeLast(); }
    }

    /** Something an admin might want to know of. The same thing again only counts up. */
    public static void warn(String what) {
        synchronized (WARNINGS) {
            Warning w = WARNINGS.peekFirst();
            int n = 1;
            if (w != null && w.what.equals(what)) { n = w.times + 1; WARNINGS.removeFirst(); }
            WARNINGS.addFirst(new Warning(System.currentTimeMillis(), what, n));
            while (WARNINGS.size() > MOST) WARNINGS.removeLast();
        }
    }

    /** Somebody is in a level for the first time. */
    public static void found(ServerPlayer p) { add("place", name(p) + " is in " + Actions.title(LevelLinks.word(p.level(), p.getY())) + " for the first time", hidden(p)); }

    private static String name(ServerPlayer p) { return p.getGameProfile().name(); }
    private static boolean secret(String word) { Locator.Lvl v = Locator.level(word); return v != null && v.secret(); }
    private static boolean hidden(ServerPlayer p) { return secret(LevelLinks.word(p.level(), p.getY())); }

    static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((e, by) -> {
            if (!(e instanceof ServerPlayer p) || !BackroomsDims.isBackrooms(p.level())) return;
            boolean s = hidden(p) || by.getEntity() != null && Secrets.entity(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(by.getEntity().getType()).getPath());
            add("death", by.getLocalizedDeathMessage(p).getString() + " (" + Actions.title(LevelLinks.word(p.level(), p.getY())) + ")", s);
        });
        ServerTickEvents.END_SERVER_TICK.register(Doings::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { synchronized (ALL) { ALL.clear(); } synchronized (WARNINGS) { WARNINGS.clear(); } HUNTED.clear(); last = null; });
        var a = new AbstractAppender("BackroomsPanel", null, null, true, org.apache.logging.log4j.core.config.Property.EMPTY_ARRAY) {
            @Override public void append(LogEvent e) { if (e.getLevel().isMoreSpecificThan(Level.WARN)) warn(e.getMessage().getFormattedMessage()); }
        };
        a.start();
        if (LogManager.getLogger(BackroomsMod.LOGGER.getName()) instanceof org.apache.logging.log4j.core.Logger l) l.addAppender(a);

        PanelApi.op("doings", Rank.VIEWER, "The last {n} things that happened: deaths, trips between levels, Momo's hunts, places found.", (w, q) -> {
            ListTag l = new ListTag();
            int n = Math.clamp(q.getIntOr("n", 30), 1, MOST);
            synchronized (ALL) {
                for (Doing d : ALL) {
                    if (d.secret && !w.rank().secrets()) continue;
                    if (l.size() >= n) break;
                    CompoundTag t = new CompoundTag();
                    t.putLong("at", d.at);
                    t.putString("kind", d.kind);
                    t.putString("what", d.what);
                    l.add(t);
                }
            }
            CompoundTag d = new CompoundTag();
            d.put("l", l);
            return d;
        });
        PanelApi.op("warnings", Rank.MODERATOR, "What the mod has warned of since the server started: walls mended, spawns that failed, slow ticks.", (w, q) -> {
            ListTag l = new ListTag();
            synchronized (WARNINGS) {
                for (Warning d : WARNINGS) {
                    CompoundTag t = new CompoundTag();
                    t.putLong("at", d.at);
                    t.putString("what", d.what);
                    t.putInt("times", d.times);
                    l.add(t);
                }
            }
            CompoundTag d = new CompoundTag();
            d.put("l", l);
            return d;
        });
    }

    private static void tick(MinecraftServer s) {
        long now = System.nanoTime();
        long took = s.getTickTimesNanos()[s.getTickCount() % 100] / 1_000_000;
        if (took > SLOW && now - slowAt > 10_000_000_000L) { slowAt = now; warn("A tick took " + took + " ms (50 is as long as one should)"); }
        if (s.getTickCount() % 20 != 0) return;
        for (var L : s.getAllLevels()) if (BackroomsDims.isBackrooms(L)) for (var e : L.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(MomoEntity.class), q -> true)) {
            var t = e.brainState() == MomoState.HUNTING ? e.getTarget() : null;
            UUID of = t == null ? null : t.getUUID();
            if (of != null && !of.equals(HUNTED.get(e.getUUID())) && t instanceof ServerPlayer p) add("hunt", "Momo went after " + name(p) + " (" + Actions.title(LevelLinks.word(L, p.getY())) + ")", hidden(p));
            if (of == null) HUNTED.remove(e.getUUID()); else HUNTED.put(e.getUUID(), of);
        }
        LevelLinks.Trip end = LevelLinks.TRIPS.peekLast();
        if (end == last) return;
        boolean after = last == null || !LevelLinks.TRIPS.contains(last);
        for (LevelLinks.Trip t : LevelLinks.TRIPS) {
            if (!after) { after = t == last; continue; }
            if (t.link() == LevelLinks.DEATH) continue;
            boolean out = t.to().equals(LevelLinks.OUT) && t.link() != null && t.link() != LevelLinks.COMMAND && t.link() != LevelLinks.RESET;
            add(out ? "exit" : "trip", t.name() + (out ? " got out of " + Actions.title(t.from()) : " went from " + Actions.title(t.from()) + " to " + Actions.title(t.to())) + (t.link() == null ? "" : ": " + t.link().how()),
                    secret(t.from()) || secret(t.to()) || t.link() != null && t.link().secret());
        }
        last = end;
    }
}
