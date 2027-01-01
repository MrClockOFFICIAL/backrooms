package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.dreamworld.client.DreamMusic;

/** The Dreamworld's two songs: none elsewhere, one begins there, it stops when you leave, and the other one is next. */
public class DreamMusicClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext c) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = c.worldBuilder().create()) {
            TestServerContext s = sp.getServer();
            s.runCommand("gamemode spectator @p");
            for (var e : LevelSounds.DREAM_SONGS) check(c.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(e.location()) != null), "no sound for " + e.location());
            c.runOnClient(mc -> DreamMusic.soon());
            c.waitTicks(60);
            check(c.computeOnClient(mc -> DreamMusic.played()) == 0, "it played outside the Dreamworld");
            for (int visit = 1; visit <= 2; visit++) {
                s.runCommand("execute in backrooms:dreamworld run tp @p 0 150 0");
                c.waitTicks(60);
                c.runOnClient(mc -> DreamMusic.soon());
                c.waitTicks(30);
                int n = visit;
                check(c.computeOnClient(mc -> DreamMusic.played()) == n, "songs begun on visit " + n + ": " + c.computeOnClient(mc -> DreamMusic.played()));
                System.out.println("[dream-music] visit " + n + ": sounding " + c.computeOnClient(DreamMusic::playing));
                s.runCommand("execute in minecraft:overworld run tp @p 0 100 0");
                c.waitTicks(80);
                check(!c.computeOnClient(DreamMusic::playing), "it went on after leaving");
            }
        }
    }

    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
}
