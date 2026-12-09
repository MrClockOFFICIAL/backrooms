package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.*;

/** Street lamps are dark by day and lit by night; shops lock their doors at night. */
public class ClockNightClientTest implements FabricClientGameTest {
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
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Suburb.build(L, i, j);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, 30, 66, 20, 0);
                return 0;
            });
            for (float hour : new float[]{12f, 22f}) {
                ClockSchedule.hourOverride = hour;
                ctx.waitTicks(220);
                String r = server.computeOnServer(s -> {
                    var L = ClockDimension.level(s);
                    boolean lit = false, found = false;
                    for (int x = -20; x < 80 && !found; x++) for (int z = -20; z < 80; z++) {
                        var st = L.getBlockState(new net.minecraft.core.BlockPos(x, Suburb.GROUND + 7, z));
                        if (st.is(ClockBlocks.STREET_LAMP)) { found = true; lit = st.getValue(ClockBlocks.Lamp.LIT); break; }
                    }
                    var shops = SuburbData.get(L).near("shop", new net.minecraft.core.BlockPos(30, 64, 30), 200);
                    boolean iron = false;
                    for (var pt : shops) if (L.getBlockState(pt.pos().offset(0, 0, -2)).is(net.minecraft.world.level.block.Blocks.IRON_DOOR)) iron = true;
                    return "lamp found=" + found + " lit=" + lit + " ironShopDoor=" + iron;
                });
                System.out.println("NIGHT hour " + hour + " " + r);
                check(r.contains("found=true"), "no lamp found: " + r);
                if (hour < 13) check(r.contains("lit=false") && r.contains("ironShopDoor=false"), "day: " + r);
                else check(r.contains("lit=true") && r.contains("ironShopDoor=true"), "night: " + r);
                server.runCommand("execute in backrooms:clock run tp @p 20 66 -4 0 8");
                ctx.waitTicks(30);
                ctx.takeScreenshot(TestScreenshotOptions.of("996_night_" + (int) hour).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            }
            ClockSchedule.hourOverride = -1f;
        }
    }
}
