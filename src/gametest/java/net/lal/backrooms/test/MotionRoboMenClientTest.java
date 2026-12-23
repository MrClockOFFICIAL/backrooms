package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Town;
import net.lal.backrooms.level94.RoboManEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** The castle gate: closed with two Robo-Men by day (a warning, then a hit), open and unguarded at night. */
public class MotionRoboMenClientTest implements FabricClientGameTest {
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
            int[] cc = server.computeOnServer(s -> {
                Level94.enter(s.getPlayerList().getPlayers().get(0));
                return Level94.buildAround(Level94.level(s), 0, -96, 1).castleCenter();
            });
            int G = Level94Town.GROUND, gx = cc[0] + 3, gz = cc[1] + Level94Town.CONE_R - 2;
            server.runCommand(String.format("execute in backrooms:level94 run tp @p %d %d %d facing %d %d %d", gx, G, gz + 22, gx, G + 1, gz));
            ctx.waitTicks(80);
            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
            ctx.waitTicks(60);
            int[] r = server.computeOnServer(s -> {
                var L = Level94.level(s);
                int bars = 0;
                for (int dy = 0; dy <= 2; dy++) if (L.getBlockState(new BlockPos(gx, G + dy, gz)).is(net.lal.backrooms.level94.Level94Blocks.GATE_BARS)) bars++;
                int guards = L.getEntitiesOfClass(RoboManEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(gx, G, gz + 5)).inflate(24)).size();
                return new int[]{bars, guards};
            });
            System.out.println("[robomen] day: bars " + r[0] + " guards " + r[1]);
            if (r[0] != 3) throw new AssertionError("the gate should be barred by day (bars " + r[0] + ")");
            if (r[1] != 2) throw new AssertionError("two Robo-Men should keep the gate (found " + r[1] + ")");
            ctx.takeScreenshot(TestScreenshotOptions.of("robomen_day").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            // walk up to them: a warning, then a hit
            server.runCommand(String.format("execute in backrooms:level94 run tp @p %d %d %d facing %d %d %d", gx, G, gz + 11, gx, G + 1, gz + 5));
            ctx.waitTicks(30);
            boolean warned = server.computeOnServer(s -> Level94.level(s).getEntitiesOfClass(RoboManEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(gx, G, gz + 5)).inflate(24)).stream().anyMatch(RoboManEntity::isWarning));
            System.out.println("[robomen] warning raised: " + warned);
            if (!warned) throw new AssertionError("a Robo-Man should raise its hand and warn");
            ctx.takeScreenshot(TestScreenshotOptions.of("robomen_warning").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            // the rest of the warning (50 ticks in all), then up to a second before it decides, the walk over and the swing
            float hp = 20f;
            int hitAfter = 0;
            for (; hitAfter < 120 && hp >= 20f; hitAfter++) {
                ctx.waitTick();
                hp = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getHealth());
            }
            System.out.println("[robomen] player health after the warning: " + hp + ", " + (30 + hitAfter) + " ticks after walking up");
            if (30 + hitAfter < 50) throw new AssertionError("it hit before the warning was over");
            if (hp >= 20f) throw new AssertionError("a Robo-Man should hit someone who stays after the warning");
            // night: the gate opens, the guards stand down
            server.runCommand("gamemode creative @p");
            server.runCommand("execute in backrooms:level94 run time set 18000");
            ctx.waitTicks(100);
            int bars = server.computeOnServer(s -> {
                var L = Level94.level(s);
                int b = 0;
                for (int dy = 0; dy <= 2; dy++) if (L.getBlockState(new BlockPos(gx, G + dy, gz)).is(net.lal.backrooms.level94.Level94Blocks.GATE_BARS)) b++;
                return b;
            });
            System.out.println("[robomen] night: bars " + bars);
            if (bars != 0) throw new AssertionError("the gate should be open at night (bars " + bars + ")");
        } finally {
            Level94.pauseBuilding = false;
        }
    }
}
