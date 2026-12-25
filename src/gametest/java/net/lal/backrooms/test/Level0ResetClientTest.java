package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsReset;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.level0.L0Config;

/** [ANSWER 16 Dec] "/backrooms level0 reset confirm" wipes only Level 0 and sends everyone out; "/backrooms level0 defaults" puts its weights back. */
public class Level0ResetClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("execute as @p at @s run backrooms go level0");
            Trip.arrive(ctx, server);
            ctx.waitTicks(80);
            boolean in = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level() == Level0Dimension.level(s));
            if (!in) throw new AssertionError("could not get into Level 0 for the test");
            // the other layers share the dimension: what's written down about them goes with their chunks, or they'd be taken for built and stay empty
            server.runOnServer(s -> net.lal.backrooms.offices.Offices.ensure(Level0Dimension.level(s), 0, 0, 0));
            server.runCommand("execute as @p at @s run backrooms level0 reset confirm");
            ctx.waitTicks(20);
            boolean out = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level() != Level0Dimension.level(s));
            if (!out) throw new AssertionError("the player was not sent out of Level 0");
            for (int i = 0; i < 40 && BackroomsReset.busy; i++) ctx.waitTicks(20);
            if (BackroomsReset.busy) throw new AssertionError("the Level 0 reset never finished");
            System.out.println("[level0reset] chunks wiped: " + BackroomsReset.lastWiped);
            if (BackroomsReset.lastWiped <= 0) throw new AssertionError("no Level 0 chunks were wiped");
            boolean kept = server.computeOnServer(s -> net.lal.backrooms.offices.Offices.Data.get(Level0Dimension.level(s)).has(0, 0, 0));
            if (kept) throw new AssertionError("the Office Floors are still written down as built");
            server.runCommand("execute as @p at @s run backrooms go offices");
            Trip.arrive(ctx, server);
            ctx.waitTicks(40);
            boolean floor = server.computeOnServer(s -> !Level0Dimension.level(s).getBlockState(s.getPlayerList().getPlayers().get(0).blockPosition().below()).isAir());
            if (!floor) throw new AssertionError("no floor on the Office Floors after the reset");
            // the weights go back
            L0Config.get().finClassic = 5;
            server.runCommand("execute as @p at @s run backrooms level0 defaults");
            ctx.waitTicks(5);
            if (L0Config.get().finClassic != new L0Config().finClassic) throw new AssertionError("the defaults were not restored: " + L0Config.get().finClassic);
            System.out.println("[level0reset] weights back to defaults");
        }
    }
}
