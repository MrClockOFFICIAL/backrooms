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
            System.out.printf(Locale.ROOT, "[mill-test] built in %d ms at %s..%s: %d machines, %d boarded windows, %d bulbs, %d rooms%n",
                    ms, mill.min(), mill.max(), mill.machines(), mill.boards(), mill.bulbs(), mill.rooms());
            check(server.computeOnServer(s -> lvl(s).getBlockState(w).is(BackroomsMod.CRAWL_HOLE)
                    && lvl(s).getBlockState(w).getValue(net.lal.backrooms.mill.CrawlHoleBlock.FACING) == Direction.WEST), "the generator didn't become a crawl hole facing you");
            check(mill.machines() >= 400, "too little machinery");
            check(mill.rooms() >= 30, "too few rooms off the hallways");
            check(mill.boards() >= 20, "too few boarded windows");
            check(mill.bulbs() >= 30 && mill.bulbs() <= 90, "bulb count off");

            int[] survey = server.computeOnServer(s -> survey(lvl(s), mill));
            System.out.printf(Locale.ROOT, "[mill-test] kinds of machine %d, plywood %d, interior air %d, dark %d%% (block<=3, sky 0), sky-lit %d%n",
                    survey[0], survey[1], survey[2], survey[3] * 100 / Math.max(1, survey[2]), survey[4]);
            check(survey[0] >= 20, "not enough kinds of machinery");
            // every floor can be walked to from the way in, and nearly all of each floor
            int[][] reach = server.computeOnServer(s -> reach(lvl(s), mill));
            for (int f = 0; f < FisherMillGenerator.FLOORS; f++) {
                System.out.printf(Locale.ROOT, "[mill-test] floor %d: %d of %d floor spots reachable (%d%%)%n",
                        f + 1, reach[f][0], reach[f][1], reach[f][0] * 100 / Math.max(1, reach[f][1]));
                check(reach[f][0] * 100 >= reach[f][1] * 85, "floor " + (f + 1) + " is mostly cut off");
            }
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
            int FH = FisherMillGenerator.FH;
            for (int f = 0; f < 3; f++) {                                     // down the hallways
                int y = fy + f * FH + 1;
                look(ctx, server, fx + 19.5, y, fz + 3.5, new Vec3(fx + 19.5, y + 1.3, fz + 40));
                snap(ctx, sp, "mill_floor" + (f + 1) + "_hallway");
            }
            int[] room = {0};
            for (MachineBlock.Kind k : new MachineBlock.Kind[]{MachineBlock.Kind.PIPE_RACK, MachineBlock.Kind.TOOL_RACK, MachineBlock.Kind.SHELF, MachineBlock.Kind.WORKBENCH}) {
                BlockPos[] cam = server.computeOnServer(s -> roomShot(lvl(s), mill, k));
                if (cam == null) continue;
                look(ctx, server, cam[0].getX() + 0.5, cam[0].getY(), cam[0].getZ() + 0.5, Vec3.atCenterOf(cam[1]));
                snap(ctx, sp, "mill_storage_" + k.name().toLowerCase(Locale.ROOT));
                room[0]++;
            }
            check(room[0] >= 3, "couldn't find the storage rooms");
            String[] halls = {"roller_mills", "purifiers", "sifters", "packing", "bins", "drive_floor"};
            for (int f = FisherMillGenerator.STORAGE_FLOORS; f < FisherMillGenerator.FLOORS; f++) {
                int y = fy + f * FH + 1;
                look(ctx, server, fx + 3.5, y, fz + 3.5, new Vec3(fx + 24, y + 1, fz + 34));
                snap(ctx, sp, "mill_floor" + (f + 1) + "_" + halls[f - FisherMillGenerator.STORAGE_FLOORS]);
            }
            // the bottom of the stairs, looking up
            look(ctx, server, fx + 31.5, fy + 1, fz + 49.5, new Vec3(fx + 35.5, fy + 4, fz + 56));
            snap(ctx, sp, "mill_stairs");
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
            // more mills, to be sure every layout can be walked
            for (int k = 0; k < 5; k++) {
                BlockPos at2 = new BlockPos(2200 + k * 120, 0, 2200);
                int[][] rr = server.computeOnServer(s -> reach(lvl(s), FisherMillGenerator.generate(lvl(s), at2, Direction.WEST, RandomSource.create())));
                StringBuilder sb = new StringBuilder();
                for (int f = 0; f < FisherMillGenerator.FLOORS; f++) {
                    sb.append(' ').append(rr[f][0] * 100 / Math.max(1, rr[f][1])).append('%');
                    check(rr[f][0] * 100 >= rr[f][1] * 85, "extra mill " + k + ": floor " + (f + 1) + " is mostly cut off");
                }
                System.out.println("[mill-test] extra mill " + k + " reachable per floor:" + sb);
            }

            // every kind of machine in a row, in daylight, with the pipe, duct, plywood and bulb
            int sx = 1600, sy = -60, sz = 1600;
            server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", sx - 2, sy, sz - 40, sx + 80, sy + 6, sz + 4));
            int i = 0;
            for (MachineBlock.Kind k : MachineBlock.Kind.values()) {
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:mill_%s[facing=north]",
                        sx + (i % 13) * 2, sy, sz + (i / 13) * 3, k.name().toLowerCase(Locale.ROOT)));
                i++;
            }
            String[] extra = {"rusted_pipe[axis=y]", "mill_duct[axis=x]", "plywood[facing=north]", "mill_debris"};
            for (String e : extra) {
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:%s", sx + (i % 13) * 2, sy, sz + (i / 13) * 3, e));
                i++;
            }
            hud(ctx, false);
            server.runCommand("time set 6000");
            look(ctx, server, sx + 12, sy + 4, sz - 9, new Vec3(sx + 12, sy + 0.5, sz + 2));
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

    /** A camera spot in front of a storage-room piece of {@code kind} on the lower floors: {camera, target}. */
    private static BlockPos[] roomShot(ServerLevel level, FisherMillGenerator.Mill m, MachineBlock.Kind kind) {
        for (int f = 0; f < FisherMillGenerator.STORAGE_FLOORS; f++) {
            int y = m.min().getY() + f * FisherMillGenerator.FH + 1;
            for (int x = m.min().getX() + 3; x < m.max().getX() - 2; x++)
                for (int z = m.min().getZ() + 3; z < m.max().getZ() - 2; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    var st = level.getBlockState(p);
                    if (!(st.getBlock() instanceof MachineBlock mb) || mb.kind != kind) continue;
                    Direction d = st.getValue(MachineBlock.FACING);
                    for (int k = 4; k >= 2; k--) {
                        BlockPos cam = p.relative(d, k).relative(d.getClockWise());
                        boolean clear = true;
                        for (int j = 1; j <= k && clear; j++)
                            clear = level.getBlockState(p.relative(d, j)).getCollisionShape(level, p).isEmpty();
                        if (clear && level.getBlockState(cam).getCollisionShape(level, cam).isEmpty()
                                && level.getBlockState(cam.above()).getCollisionShape(level, cam).isEmpty())
                            return new BlockPos[]{cam, p};
                    }
                }
        }
        return null;
    }

    private static boolean passable(ServerLevel level, BlockPos p) {
        var shape = level.getBlockState(p).getCollisionShape(level, p);
        return shape.isEmpty() || shape.max(net.minecraft.core.Direction.Axis.Y) <= 0.1;
    }

    private static boolean standable(ServerLevel level, BlockPos p) {
        return passable(level, p) && passable(level, p.above()) && !passable(level, p.below());
    }

    /**
     * Walks the mill from the inner crawl hole: steps, one-block climbs, stairs, and drops
     * through holes. Per floor: {floor-level spots reached, floor-level spots standable}.
     */
    private static int[][] reach(ServerLevel level, FisherMillGenerator.Mill m) {
        int FH = FisherMillGenerator.FH, y0 = m.min().getY();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>();
        BlockPos start = m.innerHole().east();
        seen.add(start);
        todo.add(start);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                if (n.getX() <= m.min().getX() || n.getX() >= m.max().getX() || n.getZ() <= m.min().getZ() || n.getZ() >= m.max().getZ()) continue;
                BlockPos to = null;
                if (standable(level, n)) to = n;
                else if (standable(level, n.above()) && passable(level, p.above(2))) to = n.above();
                else if (passable(level, n) && passable(level, n.above())) {
                    BlockPos q = n.below();
                    while (q.getY() > y0 && passable(level, q) && !standable(level, q)) q = q.below();
                    if (standable(level, q)) to = q;
                }
                if (to != null && seen.add(to)) todo.add(to);
            }
        }
        int[][] out = new int[FisherMillGenerator.FLOORS][2];
        for (int f = 0; f < FisherMillGenerator.FLOORS; f++) {
            int y = y0 + f * FH + 1;
            for (int x = m.min().getX() + 2; x <= m.max().getX() - 2; x++)
                for (int z = m.min().getZ() + 2; z <= m.max().getZ() - 2; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!standable(level, p)) continue;
                    out[f][1]++;
                    if (seen.contains(p)) out[f][0]++;
                }
        }
        return out;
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
