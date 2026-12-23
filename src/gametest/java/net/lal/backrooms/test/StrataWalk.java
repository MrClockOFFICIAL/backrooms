package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * A walker that goes only where a player could: from a standing place to the next with the same floor, one block up or one block down, with headroom, never
 * through a block that is in the way. Used to prove that two places are joined by real floor and real steps (no teleport).
 */
final class StrataWalk {
    /** Debug: the highest and lowest y the last walk reached, and how many cells it visited. */
    static int hi, lo, visited;

    private StrataWalk() {}

    static boolean stand(ServerLevel L, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        return L.getBlockState(p).getCollisionShape(L, p).isEmpty() && L.getBlockState(p.above()).getCollisionShape(L, p.above()).isEmpty()
                && !L.getBlockState(p.below()).getCollisionShape(L, p.below()).isEmpty();
    }

    /** The number of steps of the shortest walk from one standing place to another within the box, or -1. */
    static int walk(ServerLevel L, BlockPos from, BlockPos to, int x0, int z0, int x1, int z1, int y0, int y1) {
        if (!stand(L, from.getX(), from.getY(), from.getZ())) return -2;
        ArrayDeque<int[]> q = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        q.add(new int[]{from.getX(), from.getY(), from.getZ(), 0});
        seen.add(key(from.getX(), from.getY(), from.getZ()));
        hi = Integer.MIN_VALUE; lo = Integer.MAX_VALUE; visited = 0;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            visited++; hi = Math.max(hi, c[1]); lo = Math.min(lo, c[1]);
            if (c[0] == to.getX() && c[1] == to.getY() && c[2] == to.getZ()) return c[3];
            for (int[] d : dirs)
                for (int dy = -1; dy <= 1; dy++) {
                    int nx = c[0] + d[0], nz = c[2] + d[1], ny = c[1] + dy;
                    if (nx < x0 || nx > x1 || nz < z0 || nz > z1 || ny < y0 || ny > y1) continue;
                    if (!seen.add(key(nx, ny, nz)) || !stand(L, nx, ny, nz)) continue;
                    if (dy == 1 && !L.getBlockState(new BlockPos(c[0], c[1] + 2, c[2])).getCollisionShape(L, new BlockPos(c[0], c[1] + 2, c[2])).isEmpty()) continue;
                    if (dy == -1 && !L.getBlockState(new BlockPos(nx, c[1] + 1, nz)).getCollisionShape(L, new BlockPos(nx, c[1] + 1, nz)).isEmpty()) continue;
                    q.add(new int[]{nx, ny, nz, c[3] + 1});
                }
        }
        return -1;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 100000) << 40) ^ ((long) (y + 10000) << 20) ^ (z + 100000);
    }
}
