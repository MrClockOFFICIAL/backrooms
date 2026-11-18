package net.lal.backrooms.momo.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Picks places for Momo to stand: spots around a player that are hidden from them,
 * corners and doorways she can peek out of, and the far ends of straight hallways.
 * Sampling is bounded (a few dozen candidates) so it is cheap to call occasionally.
 */
public final class LurkPointFinder {
    private LurkPointFinder() {}

    /** Floor with at least 2 clear blocks above (she is 1.5 tall), in a loaded chunk. */
    public static boolean standable(ServerLevel level, BlockPos feet) {
        if (!level.isLoaded(feet)) return false;
        BlockState below = level.getBlockState(feet.below());
        return !below.getCollisionShape(level, feet.below()).isEmpty()
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    /** Looks a few blocks up and down for a standable spot in this column. */
    public static BlockPos settle(ServerLevel level, int x, int y, int z) {
        for (int dy = 0; dy <= 4; dy++) {
            BlockPos p = new BlockPos(x, y - dy, z);
            if (standable(level, p)) return p;
            p = new BlockPos(x, y + dy, z);
            if (dy > 0 && standable(level, p)) return p;
        }
        return null;
    }

    /** How doorway- or corner-like a spot is (walls at head height around it). */
    public static int nookScore(ServerLevel level, BlockPos feet) {
        BlockPos head = feet.above();
        boolean n = solid(level, head.north()), s = solid(level, head.south());
        boolean e = solid(level, head.east()), w = solid(level, head.west());
        int score = 0;
        if ((n && s && !e && !w) || (e && w && !n && !s)) score += 2;     // in a doorway / narrow gap
        int around = (n ? 1 : 0) + (s ? 1 : 0) + (e ? 1 : 0) + (w ? 1 : 0);
        if (around == 2 && !(n && s) && !(e && w)) score += 1;            // a corner
        return score;
    }

    private static boolean solid(ServerLevel level, BlockPos p) {
        return !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    public enum Visibility { HIDDEN, PEEK, ANY }

    /**
     * Best spot in a ring [minD, maxD] around {@code centre}. HIDDEN: the player cannot see
     * it at all. PEEK: in their view but a doorway or corner, at a distance. ANY: no preference.
     */
    public static BlockPos find(ServerLevel level, ServerPlayer player, Vec3 centre, double minD, double maxD,
                                Visibility want, MomoMemory memory, RandomSource r) {
        return find(level, player, centre, minD, maxD, want, memory, r, null);
    }

    /** As above, never returning a spot within 3 blocks of {@code avoid} (where she already is). */
    public static BlockPos find(ServerLevel level, ServerPlayer player, Vec3 centre, double minD, double maxD,
                                Visibility want, MomoMemory memory, RandomSource r, BlockPos avoid) {
        BlockPos best = null;
        double bestScore = -1e9;
        for (int i = 0; i < 40; i++) {
            double ang = r.nextDouble() * Math.PI * 2, d = minD + r.nextDouble() * (maxD - minD);
            int x = (int) Math.floor(centre.x + Math.cos(ang) * d), z = (int) Math.floor(centre.z + Math.sin(ang) * d);
            BlockPos p = settle(level, x, (int) Math.floor(centre.y), z);
            if (p == null) continue;
            Vec3 eye = Vec3.atBottomCenterOf(p).add(0, 1.35, 0);
            double dist = player.position().distanceTo(Vec3.atBottomCenterOf(p));
            if (dist < minD * 0.8) continue;
            if (avoid != null && p.distSqr(avoid) < 9) continue;
            boolean seeable = PlayerObservation.couldSee(player, eye, maxD + 8);
            boolean inView = seeable && PlayerObservation.viewDot(player, eye) >= PlayerObservation.FOV_COS;
            double score = r.nextDouble();
            switch (want) {
                case HIDDEN -> { if (seeable) continue; score += 3; }
                case PEEK -> { if (!seeable) continue; score += inView ? 2 : 1; }
                case ANY -> score += inView ? -2 : 0;
            }
            score += nookScore(level, p) * 1.5;
            if (memory != null && memory.lurkedNear(p, 5)) score -= 3;
            if (score > bestScore) { bestScore = score; best = p; }
        }
        return best;
    }

    /**
     * A spot connected to the player by a short walk (a flood fill over the floor from where
     * they stand, so never on the far side of a wall), between minSteps and maxSteps away,
     * that they can't see, with at least {@code height} blocks of headroom. Null if none.
     */
    public static BlockPos hiddenNearby(ServerLevel level, ServerPlayer player, int minSteps, int maxSteps, int height,
                                        RandomSource r) {
        BlockPos start = settle(level, player.getBlockX(), player.getBlockY(), player.getBlockZ());
        if (start == null) return null;
        int span = maxSteps + 1, size = span * 2 + 1;
        int[][] dist = new int[size][size];
        int[][] ys = new int[size][size];
        for (int[] row : dist) java.util.Arrays.fill(row, -1);
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        dist[span][span] = 0;
        ys[span][span] = start.getY();
        q.add(new int[]{span, span});
        java.util.List<BlockPos> found = new java.util.ArrayList<>();
        while (!q.isEmpty()) {
            int[] c = q.poll();
            int d = dist[c[0]][c[1]];
            BlockPos here = new BlockPos(start.getX() + c[0] - span, ys[c[0]][c[1]], start.getZ() + c[1] - span);
            if (d >= minSteps && roomFor(level, here, height)
                    && !PlayerObservation.couldSee(player, Vec3.atBottomCenterOf(here).add(0, Math.min(height, 2) - 0.2, 0), 64))
                found.add(here);
            if (d >= maxSteps) continue;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int nx = c[0] + dir.getStepX(), nz = c[1] + dir.getStepZ();
                if (nx < 0 || nz < 0 || nx >= size || nz >= size || dist[nx][nz] >= 0) continue;
                BlockPos next = settle(level, here.getX() + dir.getStepX(), here.getY(), here.getZ() + dir.getStepZ());
                if (next == null || Math.abs(next.getY() - here.getY()) > 1) continue;
                dist[nx][nz] = d + 1;
                ys[nx][nz] = next.getY();
                q.add(new int[]{nx, nz});
            }
        }
        return found.isEmpty() ? null : found.get(r.nextInt(found.size()));
    }

    private static boolean roomFor(ServerLevel level, BlockPos feet, int height) {
        for (int dy = 0; dy < height; dy++)
            if (!level.getBlockState(feet.above(dy)).getCollisionShape(level, feet.above(dy)).isEmpty()) return false;
        return true;
    }

    /**
     * Walks the floor in straight lines from the player along the four compass directions
     * and returns the far end of the longest clear run between minD and maxD, preferring
     * directions the player is not facing. Null if no hallway is long enough.
     */
    public static BlockPos hallwayEnd(ServerLevel level, ServerPlayer player, double minD, double maxD, RandomSource r) {
        BlockPos start = player.blockPosition();
        BlockPos best = null;
        double bestScore = -1e9;
        Vec3 look = player.getViewVector(1f);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = start, last = null;
            int run = 0;
            for (int k = 1; k <= maxD; k++) {
                BlockPos next = start.relative(d, k);
                BlockPos settled = settle(level, next.getX(), next.getY(), next.getZ());
                if (settled == null || Math.abs(settled.getY() - p.getY()) > 1) break;
                p = settled;
                run = k;
                last = p;
            }
            if (last == null || run < minD) continue;
            double facing = look.x * d.getStepX() + look.z * d.getStepZ();      // 1 = straight ahead
            double score = run - facing * 12 + r.nextDouble() * 4;
            if (score > bestScore) { bestScore = score; best = last; }
        }
        return best;
    }
}
