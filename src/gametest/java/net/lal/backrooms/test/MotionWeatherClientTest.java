package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Weather;
import net.minecraft.world.effect.MobEffects;

/** Clayfall (harmless) and Snowstos (slows and sickens whoever is under open sky). */
public class MotionWeatherClientTest implements FabricClientGameTest {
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
            server.runCommand("gamemode survival @p");
            server.runCommand("gamerule advance_time false");
            server.runCommand("execute in backrooms:level94 run time set 2000");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.computeOnServer(s -> { Level94.enter(s.getPlayerList().getPlayers().get(0)); return 0; });
            server.runCommand("execute in backrooms:level94 run tp @p 14 65 14 facing 0 66 0");
            ctx.waitTicks(40);
            server.computeOnServer(s -> { Level94Weather.plan(Level94Weather.Kind.CLAYFALL, Level94.level(s).getGameTime(), 0); return 0; });
            ctx.waitTicks(60);
            ctx.takeScreenshot(TestScreenshotOptions.of("clayfall").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            boolean slowed = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).hasEffect(MobEffects.SLOWNESS));
            if (slowed) throw new AssertionError("Clayfall should be harmless");
            server.computeOnServer(s -> { Level94Weather.plan(Level94Weather.Kind.SNOWSTOS, Level94.level(s).getGameTime(), -Level94Weather.WARNING_TICKS); return 0; });
            ctx.waitTicks(60);
            ctx.takeScreenshot(TestScreenshotOptions.of("snowstos").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            boolean hit = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).hasEffect(MobEffects.SLOWNESS) && s.getPlayerList().getPlayers().get(0).hasEffect(MobEffects.NAUSEA));
            System.out.println("[weather] snowstos effects on someone in the open: " + hit);
            if (!hit) throw new AssertionError("Snowstos should slow and sicken someone under open sky");
            // under a roof: nothing new
            server.runCommand("effect clear @p");
            server.runCommand("execute in backrooms:level94 run setblock 14 68 14 minecraft:stone");
            server.runCommand("execute in backrooms:level94 run setblock 14 67 14 minecraft:stone");
            server.runCommand("execute in backrooms:level94 run tp @p 14 65 15");
            server.runCommand("execute in backrooms:level94 run fill 12 70 12 16 70 16 minecraft:stone");
            ctx.waitTicks(60);
            boolean sheltered = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).hasEffect(MobEffects.SLOWNESS));
            System.out.println("[weather] effects under a roof: " + sheltered);
            if (sheltered) throw new AssertionError("a roof should shelter from Snowstos");
            // the roll is rare
            int days = 0;
            java.util.Random r = new java.util.Random(7);
            for (int i = 0; i < 1000; i++) if (r.nextInt(Level94Weather.MORNING_ODDS) == 0) days++;
            System.out.println("[weather] days with weather in 1000: " + days);
        } finally {
            Level94.pauseBuilding = false;
        }
    }
}
