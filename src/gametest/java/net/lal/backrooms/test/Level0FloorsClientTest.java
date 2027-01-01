package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level0.HomeBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

/** Level 0's floors: each of them laid in a hall with a doorway and a room, what is drawn on them, how long that takes, and some real places. */
public class Level0FloorsClientTest implements FabricClientGameTest {
    private static final int Y = Level0LookClientTest.Y;
    private static final List<Block> FLOORS = List.of(BackroomsMod.LEVEL0_CARPET, BackroomsMod.LEVEL0_CARPET_MUSTARD, BackroomsMod.LEVEL0_CARPET_PALE, BackroomsMod.LEVEL0_CARPET_TAN,
            BackroomsMod.LEVEL0_CARPET_STORE, HomeBlocks.RED_CARPET, BackroomsMod.LEVEL0_FLOOR_WOOD, BackroomsMod.LEVEL0_CONCRETE);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            sp.getConnection().waitForChunksRender();
            server.runCommand("time set 18000");
            server.runCommand("gamemode creative @a");
            server.runOnServer(s -> {
                var L = s.overworld();
                for (int i = 0; i < FLOORS.size(); i++) {
                    int x0 = i * 14;
                    Level0LookClientTest.room(L, x0, 0, 13, 26, 0);
                    for (int x = x0; x < x0 + 13; x++) for (int z = 0; z < 26; z++) L.setBlock(new BlockPos(x, Y - 1, z), FLOORS.get(i).defaultBlockState(), 2);
                    for (int x = x0 + 1; x < x0 + 12; x++) if (x != x0 + 6) Level0LookClientTest.wall(L, x, 13, 0);                 // a doorway
                    for (int z = 14; z < 25; z++) { Level0LookClientTest.wall(L, x0 + 4, z, 0); Level0LookClientTest.wall(L, x0 + 8, z, 0); }   // and a hall beyond it
                }
            });
            ctx.waitTicks(20);
            sp.getConnection().waitForChunksRender();
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            ctx.waitTicks(100);
            for (int i = 0; i < FLOORS.size(); i++) {
                Level0LookClientTest.shot(ctx, sp, i * 14 + 2.2, 1.8, -28, 24, "floor_" + i);
                if (i % 2 == 0) Level0LookClientTest.shot(ctx, sp, i * 14 + 6.5, 11.5, 0, 32, "floor_" + i + "_hall");
            }
            Level0LookClientTest.shot(ctx, sp, 3.5, 5.5, -60, 62, "floor_close");
            ctx.runOnClient(Level0FloorsClientTest::check);
            real(ctx, sp);
            System.out.println("[floor] done");
        } finally {
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    /** What is drawn: nothing but the top changes, the pieces cover the whole of it, and it doesn't take long. */
    private static void check(net.minecraft.client.Minecraft mc) {
        var L = mc.level;
        var out = net.fabricmc.fabric.api.client.renderer.v1.Renderer.get().mutableMesh();
        var r = RandomSource.create(1);
        var at = new ArrayList<BlockPos>();
        for (int i = 0; i < FLOORS.size(); i++) for (int x = 1; x < 12; x++) for (int z = 1; z < 12; z++) at.add(new BlockPos(i * 14 + x, Y - 1, z));
        int cut = 0, quads = 0;
        for (BlockPos p : at) {
            var s = L.getBlockState(p);
            mc.getModelManager().getBlockStateModelSet().get(s).emitQuads(out.emitter(), L, p, s, r, d -> d != Direction.UP);
            float[] area = new float[1];
            int[] n = new int[1];
            out.forEachMutable(q -> {
                n[0]++;
                boolean level = true;
                for (int v = 0; v < 4; v++) level &= Math.abs(q.y(v) - 1) < 1e-4f;
                if (level) area[0] += Math.abs((q.x(2) - q.x(0)) * (q.z(2) - q.z(0)));
            });
            if (Math.abs(area[0] - 1) > .001f) throw new AssertionError("the floor at " + p + " is " + area[0] + " of a block");
            if (n[0] >= 25) cut++;
            quads += n[0];
            out.clear();
        }
        long t = 0;
        for (int go = 0; go < 8; go++) {
            t = System.nanoTime();
            for (BlockPos p : at) { var s = L.getBlockState(p); mc.getModelManager().getBlockStateModelSet().get(s).emitQuads(out.emitter(), L, p, s, r, d -> d != Direction.UP); }
            t = System.nanoTime() - t;
            out.clear();
        }
        double us = t / 1000. / at.size();
        System.out.printf("[floor] %d blocks of floor: %.1f pieces each, %d with a tide line across them, %.1f microseconds each%n", at.size(), (double) quads / at.size(), cut, us);
        if (us > 60) throw new AssertionError("a block of floor takes " + us + " microseconds to draw up");
        if ((double) quads / at.size() > 14) throw new AssertionError("a floor is made of too many pieces: " + (double) quads / at.size() + " a block");
    }

    private static void real(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        sp.getServer().runCommand("time set 6000");
        int n = 0;
        for (int k = 0; k < 6; k++) {
            int tile = net.lal.backrooms.BackroomsGenerator.TILE, tx = 90 + k * 7, tz = 55, bx = tx * tile, bz = tz * tile;
            double[] at = sp.getServer().computeOnServer(s -> {
                var L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) net.lal.backrooms.BackroomsGenerator.generateFloor(L, tx + i, tz + j, 0, 64, null, RandomSource.create(900 + tx * 4 + i * 2 + j));
                double[] best = null;
                int far = 0;
                for (int x = bx; x < bx + 2 * tile; x += 3) for (int z = bz; z < bz + 2 * tile; z += 3) for (int y = 67; y > 61; y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!FLOORS.contains(L.getBlockState(p).getBlock()) || !L.getBlockState(p.above()).isAir() || !L.getBlockState(p.above(2)).isAir()) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int m = 0;
                        while (m < 20 && L.getBlockState(p.above(2).relative(d, m + 1)).isAir() && FLOORS.contains(L.getBlockState(p.relative(d, m + 1)).getBlock())) m++;
                        if (m > far) { far = m; best = new double[]{x + .5, y + 1, z + .5, d.toYRot()}; }
                    }
                    break;
                }
                return best;
            });
            if (at == null) continue;
            sp.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0), at[0], at[1], at[2], Set.of(), (float) at[3] + 14, 16, false));
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(20);
            ctx.takeScreenshot(TestScreenshotOptions.of("floors_real_" + k).withSize(1400, 860).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
            n++;
        }
        if (n < 3) throw new AssertionError("hardly any of Level 0's floors were found: " + n);
    }
}
