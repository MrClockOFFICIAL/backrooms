package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.*;
import net.minecraft.world.entity.EntitySpawnReason;

/** Cars on the roads, residents at work and in panic. */
public class ClockLifeClientTest implements FabricClientGameTest {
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
            ClockSchedule.hourOverride = 12f;
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) { Suburb.build(L, i, j); SuburbData.get(L).add(i, j); }
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, 0.5, Suburb.GROUND + 1, 0.5, 0);
                return 0;
            });
            ctx.waitTicks(600);
            String cars = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                var list = L.getEntities(ClockMen.CAR, e -> true);
                StringBuilder b = new StringBuilder("cars=" + list.size());
                for (var c : list) b.append(String.format(" [v%d %.1f,%.1f]", c.variant(), c.getX(), c.getZ()));
                return b.toString();
            });
            System.out.println("LIFE " + cars);
            check(!cars.startsWith("cars=0"), "cars should appear on the roads: " + cars);
            ctx.waitTicks(100);
            String cars2 = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                var list = L.getEntities(ClockMen.CAR, e -> true);
                StringBuilder b = new StringBuilder("cars=" + list.size());
                for (var c : list) b.append(String.format(" [v%d %.1f,%.1f]", c.variant(), c.getX(), c.getZ()));
                return b.toString();
            });
            System.out.println("LIFE later " + cars2);
            check(!cars.equals(cars2), "the cars should be driving: " + cars2);
            // a car and a worker, in front of the camera
            server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                var P = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(P, L, 5.5, Suburb.GROUND + 1, 14.5, 0);
                for (int k = 0; k < 2; k++) {
                    CarEntity c = ClockMen.CAR.create(L, EntitySpawnReason.COMMAND);
                    c.place(1, k == 0 ? 1 : -1, 0, k == 0 ? 24 : 40, k == 0 ? 4 : 1);
                    L.addFreshEntity(c);
                }
                ClockManEntity w = ClockMen.TYPE.create(L, EntitySpawnReason.COMMAND);
                w.setJob(Occupation.CASHIER);
                w.workUntil = L.getGameTime() + 4000;
                w.setPos(6.5, Suburb.GROUND + 1, 24.5);
                L.addFreshEntity(w);
                ClockManEntity p2 = ClockMen.TYPE.create(L, EntitySpawnReason.COMMAND);
                p2.setJob(Occupation.RESIDENT);
                p2.panicUntil = L.getGameTime() + 4000;
                p2.setPos(4.5, Suburb.GROUND + 1, 20.5);
                L.addFreshEntity(p2);
                return 0;
            });
            ctx.waitTicks(2);
            String modes = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                StringBuilder b = new StringBuilder();
                for (var c : L.getEntities(ClockMen.TYPE, e -> true)) b.append(c.job()).append(":").append(c.mode()).append(" ");
                return b.toString();
            });
            System.out.println("LIFE modes " + modes);
            check(modes.contains("CASHIER:1") && modes.contains("RESIDENT:2"), "work and panic modes should show: " + modes);
            server.runCommand("execute in backrooms:clock run tp @p 5.5 65 14.5 0 8");
            ctx.waitTicks(4);
            ctx.takeScreenshot(TestScreenshotOptions.of("998_cars_and_work").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            // a cul-de-sac cell and the military tunnels
            String cs = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                int[] cul = null, base = null;
                for (int i = -9; i <= 9; i++) for (int j = -9; j <= 9; j++) {
                    int k = Suburb.kind(L.getSeed(), i, j);
                    if (k == 6 && cul == null) cul = new int[]{i, j};
                    if (k == 4 && base == null) base = new int[]{i, j};
                }
                if (cul == null || base == null) return "missing " + cul + base;
                Suburb.build(L, cul[0], cul[1]);
                Suburb.build(L, base[0], base[1]);
                int homes = SuburbData.get(L).near("home", new net.minecraft.core.BlockPos(cul[0] * 64 + 32, 64, cul[1] * 64 + 32), 40).size();
                int FL = Suburb.GROUND - 8;
                boolean checkpoint = L.getBlockState(new net.minecraft.core.BlockPos(base[0] * 64 + 44, FL + 1, base[1] * 64 + 21)).is(net.minecraft.world.level.block.Blocks.IRON_DOOR);
                boolean barracks = L.getBlockState(new net.minecraft.core.BlockPos(base[0] * 64 + 29, FL + 1, base[1] * 64 + 10)).getBlock().getDescriptionId().contains("wool");
                int mil = SuburbData.get(L).near("milpt", new net.minecraft.core.BlockPos(base[0] * 64 + 32, FL, base[1] * 64 + 21), 40).size();
                BackroomsDims.send(s.getPlayerList().getPlayers().get(0), L, cul[0] * 64 + 32, 70, cul[1] * 64 - 20, 0);
                return "ok culHomes=" + homes + " checkpoint=" + checkpoint + " barracks=" + barracks + " milpts=" + mil + " cul=" + cul[0] + "," + cul[1];
            });
            System.out.println("LIFE " + cs);
            check(cs.startsWith("ok") && !cs.contains("culHomes=0") && cs.contains("checkpoint=true") && cs.contains("barracks=true") && !cs.contains("milpts=0"), "cul-de-sac / military tunnels: " + cs);
            String[] cc = cs.substring(cs.indexOf("cul=") + 4).split(",");
            int cx = Integer.parseInt(cc[0]) * 64, cz = Integer.parseInt(cc[1]) * 64;
            server.runCommand("execute in backrooms:clock run tp @p " + (cx + 32) + " 72 " + (cz + 4) + " 0 22");
            ctx.waitTicks(60);
            ctx.takeScreenshot(TestScreenshotOptions.of("997_culdesac").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
        }
    }
}