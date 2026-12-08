package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Blocks;
import net.lal.backrooms.level94.Level94Town;
import net.minecraft.core.BlockPos;

/** The castle's fun-house: two floors of rooms, ball pits, stairs up, and a clear way from the door to the ladder. */
public class MotionFunHouseClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Level94.noSpawns = true;
        Level94.noMusic = true;
        Level94.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode spectator @p");
            server.runCommand("time set 2000");
            server.runCommand("gamerule advance_time false");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            int[] cc = server.computeOnServer(s -> {
                Level94.enter(s.getPlayerList().getPlayers().get(0));
                return Level94.buildAround(Level94.level(s), 0, -96, 1).castleCenter();
            });
            int S = Level94Town.GROUND, G = S - 22;                           // the surface, and the fun-house's ground floor
            int pits = server.computeOnServer(s -> {
                int n = 0;
                for (BlockPos q : BlockPos.betweenClosed(cc[0] - 15, G, cc[1] - 15, cc[0] + 15, G + 20, cc[1] + 15)) if (Level94.level(s).getBlockState(q).is(Level94Blocks.BALL_PIT)) n++;
                return n;
            });
            System.out.println("[funhouse] ball pit blocks: " + pits);
            if (pits < 40) throw new AssertionError("no ball pits in the fun-house");
            // x, y (floor), z relative to the castle's middle, then where to look (relative)
            int[][] shots = {
                    {3, 0, 17, 3, 0, 10}, {0, 0, 12, 0, 2, -2}, {-10, 0, -6, -10, 0, -14}, {0, 0, -6, 0, 0, -14}, {10, 0, -6, 10, 0, -14},
                    {-10, 0, 3, -10, 2, 10}, {10, 0, 3, 10, 2, -3}, {10, 0, 14, 10, 8, 5}, {-10, 10, -6, -10, 10, -14}, {0, 10, -6, 0, 10, -14}, {0, 10, 12, 0, 10, 0}};
            String[] names = {"passage", "foyer", "ballpit", "studio", "crawl", "jungle", "toys", "stairs", "ballpit2", "hall", "hub2"};
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p %d %d %d facing %d %d %d", cc[0] + 3, S + 5, cc[1] + 28, cc[0] + 3, S, cc[1] + 19));
            ctx.waitTicks(30);
            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
            ctx.takeScreenshot(TestScreenshotOptions.of("funhouse_hatch").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            for (int k = 0; k < shots.length; k++) {
                int[] a = shots[k];
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p %d %f %d facing %d %f %d", cc[0] + a[0], G + a[1] + 1.2, cc[1] + a[2], cc[0] + a[3], G + a[4] + 1.0, cc[1] + a[5]));
                ctx.waitTicks(25);
                try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                ctx.takeScreenshot(TestScreenshotOptions.of("funhouse_" + names[k]).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
        } finally {
            Level94.pauseBuilding = false;
        }
    }
}
