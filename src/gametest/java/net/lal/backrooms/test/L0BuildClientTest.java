package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.level0.L0Check;
import net.lal.backrooms.level0.L0Style;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** Level 0 built for real in each style, and looked over by its validator: no hole in a wall, a floor or a ceiling, and every way over an edge open. */
public class L0BuildClientTest implements FabricClientGameTest {
    static final int N = 5, T = BackroomsGenerator.TILE;
    static final Map<String, Integer> bad = new TreeMap<>();

    L0Style[] styles() { return new L0Style[]{L0Style.ROOMS, L0Style.HYBRID}; }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            sp.getConnection().waitForChunksRender();
            server.runCommand("gamemode spectator @a");
            server.runCommand("effect give @a night_vision infinite 0 true");
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            for (L0Style st : styles()) {
                L0Style.force = st;
                int at = 100 + st.ordinal() * 20;
                List<Layout> made = new ArrayList<>();
                long[] ms = {0, 0};
                for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
                    int tx = at + i, tz = at + j;
                    server.runOnServer(s -> {
                        ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                        long t0 = System.nanoTime();
                        Layout l = BackroomsGenerator.generateFloor(L, tx, tz, 0, 64, null, RandomSource.create(tx * 991L + tz));
                        long t1 = System.nanoTime();
                        ms[0] += t1 - t0;
                        ms[1] = Math.max(ms[1], t1 - t0);
                        if (l != null) made.add(l);
                    });
                }
                System.out.printf("[build] %s: %d sections, %d ms each, %d at most%n", st, made.size(), ms[0] / 1_000_000 / Math.max(1, made.size()), ms[1] / 1_000_000);
                shots(ctx, sp, st, made);
            }
            bad.putAll(L0Check.SEEN);
            System.out.println("[build] " + L0Check.floors + " floors looked over in " + L0Check.nanos / 1_000_000 / Math.max(1, L0Check.floors) + " ms each; wrong: " + bad);
            if (!bad.isEmpty()) throw new AssertionError("what was built isn't what was planned: " + bad);
        } finally {
            L0Style.force = null;
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    /** Four looks down long stretches of floor. */
    static void shots(ClientGameTestContext ctx, TestSingleplayerContext sp, L0Style st, List<Layout> made) {
        java.util.Random r = new java.util.Random(7 + st.ordinal());
        for (int n = 0; n < 5; n++) {
            Layout l = made.get(6 + n);
            int[] best = null;
            for (int t = 0; t < 600; t++) {
                int x = 20 + r.nextInt(T - 40), z = 20 + r.nextInt(T - 40), d = r.nextInt(4), run = 0;
                int dx = d == 0 ? 1 : d == 1 ? -1 : 0, dz = d == 2 ? 1 : d == 3 ? -1 : 0;
                while (run < 45 && x + dx * run > 0 && x + dx * run < T && z + dz * run > 0 && z + dz * run < T && l.airTop[x + dx * run][z + dz * run] >= 3) run++;
                if (l.rise[x][z] == 0 && (best == null || run > best[3]) && run > 6) best = new int[]{x, z, d, run};
            }
            if (best == null) continue;
            int[] b = best;
            float yaw = (b[2] == 0 ? -90 : b[2] == 1 ? 90 : b[2] == 2 ? 0 : 180) + 14;
            sp.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(BackroomsDims.LEVEL0), l.origin.getX() + b[0] + .5, l.origin.getY() + 1, l.origin.getZ() + b[1] + .5, Set.of(), yaw, 3, false));
            ctx.waitTicks(25);
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(8);
            ctx.takeScreenshot(TestScreenshotOptions.of("built_" + st.name().toLowerCase() + "_" + n).withSize(1200, 700).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
        }
    }
}
