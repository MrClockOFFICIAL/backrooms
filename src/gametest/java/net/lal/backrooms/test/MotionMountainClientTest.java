package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.MotionBlocks;
import net.lal.backrooms.level94.MotionPlan;
import net.minecraft.core.BlockPos;

/** The castle's transparent mountain: invisible from far away, glass up close. */
public class MotionMountainClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Level94.noSpawns = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set 2000");
            server.runCommand("gamerule advance_time false");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.computeOnServer(s -> Level94.enter(s.getPlayerList().getPlayers().get(0)));
            int G = MotionPlan.GROUND, cx = MotionPlan.CASTLE_X, cz = MotionPlan.CASTLE_Z, R = MotionPlan.CONE_R;
            // how far south of the mountain's foot, how high up, and how clear the glass of the foot should be from there
            int[][] shots = {{100, 2, 0}, {34, 2, 1}, {20, 2, 2}, {6, 2, 3}, {60, 2, 0}};
            ctx.runOnClient(mc -> mc.options.renderDistance().set(12));
            for (int[] a : shots) {
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p %d %d %d facing %d %d %d", cx + 24, G + a[1], cz + R + a[0], cx, G + 24, cz));
                ctx.waitTicks(80);
                try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                int stage = server.computeOnServer(s -> {
                    var L = Level94.level(s);
                    int best = -1;
                    for (int z = cz + R - 14; z < cz + R; z++) for (int y = G; y < G + 14; y++) {
                        var st = L.getBlockState(new BlockPos(cx + 24, y, z));
                        if (st.is(MotionBlocks.GLASS)) best = Math.max(best, st.getValue(MotionBlocks.Glass.STAGE));
                    }
                    return best;
                });
                System.out.println("[mountain] " + a[0] + " blocks off: stage " + stage + " (at least " + a[2] + ")");
                if (a[2] == 0 ? stage != 0 : stage < a[2]) throw new AssertionError(a[0] + " blocks off, the glass is at stage " + stage + ", not " + a[2]);
                ctx.takeScreenshot(TestScreenshotOptions.of("mountain_" + a[0]).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
            // no holes: under every bit of open sky inside the ring there's glass, the path or the castle
            int holes = server.computeOnServer(s -> {
                int n = 0;
                for (int dx = -R + 2; dx <= R - 2; dx += 1)
                    for (int dz = -R + 2; dz <= R - 2; dz += 1) {
                        if (Math.hypot(dx, dz) > R - 2) continue;
                        int y = Level94.surface(Level94.level(s), cx + dx, cz + dz);
                        if (y <= G && Math.hypot(dx, dz) < R - 4) n++;
                    }
                return n;
            });
            System.out.println("[mountain] holes in it: " + holes);
            if (holes > 0) throw new AssertionError(holes + " holes in the mountain");
        } finally {
            Level94.noSpawns = false;
        }
    }
}
