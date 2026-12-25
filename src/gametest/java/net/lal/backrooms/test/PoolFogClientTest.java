package net.lal.backrooms.test;

import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.fisher_mill.FisherMillItems;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.PoolFog;
import net.lal.backrooms.pools.Poolrooms;
import net.lal.backrooms.pools.Stack;
import net.lal.backrooms.pools.Ways;
import net.lal.backrooms.pools.client.PoolClient;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/** The poolrooms' round stairs, level across and mended where they were not; the thick fog; and the chlorine leak, what it does to you and what a respirator does about it. */
public class PoolFogClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    /** How many pairs of columns side by side on one step are not the same all the way up. */
    private static int uneven(ServerLevel L, int x, int z, int lo, int hi) {
        int n = 0;
        for (int k = 2; k <= 4; k++) for (int[] q : new int[][]{{0, k, 1, k}, {5, k, 6, k}, {k, 0, k, 1}, {k, 5, k, 6}})
            for (int y = lo; y < hi - 1; y++) if (L.getBlockState(new BlockPos(x + q[0], y, z + q[1])) != L.getBlockState(new BlockPos(x + q[2], y, z + q[3]))) { n++; System.out.println("[poolfog] " + java.util.Arrays.toString(q) + " up " + (y - lo) + " of " + (hi - lo) + ": " + L.getBlockState(new BlockPos(x + q[0], y, z + q[1])) + " " + L.getBlockState(new BlockPos(x + q[2], y, z + q[3]))); break; }
        return n;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        PoolConfig.get().layout = "v4";
        Poolrooms.pauseBuilding = true;
        PoolFog.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().adjustSettings(c -> c.setSeed("77")).create()) {
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            // a round stairwell as it used to be built, then mended; and the same on the old five levels
            int[] at = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                Stack.Feature f = null;
                for (int r = 0; r < 12 && f == null; r++) for (int i = -r; i <= r && f == null; i++) for (int j = -r; j <= r && f == null; j++) for (Stack.Feature q : Poolrooms.stack(L).of(i, j)) if (q.type == Ways.SPIRAL && q.top == 1) { f = q; break; }
                check(f != null, "no round stairwell");
                int x0 = f.x0, z0 = f.z0, wide = f.wide, lo = f.lo, hi = f.hi, top = f.top, bottom = f.bottom;
                Poolrooms.oldStairs(true);
                for (int x : new int[]{x0, x0 + wide - 1}) for (int z : new int[]{z0, z0 + wide - 1}) for (int fl = top; fl <= bottom; fl++) Poolrooms.ensure(L, PoolBuilder.cellOf(x), PoolBuilder.cellOf(z), Poolrooms.FLOOR + fl);
                Poolrooms.oldStairs(false);
                Poolrooms.clear();
                int was = uneven(L, x0 + 2, z0 + 2, lo, hi), n = 0, again = 0;
                Set<Long> cells = new java.util.HashSet<>();
                for (int x : new int[]{x0, x0 + wide - 1}) for (int z : new int[]{z0, z0 + wide - 1}) cells.add((long) PoolBuilder.cellOf(x) << 32 ^ PoolBuilder.cellOf(z) & 0xFFFFFFFFL);
                for (int pass = 0; pass < 2; pass++) for (long c : cells) for (int fl = top; fl <= bottom; fl++) { int k = Poolrooms.mendStairs(L, (int) (c >> 32), (int) c, Poolrooms.FLOOR + fl); if (pass == 0) n += k; else again += k; }
                int now = uneven(L, x0 + 2, z0 + 2, lo, hi);
                System.out.println("[poolfog] stairwell " + x0 + " " + lo + " " + z0 + ": uneven rows " + was + " then " + now + ", " + n + " blocks mended, " + again + " the second time");
                check(was > 0 && now == 0 && n > 20 && again == 0, "the round stairwell was not mended: " + was + " " + now + " " + n + " " + again);
                // the old five levels
                PoolConfig.get().layout = "v1";
                PoolBuilder b = Poolrooms.builder(L);
                String old = null;
                for (int i = 40; i < 60 && old == null; i++) for (int j = 40; j < 60 && old == null; j++) {
                    int[] st = b.stair(i, j, 0);
                    if (st == null) continue;
                    Poolrooms.oldStairs(true);
                    Poolrooms.ensure(L, i, j, 1);
                    Poolrooms.oldStairs(false);
                    int u = uneven(L, st[0], st[1], PoolBuilder.WALK[1], PoolBuilder.WALK[0]), m = Poolrooms.mendStairs(L, i, j, 1), v = uneven(L, st[0], st[1], PoolBuilder.WALK[1], PoolBuilder.WALK[0]);
                    old = u + " then " + v + ", " + m + " blocks";
                    check(u > 0 && v == 0, "an old stairwell was not mended: " + old);
                }
                PoolConfig.get().layout = "v4";
                System.out.println("[poolfog] the old levels: " + old);
                check(old != null, "no old stairwell");
                return new int[]{x0, z0, lo, hi, wide};
            });
            int[][] views = {{3, 9, 1, 0}, {8, 3, 9, 0}, {2, 5, 17, 0}, {10, 10, at[3] - at[2], 0}};
            for (int k = 0; k < 4; k++) {
                int n = k;
                server.runOnServer(s -> {
                    int[] v = views[n];
                    double x = at[0] + v[0] + 0.5, z = at[1] + v[1] + 0.5, tx = at[0] + (n == 0 ? 2.5 : n == 1 ? 8.5 : n == 2 ? 4 : 3), tz = at[1] + (n == 0 ? 4 : n == 1 ? 9 : n == 2 ? 2 : 3);
                    me(s).setGameMode(GameType.SPECTATOR);
                    me(s).teleportTo(s.getLevel(Poolrooms.KEY), x, at[2] + v[2] + (n == 0 ? 0 : 1), z, Set.of(), (float) Math.toDegrees(Math.atan2(-(tx - x), tz - z)), n == 3 ? 35 : n == 0 ? -5 : 25, false);
                });
                ctx.waitTicks(14);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot("poolstair_" + k);
            }
            // the fogs, in a hall on the third floor
            int[] hall = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                Poolrooms.buildAround(L, 20, 20, 1, Poolrooms.FLOOR + 1);
                BlockPos p = Poolrooms.spot(L, Poolrooms.FLOOR + 1, 20, 20, false);
                double far = -1;
                int yaw = 0;
                for (int a = 0; a < 16; a++) { double d = 1; while (d < 50 && L.getBlockState(BlockPos.containing(p.getX() + .5 - Math.sin(a * Math.PI / 8) * d, p.getY() + 1.6, p.getZ() + .5 + Math.cos(a * Math.PI / 8) * d)).isAir()) d++; if (d > far) { far = d; yaw = a * 45 / 2; } }
                me(s).teleportTo(L, p.getX() + .5, p.getY(), p.getZ() + .5, Set.of(), yaw, 5, false);
                me(s).setGameMode(GameType.SURVIVAL);
                return new int[]{p.getX(), p.getY(), p.getZ()};
            });
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("poolfog_none");
            server.runOnServer(s -> PoolFog.start(s.getLevel(Poolrooms.KEY), me(s), PoolFog.Kind.THICK, true));
            ctx.waitTicks(60);
            float coming = ctx.computeOnClient(c -> PoolClient.fog());
            check(coming > 0.05f && coming < 0.3f, "the warning is not faint: " + coming);
            server.runOnServer(s -> { PoolFog.stop(s.getLevel(Poolrooms.KEY), me(s)); PoolFog.start(s.getLevel(Poolrooms.KEY), me(s), PoolFog.Kind.THICK, false); me(s).setHealth(20); });
            ctx.waitTicks(170);
            check(ctx.computeOnClient(c -> PoolClient.fog()) > 0.9f && !ctx.computeOnClient(c -> PoolClient.gas()), "no thick fog: " + ctx.computeOnClient(c -> PoolClient.fog()));
            check(server.computeOnServer(s -> me(s).getHealth()) >= 20, "the thick fog hurts");
            ctx.takeScreenshot("poolfog_thick");
            float[] took = new float[2];
            for (int mask = 0; mask < 2; mask++) {
                int m = mask;
                server.runOnServer(s -> {
                    PoolFog.stop(s.getLevel(Poolrooms.KEY), me(s));
                    me(s).setItemSlot(EquipmentSlot.HEAD, m == 1 ? new ItemStack(FisherMillItems.RESPIRATOR) : ItemStack.EMPTY);
                    me(s).getFoodData().setFoodLevel(10);                                       // (no healing meanwhile)
                    me(s).setHealth(20);
                    PoolFog.start(s.getLevel(Poolrooms.KEY), me(s), PoolFog.Kind.CHLORINE, false);
                });
                ctx.waitTicks(160);
                took[m] = 20 - server.computeOnServer(s -> me(s).getHealth());
                if (m == 0) { check(ctx.computeOnClient(c -> PoolClient.gas()), "it is not the chlorine"); ctx.takeScreenshot("poolfog_chlorine"); check(ctx.computeOnClient(c -> PoolClient.look() != null), "no blur"); }
            }
            System.out.println("[poolfog] chlorine took " + took[0] + " in 8 seconds, " + took[1] + " with a respirator");
            check(took[0] >= 6 && took[0] <= 10 && Math.abs(took[1] - took[0] / 2) <= 1, "chlorine took " + took[0] + " and " + took[1]);
            // off the floor, out of it
            server.runOnServer(s -> { me(s).setHealth(20); me(s).setGameMode(GameType.CREATIVE); me(s).teleportTo(s.getLevel(Poolrooms.KEY), hall[0] + .5, Poolrooms.stack(s.getLevel(Poolrooms.KEY)).walk(3) + 2, hall[2] + .5, Set.of(), 0, 0, false); });
            ctx.waitTicks(180);
            check(ctx.computeOnClient(c -> PoolClient.fog()) < 0.05f, "it followed to another floor: " + ctx.computeOnClient(c -> PoolClient.fog()));
        } finally {
            Poolrooms.pauseBuilding = false;
            PoolFog.paused = false;
        }
    }
}
