package net.lal.backrooms.test;

import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.Deco;
import net.lal.backrooms.longstair.Doors;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.longstair.Num;
import net.lal.backrooms.longstair.RemainBlocks;
import net.lal.backrooms.longstair.StairConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What's been left on the stairs, and the doors: how rare they are, a pack that stays empty, a door that pulls you in and one you get loose from, and a way back out of each of the places behind them. */
public class LongDoorClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        for (long from : new long[]{2000, 4_000_000_000_000_000_000L}) {
            int land = 0, door = 0, camp = 0, step = 0, n = 200_000;
            for (int i = 0; i < n; i++) {
                Num at = new Num(0, from - from % 18 + 18L * i);
                if (Deco.landing(5, at)) land++;
                if (Deco.door(5, at)) door++;
                if (Deco.camp(5, at)) camp++;
                if (Deco.step(5, at) >= 0) step++;
            }
            System.out.println("[doors] from " + from + ": a landing every " + n * 18L / land + " steps, a door every " + n * 18L / Math.max(1, door) + ", a camp every " + n * 18L / Math.max(1, camp) + ", something on a step every " + n * 18L / Math.max(1, step));
            check(door > 0 && camp > 0 && step > 0, "none of something from " + from);
        }
        for (int i = 0; i < 7; i++) { Num at = new Num(0, 18L * i - 18); check(!Deco.door(5, at) && !Deco.camp(5, at) && Deco.step(5, at) < 0, "something in the Starting Room at " + at); }
        TheEndClientTest.quiet();
        StairConfig.get().stepMoves = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"difficulty peaceful", "gamemode survival @p"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runOnServer(s -> LongStair.enter(player(s)));
            LongStairClientTest.arrive(ctx, server);
            long seed = server.computeOnServer(s -> LongStair.level(s).getSeed());
            // ---- what's been left
            Num camp = quarter(3000, n -> Deco.camp(seed, n));
            go(ctx, server, camp.plus(-4));
            look(ctx, server, camp, 20.5, .4);
            ctx.takeScreenshot(TestScreenshotOptions.of("door_camp").withSize(1280, 800));
            server.runOnServer(s -> { BlockPos b = near(s, RemainBlocks.PACK); ServerPlayer p = player(s); if (b != null) { var m = Columns.of(p); Vec3 in = new Vec3(m.x() - b.getX(), 0, m.z() - b.getZ()).normalize(); p.teleportTo(b.getX() + .5 + in.x * 3, b.getY(), b.getZ() + .5 + in.z * 3); } });
            ctx.waitTicks(3);
            LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), server.computeOnServer(s -> Vec3.atBottomCenterOf(near(s, RemainBlocks.PACK))));
            ctx.takeScreenshot(TestScreenshotOptions.of("door_camp_close").withSize(1280, 800));
            BlockPos pack = server.computeOnServer(s -> near(s, RemainBlocks.PACK));
            check(pack != null, "no pack in the camp at " + camp);
            use(server, pack);
            ctx.waitTicks(2);
            check(server.computeOnServer(s -> !player(s).getInventory().isEmpty() && LongStair.level(s).getBlockState(pack).getValue(RemainBlocks.Pack.OPEN)), "nothing in the pack");
            server.runOnServer(s -> player(s).getInventory().clearContent());
            use(server, pack);
            ctx.waitTicks(2);
            check(server.computeOnServer(s -> player(s).getInventory().isEmpty()), "the pack can be emptied twice");
            go(ctx, server, camp.plus(5_000_000));
            go(ctx, server, camp.plus(-4));
            BlockPos again = server.computeOnServer(s -> near(s, RemainBlocks.PACK));
            check(again != null && server.computeOnServer(s -> LongStair.level(s).getBlockState(again).getValue(RemainBlocks.Pack.OPEN)), "the pack is full again when you come back");
            for (Block b : new Block[]{RemainBlocks.BONES_LIE, RemainBlocks.ASH, RemainBlocks.DRONE}) {
                for (Num n = new Num(0, 3600); ; n = quarter(n.n() + 18, m -> Deco.step(seed, m) >= 0)) {
                    if (Deco.step(seed, n) < 0) continue;
                    Num at = n.plus(Deco.step(seed, n));
                    go(ctx, server, at.plus(-2));
                    BlockPos p = server.computeOnServer(s -> near(s, b));
                    if (p == null) continue;
                    LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), Vec3.atBottomCenterOf(p));
                    ctx.takeScreenshot(TestScreenshotOptions.of("door_left_" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath()).withSize(1280, 800));
                    break;
                }
            }
            // ---- a door: got loose from
            Num at = quarter(3000, n -> Deco.door(seed, n));
            go(ctx, server, at.plus(-6));
            look(ctx, server, at, 20.5, 1);
            ctx.takeScreenshot(TestScreenshotOptions.of("door_there").withSize(1280, 800));
            BlockPos door = server.computeOnServer(s -> low(s));
            check(door != null, "no door at " + at);
            check(server.computeOnServer(s -> LongStair.level(s).getEntitiesOfClass(Display.BlockDisplay.class, player(s).getBoundingBox().inflate(40)).size()) == 1, "its frame doesn't breathe");
            front(server, door);
            ctx.waitTicks(10);
            ctx.takeScreenshot(TestScreenshotOptions.of("door_close").withSize(1280, 800));
            ctx.waitTicks(Doors.WAIT + 2);
            check(server.computeOnServer(s -> LongStair.level(s).getBlockState(door).getValue(RemainBlocks.Door.OPEN)), "it doesn't open by itself");
            ctx.takeScreenshot(TestScreenshotOptions.of("door_pulls").withSize(1280, 800));
            for (int i = 0; i < 5; i++) {
                ctx.getInput().holdKey(o -> o.keyShift);
                ctx.waitTicks(3);
                ctx.getInput().releaseKey(o -> o.keyShift);
                ctx.waitTicks(3);
            }
            check(Doors.loose == 1 && Doors.through == 0, "can't get loose: " + Doors.loose + ", through " + Doors.through);
            // ---- and not: into each place, and back
            Num from = at;
            for (int kind = 0; kind < 4; kind++) {
                int k = kind;
                if (kind > 0) {
                    from = quarter(from.n() + 18, n -> Deco.door(seed, n));
                    go(ctx, server, from.plus(-6));
                }
                BlockPos d = server.computeOnServer(s -> low(s));
                check(d != null, "no door at " + from);
                server.runOnServer(s -> { Doors.next = k; player(s).setHealth(20); });
                int was = Doors.through;
                front(server, d);
                if (kind == 0) for (int t = 0; t < 500 && Doors.through == was; t++) ctx.waitTick();
                else use(server, d);
                for (int t = 0; t < 300 && Doors.through == was; t++) ctx.waitTick();
                check(Doors.through == was + 1 && (kind > 0 || Doors.seized == 1), "not through door " + kind);
                Num left = server.computeOnServer(s -> Columns.Data.get(LongStair.level(s)) == null ? null : Columns.number(player(s)));
                check(left == null, "still on the stairs behind door " + kind);
                ctx.waitTicks(50);
                check(server.computeOnServer(s -> Doors.beyond(player(s)) && player(s).getY() > Doors.Y - .1), "nothing to stand on behind door " + kind);
                Doors.Visit v = server.computeOnServer(s -> Doors.visit(player(s)));
                if (kind == Doors.WHITE || kind == Doors.BLACK) {
                    check(v.exit == null, "a way back at once");
                    ctx.takeScreenshot(TestScreenshotOptions.of("door_place_" + kind + "_empty").withSize(1280, 800));
                    ctx.getInput().holdKey(o -> o.keyUp);
                    for (int t = 0; t < 1500 && v.exit == null; t++) ctx.waitTick();
                    ctx.getInput().releaseKey(o -> o.keyUp);
                    check(v.exit != null, "no way back however far you walk");
                    ctx.waitTicks(20);
                }
                LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), Vec3.atBottomCenterOf(v.exit).add(0, 1, 0));
                ctx.takeScreenshot(TestScreenshotOptions.of("door_place_" + kind).withSize(1280, 800));
                if (kind == 0) {
                    float hp = 20;                                                        // (it's a peaceful world: you get it back almost at once)
                    for (int t = 0; t < 200 && hp >= 20; t++) { ctx.waitTick(); hp = server.computeOnServer(s -> player(s).getHealth()); }
                    check(hp < 20 && hp > 10, "the glitched place does " + (20 - hp) + " in 200 ticks");
                    server.runOnServer(s -> player(s).teleportTo(v.mid.getX() + 40.5, Doors.Y, v.mid.getZ() + 40.5));
                    for (int t = 0; t < 200 && server.computeOnServer(s -> player(s).distanceToSqr(Vec3.atBottomCenterOf(v.mid))) > 9; t++) ctx.waitTick();
                    check(server.computeOnServer(s -> player(s).isAlive() && player(s).distanceToSqr(Vec3.atBottomCenterOf(v.mid)) < 9), "falling out of the glitched place doesn't bring you back into it");
                }
                if (kind == 3) {
                    check(server.computeOnServer(s -> LongStair.level(s).getBlockState(v.exit).is(RemainBlocks.LOOSE)), "no loose wall");
                    LongLiftClientTest.look(ctx, server, Vec3.atBottomCenterOf(v.mid).add(-5, 0, -3), Vec3.atBottomCenterOf(v.mid).add(3, 0, 2));
                    ctx.takeScreenshot(TestScreenshotOptions.of("door_chamber").withSize(1280, 800));
                }
                int back = Doors.returned;
                use(server, v.exit);
                for (int t = 0; t < 400 && Doors.returned == back; t++) ctx.waitTick();
                ctx.waitTicks(5);
                Num on = server.computeOnServer(s -> Columns.number(player(s)));
                check(Doors.returned == back + 1 && on != null && Math.abs(on.minus(from)) < 20, "back on " + on + ", the door was at " + from);
                check(server.computeOnServer(s -> low(s)) == null, "the door's still there afterwards");
                server.runOnServer(s -> player(s).setHealth(20));
            }
        } finally { StairConfig.set(new StairConfig()); Doors.next = -1; }
    }

    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    static Num quarter(long from, Predicate<Num> is) {
        for (long n = Math.floorDiv(from, 18L) * 18; ; n += 18) if (is.test(new Num(0, n))) return new Num(0, n);
    }

    private static BlockPos closest(BlockPos at, int r, int h, Predicate<BlockPos> is) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-r, -h, -r), at.offset(r, h, r))) if (is.test(p) && (best == null || p.distSqr(at) < best.distSqr(at))) best = p.immutable();
        return best;
    }

    private static BlockPos near(MinecraftServer s, Block b) {
        ServerLevel L = LongStair.level(s);
        BlockPos at = player(s).blockPosition();
        return closest(at, 12, 6, p -> L.getBlockState(p).is(b));
    }

    private static BlockPos low(MinecraftServer s) {
        ServerLevel L = LongStair.level(s);
        return closest(player(s).blockPosition(), 14, 7, p -> L.getBlockState(p).is(RemainBlocks.DOOR) && !L.getBlockState(p).getValue(RemainBlocks.Door.HIGH));
    }

    private static void use(TestServerContext server, BlockPos p) {
        server.runOnServer(s -> LongStair.level(s).getBlockState(p).useWithoutItem(LongStair.level(s), player(s), new BlockHitResult(Vec3.atCenterOf(p), net.minecraft.core.Direction.UP, p, false)));
    }

    /** Stands you on the landing, in front of it. */
    private static void front(TestServerContext server, BlockPos d) {
        server.runOnServer(s -> {
            ServerLevel L = LongStair.level(s);
            var f = L.getBlockState(d).getValue(net.lal.backrooms.longstair.StairBlocks.Turned.FACING);
            player(s).teleportTo(L, d.getX() + .5 + f.getStepX() * 1.7, d.getY(), d.getZ() + .5 + f.getStepZ() * 1.7, java.util.Set.of(), f.getOpposite().toYRot(), 5, false);
        });
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, Num quarter, double out, double up) {
        Vec3 to = server.computeOnServer(s -> {
            var c = Columns.of(player(s));
            int k = (int) quarter.minus(c.base);
            double a = Math.toRadians((k + .5) * 5);
            return new Vec3(c.x() + Math.cos(a) * out, k / 2. + up, c.z() + Math.sin(a) * out);
        });
        LongLiftClientTest.look(ctx, server, server.computeOnServer(s -> player(s).position()), to);
    }

    private static void go(ClientGameTestContext ctx, TestServerContext server, Num n) {
        server.runOnServer(s -> Columns.go(player(s), n, null));
        for (int t = 0; t < 600 && !n.equals(LongStairClientTest.number(server)); t++) ctx.waitTick();
        check(n.equals(LongStairClientTest.number(server)), "not at " + n);
        ctx.waitTicks(60);
    }
}
