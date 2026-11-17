package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.PushReaction;

public class WallpaperClientTest implements FabricClientGameTest {
    private static final String WP = "backrooms:level0_wallpaper";
    private static final String CARPET = "backrooms:level0_carpet";
    private static final String STAIRS = "backrooms:level0_carpet_stairs";
    private static final String SLAB = "backrooms:level0_carpet_slab";
    // the outdoor stairs/slab showcase occupies this box
    private static final int SX0 = 60, SX1 = 68, SY0 = -61, SY1 = -56, SZ0 = 0, SZ1 = 7;
    private static final int W = 1600, H = 900;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("weather clear");

            buildLevel0(server);
            buildShowcase(server);

            // ---- indestructibility checks (survival) -------------------------
            server.runCommand("gamemode survival @a");
            ctx.waitTicks(5);
            checkIndestructible(server, new BlockPos(-1, 102, 5), BackroomsMod.LEVEL0_WALLPAPER);
            checkIndestructible(server, new BlockPos(3, 100, 3), BackroomsMod.LEVEL0_CARPET);
            checkIndestructible(server, new BlockPos(62, -60, 2), BackroomsMod.LEVEL0_CARPET_STAIRS);
            checkIndestructible(server, new BlockPos(62, -59, 4), BackroomsMod.LEVEL0_CARPET_SLAB);

            // hide HUD + hand for the scenic shots
            ctx.getInput().pressKey(o -> o.keyToggleGui);

            shot(ctx, server, "01_level0_hallway", "tp @p 1.5 101 1.5 -45 6");
            shot(ctx, server, "02_level0_corridor", "tp @p 13 101 0.5 0 4");
            shot(ctx, server, "03_wall_closeup", "tp @p 8.5 101.6 8.0 180 0");
            shot(ctx, server, "04_level0_maze", "tp @p 23.5 101 23.5 135 6");
            shot(ctx, server, "08_carpet_floor", "tp @p 16.5 101 9.5 160 50");
            shot(ctx, server, "09_stairs_slabs", "tp @p 59.3 -58.6 -1.2 -40 24");
            shot(ctx, server, "10_stairs_slabs_front", "tp @p 64.5 -59 -2.2 0 18");

            // ---- TNT on the carpet, stairs and slabs -------------------------
            int before = countModBlocks(server);
            // stand well clear: a survival player this close would be killed
            server.runCommand("tp @p 64.5 -60 -14 0 10");
            server.runCommand("summon minecraft:tnt 63.5 -59 1.5 {fuse:20}");
            server.runCommand("summon minecraft:tnt 65.5 -58 5.5 {fuse:22}");
            server.runCommand("summon minecraft:tnt 61.5 -58 4.5 {fuse:24}");
            ctx.waitTicks(80);
            int after = countModBlocks(server);
            System.out.println("[backrooms-test] showcase blocks intact after 3 TNT: " + after + "/" + before);
            if (after != before) throw new AssertionError("TNT destroyed carpet/stairs/slab");
            shot(ctx, server, "11_stairs_slabs_after_tnt", "tp @p 59.3 -58.6 -1.2 -40 24");

            // ---- TNT test: blast right against an outdoor wallpaper wall -----
            server.runCommand("fill 40 -60 0 46 -57 0 " + WP);
            ctx.waitTicks(5);
            shot(ctx, server, "05_tnt_before", "tp @p 43.5 -59 -9 0 8");
            for (int x = 41; x <= 45; x += 2) {
                server.runCommand("summon minecraft:tnt " + x + ".5 -60 -0.5 {fuse:20}");
                server.runCommand("summon minecraft:tnt " + x + ".5 -60 1.5 {fuse:24}");
            }
            ctx.waitTicks(80);
            int intact = server.computeOnServer(s -> {
                int n = 0;
                for (int x = 40; x <= 46; x++)
                    for (int y = -60; y <= -57; y++)
                        if (s.overworld().getBlockState(new BlockPos(x, y, 0)).is(BackroomsMod.LEVEL0_WALLPAPER)) n++;
                return n;
            });
            System.out.println("[backrooms-test] wallpaper blocks intact after 6 TNT: " + intact + "/28");
            if (intact != 28) throw new AssertionError("TNT destroyed wallpaper");
            shot(ctx, server, "06_tnt_after", "tp @p 43.5 -59 -9 0 8");

