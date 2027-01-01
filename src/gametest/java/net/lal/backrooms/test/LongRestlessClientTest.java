package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.Deco;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.Restless;
import net.lal.backrooms.longstair.StairConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The steps that move: a step lifts off, is seen off its place, and comes back exactly as it was; it drops back if somebody comes near; and the crumbled ones, which leave a gap that can be jumped. */
public class LongRestlessClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        int gone = 0;
        for (int i = 0; i < 2_000_000; i++) if (Deco.crumbled(5, new Num(0, 50_000 + i))) gone++;
        System.out.println("[restless] crumbled: 1 in " + 2_000_000 / Math.max(1, gone));
        check(gone > 550 && gone < 1100, "crumbled steps: " + gone + " in 2 million");
        for (int i = -10_000; i < 10_000; i++) check(!Deco.crumbled(5, new Num(0, i)), "crumbled near the Starting Room: " + i);
        TheEndClientTest.quiet();
        StairConfig.get().stepMoves = 0;
        StairConfig.get().gusts = 0;                                            // (a gust in the middle of the one jump below blows you back off it: that is LongPeril's to test)
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode survival @p", "effect give @p resistance 99999 4 true"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runOnServer(s -> LongStair.enter(player(s)));
            LongStairClientTest.arrive(ctx, server);
            // a step some way up, off its place and back
            go(ctx, server, LongLightClientTest.find(3000, server.computeOnServer(s -> LongStair.level(s).getGameTime()), false));
            int here = server.computeOnServer(s -> LongStair.under(player(s).getY())), k = here + 13;
            Vec3 m = LongStair.middle(k);
            LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), server.computeOnServer(s -> { var c = Columns.of(player(s)); return new Vec3(c.x() + m.x, m.y, c.z() + m.z); }));
            List<BlockState> was = server.computeOnServer(s -> around(s, k));
            ctx.takeScreenshot(TestScreenshotOptions.of("restless_before").withSize(1280, 800));
            check(server.computeOnServer(s -> Restless.start(LongStair.level(s), Columns.of(player(s)), k)), "it won't move");
            ctx.waitTicks(75);
            ctx.takeScreenshot(TestScreenshotOptions.of("restless_off").withSize(1280, 800));
            int empty = server.computeOnServer(s -> stands(s, k));
            check(empty == 0, "its blocks are still there while it's off: " + empty);
            check(server.computeOnServer(s -> stands(s, k - 1) > 0 && stands(s, k + 1) > 0), "its neighbours went too");
            int seen = server.computeOnServer(s -> displays(s));
            check(seen == 1, "nothing to see of it: " + seen);
            ctx.waitTicks(100);
            check(Restless.settled == 1 && server.computeOnServer(s -> displays(s)) == 0, "it doesn't settle");
            check(was.equals(server.computeOnServer(s -> around(s, k))), "it isn't as it was");
            // and somebody walks up to it
            check(server.computeOnServer(s -> Restless.start(LongStair.level(s), Columns.of(player(s)), k)), "it won't move again");
            ctx.waitTicks(40);
            server.runOnServer(s -> { ServerPlayer p = player(s); Vec3 q = LongStair.middle(k - 2); var c = Columns.of(p); p.teleportTo(c.x() + q.x, q.y, c.z() + q.z); });
            ctx.waitTicks(3);
            check(Restless.dropped == 1 && was.equals(server.computeOnServer(s -> around(s, k))), "it doesn't come back when you do");
            // a crumbled one: a gap, and one jump gets over it
            long seed = server.computeOnServer(s -> LongStair.level(s).getSeed());
            Num n = new Num(0, 60_000);
            while (!Deco.crumbled(seed, n)) n = n.plus(1);
            Num hole = n;
            go(ctx, server, hole.plus(-4));
            int h = server.computeOnServer(s -> (int) hole.minus(Columns.of(player(s)).base));
            check(server.computeOnServer(s -> stands(s, h)) == 0, "it hasn't crumbled");
            Vec3 a = LongStair.middle(h);
            LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), server.computeOnServer(s -> { var c = Columns.of(player(s)); return new Vec3(c.x() + a.x, a.y, c.z() + a.z); }));
            ctx.takeScreenshot(TestScreenshotOptions.of("restless_crumbled").withSize(1280, 800));
            float up = LongStair.uphill(h - 1);
            Vec3 b = LongStair.middle(h - 4);
            server.runOnServer(s -> { ServerPlayer p = player(s); var c = Columns.of(p); p.teleportTo((ServerLevel) p.level(), c.x() + b.x, b.y, c.z() + b.z, java.util.Set.of(), up, 0, false); });
            ctx.waitTicks(3);
            ctx.getInput().holdKey(o -> o.keyUp);                              // (a run-up of three steps, then jump off the last)
            ctx.getInput().holdKey(o -> o.keySprint);
            Num last = hole.plus(-1);
            for (int t = 0; t < 40 && LongStairClientTest.number(server).compareTo(last) < 0; t++) ctx.waitTick();
            ctx.getInput().holdKey(o -> o.keyJump);
            ctx.waitTicks(9);
            ctx.getInput().releaseKey(o -> o.keyJump);
            ctx.getInput().releaseKey(o -> o.keyUp);
            ctx.getInput().releaseKey(o -> o.keySprint);
            ctx.waitTicks(20);
            Num on = LongStairClientTest.number(server);
            System.out.println("[restless] jumped the gap at " + hole.text() + ", now on " + on.text());
            check(on.compareTo(hole) > 0 && on.minus(hole) < 5, "the gap can't be jumped: on " + on);
            // left to themselves
            StairConfig.get().stepMoves = 2;
            int moved = Restless.moved;
            ctx.waitTicks(400);
            System.out.println("[restless] in 20 seconds, " + (Restless.moved - moved) + " moved");
            check(Restless.moved > moved, "none moves by itself");
        } finally { StairConfig.set(new StairConfig()); }
    }

    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static List<BlockState> around(MinecraftServer s, int k) {
        ServerLevel L = LongStair.level(s);
        var c = Columns.of(player(s));
        Vec3 m = LongStair.middle(k);
        List<BlockState> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(c.x() + m.x - 3, m.y - 2, c.z() + m.z - 3), BlockPos.containing(c.x() + m.x + 3, m.y + 1, c.z() + m.z + 3))) out.add(L.getBlockState(p));
        return out;
    }

    /** How many of nine points on a step have something to stand on at just its height. */
    private static int stands(MinecraftServer s, int k) {
        ServerLevel L = LongStair.level(s);
        var c = Columns.of(player(s));
        double a = Math.toRadians((k + .5) * 5);
        int n = 0;
        for (int i = -1; i <= 1; i++) {
            double r = LongStair.MID + i;
            Vec3 p = new Vec3(c.x() + r * Math.cos(a), k / 2. - .2, c.z() + r * Math.sin(a));
            if (!L.noCollision(AABB.ofSize(p, .1, .1, .1))) n++;
        }
        return n;
    }

    private static int displays(MinecraftServer s) { return LongStair.level(s).getEntitiesOfClass(Display.BlockDisplay.class, player(s).getBoundingBox().inflate(60), d -> d.entityTags().contains("backrooms_step")).size(); }

    private static void go(ClientGameTestContext ctx, TestServerContext server, Num n) {
        server.runOnServer(s -> Columns.go(player(s), n, null));
        for (int t = 0; t < 600 && !n.equals(LongStairClientTest.number(server)); t++) ctx.waitTick();
        check(n.equals(LongStairClientTest.number(server)), "not at " + n);
        ctx.waitTicks(60);
    }
}
