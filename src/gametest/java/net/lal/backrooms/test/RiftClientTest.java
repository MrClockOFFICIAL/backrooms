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
import net.lal.backrooms.BackroomsReset;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Noclip;
import net.lal.backrooms.Rifts;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The ways in: a rift (the Electromagnetic Sensitive Block, powered; through it into Level 0 at a twelfth of
 * the distance; back out; a rift built inside, out at twelve times; a fizzle with no room), flickering
 * wallpaper (and noclipping through it into the Parking Lot), a flickering wall in a mineshaft and sand
 * suffocation (both into Level 0), and /backrooms reset.
 */
public class RiftClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Level1.noEvents = true;
        Level1.noSmilers = true;
        Level1.noWorkers = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("time set 13500");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p saturation 99999 5 true");

            // ---- 1. a rift, out in the world: the block, then powered
            final int OX = 1200, OZ = 1200;
            BlockPos em = server.computeOnServer(s -> {
                ServerLevel O = s.overworld();
                O.getChunk(OX >> 4, OZ >> 4);
                int y = O.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, OX, OZ);
                for (int dx = -4; dx <= 4; dx++)                                // a little stone pad to stand on
                    for (int dz = -4; dz <= 4; dz++) {
                        O.setBlockAndUpdate(new BlockPos(OX + dx, y - 1, OZ + dz), Blocks.STONE_BRICKS.defaultBlockState());
                        for (int dy = 0; dy < 5; dy++) O.setBlockAndUpdate(new BlockPos(OX + dx, y + dy, OZ + dz), Blocks.AIR.defaultBlockState());
                    }
                BlockPos q = new BlockPos(OX, y, OZ);
                O.setBlockAndUpdate(q, Rifts.SENSITIVE.defaultBlockState().setValue(Rifts.Sensitive.AXIS, Direction.Axis.X));
                return q;
            });
            look(server, "minecraft:overworld", Vec3.atBottomCenterOf(em).add(0, 0, -4), Vec3.atCenterOf(em));
            shot(ctx, sp, "rift_sensitive_block");
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(em.east(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                ServerLevel O = s.overworld();
                for (int dy = 0; dy < 3; dy++)
                    check(O.getBlockState(em.above(dy)).is(Rifts.RIFT) && O.getBlockState(em.above(dy)).getValue(Rifts.Rift.PART) == dy, "no rift part " + dy);
                check(Rifts.opened == 1, "opened " + Rifts.opened);
                O.setBlockAndUpdate(em.east(), Blocks.AIR.defaultBlockState());
            });
            look(server, "minecraft:overworld", Vec3.atBottomCenterOf(em).add(0, 0, -4), Vec3.atCenterOf(em.above()));
            shot(ctx, sp, "rift_open");
            look(server, "minecraft:overworld", Vec3.atBottomCenterOf(em).add(-2.5, 0, -2.5), Vec3.atCenterOf(em.above()));
            shot(ctx, sp, "rift_open_angle");
            for (int i = 0; i < 8; i++) {                                         // a GIF of it shimmering
                ctx.waitTicks(3);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "rift_gif_%02d", i)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/rift")));
            }

            // ---- 2. through it: Level 0, at a twelfth of the distance
            server.runOnServer(s -> player(s).teleportTo(s.overworld(), em.getX() + 0.5, em.getY(), em.getZ() + 0.5, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(20);
            BlockPos in = server.computeOnServer(s -> {
                ServerPlayer p = player(s);
                check(p.level().dimension() == BackroomsDims.LEVEL0, "the rift didn't go to Level 0: " + p.level().dimension());
                System.out.printf(Locale.ROOT, "[rift-test] into Level 0 at %s (from %d %d: a twelfth is %d %d)%n", p.blockPosition().toShortString(), OX, OZ, OX / 12, OZ / 12);
                check(Math.abs(p.getX() - OX / 12.0) < 90 && Math.abs(p.getZ() - OZ / 12.0) < 90, "not near a twelfth of the way: " + p.blockPosition());
                return p.blockPosition();
            });
            BlockPos riftIn = server.computeOnServer(s -> find(s.getLevel(BackroomsDims.LEVEL0), in, 3, Rifts.RIFT));
            check(riftIn != null, "no rift on the Level 0 side");
            ctx.waitTicks(20);
            look(server, "backrooms:level0", Vec3.atBottomCenterOf(in).add(Vec3.atLowerCornerOf(in.subtract(riftIn))).add(0, 0, 0), Vec3.atCenterOf(riftIn.above()));
            shot(ctx, sp, "rift_level0_side");
            // and back out the same way
            server.runOnServer(s -> {
                ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                BlockPos b = riftIn;
                while (L0.getBlockState(b.below()).is(Rifts.RIFT)) b = b.below();
                player(s).teleportTo(L0, b.getX() + 0.5, b.getY(), b.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
            });
            ctx.waitTicks(80);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD, "the rift didn't lead back out: " + p.level().dimension());
                check(p.blockPosition().distManhattan(em) < 4, "came out at " + p.blockPosition() + ", not by the rift at " + em);
            });

            // ---- 3. a rift built inside Level 0: out at twelve times the distance
            BlockPos inner = server.computeOnServer(s -> {
                ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                BlockPos c = net.lal.backrooms.Level0Dimension.openSpot(L0, Math.floorDiv(in.getX(), BackroomsGenerator.TILE), Math.floorDiv(in.getZ(), BackroomsGenerator.TILE), RandomSource.create(4));
                for (int t = 0; t < 400; t++) {
                    BlockPos q = c.offset(RandomSource.create(t).nextInt(41) - 20, 0, RandomSource.create(t + 999).nextInt(41) - 20);
                    if (L0.getBlockState(q).isAir() && L0.getBlockState(q.above()).isAir() && L0.getBlockState(q.above(2)).isAir() && L0.getBlockState(q.east()).isAir()
                            && L0.getBlockState(q.north()).isAir() && L0.getBlockState(q.below()).isFaceSturdy(L0, q.below(), Direction.UP) && q.distManhattan(riftIn) > 6) {
                        L0.setBlockAndUpdate(q, Rifts.SENSITIVE.defaultBlockState());
                        L0.setBlockAndUpdate(q.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                        return q;
                    }
                }
                return null;
            });
            check(inner != null, "nowhere in Level 0 for a rift");
            check(server.computeOnServer(s -> s.getLevel(BackroomsDims.LEVEL0).getBlockState(inner).is(Rifts.RIFT)), "the rift inside didn't open");
            server.runOnServer(s -> player(s).teleportTo(s.getLevel(BackroomsDims.LEVEL0), inner.getX() + 0.5, inner.getY(), inner.getZ() + 0.5, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(80);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD, "the inside rift didn't lead out");
                System.out.printf(Locale.ROOT, "[rift-test] out from %s in Level 0 to %s (twelve times is %d %d)%n", inner.toShortString(), p.blockPosition().toShortString(), inner.getX() * 12, inner.getZ() * 12);
                check(Math.abs(p.getX() - inner.getX() * 12) < 16 && Math.abs(p.getZ() - inner.getZ() * 12) < 16, "not twelve times as far");
            });
            BlockPos outRift = server.computeOnServer(s -> find(s.overworld(), player(s).blockPosition(), 3, Rifts.RIFT));
            if (outRift != null) {
                BlockPos me = server.computeOnServer(s -> player(s).blockPosition());
                Vec3 back = Vec3.atBottomCenterOf(me).add(Vec3.atLowerCornerOf(me.subtract(outRift)).multiply(2, 0, 2));
                look(server, "minecraft:overworld", back, Vec3.atCenterOf(outRift.above()));
            }
            shot(ctx, sp, "rift_out_in_the_world");
            // no room: it fizzles
            server.runOnServer(s -> {
                ServerLevel O = s.overworld();
                O.setBlockAndUpdate(em.offset(3, 0, 0), Rifts.SENSITIVE.defaultBlockState());
                O.setBlockAndUpdate(em.offset(3, 1, 0), Blocks.STONE.defaultBlockState());
                O.setBlockAndUpdate(em.offset(4, 0, 0), Blocks.REDSTONE_BLOCK.defaultBlockState());
                check(Rifts.fizzled >= 1 && O.getBlockState(em.offset(3, 0, 0)).is(Rifts.SENSITIVE), "it opened with no room");
            });

            // ---- 4. flickering wallpaper, and noclipping through it into the Parking Lot
            BackroomsGenerator.FLICKER_RARITY = 1;
            BlockPos fl = server.computeOnServer(s -> {
                for (int t = 0; t < 6; t++) {
                    BackroomsGenerator.Layout L = BackroomsGenerator.generate(s.getLevel(BackroomsDims.LEVEL0), new BlockPos(6000 + t * 400, 65, 6000), RandomSource.create(31 + t), false);
                    if (L != null && L.flicker != null) return L.flicker;
                }
                return null;
            });
            BackroomsGenerator.FLICKER_RARITY = 6;
            check(fl != null, "no flickering wallpaper, even at 1 in 1");
            Direction out = server.computeOnServer(s -> {
                ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                for (Direction d : Direction.Plane.HORIZONTAL) if (L0.getBlockState(fl.relative(d)).isAir() && L0.getBlockState(fl.relative(d).above()).isAir()) return d;
                return Direction.NORTH;
            });
            Vec3 front = Vec3.atBottomCenterOf(fl.relative(out, 3));
            look(server, "backrooms:level0", front, Vec3.atCenterOf(fl.above()));
            ctx.waitTicks(30);
            for (int i = 0; i < 12; i++) {
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "flicker_gif_%02d", i)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/rift")));
            }
            server.runOnServer(s -> player(s).teleportTo(s.getLevel(BackroomsDims.LEVEL0), fl.getX() + 0.5, fl.getY(), fl.getZ() + 0.5, java.util.Set.of(), out.getOpposite().toYRot(), 0, false));
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> player(s).level().dimension() == Level1.KEY), "walking into the flickering wallpaper didn't noclip into the Parking Lot");
            check(Noclip.noclipped == 1, "noclipped " + Noclip.noclipped);
            shot(ctx, sp, "flicker_arrived_parking_lot");

            // ---- 4a. a crawl hole like the ones Level 0 was built with before there were torn walls: its mill is only built when someone crawls in
            BlockPos hole = server.computeOnServer(s -> {
                for (int t = 0; t < 6; t++) {
                    BackroomsGenerator.Layout L = BackroomsGenerator.generate(s.getLevel(BackroomsDims.LEVEL0), new BlockPos(-6000 - t * 400, 65, 6000), RandomSource.create(77 + t), false);
                    BlockPos q = L == null ? null : BackroomsGenerator.placeCrawlHole(s.getLevel(BackroomsDims.LEVEL0), L.origin, BackroomsGenerator.SIZE, L.origin.getY() + 1, new java.util.Random(5), 2);
                    if (q != null) return q;
                }
                return null;
            });
            check(hole != null, "no crawl hole in Level 0, even at 1 in 1");
            int millsBefore = server.computeOnServer(s -> net.lal.backrooms.fisher_mill.FisherMillPortal.Links.get(s).count());
            Direction hOut = server.computeOnServer(s -> s.getLevel(BackroomsDims.LEVEL0).getBlockState(hole).getValue(net.lal.backrooms.fisher_mill.CrawlHoleBlock.FACING));
            look(server, "backrooms:level0", Vec3.atBottomCenterOf(hole.relative(hOut, 3)), Vec3.atCenterOf(hole));
            shot(ctx, sp, "crawl_hole_level0");
            check(server.computeOnServer(s -> net.lal.backrooms.fisher_mill.FisherMillPortal.crawl(s.getLevel(BackroomsDims.LEVEL0), player(s), hole)), "couldn't crawl through Level 0's crawl hole");
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.FISHER_MILL), "the crawl hole didn't lead into the Fisher Mill");
            check(server.computeOnServer(s -> net.lal.backrooms.fisher_mill.FisherMillPortal.Links.get(s).count()) == millsBefore + 1, "no mill was built for the hole");
            shot(ctx, sp, "crawl_hole_arrived_mill");
            // the mill is dark: away from its few bulbs and lamps you see next to nothing
            check(server.computeOnServer(s -> {
                ServerPlayer pl = player(s);
                ServerLevel M = (ServerLevel) pl.level();
                BlockPos b = pl.blockPosition();
                for (int dx = 24; dx < 60; dx++) {
                    BlockPos q = b.offset(dx, 0, 0);
                    if (M.getBlockState(q).isAir() && M.getBlockState(q.above()).isAir() && !M.getBlockState(q.below()).isAir()
                            && M.getBlockState(q.offset(6, 1, 0)).isAir()) {
                        pl.teleportTo(M, q.getX() + 0.5, q.getY(), q.getZ() + 0.5, java.util.Set.of(), -90, 0, false);
                        return true;
                    }
                }
                return false;
            }), "nowhere open in the mill to stand");
            ctx.waitTicks(60);
            java.nio.file.Path dark = ctx.takeScreenshot(TestScreenshotOptions.of("fisher_mill_dark").withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/rift")));
            double luma = meanLuma(dark);
            System.out.printf(Locale.ROOT, "[rift-test] the Fisher Mill's mean brightness away from the bulbs: %.1f / 255%n", luma);
            check(luma < 30, "the Fisher Mill isn't dark: mean brightness " + luma);

            // ---- 4b. out in the world: a flickering wall in a mineshaft, and slipping through when buried in sand
            final int MX = 2400, MZ = 2400, MY = 30;
            BlockPos wall = server.computeOnServer(s -> {
                ServerLevel O = s.overworld();
                var chunk = O.getChunk(MX >> 4, MZ >> 4);
                int x0 = (MX >> 4) << 4, z0 = (MZ >> 4) << 4, zc = z0 + 8;
                for (int x = x0; x < x0 + 16; x++)
                    for (int z = z0; z < z0 + 16; z++)
                        for (int y = MY - 1; y <= MY + 4; y++)
                            O.setBlock(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int x = x0 + 1; x < x0 + 15; x++)
                    for (int z = zc - 1; z <= zc + 1; z++)
                        for (int y = MY; y <= MY + 2; y++) O.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int x = x0 + 3; x < x0 + 14; x += 5) {          // supports: fence posts each side, a plank beam over
                    O.setBlock(new BlockPos(x, MY, zc - 1), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    O.setBlock(new BlockPos(x, MY + 1, zc - 1), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    O.setBlock(new BlockPos(x, MY, zc + 1), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    O.setBlock(new BlockPos(x, MY + 1, zc + 1), Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    for (int z = zc - 1; z <= zc + 1; z++) O.setBlock(new BlockPos(x, MY + 2, z), Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                O.setBlock(new BlockPos(x0 + 7, MY + 2, zc), Blocks.TORCH.defaultBlockState(), Block.UPDATE_CLIENTS);
                return Noclip.placeInMineshaft(O, chunk);
            });
            check(wall != null && Noclip.mineshaftWalls == 1, "no flickering wall in the mineshaft corridor");
            check(server.computeOnServer(s -> s.overworld().getBlockState(wall).is(Noclip.FLICKER) && s.overworld().getBlockState(wall.above()).is(Noclip.FLICKER)), "the mineshaft wall isn't two high");
            Direction mOut = server.computeOnServer(s -> {
                for (Direction d : Direction.Plane.HORIZONTAL) if (s.overworld().getBlockState(wall.relative(d)).isAir()) return d;
                return Direction.NORTH;
            });
            look(server, "minecraft:overworld", Vec3.atBottomCenterOf(wall.relative(mOut, 2)), Vec3.atCenterOf(wall.above()));
            ctx.waitTicks(30);
            for (int i = 0; i < 12; i++) {
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "mineshaft_gif_%02d", i)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/rift")));
            }
            int before = Noclip.noclipped;
            server.runOnServer(s -> player(s).teleportTo(s.overworld(), wall.getX() + 0.5, wall.getY(), wall.getZ() + 0.5, java.util.Set.of(), mOut.getOpposite().toYRot(), 0, false));
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0), "walking into the mineshaft's flickering wall didn't take you into Level 0");
            check(Noclip.noclipped == before + 1, "noclipped " + Noclip.noclipped);
            check(server.computeOnServer(s -> Math.abs(player(s).getX() - MX / 12.0) < 40 && Math.abs(player(s).getZ() - MZ / 12.0) < 40), "came out far from x/12, z/12");
            shot(ctx, sp, "mineshaft_arrived_level0");

            Noclip.SUFFOCATION_CHANCE = 1f;
            final int SX = -3600, SZ = 1800;
            server.runCommand("gamemode survival @a");
            BlockPos buried = server.computeOnServer(s -> {
                ServerLevel O = s.overworld();
                O.getChunk(SX >> 4, SZ >> 4);
                int y = O.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, SX, SZ);
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++)
                        for (int dy = 0; dy <= 3; dy++) O.setBlock(new BlockPos(SX + dx, y + dy, SZ + dz), (dy == 0 ? Blocks.STONE : Blocks.SAND).defaultBlockState(), Block.UPDATE_CLIENTS);
                player(s).teleportTo(O, SX + 0.5, y + 1, SZ + 0.5, java.util.Set.of(), 0, 0, false);
                return new BlockPos(SX, y + 1, SZ);
            });
            for (int t = 0; t < 10 && server.computeOnServer(s -> player(s).level().dimension() != BackroomsDims.LEVEL0); t++) ctx.waitTicks(10);
            check(server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0), "suffocating in sand didn't slip you through into Level 0");
            check(Noclip.noclipped == before + 2, "noclipped " + Noclip.noclipped);
            server.runCommand("gamemode creative @a");
            Noclip.SUFFOCATION_CHANCE = 1 / 3f;
            shot(ctx, sp, "sand_arrived_level0");
            System.out.println("[rift-test] mineshaft wall at " + wall + ", buried at " + buried + ", both into Level 0");

            // ---- 5. /backrooms reset
            server.runOnServer(s -> System.out.println("[rift-test] before the reset: " + BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).count() + " Level 0 sections"));
            server.runCommand("backrooms reset confirm");
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> !BackroomsDims.isBackrooms(player(s).level())), "the reset didn't send the player out");
            for (int t = 0; t < 40 && server.computeOnServer(s -> BackroomsReset.busy); t++) ctx.waitTicks(20);
            check(!server.computeOnServer(s -> BackroomsReset.busy), "the reset never finished");
            System.out.println("[rift-test] the reset wiped " + BackroomsReset.lastWiped + " chunks");
            check(BackroomsReset.lastWiped > 50, "the reset only wiped " + BackroomsReset.lastWiped + " chunks");
            server.runOnServer(s -> {
                ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                check(BackroomsTiles.get(L0).count() == 0, "Level 0's sections are still on record: " + BackroomsTiles.get(L0).count());
                L0.getChunk(fl);
                check(L0.getBlockState(fl).isAir(), "the old flickering wallpaper is still there: " + L0.getBlockState(fl));
                check(Rifts.Links.get(s).count() == 0, "the rifts' links are still there");
            });
            server.runCommand("execute as @p run backrooms go level0");
            Trip.arrive(ctx, server);
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> player(s).level().dimension() == BackroomsDims.LEVEL0), "couldn't go back in after the reset");
            check(server.computeOnServer(s -> BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).count() >= 1), "Level 0 wasn't rebuilt");
            shot(ctx, sp, "after_reset_level0");
            System.out.println("[rift-test] all done");
        }
    }

    /** Mean brightness (0-255) of the middle of a screenshot, above the hotbar. */
    private static double meanLuma(java.nio.file.Path png) {
        try {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(png.toFile());
            double sum = 0;
            int n = 0;
            for (int y = img.getHeight() / 10; y < img.getHeight() * 7 / 10; y += 2)
                for (int x = img.getWidth() / 10; x < img.getWidth() * 9 / 10; x += 2) {
                    int rgb = img.getRGB(x, y);
                    sum += 0.299 * ((rgb >> 16) & 255) + 0.587 * ((rgb >> 8) & 255) + 0.114 * (rgb & 255);
                    n++;
                }
            return sum / n;
        } catch (java.io.IOException e) {
            throw new AssertionError("couldn't read " + png, e);
        }
    }

    private static BlockPos find(ServerLevel L, BlockPos c, int r, Block b) {
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 3, r))) if (L.getBlockState(q).is(b)) return q.immutable();
        return null;
    }

    private static void look(TestServerContext server, String dim, Vec3 eye, Vec3 at) {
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
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/rift")));
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
