package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.Doors;
import net.lal.backrooms.longstair.Ends;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.Perils;
import net.lal.backrooms.longstair.RemainBlocks;
import net.lal.backrooms.longstair.StairConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The far ends of the stairs: the last step and the door by it (out of the backrooms, or to Level 0), the point of no return, the broken part past the end of the numbers, and the place made from your own world. */
public class LongEndClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        TheEndClientTest.quiet();
        StairConfig.get().stepMoves = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode survival @p", "effect give @p resistance 99999 4 true", "effect give @p regeneration 99999 4 true"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            // ---- a place made from your own world
            server.runOnServer(s -> LongStair.enter(player(s)));
            LongStairClientTest.arrive(ctx, server);
            server.runOnServer(s -> Doors.enter(LongStair.level(s), player(s), Doors.OWN, new Num(0, 5000)));
            for (int t = 0; t < 400 && Doors.through == 0; t++) ctx.waitTick();
            ctx.waitTicks(60);
            check(server.computeOnServer(s -> Doors.beyond(player(s)) && player(s).getY() > Doors.Y - .1), "nothing to stand on in your own place");
            LongStairClientTest.at(ctx, server, server.computeOnServer(s -> player(s).getX()), Doors.Y, server.computeOnServer(s -> player(s).getZ()), -90, 0);
            ctx.takeScreenshot(TestScreenshotOptions.of("end_own").withSize(1280, 800));
            Doors.Visit v = server.computeOnServer(s -> Doors.visit(player(s)));
            LongStairClientTest.at(ctx, server, v.mid.getX() + 26, Doors.Y + 14, v.mid.getZ() + 34, 180, 25);
            ctx.takeScreenshot(TestScreenshotOptions.of("end_own_whole").withSize(1280, 800));
            server.runOnServer(s -> player(s).teleportTo(v.mid.getX() + .5, Doors.Y, v.mid.getZ() + .5));
            ctx.waitTicks(3);
            walk(ctx, server, -90, 400, () -> server.computeOnServer(s -> player(s).getX() > v.exit.getX() - 1.6));
            check(server.computeOnServer(s -> player(s).getX() > v.exit.getX() - 1.6), "the way through your own place is blocked at " + server.computeOnServer(s -> player(s).getX() - v.mid.getX()));
            ctx.takeScreenshot(TestScreenshotOptions.of("end_own_door").withSize(1280, 800));
            use(server, v.exit);
            for (int t = 0; t < 400 && !server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0); t++) ctx.waitTick();
            check(server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0 && player(s).getInventory().contains(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK)) || player(s).level().dimension() == BackroomsDims.LEVEL0), "not in Level 0 out of your own place");
            // ---- the point of no return
            server.runOnServer(s -> LongStair.enter(player(s)));
            LongStairClientTest.arrive(ctx, server);
            go(ctx, server, new Num(0, 500_000_000_000_000L));
            check(!server.computeOnServer(s -> Ends.lost(player(s))), "lost at 500 trillion");
            go(ctx, server, new Num(0, -2_000_000_000_000_000L));
            check(server.computeOnServer(s -> Ends.lost(player(s))), "not lost at -2 quadrillion");
            server.runOnServer(s -> Columns.go(player(s), new Num(0, -1500), null));
            for (int t = 0; t < 900 && Ends.turned == 0; t++) ctx.waitTick();
            ctx.waitTicks(60);
            Num n = LongStairClientTest.number(server);
            check(Ends.turned == 1 && n.n() < -70_000 && n.n() > -75_000, "walked back to the room that's gone: " + n);
            check(ctx.computeOnClient(mc -> net.lal.backrooms.longstair.client.StairAmbience.on()).contains("breeze"), "no breeze on the stairs");
            // ---- past the end of the numbers
            Num garbage = new Num(-1, Long.MAX_VALUE - 4000);
            go(ctx, server, garbage);
            for (int i = 0; i < 3; i++) { ctx.takeScreenshot(TestScreenshotOptions.of("end_broken_" + i).withSize(1280, 800)); ctx.waitTicks(33); }
            Num edge = new Num(0, Long.MIN_VALUE + 40);
            go(ctx, server, edge);
            double y = server.computeOnServer(s -> player(s).getY());
            Num below = server.computeOnServer(s -> Columns.of(player(s)).number(y - 30));
            check(below.lap() == -1 && below.n() > 0 && edge.minus(below) == 60, "it doesn't go over the end: " + below);
            // ---- the top
            go(ctx, server, Num.TOP.plus(-7));
            Vec3 door = server.computeOnServer(s -> { BlockPos d = last(s); return d == null ? null : Vec3.atBottomCenterOf(d); });
            check(door != null, "no door at the top");
            LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), door.add(0, 1, 0));
            ctx.waitTicks(20);
            ctx.takeScreenshot(TestScreenshotOptions.of("end_top").withSize(1280, 800));
            int above = server.computeOnServer(s -> {                                    // the stairs stop there
                var c = Columns.of(player(s));
                ServerLevel L = LongStair.level(s);
                int k = (int) Num.TOP.minus(c.base), found = 0;
                for (int j = 4; j < 60; j++) { Vec3 m = LongStair.middle(k + j); if (!L.noCollision(AABB.ofSize(new Vec3(c.x() + m.x, m.y - .2, c.z() + m.z), .1, .1, .1)) && L.getBlockState(BlockPos.containing(c.x() + m.x, m.y - .2, c.z() + m.z)).is(net.lal.backrooms.longstair.StairBlocks.STEP)) found++; }
                return found;
            });
            check(above == 0, above + " steps past the last one");
            for (int t = 0; t < 30 && LongStairClientTest.number(server).compareTo(Num.TOP) < 0; t++) {
                Vec3 p = server.computeOnServer(s -> { var c = Columns.of(player(s)); Vec3 m = LongStair.middle(LongStair.under(player(s).getY()) + 1); return new Vec3(c.x() + m.x, m.y, c.z() + m.z); });
                server.runOnServer(s -> player(s).teleportTo(p.x, p.y, p.z));
                ctx.waitTicks(3);
            }
            check(LongStairClientTest.number(server).equals(Num.TOP), "the last step is " + LongStairClientTest.number(server));
            LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), door.add(0, 1, 0));
            check(ctx.computeOnClient(mc -> net.lal.backrooms.longstair.client.StairAmbience.on()).contains("howl"), "no wind at the top");
            ctx.takeScreenshot(TestScreenshotOptions.of("end_top_last").withSize(1280, 800));
            Vec3 from = server.computeOnServer(s -> player(s).position());
            walk(ctx, server, (float) Math.toDegrees(Math.atan2(from.x - door.x, door.z - from.z)), 200, () -> server.computeOnServer(s -> player(s).position().distanceTo(door) < 2));
            check(server.computeOnServer(s -> player(s).position().distanceTo(door) < 2.2), "the door at the top can't be walked to: " + server.computeOnServer(s -> player(s).position().subtract(door)));
            ctx.takeScreenshot(TestScreenshotOptions.of("end_top_door").withSize(1280, 800));
            Ends.next = 0;
            use(server, BlockPos.containing(door));
            for (int t = 0; t < 600 && !server.computeOnServer(s -> player(s).level() == s.overworld()); t++) ctx.waitTick();
            check(server.computeOnServer(s -> player(s).level() == s.overworld()) && Ends.out == 1, "the top doesn't lead out");
            ctx.waitTicks(40);
            check(!server.computeOnServer(s -> Columns.Data.get(LongStair.level(s)) == null), "");
            server.runOnServer(s -> LongStair.enter(player(s)));
            LongStairClientTest.arrive(ctx, server);
            check(!server.computeOnServer(s -> Ends.lost(player(s))), "still lost after leaving the level");
            go(ctx, server, Num.TOP);
            Ends.next = 1;
            use(server, server.computeOnServer(s -> last(s)));
            for (int t = 0; t < 600 && !server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0); t++) ctx.waitTick();
            check(server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0), "the top doesn't lead to Level 0 when it should");
        } finally { StairConfig.set(new StairConfig()); Ends.next = -1; Perils.ownNext = false; }
    }

    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static BlockPos last(MinecraftServer s) {
        ServerLevel L = LongStair.level(s);
        BlockPos at = player(s).blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-22, -6, -22), at.offset(22, 12, 22))) if (L.getBlockState(p).is(RemainBlocks.LAST_DOOR) && !L.getBlockState(p).getValue(RemainBlocks.Door.HIGH)) return p.immutable();
        return null;
    }

    private static void walk(ClientGameTestContext ctx, TestServerContext server, float yaw, int most, java.util.function.BooleanSupplier there) {
        server.runOnServer(s -> { ServerPlayer p = player(s); p.teleportTo((ServerLevel) p.level(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), yaw, 0, false); });
        ctx.waitTicks(3);
        ctx.getInput().holdKey(o -> o.keyUp);
        for (int t = 0; t < most && !there.getAsBoolean(); t++) ctx.waitTick();
        ctx.getInput().releaseKey(o -> o.keyUp);
        ctx.waitTicks(3);
    }

    private static void use(TestServerContext server, BlockPos p) {
        server.runOnServer(s -> LongStair.level(s).getBlockState(p).useWithoutItem(LongStair.level(s), player(s), new BlockHitResult(Vec3.atCenterOf(p), net.minecraft.core.Direction.UP, p, false)));
    }

    private static void go(ClientGameTestContext ctx, TestServerContext server, Num n) {
        server.runOnServer(s -> Columns.go(player(s), n, null));
        for (int t = 0; t < 600 && !n.equals(LongStairClientTest.number(server)); t++) ctx.waitTick();
        check(n.equals(LongStairClientTest.number(server)), "not at " + n + " but " + LongStairClientTest.number(server));
        ctx.waitTicks(60);
    }
}
