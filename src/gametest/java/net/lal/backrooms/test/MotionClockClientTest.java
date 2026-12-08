package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level94.Level94;

/** Motion keeps its own time: night there while it is day in the overworld, and it keeps moving on its own. */
public class MotionClockClientTest implements FabricClientGameTest {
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
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("gamerule advance_time true");
            server.runCommand("time set day");
            server.runCommand("execute in backrooms:level94 run time set night");
            server.runOnServer(s -> Level94.enter(s.getPlayerList().getPlayers().get(0)));
            ctx.waitTicks(10);
            boolean[] n = server.computeOnServer(s -> new boolean[]{Level94.isNight(Level94.level(s)), Level94.isNight(s.overworld())});
            System.out.println("[clock] Motion night: " + n[0] + ", overworld night: " + n[1]);
            if (!n[0] || n[1]) throw new AssertionError("Motion should be at night while the overworld is at day");
            long t0 = server.computeOnServer(s -> Level94.level(s).getDefaultClockTime());
            ctx.waitTicks(100);
            long t1 = server.computeOnServer(s -> Level94.level(s).getDefaultClockTime());
            System.out.println("[clock] Motion clock moved " + (t1 - t0) + " ticks in 100");
            if (t1 - t0 < 50) throw new AssertionError("Motion's clock isn't running");
            for (String[] shot : new String[][]{{"night", "night"}, {"day", "day"}, {"dusk", "12500"}}) {
                server.runCommand("execute in backrooms:level94 run time set " + shot[1]);
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p 20 90 20 facing 0 80 -60"));
                ctx.waitTicks(40);
                try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                ctx.takeScreenshot(TestScreenshotOptions.of("motion_clock_" + shot[0]).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
        } finally {
            Level94.pauseBuilding = false;
        }
    }
}
