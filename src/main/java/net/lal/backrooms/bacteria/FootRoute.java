package net.lal.backrooms.bacteria;

import java.util.Arrays;

import net.lal.backrooms.momo.ai.LurkPointFinder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * Finds the way to its prey on foot through the maze. Vanilla pathfinding gives up on
 * long, winding routes, so this floods the floor outward from the goal (cheapest route
 * first), then lets the walker follow the falling cost toward it. Spaces tall enough to
 * stand in cost 1 a step; 2-high gaps it can crawl through cost {@link #CRAWL_COST}; lower
 * is a wall. It hands out a waypoint a short walk ahead, which vanilla navigation can
 * always reach. The flood is cached and only redone when the prey moves.
 */
final class FootRoute {
    private static final int R = 80, SIZE = R * 2 + 1, LOOKAHEAD = 10;
    /** What a step through a 2-high gap costs against a step in the open. */
    static final int CRAWL_COST = 3;
    /** The tallest it stands (the flood treats anything with this much room as open), and the least it crawls through. */
    static final int STAND = 3, CRAWL = 2;
    private final int[] dist = new int[SIZE * SIZE], ys = new int[SIZE * SIZE];
    private final boolean[] tight = new boolean[SIZE * SIZE];
    /** Set when a flood hit its cap (for the tests: the work is bounded). */
    int lastFlooded;
    private int cx, cz;
    private boolean valid;
    private BlockPos preyCell;
    private long builtAt;

    /** Forget the flood (e.g. a new target). */
    void reset() {
        valid = false;
        preyCell = null;
    }

    /** The next spot to walk to on the way to {@code prey}, or null if there's no way through. */
    BlockPos next(ServerLevel level, Entity walker, Entity prey, int height) {
        return next(level, walker, prey, height, LOOKAHEAD);
    }

    /** As {@link #next(ServerLevel, Entity, Entity, int)}, to any spot. */
    BlockPos nextTo(ServerLevel level, Entity walker, BlockPos goal, int height, int lookahead) {
        return nextImpl(level, walker, goal, height, lookahead);
    }

    /** Whether the cell at {@code pos} is one it must crawl through (valid after a flood that covered it). */
    boolean tightAt(BlockPos pos) {
        int i = index(pos.getX(), pos.getZ());
        return i >= 0 && dist[i] >= 0 && tight[i];
    }

    /** As {@link #next(ServerLevel, Entity, Entity, int)}, looking only {@code lookahead} steps ahead. */
    BlockPos next(ServerLevel level, Entity walker, Entity prey, int height, int lookahead) {
        return nextImpl(level, walker, BlockPos.containing(prey.position()), height, lookahead);
    }

    private BlockPos nextImpl(ServerLevel level, Entity walker, BlockPos goal, int height, int lookahead) {
        BlockPos p = LurkPointFinder.settle(level, goal.getX(), goal.getY(), goal.getZ());
        if (p == null) return null;
        long now = level.getGameTime();
        if (!valid || preyCell == null || preyCell.distManhattan(p) > 3 || now - builtAt > 100) flood(level, p, height, walker.blockPosition());
        BlockPos w = LurkPointFinder.settle(level, walker.getBlockX(), walker.getBlockY(), walker.getBlockZ());
        if (w == null) return null;
        int i = index(w.getX(), w.getZ());
        if (i < 0 || dist[i] < 0) return null;
        int x = w.getX(), z = w.getZ(), d = dist[i];
        for (int step = 0; step < lookahead && d > 0; step++) {
            int bestX = x, bestZ = z, bestD = d;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int j = index(x + dir.getStepX(), z + dir.getStepZ());
                if (j >= 0 && dist[j] >= 0 && dist[j] < bestD) {
                    bestD = dist[j];
                    bestX = x + dir.getStepX();
                    bestZ = z + dir.getStepZ();
                }
            }
            if (bestD == d) break;
            x = bestX;
            z = bestZ;
            d = bestD;
        }
        return new BlockPos(x, ys[index(x, z)], z);
    }

    /** Whether something {@code height} tall could walk from {@code spot} to {@code prey}. */
    static boolean reaches(ServerLevel level, Entity prey, BlockPos spot, int height) {
        BlockPos p = LurkPointFinder.settle(level, prey.getBlockX(), prey.getBlockY(), prey.getBlockZ());
        if (p == null) return false;
        FootRoute f = new FootRoute();
        f.flood(level, p, height, spot);
        int i = f.index(spot.getX(), spot.getZ());
        return i >= 0 && f.dist[i] >= 0;
    }

    /**
     * A random spot {@code minSteps}-{@code maxSteps} steps' walk from the prey, with room
     * for something {@code height} tall, that the prey can't see. Null if there is none.
     */
    static BlockPos hiddenWalkable(ServerLevel level, net.minecraft.server.level.ServerPlayer prey, int minSteps, int maxSteps, int height, double minStraight,
                                   net.minecraft.util.RandomSource r) {
        BlockPos p = LurkPointFinder.settle(level, prey.getBlockX(), prey.getBlockY(), prey.getBlockZ());
        if (p == null) return null;
        FootRoute f = new FootRoute();
        f.flood(level, p, height, p);
        BlockPos pick = null;
        int seen = 0;
        for (int i = 0; i < SIZE; i++)
            for (int k = 0; k < SIZE; k++) {
                int d = f.dist[i * SIZE + k];
                if (d < minSteps || d > maxSteps || f.tight[i * SIZE + k]) continue;
                BlockPos c = new BlockPos(f.cx + i - R, f.ys[i * SIZE + k], f.cz + k - R);
                if (Math.sqrt(c.distSqr(prey.blockPosition())) < minStraight) continue;           // as the crow flies, too
                if (net.lal.backrooms.momo.ai.PlayerObservation.couldSee(prey, net.minecraft.world.phys.Vec3.atBottomCenterOf(c).add(0, 2.5, 0), 64)) continue;
                if (r.nextInt(++seen) == 0) pick = c;         // reservoir sampling: uniform over the candidates
            }
        return pick;
    }

    private int index(int x, int z) {
        int i = x - cx + R, k = z - cz + R;
        return i < 0 || k < 0 || i >= SIZE || k >= SIZE ? -1 : i * SIZE + k;
    }

    private void flood(ServerLevel level, BlockPos from, int height, BlockPos walker) {
        // centre the grid between the two so both fit whenever they're within ~160 blocks
        cx = (from.getX() + walker.getX()) >> 1;
        cz = (from.getZ() + walker.getZ()) >> 1;
        Arrays.fill(dist, -1);
        preyCell = from;
        builtAt = level.getGameTime();
        valid = true;
        int s = index(from.getX(), from.getZ());
        if (s < 0) return;
        dist[s] = 0;
        tight[s] = false;
        ys[s] = from.getY();
        // cheapest-first flood (Dijkstra on a small grid); the open floor costs 1 a step, a 2-high gap CRAWL_COST
        java.util.PriorityQueue<int[]> q = new java.util.PriorityQueue<>((u, v) -> Integer.compare(u[0], v[0]));
        q.add(new int[]{0, from.getX(), from.getZ()});
        int budget = SIZE * SIZE;
        while (!q.isEmpty() && budget-- > 0) {
            int[] c = q.poll();
            int ci = index(c[1], c[2]);
            if (c[0] > dist[ci]) continue;
            int y = ys[ci];
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int nx = c[1] + dir.getStepX(), nz = c[2] + dir.getStepZ(), ni = index(nx, nz);
                if (ni < 0) continue;
                BlockPos next = LurkPointFinder.settle(level, nx, y, nz);
                if (next == null || Math.abs(next.getY() - y) > 1) continue;
                int room = room(level, next, height);
                if (room < CRAWL) continue;
                int cost = c[0] + (room >= height ? 1 : CRAWL_COST);
                if (dist[ni] >= 0 && dist[ni] <= cost) continue;
                dist[ni] = cost;
                ys[ni] = next.getY();
                tight[ni] = room < height;
                q.add(new int[]{cost, nx, nz});
            }
        }
        lastFlooded = SIZE * SIZE - budget;
    }

    /** How much clear height there is above the floor cell (up to {@code height}). */
    private static int room(ServerLevel level, BlockPos feet, int height) {
        int n = 0;
        while (n < height && level.getBlockState(feet.above(n)).getCollisionShape(level, feet.above(n)).isEmpty()) n++;
        return n;
    }
}
