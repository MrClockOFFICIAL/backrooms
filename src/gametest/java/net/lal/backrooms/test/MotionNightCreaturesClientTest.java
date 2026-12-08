package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.SmilerEntity;
import net.lal.backrooms.level94.DeathmothEntity;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Entities;
import net.lal.backrooms.level94.Level94Town;
import net.minecraft.world.entity.EntitySpawnReason;

/** Male Deathmoths and Smilers: rare at night in Motion, gone at dawn. */
public class MotionNightCreaturesClientTest implements FabricClientGameTest {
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
            server.runCommand("execute in backrooms:level94 run time set 18000");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.computeOnServer(s -> { Level94.enter(s.getPlayerList().getPlayers().get(0)); return 0; });
            ctx.waitTicks(40);
            // the odds: a few thousand rolls (about two hours of night) should produce some of each, not hundreds
            int[] n = server.computeOnServer(s -> {
                var L = Level94.level(s);
                var p = s.getPlayerList().getPlayers().get(0);
                int moths = 0, smilers = 0;
                for (int i = 0; i < 3000; i++) {
                    Level94.spawnRare(L);
                    for (var m : L.getEntitiesOfClass(DeathmothEntity.class, p.getBoundingBox().inflate(500))) { moths++; m.discard(); }
                    for (var m : L.getEntitiesOfClass(SmilerEntity.class, p.getBoundingBox().inflate(500))) { smilers++; m.discard(); }
                }
                return new int[]{moths, smilers};
            });
            System.out.println("[night] in 3000 rolls: moths " + n[0] + " smilers " + n[1]);
            if (n[0] < 5 || n[0] > 60) throw new AssertionError("Deathmoth rate off: " + n[0] + " in 3000 rolls");
            // a moth by a light, photographed
            server.runCommand("gamemode spectator @p");
            server.runCommand("execute in backrooms:level94 run tp @p 20 70 20 facing 12 70 12");
            server.computeOnServer(s -> {
                var L = Level94.level(s);
                DeathmothEntity e = Level94Entities.DEATHMOTH.create(L, EntitySpawnReason.TRIGGERED);
                e.snapTo(12.5, 70, 12.5, 225, 0);
                e.setNoAi(true);
                L.addFreshEntity(e);
                return 0;
            });
            ctx.waitTicks(60);
            ctx.takeScreenshot(TestScreenshotOptions.of("deathmoth").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            // dawn: they go
            server.runCommand("execute in backrooms:level94 run time set 2000");
            ctx.waitTicks(80);
            int left = server.computeOnServer(s -> Level94.level(s).getEntitiesOfClass(DeathmothEntity.class, s.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(500)).size());
            System.out.println("[night] moths left after dawn: " + left);
            if (left != 0) throw new AssertionError("the moths should be gone at dawn");
        } finally {
            Level94.pauseBuilding = false;
        }
    }
}
