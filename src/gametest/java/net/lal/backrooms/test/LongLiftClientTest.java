package net.lal.backrooms.test;

import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.Deco;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.StairBlocks;
import net.lal.backrooms.longstair.StairLifts;
import net.lal.backrooms.longstair.client.StairClient;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The lifts of Level 9223372036854775807: where they stand, riding them near, far and enormously far, what you step out onto, the way back, and the dead ones. */
public class LongLiftClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        odds();
        TheEndClientTest.quiet();
        StairLifts.quick = 100;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode survival @p", "effect give @p resistance 99999 4 true"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runOnServer(s -> LongStair.enter(s.getPlayerList().getPlayers().getFirst()));
            LongStairClientTest.arrive(ctx, server);
            standing();
            StairLifts.Cab cab = StairLifts.nearest(0, 0, false);
            Vec3 f = Vec3.atBottomCenterOf(cab.at(-9, 0, 5));
            look(ctx, server, f, Vec3.atCenterOf(cab.at(0, 1, 0)));
            LongStairClientTest.shot(ctx, "lift_out");
            // called from outside, by hand
            look(ctx, server, Vec3.atBottomCenterOf(cab.at(-3, 0, 2)), Vec3.atCenterOf(cab.at(-1, 1, 2)).add(cab.in().getStepX() * .4, 0, cab.in().getStepZ() * .4));
            ctx.getInput().pressKey(o -> o.keyUse);
            ctx.waitTicks(5);
            check(state(server, cab) == 1, "the button outside doesn't open it: " + state(server, cab));
            look(ctx, server, Vec3.atBottomCenterOf(cab.at(-5, 0, 0)), Vec3.atCenterOf(cab.at(2, 1, 0)));
            LongStairClientTest.shot(ctx, "lift_open");
            // rides
            long[] jumps = {5_000, -3_000_000_000L, 2_000_000_000_000_000_000L};
            for (int i = 0; i < jumps.length; i++) {
                long j = jumps[i];
                server.runOnServer(s -> StairLifts.nextJump = j);
                Num from = LongStairClientTest.number(server);
                cab = ride(ctx, server, cab, i == 0 ? "lift_ride" : null);
                Num to = LongStairClientTest.number(server);
                double went = (double) to.minus(from);
                System.out.println("[lift] from " + from.text() + " to " + to.text());
                check(went / j > .3 && went / j < 40, "asked for " + j + " steps and went " + went);
                check(to.inTurn() % Deco.QUARTER == 0, "not at a landing's step: " + to);
                String shown = ctx.computeOnClient(mc -> StairClient.where().base().plus(LongStair.under(mc.player.getY())).text());
                check(shown.equals(to.text()), "the screen says " + shown + " at " + to.text());
                if (i != 1) { StairLifts.Cab c = cab; look(ctx, server, Vec3.atBottomCenterOf(c.at(3, 0, 0)), Vec3.atCenterOf(c.at(0, 1, 0))); LongStairClientTest.shot(ctx, "lift_arrived_" + i); }
                // out of the doors on foot, over the landing, and onto the stairs
                look(ctx, server, Vec3.atBottomCenterOf(cab.at(2, 0, 0)), Vec3.atCenterOf(cab.at(-3, 1, 0)));
                ctx.getInput().holdKey(o -> o.keyUp);
                for (int t = 0; t < 200; t++) {                              // (slower in the cold up there)
                    ctx.waitTick();
                    if (server.computeOnServer(q -> { ServerPlayer p = q.getPlayerList().getPlayers().getFirst(); Columns.Column c = Columns.of(p); return Math.hypot(p.getX() - c.x(), p.getZ() - c.z()); }) < 15.9) break;
                }
                ctx.getInput().releaseKey(o -> o.keyUp);
                ctx.waitTicks(6);
                Num on = ctx.computeOnClient(mc -> StairClient.step());
                double r = server.computeOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); Columns.Column c = Columns.of(p); return Math.hypot(p.getX() - c.x(), p.getZ() - c.z()); });
                System.out.println("[lift] walked out to " + r + " from the middle, on step " + on);
                check(on != null && Math.abs(on.minus(to)) <= 4 && r < 17.3 && r > 13.7, "walking out of the lift doesn't lead onto the stairs: " + r + " from the middle, on " + on + ", the lift is at " + to);
                if (i == 0) {
                    StairLifts.Cab c = cab;
                    Columns.Column col = server.computeOnServer(s -> Columns.of(s.getPlayerList().getPlayers().getFirst()));
                    Vec3 m = LongStair.middle((int) to.minus(col.base) + 9);
                    look(ctx, server, m.add(col.x(), .1, col.z()), Vec3.atCenterOf(c.at(0, 1, 0)));
                    LongStairClientTest.shot(ctx, "lift_landing");
                }
                // and back in, to go on
                StairLifts.Cab c = cab;
                look(ctx, server, Vec3.atBottomCenterOf(c.at(-3, 0, 2)), Vec3.atCenterOf(c.at(-1, 1, 2)).add(c.in().getStepX() * .4, 0, c.in().getStepZ() * .4));
                for (int t = 0; t < 400 && state(server, c) != 0; t++) ctx.waitTick();
                int blew = 0;                                                // pressed in still air: the wind has three seconds' warning, and its own test
                for (; blew < 1200 && gust(server) >= 0; blew++) ctx.waitTick();
                look(ctx, server, Vec3.atBottomCenterOf(c.at(-3, 0, 2)), Vec3.atCenterOf(c.at(-1, 1, 2)).add(c.in().getStepX() * .4, 0, c.in().getStepZ() * .4));      // (a gust may have moved you meanwhile)
                ctx.getInput().pressKey(o -> o.keyUse);
                ctx.waitTicks(5);
                String how = "state " + state(server, c) + ", gust " + gust(server) + " (waited " + blew + "), aimed at " + ctx.computeOnClient(mc -> mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult h
                        ? h.getType() + " " + mc.level.getBlockState(h.getBlockPos()) + " at " + h.getBlockPos().toShortString() + " from " + mc.player.position() : "" + mc.hitResult) + ", the button's by " + c.at(-1, 1, 2).toShortString();
                System.out.println("[lift] pressed on the landing: " + how);
                check(state(server, c) == 1, "the button on the landing doesn't work: " + how);
            }
            // a dead one
            server.runOnServer(s -> LongStair.enter(s.getPlayerList().getPlayers().getFirst()));
            ctx.waitTicks(100);
            StairLifts.Cab dead = StairLifts.nearest(0, 0, true);
            server.runCommand("gamemode creative @p");
            look(ctx, server, Vec3.atBottomCenterOf(dead.at(-3, 0, 1)), Vec3.atCenterOf(dead.at(2, -1, 0)));
            LongStairClientTest.shot(ctx, "lift_dead");
            check(server.computeOnServer(s -> LongStair.level(s).getBlockState(dead.at(2, -1, 0)).isAir() && LongStair.level(s).getBlockState(dead.at(2, -3, 0)).isAir()), "a dead lift has a floor");
        } finally {
            StairLifts.quick = 0;
            StairLifts.nextJump = 0;
        }
    }

    /** Gets in, waits, and comes out somewhere: the lift you're in then. */
    static StairLifts.Cab ride(ClientGameTestContext ctx, TestServerContext server, StairLifts.Cab cab, String pictures) {
        int rides = StairLifts.rides;
        look(ctx, server, Vec3.atBottomCenterOf(cab.at(2, 0, 0)).add(.4, 0, .3), Vec3.atCenterOf(cab.at(0, 2, 0)));
        float yaw = ctx.computeOnClient(mc -> mc.player.getYRot());
        int dir = cab.in().get2DDataValue();
        for (int t = 0; t < 200 && state(server, cab) != 2; t++) ctx.waitTick();
        check(state(server, cab) == 2, "it doesn't leave with somebody in it: " + state(server, cab));
        check(server.computeOnServer(s -> !LongStair.level(s).getBlockState(cab.front()).getValue(StairBlocks.LiftDoor.OPEN)), "it leaves with its doors open");
        ctx.waitTicks(30);
        net.minecraft.core.BlockPos over = cab.at(1, 2, 0);
        String says = ctx.computeOnClient(mc -> mc.level.getBlockEntity(over) instanceof StairBlocks.Shown ? StairClient.display(over, 0) : "nothing at all");
        System.out.println("[lift] on the way the display says " + says);
        check(says.matches("-?[0-9,]+") && !says.equals("0"), "the display on the way says " + says);
        if (pictures != null) ctx.takeScreenshot(TestScreenshotOptions.of(pictures).withSize(1280, 800));
        for (int t = 0; t < 1400 && StairLifts.rides == rides; t++) ctx.waitTick();
        check(StairLifts.rides > rides, "it never got there");
        check(ctx.computeOnClient(mc -> StairClient.out()) == 1, "it wasn't dark when you were moved");
        check(LongLightClientTest.bright(ctx.takeScreenshot(TestScreenshotOptions.of("lift_moved").withSize(480, 300))) < 2, "you can see yourself being moved (with the display hidden)");
        for (int t = 0; t < 400 && ctx.computeOnClient(mc -> StairClient.out()) > 0; t++) ctx.waitTick();
        ctx.waitTicks(30);
        StairLifts.Cab now = server.computeOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            ServerLevel L = LongStair.level(s);
            for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(p.blockPosition().offset(-3, 0, -3), p.blockPosition().offset(3, 0, 3))) {
                var b = L.getBlockState(q);
                if (b.is(StairBlocks.LIFT_DOOR) && b.getValue(StairBlocks.LiftDoor.COL) == 1) return new StairLifts.Cab(q.immutable(), b.getValue(StairBlocks.Turned.FACING).getOpposite(), false);
            }
            return null;
        });
        check(now != null, "there are no lift doors by you when you get there");
        check(server.computeOnServer(s -> LongStair.level(s).getBlockState(now.front()).getValue(StairBlocks.LiftDoor.OPEN)), "the doors don't open");
        float after = ctx.computeOnClient(mc -> mc.player.getYRot());
        check(Math.abs(net.minecraft.util.Mth.wrapDegrees(after - yaw - 90 * (now.in().get2DDataValue() - dir))) < 1, "you're turned round in the lift: " + yaw + " to " + after);
        return now;
    }

    static int state(TestServerContext server, StairLifts.Cab c) { return server.computeOnServer(s -> StairLifts.state(c.front())); }

    static void look(ClientGameTestContext ctx, TestServerContext server, Vec3 from, Vec3 at) {
        Vec3 d = at.subtract(from.add(0, 1.62, 0));
        LongStairClientTest.at(ctx, server, from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
        ctx.waitTicks(3);
    }

    /** Ticks since the wind began here, or -1 in still air. */
    static int gust(TestServerContext server) {
        Num n = LongStairClientTest.number(server);
        return server.computeOnServer(q -> net.lal.backrooms.longstair.Climate.gust(n, q.getPlayerList().getPlayers().getFirst().level().getGameTime()));
    }

    /** How far they go, by chance. */
    static void odds() {
        RandomSource r = RandomSource.create(1);
        int near = 0, far = 0, most = 0, n = 100_000;
        for (int i = 0; i < n; i++) {
            double d = StairLifts.length(r);
            check(d >= 999 && d < 9.2e18, "a ride of " + d);
            if (d < 1.01e7) near++; else if (d < 1.01e13) far++; else most++;
        }
        System.out.printf(Locale.ROOT, "[lift] rides: near %.1f%%, far %.1f%%, enormous %.1f%%%n", 100. * near / n, 100. * far / n, 100. * most / n);
        check(Math.abs(near / (double) n - .8) < .02 && Math.abs(far / (double) n - .17) < .02, "the odds");
    }

    /** How many stand in the Starting Room, and how many are dead. */
    static void standing() {
        int all = 0, dead = 0, none = 0;
        for (int i = -40; i < 40; i++) for (int j = -40; j < 40; j++) {
            StairLifts.Cab c = StairLifts.roomCab(i, j);
            if (c == null) { none++; continue; }
            all++;
            if (c.dead()) dead++;
        }
        System.out.println("[lift] of 6400 squares, " + none + " have none; " + dead + " of " + all + " are dead");
        check(none < 640 && Math.abs(dead / (double) all - .2) < .03, "lifts: " + none + " missing, " + dead + " of " + all + " dead");
    }
}
