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
import net.lal.backrooms.clock.Occupation;
import net.minecraft.world.entity.EntitySpawnReason;

/** The occupational hats: one clock guy per hat style in a row, front and from above, to see that each covers the propeller. */
public class ClockHatsClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p night_vision 99999 0 true");
            server.runCommand("gamemode creative @p");
            Occupation[] jobs = {Occupation.RESIDENT, Occupation.POLICE, Occupation.SECURITY, Occupation.SOLDIER, Occupation.FIREFIGHTER, Occupation.MEDIC,
                    Occupation.POSTAL, Occupation.BUILDER, Occupation.COOK, Occupation.CASHIER, Occupation.LANDSCAPER, Occupation.TEACHER, Occupation.MECHANIC};
            server.computeOnServer(s -> {
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), ClockDimension.level(s), 0.5, 64, 0.5, 0);
                return 0;
            });
            ctx.waitTicks(40);
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int i = 0; i < jobs.length; i++) {
                    ClockManEntity e = ClockMen.TYPE.create(L, EntitySpawnReason.TRIGGERED);
                    e.setKind(0);
                    e.setJob(jobs[i]);
                    e.setNoAi(true);
                    e.setPos(-9.0 + 1.5 * i, ClockDimension.FLOOR_Y, 9.0);
                    e.setYRot(180f);
                    e.yBodyRot = e.yHeadRot = 180f;
                    L.addFreshEntity(e);
                }
                return 0;
            });
            server.runCommand("execute in backrooms:clock run tp @p 0 66.5 -1 0 8");
            ctx.waitTicks(30);
            ctx.takeScreenshot(TestScreenshotOptions.of("996_clock_hats").withSize(1920, 700).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            server.runCommand("execute in backrooms:clock run tp @p 0 70 3 0 35");
            ctx.waitTicks(20);
            ctx.takeScreenshot(TestScreenshotOptions.of("997_clock_hats_above").withSize(1920, 700).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
        }
    }
}
