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
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.Teleporters;
import net.lal.backrooms.fisher_mill.CrawlHoleBlock;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.potholes.PotholesData;
import net.lal.backrooms.potholes.PotholesGenerator;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The backrooms' dimensions and commands: a Backrooms Generator used in the overworld takes you
 * into Level 0's own dimension, which keeps building itself as you walk; the commands get you
 * around and home; a Fisher Mill Generator knocks a crawl hole (in the wall's own wallpaper)
 * through to the mill's dimension and back; the sewer grate under the flooded basement's water
 * drops you into the Potholes, and the manhole brings you back.
 */
public class DimensionsClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        Level0Dimension.paused = false;
        FisherMillPortal.inPlace = false;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");

            // 1. a Backrooms Generator in the overworld takes you into Level 0's dimension
            BlockPos gen = new BlockPos(40, -60, 40);
            server.runCommand("tp @p 40.5 -60 38.5");
            ctx.waitTicks(10);
            server.runCommand("setblock 40 -60 40 backrooms:backrooms_generator");
            ctx.waitTicks(2);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                BlockState st = s.overworld().getBlockState(gen);
                check(st.is(BackroomsMod.BACKROOMS_GENERATOR), "generator not placed");
                st.useWithoutItem(s.overworld(), p, new BlockHitResult(Vec3.atCenterOf(gen), Direction.NORTH, gen, false));
                check(p.level().dimension() == BackroomsDims.LEVEL0, "generator didn't take you to Level 0: " + p.level().dimension());
                check(p.getAttached(BackroomsDims.RETURN_POINT) != null && p.getAttached(BackroomsDims.RETURN_POINT).startsWith("minecraft:overworld|"),
                        "no return point: " + p.getAttached(BackroomsDims.RETURN_POINT));
                check(!s.overworld().getBlockState(gen).is(BackroomsMod.BACKROOMS_GENERATOR), "generator not used up");
                check(BackroomsTiles.get(s.overworld()).count() == 0, "the overworld got a section");
                check(BackroomsTiles.get(L0(s)).count() == 1, "Level 0 has " + BackroomsTiles.get(L0(s)).count() + " sections");
                System.out.println("[backrooms-test] generator -> Level 0 at " + p.blockPosition().toShortString());
            });
            ctx.waitTicks(40);
            settle(ctx, sp);
            shot(ctx, "dimension_level0_arrival");

            // 2. walk to the edge and Level 0 builds on ahead
            int before = server.computeOnServer(s -> BackroomsTiles.get(L0(s)).count());
            BlockPos edge = server.computeOnServer(s -> {
                BlockPos p = player(s).blockPosition();
                int tx = Math.floorDiv(p.getX(), BackroomsGenerator.TILE), tz = Math.floorDiv(p.getZ(), BackroomsGenerator.TILE);
                int y = BackroomsTiles.get(L0(s)).floorY(tx, tz) + 1;
                for (int i = 0; i < 400; i++) {
                    BlockPos q = new BlockPos(tx * BackroomsGenerator.TILE + BackroomsGenerator.TILE - 6 - i % 20, y, tz * BackroomsGenerator.TILE + 10 + i / 20 * 8);
                    if (L0(s).getBlockState(q).isAir() && L0(s).getBlockState(q.above()).isAir() && !L0(s).getBlockState(q.below()).isAir()) return q;
                }
                return null;
            });
            check(edge != null, "nowhere to stand near the east edge");
            tp(server, edge, 90);
            ctx.waitTicks(Level0Dimension.GAP * 3);
            int after = server.computeOnServer(s -> BackroomsTiles.get(L0(s)).count());
            System.out.println("[backrooms-test] Level 0 sections: " + before + " -> " + after + " after standing by the edge");
            check(after > before, "Level 0 didn't build on at the edge");
            Level0Dimension.paused = true;

            // 3. commands
            server.runCommand("execute as @p at @p run backroomshelp");
            server.runCommand("execute as @p at @p run backroomshelp creatures");
            server.runCommand("execute as @p at @p run backrooms hint");
            server.runCommand("execute as @p at @p run backrooms where");
            server.runCommand("execute as @p at @p run backrooms sanity set 42");
            server.runCommand("execute as @p at @p run backrooms sanity");
            server.runCommand("execute as @p at @p run backrooms kit");
            server.runCommand("execute as @p at @p run backrooms generators");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(Math.round(Sanity.get(p)) == 42, "sanity set: " + Sanity.get(p));
                check(p.getInventory().countItem(SanityItems.ALMOND_WATER) >= 6, "no almond water from the kit");
                check(p.getInventory().countItem(BackroomsMod.FISHER_MILL_GENERATOR.asItem()) >= 1, "no generators");
                Sanity.set(p, 100);
            });
            server.runCommand("execute as @p at @p run backrooms exit");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(p.level().dimension() == Level.OVERWORLD, "exit didn't go home: " + p.level().dimension());
                check(p.blockPosition().distManhattan(new BlockPos(40, -60, 38)) <= 3, "exit landed at " + p.blockPosition());
                check(p.getAttached(BackroomsDims.RETURN_POINT) == null, "return point not cleared");
            });
            server.runCommand("execute as @p at @p run backrooms");
            Trip.arrive(ctx, server);
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(p.level().dimension() == BackroomsDims.LEVEL0, "/backrooms didn't noclip: " + p.level().dimension());
                check(L0(s).getBlockState(p.blockPosition().below()).is(BackroomsMod.LEVEL0_CARPET), "/backrooms landed off the carpet: " + p.blockPosition());
                System.out.println("[backrooms-test] /backrooms -> " + p.blockPosition().toShortString());
            });
            ctx.waitTicks(40);
            settle(ctx, sp);
            shot(ctx, "dimension_noclip");
            for (String where : new String[]{"poolrooms", "potholes", "fisher_mill", "level0"}) {
                server.runCommand("execute as @p at @p run backrooms go " + where);
                Trip.arrive(ctx, server);
                ctx.waitTicks(5);
                ResourceKey<Level> want = where.equals("fisher_mill") ? BackroomsDims.FISHER_MILL : where.equals("potholes") ? PotholesData.DIMENSION : BackroomsDims.LEVEL0;
                server.runOnServer(s -> {
                    ServerPlayer p = player(s);
                    check(p.level().dimension() == want, "go " + where + " -> " + p.level().dimension());
                    System.out.println("[backrooms-test] go " + where + " -> " + p.level().dimension().identifier() + " " + p.blockPosition().toShortString());
                });
                server.runCommand("execute as @p at @p run backrooms where");
                ctx.waitTicks(40);
                settle(ctx, sp);
                shot(ctx, "dimension_go_" + where);
            }
            check(server.computeOnServer(s -> player(s).getAttached(BackroomsDims.RETURN_POINT)) != null, "return point lost on the way round");

            // 4. a Fisher Mill Generator in a Level 0 wall: a crawl hole in the wall's own wallpaper, to the mill's dimension and back
            int millsBefore = server.computeOnServer(s -> FisherMillPortal.Links.get(s).count());
            Object[] wall = server.computeOnServer(s -> {
                ServerLevel L0 = L0(s);
                BlockPos p = player(s).blockPosition();
                for (int r = 2; r < 60; r++)
                    for (int dx = -r; dx <= r; dx++)
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                            for (int dy = -1; dy <= 1; dy++) {
                                BlockPos q = p.offset(dx, dy, dz);
                                int paper = BackroomsMod.BASEBOARDS.indexOf(L0.getBlockState(q).getBlock());
                                if (paper < 0 || !L0.getBlockState(q.below()).isSolid()) continue;
                                for (Direction d : Direction.Plane.HORIZONTAL) {
                                    BlockPos o = q.relative(d);
                                    if (L0.getBlockState(o).isAir() && L0.getBlockState(o.above()).isAir() && L0.getBlockState(o.below()).is(BackroomsMod.LEVEL0_CARPET))
                                        return new Object[]{q, d, paper};
                                }
                            }
                        }
                return null;
            });
            check(wall != null, "no baseboard to knock through near " + server.computeOnServer(s -> player(s).blockPosition()));
            BlockPos hole = (BlockPos) wall[0];
            Direction toward = (Direction) wall[1];
            int paper = (Integer) wall[2];
            BlockPos stand = hole.relative(toward, 2);
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run tp @p %.1f %d %.1f %.1f 30", hole.relative(toward, 3).getX() + 0.5, hole.getY(), hole.relative(toward, 3).getZ() + 0.5, toward.getOpposite().toYRot()));
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run setblock %d %d %d backrooms:fisher_mill_generator", hole.getX(), hole.getY(), hole.getZ()));
            ctx.waitTicks(2);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                BlockState st = L0(s).getBlockState(hole);
                check(st.is(BackroomsMod.FISHER_MILL_GENERATOR), "mill generator not placed");
                st.useWithoutItem(L0(s), p, new BlockHitResult(Vec3.atCenterOf(hole), toward, hole, false));
                BlockState h = L0(s).getBlockState(hole);
                check(h.is(BackroomsMod.CRAWL_HOLE), "no crawl hole: " + h);
                check(h.getValue(CrawlHoleBlock.FACING) == toward, "hole faces " + h.getValue(CrawlHoleBlock.FACING) + ", not " + toward);
                check(h.getValue(CrawlHoleBlock.PAPER) == paper, "hole papered " + h.getValue(CrawlHoleBlock.PAPER) + " in a wall of " + paper);
                check(FisherMillPortal.Links.get(s).count() == millsBefore + 1, "mill not linked");
                FisherMillGenerator.Mill m = FisherMillGenerator.last;
                check(m != null && FisherMillPortal.millLevel(s).getBlockState(m.innerHole()).is(BackroomsMod.FISHER_MILL_CRAWL_HOLE), "no hole inside the mill");
                check(L0(s).getBlockState(hole.above(6)).is(BackroomsMod.FISHER_MILL_CRAWL_HOLE) == false, "the mill was built in Level 0");
                System.out.println("[backrooms-test] crawl hole at " + hole.toShortString() + " facing " + toward + ", paper " + paper
                        + "; mill " + m.min().toShortString() + ".." + m.max().toShortString() + ", grate " + m.sewerGrate());
            });
            ctx.waitTicks(20);
            settle(ctx, sp);
            shot(ctx, "dimension_crawl_hole_paper" + paper);
            // /backrooms locate finds it
            server.runCommand("execute as @p at @p run backrooms locate");
            server.runOnServer(s -> {
                var f = Teleporters.find(L0(s), player(s).blockPosition(), Teleporters.KINDS.get("crawl_hole"));
                check(!f.isEmpty() && f.get(0).pos().equals(hole), "locate didn't find the crawl hole: " + (f.isEmpty() ? "none" : f.get(0)));
                check(f.get(0).what().contains("into the Fisher Mill"), "locate's crawl hole: " + f.get(0).what());
                System.out.println("[backrooms-test] locate in Level 0: " + f.get(0).what() + " at " + f.get(0).pos().toShortString() + " (" + f.size() + " crawl holes known)");
            });
            // and one in each of the other wallpapers, side by side, for the photo
            server.runOnServer(s -> {
                for (int x = 2996; x <= 3024; x++) for (int z = 3000; z <= 3010; z++)                // a floor to stand on, out in the empty air
                    L0(s).setBlock(new BlockPos(x, 79, z), BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 3);
                for (int i = 0; i < 10; i++) {
                    BlockPos q = new BlockPos(3000 + i * 2, 80, 3000);
                    for (int dx = -1; dx <= 1; dx++) {
                        L0(s).setBlock(q.offset(dx, -1, 0), BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 3);
                        L0(s).setBlock(q.offset(dx, -1, 1), BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 3);
                        L0(s).setBlock(q.offset(dx, 1, 0), BackroomsMod.WALLPAPERS.get(i).defaultBlockState(), 3);
                        L0(s).setBlock(q.offset(dx, 2, 0), BackroomsMod.WALLPAPERS.get(i).defaultBlockState(), 3);
                        if (dx != 0) L0(s).setBlock(q.offset(dx, 0, 0), BackroomsMod.BASEBOARDS.get(i).defaultBlockState(), 3);
                    }
                    L0(s).setBlock(q, BackroomsMod.CRAWL_HOLE.defaultBlockState().setValue(CrawlHoleBlock.FACING, Direction.SOUTH).setValue(CrawlHoleBlock.PAPER, i), 3);
                }
                for (int i = 0; i < 10; i++) {
                    BlockPos q = new BlockPos(3000 + i * 2 + 1, 80, 3000);
                    check(CrawlHoleBlock.paperOf(L0(s), q.west(), Direction.SOUTH) == i, "paperOf misread wallpaper " + i);
                }
            });
            server.runCommand("effect give @p night_vision 30 0 true");
            server.runCommand("execute in backrooms:level0 run tp @p 3009.5 80 3006.5 180 15");
            ctx.waitTicks(30);
            settle(ctx, sp);
            shot(ctx, "dimension_crawl_holes_all_papers");
            tp(server, stand, toward.getOpposite().toYRot());
            ctx.waitTicks(10);

            // crawl in
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                L0(s).getBlockState(hole).useWithoutItem(L0(s), p, new BlockHitResult(Vec3.atCenterOf(hole), toward, hole, false));
                check(p.level().dimension() == BackroomsDims.FISHER_MILL, "crawling in didn't reach the mill: " + p.level().dimension());
                check(p.blockPosition().distManhattan(FisherMillGenerator.last.innerHole()) <= 2, "came out at " + p.blockPosition() + ", hole " + FisherMillGenerator.last.innerHole());
            });
            ctx.waitTicks(60);
            settle(ctx, sp);
            shot(ctx, "dimension_mill_inside");
            server.runCommand("execute as @p at @p run backrooms locate");
            server.runCommand("execute as @p at @p run backrooms locate sewer_grate");
            server.runOnServer(s -> {
                ServerLevel mill = FisherMillPortal.millLevel(s);
                BlockPos at = player(s).blockPosition();
                var holes = Teleporters.find(mill, at, Teleporters.KINDS.get("crawl_hole"));
                check(!holes.isEmpty() && holes.get(0).pos().equals(FisherMillGenerator.last.innerHole()), "locate didn't find the way out: " + (holes.isEmpty() ? "none" : holes.get(0)));
                check(holes.get(0).what().contains("back to Level 0"), "locate's way out: " + holes.get(0).what());
                var grates = Teleporters.find(mill, at, Teleporters.KINDS.get("sewer_grate"));
                check(!grates.isEmpty() && grates.get(0).pos().equals(FisherMillGenerator.last.sewerGrate()), "locate didn't find the sewer grate: " + (grates.isEmpty() ? "none" : grates.get(0)));
                net.lal.backrooms.fisher_mill.FisherMillItems.LOST_COMPASS.use(mill, player(s), net.minecraft.world.InteractionHand.MAIN_HAND);
                System.out.println("[backrooms-test] locate in the mill: " + holes.get(0).what() + "; " + grates.get(0).what() + " " + net.lal.backrooms.potholes.ObeliskItems.describe(at, grates.get(0).pos()));
            });
            // and back out
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                BlockPos in = FisherMillGenerator.last.innerHole();
                ServerLevel mill = FisherMillPortal.millLevel(s);
                mill.getBlockState(in).useWithoutItem(mill, p, new BlockHitResult(Vec3.atCenterOf(in), Direction.EAST, in, false));
                check(p.level().dimension() == BackroomsDims.LEVEL0, "crawling out didn't reach Level 0: " + p.level().dimension());
                check(p.blockPosition().distManhattan(hole.relative(toward)) <= 2, "came out at " + p.blockPosition() + ", hole " + hole);
            });

            // 5. the sewer grate under the flooded basement's water, to the Potholes, and back by the manhole
            BlockPos grate = server.computeOnServer(s -> FisherMillGenerator.last.sewerGrate());
            check(grate != null, "the flooded basement has no sewer grate");
            server.runOnServer(s -> {
                ServerLevel mill = FisherMillPortal.millLevel(s);
                BlockState g = mill.getBlockState(grate);
                check(g.is(BackroomsMod.SEWER_GRATE), "no grate at " + grate + ": " + g);
                check(g.getValue(BlockStateProperties.WATERLOGGED), "the grate isn't under water");
                check(mill.getBlockState(grate.above()).getFluidState().isSource(), "no water over the grate");
            });
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:fisher_mill run tp @p %.1f %d %.1f 0 60", grate.getX() + 0.5, grate.getY() + 1, grate.getZ() - 1.5));
            server.runCommand("effect give @p night_vision 60 0 true");
            server.runCommand("effect give @p water_breathing 60 0 true");
            ctx.waitTicks(60);
            settle(ctx, sp);
            shot(ctx, "dimension_sewer_grate");
            int[] index = new int[1];
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel mill = FisherMillPortal.millLevel(s);
                mill.getBlockState(grate).useWithoutItem(mill, p, new BlockHitResult(Vec3.atCenterOf(grate), Direction.UP, grate, false));
                check(p.level().dimension() == PotholesData.DIMENSION, "the grate didn't go to the Potholes: " + p.level().dimension());
                index[0] = PotholesData.get(s).enteredAt(mill, grate);
                check(index[0] >= 0, "the grate isn't recorded as a way in");
                System.out.println("[backrooms-test] grate -> Potholes " + index[0] + " at " + p.blockPosition().toShortString());
            });
            ctx.waitTicks(60);
            settle(ctx, sp);
            shot(ctx, "dimension_potholes_from_grate");
            server.runCommand("execute as @p at @p run backrooms locate manhole");
            server.runOnServer(s -> {
                ServerLevel ph = s.getLevel(PotholesData.DIMENSION);
                var f = Teleporters.find(ph, player(s).blockPosition(), Teleporters.KINDS.get("manhole"));
                check(!f.isEmpty() && f.get(0).what().contains("out of the Potholes"), "locate didn't find the manhole: " + (f.isEmpty() ? "none" : f.get(0)));
                System.out.println("[backrooms-test] locate in the Potholes: " + f.get(0).what() + " at " + f.get(0).pos().toShortString());
            });
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel ph = s.getLevel(PotholesData.DIMENSION);
                BlockPos exit = PotholesGenerator.exitOf(index[0]);
                BackroomsMod.POTHOLES_MANHOLE.defaultBlockState().useWithoutItem(ph, p, new BlockHitResult(Vec3.atCenterOf(exit), Direction.UP, exit, false));
                check(p.level().dimension() == BackroomsDims.FISHER_MILL, "the manhole didn't go back to the mill: " + p.level().dimension());
                check(p.blockPosition().distManhattan(grate) <= 2, "the manhole came out at " + p.blockPosition() + ", grate " + grate);
            });
            server.runCommand("execute as @p at @p run backrooms exit");
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> player(s).level().dimension()) == Level.OVERWORLD, "exit from the mill didn't go home");
            System.out.println("[backrooms-test] dimensions OK");
        }
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static ServerLevel L0(MinecraftServer s) {
        return s.getLevel(BackroomsDims.LEVEL0);
    }

    private static void tp(TestServerContext server, BlockPos p, float yaw) {
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run tp @p %d.5 %d %d.5 %.1f 0", p.getX(), p.getY(), p.getZ(), yaw));
    }

    /** Waits for the view to fill in (a slow area can take longer than the wait allows; the photo is taken anyway). */
    private static void settle(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            System.out.println("[backrooms-test] chunks still rendering; taking the photo anyway");
            ctx.waitTicks(60);
        }
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
