package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.TownPlan;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.minecraft.core.Direction;

/** The people of the clock town: everyone has a home, a name and a day; nobody walks through walls; those near are really there, and keep to their hours. */
public class TownLivesClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900, Y = TownPlan.Y;
    private int shot = 4300;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(320, 180);
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode spectator @p");
            server.runCommand("execute in backrooms:clock run time set " + (System.getenv("CLOCK_HOUR") == null ? 4500 : Math.floorMod((int) (Double.parseDouble(System.getenv("CLOCK_HOUR")) * 1000) - 6000, 24300)));
            server.runCommand("gamerule advance_time true");
            server.runCommand("weather clear 999999");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(4); mc.options.simulationDistance().set(5); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            java.util.List<String> bad = server.computeOnServer(s -> net.lal.backrooms.clock.TownLook.people(ClockDimension.level(s), x -> System.out.println("[lives] " + x)));
            for (String b : bad) System.out.println("[lives] BAD " + b);
            String only = System.getenv("CLOCK_LIVES");
            for (String q : (only == null || only.isEmpty() ? "7.95;0;300;1,12.3;1;200;1,17.2;5.93;395;1,20;8;300;1,23.5;4;300;1" : only).split(",")) {
                String[] a = q.split(";");
                double hour = Double.parseDouble(a[0]), dial = Double.parseDouble(a[1]), far = Double.parseDouble(a[2]);
                server.runCommand("execute in backrooms:clock run time set " + Math.floorMod((int) (hour * 1000) - 6000, 24300));
                double x = TownPlan.px(dial, far) + .5, z = TownPlan.pz(dial, far) + .5, up = Double.parseDouble(a[3]);
                float yaw = (float) Math.toDegrees(Math.atan2(x, -z));
                ctx.runOnClient(mc -> { mc.options.renderDistance().set(6); mc.options.broadcastOptions(); });
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %.2f %.2f %.2f %.1f %.1f", x, Y + up, z, yaw, up > 5 ? 25f : 4f));
                int t0 = server.computeOnServer(s -> s.getTickCount());
                for (int k = 0; k < 4; k++) {
                    int until = t0 + 200 + k * 120;
                    while (server.computeOnServer(s -> s.getTickCount()) < until) ctx.waitTicks(5);
                    System.out.println("[lives] " + hour + " after " + (until - t0) + ": " + server.computeOnServer(s -> net.lal.backrooms.clock.TownLook.near(ClockDimension.level(s))));
                    if (k > 0) {
                        boolean walking = k != 2;
                        double[] v = server.computeOnServer(s -> net.lal.backrooms.clock.TownLook.beside(ClockDimension.level(s), walking));
                        if (v != null) {
                            double dx = v[3] - v[0], dy = v[4] - v[1] - 1.62, dz = v[5] - v[2];
                            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %.2f %.2f %.2f %.1f %.1f", v[0], v[1], v[2], Math.toDegrees(Math.atan2(-dx, dz)), -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
                            ctx.waitTicks(6);
                            net.minecraft.world.phys.Vec3 at = new net.minecraft.world.phys.Vec3(v[3], v[4] - 1.1, v[5]);
                            String there = server.computeOnServer(s -> ClockDimension.level(s).getEntities(net.lal.backrooms.clock.ClockMen.TYPE, c -> c.distanceToSqr(at) < 9).stream().map(c -> c.getId() + " mode " + c.mode() + " " + c.position() + " age " + c.tickCount).toList().toString());
                            String seen = ctx.computeOnClient(mc -> { var l = new java.util.ArrayList<String>(); for (var e : mc.level.entitiesForRendering()) if (e instanceof net.lal.backrooms.clock.ClockManEntity c && c.distanceToSqr(at) < 9) l.add(c.getId() + " mode " + c.mode() + " " + c.position() + " invisible " + c.isInvisible()); return l.toString(); });
                            System.out.println("[lives] looking at " + at + ": server " + there + ", client " + seen);
                        }
                    }
                    ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "%d_lives_%.0f_%d", shot++, hour, k)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
                }
            }
            if (!bad.isEmpty()) throw new AssertionError(bad.size() + " things wrong with the town's people");
        }
    }
}

