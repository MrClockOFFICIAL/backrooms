package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.PoolroomsGenerator;
import net.lal.backrooms.pools.PoolBlocks;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolItems;
import net.lal.backrooms.pools.Poolrooms;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The poolrooms dimension: the deep drain in the old pools under Level 0, and down it; every area on
 * every level (photographed); the stairs, ladders, waterfalls, drains and slides between the levels; the
 * fittings; the items.
 */
public class PoolDimClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p saturation 99999 5 true");
            server.runCommand("effect give @p water_breathing 99999 0 true");

            // 1. the old pools under Level 0, and the deep drain at the bottom of the deepest one
            BlockPos drain = server.computeOnServer(s -> {
                ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                for (int t = 0; t < 20; t++) {
                    BackroomsGenerator.Layout L = BackroomsGenerator.generate(L0, new BlockPos(2000 + t * 200, 65, 2000), RandomSource.create(5 + t), false);
                    if (L == null || L.spawn == null) continue;
                    PoolroomsGenerator.Plan P = PoolroomsGenerator.generate(L0, L.spawn, RandomSource.create(9 + t));
                    if (P != null && P.deepDrain != null) return P.deepDrain;
                }
                return null;
            });
            check(drain != null, "no deep drain in the old pools");
            check(server.computeOnServer(s -> s.getLevel(BackroomsDims.LEVEL0).getBlockState(drain).is(PoolBlocks.DEEP_DRAIN)), "the deep drain isn't there");
            tpLook(server, "backrooms:level0", Vec3.atBottomCenterOf(drain.above()).add(0, 0.2, -2.5), Vec3.atCenterOf(drain));
            shot(ctx, sp, "pr_deep_drain");
            server.runOnServer(s -> {                                             // stand on it, in the water: down you go
                ServerPlayer p = player(s);
                if (p.level().dimension() == Poolrooms.KEY) return;
                p.teleportTo(s.getLevel(BackroomsDims.LEVEL0), drain.getX() + 0.5, drain.getY() + 1, drain.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
            });
            ctx.waitTicks(60);
            check(server.computeOnServer(s -> player(s).level().dimension() == Poolrooms.KEY), "the deep drain didn't lead to the poolrooms");
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            shot(ctx, sp, "pr_arrival");

            // 2. every area: find one, build it, photograph it
            Poolrooms.pauseBuilding = true;
            for (int area = 0; area < PoolBuilder.AREA_NAMES.length; area++) {
                final int a = area;
                int[] where = server.computeOnServer(s -> {
                    PoolBuilder b = Poolrooms.builder(PD(s));
                    for (int r = 0; r < 12; r++)
                        for (int rx = -r; rx <= r; rx++)
                            for (int rz = -r; rz <= r; rz++) {
                                if (Math.max(Math.abs(rx), Math.abs(rz)) != r) continue;
                                for (int lv = 0; lv < PoolBuilder.LEVELS; lv++)
                                    if (b.area(lv, rx * PoolBuilder.REGION + 64, rz * PoolBuilder.REGION + 64) == a) return new int[]{rx * PoolBuilder.REGION + 64, rz * PoolBuilder.REGION + 64, lv};
                            }
                    return null;
                });
                check(where != null, "no " + PoolBuilder.AREA_NAMES[a] + " anywhere near");
                int lv = where[2];
                server.runOnServer(s -> {
                    long t0 = System.nanoTime();
                    int[] lvs = a == PoolBuilder.ATRIUM ? new int[]{lv, lv - 1} : new int[]{lv};
                    Poolrooms.buildAround(PD(s), where[0], where[1], 1, lvs);
                    System.out.printf(Locale.ROOT, "[pr-test] %s at %d %d level %d: built in %.1f s%n", PoolBuilder.AREA_NAMES[a], where[0], where[1], lv, (System.nanoTime() - t0) / 1e9);
                });
                BlockPos at = server.computeOnServer(s -> Poolrooms.spot(PD(s), lv, where[0] - 10, where[1] - 10, false));
                BlockPos look = server.computeOnServer(s -> {
                    // look across the most open way
                    PoolBuilder b = Poolrooms.builder(PD(s));
                    int bestLen = -1;
                    BlockPos best = at.offset(10, 0, 10);
                    for (int k = 0; k < 8; k++) {
                        double ang = k * Math.PI / 4;
                        int len = 0;
                        for (int d = 1; d < 40; d++) {
                            PoolBuilder.Col c = b.column(lv, at.getX() + (int) Math.round(Math.cos(ang) * d), at.getZ() + (int) Math.round(Math.sin(ang) * d));
                            if (c.kind == PoolBuilder.Col.SOLID || c.kind == PoolBuilder.Col.OPEN && c.ceil <= at.getY() + 1) break;
                            len = d;
                        }
                        if (len > bestLen) { bestLen = len; best = at.offset((int) Math.round(Math.cos(ang) * 20), 1, (int) Math.round(Math.sin(ang) * 20)); }
                    }
                    return best;
                });
                tpLook(server, "backrooms:poolrooms", Vec3.atBottomCenterOf(at), Vec3.atCenterOf(look));
                shot(ctx, sp, "pr_" + PoolBuilder.AREA_NAMES[a]);
            }
            PoolBuilder b = server.computeOnServer(s -> Poolrooms.builder(PD(s)));
            System.out.printf(Locale.ROOT, "[pr-test] built %d cells: %d stairwells, %d ladders, %d waterfalls, %d drains, %d slides, %d fittings, %d exits%n",
                    b.unitsBuilt, b.stairs, b.ladders, b.waterfalls, b.drains, b.slides, b.fittings, b.exits);
            check(b.fittings >= 40, "only " + b.fittings + " fittings");
            check(b.drains >= 4, "only " + b.drains + " drains");

            // 3. down a drain
            if (!b.drainSpots.isEmpty()) {
                BlockPos d0 = b.drainSpots.getFirst();
                int lv0 = PoolBuilder.levelOf(d0.getY() + 1);
                server.runOnServer(s -> {
                    ServerPlayer p = player(s);
                    p.teleportTo(PD(s), d0.getX() + 0.5, d0.getY() + 1, d0.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
                });
                ctx.waitTicks(45);
                server.runOnServer(s -> {
                    ServerPlayer p = player(s);
                    PD(s).getBlockState(d0).getBlock().stepOn(PD(s), d0, PD(s).getBlockState(d0), p);
                    int now = PoolBuilder.levelOf(p.getY());
                    check(now == lv0 + 1, "the drain took you from level " + lv0 + " to " + now);
                });
            }
            // 4. the items
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PoolItems.WHISTLE));
                p.getMainHandItem().use(PD(s), p, InteractionHand.MAIN_HAND);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PoolItems.RING));
                p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(PoolItems.NOODLE));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(PoolItems.GOGGLES));
            });
            shot(ctx, sp, "pr_items_held");
            System.out.println("[pr-test] all good");
        } finally {
            Sanity.paused = false;
            Poolrooms.pauseBuilding = false;
            net.lal.backrooms.Level0Dimension.paused = false;
            net.lal.backrooms.client.MomoJumpscare.paused = false;
        }
    }

    private static void tpLook(TestServerContext server, String dim, Vec3 eye, Vec3 at) {
        double dx = at.x - eye.x, dy = at.y - (eye.y + 1.62), dz = at.z - eye.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.2f %.2f %.2f %.1f %.1f", dim, eye.x, eye.y, eye.z, yaw, pitch));
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(40);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static ServerLevel PD(MinecraftServer s) {
        return s.getLevel(Poolrooms.KEY);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
