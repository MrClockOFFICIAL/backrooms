package net.lal.backrooms.test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.halls.Crates;
import net.lal.backrooms.level1.halls.Flickers;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.HallsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** What goes on in the Halls by itself: the small flickers (a few lights, some seconds, and every one back on), what they let in, and what a blackout does to one. */
public class HallsLifeClientTest implements FabricClientGameTest {
    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static Map<BlockPos, Boolean> lights(ServerLevel L, BlockPos at) {
        Map<BlockPos, Boolean> out = new HashMap<>();
        for (BlockPos p : Level1.lamps(L, at, 40)) { var s = L.getBlockState(p); if (Level1.isLight(s)) out.put(p.immutable(), s.getValue(Level1Blocks.Tube.LIT)); }
        return out;
    }

    private static int off(ServerLevel L, Map<BlockPos, Boolean> before) { int n = 0; for (var e : before.entrySet()) if (e.getValue() && !L.getBlockState(e.getKey()).getValue(Level1Blocks.Tube.LIT)) n++; return n; }

    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noWorkers = Crates.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.renderDistance().set(8); mc.options.fov().set(80); });
            Map<BlockPos, Boolean> before = w.getServer().computeOnServer(s -> {
                ServerPlayer p = player(s);
                Level1.enter(p);
                ServerLevel L = Level1.level(s);
                Level1.buildAround(L, 0, 0, 1);
                p.setGameMode(GameType.SPECTATOR);
                p.teleportTo(L, 24.5, Halls.floorY(3), 26.5, Set.of(), -90, 0, false);
                return lights(L, p.blockPosition());
            });
            c.waitTicks(200);
            long c0 = System.nanoTime();
            c.waitTicks(120);
            double calm = (System.nanoTime() - c0) / 1e9;
            long lit = before.values().stream().filter(q -> q).count();
            System.out.println("[life] " + lit + " of " + before.size() + " lights lit");
            check(lit > 40, "hardly a light on");
            c.takeScreenshot(TestScreenshotOptions.of("life_lit").withSize(1280, 800));
            HallsConfig.get().flickerSmiler = 0;
            check(w.getServer().computeOnServer(s -> Flickers.start(Level1.level(s), player(s))), "no lights to flicker");
            int most = 0, dark = 0, ticks = 0;
            for (; ticks < 400 && w.getServer().computeOnServer(s -> Flickers.any()); ticks++) {
                int n = w.getServer().computeOnServer(s -> off(Level1.level(s), before));
                most = Math.max(most, n);
                if (n > 0) dark++;
                if (ticks == 70) c.takeScreenshot(TestScreenshotOptions.of("life_dark").withSize(1280, 800));
                c.waitTick();
            }
            int m = most, k = dark, t = ticks;
            System.out.println("[life] a flicker: at most " + m + " blocks of light out, for " + k + " ticks of " + t);
            check(m >= 3 && m < lit / 2, m + " blocks of light went out");
            check(k >= 80 && t < 320, "out for " + k + " of " + t);
            check(w.getServer().computeOnServer(s -> off(Level1.level(s), before)) == 0, "lights left off after it");

            // a blackout on top of one, and out of it again: nothing left dark
            w.getServer().runOnServer(s -> Flickers.start(Level1.level(s), player(s)));
            c.waitTicks(60);
            w.getServer().runOnServer(s -> {
                long t0 = System.nanoTime();
                Level1.startBlackout(Level1.level(s), 60);
                long t1 = System.nanoTime();
                Level1.endBlackout(Level1.level(s));
                long t2 = System.nanoTime();
                Level1.startBlackout(Level1.level(s), 60);
                System.out.printf("[life] a blackout: %.0f ms to put them all out, %.0f ms to light them again%n", (t1 - t0) / 1e6, (t2 - t1) / 1e6);
                check(t2 - t0 < 2e9, "a blackout holds the game up");
                check(!Flickers.any(), "a flicker in a blackout");
            });
            long b0 = System.nanoTime();
            c.waitTicks(90);
            System.out.printf("[life] 90 ticks of it took %.1f s (standing in the light before: 120 took %.1f)%n", (System.nanoTime() - b0) / 1e9, calm);
            check(w.getServer().computeOnServer(s -> off(Level1.level(s), before)) == 0, "lights left off after a blackout");

            // and what comes of them
            int[] got = w.getServer().computeOnServer(s -> {
                ServerPlayer p = player(s);
                p.teleportTo(Level1.level(s), 24.5, Halls.floorY(-4), 26.5, Set.of(), -90, 0, false);                 // (floor H, where it's darkest)
                return new int[]{Flickers.smilers, Flickers.crates};
            });
            c.waitTicks(100);
            w.getServer().runOnServer(s -> { HallsConfig g = HallsConfig.get(); g.flickerSmiler = 1; g.crateAfterFlicker = 1; Crates.paused = false; });
            for (int q = 0; q < 4; q++) { w.getServer().runOnServer(s -> Flickers.start(Level1.level(s), player(s))); c.waitTicks(300); }
            int[] now = {Flickers.smilers - got[0], Flickers.crates - got[1]};
            System.out.println("[life] of 4 flickers, " + now[0] + " Smilers and " + now[1] + " crates");
            check(now[0] >= 1 && now[1] >= 1, "nothing came of four flickers: " + now[0] + ", " + now[1]);
            // by themselves: every so often
            int was = Flickers.count;
            w.getServer().runOnServer(s -> { HallsConfig g = HallsConfig.get(); g.flickerLeast = 5; g.flickerMost = 20; player(s).setGameMode(GameType.CREATIVE); Level1.noEvents = false; });
            c.waitTicks(900);
            check(Flickers.count >= was + 1, "none by themselves");
            System.out.println("[life] " + (Flickers.count - was) + " in 45 seconds, set to every 5 to 20");
        } finally { Crates.paused = false; Level1.noEvents = false; HallsConfig.set(new HallsConfig()); }
    }
}
