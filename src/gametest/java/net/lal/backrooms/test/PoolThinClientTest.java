package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolStyle;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.StairsShape;

/**
 * The thin slabs of the poolrooms, in the world and not only in the plan: a vault region each way and a terrace region are built, and every column is checked (the ribs stand where
 * the plan says, waterlogged at the waterline and nowhere else; every step is the lipped stair, turned as planned; no water beside or over air), then walked, then photographed close to.
 */
public class PoolThinClientTest implements FabricClientGameTest {
    private static final int M = PoolBuilder.MAIN, D = PoolBuilder.WALK[PoolBuilder.MAIN];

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
            List<Object[]> shots = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                PoolBuilder b = Poolrooms.builder(L);
                List<Object[]> out = new ArrayList<>();
                int[] vx = null, vz = null, te = null;
                for (int d = 1; d <= 25; d++)
                    for (int rx = -d; rx <= d; rx++)
                        for (int rz = -d; rz <= d; rz++) {
                            if (Math.max(Math.abs(rx), Math.abs(rz)) != d) continue;
                            int zone = Poolrooms.zoneOf(L, rx, rz);
                            if (zone == 5 && te == null) te = new int[]{rx, rz};
                            if (zone != 4) continue;
                            boolean alongX = fins(b, rx, rz, PoolStyle.Plan.RIB_Z);
                            if (alongX && vx == null) vx = new int[]{rx, rz};
                            if (!alongX && vz == null) vz = new int[]{rx, rz};
                        }
                check(vx != null && vz != null && te != null, "no vault each way and terrace within 25 regions");
                audit(L, b, vx, "vault along x");
                audit(L, b, vz, "vault along z");
                audit(L, b, te, "terrace");
                // the vaults: down the middle, and beside a rib looking up along it
                double cx = vx[0] * 128 + 44.5, cz = vx[1] * 128 + 32 + 14;
                out.add(new Object[]{"thin_vault_1_along", cx, D - 1.0, cz, 270f, 0f});
                out.add(new Object[]{"thin_vault_2_up", cx, D - 1.0, cz + 2, 235f, -38f});
                out.add(new Object[]{"thin_vault_3_side", cx + 1, D - 1.0, cz - 1, 325f, 2f});
                out.add(new Object[]{"thin_vault_4_along_z", vz[0] * 128 + 32 + 14.0, D - 1.0, vz[1] * 128 + 44.5, 0f, -8f});
                // the terraces: where the ground climbs two or more blocks within six, from four blocks off
                int n = 0;
                for (int x = te[0] * 128 + 16; x < te[0] * 128 + 112 && n < 3; x += 3)
                    for (int z = te[1] * 128 + 16; z < te[1] * 128 + 112 && n < 3; z += 3) {
                        var c = b.column(M, x, z);
                        if (c.kind != PoolBuilder.Col.OPEN || c.built || c.step != null || c.water != Integer.MIN_VALUE || c.floor != D - 1 + (n == 2 ? 2 : 0)) continue;
                        for (Direction f : Direction.Plane.HORIZONTAL) {
                            int sgn = n == 2 ? -1 : 1;                               // (the third: from the top, looking down)
                            var near = b.column(M, x + 3 * f.getStepX(), z + 3 * f.getStepZ());
                            var far = b.column(M, x + 9 * f.getStepX(), z + 9 * f.getStepZ());
                            if (near.kind != PoolBuilder.Col.OPEN || far.kind != PoolBuilder.Col.OPEN || near.built || far.built || (far.floor - c.floor) * sgn < 2 || near.floor != c.floor) continue;
                            out.add(new Object[]{"thin_terrace_" + ++n, x + 0.5, c.floor + 1.0, z + 0.5, f.toYRot() + 20, n == 3 ? 30f : 14f});
                            x += 20;
                            break;
                        }
                    }
                check(n >= 2, "no terrace climbs enough to photograph");
                return out;
            });
            for (Object[] v : shots) {
                server.runOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    p.teleportTo(s.getLevel(Poolrooms.KEY), (double) v[1], (double) v[2], (double) v[3], Set.of(), (float) v[4], (float) v[5], false);
                });
                ctx.waitTicks(60);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot(TestScreenshotOptions.of((String) v[0]).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
            }
        }
    }

    /** Whether this vault region's ribs are of this kind. */
    private static boolean fins(PoolBuilder b, int rx, int rz, PoolStyle.Plan plan) {
        for (int x = rx * 128 + 40; x < rx * 128 + 80; x++)
            for (int z = rz * 128 + 40; z < rz * 128 + 80; z++) {
                var c = b.column(M, x, z);
                if (c.fin != null) return c.fin.is(PoolStyle.plan(plan));
            }
        throw new AssertionError("a vault region with no ribs: " + rx + "," + rz);
    }

    private static void audit(ServerLevel L, PoolBuilder b, int[] at, String name) {
        int x0 = at[0] * 128, z0 = at[1] * 128;
        Poolrooms.buildAround(L, x0 + 64, z0 + 64, 1, 0);
        PoolBuilder.Col[][] col = new PoolBuilder.Col[128][128];
        for (int i = 0; i < 128; i++) for (int j = 0; j < 128; j++) col[i][j] = b.column(M, x0 + i, z0 + j);
        int ribs = 0, wet = 0, steps = 0, inner = 0, outer = 0, turned = 0, open = 0;
        for (int i = 4; i < 124; i++)
            for (int j = 4; j < 124; j++) {
                var c = col[i][j];
                if (c.kind != PoolBuilder.Col.OPEN || c.built || c.mid != PoolBuilder.Col.NO_MID) continue;
                int x = x0 + i, z = z0 + j;
                String where = name + " at " + x + " %d " + z + ": ";
                if (c.fin != null)
                    for (int y = Math.max(c.floor + 1, c.finLo); y < c.ceil; y++) {
                        BlockState s = L.getBlockState(new BlockPos(x, y, z));
                        check(s.is(c.fin.getBlock()), String.format(where, y) + "no rib but " + s);
                        check(s.getValue(BlockStateProperties.WATERLOGGED) == y <= c.water, String.format(where, y) + "a rib " + (y <= c.water ? "dry in the water" : "wet in the air"));
                        ribs++;
                        if (y <= c.water) wet++;
                    }
                BlockState floor = L.getBlockState(new BlockPos(x, c.floor, z)), ceil = L.getBlockState(new BlockPos(x, c.ceil, z));
                check(floor.is(c.fm.getBlock()) && ceil.is(c.cm.getBlock()), String.format(where, c.floor) + "floor " + floor + ", ceiling " + ceil);
                if (c.step != null) {
                    BlockState s = L.getBlockState(new BlockPos(x, c.floor + 1, z));
                    check(s.is(c.step.getBlock()) && s.getValue(StairBlock.FACING) == c.step.getValue(StairBlock.FACING)
                            && s.getValue(BlockStateProperties.WATERLOGGED) == c.step.getValue(BlockStateProperties.WATERLOGGED), String.format(where, c.floor + 1) + "the step is " + s + ", not " + c.step);
                    steps++;
                    if (s != c.step) turned++;                                        // (the game turns a stair's corners itself, by the stairs beside it)
                    if (s.is(PoolStyle.LIPPED_STAIRS)) {
                        StairsShape sh = s.getValue(StairBlock.SHAPE);
                        if (sh == StairsShape.INNER_LEFT || sh == StairsShape.INNER_RIGHT) inner++;
                        else if (sh != StairsShape.STRAIGHT) outer++;
                    } else check(!name.equals("terrace"), String.format(where, c.floor + 1) + "a terrace's step is not the lipped one: " + s);
                }
                if (c.water != Integer.MIN_VALUE)
                    for (int y = c.floor + 1; y <= c.water; y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        check(L.getFluidState(p).isSource(), String.format(where, y) + "no water but " + L.getBlockState(p));
                        check(!L.getBlockState(p.below()).isAir(), String.format(where, y) + "water over air");
                        for (Direction d : Direction.Plane.HORIZONTAL) check(!L.getBlockState(p.relative(d)).isAir(), String.format(where, y) + "water beside air");
                    }
                open++;
            }
        // on foot (wading, not through a rib that reaches the floor) from the west doorway
        boolean[][] seen = new boolean[128][128];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int walkable = 0, reached = 0;
        for (var r : col) for (var c : r) if (walk(c)) walkable++;
        for (int[] s : new int[][]{{0, 13}, {0, 45}, {0, 77}, {0, 109}}) if (walk(col[s[0]][s[1]]) && q.isEmpty()) { q.add(s); seen[s[0]][s[1]] = true; }
        check(!q.isEmpty(), name + ": no doorway open on the west side");
        while (!q.isEmpty()) {
            int[] p = q.poll();
            reached++;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int i = p[0] + d.getStepX(), j = p[1] + d.getStepZ();
                if (i < 0 || j < 0 || i > 127 || j > 127 || seen[i][j] || !walk(col[i][j]) || Math.abs(col[i][j].floor - col[p[0]][p[1]].floor) > 1) continue;
                seen[i][j] = true;
                q.add(new int[]{i, j});
            }
        }
        for (int[] s : new int[][]{{127, 77}, {77, 0}, {77, 127}}) check(seen[s[0]][s[1]], name + ": the doorway at " + s[0] + "," + s[1] + " cannot be walked to");
        System.out.println("[thin] " + name + " region " + at[0] + "," + at[1] + ": " + open + " columns, " + ribs + " rib blocks (" + wet + " in water), " + steps + " steps (" + inner + " inner, " + outer
                + " outer corners, " + turned + " turned by the game), " + reached + " of " + walkable + " walkable reached");
        if (name.equals("terrace")) check(steps > 200 && inner > 0 && outer > 0, "terrace: too few steps " + steps + "/" + inner + "/" + outer);
        else check(ribs > 300 && wet > 20, name + ": too few ribs " + ribs + "/" + wet);
    }

    private static boolean walk(PoolBuilder.Col c) {
        return c.kind == PoolBuilder.Col.OPEN && !(c.fin != null && c.finLo <= c.floor + 3);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
