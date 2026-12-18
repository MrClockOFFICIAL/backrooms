package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.AudioTest;

/** "/backrooms audio test <place>": every place has sounds, a run plays them in turn, each is cut after 8 s, and "audio stop" ends it. */
public class AudioTestClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            StringBuilder counts = new StringBuilder();
            for (String place : AudioTest.PLACES.keySet()) {
                int n = AudioTest.sounds(place).size();
                counts.append(place).append(' ').append(n).append(", ");
                if (n == 0) throw new AssertionError("no sounds found for place " + place);
            }
            System.out.println("[audio] sounds per place: " + counts);
            server.runCommand("gamemode survival @p");
            server.runCommand("execute as @p at @s run backrooms audio test studio");
            ctx.waitTicks(5);
            boolean on = server.computeOnServer(s -> AudioTest.running(s.getPlayerList().getPlayers().get(0)));
            if (!on) throw new AssertionError("the audio test did not start");
            // the first sound is cut after 160 ticks and the next starts after the 20-tick gap
            ctx.waitTicks(AudioTest.CUT_TICKS + AudioTest.GAP_TICKS + 10);
            boolean still = server.computeOnServer(s -> AudioTest.running(s.getPlayerList().getPlayers().get(0)));
            if (!still) throw new AssertionError("the audio test ended after one sound");
            server.runCommand("execute as @p at @s run backrooms audio stop");
            ctx.waitTicks(3);
            boolean off = server.computeOnServer(s -> !AudioTest.running(s.getPlayerList().getPlayers().get(0)));
            if (!off) throw new AssertionError("'audio stop' did not stop the test");
            server.runCommand("execute as @p at @s run backrooms audio test nowhere");
            ctx.waitTicks(3);
            boolean bad = server.computeOnServer(s -> AudioTest.running(s.getPlayerList().getPlayers().get(0)));
            if (bad) throw new AssertionError("an unknown place started a test");
            System.out.println("[audio] start, cut, stop and unknown place all behave");
        }
    }
}
