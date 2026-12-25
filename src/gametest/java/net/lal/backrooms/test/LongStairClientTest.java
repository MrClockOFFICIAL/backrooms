package net.lal.backrooms.test;

import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.client.StairClient;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Level 9223372036854775807: the numbers, the steps underfoot, walking up them for real, and the moves that keep the stairs going for ever. */
public class LongStairClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    static void numbers() {
        Num low = new Num(0, Long.MIN_VALUE + 2), past = low.plus(-5);
        check(past.lap() == -1 && past.n() == Long.MAX_VALUE - 2, "past the bottom: " + past);
        check(past.plus(5).equals(low) && low.minus(past) == 5 && past.minus(low) == -5, "and back: " + past.plus(5) + " " + low.minus(past));
        check(past.compareTo(low) < 0 && low.compareTo(Num.TOP) < 0, "order");
        for (long d = -200; d < 200; d++) check(low.plus(d).inTurn() == Math.floorMod(low.inTurn() + d, 72L), "the turn goes wrong over the end, at " + d);
        check(new Num(0, 7).minus(new Num(0, -3)) == 10 && Num.TOP.n() == 9223372036854773807L, "sums");
        check(Num.TOP.minus(low) == Long.MAX_VALUE, "too far apart to say");
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        numbers();
        TheEndClientTest.quiet();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode creative @p", "effect give @p resistance 99999 4 true"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            // the Starting Room
            server.runOnServer(s -> LongStair.enter(s.getPlayerList().getPlayers().getFirst()));
            arrive(ctx, server);
            at(ctx, server, 40, 6, -46, 40, -8);
            shot(ctx, "stair_room");
            at(ctx, server, 26, 0, 10, 110, -22);
            shot(ctx, "stair_foot");
            // every step of two turns can be stood on, and says the right number
            go(ctx, server, "0");
            for (int k = 1; k <= 144; k += 5) {
                stand(ctx, server, k);
                Num on = ctx.computeOnClient(mc -> StairClient.step());
                check(on != null && on.equals(new Num(0, k)), "standing on step " + k + " says " + on);
            }
            // up them on foot
            go(ctx, server, "100");
            Num from = number(server);
            ctx.getInput().holdKey(o -> o.keyUp);
            for (int t = 0; t < 400; t++) {
                ctx.runOnClient(mc -> {
                    double a = Math.atan2(mc.player.getZ(), mc.player.getX()), r = Math.hypot(mc.player.getX(), mc.player.getZ());
                    mc.player.setYRot((float) Math.toDegrees(a) + (float) ((r - 15.5) * 25));
                });
                ctx.waitTick();
            }
            ctx.getInput().releaseKey(o -> o.keyUp);
            ctx.waitTicks(5);
            Num to = number(server);
            System.out.println("[stair] 20 seconds on foot: from " + from + " to " + to);
            check(to.minus(from) > 40, "walking up got from " + from + " only to " + to);
            for (String[] q : new String[][]{{"400", "stair_on", "-14"}, {"400", "stair_down", "72"}, {"400", "stair_up", "-55"}}) {
                go(ctx, server, q[0]);
                float pitch = Float.parseFloat(q[2]);
                ctx.runOnClient(mc -> { mc.player.setXRot(pitch); if (pitch > 60) mc.player.setYRot(mc.player.getYRot() + 75); });
                shot(ctx, q[1]);
            }
            // thousands of steps: the numbers count on through the moves, and the view doesn't change
            int wraps = Columns.wraps;
            go(ctx, server, "1690");
            Num n = number(server);
            shot(ctx, "stair_before");
            for (int i = 0; i < 700; i++) {
                Num was = n;
                server.runOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); step(p, 6); });
                ctx.waitTick();
                n = number(server);
                check(n.minus(was) == 6, "six steps up from " + was + " is " + n + " (at y " + server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getY()) + ")");
            }
            System.out.println("[stair] 4,200 steps, moved " + (Columns.wraps - wraps) + " times, now at " + n);
            check(Columns.wraps - wraps >= 3, "never moved");
            for (int i = 0; i < 700; i++) {
                Num was = n;
                server.runOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); step(p, -6); });
                ctx.waitTick();
                n = number(server);
                check(n.minus(was) == -6, "six steps down from " + was + " is " + n);
            }
            check(n.n() == 1690 || Math.abs(n.n() - 1690) < 2, "up and down again: " + n);
            // one move, looked at: the picture before, and the pictures of the next frames
            go(ctx, server, "1690");
            server.runOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); step(p, 2 * Columns.EDGE - 1 - LongStair.under(p.getY())); });   // the last step before the end of whichever stretch this is
            ctx.runOnClient(mc -> mc.player.setXRot(10));
            ctx.waitTicks(60);
            ctx.takeScreenshot(TestScreenshotOptions.of("stair_move_0").withSize(960, 600));
            double y0 = ctx.computeOnClient(mc -> mc.player.getY());
            server.runOnServer(s -> step(s.getPlayerList().getPlayers().getFirst(), 1));
            java.nio.file.Path[] f = new java.nio.file.Path[7];
            for (int i = 1; i <= 6; i++) { ctx.waitTick(); f[i] = ctx.takeScreenshot(TestScreenshotOptions.of("stair_move_" + i).withSize(960, 600)); }
            for (int i = 1; i < 6; i++) {
                double d = apart(f[i], f[6]);
                System.out.printf("[stair] frame %d after the move differs from the last by %.2f%n", i, d);
                check(d < 2, "the move can be seen: frame " + i + " after it differs by " + d);
            }
            double y1 = ctx.computeOnClient(mc -> mc.player.getY());
            System.out.println("[stair] one move: from y " + y0 + " to " + y1);
            check(y1 < y0 - 600, "it wasn't moved: " + y0 + " to " + y1);
            // over the end of a long
            go(ctx, server, "" + (Long.MIN_VALUE + 6));
            for (int i = 0; i < 12; i++) { server.runOnServer(s -> step(s.getPlayerList().getPlayers().getFirst(), -1)); ctx.waitTick(); }
            n = number(server);
            check(n.lap() == -1 && n.n() == Long.MAX_VALUE - 5, "past the bottom you're on " + n);
            go(ctx, server, "4000000000000");
            shot(ctx, "stair_far");
        }
    }

    /** How far apart two pictures are: the mean difference of a pixel, 0 to 255. */
    static double apart(java.nio.file.Path a, java.nio.file.Path b) {
        try {
            var p = javax.imageio.ImageIO.read(a.toFile());
            var q = javax.imageio.ImageIO.read(b.toFile());
            long sum = 0;
            int n = 0;
            for (int y = 0; y < p.getHeight(); y += 2) for (int x = 0; x < p.getWidth(); x += 2, n++) sum += Math.abs((p.getRGB(x, y) >> 8 & 255) - (q.getRGB(x, y) >> 8 & 255));
            return sum / (double) n;
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    /** So many steps on, round the middle. */
    static void step(ServerPlayer p, int by) {
        Columns.Column c = Columns.of(p);
        int k = LongStair.under(p.getY()) + by;
        Vec3 at = LongStair.middle(k);
        p.teleportTo(c.x() + at.x, at.y, c.z() + at.z);
    }

    static void stand(ClientGameTestContext ctx, TestServerContext server, int k) {
        Vec3 v = LongStair.middle(k);
        at(ctx, server, v.x, v.y + .05, v.z, LongStair.uphill(k), 0);
        ctx.waitTicks(6);
    }

    static Num number(TestServerContext server) { return server.computeOnServer(s -> Columns.number(s.getPlayerList().getPlayers().getFirst())); }

    static void go(ClientGameTestContext ctx, TestServerContext server, String n) {
        Num to = new Num(0, Long.parseLong(n));
        boolean[] there = new boolean[1];
        server.runOnServer(s -> Columns.go(s.getPlayerList().getPlayers().getFirst(), to, p -> there[0] = true));
        for (int i = 0; i < 1200 && !there[0]; i++) ctx.waitTick();
        check(there[0], "never got to step " + n);
        ctx.waitTicks(15);
        Num at = number(server);
        check(at.equals(to), "sent to " + n + ", but on " + at);
    }

    static void arrive(ClientGameTestContext ctx, TestServerContext server) {
        for (int i = 0; i < 1200; i++) { if (server.computeOnServer(s -> LongStair.in(s.getPlayerList().getPlayers().getFirst().level()))) { ctx.waitTicks(20); return; } ctx.waitTick(); }
        throw new AssertionError("never got to the Starting Room");
    }

    static void at(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "execute as @p at @p run tp @s %.3f %.3f %.3f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(2);
    }

    static void shot(ClientGameTestContext ctx, String name) {
        ctx.waitTicks(70);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 800));
    }
}
