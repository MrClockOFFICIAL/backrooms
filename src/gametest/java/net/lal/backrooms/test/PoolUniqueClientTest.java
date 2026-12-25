package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.PoolMaze;
import net.lal.backrooms.pools.PoolMaze.Kind;
import net.lal.backrooms.pools.PoolMaze.Space;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** The twenty one-of-a-kind areas of the Poolrooms' maze: each is built, got to on foot or swimming and left again, named by /backrooms where, whole in its objects, and photographed. */
public class PoolUniqueClientTest implements FabricClientGameTest {
    private static final int D = PoolWalk.D;

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        PoolConfig.Maze c = PoolConfig.get().maze;
        int every = c.uniqueEvery;
        Map<String, Double> was = c.unique;
        net.lal.backrooms.pools.PoolConfig.get().layout = "v3";                         // this test is about the one floor of maze
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p water_breathing 99999 0 true");
            Poolrooms.pauseBuilding = true;
            c.uniqueEvery = 1;
            StringBuilder wrong = new StringBuilder();
            int n = 0;
            for (Kind k : Kind.values()) {
                if (!k.unique()) continue;
                int row = n++;
                Map<String, double[]> shots = server.computeOnServer(s -> {
                    try {
                        return build(s.getLevel(Poolrooms.KEY), k, 3 * (row % 5) + 6, 3 * (row / 5) + 6);
                    } catch (AssertionError e) {
                        String m = e.getMessage();
                        wrong.append("\n").append(k).append(": ").append(m, 0, Math.min(m.length(), 700));
                        System.out.println("[punique] FAILED " + k + ": " + m);
                        return new LinkedHashMap<String, double[]>();
                    }
                });
                for (var e : shots.entrySet()) {
                    double[] v = e.getValue();
                    server.runOnServer(s -> {
                        ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                        p.teleportTo(s.getLevel(Poolrooms.KEY), v[0], v[1], v[2], java.util.Set.of(), (float) v[3], (float) v[4], false);
                    });
                    ctx.waitTicks(30);
                    sp.getConnection().waitForChunksRender();
                    String where = server.computeOnServer(s -> Poolrooms.areaOf(s.getLevel(Poolrooms.KEY), s.getPlayerList().getPlayers().getFirst()));
                    if (!where.equals(k.title)) wrong.append("\n").append(k).append(" is called ").append(where);
                    ctx.takeScreenshot(TestScreenshotOptions.of(e.getKey()).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
                }
            }
            check(wrong.isEmpty(), wrong.toString());
        } finally {
            c.uniqueEvery = every;
            c.unique = was;
            Poolrooms.pauseBuilding = false;
        }
    }

    private static Map<String, double[]> build(ServerLevel L, Kind k, int rx, int rz0) {
        PoolConfig.Maze c = PoolConfig.get().maze;
        c.unique = new java.util.LinkedHashMap<>();
        for (Kind q : Kind.values()) if (q.unique()) c.unique.put(q.name().toLowerCase(Locale.ROOT), q == k ? 1.0 : 0.0);
        PoolBuilder b = Poolrooms.builder(L);
        for (int rz = rz0; ; rz += 40) {
            check(rz < rz0 + 1200, "nowhere has a place for it");
            PoolMaze m = b.mazeOf(rx, rz);
            Space at = null;
            if (m != null) for (Space s : m.spaces) if (s.kind == k) at = s;
            if (at == null) continue;
            long t = System.nanoTime();
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) Poolrooms.ensure(L, rx * 2 + i, rz * 2 + j, 0);
            long ms = (System.nanoTime() - t) / 4000000;
            String r = PoolMazeClientTest.reach(L, b, m, rx, rz);
            System.out.println("[punique] " + k + " in region " + rx + "," + rz + " (" + ms + " ms a cell): " + r);
            Map<String, double[]> out = new LinkedHashMap<>();
            PoolWalk w = new PoolWalk(L, rx, rz);
            // how much of it can be walked in, and the two spots there with the longest view
            BitSet in = new BitSet();
            Space s = at;
            java.util.function.IntPredicate mine = q -> q / 128 > s.a * 4 && q / 128 < (s.a + s.w) * 4 && q % 128 > s.b * 4 && q % 128 < (s.b + s.d) * 4;
            for (int x = s.a * 4 + 1; x < (s.a + s.w) * 4; x++) for (int z = s.b * 4 + 1; z < (s.b + s.d) * 4; z++) {
                int from = w.stand(x, z);
                if (from >= 0 && !in.get(from)) {
                    BitSet f = w.flood(from, false, mine);
                    if (f.cardinality() > in.cardinality()) in = f;
                }
            }
            ServerPlayer p = L.getServer().getPlayerList().getPlayers().getFirst();
            for (int shot = 0; shot < 2; shot++) {
                double best = -1;
                double[] v = null;
                for (int q = in.nextSetBit(0); q >= 0; q = in.nextSetBit(q + 1)) {
                    int y = q % PoolWalk.H, z = q / PoolWalk.H % 128, x = q / PoolWalk.H / 128;
                    if (k.below() && y + PoolWalk.Y0 > D - 8) continue;
                    Vec3 e = new Vec3(rx * 128 + x + 0.5, PoolWalk.Y0 + y + 1.62, rz * 128 + z + 0.5);
                    if (out.size() == 1 && e.distanceTo(new Vec3(out.values().iterator().next()[0], e.y, out.values().iterator().next()[2])) < 5) continue;
                    if (shot == 0 && !L.getBlockState(net.minecraft.core.BlockPos.containing(e)).isAir()) continue;
                    for (int d = 0; d < 16; d++) {
                        double a = d * Math.PI / 8, sum = 0, mid = 0;
                        for (int f = -2; f <= 2; f++) {
                            Vec3 to = e.add(-Math.sin(a + f * 0.3) * 40, -4, Math.cos(a + f * 0.3) * 40);
                            double len = L.clip(new ClipContext(e, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getLocation().distanceTo(e);
                            sum += Math.min(len, 16);
                            if (f == 0) mid = len;
                        }
                        if (mid > 2 && sum > best) {
                            best = sum;
                            v = new double[]{e.x, e.y - 1.62, e.z, Math.toDegrees(a), 10};
                        }
                    }
                }
                if (v != null) out.put("unique_" + k.name().toLowerCase(Locale.ROOT) + (shot == 0 ? "" : "_2"), v);
            }
            if (k == Kind.DIVING_BELL) out.put("unique_diving_bell_in", new double[]{rx * 128 + s.a * 4 + 1 + s.wide() / 2 + 0.5 - (s.alongX ? 0 : 0.8), D - 14 + 2.6, rz * 128 + s.b * 4 + 1 + s.deep() / 2 + 0.5 - (s.alongX ? 0.8 : 0), s.alongX ? 0 : -90, 5});
            check(!out.isEmpty(), "nowhere to stand in it");
            return out;
        }
    }
}
