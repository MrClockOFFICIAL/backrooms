package net.lal.backrooms.potholes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Builds the Potholes around whoever is in it, a chunk at a time: every tick, the nearest few
 * unbuilt chunks within {@link #RADIUS} chunks of each player there (a time budget keeps the
 * server running smoothly). Past what's built is empty void, lost in the dimension's thick dark
 * fog, so it never shows.
 */
public final class PotholesBuilder {
    /** How far around each player is kept built, in chunks. */
    public static final int RADIUS = 7;
    /** How long a tick may spend building, in nanoseconds. */
    public static final long BUDGET = 25_000_000L;

    private static final Map<String, PotholesGenerator.World> worlds = new HashMap<>();

    private PotholesBuilder() {}

    /** The layout of Potholes number {@code index} in this world. */
    public static synchronized PotholesGenerator.World world(MinecraftServer server, int index) {
        String key = server.overworld().getSeed() + "/" + index;
        return worlds.computeIfAbsent(key, k -> new PotholesGenerator.World(PotholesGenerator.mix(server.overworld().getSeed() ^ (index * 0x632BE59BD9B4E019L)), index));
    }

    public static void clear() {
        synchronized (PotholesBuilder.class) {
            worlds.clear();
        }
    }

    /** Builds, right now, every unbuilt chunk within {@code radius} of {@code pos} (for when someone arrives). */
    public static int buildAround(ServerLevel level, int index, BlockPos pos, int radius) {
        PotholesData data = PotholesData.get(level);
        PotholesGenerator.World W = world(level.getServer(), index);
        int n = 0;
        for (long c : wanted(index, pos, radius)) {
            int cx = (int) (c >> 32), cz = (int) c;
            if (data.isBuilt(cx, cz)) continue;
            PotholesGenerator.buildChunk(level, W, cx, cz);
            data.markBuilt(cx, cz);
            n++;
        }
        return n;
    }

    /** Chunks of Potholes {@code index} within {@code radius} chunks of {@code pos}, nearest first. */
    static List<Long> wanted(int index, BlockPos pos, int radius) {
        BlockPos o = PotholesGenerator.originOf(index);
        int pcx = pos.getX() >> 4, pcz = pos.getZ() >> 4;
        int minX = o.getX() >> 4, minZ = o.getZ() >> 4, maxX = (o.getX() + PotholesGenerator.SIZE - 1) >> 4, maxZ = (o.getZ() + PotholesGenerator.SIZE - 1) >> 4;
        List<Long> out = new ArrayList<>();
        for (int cx = Math.max(minX, pcx - radius); cx <= Math.min(maxX, pcx + radius); cx++)
            for (int cz = Math.max(minZ, pcz - radius); cz <= Math.min(maxZ, pcz + radius); cz++)
                out.add(((long) cx << 32) | (cz & 0xffffffffL));
        out.sort(Comparator.comparingLong(c -> {
            long dx = (int) (c >> 32) - pcx, dz = (int) (long) c - pcz;
            return dx * dx + dz * dz;
        }));
        return out;
    }

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(PotholesData.DIMENSION);
        if (level == null || level.players().isEmpty()) return;
        PotholesData data = PotholesData.get(server);
        long start = System.nanoTime();
        for (ServerPlayer p : level.players()) {
            int index = data.containing(level, p.blockPosition());
            if (index < 0) continue;
            PotholesGenerator.World W = world(server, index);
            for (long c : wanted(index, p.blockPosition(), RADIUS)) {
                int cx = (int) (c >> 32), cz = (int) c;
                if (data.isBuilt(cx, cz)) continue;
                PotholesGenerator.buildChunk(level, W, cx, cz);
                data.markBuilt(cx, cz);
                if (System.nanoTime() - start > BUDGET) return;
            }
        }
    }
}
