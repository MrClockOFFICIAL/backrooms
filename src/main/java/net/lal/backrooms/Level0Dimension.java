package net.lal.backrooms;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

/**
 * Level 0's own dimension (with the poolrooms under it). Ways in from outside: a Backrooms
 * Generator or a Full Backrooms Generator used anywhere else builds Level 0 at the same spot in
 * this dimension and puts you there; {@code /backrooms} drops you somewhere random in it.
 *
 * <p>Once you're in, it goes on: whenever someone walks within {@link #REACH} blocks of the edge
 * of the backrooms, the next section along is built (one at a time, a couple of seconds apart),
 * so Level 0 never runs out.
 */
public final class Level0Dimension {
    /** How near the edge of what's built you have to come for the next section to be built. */
    public static final int REACH = 48;
    /** Ticks between new sections (each takes a moment to build). */
    public static final int GAP = 40;
    /** Test hook: no sections built on the walk. */
    public static volatile boolean paused;

    private static final Map<UUID, Long> lastBuilt = new HashMap<>();
    private static long lastAny;

    private Level0Dimension() {}

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(BackroomsDims.LEVEL0);
    }

    /**
     * Puts a player into Level 0 at {@code pos} (same coordinates, in Level 0's dimension): into
     * the section already there, or a new one built for them. Returns the layout built, or null if
     * there was one already.
     */
    public static BackroomsGenerator.Layout enter(Player player, BlockPos pos, RandomSource r) {
        ServerLevel L0 = level(player.level().getServer());
        BackroomsTiles tiles = BackroomsTiles.get(L0);
        int tx = Math.floorDiv(pos.getX(), BackroomsGenerator.TILE), tz = Math.floorDiv(pos.getZ(), BackroomsGenerator.TILE);
        if (tiles.has(tx, tz)) {
            BlockPos spot = openSpot(L0, tx, tz, r);
            BackroomsDims.send(player, L0, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, player.getYRot());
            return null;
        }
        BackroomsGenerator.Layout L = BackroomsGenerator.generate(L0, pos, r, false);
        BlockPos spawn = L.spawn != null ? L.spawn : openSpot(L0, tx, tz, r);
        BackroomsDims.send(player, L0, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot());
        return L;
    }

    /**
     * Which of Level 0's floors you arrive on from the overworld, by how high you were: the world's height
     * (-64 to 320) split into twelve bands, so deep in a cave is the bottom floor and up a mountain the top.
     */
    public static int arrivalFloor(double overworldY) {
        return 0;                                       // [ANSWER 19 Dec] always the lowest floor, whatever the height
    }

    /** Somewhere to stand in a built section: on its floor (any of its floors), with headroom. */
    public static BlockPos openSpot(ServerLevel L0, int tx, int tz, RandomSource r) {
        return openSpot(L0, tx, tz, 0, r);
    }

    /** Somewhere to stand on floor k of a section (new-style sections; old ones have just the one), built first if need be. */
    public static BlockPos openSpot(ServerLevel L0, int tx, int tz, int k, RandomSource r) {
        BackroomsTiles tiles = BackroomsTiles.get(L0);
        Integer floor = tiles.floorY(tx, tz);
        if (floor != null && tiles.isV3(tx, tz)) {                              // the Level 0 update: one main floor; where you arrive no longer depends on height
            if (!tiles.hasFloor(tx, tz, floor)) BackroomsGenerator.generateFloor(L0, tx, tz, 0, floor, null, r);
        } else if (floor != null && tiles.isV2(tx, tz)) {
            floor += k * net.lal.backrooms.level0.L0Config.PITCH;
            if (!tiles.hasFloor(tx, tz, floor)) BackroomsGenerator.generateFloor(L0, tx, tz, k, tiles.floorY(tx, tz), null, r);
        }
        int y = floor == null ? 64 : floor + 1;
        for (int t = 0; t < 400; t++) {
            int x = tx * BackroomsGenerator.TILE + 3 + r.nextInt(BackroomsGenerator.TILE - 6), z = tz * BackroomsGenerator.TILE + 3 + r.nextInt(BackroomsGenerator.TILE - 6);
            BlockPos p = new BlockPos(x, y, z);
            L0.getChunk(p);
            if (L0.getBlockState(p).isAir() && L0.getBlockState(p.above()).isAir() && L0.getBlockState(p.below()).isFaceSturdy(L0, p.below(), net.minecraft.core.Direction.UP)) return p;
        }
        return new BlockPos(tx * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2, y, tz * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2);
    }

    /**
     * A random part of Level 0: a random section among those within {@code spread} sections of the
     * middle (built for you if it isn't yet), and a random open spot in it.
     */
    public static BlockPos randomSpot(ServerLevel L0, RandomSource r, int spread) {
        BackroomsTiles tiles = BackroomsTiles.get(L0);
        int tx = r.nextInt(2 * spread + 1) - spread, tz = r.nextInt(2 * spread + 1) - spread;
        if (!tiles.has(tx, tz)) {
            // line it up with a neighbour if there is one, else a floor at the usual height
            BlockPos at = new BlockPos(tx * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2, 65, tz * BackroomsGenerator.TILE + BackroomsGenerator.TILE / 2);
            BackroomsGenerator.generate(L0, at, r, false);
        }
        return openSpot(L0, tx, tz, r);
    }

    /**
     * Once in a while: build what's about to be needed. In a new-style section, the floor you're on and the ones
     * just above and below; and, near an edge, the section next door on your floor. (Old sections: as before.)
     */
    public static void tick(MinecraftServer server) {
        if (paused) return;
        ServerLevel L0 = level(server);
        if (L0 == null || L0.players().isEmpty()) return;
        net.lal.backrooms.level0.WaterDamage.events(L0);
        net.lal.backrooms.lodger.Lodger.events(L0);
        net.lal.backrooms.stilllife.StillLifeDirector.events(L0);
        net.lal.backrooms.baylin.BaylinDirector.level0(L0);
        long now = L0.getGameTime();
        if (now - lastAny < GAP) return;
        BackroomsTiles tiles = BackroomsTiles.get(L0);
        for (ServerPlayer p : L0.players()) {
            if (p.isSpectator()) continue;
            int tx = Math.floorDiv(p.getBlockX(), BackroomsGenerator.TILE), tz = Math.floorDiv(p.getBlockZ(), BackroomsGenerator.TILE);
            Integer f = tiles.floorY(tx, tz);
            if (f == null) continue;
            int lx = p.getBlockX() - tx * BackroomsGenerator.TILE, lz = p.getBlockZ() - tz * BackroomsGenerator.TILE;
            if (tiles.isV3(tx, tz)) {                                           // the Level 0 update: the main floor, and the next section on it
                int k = UpperFloors.indexAt(tiles, tx, tz, f, p.getY());
                if (p.getY() < f - 2 || k == 0 && p.getY() > f + 30) continue;
                if (!tiles.hasFloor(tx, tz, f)) {
                    if (!chunksReady(L0, tx, tz)) return;
                    BackroomsGenerator.generateFloor(L0, tx, tz, 0, f, null, L0.getRandom());
                    lastAny = now;
                    return;
                }
                int[][] sides3 = {{-1, 0, lx < REACH ? 1 : 0}, {1, 0, lx > BackroomsGenerator.TILE - REACH ? 1 : 0}, {0, -1, lz < REACH ? 1 : 0}, {0, 1, lz > BackroomsGenerator.TILE - REACH ? 1 : 0}};
                for (int[] sd : sides3) {
                    if (sd[2] == 0) continue;
                    int nx = tx + sd[0], nz = tz + sd[1];
                    if (k > 0) {                                                 // upstairs: the same floor goes on next door [ANSWER 22 Dec]
                        if (!UpperFloors.missing(tiles, nx, nz, f, k)) continue;
                        if (!chunksReady(L0, nx, nz)) return;
                        if (!UpperFloors.step(L0, nx, nz, f, k, L0.getRandom())) continue;
                        lastAny = now;
                        lastBuilt.put(p.getUUID(), now);
                        return;
                    }
                    Integer nb = tiles.floorY(nx, nz);
                    if (nb != null && (!tiles.isNew(nx, nz) || tiles.hasFloor(nx, nz, f))) continue;
                    if (!chunksReady(L0, nx, nz)) return;
                    BackroomsGenerator.generateFloor(L0, nx, nz, 0, f, null, L0.getRandom());
                    lastAny = now;
                    lastBuilt.put(p.getUUID(), now);
                    return;
                }
                continue;
            }
            if (tiles.isV2(tx, tz)) {
                if (p.getY() < f - 2 || p.getY() > f + net.lal.backrooms.level0.L0Config.FLOORS * net.lal.backrooms.level0.L0Config.PITCH) continue;
                int k = BackroomsGenerator.floorOf(f, p.getY());
                for (int dk : new int[]{0, 1, -1}) {                             // your floor, then the ones above and below
                    int kk = k + dk;
                    if (kk < 0 || kk >= net.lal.backrooms.level0.L0Config.FLOORS || tiles.hasFloor(tx, tz, f + kk * net.lal.backrooms.level0.L0Config.PITCH)) continue;
                    if (!chunksReady(L0, tx, tz)) return;                           // loading in the background first: no freeze
                    BackroomsGenerator.generateFloor(L0, tx, tz, kk, f, null, L0.getRandom());
                    lastAny = now;
                    return;
                }
                int y0 = f + k * net.lal.backrooms.level0.L0Config.PITCH;
                int[][] sides = {{-1, 0, lx < REACH ? 1 : 0}, {1, 0, lx > BackroomsGenerator.TILE - REACH ? 1 : 0}, {0, -1, lz < REACH ? 1 : 0}, {0, 1, lz > BackroomsGenerator.TILE - REACH ? 1 : 0}};
                for (int[] sd : sides) {
                    if (sd[2] == 0) continue;
                    int nx = tx + sd[0], nz = tz + sd[1];
                    Integer nb = tiles.floorY(nx, nz);
                    if (nb != null && (!tiles.isNew(nx, nz) || tiles.hasFloor(nx, nz, y0))) continue;
                    if (!chunksReady(L0, nx, nz)) return;
                    BackroomsGenerator.generateFloor(L0, nx, nz, k, f, null, L0.getRandom());
                    lastAny = now;
                    lastBuilt.put(p.getUUID(), now);
                    return;
                }
                continue;
            }
            if (Math.abs(p.getY() - f) > BackroomsGenerator.TALL + 2) continue;        // not on this old section's main floor
            boolean near = (lx < REACH && !tiles.has(tx - 1, tz)) || (lx > BackroomsGenerator.TILE - REACH && !tiles.has(tx + 1, tz))
                    || (lz < REACH && !tiles.has(tx, tz - 1)) || (lz > BackroomsGenerator.TILE - REACH && !tiles.has(tx, tz + 1));
            if (!near) continue;
            BackroomsGenerator.generate(L0, p.blockPosition(), L0.getRandom(), false);              // the unbuilt side nearest them
            lastAny = now;
            lastBuilt.put(p.getUUID(), now);
            return;
        }
    }

    /**
     * Whether every chunk under a section is loaded. If not, they're asked for (loaded in the background, kept a while) and
     * the section is built on a later tick, once they're in: building into unloaded chunks made the server load them all at once,
     * which froze the game for a second or more.
     */
    static boolean chunksReady(ServerLevel L, int tx, int tz) {
        int x0 = tx * BackroomsGenerator.TILE, z0 = tz * BackroomsGenerator.TILE, x1 = x0 + BackroomsGenerator.SIZE, z1 = z0 + BackroomsGenerator.SIZE;
        boolean ready = true;
        for (int cx = x0 >> 4; cx <= x1 >> 4 && ready; cx++)
            for (int cz = z0 >> 4; cz <= z1 >> 4 && ready; cz++)
                if (L.getChunkSource().getChunkNow(cx, cz) == null) ready = false;
        if (ready) return true;
        long key = ((long) tx << 32) ^ (tz & 0xffffffffL);
        Long asked = ASKED.get(key);
        long now = L.getGameTime();
        if (asked == null || now - asked > 200) {
            ASKED.put(key, now);
            int r = (BackroomsGenerator.SIZE >> 4) / 2 + 1;
            L.getChunkSource().addTicketAndLoadWithRadius(net.minecraft.server.level.TicketType.PORTAL,
                    new net.minecraft.world.level.ChunkPos((x0 + BackroomsGenerator.SIZE / 2) >> 4, (z0 + BackroomsGenerator.SIZE / 2) >> 4), r);
        }
        return false;
    }

    static final java.util.Map<Long, Long> ASKED = new java.util.HashMap<>();

    public static void clear() {
        ASKED.clear();
        lastBuilt.clear();
        lastAny = 0;
    }
}
