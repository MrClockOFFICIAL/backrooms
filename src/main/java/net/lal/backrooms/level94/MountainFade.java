package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Makes the castle's mountain fade in as you come near: it's split into squares, eight blocks across, and each shows as glass more and more the
 * closer the nearest player is. From far off there's only the path, and the castle at the top of it.
 */
final class MountainFade {
    private MountainFade() {}

    private static final int S = 8, N = 2 * ((MotionPlan.CONE_R + S - 1) / S), AT_ONCE = 12;
    private static final int[] STAGE = new int[N * N];
    
    static void reset() {
        java.util.Arrays.fill(STAGE, -1);
        java.util.Arrays.fill(SHAFT, -1);
    }

    private static final int BAND = 8;
    /** The glass round the stair to the fun-house, in bands from the ground up. */
    private static final int[] SHAFT = new int[MotionPlan.CONE_H / BAND];

    private static void shaft(ServerLevel L) {
        int cx = MotionPlan.CASTLE_X - MotionCastle.STAIR_U, cz = MotionPlan.CASTLE_Z - MotionCastle.STAIR_V;    // (the castle looks south: its east is our west)
        for (int b = 0; b < SHAFT.length; b++) {
            double y = MotionPlan.GROUND + (b + .5) * BAND, best = Double.MAX_VALUE;
            for (ServerPlayer p : L.players()) best = Math.min(best, p.distanceToSqr(cx + .5, y, cz + .5));
            int want = stageFor(Math.sqrt(best) - 4);
            if (SHAFT[b] == want || SHAFT[b] < 0 && want == 0 && best > 260 * 260 || !L.hasChunkAt(new BlockPos(cx - 3, 64, cz - 3)) || !L.hasChunkAt(new BlockPos(cx + 3, 64, cz + 3))) continue;
            for (BlockPos q : BlockPos.betweenClosed(cx - 3, MotionPlan.GROUND + b * BAND, cz - 3, cx + 3, MotionPlan.GROUND + b * BAND + BAND - 1, cz + 3)) {
                BlockState st = L.getBlockState(q);
                if (st.getBlock() == MotionBlocks.GLASS && st.getValue(MotionBlocks.Glass.STAGE) != want) L.setBlock(q, st.setValue(MotionBlocks.Glass.STAGE, want), 2 | 16);
            }
            SHAFT[b] = want;
        }
    }

    static { reset(); }

    static int stageFor(double dist) { return dist < 14 ? 3 : dist < 26 ? 2 : dist < 40 ? 1 : 0; }

    static void tick(ServerLevel L) {
        if (L.getGameTime() % 2 != 0) return;
        if (L.getGameTime() % 8 == 0) shaft(L);
        int left = AT_ONCE;
        for (int near = 3; near >= 0 && left > 0; near--)                                  // the closest squares first
            for (int i = 0; i < N * N && left > 0; i++) {
                double dx = (i % N - N / 2 + .5) * S, dz = (i / N - N / 2 + .5) * S, r = Math.hypot(dx, dz);
                if (r > MotionPlan.CONE_R + S || r < MotionPlan.CONE_TOP_R - S) continue;
                double x = MotionPlan.CASTLE_X + dx, y = MotionPlan.GROUND + MotionCastle.high(dx, dz), z = MotionPlan.CASTLE_Z + dz, best = Double.MAX_VALUE;
                for (ServerPlayer p : L.players()) best = Math.min(best, p.distanceToSqr(x, y, z));
                int want = stageFor(Math.sqrt(best) - 4);
                if (want != near || STAGE[i] == want || STAGE[i] < 0 && want == 0 && best > 260 * 260 || !L.hasChunkAt(BlockPos.containing(x, y, z))) continue;
                set(L, (int) (dx - S / 2.0), (int) (dz - S / 2.0), want);
                STAGE[i] = want;
                left--;
            }
    }

    private static void set(ServerLevel L, int x0, int z0, int stage) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = x0; dx < x0 + S; dx++)
            for (int dz = z0; dz < z0 + S; dz++) {
                double h = MotionCastle.high(dx, dz);
                if (h <= 0) continue;
                for (int y = MotionCastle.foot(dx, dz, h); y <= (int) h; y++) {
                    m.set(MotionPlan.CASTLE_X + dx, MotionPlan.GROUND + y, MotionPlan.CASTLE_Z + dz);
                    BlockState st = L.getBlockState(m);
                    if (st.getBlock() == MotionBlocks.GLASS && st.getValue(MotionBlocks.Glass.STAGE) != stage) L.setBlock(m, st.setValue(MotionBlocks.Glass.STAGE, stage), 2 | 16);
                }
            }
    }
}
