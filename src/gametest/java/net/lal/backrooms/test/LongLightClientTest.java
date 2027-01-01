package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Mist;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.client.StairClient;
import net.minecraft.server.level.ServerPlayer;

/** The light of Level 9223372036854775807: brighter the higher and darker the deeper, the glare, banks of mist, and mist to hide being moved to another shaft. */
public class LongLightClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    /** A step on that turn with next to no mist now, or with a bank. */
    static Num find(long about, long time, boolean thick) {
        for (long k = 0; k < 4000; k++) {
            Num n = new Num(0, about + (about < 0 ? -k : k) * 72);
            double a = Mist.at(n, time), b = Mist.at(n, time + 400);
            if (thick ? a > .85 && b > .8 : a < .06 && b < .06) return n;
        }
        throw new AssertionError("no such mist near " + about);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        int banks = 0;
        for (int i = 0; i < 20000; i++) { double m = Mist.at(new Num(0, i * 1013L), 0); check(m >= 0 && m <= 1, "mist of " + m); if (m > .5) banks++; }
        System.out.printf("[light] thick mist on %.1f%% of steps%n", banks / 200.);
        check(banks > 1400 && banks < 5000, "thick mist on " + banks + " steps of 20000");
        TheEndClientTest.quiet();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode survival @p", "effect give @p resistance 99999 4 true"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runOnServer(s -> LongStair.enter(s.getPlayerList().getPlayers().getFirst()));
            LongStairClientTest.arrive(ctx, server);
            long[] at = {-9_000_000_000_000_000_000L, -1_000_000_000_000L, -1_000_000L, 5_000, 1_000_000_000L, 8_000_000_000_000_000_000L};      // (not within 3000 of the Starting Room: it is gone after the first of these, and Ends turns you round)
            double was = -1;
            for (int i = 0; i < at.length; i++) {
                go(ctx, server, at[i], false);
                Path p = shot(ctx, "light_" + i);
                double b = brightest(p);                                    // (the void: what's in the picture besides differs from step to step)
                System.out.printf("[light] step %d: brightness %.1f%n", at[i], b);
                check(b > was, "it isn't brighter at " + at[i] + " than further down: " + b + ", there " + was);
                was = b;
            }
            // looking out at the white, high up
            view(ctx, server, true);
            ctx.waitTicks(30);
            shot(ctx, "light_glare");
            boolean blind = false;
            for (int t = 0; t < 200 && !blind; t++) { ctx.waitTick(); blind = ctx.computeOnClient(mc -> StairClient.blind()) > .9f; }
            check(blind, "staring at the white never blinds you");
            ctx.waitTicks(20);
            check(bright(shot(ctx, "light_blind")) > 235, "blind, and you can see (with the display hidden)");
            view(ctx, server, false);
            ctx.waitTicks(240);
            check(ctx.computeOnClient(mc -> StairClient.blind()) < .05f, "it doesn't pass: " + ctx.computeOnClient(mc -> StairClient.blind()));
            // mist
            go(ctx, server, 40_000, true);
            shot(ctx, "light_mist");
            check(ctx.computeOnClient(mc -> StairClient.mist()) > .7f, "no mist in a bank of it: " + ctx.computeOnClient(mc -> StairClient.mist()));
            // to another shaft, with nothing to be seen of it
            go(ctx, server, 90_000, false);
            int moves = Columns.moves;
            Num from = LongStairClientTest.number(server);
            double least = 1e9;
            for (int t = 0; t < 400 && Columns.moves == moves; t++) { server.runOnServer(s -> { if (Columns.moves == moves) Columns.apart(s.getPlayerList().getPlayers().getFirst()); }); ctx.waitTick(); }
            check(Columns.moves == moves + 1, "not moved");
            Path[] f = new Path[4];
            for (int i = 0; i < f.length; i++) { f[i] = ctx.takeScreenshot(TestScreenshotOptions.of("light_over_" + i).withSize(960, 600)); least = Math.min(least, ctx.computeOnClient(mc -> StairClient.mist())); ctx.waitTick(); }
            check(least > .9, "the mist isn't there when you're moved: " + least);
            for (int i = 1; i < f.length; i++) { double d = LongStairClientTest.apart(f[0], f[i]); System.out.printf("[light] frame %d after going over: %.2f%n", i, d); check(d < 6, "being moved to another shaft can be seen: " + d); }
            check(LongStairClientTest.number(server).equals(from), "another step after it: " + from + ", " + LongStairClientTest.number(server));
            ctx.waitTicks(200);
            shot(ctx, "light_over_after");
        }
    }

    private static void go(ClientGameTestContext ctx, TestServerContext server, long about, boolean thick) {
        long time = server.computeOnServer(s -> LongStair.level(s).getGameTime());
        Num n = find(about, time + 100, thick);
        server.runOnServer(s -> Columns.go(s.getPlayerList().getPlayers().getFirst(), n, null));
        for (int t = 0; t < 600 && !n.equals(LongStairClientTest.number(server)); t++) ctx.waitTick();
        check(n.equals(LongStairClientTest.number(server)), "not at " + n + " but at " + LongStairClientTest.number(server));
        view(ctx, server, false);
        ctx.waitTicks(130);
    }

    /** Along the stairs, or straight out. */
    private static void view(ClientGameTestContext ctx, TestServerContext server, boolean out) {
        double[] a = server.computeOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); Columns.Column c = Columns.of(p); return new double[]{p.getX() - c.x(), p.getZ() - c.z()}; });
        float yaw = (float) Math.toDegrees(Math.atan2(-a[0], a[1]));
        // (outwards there's a pillar here and there: a little to one side, if one is in the way)
        ctx.runOnClient(mc -> {
            mc.player.setYRot(out ? yaw : yaw + 125);
            mc.player.setXRot(out ? 0 : 12);
            if (out) for (int k = 0; k < 60; k++) {
                mc.player.setYRot(yaw + (k % 2 == 0 ? k : -k));
                var eye = mc.player.getEyePosition();
                if (mc.level.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(mc.player.getViewVector(1).scale(56)), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) break;
            }
        });
        ctx.waitTicks(2);
    }

    private static Path shot(ClientGameTestContext ctx, String n) { return ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(1280, 800)); }

    /** How bright the brightest fiftieth of a picture is. */
    static double brightest(Path a) {
        try {
            var p = javax.imageio.ImageIO.read(a.toFile());
            int[] of = new int[256];
            int n = 0;
            for (int y = 0; y < p.getHeight(); y += 3) for (int x = 0; x < p.getWidth(); x += 3, n++) of[p.getRGB(x, y) >> 8 & 255]++;
            int k = 255;
            for (int left = n / 50; k > 0 && (left -= of[k]) > 0; ) k--;
            return k;
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    static double bright(Path a) {
        try {
            var p = javax.imageio.ImageIO.read(a.toFile());
            long sum = 0;
            int n = 0;
            for (int y = 0; y < p.getHeight(); y += 3) for (int x = 0; x < p.getWidth(); x += 3, n++) sum += p.getRGB(x, y) >> 8 & 255;
            return sum / (double) n;
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
}
