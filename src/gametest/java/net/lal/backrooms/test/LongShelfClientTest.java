package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.longstair.LongStair;
import net.lal.backrooms.shop.EndProps;
import net.lal.backrooms.shop.EndShop;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The way into Level 9223372036854775807: one empty shelf in The End Is Near that isn't quite there. Every shop has exactly one, it can be walked into from the front, and nothing else lets you through. */
public class LongShelfClientTest implements FabricClientGameTest {
    static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }

    record Shelf(BlockPos at, Direction facing) {}

    @Override
    public void runTest(ClientGameTestContext ctx) {
        TheEndClientTest.quiet();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"time set 6000", "difficulty peaceful", "gamemode creative @p"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            EndShop.force = true;
            Shelf shelf = null;
            int built = 0;
            for (int i = 0; i < 80 && built < 2; i++) {
                int tx = 40 + 3 * i;
                if (server.computeOnServer(q -> EndShop.of(q.overworld().getSeed(), tx, 40)) == null) continue;
                BlockPos gen = new BlockPos(tx * BackroomsGenerator.TILE + 100, 1, 40 * BackroomsGenerator.TILE + 100);
                server.runOnServer(q -> { var p = q.getPlayerList().getPlayers().getFirst(); p.teleportTo(gen.getX(), 60, gen.getZ()); });
                ctx.waitTicks(40);
                List<Shelf> found = server.computeOnServer(q -> {
                    ServerLevel L = q.overworld();
                    var made = BackroomsGenerator.generate(L, gen, RandomSource.create(5), false);
                    List<Shelf> out = new ArrayList<>();
                    for (int u = 0; u < EndShop.W; u++) for (int v = 0; v < EndShop.D; v++) {
                        BlockPos p = made.shop.at(made.origin.getY(), u, 1, v);
                        var b = L.getBlockState(p);
                        if ("shelf_wrong".equals(EndProps.name(b))) out.add(new Shelf(p, b.getValue(StudioProps.Prop.FACING)));
                    }
                    return out;
                });
                check(found.size() == 1, "a shop with " + found.size() + " wrong shelves");
                shelf = found.getFirst();
                built++;
            }
            check(built == 2, "no shops to look at");
            Shelf s = shelf;
            Vec3 mid = Vec3.atBottomCenterOf(s.at);
            look(ctx, server, mid.add(s.facing.getStepX() * 3.2 + s.facing.getStepZ() * 1.4, 0, s.facing.getStepZ() * 3.2 + s.facing.getStepX() * 1.4), mid.add(0, 1, 0));
            ctx.waitTicks(40);
            ctx.takeScreenshot(TestScreenshotOptions.of("shelf_wrong").withSize(1280, 800));
            // into the ones beside it: they're only shelves
            server.runCommand("gamemode survival @p");
            for (int side : new int[]{-1, 1}) {
                Vec3 off = new Vec3(s.facing.getStepZ() * side, 0, s.facing.getStepX() * side);
                look(ctx, server, mid.add(off).add(s.facing.getStepX() * 1.6, 0, s.facing.getStepZ() * 1.6), mid.add(off).add(0, 1.62, 0));
                walk(ctx, 30);
                check(!server.computeOnServer(q -> LongStair.in(q.getPlayerList().getPlayers().getFirst().level())), "the shelf beside it lets you through");
            }
            look(ctx, server, mid.add(s.facing.getStepX() * 1.8, 0, s.facing.getStepZ() * 1.8), mid.add(0, 1.62, 0));
            walk(ctx, 30);
            for (int t = 0; t < 600 && !server.computeOnServer(q -> LongStair.in(q.getPlayerList().getPlayers().getFirst().level())); t++) ctx.waitTick();
            check(server.computeOnServer(q -> LongStair.in(q.getPlayerList().getPlayers().getFirst().level())), "walking into the shelf doesn't take you anywhere");
            LongStairClientTest.arrive(ctx, server);
            double r = server.computeOnServer(q -> { var p = q.getPlayerList().getPlayers().getFirst(); return Math.hypot(p.getX(), p.getZ()); });
            System.out.println("[shelf] through, " + r + " from the stairs");
            check(r > 20 && r < 45, "not near the stairs: " + r);
            ctx.waitTicks(60);
            ctx.takeScreenshot(TestScreenshotOptions.of("shelf_through").withSize(1280, 800));
        } finally { EndShop.force = false; }
    }

    private static void walk(ClientGameTestContext ctx, int ticks) {
        ctx.getInput().holdKey(o -> o.keyUp);
        ctx.waitTicks(ticks);
        ctx.getInput().releaseKey(o -> o.keyUp);
        ctx.waitTicks(5);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, Vec3 from, Vec3 at) { LongLiftClientTest.look(ctx, server, from, at); }
}
