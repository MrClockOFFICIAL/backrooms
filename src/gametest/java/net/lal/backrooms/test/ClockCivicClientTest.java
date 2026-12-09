package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.Suburb;

/** The civic buildings of the town centre: outside and inside views. */
public class ClockCivicClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        ClockDimension.pauseBuilding = true;
        String[][] spots = {{"hospital", "1", "0"}, {"school", "-1", "0"}, {"firestation", "0", "1"}, {"postoffice", "0", "-1"}, {"library", "1", "1"}, {"townhall", "-1", "-1"}};
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Suburb.build(L, i, j);
                return 0;
            });
            int n = 990;
            for (String[] sp2 : spots) {
                int x0 = Integer.parseInt(sp2[1]) * 64 + 6, z0 = Integer.parseInt(sp2[2]) * 64 + 6;
                server.computeOnServer(s -> { BackroomsDims.send(s.getPlayerList().getPlayers().get(0), ClockDimension.level(s), x0 + 18.5, 66, z0 - 6, 0); return 0; });
                ctx.waitTicks(40);
                server.runCommand("execute in backrooms:clock run tp @p " + (x0 + 18.5) + " 66 " + (z0 - 6) + " 0 5");
                ctx.waitTicks(20);
                ctx.takeScreenshot(TestScreenshotOptions.of(n + "_civic_" + sp2[0]).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
                server.runCommand("execute in backrooms:clock run tp @p " + (x0 + 12.5) + " 64 " + (z0 + 4) + " 0 12");
                ctx.waitTicks(20);
                ctx.takeScreenshot(TestScreenshotOptions.of(n + "_civic_" + sp2[0] + "_in").withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
                server.runCommand("execute in backrooms:clock run tp @p " + (x0 + 12.5) + " 69 " + (z0 + 13) + " 0 8");
                ctx.waitTicks(20);
                ctx.takeScreenshot(TestScreenshotOptions.of(n + "_civic_" + sp2[0] + "_up").withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
                n++;
            }
        }
    }
}
