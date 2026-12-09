package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** Anomalies, the secret ways (military door, estate shed), tunnel crews, and the windows and doors of the houses. */
public class ClockExtrasClientTest implements FabricClientGameTest {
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
            // find a house cell, a base and an estate; build them and their neighbours
            String info = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                int[] house = null, base = null, estate = null;
                for (int i = -9; i <= 9; i++) for (int j = -9; j <= 9; j++) {
                    int k = Suburb.kind(L.getSeed(), i, j);
                    if (k == 2 && house == null && i >= 2) house = new int[]{i, j};
                    if (k == 4 && base == null) base = new int[]{i, j};
                    if (k == 3 && estate == null) estate = new int[]{i, j};
                }
                if (house == null || base == null || estate == null) return "missing house/base/estate " + house + base + estate;
                for (int[] c : new int[][]{house, base, estate}) Suburb.build(L, c[0], c[1]);
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Suburb.build(L, i, j);
                int FL = Suburb.GROUND - 8, G = Suburb.GROUND;
                boolean door = L.getBlockState(new BlockPos(base[0] * 64 + 4, FL + 1, base[1] * 64 + 21)).is(Blocks.IRON_DOOR);
                boolean hatch = L.getBlockState(new BlockPos(base[0] * 64 + 17, G, base[1] * 64 + 17)).is(Blocks.IRON_TRAPDOOR);
                boolean carpet = L.getBlockState(new BlockPos(estate[0] * 64 + 10, G + 1, estate[1] * 64 + 38)).getBlock().getDescriptionId().contains("carpet");
                boolean shaft = L.getBlockState(new BlockPos(estate[0] * 64 + 10, FL + 3, estate[1] * 64 + 38)).is(Blocks.LADDER);
                return "ok milDoor=" + door + " milHatch=" + hatch + " estateCarpet=" + carpet + " estateLadder=" + shaft + " house=" + house[0] + "," + house[1];
            });
            System.out.println("EXTRAS " + info);
            check(info.startsWith("ok") && info.contains("milDoor=true") && info.contains("milHatch=true") && info.contains("estateCarpet=true") && info.contains("estateLadder=true"), "secret ways: " + info);
            String[] hc = info.substring(info.indexOf("house=") + 6).split(",");
            int hx = Integer.parseInt(hc[0]) * 64, hz = Integer.parseInt(hc[1]) * 64;
            // anomalies: lights in every house, lamps by day
            ClockSchedule.hourOverride = 12f;
            String an = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                var P = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(P, L, hx + 30, 66, hz + 30, 0);
                return "sent";
            });
            ctx.waitTicks(30);
            String lights = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                var P = s.getPlayerList().getPlayers().get(0);
                ClockAnomalies.fire(L, P, ClockAnomalies.LIGHTS, L.getGameTime());
                ClockAnomalies.fire(L, P, ClockAnomalies.LAMPS, L.getGameTime());
                ClockAnomalies.fire(L, P, ClockAnomalies.BELLS, L.getGameTime());
                int lit = 0;
                for (var h : SuburbData.get(L).near("home", P.blockPosition(), 70)) if (L.getBlockState(h.pos().above(2)).is(Blocks.LIGHT)) lit++;
                return "lightsOn=" + lit;
            });
            System.out.println("EXTRAS anomalies " + lights);
            check(!lights.equals("lightsOn=0"), "the anomaly should switch house lights on: " + lights);
            ctx.waitTicks(220);
            String lamp = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int x = hx; x < hx + 64; x++) for (int z = hz; z < hz + 64; z++) {
                    var st = L.getBlockState(new BlockPos(x, Suburb.GROUND + 7, z));
                    if (st.is(ClockBlocks.STREET_LAMP)) return "lampLit=" + st.getValue(ClockBlocks.Lamp.LIT);
                }
                return "nolamp";
            });
            System.out.println("EXTRAS lamps " + lamp);
            check(lamp.equals("lampLit=true"), "streetlights should burn by day during the anomaly: " + lamp);
            ClockSchedule.hourOverride = -1f;
            // tunnel crews appear near a player in the tunnels
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                var P = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(P, L, 0.5, Suburb.GROUND - 7, 40, 0);
                return 0;
            });
            ctx.waitTicks(500);
            int crew = server.computeOnServer(s -> ClockDimension.level(s).getEntities(ClockMen.TYPE, e -> e.tunnel).size());
            System.out.println("EXTRAS crew " + crew);
            check(crew >= 1, "tunnel crews should appear near a player in the tunnels");
            // look at a house: front door framed, windows full
            server.computeOnServer(s -> { BackroomsDims.send(s.getPlayerList().getPlayers().get(0), ClockDimension.level(s), hx + 18, 66, hz - 3, 0); return 0; });
            ctx.waitTicks(40);
            server.runCommand("execute in backrooms:clock run tp @p " + (hx + 18) + " 66 " + (hz - 2) + " 0 10");
            ctx.waitTicks(30);
            ctx.takeScreenshot(TestScreenshotOptions.of("999_house_front").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
        }
    }
}
