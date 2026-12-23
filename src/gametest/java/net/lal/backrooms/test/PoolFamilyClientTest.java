package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Stage 4 of the Deep Poolrooms redesign: the photo families on the main floor, one family at a time. Builds a few regions of the family and takes
 * screenshots from the edge of a pool (screenshots/pr/family_*.png), to be put beside the photos.
 */
public class PoolFamilyClientTest implements FabricClientGameTest {
    /** Which zone to photograph: 0 classic pool halls, 1 round-pillar floods and rivers. */
    private static final int ZONE = Integer.parseInt(System.getenv().getOrDefault("POOL_ZONE", "6"));
    private static final String[] NAMES = {"hall", "flood", "court", "tunnel", "vault", "terrace", "mint", "light", "narrow", "channels", "dark", "infinity", "corridor", "basins", "forest", "lap", "drained", "lane", "children", "wave", "bath"};
    private static final String NAME = NAMES[ZONE];

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        net.lal.backrooms.pools.PoolConfig.get().layout = "v2";
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p water_breathing 99999 0 true");
            Poolrooms.pauseBuilding = true;
            // three different hall regions: where each has a pool, a spot on the deck beside it, and which way to look
            List<double[]> views = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                List<double[]> out = new ArrayList<>();
                for (int rz = -20; rz <= 20 && out.size() < 3; rz++)
                    for (int rx = -20; rx <= 20 && out.size() < 3; rx++) {
                        if (Poolrooms.zoneOf(L, rx, rz) != ZONE) continue;
                        int cx = rx * 128 + 64, cz = rz * 128 + 64;
                        Poolrooms.buildAround(L, cx, cz, 1, 0);
                        PoolBuilder b = Poolrooms.builder(L);
                        double[] v = null;
                        for (int x = rx * 128 + 8; x < rx * 128 + 120 && v == null; x++)
                            for (int z = rz * 128 + 8; z < rz * 128 + 120 && v == null; z++) {
                                var c = b.column(PoolBuilder.MAIN, x, z);
                                var w = b.column(PoolBuilder.MAIN, x - 5, z);
                                var w2 = b.column(PoolBuilder.MAIN, x - 1, z);
                                if (c.kind == PoolBuilder.Col.OPEN && c.water != Integer.MIN_VALUE && c.water - c.floor >= 3 && w.kind == PoolBuilder.Col.OPEN
                                        && w.water == Integer.MIN_VALUE && w2.kind == PoolBuilder.Col.OPEN && w2.water != Integer.MIN_VALUE && w.ceil - w.floor >= 4)
                                    v = new double[]{x - 5 + 0.5, w.floor + 1.0, z + 0.5, rx, rz};
                            }
                        if (v == null && (ZONE == 3 || ZONE == 4))                                     // a ring tunnel: a ledge in the middle of a tube, looking along it
                            for (int d = 0; d < 60 && v == null; d++)
                                for (int x = cx - d; x <= cx + d && v == null; x++) {
                                    var c = b.column(PoolBuilder.MAIN, x, cz + d);
                                    if (c.kind == PoolBuilder.Col.OPEN && c.ceil - c.floor >= 9 && c.water == Integer.MIN_VALUE) v = new double[]{x + 0.5, c.floor + 1.0, cz + d + 0.5, rx, rz};
                                }
                        if (v == null && (ZONE == 4 || ZONE == 6))                                     // a vault: standing in the water under the crown
                            for (int d = 0; d < 60 && v == null; d++)
                                for (int x = cx - d; x <= cx + d && v == null; x++) {
                                    var c = b.column(PoolBuilder.MAIN, x, cz + d);
                                    if (c.kind == PoolBuilder.Col.OPEN && c.ceil - c.floor >= 8 && c.glowDrop == 0) v = new double[]{x + 0.5, c.floor + 1.0, cz + d + 0.5, rx, rz};
                                }
                        if (v == null && (ZONE == 1 || ZONE >= 7))                         // a flooded hall or a new family: a dry open spot near the middle, else any open one
                            for (int pass = 0; pass < (ZONE >= 7 ? 2 : 1) && v == null; pass++)
                                for (int d = 0; d < 60 && v == null; d++)
                                    for (int x = cx - d; x <= cx + d && v == null; x++) {
                                        var c = b.column(PoolBuilder.MAIN, x, cz + d);
                                        if (c.kind != PoolBuilder.Col.OPEN) continue;
                                        if (ZONE >= 7 ? (pass == 1 || c.water == Integer.MIN_VALUE) : (c.water == Integer.MIN_VALUE || c.water - c.floor <= 1))
                                            v = new double[]{x + 0.5, c.floor + 1.0, cz + d + 0.5, rx, rz};
                                    }
                        if (v != null && ZONE >= 7 && v.length == 5) {                  // look the way with the longest open run
                            double bestRun = -1, bestYaw = 270;
                            for (int dir = 0; dir < 4; dir++) {
                                int sx = dir == 0 ? 0 : dir == 1 ? -1 : dir == 2 ? 0 : 1, sz = dir == 0 ? 1 : dir == 1 ? 0 : dir == 2 ? -1 : 0, run = 0;
                                for (int k = 1; k < 60; k++) {
                                    var c2 = b.column(PoolBuilder.MAIN, (int) Math.floor(v[0]) + sx * k, (int) Math.floor(v[2]) + sz * k);
                                    if (c2.kind != PoolBuilder.Col.OPEN || Math.abs(c2.floor + 1.0 - v[1]) > 4) break;
                                    run++;
                                }
                                if (run > bestRun) { bestRun = run; bestYaw = dir * 90; }
                            }
                            v = new double[]{v[0], v[1], v[2], v[3], v[4], bestYaw};
                        }
                        if (v != null) out.add(v);
                        if (ZONE == 11) {                                                 // the dim hall, looking through the arch into the bright one
                            boolean alongX = b.column(PoolBuilder.MAIN, rx * 128 + 57, rz * 128 + 64).kind == PoolBuilder.Col.OPEN;
                            int ax = alongX ? rx * 128 + 40 : rx * 128 + 64, az = alongX ? rz * 128 + 64 : rz * 128 + 40;
                            var c = b.column(PoolBuilder.MAIN, ax, az);
                            if (c.kind == PoolBuilder.Col.OPEN) out.add(new double[]{ax + 0.5, c.floor + 1.0, az + 0.5, rx, rz, alongX ? 270 : 0});
                        }
                        if (ZONE == 5) {                                                  // the arcade of alcoves along the west wall, seen from the hall
                            int ax = rx * 128 + 15, az = rz * 128 + 64 + 20;
                            var c = b.column(PoolBuilder.MAIN, ax, az);
                            if (c.kind == PoolBuilder.Col.OPEN) out.add(new double[]{ax + 0.5, c.floor + 1.0, az + 0.5, rx, rz, 90});
                        }
                        int sky = 0, glow = 0, cols = 0;
                        for (int x = rx * 128 + 4; x < rx * 128 + 124; x++)
                            for (int z = rz * 128 + 4; z < rz * 128 + 124; z++) {
                                var c = b.column(PoolBuilder.MAIN, x, z);
                                if (c.kind != PoolBuilder.Col.OPEN) continue;
                                cols++;
                                if (L.getBlockState(new net.minecraft.core.BlockPos(x, c.ceil, z)).getBlock() instanceof net.lal.backrooms.pools.PoolStyle.Sky) sky++;
                                if (c.glowDrop > 0) glow++;
                            }
                        System.out.println("[family] region " + rx + "," + rz + ": " + cols + " open columns, " + sky + " skylights placed, " + glow + " glow columns, ceiling D+" + (b.column(PoolBuilder.MAIN, cx, cz).ceil - 160));
                    }
                return out;
            });
            System.out.println("[family] " + views.size() + " regions found");
            int n = 0;
            for (double[] v : views) {
                n++;
                for (int k = 0; k < 3; k++) {
                    float yaw = v.length > 5 ? (float) v[5] + (k == 1 ? 30 : 0) : k == 1 ? 300 : 270;
                    float pitch = k == 2 ? -55 : 4;
                    server.runOnServer(s -> {
                        ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                        p.teleportTo(s.getLevel(Poolrooms.KEY), v[0], v[1], v[2], Set.of(), yaw, pitch, false);
                    });
                    ctx.waitTicks(50);
                    sp.getConnection().waitForChunksRender();
                    ctx.takeScreenshot(TestScreenshotOptions.of("family_" + NAME + "_" + n + "_" + k).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
                }
            }
        }
    }
}
