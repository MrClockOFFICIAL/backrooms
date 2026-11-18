package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.bacteria.BacteriaEntities;
import net.lal.backrooms.mill.FisherMillGenerator;
import net.lal.backrooms.mill.FisherMills;
import net.lal.backrooms.mill.MachineBlock;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Fisher Mill: a generator in a Level 0 wall turns into a crawl hole; crawling through
 * lands you inside a dark, boarded-up mill full of rusted machinery, and the hole inside
 * takes you back. Only Momo turns up in there, never the Bacteria.
 */
public class MillClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 120;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty normal");
            server.runCommand("gamemode survival @p");

            BlockPos gen = new BlockPos(1500, 0, 1500);
            tp(ctx, server, 1500.5, 0, 1502.5, 180, 0);
            BackroomsGenerator.Layout L = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(), false));

            // a wall east of the spawn point, at floor level
            BlockPos[] wall = server.computeOnServer(s -> {
                BlockPos p = L.spawn;
                for (int i = 1; i < 40; i++) {
                    BlockPos q = p.east(i);
                    if (!lvl(s).getBlockState(q).isAir() && !lvl(s).getBlockState(q.above()).isAir())
                        return new BlockPos[]{q, q.west()};
                }
                return null;
            });
            check(wall != null, "no wall east of the spawn");
            BlockPos w = wall[0], stand = wall[1];
            tp(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);   // facing east, at the wall
            server.runCommand("setblock " + w.getX() + " " + w.getY() + " " + w.getZ() + " backrooms:fisher_mill_generator");
            ctx.waitTicks(2);
            long t0 = System.nanoTime();
            server.runOnServer(s -> lvl(s).getBlockState(w).useWithoutItem(lvl(s), player(s),
                    new BlockHitResult(Vec3.atCenterOf(w), Direction.WEST, w, false)));
            long ms = (System.nanoTime() - t0) / 1_000_000;
            ctx.waitTicks(20);
            FisherMillGenerator.Mill mill = FisherMillGenerator.last;
            check(mill != null, "no mill built");
            System.out.printf(Locale.ROOT, "[mill-test] built in %d ms at %s..%s: %d machines, %d boarded windows, %d bulbs%n",
                    ms, mill.min(), mill.max(), mill.machines(), mill.boards(), mill.bulbs());
            check(server.computeOnServer(s -> lvl(s).getBlockState(w).is(BackroomsMod.CRAWL_HOLE)
                    && lvl(s).getBlockState(w).getValue(net.lal.backrooms.mill.CrawlHoleBlock.FACING) == Direction.WEST), "the generator didn't become a crawl hole facing you");
            check(mill.machines() >= 40, "too little machinery");
            check(mill.boards() >= 20, "too few boarded windows");
            check(mill.bulbs() >= 6 && mill.bulbs() <= 30, "bulb count off");

            int[] survey = server.computeOnServer(s -> survey(lvl(s), mill));
            System.out.printf(Locale.ROOT, "[mill-test] kinds of machine %d, plywood %d, interior air %d, dark %d%% (block<=3, sky 0), sky-lit %d%n",
                    survey[0], survey[1], survey[2], survey[3] * 100 / Math.max(1, survey[2]), survey[4]);
            check(survey[0] >= 6, "not enough kinds of machinery");
            check(survey[3] * 100 >= survey[2] * 70, "the mill isn't dark enough");
            check(survey[4] == 0, "daylight gets into the mill");
            check(survey[5] == 0, "plywood can be broken");

            // the generator side, before going in
            hud(ctx, false);
            look(ctx, server, stand.getX() - 2.5, stand.getY(), stand.getZ() + 0.5, Vec3.atCenterOf(w).add(0, -0.3, 0));
            snap(ctx, sp, "mill_crawl_hole_level0");

            // crawl in
            tp(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 30);
            server.runOnServer(s -> lvl(s).getBlockState(w).useWithoutItem(lvl(s), player(s),
                    new BlockHitResult(Vec3.atCenterOf(w), Direction.WEST, w, false)));
            ctx.waitTicks(40);
            boolean inside = server.computeOnServer(s -> FisherMills.inMill(lvl(s), player(s)));
            boolean backrooms = server.computeOnServer(s -> MomoSpawner.inBackrooms(lvl(s), player(s)));
            BlockPos at = server.computeOnServer(s -> player(s).blockPosition());
            System.out.printf(Locale.ROOT, "[mill-test] crawled in to %s: inMill=%s inBackrooms=%s%n", at, inside, backrooms);
            check(inside, "crawling didn't take you into the mill");
            check(!backrooms, "the mill counts as the backrooms");
            check(at.distManhattan(mill.innerHole().east()) <= 1, "arrived away from the inner hole");

            // Bacteria never spawn in there, even when they always would
            BacteriaConfig.get().spawnChance = 1;
            BacteriaConfig.get().cooldownTicks = 0;
            ctx.waitTicks(Math.max(20, BacteriaConfig.get().spawnCheckIntervalTicks) * 2 + 10);
            int bacteria = server.computeOnServer(s -> lvl(s).getEntities(BacteriaEntities.BACTERIA, e -> e.isAlive()).size());
            BacteriaConfig.get().spawnChance = 0;
            check(bacteria == 0, "the Bacteria spawned in the mill");

            // Momo does
            MomoConfig.get().spawnChance = 1;
            MomoConfig.get().apparitionChance = 0;
            int momo = 0;
            for (int i = 0; i < 12 && momo == 0; i++) {
                ctx.waitTicks(Math.max(20, MomoConfig.get().spawnCheckIntervalTicks));
                momo = server.computeOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive()).size());
            }
            MomoConfig.get().spawnChance = 0;
            System.out.printf(Locale.ROOT, "[mill-test] momo in the mill: %d%n", momo);
            check(momo > 0, "Momo never turned up in the mill");
            server.runCommand("kill @e[type=backrooms:momo]");
            ctx.waitTicks(5);

            // photos: as dark as it is, then with night vision to see the machinery
            BlockPos mn = mill.min();
            int fx = mn.getX(), fy = mn.getY(), fz = mn.getZ();
            double ey = fy + 1;
            look(ctx, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new Vec3(fx + 20, ey + 1.5, fz + FisherMillGenerator.D / 2.0));
            ctx.waitTicks(200);
            snap(ctx, sp, "mill_inside_dark");
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            snap(ctx, sp, "mill_inside_ground_floor");
            look(ctx, server, fx + 4.5, ey, fz + 4.5, new Vec3(fx + 30, ey + 1, fz + 40));
            snap(ctx, sp, "mill_ground_floor_diagonal");
            int f2 = fy + FisherMillGenerator.FH + 1;
            look(ctx, server, fx + 4.5, f2, fz + 6.5, new Vec3(fx + 25, f2 + 1, fz + 45));
            snap(ctx, sp, "mill_second_floor");
            int f3 = fy + 2 * FisherMillGenerator.FH + 1;
            look(ctx, server, fx + 37.5, f3, fz + 60.5, new Vec3(fx + 15, f3 + 1, fz + 15));
            snap(ctx, sp, "mill_top_floor");
            // a close look at a machine
            BlockPos machine = server.computeOnServer(s -> nearestMachine(lvl(s), mill, new BlockPos(fx + 20, fy + 1, fz + 30)));
            if (machine != null) {
                Vec3 mc = Vec3.atCenterOf(machine);
                look(ctx, server, mc.x - 3, machine.getY(), mc.z - 3, mc);
                snap(ctx, sp, "mill_machine_closeup");
            }
            server.runCommand("effect clear @p");
            hud(ctx, true);

            // and crawl back out
            BlockPos inner = mill.innerHole();
            server.runOnServer(s -> lvl(s).getBlockState(inner).useWithoutItem(lvl(s), player(s),
                    new BlockHitResult(Vec3.atCenterOf(inner), Direction.EAST, inner, false)));
            ctx.waitTicks(40);
            BlockPos back = server.computeOnServer(s -> player(s).blockPosition());
            System.out.printf(Locale.ROOT, "[mill-test] crawled back out to %s (stood at %s)%n", back, stand);
            check(back.equals(stand), "crawling out didn't bring you back to the generator");
            check(!server.computeOnServer(s -> FisherMills.inMill(lvl(s), player(s))), "still in the mill after crawling out");
            // every kind of machine in a row, in daylight, with the pipe, duct, plywood and bulb
            int sx = 1600, sy = -60, sz = 1600;
            server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", sx - 2, sy, sz - 22, sx + 34, sy + 6, sz + 4));
            int i = 0;
            for (MachineBlock.Kind k : MachineBlock.Kind.values()) {
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:mill_%s[facing=north]",
                        sx + i * 3, sy, sz, k.name().toLowerCase(Locale.ROOT)));
                i++;
            }
            String[] extra = {"rusted_pipe[axis=y]", "mill_duct[axis=x]", "plywood[facing=north]", "mill_debris"};
            for (String e : extra) {
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:%s", sx + i * 3, sy, sz, e));
                i++;
            }
            hud(ctx, false);
            server.runCommand("time set 6000");
            look(ctx, server, sx + 15, sy + 2, sz - 20, new Vec3(sx + 15, sy + 0.5, sz + 0.5));
            snap(ctx, sp, "mill_machines_lineup");
            look(ctx, server, sx + 3.5, sy + 1, sz - 3.5, new Vec3(sx + 3, sy + 0.5, sz + 0.5));
            snap(ctx, sp, "mill_machines_closeup");
            hud(ctx, true);
            System.out.println("[mill-test] all checks passed");
        }
    }

    /** {kinds of machine, plywood, interior air, dark air, sky-lit air, plywood that breaks}. */
    private static int[] survey(ServerLevel level, FisherMillGenerator.Mill m) {
        java.util.Set<MachineBlock.Kind> kinds = java.util.EnumSet.noneOf(MachineBlock.Kind.class);
        int ply = 0, air = 0, dark = 0, sky = 0, breaks = 0;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int x = m.min().getX() + 2; x <= m.max().getX() - 2; x++)
            for (int y = m.min().getY(); y <= m.max().getY(); y++)
                for (int z = m.min().getZ() + 2; z <= m.max().getZ() - 2; z++) {
                    q.set(x, y, z);
                    var st = level.getBlockState(q);
                    if (st.getBlock() instanceof MachineBlock mb) kinds.add(mb.kind);
                    if (st.isAir()) {
                        air++;
                        int b = level.getBrightness(LightLayer.BLOCK, q), s = level.getBrightness(LightLayer.SKY, q);
                        if (b <= 3 && s == 0) dark++;
                        if (s > 0) sky++;
                    }
                }
        for (int x = m.min().getX(); x <= m.max().getX(); x++)
            for (int y = m.min().getY(); y <= m.max().getY(); y++)
                for (int z = m.min().getZ(); z <= m.max().getZ(); z++) {
                    q.set(x, y, z);
                    var st = level.getBlockState(q);
                    if (st.is(BackroomsMod.PLYWOOD)) {
                        ply++;
                        if (st.getDestroySpeed(level, q) >= 0) breaks++;
                    }
                }
        return new int[]{kinds.size(), ply, air, dark, sky, breaks};
    }

    private static BlockPos nearestMachine(ServerLevel level, FisherMillGenerator.Mill m, BlockPos from) {
        BlockPos best = null;
        for (BlockPos p : BlockPos.betweenClosed(m.min(), new BlockPos(m.max().getX(), m.min().getY() + 2, m.max().getZ())))
            if (level.getBlockState(p).getBlock() instanceof MachineBlock
                    && (best == null || p.distSqr(from) < best.distSqr(from))) best = p.immutable();
        return best;
    }

    private static void hud(ClientGameTestContext ctx, boolean shown) {
        ctx.runOnClient(mc -> {
            if (mc.gui.hud.isHidden() == shown) mc.gui.hud.toggle();
        });
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static ServerLevel lvl(MinecraftServer s) {
        return s.overworld();
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        tp(ctx, server, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(15);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
