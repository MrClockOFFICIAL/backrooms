package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolStyle;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Deep Poolrooms' new main floor (20 Dec redesign, stage 2): the config falls back safely; new ground is one deck with split levels you can walk both ways
 * (a stair at every one-block rise), sunk pools, no water leaking or floating; a cell built the old way next to a new one is left as it was and the seam is shut;
 * the way in lands you in a pool on the deck; a world made before the dimension grew gets its missing tile above y 192.
 */
public class PoolDeckClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;

        // ---- the config: missing, old and broken all fall back
        check(PoolConfig.fromJson("{ not json") == null, "broken json was accepted");
        check(PoolConfig.fromJson("{\"version\":1,\"layout\":\"v2\"}") == null, "an old version was accepted");
        check(PoolConfig.fromJson("{\"version\":2,\"layout\":\"v2\",\"hall\":0,\"flood\":0,\"court\":0,\"tunnel\":0,\"vault\":0,\"terrace\":0,\"mint\":0,\"light\":0,\"narrow\":0,\"channels\":0,\"dark\":0,\"infinity\":0,\"corridor\":0,\"basins\":0,\"forest\":0,\"lap\":0,\"drained\":0,\"lane\":0,\"children\":0,\"wave\":0,\"bath\":0}") == null, "all-zero weights were accepted");
        check(PoolConfig.fromJson("{\"version\":2,\"layout\":\"v2\"}") != null, "a good config was refused");
        check(PoolConfig.fromJson("") == null, "an empty file was accepted");
        PoolConfig.get().layout = "v2";

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p water_breathing 99999 0 true");
            Poolrooms.pauseBuilding = true;

            // ---- an old cell first (made the old way), then the new ground round it
            String[] report = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                PoolConfig.get().layout = "v1";
                Poolrooms.ensure(L, 20, 20, 0);
                PoolConfig.get().layout = "v2";
                check(!Poolrooms.isDeck(L, 20, 20) && Poolrooms.Data.get(L).has(20, 20, 0), "the old cell was taken over");
                long before = hash(L, 20 * 64, 20 * 64, 100, 200);
                var snap = snapshot(L, 20 * 64, 20 * 64, 100, 200);
                // a chunk that was made before the dimension grew: air above y 192 (cell 22, 20 will be built)
                for (int x = 22 * 64; x < 22 * 64 + 16; x++) for (int z = 20 * 64; z < 20 * 64 + 16; z++) for (int y = 192; y <= 210; y++) L.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                long t0 = System.nanoTime();
                Poolrooms.buildAround(L, 21 * 64 + 20, 20 * 64 + 20, 1, 0);              // the cells next to the old one, and round
                Poolrooms.ensure(L, 22, 20, 0);
                double secs = (System.nanoTime() - t0) / 1e9;
                check(Poolrooms.isDeck(L, 21, 20) && Poolrooms.isDeck(L, 20, 21) && Poolrooms.Data.get(L).has(21, 20, PoolBuilder.MAIN), "the neighbours are not on the new floor");
                check(!Poolrooms.isDeck(L, 20, 20), "the old cell turned new");
                check(hash(L, 20 * 64, 20 * 64, 100, 200) == before, "the new cells changed the old cell, first at " + firstDiff(L, snap, 20 * 64, 20 * 64, 100, 200));
                check(L.getBlockState(new BlockPos(22 * 64 + 8, 198, 20 * 64 + 8)).is(BackroomsMod.POOL_TILE), "the missing tile above y 192 was not filled: " + L.getBlockState(new BlockPos(22 * 64 + 8, 198, 20 * 64 + 8)));
                // the seam: the new cell east of the old one has a wall on its west edge with one doorway
                int open = 0, wall = 0;
                for (int dz = 0; dz < 64; dz++) {
                    BlockState air = L.getBlockState(new BlockPos(21 * 64, 162, 20 * 64 + dz));
                    if (air.isAir()) open++; else wall++;
                }
                check(open >= 3 && open <= 5 && wall >= 59, "the seam is not a wall with one doorway: open " + open);
                return new String[]{String.format(Locale.ROOT, "%.1f s for 11 cells, seam doorway %d wide", secs, open)};
            });
            System.out.println("[deck] " + report[0]);

            // ---- the main floor round where you come in: 3 x 3 cells (and a bit), walked
            int[] stats = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                Poolrooms.buildAround(L, 32, 32, 2, 0);
                PoolBuilder b = Poolrooms.builder(L);
                return audit(L, b, 0, 0, 128, 128);
            });
            System.out.println("[deck] region 0: " + stats[0] + " walkable columns, " + stats[1] + " steps up needing a stair (all have one), " + stats[2] + " pool columns, "
                    + stats[3] + " reached from the doorway, " + stats[4] + " court rises, " + stats[5] + " water blocks");
            check(stats[0] > 3000, "too little floor to walk on: " + stats[0]);
            check(stats[1] > 50 || stats[4] > 0, "no height changes at all: " + stats[1]);
            check(stats[2] > 100, "no sunk pools: " + stats[2]);
            check(stats[3] * 100 / stats[0] >= 30, "less than a third of the floor can be walked to from the arrival: " + stats[3] + " of " + stats[0]);

            // ---- the way in: you come up in a pool on the deck
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                Poolrooms.enter(p);
            });
            ctx.waitTicks(60);
            boolean[] in = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                return new boolean[]{p.level().dimension() == Poolrooms.KEY, p.isInWater() || p.getY() >= PoolBuilder.WALK[PoolBuilder.MAIN] - 1};
            });
            check(in[0], "the way in did not lead to the poolrooms");
            check(in[1], "you did not come up on the deck");
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot(TestScreenshotOptions.of("deck_arrival").withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
            // a look across the first hall, from the edge of a pool
            BlockPos at = server.computeOnServer(s -> Poolrooms.arrival(s.getLevel(Poolrooms.KEY)));
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                p.teleportTo(s.getLevel(Poolrooms.KEY), at.getX() + 0.5, at.getY() + 0.1, at.getZ() + 0.5, java.util.Set.of(), -45, 8, false);
            });
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot(TestScreenshotOptions.of("deck_hall").withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
            System.out.println("[deck] arrival at " + at);
        }
    }

    /** Hash of the blocks of a cell between two heights (the old cell must not change). */
    private static BlockState[] snapshot(ServerLevel L, int x0, int z0, int y0, int y1) {
        BlockState[] a = new BlockState[64 * 64 * (y1 - y0 + 1)];
        int i = 0;
        for (int x = x0; x < x0 + 64; x++) for (int z = z0; z < z0 + 64; z++) for (int y = y0; y <= y1; y++) a[i++] = L.getBlockState(new BlockPos(x, y, z));
        return a;
    }

    private static String firstDiff(ServerLevel L, BlockState[] a, int x0, int z0, int y0, int y1) {
        int i = 0;
        for (int x = x0; x < x0 + 64; x++) for (int z = z0; z < z0 + 64; z++) for (int y = y0; y <= y1; y++, i++)
            if (a[i] != L.getBlockState(new BlockPos(x, y, z))) return x + "," + y + "," + z + " " + a[i] + " -> " + L.getBlockState(new BlockPos(x, y, z));
        return "nowhere";
    }

    private static long hash(ServerLevel L, int x0, int z0, int y0, int y1) {
        long h = 1125899906842597L;
        for (int x = x0; x < x0 + 64; x++) for (int z = z0; z < z0 + 64; z++) for (int y = y0; y <= y1; y++) h = 31 * h + L.getBlockState(new BlockPos(x, y, z)).hashCode();
        return h;
    }

    /** What the floors under and over the deck put on it on purpose: the posts under a walkway, the rail round a stairwell, the manhole's ladder. Nothing else. */
    private static boolean fitting(ServerLevel L, PoolBuilder b, PoolBuilder.Col a, int x, int y, int z) {
        BlockState s = L.getBlockState(new BlockPos(x, y, z));
        if (a.mid != PoolBuilder.Col.NO_MID && s.is(PoolStyle.plan(PoolStyle.Plan.COLUMN_SLIM))) return true;
        var p = net.lal.backrooms.pools.DeckFloors.plan(b, Math.floorDiv(x, 128), Math.floorDiv(z, 128));
        if (p.well != null && y == PoolBuilder.WALK[PoolBuilder.MAIN] && s.is(PoolStyle.slab(PoolStyle.COPING))
                && Math.max(Math.abs(x - p.well[0] - 3), Math.abs(z - p.well[1] - 3)) == 4) return true;
        return p.manhole && x == p.exit()[0] && z == p.exit()[1] && s.is(net.lal.backrooms.pools.PoolBlocks.LADDER);
    }

    /**
     * Checks a stretch of the main floor: every pair of neighbouring walkable columns (wading depth at most 1) differs by at most one block, and by exactly one only where the
     * lower has its stair; the stairs and the floor are really in the world; no water has air beside or beneath it. Returns: walkable columns, stairs, pool columns,
     * columns reached on foot from the doorway of the arrival, court rises, water blocks.
     */
    private static int[] audit(ServerLevel L, PoolBuilder b, int x0, int z0, int x1, int z1) {
        int n = 0, stairs = 0, pools = 0, rises = 0, water = 0;
        int W = x1 - x0, H = z1 - z0;
        PoolBuilder.Col[][] c = new PoolBuilder.Col[W + 2][H + 2];
        for (int x = x0 - 1; x <= x1; x++) for (int z = z0 - 1; z <= z1; z++) c[x - x0 + 1][z - z0 + 1] = b.column(PoolBuilder.MAIN, x, z);
        for (int x = x0; x < x1; x++)
            for (int z = z0; z < z1; z++) {
                PoolBuilder.Col a = c[x - x0 + 1][z - z0 + 1];
                if (a.kind != PoolBuilder.Col.OPEN || a.built) continue;                       // (a stairwell, a basin: PoolFloorsClientTest walks those)
                // the world matches the plan: the floor is solid, the step is where the plan says, the air is air and the water is water
                BlockState floor = L.getBlockState(new BlockPos(x, a.floor, z));
                check(!floor.isAir() && floor.getFluidState().isEmpty(), "no floor at " + x + " " + a.floor + " " + z + ": " + floor);
                if (a.step != null) {
                    check(L.getBlockState(new BlockPos(x, a.floor + 1, z)).getBlock() == a.step.getBlock(), "no stair at " + x + " " + (a.floor + 1) + " " + z);
                    stairs++;
                }
                if (a.water != Integer.MIN_VALUE && a.water > a.floor + 1) pools++;
                if (a.water != Integer.MIN_VALUE) {
                    for (int y = a.floor + 1; y <= a.water; y++) {
                        BlockState s = L.getBlockState(new BlockPos(x, y, z));
                        if (a.step != null && y == a.floor + 1) continue;
                        check(s.getFluidState().isSource(), "no water at " + x + " " + y + " " + z + ": " + s);
                        water++;
                    }
                }
                for (int y = Math.max(a.floor + 1, a.water == Integer.MIN_VALUE ? a.floor + 1 : a.water + 1) + (a.step != null ? 1 : 0); y < Math.min(a.ceil, a.floor + 4); y++)
                    check(L.getBlockState(new BlockPos(x, y, z)).isAir() || fitting(L, b, a, x, y, z) || L.getBlockState(new BlockPos(x, y, z)).is(BackroomsMod.POOL_GLOW), "not air at " + x + " " + y + " " + z + ": " + L.getBlockState(new BlockPos(x, y, z)));
                // water that could run: a water block with air beside or beneath it
                if (a.water != Integer.MIN_VALUE)
                    for (int y = a.floor + 1; y <= a.water; y++) {
                        for (Direction d : Direction.Plane.HORIZONTAL)
                            check(!L.getBlockState(new BlockPos(x + d.getStepX(), y, z + d.getStepZ())).isAir(), "water leaks at " + x + " " + y + " " + z + " toward " + d);
                        check(!L.getBlockState(new BlockPos(x, y - 1, z)).isAir(), "water floats at " + x + " " + y + " " + z);
                    }
                if (a.water != Integer.MIN_VALUE && a.water - a.floor > 1) continue;                       // swimming, not walking
                n++;
                for (Direction d : new Direction[]{Direction.EAST, Direction.SOUTH}) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (nx >= x1 || nz >= z1) continue;
                    PoolBuilder.Col o = c[nx - x0 + 1][nz - z0 + 1];
                    if (o.kind != PoolBuilder.Col.OPEN || o.water != Integer.MIN_VALUE && o.water - o.floor > 1) continue;
                    if (a.built || o.built) continue;                                       // the side of a walkway's stair, a basin, a stairwell: PoolFloorsClientTest walks those
                    int dh = o.floor - a.floor;
                    check(Math.abs(dh) <= 1, "a " + Math.abs(dh) + "-block ledge between " + x + " " + z + " and " + nx + " " + nz + " (floors " + a.floor + ", " + o.floor + ")");
                    if (dh != 0) {
                        rises++;
                        PoolBuilder.Col lower = dh > 0 ? a : o;
                        check(lower.step != null, "a rise with no stair at " + x + " " + z + " -> " + nx + " " + nz);
                    }
                }
            }
        // what can be walked to from the doorway of the first hall: a breadth-first walk over the walkable columns
        int sx = -1, sz = -1;
        for (int x = x0 + 4; x < x0 + 40 && sx < 0; x++) for (int z = z0 + 4; z < z0 + 40 && sx < 0; z++) {
            PoolBuilder.Col a = c[x - x0 + 1][z - z0 + 1];
            if (a.kind == PoolBuilder.Col.OPEN && a.water == Integer.MIN_VALUE && a.floor == PoolBuilder.WALK[PoolBuilder.MAIN] - 1) { sx = x; sz = z; }
        }
        check(sx >= 0, "no dry deck near the arrival");
        boolean[][] seen = new boolean[W][H];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{sx, sz});
        seen[sx - x0][sz - z0] = true;
        int reached = 0;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            reached++;
            PoolBuilder.Col a = c[p[0] - x0 + 1][p[1] - z0 + 1];
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int nx = p[0] + d.getStepX(), nz = p[1] + d.getStepZ();
                if (nx < x0 || nz < z0 || nx >= x1 || nz >= z1 || seen[nx - x0][nz - z0]) continue;
                PoolBuilder.Col o = c[nx - x0 + 1][nz - z0 + 1];
                if (o.kind != PoolBuilder.Col.OPEN || o.water != Integer.MIN_VALUE && o.water - o.floor > 1 || Math.abs(o.floor - a.floor) > 1 || o.ceil - o.floor < 4) continue;
                seen[nx - x0][nz - z0] = true;
                q.add(new int[]{nx, nz});
            }
        }
        return new int[]{n, stairs, pools, reached, rises, water};
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
