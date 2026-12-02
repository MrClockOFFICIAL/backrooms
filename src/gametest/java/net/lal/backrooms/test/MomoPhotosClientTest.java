package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.CollectiveBlocks;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.lal.backrooms.fisher_mill.MomoDen;
import net.lal.backrooms.fisher_mill.MomolingEntity;
import net.lal.backrooms.momo.MomoEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Her pictures and her den: robbing the den sets her young on you at once, but she comes when she likes (5 s to 3 min);
 * the framed photographs in the Collective's tunnels (all six, and one actually placed by the builder); striking one (or one of
 * the Fisher Mill's printed pictures) makes her cry out and come; and her cries, far off in the Collective.
 */
public class MomoPhotosClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");

            // ---- 1. the den: her young at once, her later (5 seconds to 3 minutes; different every time)
            BlockPos den = new BlockPos(600, -60, 600);
            server.runCommand("tp @p 600 -60 596");
            ctx.waitTicks(20);
            long[] got = server.computeOnServer(s -> {
                ServerLevel O = s.overworld();
                MomolingEntity m = (MomolingEntity) MomoEntities.MOMOLING.create(O, EntitySpawnReason.COMMAND);
                m.snapTo(den.getX() + 3.5, den.getY(), den.getZ() + 0.5, 0, 0);
                O.addFreshEntity(m);
                long now = O.getGameTime();
                MomoDen.disturbed(O, player(s), den);
                return new long[]{m.isAngry() ? 1 : 0, MomoDen.dueFor(player(s).getUUID()) - now};
            });
            check(got[0] == 1, "the momolings weren't angry at once");
            check(got[1] >= MomoDen.MIN_WAIT && got[1] <= MomoDen.MAX_WAIT, "she's due at a wrong time: " + got[1] + " ticks");
            int momo = server.computeOnServer(s -> s.overworld().getEntities(MomoEntities.MOMO, e -> true).size());
            check(momo == 0 || got[1] < 20, "she came straight away");
            System.out.println("[photo-test] den robbed: momolings angry at once, she comes in " + got[1] / 20.0 + " s");
            // and the waits differ
            java.util.Set<Long> waits = new java.util.HashSet<>();
            for (int i = 0; i < 6; i++) waits.add(server.computeOnServer(s -> {
                MomoDen.clear();
                long now = s.overworld().getGameTime();
                MomoDen.provoke(s.overworld(), player(s), den);
                return MomoDen.dueFor(player(s).getUUID()) - now;
            }));
            check(waits.size() >= 4, "her wait isn't random: " + waits);
            server.runOnServer(s -> MomoDen.clear());

            // ---- 2. all six photographs, side by side on a wall
            BlockPos wall = new BlockPos(620, -60, 620);
            server.runCommand("tp @p 620 -60 614");
            ctx.waitTicks(20);
            server.runOnServer(s -> {
                ServerLevel O = s.overworld();
                for (int x = -1; x <= 12; x++) for (int y = 0; y <= 3; y++) O.setBlock(wall.offset(x, y, 0), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_ALL);
                for (int k = 0; k < 6; k++) O.setBlock(wall.offset(k * 2, 1, -1), CollectiveBlocks.MOMO_PHOTO.defaultBlockState()
                        .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(CollectiveBlocks.PHOTO, k), Block.UPDATE_ALL);
                O.setBlock(wall.offset(5, 3, -3), Blocks.GLOWSTONE.defaultBlockState(), Block.UPDATE_ALL);
            });
            look(ctx, server, new Vec3(wall.getX() + 5.5, wall.getY(), wall.getZ() - 6.5), new Vec3(wall.getX() + 5.5, wall.getY() + 1.5, wall.getZ()));
            shot(ctx, sp, "momo_photos_all");
            look(ctx, server, new Vec3(wall.getX() + 10.5, wall.getY(), wall.getZ() - 2.5), new Vec3(wall.getX() + 10.5, wall.getY() + 1.5, wall.getZ()));
            shot(ctx, sp, "momo_photo_tongue");

            // ---- 3. striking a photograph (and the Mill's printed picture): a cry, and she will come
            for (Block b : new Block[]{CollectiveBlocks.MOMO_PHOTO, BackroomsMod.MOMO_POSTER}) {
                long due = server.computeOnServer(s -> {
                    MomoDen.clear();
                    ServerLevel O = s.overworld();
                    BlockPos at = wall.offset(0, 1, -1);
                    BlockState st = b == CollectiveBlocks.MOMO_PHOTO ? O.getBlockState(at)
                            : BackroomsMod.MOMO_POSTER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH);
                    if (b != CollectiveBlocks.MOMO_PHOTO) O.setBlock(at.offset(2, 2, 0), st, Block.UPDATE_ALL);
                    BlockPos hit = b == CollectiveBlocks.MOMO_PHOTO ? at : at.offset(2, 2, 0);
                    long now = O.getGameTime();
                    O.getBlockState(hit).attack(O, hit, player(s));
                    return MomoDen.dueFor(player(s).getUUID()) - now;
                });
                check(due >= MomoDen.MIN_WAIT && due <= MomoDen.MAX_WAIT, "striking " + b + " didn't bring her: " + due);
                System.out.println("[photo-test] struck " + b.getName().getString() + ": she comes in " + due / 20.0 + " s");
            }
            server.runOnServer(s -> MomoDen.clear());

            // ---- 4. the Collective: photographs in the tunnels, and her cries far off
            int placed = server.computeOnServer(s -> {
                ServerLevel L = Collective.level(s);
                CollectiveBuilder.forcePhotos = true;
                int before = CollectiveBuilder.photosPlaced;
                for (int i = 40; i < 43; i++) for (int j = 40; j < 43; j++) Collective.ensure(L, i, j);
                CollectiveBuilder.forcePhotos = false;
                return CollectiveBuilder.photosPlaced - before;
            });
            check(placed >= 5, "few photographs placed in the tunnels: " + placed);
            BlockPos photo = server.computeOnServer(s -> {
                ServerLevel L = Collective.level(s);
                for (BlockPos q : BlockPos.betweenClosed(new BlockPos(41 * 32, CollectiveBuilder.UNDER + 2, 41 * 32), new BlockPos(42 * 32 - 1, CollectiveBuilder.UNDER + 2, 42 * 32 - 1)))
                    if (L.getBlockState(q).is(CollectiveBlocks.MOMO_PHOTO)) return q.immutable();
                return null;
            });
            check(photo != null, "no photograph in the middle cell");
            Direction f = server.computeOnServer(s -> Collective.level(s).getBlockState(photo).getValue(HorizontalDirectionalBlock.FACING));
            Vec3 eye = Vec3.atBottomCenterOf(photo.relative(f, 3)).add(0, -1, 0);
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f", eye.x, eye.y, eye.z));
            ctx.waitTicks(20);
            look(ctx, server, eye, Vec3.atCenterOf(photo), "backrooms:collective");
            server.runCommand("execute in backrooms:collective run setblock " + (photo.getX() + f.getStepX()) + " " + (photo.getY() + 1) + " " + (photo.getZ() + f.getStepZ()) + " light[level=12]");
            ctx.waitTicks(10);
            shot(ctx, sp, "momo_photo_in_the_tunnels");
            int cries = Collective.cries;
            Collective.cryNow = true;
            ctx.waitTicks(5);
            check(Collective.cries > cries, "no cry in the Collective");
            // the crying: never the same recording twice running, all of them (and her old wail) turn up, mostly from out of sight
            int[] mix = server.computeOnServer(s -> {
                ServerPlayer pl = player(s);
                java.util.Set<net.minecraft.sounds.SoundEvent> seen = new java.util.HashSet<>();
                int repeats = 0, hidden = 0;
                net.minecraft.sounds.SoundEvent prev = null;
                for (int i = 0; i < 80; i++) {
                    net.lal.backrooms.momo.sound.Crying.farOff(Collective.level(s), pl);
                    var now = net.lal.backrooms.momo.sound.Crying.lastPlayed;
                    if (now == prev) repeats++;
                    if (net.lal.backrooms.momo.sound.Crying.lastHidden) hidden++;
                    seen.add(now);
                    prev = now;
                }
                return new int[]{seen.size(), repeats, hidden};
            });
            System.out.println("[photo-test] crying: " + mix[0] + " different sounds in 80, " + mix[1] + " repeats, " + mix[2] + " from out of sight");
            check(mix[0] == 7, "not every crying recording (and the old wail) turned up: " + mix[0]);
            check(mix[1] == 0, "the same crying twice running");
            check(mix[2] >= 60, "the crying came from where it could be seen too often: " + mix[2] + " of 80 hidden");
            System.out.println("[photo-test] " + placed + " photographs in 9 tunnel cells (forced); a cry heard far off");
            System.out.println("[photo-test] all good");
        }
    }

    static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    static void look(ClientGameTestContext ctx, TestServerContext server, Vec3 at, Vec3 target) {
        look(ctx, server, at, target, "minecraft:overworld");
    }

    static void look(ClientGameTestContext ctx, TestServerContext server, Vec3 at, Vec3 target, String dim) {
        double dx = target.x - at.x, dy = target.y - (at.y + 1.62), dz = target.z - at.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.2f %.2f %.2f %.1f %.1f", dim, at.x, at.y, at.z, yaw, pitch));
        ctx.waitTicks(15);
    }

    static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/photos")));
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
