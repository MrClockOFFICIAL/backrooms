package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Makes the castle's mountain fade in as you come near: the cone's shell is split into sectors (bands up the cone, wedges round it),
 * and each sector shows as glass more and more the closer the nearest player is, out of sight beyond about 32 blocks.
 */
final class MountainFade {
    private MountainFade() {}

    static final int BANDS = 6, WEDGES = 16, BAND_H = 10;
    private static final int[] STAGE = new int[BANDS * WEDGES];
    static { java.util.Arrays.fill(STAGE, -1); }

    static void reset() {
        java.util.Arrays.fill(STAGE, -1);
    }

    static int stageFor(double dist) {
        return dist < 10 ? 3 : dist < 20 ? 2 : dist < 32 ? 1 : 0;
    }

    private static double radiusAt(int k) {
        return Level94Town.CONE_R - (Level94Town.CONE_R - Level94Town.CONE_TOP_R) * k / (double) Level94Town.CONE_H;
    }

    /** Every few ticks: set each sector's stage from the nearest player. */
    static void tick(ServerLevel L, int cx, int cz) {
        if (L.getGameTime() % 5 != 0) return;
        int base = Level94Town.GROUND - 1;
        for (int b = 0; b < BANDS; b++)
            for (int w = 0; w < WEDGES; w++) {
                int kMid = Math.min(Level94Town.CONE_H - 1, b * BAND_H + BAND_H / 2);
                double ang = (w + 0.5) / WEDGES * Math.PI * 2 - Math.PI;
                double rad = radiusAt(kMid) - 0.9;
                double sx = cx + 0.5 + Math.cos(ang) * rad, sz = cz + 0.5 + Math.sin(ang) * rad, sy = base + kMid;
                double best = Double.MAX_VALUE;
                for (ServerPlayer p : L.players()) best = Math.min(best, Math.sqrt(p.distanceToSqr(sx, sy, sz)));
                int want = stageFor(best - 6);                          // a sector is about a dozen blocks across
                int i = b * WEDGES + w;
                if (STAGE[i] == want) continue;
                if (!L.hasChunkAt(BlockPos.containing(sx, sy, sz))) continue;
                apply(L, cx, cz, base, b, w, want);
                STAGE[i] = want;
            }
    }

    private static void apply(ServerLevel L, int cx, int cz, int base, int band, int wedge, int stage) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int k = band * BAND_H; k < Math.min(Level94Town.CONE_H, (band + 1) * BAND_H); k++) {
            double rad = radiusAt(k);
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > rad || d <= rad - 1.8) continue;
                    int w = (int) Math.floor((Math.atan2(dz, dx) + Math.PI) / (Math.PI * 2) * WEDGES) % WEDGES;
                    if (w != wedge) continue;
                    m.set(cx + dx, base + k, cz + dz);
                    BlockState st = L.getBlockState(m);
                    if (st.getBlock() instanceof MountainBlock && st.getValue(MountainBlock.STAGE) != stage)
                        L.setBlock(m, st.setValue(MountainBlock.STAGE, stage), 2);
                }
        }
    }
}
