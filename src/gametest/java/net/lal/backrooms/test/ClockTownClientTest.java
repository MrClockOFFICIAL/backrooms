package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.ClockManEntity;
import net.lal.backrooms.clock.ClockMen;
import net.lal.backrooms.clock.ClockSchedule;
import net.lal.backrooms.clock.Suburb;

/** Residents: they appear near you with homes and jobs, sleep at home at night and go to work by day. */
public class ClockTownClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        ClockDimension.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            ClockSchedule.hourOverride = 3f;
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                int hi = 2, hj = 0;
                search:
                for (int i = 2; i <= 4; i++) for (int j = -3; j <= 3; j++) if (Suburb.kind(L.getSeed(), i, j) == 2) { hi = i; hj = j; break search; }
                for (int i = -1; i <= hi + 1; i++) for (int j = hj - 1; j <= hj + 1; j++) Suburb.build(L, i, j);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, hi * 64 + 32, 80, hj * 64 + 32, 0);
                return 0;
            });
            ctx.waitTicks(900);
            int n = server.computeOnServer(s -> ClockDimension.level(s).getEntities(ClockMen.TYPE, e -> true).size());
            System.out.println("TOWN residents " + n);
            check(n >= 6, "residents should appear near the player, got " + n);
            ClockSchedule.hourOverride = 12f;
            ctx.waitTicks(1200);
            String rep = server.computeOnServer(s -> {
                StringBuilder b = new StringBuilder();
                int atWork = 0, withWork = 0;
                for (ClockManEntity e : ClockDimension.level(s).getEntities(ClockMen.TYPE, x -> true)) {
                    b.append(e.job()).append(e.work == null ? "(none) " : "@" + (int) Math.sqrt(e.blockPosition().distSqr(e.work)) + " ");
                    if (e.work != null) { withWork++; if (e.blockPosition().distSqr(e.work) < 400) atWork++; }
                }
                return atWork + "/" + withWork + " near work: " + b;
            });
            System.out.println("TOWN noon " + rep);
            server.runCommand("execute in backrooms:clock run tp @p ~ ~ ~ 20 30");
            ctx.waitTicks(30);
            ctx.takeScreenshot(TestScreenshotOptions.of("985_town_residents").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            ClockSchedule.hourOverride = -1f;
        }
    }
}
