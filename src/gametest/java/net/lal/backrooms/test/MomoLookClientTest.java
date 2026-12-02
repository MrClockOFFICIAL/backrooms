package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Momo's new look, photographed in a yellow hallway: standing, from the side, her face up close, and mid-hunt. */
public class MomoLookClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.momo.mind.Deception.legacy = true;
        net.lal.backrooms.momo.config.MomoConfig.get().look = "new";
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 18000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            BlockPos a = new BlockPos(800, -60, 800);
            server.runOnServer(s -> {
                var O = s.overworld();
                Block wall = BackroomsMod.WALLPAPERS.get(0);
                for (BlockPos q : BlockPos.betweenClosed(a.offset(-4, -1, -4), a.offset(4, 5, 40))) {
                    int x = q.getX() - a.getX(), y = q.getY() - a.getY();
                    var st = y == -1 ? BackroomsMod.LEVEL0_CARPET.defaultBlockState() : y == 5 ? (q.getZ() % 4 == 0 && x == 0 ? BackroomsMod.LEVEL0_LIGHT : BackroomsMod.LEVEL0_CEILING_TILE).defaultBlockState()
                            : Math.abs(x) >= 3 ? wall.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    O.setBlock(q, st, Block.UPDATE_CLIENTS);
                }
            });
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            server.runCommand(String.format(Locale.ROOT, "tp @p %d %d %d", a.getX(), a.getY(), a.getZ() + 2));
            ctx.waitTicks(20);
            // her apparition (the same model and texture), told to stay put however close the camera comes
            net.lal.backrooms.momo.MomoApparition m = server.computeOnServer(s -> {
                var e = MomoEntities.MOMO_APPARITION.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                e.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 8.5, 180, 0);
                e.bind(s.getPlayerList().getPlayers().getFirst(), 100000, 0);
                e.stays = true;
                e.syncState(MomoState.OBSERVING);
                s.overworld().addFreshEntity(e);
                return e;
            });
            ctx.waitTicks(10);
            System.out.println("[look-test] she's there: " + server.computeOnServer(s -> m.isAlive() && !m.isRemoved()));
            server.runOnServer(s -> { for (int z = 0; z < 16; z += 3) s.overworld().setBlock(a.offset(-2, 3, z), Blocks.LIGHT.defaultBlockState(), Block.UPDATE_ALL); });
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 5.3), m, 0.9, "momo_front");
            shot(ctx, sp, server, new Vec3(a.getX() - 2.3, a.getY(), a.getZ() + 6.4), m, 0.9, "momo_three_quarter");
            shot(ctx, sp, server, new Vec3(a.getX() + 2.4, a.getY(), a.getZ() + 10.6), m, 0.9, "momo_side");
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY() - 0.1, a.getZ() + 6.2), m, 1.3, "momo_face");
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY() - 0.25, a.getZ() + 6.2), m, 1.35, "momo_closeup");
            shot(ctx, sp, server, new Vec3(a.getX() + 2.3, a.getY() - 0.25, a.getZ() + 7.0), m, 1.35, "momo_eye_angle");
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 1.5), m, 1.0, "momo_hallway");
            // and her original look (Alpha and Beta 1.0), the other half of the time
            net.lal.backrooms.momo.config.MomoConfig.get().look = "classic";
            ctx.waitTicks(2);
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 5.3), m, 0.9, "momo_classic_front");
            shot(ctx, sp, server, new Vec3(a.getX() - 2.3, a.getY(), a.getZ() + 6.4), m, 0.9, "momo_classic_three_quarter");
            net.lal.backrooms.momo.config.MomoConfig.get().look = "random";
            int classicCount = server.computeOnServer(s -> {
                int n = 0;
                for (int i = 0; i < 200; i++)
                    if (net.lal.backrooms.momo.client.MomoRenderer.classic(MomoEntities.MOMO_APPARITION.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND))) n++;
                return n;
            });
            System.out.println("[look-test] random looks: " + classicCount + " of 200 classic");
            if (classicCount < 60 || classicCount > 140) throw new AssertionError("her looks aren't half and half: " + classicCount);
            net.lal.backrooms.momo.config.MomoConfig.get().look = "new";
            server.runOnServer(s -> m.syncState(MomoState.HUNTING));
            ctx.waitTicks(6);
            shot(ctx, sp, server, new Vec3(a.getX() + 1.8, a.getY(), a.getZ() + 3.5), m, 0.8, "momo_hunting");
            System.out.println("[look-test] done");
        }
    }

    static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Vec3 eye, net.minecraft.world.entity.Entity m, double h, String name) {
        Vec3 t = m.position().add(0, h, 0);
        double dx = t.x - eye.x, dy = t.y - (eye.y + 1.62), dz = t.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y, eye.z, yaw, pitch));
        ctx.waitTicks(10);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
    }
}
