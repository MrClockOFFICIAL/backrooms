package net.lal.backrooms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

/**
 * Ground asked for ahead of time. Every area here is built with blocks set on the server's own thread, and setting (or reading) a block in a chunk that
 * isn't loaded stops the whole game until it is, one chunk after another: seconds, for a section of Level 0. So whoever is about to build somewhere asks
 * for its chunks first ({@link #ready}), and whoever is about to be sent there waits, still playing, until they are in ({@link #when}).
 */
public final class Ahead {
    /** A chunk ticket lasts 300 ticks: asked for again well before that. */
    private static final int AGAIN = 200;
    /** After this long, a traveller goes anyway, loaded or not. */
    private static final int PATIENCE = 1200;

    /** Building looks a little over the edge: at the wall shared with next door, and at the neighbours of the blocks it sets. */
    private static final int EDGE = 4;
    /** While someone waits, the server gives the loading this much of each tick (a tick is 50 ms). */
    private static final long PUSH = 20_000_000L;

    /** An area of a level, in blocks (inclusive). */
    public record Area(int x0, int z0, int x1, int z1) {
        public static Area around(double x, double z, int r) {
            int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
            return new Area(bx - r, bz - r, bx + r, bz + r);
        }

        /** A section of Level 0 (or of a layer under it). */
        public static Area tile(int tx, int tz) {
            int T = BackroomsGenerator.TILE;
            return new Area(tx * T - EDGE, tz * T - EDGE, tx * T + BackroomsGenerator.SIZE + EDGE, tz * T + BackroomsGenerator.SIZE + EDGE);
        }

        /** A square cell of a level built in cells. */
        public static Area cell(int i, int j, int size) {
            return new Area(i * size - 1, j * size - 1, i * size + size, j * size + size);
        }
    }

    private record Asked(ResourceKey<Level> level, Area area) {}

    private record Trip(ServerPlayer who, ServerLevel to, Area area, int since, Runnable go) {}

    private static final Map<Asked, Integer> ASKED = new HashMap<>();
    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    private Ahead() {}

    public static boolean loaded(ServerLevel L, Area a) {
        for (int cx = a.x0 >> 4; cx <= a.x1 >> 4; cx++)
            for (int cz = a.z0 >> 4; cz <= a.z1 >> 4; cz++)
                if (L.getChunkSource().getChunkNow(cx, cz) == null) return false;
        return true;
    }

    /** Whether every chunk of an area is loaded. If not, they're asked for (loaded in the background, and kept a while): try again on a later tick. */
    public static boolean ready(ServerLevel L, Area a) {
        if (loaded(L, a)) return true;
        int now = L.getServer().getTickCount();
        Asked key = new Asked(L.dimension(), a);
        Integer asked = ASKED.get(key);
        if (asked == null || now - asked > AGAIN || now < asked) {
            ASKED.values().removeIf(t -> now - t > AGAIN || now < t);
            ASKED.put(key, now);
            int cx0 = a.x0 >> 4, cx1 = a.x1 >> 4, cz0 = a.z0 >> 4, cz1 = a.z1 >> 4;
            int mx = (cx0 + cx1) >> 1, mz = (cz0 + cz1) >> 1, r = Math.max(cx1 - mx, cz1 - mz);
            L.getChunkSource().addTicketAndLoadWithRadius(TicketType.PORTAL, new ChunkPos(mx, mz), r);
        }
        return false;
    }

    /**
     * Does {@code go} (which sends the player somewhere in {@code area}, building it if need be) as soon as the area is loaded: now, if it is. The player
     * goes on playing where they are meanwhile. A new trip takes the place of one still waiting. Returns whether it was done at once.
     */
    public static boolean when(ServerPlayer p, ServerLevel to, Area area, Runnable go) {
        TRIPS.remove(p.getUUID());
        if (ready(to, area)) {
            go.run();
            return true;
        }
        TRIPS.put(p.getUUID(), new Trip(p, to, area, to.getServer().getTickCount(), go));
        return false;
    }

    /** Whether this player is on their way somewhere, waiting for the ground. */
    public static boolean waiting(ServerPlayer p) {
        return TRIPS.containsKey(p.getUUID());
    }

    public static void tick(MinecraftServer server) {
        if (TRIPS.isEmpty()) return;
        List<Trip> now = new ArrayList<>();
        var it = TRIPS.values().iterator();
        while (it.hasNext()) {
            Trip t = it.next();
            // gone, or died and came back as someone new, or the place is being made over: no trip
            if (server.getPlayerList().getPlayer(t.who.getUUID()) != t.who || !t.who.isAlive() || BackroomsReset.busy) {
                BackroomsMod.LOGGER.info("{}'s trip to {} is off (alive {}, being made over {})", t.who.getPlainTextName(), t.to.dimension().identifier().getPath(), t.who.isAlive(), BackroomsReset.busy);
                it.remove();
                continue;
            }
            if (!ready(t.to, t.area) && server.getTickCount() - t.since < PATIENCE) continue;
            it.remove();
            now.add(t);
        }
        for (Trip t : now) t.go.run();
        if (TRIPS.isEmpty()) return;
        long until = System.nanoTime() + PUSH;                                   // the main thread's share of the loading, first in line
        while (System.nanoTime() < until) {
            boolean did = false;
            for (Trip t : TRIPS.values()) did |= t.to.getChunkSource().pollTask();
            if (!did) java.util.concurrent.locks.LockSupport.parkNanos(200_000L);
        }
    }

    public static void clear() {
        ASKED.clear();
        TRIPS.clear();
    }

    /**
     * How far (in chunks) a level is worth loading and sending: to the end of its fog, and a little over. Beyond that nothing can be seen, and Level 0's
     * chunks are 1024 blocks tall: at a render distance of 32 the server made over four thousand of them round everyone who came in.
     */
    public static int farthest(ResourceKey<Level> dim) {
        if (!BackroomsDims.isBackrooms(dim)) return 32;
        int fog = dim == BackroomsDims.LEVEL0 || dim == net.lal.backrooms.level1.Level1.KEY ? 170
                : dim == net.lal.backrooms.pools.Poolrooms.KEY ? 190
                : dim == net.lal.backrooms.level94.Level94.KEY ? 420
                : dim == net.lal.backrooms.dreamworld.Dreamworld.KEY ? 420
                : 150;                                                            // (The Collective's; the rest are thicker)
        return Math.min(32, (fog + 15) / 16 + 2);
    }
}
