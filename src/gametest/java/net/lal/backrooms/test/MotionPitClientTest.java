package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Town;

/** Motion's terraced pit on the outer hills: it is there, and falling down it lands in the Dreamworld. */
public class MotionPitClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Level94.noSpawns = true;
        Level94.noMusic = true;
        Level94.pauseBuilding = true;
        net.lal.backrooms.dreamworld.Dreamworld.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set 2000");
            server.runCommand("gamerule advance_time false");
            server.runCommand("effect give @p resistance 99999 255 true");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            int[] c = server.computeOnServer(s -> {
                var L = Level94.level(s);
                Level94.enter(s.getPlayerList().getPlayers().get(0));
                int[] pc = Level94.buildAround(L, 0, 0, 0).pitCenter();
                net.lal.backrooms.level94.Level94.buildAround(L, pc[0], pc[1], 2);
                return pc;
            });
            ctx.waitTicks(10);
            int top = server.computeOnServer(s -> Level94.surface(Level94.level(s), c[0], c[1]));
            check(server.computeOnServer(s -> Level94.level(s).getBlockState(new net.minecraft.core.BlockPos(c[0], top - 40, c[1])).isAir()), "no pit at the hill's middle");
            server.runCommand("gamemode spectator @p");
            int[][] shots = {{c[0] - 70, top + 30, c[1] + 4, c[0] + 10, top - 40, c[1]}, {c[0] - 9, top - 25, c[1] + 2, c[0], 5, c[1]}};
            String[] names = {"motion_pit_bowl", "motion_pit_shaft"};
            for (int k = 0; k < 2; k++) {
                int[] a = shots[k];
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p %d %d %d facing %d %d %d", a[0], a[1], a[2], a[3], a[4], a[5]));
                ctx.waitTicks(30);
                try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                ctx.takeScreenshot(TestScreenshotOptions.of(names[k]).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
            server.runCommand("gamemode creative @p");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p %d %d %d", c[0], Level94Town.GROUND - 8, c[1]));
            ctx.waitTicks(15);
            boolean dream = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension() == net.lal.backrooms.dreamworld.Dreamworld.KEY);
            check(dream, "falling down the pit did not lead to the Dreamworld");
        } finally {
            Level94.pauseBuilding = false;
            net.lal.backrooms.dreamworld.Dreamworld.pauseBuilding = false;
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
