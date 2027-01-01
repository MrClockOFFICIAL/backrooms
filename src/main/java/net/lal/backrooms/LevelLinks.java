package net.lal.backrooms;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Every way between the levels. Each is declared once, in the code that makes it ({@code static final LevelLinks.Link WAY = LevelLinks.way(...)}), and that code says when it's
 * being used ({@link #by}). The admin panel's level graph is drawn from here and nowhere else; and whoever turns up in another level by a way nobody
 * declared is written in the log, so that a way can't be forgotten.
 */
public final class LevelLinks {
    /** Outside the backrooms altogether. */
    public static final String OUT = "overworld";

    /**
     * @param from   the level it's in ({@link Locator#LEVELS}' word, or {@link #OUT})
     * @param to     the level it goes to
     * @param how    what it is
     * @param rarity how often there's one (read afresh each time: some of it is in the config)
     * @param back   whether the same way goes back
     * @param secret not for viewers of the panel (as well as any way in or out of a secret level)
     */
    public record Link(String id, String from, String to, String how, Supplier<String> rarity, boolean back, boolean secret) {
        public boolean joins(String a, String b) { return from.equals(a) && to.equals(b) || back && from.equals(b) && to.equals(a); }
        public Link hidden() { Link l = new Link(id, from, to, how, rarity, back, true); ALL.put(id, l); return l; }
    }

    /** Somebody went somewhere. {@code link} is null if nobody knows how (a command of Minecraft's own). */
    public record Trip(long at, UUID who, String name, String from, String to, Link link) {}

    private static final Map<String, Link> ALL = new LinkedHashMap<>();
    /** Not ways: a command, and waking up after dying. */
    public static final Link COMMAND = new Link("command", "", "", "A command", () -> "", false, false), DEATH = new Link("death", "", "", "Died, and woke up", () -> "", false, false),
            RESET = new Link("reset", "", "", "The backrooms were reset", () -> "", false, false);

    private record Going(Link by, long until) {}

    private static final Map<UUID, Going> GOING = new HashMap<>();
    private static final Map<UUID, String> WHERE = new HashMap<>();
    /** The last few hundred trips, newest last. */
    public static final Deque<Trip> TRIPS = new ArrayDeque<>();
    /** Trips by a way nobody declared, as "from to": for the tests. */
    public static final List<String> UNKNOWN = new ArrayList<>();

    private LevelLinks() {}

    public static synchronized Link way(String id, String from, String to, String how, Supplier<String> rarity, boolean back) {
        Link l = new Link(id, from, to, how, rarity, back, false);
        if (ALL.put(id, l) != null) throw new IllegalStateException("Two ways called " + id);
        return l;
    }

    public static Link way(String id, String from, String to, String how, String rarity, boolean back) { return way(id, from, to, how, () -> rarity, back); }

    /** "1 in {n}", or never. */
    public static String oneIn(int n) { return n <= 0 ? "never" : n == 1 ? "always" : "1 in " + n; }

    public static List<Link> all() { return List.copyOf(ALL.values()); }

    /** The classes that declare ways: loaded at the start, so that all of them are known. (A test looks through the source for any that isn't here.) */
    private static final Class<?>[] MAKERS = {Noclip.class, Rifts.class, GeneratorBlock.class, net.lal.backrooms.gate.GateTravel.class, net.lal.backrooms.level0.ExitDoors.class,
            net.lal.backrooms.offices.Offices.class, net.lal.backrooms.offices.OfficeProps.class, net.lal.backrooms.home.HomeDoors.class, net.lal.backrooms.fun.FunDoors.class,
            net.lal.backrooms.fun.FunExits.class, net.lal.backrooms.fun.FunWays.class, net.lal.backrooms.studio.Studio.class, net.lal.backrooms.layers.Layers.class,
            net.lal.backrooms.pools.Poolrooms.class, net.lal.backrooms.level94.Level94.class, net.lal.backrooms.level94.Level94Trial.class, net.lal.backrooms.dreamworld.Dreamworld.class,
            net.lal.backrooms.level1.Level1.class, net.lal.backrooms.pipes.PipeArea.class, net.lal.backrooms.fisher_mill.TornWay.class, net.lal.backrooms.fisher_mill.FisherMillPortal.class,
            net.lal.backrooms.potholes.PotholesGeneratorBlock.class, net.lal.backrooms.potholes.ManholeBlock.class, net.lal.backrooms.collective.Collective.class,
            net.lal.backrooms.lattice.Lattice.class, net.lal.backrooms.clock.ClockDimension.class, net.lal.backrooms.longstair.LongStair.class, net.lal.backrooms.longstair.Ends.class,
            net.lal.backrooms.longstair.Perils.class};

    static void init() {
        for (Class<?> c : MAKERS) try { Class.forName(c.getName(), true, c.getClassLoader()); } catch (ClassNotFoundException e) { throw new IllegalStateException(e); }
        ServerTickEvents.END_SERVER_TICK.register(LevelLinks::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { GOING.clear(); WHERE.clear(); TRIPS.clear(); });
    }

    /** What a place is called: the word of the level it's in, {@link #OUT}, or for anywhere else in the world the dimension's id. */
    public static String word(Level level, double y) {
        for (Locator.Lvl l : Locator.LEVELS)
            if (l.dim() == level.dimension() && (l.dim() != BackroomsDims.LEVEL0 || Math.max(0, l.layer()) == Strata.at((int) Math.floor(y)))) return l.word();
        return level.dimension() == Level.OVERWORLD ? OUT : level.dimension().identifier().toString();
    }

    /** They're being taken somewhere by this, now or as soon as the other side is ready. */
    public static void by(Player p, Link l) {
        if (p instanceof ServerPlayer s) GOING.put(s.getUUID(), new Going(l, s.level().getServer().getTickCount() + 600));
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            String is = word(p.level(), p.getY()), was = WHERE.put(p.getUUID(), is);
            if (was == null || was.equals(is)) continue;
            Going g = GOING.remove(p.getUUID());
            Link by = g == null || g.until < server.getTickCount() ? null : g.by;
            if (by != null && !by.id.isEmpty() && !by.from.isEmpty() && !by.joins(was, is)) by = null;
            if (by == null) for (Link l : ALL.values()) if (l.joins(was, is)) { by = l; break; }                 // (on foot, by the stairs)
            TRIPS.addLast(new Trip(System.currentTimeMillis(), p.getUUID(), p.getGameProfile().name(), was, is, by));
            while (TRIPS.size() > 300) TRIPS.removeFirst();
            BackroomsMod.LOGGER.info("[links] {} to {}: {}", was, is, by == null ? "by no way anybody declared" : by.id);
            if (by == null) UNKNOWN.add(was + " " + is);
        }
    }
}
