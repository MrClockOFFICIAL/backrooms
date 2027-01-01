package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.DeathRespawn;
import net.lal.backrooms.longstair.Climate;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Mist;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.Perils;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** What Level 9223372036854775807 does to you: heat and cold, gusts (warned of, and nothing to somebody crouching), lightning, the lightness in the mist, and the two ways of falling. */
public class LongPerilClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    interface Is { boolean ok(Num n, long time); }

    static Num find(long about, long time, Is is) {
        for (long k = 0; k < 400_000; k++) { Num n = new Num(0, about + (about < 0 ? -k : k) * 72); if (is.ok(n, time)) return n; }
        throw new AssertionError("no such step near " + about);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        numbers();
        TheEndClientTest.quiet();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode survival @p"}) server.runCommand(c);
            server.runOnServer(s -> LongStair.enter(s.getPlayerList().getPlayers().getFirst()));
            LongStairClientTest.arrive(ctx, server);
            // the cold, far up
            go(ctx, server, find(1_000_000_000_000_000L, now(server), (n, t) -> Climate.weather(n) == Climate.Weather.ICE && Climate.gust(n, t + 100) < 0 && Climate.gust(n, t + 200) < 0));
            ctx.waitTicks(100);
            int froze = server.computeOnServer(s -> player(s).getTicksFrozen());
            System.out.println("[peril] frozen: " + froze);
            check(froze > 60, "it isn't cold up there: " + froze);
            ctx.takeScreenshot(TestScreenshotOptions.of("peril_cold").withSize(1280, 800));
            // a gust: standing, then crouching
            for (boolean crouch : new boolean[]{false, true}) {
                long t0 = now(server);
                Num n = find(crouch ? 60_000_000_000L : 50_000_000_000L, t0, (k, t) -> Climate.weather(k) == Climate.Weather.WIND && Climate.gust(k, t + 240) == 0 && Climate.gust(k, t + 239) < 0);
                go(ctx, server, n);
                if (crouch) ctx.getInput().holdKey(o -> o.keyShift);
                while (now(server) < t0 + 240 + 20) ctx.waitTick();
                Vec3 a = server.computeOnServer(s -> player(s).position());
                while (now(server) < t0 + 240 + Climate.WARN - 4) ctx.waitTick();
                if (!crouch) ctx.takeScreenshot(TestScreenshotOptions.of("peril_gust").withSize(1280, 800));
                double before = a.distanceTo(server.computeOnServer(s -> player(s).position()));
                ctx.waitTicks(Climate.PUSH + 12);
                double after = a.distanceTo(server.computeOnServer(s -> player(s).position()));
                System.out.printf("[peril] gust, crouching %b: moved %.2f in the warning, %.2f after%n", crouch, before, after);
                check(before < .05, "pushed without a warning: " + before);
                check(crouch ? after < .05 : after > .8, "crouching " + crouch + ", the gust moved you " + after);
                if (crouch) ctx.getInput().releaseKey(o -> o.keyShift);
            }
            // mist: light on your feet
            go(ctx, server, find(40_000, now(server), (n, t) -> Mist.at(n, t + 40) > .85));
            ctx.waitTicks(20);
            double g = server.computeOnServer(s -> player(s).getAttributeValue(Attributes.GRAVITY));
            System.out.println("[peril] gravity in the mist: " + g);
            check(g < .06 && g > .04, "gravity in the mist: " + g);
            // lightning
            int strikes = Perils.strikes;
            server.runCommand("effect give @p resistance 9999 4 true");
            server.runOnServer(s -> Perils.strikeNow = true);
            for (int t = 0; t < 60 && Perils.strikes == strikes; t++) { if (t == 20) ctx.takeScreenshot(TestScreenshotOptions.of("peril_sparks").withSize(1280, 800)); ctx.waitTick(); }
            check(Perils.strikes > strikes, "no lightning");
            ctx.takeScreenshot(TestScreenshotOptions.of("peril_strike").withSize(1280, 800));
            // down the middle: Level 0, less of you, and a page
            server.runOnServer(s -> { player(s).getInventory().clearContent(); Sanity.set(player(s), 90); });
            server.runOnServer(s -> net.lal.backrooms.achieve.Tally.of(player(s)).set("visit.stairs_hi", net.lal.backrooms.achieve.Tally.of(player(s)).get("visit.stairs_lo") + 21 * LongStair.TURN));        // (they've been round it twenty-one times)
            drop(server, 0);
            ctx.waitTicks(Perils.FALL - 20);
            ctx.takeScreenshot(TestScreenshotOptions.of("peril_falling").withSize(1280, 800));
            for (int t = 0; t < 600 && !server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0); t++) ctx.waitTick();
            check(server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0 && player(s).isAlive()), "falling down the middle doesn't take you to Level 0");
            Ach.check(sp, "leap_of_faith");
            float sane = server.computeOnServer(s -> Sanity.get(player(s)));
            int pages = server.computeOnServer(s -> player(s).getInventory().countItem(Items.WRITTEN_BOOK));
            System.out.println("[peril] woke up with sanity " + sane + " and " + pages + " page(s)");
            check(sane < 50 && pages == 1, "sanity " + sane + ", pages " + pages);
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> Math.abs(player(s).getAttributeValue(Attributes.GRAVITY) - .08) < 1e-6), "still light on your feet in Level 0");
            // off the outside: that's the end of you
            go(ctx, server, new Num(0, 40_000));
            int deaths = DeathRespawn.count;
            drop(server, 30);
            for (int t = 0; t < Perils.FALL + 200 && !server.computeOnServer(s -> player(s).isDeadOrDying()); t++) ctx.waitTick();
            check(server.computeOnServer(s -> player(s).isDeadOrDying()), "falling off the outside doesn't kill you");
            ctx.waitTicks(30);
            ctx.runOnClient(mc -> { mc.player.respawn(); mc.gui.setScreen(null); });
            for (int t = 0; t < 400 && DeathRespawn.count == deaths; t++) ctx.waitTick();
            check(DeathRespawn.count > deaths, "dying there doesn't wake you up in Level 0");
        }
    }

    private static void drop(TestServerContext server, double out) {
        server.runOnServer(s -> { ServerPlayer p = player(s); Columns.Column c = Columns.of(p); p.teleportTo(c.x() + out * .924, p.getY(), c.z() + out * .383); });
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static long now(TestServerContext server) { return server.computeOnServer(s -> LongStair.level(s).getGameTime()); }

    private static void go(ClientGameTestContext ctx, TestServerContext server, Num n) {
        server.runOnServer(s -> Columns.go(player(s), n, null));
        for (int t = 0; t < 600 && !n.equals(LongStairClientTest.number(server)); t++) ctx.waitTick();
        check(n.equals(LongStairClientTest.number(server)), "not at " + n + " but at " + LongStairClientTest.number(server));
        float yaw = LongStair.uphill(n.inTurn());
        ctx.runOnClient(mc -> { mc.player.setYRot(yaw); mc.player.setXRot(5); });
        ctx.waitTicks(10);
    }

    /** The sums, without a world. */
    private static void numbers() {
        int hot = 0, cold = 0, all = 40_000;
        double most = -1e9, least = 1e9;
        for (int i = 0; i < all; i++) {
            double d = Climate.degrees(Num.ZERO, true, i * 97L);
            most = Math.max(most, d);
            least = Math.min(least, d);
            if (d > 35) hot++;
            if (d < -4) cold++;
        }
        System.out.printf("[peril] the Starting Room: %.0f to %.0f degrees, hot %.0f%%, cold %.0f%% of the time%n", least, most, 100. * hot / all, 100. * cold / all);
        check(most <= 1001 && most > 700 && least > -60 && least < -30 && hot > all / 10 && hot < all / 3 && cold > all / 12 && cold < all / 3, "the Starting Room's swings");
        check(Climate.degrees(new Num(0, Long.MAX_VALUE - 5000), false, 0) < -70 && Climate.degrees(new Num(0, 500), false, 0) > -30, "it isn't colder the higher you go");
        for (long t = 0, last = -1; t < 200_000; t++) {
            int g = Climate.gust(new Num(0, 7_000_000_000L), t);
            check(g < 0 || g == 0 || g == last + 1, "a gust that starts at " + g + " after " + last);
            last = g;
        }
        int[] w = new int[5];
        for (int i = 0; i < 20_000; i++) w[Climate.weather(new Num(0, 3_000_000_000_000_000L + i * (long) Climate.STRETCH)).ordinal()]++;
        System.out.println("[peril] weather far up, of 20000: " + java.util.Arrays.toString(w));
        for (int k : w) check(k > 700, "some weather never comes: " + java.util.Arrays.toString(w));
    }
}
