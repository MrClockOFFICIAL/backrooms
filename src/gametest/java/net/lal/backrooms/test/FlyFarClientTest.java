package net.lal.backrooms.test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.lal.backrooms.Noclip;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Flying fast over ground nobody has seen, in an ordinary world: the server must never stop, and /backrooms go must work afterwards. */
public class FlyFarClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Noclip.MINESHAFT_RARITY = 1;                                                      // every mineshaft chunk, so a short flight meets several
        AtomicInteger ticks = new AtomicInteger();
        AtomicBoolean done = new AtomicBoolean();
        ServerTickEvents.END_SERVER_TICK.register(s -> ticks.incrementAndGet());
        Thread dog = new Thread(() -> {                                                   // a stuck server would hang the test too: say where, and stop
            int last = -1;
            long since = System.currentTimeMillis();
            while (!done.get()) {
                try { Thread.sleep(1000); } catch (InterruptedException e) { return; }
                int now = ticks.get();
                if (now != last || now == 0) { last = now; since = System.currentTimeMillis(); continue; }
                if (System.currentTimeMillis() - since < 60_000) continue;
                System.out.println("[fly] AssertionError: the server stopped at tick " + now);
                Thread.getAllStackTraces().forEach((t, st) -> {
                    if (!t.getName().equals("Server thread")) return;
                    for (StackTraceElement e : st) System.out.println("[fly]   at " + e);
                });
                System.out.flush();
                Runtime.getRuntime().halt(3);
            }
        }, "fly watchdog");
        dog.setDaemon(true);
        dog.start();
        try (TestSingleplayerContext sp = ctx.worldBuilder().setUseConsistentSettings(false).create()) {
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode spectator @p");
            int before = Noclip.mineshaftWalls, steps = 0;
            while (steps < 100 || steps < 700 && Noclip.mineshaftWalls - before < 6) {
                steps++;
                server.runCommand("execute as @p at @s run tp @s ~32 200 ~ -90 20");
                ctx.waitTicks(4);
            }
            int walls = Noclip.mineshaftWalls - before;
            System.out.println("[fly] flew " + steps * 32 + " blocks, " + walls + " flickering walls put in mineshafts");
            check(walls > 0, "met no mineshaft to put a wall in: the flight proves nothing");
            ctx.waitTicks(100);
            check(server.computeOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); return p.level().hasChunkAt(p.blockPosition()); }), "no ground under the player after the flight");
            server.runCommand("execute as @p run backrooms go level0");
            Trip.arrive(ctx, server);
            ctx.waitTicks(100);
            check(server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().level().dimension() != Level.OVERWORLD), "/backrooms go did nothing after the flight");
            System.out.println("[fly] OK: /backrooms go works after the flight");
        } finally {
            done.set(true);
            Noclip.MINESHAFT_RARITY = 8;
        }
    }
}
