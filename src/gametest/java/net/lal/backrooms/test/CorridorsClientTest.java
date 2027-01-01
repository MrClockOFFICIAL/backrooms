package net.lal.backrooms.test;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.level1.halls.HallBlocks;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.Passages;
import net.lal.backrooms.level1.halls.Region;
import net.lal.backrooms.level1.halls.Ways;
import net.lal.backrooms.level1.halls.YarnBall;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** The Corridors, built: in through the push doors on foot, what they look like, nothing of the Halls' goings-on in there, a thread of yarn, and out again. */
public class CorridorsClientTest implements FabricClientGameTest {
    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static void walk(ClientGameTestContext c, TestSingleplayerContext w, int ticks) {
        c.getInput().holdKey(o -> o.keyUp);
        c.waitTicks(ticks);
        c.getInput().releaseKey(o -> o.keyUp);
        c.waitTicks(5);
    }

    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noSmilers = Level1.noWorkers = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.renderDistance().set(8); mc.options.fov().set(80); });
            w.getServer().runOnServer(s -> Level1.enter(player(s)));
            Ways.Way way = w.getServer().computeOnServer(s -> {
                ServerLevel L = Level1.level(s);
                Level1.buildAround(L, 0, 0, 1);
                Region g = Level1.builder(L).halls.region(0, 0);
                Ways.Way a = g.ways.stream().filter(q -> q.x() < 96 && q.z() < 96).findFirst().orElseThrow();
                Level1.buildAround(L, a.x(), a.z(), 1);
                ServerPlayer p = player(s);
                p.setGameMode(GameType.SURVIVAL);
                BlockPos f = a.front();
                p.teleportTo(L, f.getX() + 1, f.getY(), f.getZ() + .5 - (a.south() ? 2 : -2), java.util.Set.of(), a.south() ? 0 : 180, 6, false);
                return a;
            });
            System.out.println("[corridors] " + way);
            c.waitTicks(160);
            c.takeScreenshot(TestScreenshotOptions.of("corridors_doors").withSize(1280, 800));
            check(w.getServer().computeOnServer(s -> Level1.Data.get(Level1.level(s)).hasPassage(Math.floorDiv(way.x(), Halls.CELL), Math.floorDiv(way.z(), Halls.CELL))), "the corridors weren't built beforehand");
            int before = Ways.moves;
            walk(c, w, 26);
            c.takeScreenshot(TestScreenshotOptions.of("corridors_between").withSize(1280, 800));
            walk(c, w, 50);
            c.waitTicks(20);
            double y = w.getServer().computeOnServer(s -> player(s).getY());
            check(Ways.moves == before + 1 && Math.abs(y - Passages.y(way.storey())) < .1, "walked in, and is at " + y + " after " + (Ways.moves - before) + " moves");
            c.takeScreenshot(TestScreenshotOptions.of("corridors_in").withSize(1280, 800));

            // nothing of the Halls' in here
            w.getServer().runOnServer(s -> {
                ServerLevel L = Level1.level(s);
                Level1.startBlackout(L, 100);
                check(Level1.inCorridors(player(s)), "not in the Corridors");
                for (int q = 0; q < 200; q++) Level1.smilers(L);
                for (var e : L.getAllEntities()) check(!(e instanceof net.lal.backrooms.level1.SmilerEntity), "a Smiler, from in the Corridors");
                int lit = 0;
                for (BlockPos p : BlockPos.betweenClosed(player(s).blockPosition().offset(-24, 0, -24), player(s).blockPosition().offset(24, 3, 24))) if (L.getBlockState(p).is(HallBlocks.BATTEN) && L.getBlockState(p).getValue(HallBlocks.LIT)) lit++;
                check(lit > 4, "a blackout in the Corridors: " + lit + " lights");
                Level1.endBlackout(L);
            });

            // yarn
            w.getServer().runOnServer(s -> { ItemStack y1 = new ItemStack(Level1Items.YARN_BALL); player(s).setItemInHand(InteractionHand.MAIN_HAND, y1); y1.use(player(s).level(), player(s), InteractionHand.MAIN_HAND); check(YarnBall.out(y1), "the yarn isn't out"); });
            c.waitTicks(5);
            w.getServer().runOnServer(s -> player(s).teleportTo(player(s).level(), player(s).getX(), player(s).getY(), player(s).getZ(), java.util.Set.of(), way.south() ? 180 : 0, 10, false));
            walk(c, w, 12);
            int[] yarn = w.getServer().computeOnServer(s -> { int n = 0; for (BlockPos p : BlockPos.betweenClosed(player(s).blockPosition().offset(-8, 0, -8), player(s).blockPosition().offset(8, 1, 8))) if (player(s).level().getBlockState(p).is(HallBlocks.THREAD)) n++; return new int[]{n, player(s).getMainHandItem().getDamageValue()}; });
            check(yarn[0] >= 1 && yarn[0] <= yarn[1], yarn[0] + " blocks of yarn on the floor, " + yarn[1] + " gone from the ball");

            // and back out
            walk(c, w, 90);
            y = w.getServer().computeOnServer(s -> player(s).getY());
            check(Ways.moves == before + 2 && Math.abs(y - way.hall()) < .1, "walked out, and is at " + y + " after " + (Ways.moves - before) + " moves");
            c.waitTicks(40);
            c.takeScreenshot(TestScreenshotOptions.of("corridors_out").withSize(1280, 800));
            w.getServer().runOnServer(s -> { ServerLevel L = Level1.level(s); for (int end : new int[]{0, Ways.DEEP}) check(!L.getBlockState(new BlockPos(way.x(), way.hall(), way.z(end))).getValue(HallBlocks.OPEN), "a door's still open"); });

            for (String n : List.of("11a", "11b", "office", "brick", "rubber", "doors", "waiting", "tap", "paintings", "infirmary")) {
                Region.Shot h = w.getServer().computeOnServer(s -> {
                    Region.Shot q = Level1.builder(Level1.level(s)).halls.passages.picture(n, 0, 0);
                    if (q != null) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Level1.builder(Level1.level(s)).halls.passages.now(Math.floorDiv((int) Math.floor(q.x()), 48) + i, Math.floorDiv((int) Math.floor(q.z()), 48) + j);
                    if (q != null) { player(s).setGameMode(GameType.SPECTATOR); player(s).teleportTo(Level1.level(s), q.x(), q.y(), q.z(), java.util.Set.of(), q.yaw(), q.pitch(), false); }
                    return q;
                });
                check(h != null, "no " + n + " anywhere near");
                System.out.println("[corridors] " + h);
                c.runOnClient(mc -> mc.options.fov().set(h.fov()));
                c.waitTicks(120);
                c.takeScreenshot(TestScreenshotOptions.of("corridors_" + n).withSize(1280, 800));
            }
        }
    }
}
