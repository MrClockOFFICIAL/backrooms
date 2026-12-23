package net.lal.backrooms.test;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;

/** How long the ways into the backrooms, and the ground made on the way, hold the game up; and what it was doing meanwhile. */
public class SpeedClientTest implements FabricClientGameTest {
    /** Looks at what the server's thread is doing every few milliseconds. */
    private static final class Watch implements AutoCloseable {
        final Map<String, Integer> mine = new HashMap<>(), deep = new HashMap<>(), waiting = new HashMap<>(), others = new HashMap<>();
        volatile boolean on = true;
        int n;
        final Thread t;

        Watch(Thread server) {
            t = new Thread(() -> {
                while (on) {
                    StackTraceElement[] st = server.getStackTrace();
                    n++;
                    java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>();
                    for (StackTraceElement e : st) if (e.getClassName().startsWith("net.lal")) seen.add(e.getClassName().replace("net.lal.backrooms.", "") + "." + e.getMethodName() + ":" + e.getLineNumber());
                    for (String s : seen) mine.merge(s, 1, Integer::sum);
                    boolean waits = false;                                                   // waiting for a chunk: who asked
                    StringBuilder who = new StringBuilder();
                    int k = 0;
                    for (StackTraceElement e : st) {
                        if (e.getMethodName().equals("managedBlock")) waits = true;
                        if (waits && e.getClassName().startsWith("net.lal") && k++ < 4) who.append(e.getClassName().replaceAll(".*\\.", "")).append('.').append(e.getMethodName()).append(':').append(e.getLineNumber()).append(" < ");
                    }
                    if (waits && k > 0) waiting.merge(who.toString(), 1, Integer::sum);
                    StringBuilder b = new StringBuilder();
                    for (int i = 0; i < Math.min(7, st.length); i++) b.append(st[i].getClassName().replaceAll(".*\\.", "")).append('.').append(st[i].getMethodName()).append(" < ");
                    deep.merge(b.toString(), 1, Integer::sum);
                    if (n % 10 == 0) for (var e : Thread.getAllStackTraces().entrySet()) {
                        if (e.getKey() == server || e.getKey().getState() != Thread.State.RUNNABLE) continue;
                        for (StackTraceElement f : e.getValue()) if (f.getClassName().startsWith("net.lal") && !f.getClassName().contains(".test.")) { others.merge(e.getKey().getName().replaceAll("[0-9]+", "#") + " " + f, 1, Integer::sum); break; }
                    }
                    try { Thread.sleep(5); } catch (InterruptedException x) { return; }
                }
            }, "speed-watch");
            t.setDaemon(true);
            t.start();
        }

        @Override public void close() { on = false; try { t.join(); } catch (InterruptedException x) { throw new RuntimeException(x); } }

        void top(String what) {
            if (!Boolean.getBoolean("backrooms.speed.detail")) return;
            for (var m : new Object[][]{{"mod", mine, 16}, {"at", deep, 8}, {"waits for a chunk", waiting, 8}, {"elsewhere", others, 5}}) {
                @SuppressWarnings("unchecked") var map = (Map<String, Integer>) m[1];
                map.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit((Integer) m[2])
                        .forEach(e -> System.out.println(String.format(Locale.ROOT, "[speed]   %s %s %d%% %s", what, m[0], 100 * e.getValue() / Math.max(1, m[0].equals("elsewhere") ? n / 10 : n), e.getKey())));
            }
        }
    }

    private static long gcMs() {
        long t = 0;
        for (var g : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) t += g.getCollectionTime();
        return t;
    }

    private static void memory(String when) {
        System.gc();
        var h = java.lang.management.ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        System.out.println("[speed] memory " + when + ": " + (h.getUsed() >> 20) + " MB in use of " + (h.getMax() >> 20));
    }