            // ---- survival HUD shot holding the block ------------------------
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            server.runCommand("clear @p");
            server.runCommand("give @p " + WP + " 64");
            server.runCommand("give @p " + CARPET + " 64");
            server.runCommand("give @p " + STAIRS + " 64");
            server.runCommand("give @p " + SLAB + " 64");
            ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
            server.runCommand("tp @p 8.5 101 4.5 180 0");
            ctx.waitTicks(10);
            ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
            ctx.waitTicks(2);
            ctx.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(0));
            ctx.waitTicks(10);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot(opts("07_survival_hud"));
        }
    }

    private static TestScreenshotOptions opts(String name) {
        return TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix()
                .withDestinationDir(Path.of("screenshots"));
    }

    private static void shot(ClientGameTestContext ctx, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server,
                             String name, String tp) {
        server.runCommand(tp);
        ctx.waitTicks(20);
        ctx.takeScreenshot(opts(name));
    }

    private static void checkIndestructible(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server,
                                            BlockPos pos, net.minecraft.world.level.block.Block expected) {
        server.runOnServer(s -> {
            var level = s.overworld();
            var state = level.getBlockState(pos);
            if (!state.is(expected)) throw new AssertionError("expected " + expected + " at " + pos + " but got " + state);
            var player = s.getPlayerList().getPlayers().getFirst();
            float progress = state.getDestroyProgress(player, level, pos);
            System.out.println("[backrooms-test] " + state.getBlock().getDescriptionId()
                    + " destroySpeed=" + state.getDestroySpeed(level, pos)
                    + " survivalMineProgressPerTick=" + progress
                    + " explosionResistance=" + state.getBlock().getExplosionResistance()
                    + " pistonReaction=" + state.getPistonPushReaction());
            if (progress != 0f) throw new AssertionError("survival player can mine " + expected);
            if (state.getPistonPushReaction() != PushReaction.IMMOVEABLE) throw new AssertionError(expected + " is pushable");
        });
    }

    private static int countModBlocks(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server) {
        return server.computeOnServer(s -> {
            int n = 0;
            for (int x = SX0; x <= SX1; x++)
                for (int y = SY0; y <= SY1; y++)
                    for (int z = SZ0; z <= SZ1; z++) {
                        var b = s.overworld().getBlockState(new BlockPos(x, y, z)).getBlock();
                        if (b == BackroomsMod.LEVEL0_CARPET || b == BackroomsMod.LEVEL0_CARPET_STAIRS
                                || b == BackroomsMod.LEVEL0_CARPET_SLAB || b == BackroomsMod.LEVEL0_WALLPAPER) n++;
                    }
            return n;
        });
    }

    /** Outdoors: carpet floor, a two-step carpet staircase up to a slab landing, wallpaper backdrop. */
    private static void buildShowcase(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext s) {
        s.runCommand("fill 60 -61 0 68 -61 6 " + CARPET);
        s.runCommand("fill 60 -60 7 68 -56 7 " + WP);
        // steps rise toward +z (south)
        s.runCommand("fill 62 -60 2 66 -60 2 " + STAIRS + "[facing=south]");
        s.runCommand("fill 62 -60 3 66 -60 6 " + CARPET);
        s.runCommand("fill 62 -59 3 66 -59 3 " + STAIRS + "[facing=south]");
        s.runCommand("fill 62 -59 4 66 -59 6 " + SLAB + "[type=bottom]");
        // side trims: slab edging and corner stairs
        s.runCommand("fill 61 -60 2 61 -60 6 " + SLAB + "[type=bottom]");
        s.runCommand("fill 67 -60 2 67 -60 6 " + SLAB + "[type=top]");
        s.runCommand("setblock 61 -59 3 " + STAIRS + "[facing=east]");
        s.runCommand("setblock 67 -59 3 " + STAIRS + "[facing=west]");
    }

    /** A small Level 0 maze: wallpaper walls, Level 0 carpet, drop ceiling with fluorescent panels. */
    private static void buildLevel0(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext s) {
        int y0 = 100, y1 = 105;
        // shell
        s.runCommand("fill -1 " + y0 + " -1 25 " + y1 + " 25 " + WP + " hollow");
        s.runCommand("fill 0 " + y0 + " 0 24 " + y0 + " 24 " + CARPET);
        s.runCommand("fill 0 " + y1 + " 0 24 " + y1 + " 24 minecraft:smooth_quartz");
        // fluorescent panels on a 4-block grid
        for (int x = 2; x <= 22; x += 4)
            for (int z = 2; z <= 22; z += 4)
                s.runCommand("setblock " + x + " " + y1 + " " + z + " minecraft:sea_lantern");
        // interior walls -> the endless-hallway feel
        int a = y0 + 1, b = y1 - 1;
        String[] walls = {
                "5 %d 5 5 %d 12", "6 %d 5 11 %d 5", "15 %d 0 15 %d 8", "15 %d 11 15 %d 17",
                "5 %d 16 12 %d 16", "9 %d 9 11 %d 11", "19 %d 4 19 %d 13", "19 %d 17 24 %d 17",
                "0 %d 20 3 %d 20", "9 %d 20 9 %d 24", "13 %d 20 20 %d 20"};
        for (String w : walls) s.runCommand("fill " + String.format(w, a, b) + " " + WP);
    }
}
