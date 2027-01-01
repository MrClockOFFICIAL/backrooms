package net.lal.backrooms.test;

import java.util.*;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.lal.backrooms.collective.*;
import net.lal.backrooms.collective.plan.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;

/** Gaps: in every kind of area, what stands in the game is what was worked out, and nowhere does the bare rock behind the walls, or nothing at all, show from where there's air. */
public class CollectiveGapsClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode creative @p");
            Gen g = server.computeOnServer(s -> Collective.gen(Collective.level(s)));

            int all = 0;
            for (Gen.Area a : Gen.Area.values()) {
                int done = 0;
                for (int d = 0; d <= 30 && done < 2; d++) for (int sx = -d; sx <= d && done < 2; sx++) for (int sz = -d; sz <= d && done < 2; sz++) {
                    if (Math.max(Math.abs(sx), Math.abs(sz)) != d || g.area(sx, sz) != a) continue;
                    int x0 = sx * Gen.SECTOR + (done == 0 ? 208 : 96), z0 = sz * Gen.SECTOR + (done == 0 ? 208 : 96);                        // once over a corner where four areas meet, once inside
                    done++;
                    int[] r = server.computeOnServer(s -> {
                        ServerLevel L = Collective.level(s);
                        for (int i = x0 - 16; i < x0 + 112; i += 16) for (int j = z0 - 16; j < z0 + 112; j += 16) L.getChunk(i >> 4, j >> 4);
                        Vox v = g.vox(x0, z0, x0 + 95, z0 + 95);
                        int off = 0, bare = 0, air = 0;
                        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                        for (int x = x0; x < x0 + 96; x++) for (int z = z0; z < z0 + 96; z++) for (int y = 1; y < Vox.HIGH - 1; y++) {
                            int c = v.result(x, y, z);
                            var b = L.getBlockState(p.set(x, y, z));
                            if (c > 0 && Mat.of(c).solid && !b.is(CollectiveGen.state(c).getBlock()) || c == 0 && !b.isAir()) off++;
                            if (!b.isAir()) continue;
                            air++;
                            for (Direction to : Direction.values()) {
                                int nx = x + to.getStepX(), ny = y + to.getStepY(), nz = z + to.getStepZ();
                                if (nx < x0 || nz < z0 || nx > x0 + 95 || nz > z0 + 95) continue;
                                if (v.result(nx, ny, nz) < 0) bare++;
                            }
                        }
                        return new int[]{off, bare, air};
                    });
                    System.out.printf(Locale.ROOT, "[gaps] %s %d,%d: %d not as worked out, %d bare rock, %d air%n", a, sx, sz, r[0], r[1], r[2]);
                    check(r[2] > 1000, a + ": hardly anything open there at all");
                    all += r[0] + r[1];
                }
                check(done > 0, "no " + a + " anywhere near");
            }
            check(all == 0, all + " gaps");
            System.out.println("[gaps] all good");
        } finally {
            net.lal.backrooms.Level0Dimension.paused = false;
        }
    }

    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
