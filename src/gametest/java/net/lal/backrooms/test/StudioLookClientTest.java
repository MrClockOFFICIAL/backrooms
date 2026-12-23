package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioBlocks;
import net.lal.backrooms.studio.StudioRooms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Studio redesign, step 2: an empty test room of each kind, photographed from about where its reference image was taken; and checks on the new blocks. */
public class StudioLookClientTest implements FabricClientGameTest {
    private static final int OX = 150_000, FY = -200, OZ = 0;

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Studio.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                mc.options.fov().set(70);
            });
            server.runOnServer(s -> {
                ServerLevel L = Studio.level(s);
                StudioRooms r = new StudioRooms(L);
                r.shell(StudioRooms.Kind.CARPET, OX, FY, OZ, 9, 8, 4);
                r.shell(StudioRooms.Kind.ANTENNA, OX + 40, FY, OZ, 20, 26, 7);
                r.partition(OX + 40, FY, OZ + 9, 6, true, 2);
                r.partition(OX + 40, FY, OZ + 16, 5, true, 1);
                r.partition(OX + 54, FY, OZ + 8, 5, true, 1);
                r.partition(OX + 45, FY, OZ + 5, 5, false, 2);
                r.join(OX + 40, FY, OZ, 20, 26);
                r.shell(StudioRooms.Kind.SPEAKER, OX + 80, FY, OZ, 14, 18, 9);
                r.shell(StudioRooms.Kind.LONG, OX + 120, FY, OZ, 13, 64, 7);
                r.shell(StudioRooms.Kind.VHS, OX + 160, FY, OZ, 16, 16, 7);
            });
            shot(ctx, sp, server, "studio2_01_carpet", 4.5, 1, 7.4, 180, -4);
            shot(ctx, sp, server, "studio2_02_antenna", 47.5, 1, 22, 200, 2);
            shot(ctx, sp, server, "studio2_03_speaker", 86.5, 1, 16.5, 180, -8);
            shot(ctx, sp, server, "studio2_04_long", 126.5, 1, 60, 180, -2);
            shot(ctx, sp, server, "studio2_05_vhs", 168, 2.5, 15, 175, 16);
            shot(ctx, sp, server, "studio2_missing_tile", 2.5, 1, 4.5, 160, -50);
            shot(ctx, sp, server, "studio2_window_close", 56.5, 1, 9, 270, 0);
            shot(ctx, sp, server, "studio2_partition_close", 48.5, 2, 13.5, 160, 20);
            String msg = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                BlockPos miss = new BlockPos(OX + 1, FY + 5, OZ + 1);
                check(L.getBlockState(miss).is(StudioBlocks.TILE_MISSING) && L.getBlockState(miss).getLightEmission() == 0, "a missing tile gives light");
                check(!L.getBlockState(miss).propagatesSkylightDown() && L.getBrightness(LightLayer.BLOCK, miss.above()) == 0, "light gets through a missing tile");
                BlockPos p = new BlockPos(OX + 42, FY + 1, OZ + 9);
                var arm = L.getBlockState(p).getShape(L, p, CollisionContext.empty()).bounds();
                check(arm.minX == 0 && arm.maxX == 1 && arm.getZsize() < 0.4, "a partition doesn't join its neighbours: " + arm);
                BlockPos cap = p.above(2);
                check(L.getBlockState(cap).is(StudioBlocks.PARTITION_CAP) && L.getBlockState(cap).getShape(L, cap, CollisionContext.empty()).bounds().maxY == 0.5, "the cap isn't half a block high");
                for (Block b : new Block[]{StudioBlocks.WALL_PLAIN, StudioBlocks.CARPET, StudioBlocks.PARTITION, StudioBlocks.WINDOW_RED, StudioBlocks.GLASS_CONTROL, StudioBlocks.VENT, StudioBlocks.CONDUIT})
                    check(b.defaultBlockState().getDestroySpeed(L, BlockPos.ZERO) < 0, b + " can be broken");
                check(L.getBiome(new BlockPos(OX + 4, FY + 2, OZ + 4)).is(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", "studio")), "the Studio's air isn't grey");
                check(!L.getBiome(new BlockPos(OX + 4, 66, OZ + 4)).is(net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", "studio")), "Level 0's air was changed too");
                int dark = L.getBrightness(LightLayer.BLOCK, new BlockPos(OX + 126, FY + 2, OZ + 1)), lit = L.getBrightness(LightLayer.BLOCK, new BlockPos(OX + 124, FY + 2, OZ + 56));
                check(dark == 0 && lit > 2, "the long hall's far end should be dark (" + dark + ") and its near end not (" + lit + ")");
                return "long hall light " + lit + " near, " + dark + " at the far end; partition " + arm;
            });
            System.out.println("[studio-look] " + msg);
        }
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String name, double x, double y, double z, float yaw, float pitch) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(Studio.level(s), OX + x, FY + y, OZ + z, Set.of(), yaw, pitch, false));
        ctx.waitTicks(60);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1200, 675).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }
}