    private static void timed(ClientGameTestContext ctx, TestServerContext server, String what, String command, int after) {
        Thread st = server.computeOnServer(s -> Thread.currentThread());
        Watch w = new Watch(st);
        long t0 = System.nanoTime(), gc = gcMs();
        double cmd = command == null ? 0 : server.computeOnServer(s -> {
            long a = System.nanoTime();
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER), command);
            return (System.nanoTime() - a) / 1e6;
        });
        double worst = 0, sum = 0, wait = 0;
        for (int i = 0; i < after; i++) {
            long a = System.nanoTime();
            ctx.waitTick();
            double ms = (System.nanoTime() - a) / 1e6;
            if (server.computeOnServer(s -> net.lal.backrooms.Ahead.waiting(s.getPlayerList().getPlayers().getFirst()))) {        // still on the way: playing on meanwhile
                wait = (System.nanoTime() - t0) / 1e6;
                if (wait < 60_000) i--;
            }
            worst = Math.max(worst, ms);
            sum += ms;
        }
        w.close();
        System.out.println(String.format(Locale.ROOT, "[speed] %s: the command held the game %.0f ms, arrived after %.0f ms; then %d ticks took %.0f ms, the longest %.0f; %.1f s in all, %d ms of it tidying memory; at %s", what, cmd, Math.max(cmd, wait), after, sum, worst, (System.nanoTime() - t0) / 1e9, gcMs() - gc,
                server.computeOnServer(s -> { var p = s.getPlayerList().getPlayers().getFirst(); return p.level().dimension().identifier() + " " + p.blockPosition().toShortString(); })));
        w.top(what);
        // nothing that sends you somewhere may stop the game to wait for the ground there (it took one to nine seconds before)
        if (command != null && command.startsWith("backrooms")) {
            if (cmd > 1000) throw new AssertionError(what + ": the command held the game for " + Math.round(cmd) + " ms");
            if (wait >= 60_000) throw new AssertionError(what + ": still not there after a minute");
        }
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        memory("at the title screen");
        int view = Integer.getInteger("backrooms.speed.view", 12);
        Map<String, Integer> making = new HashMap<>();
        boolean[] on = {true};
        int[] busy = {0, 0};
        Thread look = new Thread(() -> {                                    // while a world is made: whose code the busy threads are in
            while (on[0]) {
                for (var e : Thread.getAllStackTraces().entrySet()) {
                    if (e.getKey().getState() != Thread.State.RUNNABLE || e.getValue().length < 3 || !(e.getKey().getName().startsWith("Worker") || e.getKey().getName().startsWith("Server thread"))) continue;
                    busy[0]++;
                    for (StackTraceElement f : e.getValue()) if (f.getClassName().startsWith("net.lal")) { busy[1]++; making.merge(f.getClassName() + "." + f.getMethodName() + ":" + f.getLineNumber(), 1, Integer::sum); break; }
                }
                try { Thread.sleep(20); } catch (InterruptedException x) { return; }
            }
        });
        look.setDaemon(true);
        look.start();
        long t0 = System.nanoTime();
        try (TestSingleplayerContext sp = ctx.worldBuilder().setUseConsistentSettings(false).create()) {
            System.out.println("[speed] a new world: " + (System.nanoTime() - t0) / 1_000_000 + " ms; the mod's own code in " + busy[1] + " of " + busy[0] + " looks at the busy threads " + making);
            on[0] = false;
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p resistance infinite 255 true");
            server.runOnServer(s -> s.getPlayerList().setViewDistance(view));
            ctx.runOnClient(mc -> mc.options.renderDistance().set(view));
            // the worst moment for it: the world outside has only just started to be made
            timed(ctx, server, "tp far, and at once", "tp @s 9000 150 9000", 1);
            timed(ctx, server, "backrooms while the overworld is still being made", "backrooms", 60);
            server.runCommand("execute in minecraft:overworld run tp @p 0 150 0");
            timed(ctx, server, "standing in the overworld", null, 100);
            timed(ctx, server, "overworld, new ground", "tp @s 5000 150 5000", 100);
            memory("in the overworld");
            for (int i = 0; i < 3; i++) timed(ctx, server, "backrooms " + i, "backrooms", 60);
            timed(ctx, server, "level 0, standing", null, 200);
            memory("in level 0");
            timed(ctx, server, "studio", "backrooms go studio", 60);
            timed(ctx, server, "poolrooms", "backrooms go poolrooms", 60);
            timed(ctx, server, "deep pools", "backrooms go deep_pools", 40);
            timed(ctx, server, "parking lot", "backrooms go parking_lot", 40);
            memory("at the end");
        }
    }
}
