package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.level0.L0Build;
import net.lal.backrooms.level0.L0Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** How long a section takes to build in each style, beside the generator of before: turn and turn about, so that whatever else the machine is doing hits them all alike. */
public class L0SpeedClientTest implements FabricClientGameTest {
    static final int T = BackroomsGenerator.TILE, N = 10;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        long[][] ns = new long[4][N], each = new long[4][N];                       // a section, and each of its floors (a section has one or more, by chance: the middle one of ten can be a section with one floor for one generator and with two for the other)
        int[] floors = new int[4];
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getServer().runCommand("gamemode spectator @a");
            for (int i = -2; i < N; i++)                                             // (the first two of each don't count)
                for (int st = 0; st < 4; st++) {
                    int tx = 400 + 4 * st, tz = 3 * i, k = st, n = i;
                    L0Build.before = st == 0;
                    L0Style.force = st == 0 ? null : L0Style.values()[st - 1];
                    sp.getServer().runOnServer(s -> {
                        ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                        for (int x = tx * T >> 4; x <= (tx * T + T) >> 4; x++) for (int z = tz * T >> 4; z <= (tz * T + T) >> 4; z++) L.getChunk(x, z);
                        long t0 = System.nanoTime();
                        BackroomsGenerator.generateFloor(L, tx, tz, 0, 64, null, RandomSource.create(tx * 31L + tz));
                        if (n < 0) return;
                        ns[k][n] = System.nanoTime() - t0;
                        int f = 0;
                        for (int y = 0; y <= 5; y++) if (net.lal.backrooms.BackroomsTiles.get(L).hasFloor(tx, tz, 64 + y * BackroomsGenerator.FLOOR_GAP)) f++;
                        floors[k] += f;
                        each[k][n] = ns[k][n] / Math.max(1, f);
                    });
                    ctx.waitTicks(20);
                }
            for (int st = 0; st < 4; st++) {
                java.util.Arrays.sort(ns[st]);
                java.util.Arrays.sort(each[st]);
                System.out.printf("[speed] %s: %d floors built, %d ms a floor%n", st == 0 ? "before" : L0Style.values()[st - 1], floors[st], each[st][N / 2] / 1_000_000);
                System.out.printf("[speed] %s: %d ms a section (the middle one of %d), %d at most%n", st == 0 ? "the generator of before" : L0Style.values()[st - 1], ns[st][N / 2] / 1_000_000, N, ns[st][N - 1] / 1_000_000);
            }
        } finally {
            L0Style.force = null;
            L0Build.before = false;
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
        for (int st = 1; st < 4; st++) if (each[st][N / 2] > 1.6 * each[0][N / 2]) throw new AssertionError(L0Style.values()[st - 1] + " takes far longer than the generator of before");
    }
}
