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

/** The suburb's cells: a street, a house from outside, a house from inside, the town centre, a park, an estate. */
public class SuburbClientTest implements FabricClientGameTest {
    private void shot(ClientGameTestContext ctx, String n) {
        ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private void at(TestServerContext s, ClientGameTestContext ctx, double x, double y, double z, float yaw, float pitch) {
        s.runCommand(String.format("execute in backrooms:clock run tp @p %f %f %f %f %f", x, y, z, yaw, pitch));
        ctx.waitTicks(25);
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
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, 0.5, 80, 0.5, 0);
                long t = System.nanoTime();
                for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) Suburb.build(L, i, j);
                System.out.println("SUBURB 49 cells in " + (System.nanoTime() - t) / 1000000 + " ms");
                int[] k = new int[6];
                for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) k[Suburb.kind(L.getSeed(), i, j)]++;
                System.out.println("SUBURB kinds " + java.util.Arrays.toString(k));
                return 0;
            });
            ctx.waitTicks(60);
            at(server, ctx, 30, 66, 30, -30, 8);
            shot(ctx, "970_suburb_street");
            // find a house cell
            int[] h = server.computeOnServer(s -> {
                for (int i = 2; i <= 3; i++) for (int j = -3; j <= 3; j++) if (Suburb.kind(ClockDimension.level(s).getSeed(), i, j) == 2) return new int[]{i, j};
                return new int[]{2, 0};
            });
            double hx = h[0] * 64 + 5, hz = h[1] * 64 + 5;
            at(server, ctx, hx + 18, 68, hz - 14, 0, 18);
            shot(ctx, "971_suburb_house_front");
            at(server, ctx, hx + 40, 90, hz - 20, 20, 35);
            shot(ctx, "972_suburb_lots_above");
            at(server, ctx, hx + 19, 65, hz + 15, 90, 20);
            shot(ctx, "973_suburb_house_inside");
            at(server, ctx, 20, 75, 20, -135, 25);
            shot(ctx, "974_suburb_centre");
            at(server, ctx, 18, 68, -4, 0, 20);
            shot(ctx, "975_suburb_police_front");
            at(server, ctx, 19, 66, 14, 0, 40);
            shot(ctx, "976_suburb_police_inside");
            at(server, ctx, 4.5, 65, 14.5, 180, 55);
            shot(ctx, "977_suburb_manhole");
            at(server, ctx, 0.5, 56, 24, 0, 0);
            shot(ctx, "978_suburb_tunnel");
            at(server, ctx, 0.5, 56, 38, 0, 5);
            shot(ctx, "979_suburb_tunnel_b");
            server.computeOnServer(sv -> {
                var L = ClockDimension.level(sv);
                for (int x : new int[]{2, 3, 4, 6, 10, 11}) {
                    StringBuilder b = new StringBuilder("COL x=" + x + ": ");
                    for (int y = 54; y <= 61; y++) b.append(L.getBlockState(new net.minecraft.core.BlockPos(x, y, 19)).getBlock().getDescriptionId().replace("block.backrooms.", "").replace("block.minecraft.", "m:")).append(",");
                    System.out.println(b);
                }
                return 0;
            });
            at(server, ctx, 3.5, 56, 17.5, -50, 12);
            shot(ctx, "980_tunnel_room_a");
            at(server, ctx, 3.5, 56, 47.5, -50, 12);
            shot(ctx, "981_tunnel_room_b");
            at(server, ctx, 3.5, 56, 30.5, -90, 5);
            shot(ctx, "982_tunnel_branch");
            at(server, ctx, 13.5, 56, 30.5, -90, 10);
            shot(ctx, "983_tunnel_branch_end");
        }
    }
}
