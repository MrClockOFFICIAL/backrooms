package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.layers.BasementConfig;
import net.lal.backrooms.layers.Layers;
import net.lal.backrooms.level0.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** The stair variants: a way up that skips the Studio is a long stair (where a stretch that long is free), fake stairs are never registered, and the lowest steps up out of Water Damage are wet. */
public class LayerStairsClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        BasementConfig.get().toLevel0 = 1;
        BasementConfig.get().fakeStairs = 1;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("execute as @p at @p run backrooms go basement");
            ctx.waitTicks(40);
            String info = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Layers.BASEMENT);
                var fl = Layers.Data.get(L).flights();
                StringBuilder b = new StringBuilder();
                for (var f : fl) b.append(f.down() ? "D" : "U").append(f.steps()).append(f.toLevel0() ? "(L0) " : " ");
                // stair blocks in the first section outnumber the registered flights' (the fakes are extra)
                int stairBlocks = 0;
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++)
                    for (int y = Layers.FLOOR_Y - 15; y < Layers.FLOOR_Y + 70; y++)
                        if (L.getBlockState(new BlockPos(x, y, z)).is(net.lal.backrooms.BackroomsMod.FISHER_MILL_CONCRETE_STAIRS)) stairBlocks++;
                int registered = 0;
                for (var f : fl) registered += 2 * f.steps();
                return b + "| stair blocks " + stairBlocks + ", registered " + registered;
            });
            System.out.println("[stairs] basement flights: " + info);
            boolean up = info.contains("U") && info.contains("(L0)");
            if (!up) throw new AssertionError("no way up straight to Level 0 with toLevel0 = 1: " + info);
            int blocks = Integer.parseInt(info.replaceAll(".*stair blocks (\\d+),.*", "$1")), reg = Integer.parseInt(info.replaceAll(".*registered (\\d+)$", "$1"));
            if (blocks <= reg) throw new AssertionError("no fake stair was built: " + info);
            // Water Damage: wet steps
            server.runCommand("execute as @p at @p run backrooms go water_damage");
            ctx.waitTicks(40);
            int wet = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Layers.WATER);
                int n = 0;
                for (var f : Layers.Data.get(L).flights()) {
                    var dir = f.dir();
                    var side = dir.getClockWise();
                    for (int k = 1; k <= 3; k++) for (int q = 0; q <= 1; q++)
                        if (L.getBlockState(new BlockPos(f.x() + dir.getStepX() * k + side.getStepX() * q, f.floorY() + k + 1, f.z() + dir.getStepZ() * k + side.getStepZ() * q)).is(WaterBlocks.FILM)) n++;
                }
                return n;
            });
            System.out.println("[stairs] wet step cells in Water Damage: " + wet);
            if (wet == 0) throw new AssertionError("the lowest steps up out of Water Damage are dry");
        }
    }
}
