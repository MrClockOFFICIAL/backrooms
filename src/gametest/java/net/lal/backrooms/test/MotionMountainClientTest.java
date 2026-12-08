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
import net.lal.backrooms.level94.MountainBlock;
import net.minecraft.core.BlockPos;

/** The castle's transparent mountain: invisible from far away, glass up close. */
public class MotionMountainClientTest implements FabricClientGameTest {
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
                int[] c = Level94.buildAround(Level94.level(s), 0, -96, 1).castleCenter();
                return c;
            });
            int G = Level94Town.GROUND;
            double[][] shots = {                       // x, y, z (relative to the castle's middle), then the look-at height
                    {0, 75, 110, 62}, {0, 40, 70, 45}, {0, 30, 52, 35}, {0, 30, 40, 30}};
            String[] names = {"mountain_far", "mountain_70", "mountain_50", "mountain_40"};
            for (int k = 0; k < shots.length; k++) {
                double[] a = shots[k];
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p %d %d %d facing %d %d %d", cc[0] + (int) a[0], G + (int) a[1], cc[1] + (int) a[2], cc[0], G + (int) a[3], cc[1]));
                ctx.waitTicks(40);
                try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                int stage = server.computeOnServer(s -> {
                    var L = Level94.level(s);
                    for (int dy = 20; dy >= 0; dy -= 4) {
                        var st = L.getBlockState(new BlockPos(cc[0], G - 1 + dy, cc[1] + Level94Town.CONE_R - (dy / 2)));
                        if (st.is(Level94Blocks.MOUNTAIN)) return st.getValue(MountainBlock.STAGE);
                    }
                    return -1;
                });
                System.out.println("[mountain] " + names[k] + ": stage of the shell nearest the camera = " + stage);
                ctx.takeScreenshot(TestScreenshotOptions.of(names[k]).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
        } finally {
            Level94.pauseBuilding = false;
        }
    }
}
