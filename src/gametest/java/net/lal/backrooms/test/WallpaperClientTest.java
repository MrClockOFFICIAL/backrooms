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
    private static final int W = 1600, H = 900;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("weather clear");

            buildLevel0(server);

            // ---- indestructibility checks (survival) -------------------------
            server.runCommand("gamemode survival @a");
            ctx.waitTicks(5);
            BlockPos wall = new BlockPos(0, 102, 5);
            server.runOnServer(s -> {
                var level = s.overworld();
                var state = level.getBlockState(wall);
                if (!state.is(BackroomsMod.LEVEL0_WALLPAPER)) throw new AssertionError("wall missing: " + state);
                var player = s.getPlayerList().getPlayers().getFirst();
                float progress = state.getDestroyProgress(player, level, wall);
                System.out.println("[backrooms-test] destroySpeed=" + state.getDestroySpeed(level, wall)
                        + " survivalMineProgressPerTick=" + progress
                        + " explosionResistance=" + state.getBlock().getExplosionResistance()
                        + " pistonReaction=" + state.getPistonPushReaction());
                if (progress != 0f) throw new AssertionError("survival player can mine it");
                if (state.getPistonPushReaction() != PushReaction.IMMOVEABLE) throw new AssertionError("pushable");
            });

            // hide HUD + hand for the scenic shots
            ctx.getInput().pressKey(o -> o.keyToggleGui);

            shot(ctx, server, "01_level0_hallway", "tp @p 2.5 101 2.5 -40 4");
            shot(ctx, server, "02_level0_corridor", "tp @p 12.5 101 1.6 0 2");
            shot(ctx, server, "03_wall_closeup", "tp @p 8.5 101.6 8.0 180 0");
            shot(ctx, server, "04_exterior", "tp @p -9.5 109 -9.5 -45 22");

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

    /** A small Level 0 maze: wallpaper walls, damp carpet, drop ceiling with fluorescent panels. */
    private static void buildLevel0(net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext s) {
        int y0 = 100, y1 = 105;
        // shell
        s.runCommand("fill -1 " + y0 + " -1 25 " + y1 + " 25 " + WP + " hollow");
        s.runCommand("fill 0 " + y0 + " 0 24 " + y0 + " 24 minecraft:smooth_sandstone");
        s.runCommand("fill 0 " + (y0 + 1) + " 0 24 " + (y0 + 1) + " 24 minecraft:yellow_carpet");
        s.runCommand("fill 0 " + y1 + " 0 24 " + y1 + " 24 minecraft:white_concrete_powder");
        // fluorescent panels on a 4-block grid
        for (int x = 2; x <= 22; x += 4)
            for (int z = 2; z <= 22; z += 4)
                s.runCommand("setblock " + x + " " + y1 + " " + z + " minecraft:sea_lantern");
        // interior walls -> the endless-hallway feel
        int a = y0 + 2, b = y1 - 1;
        String[] walls = {
                "5 %d 5 5 %d 12", "6 %d 5 11 %d 5", "15 %d 0 15 %d 8", "15 %d 11 15 %d 17",
                "5 %d 16 12 %d 16", "9 %d 9 11 %d 11", "19 %d 4 19 %d 13", "19 %d 17 24 %d 17",
                "0 %d 20 3 %d 20", "9 %d 20 9 %d 24", "13 %d 20 20 %d 20"};
        for (String w : walls) s.runCommand("fill " + String.format(w, a, b) + " " + WP);
        // carpet under interior walls is fine; walls start above it
        for (String w : walls) s.runCommand("fill " + String.format(w, y0 + 1, y0 + 1) + " " + WP);
    }
}
