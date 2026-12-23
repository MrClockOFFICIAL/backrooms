package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.collective.WallflowerEntity;
import net.lal.backrooms.layers.BasementFigure;
import net.lal.backrooms.layers.Layers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The Basement's figure: stands at the far end of a long hall, never moves, and is gone when you walk toward it. */
public class BasementFigureClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("execute as @p at @p run backrooms go basement");
            Trip.arrive(ctx, server);
            ctx.waitTicks(40);
            // carve a hall 45 long to the east of the player, facing it
            int before = BasementFigure.placed;
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                int x0 = p.getBlockX(), z0 = p.getBlockZ();
                for (int d = -2; d <= 46; d++)
                    for (int dz = -1; dz <= 1; dz++) {
                        L.setBlock(new BlockPos(x0 + d, net.lal.backrooms.Strata.BASEMENT_FLOOR, z0 + dz), Blocks.STONE.defaultBlockState(), 3);
                        for (int y = 1; y <= 4; y++) L.setBlock(new BlockPos(x0 + d, net.lal.backrooms.Strata.BASEMENT_FLOOR + y, z0 + dz), Blocks.AIR.defaultBlockState(), 3);
                    }
                p.teleportTo(L, x0 + 0.5, net.lal.backrooms.Strata.BASEMENT_FLOOR + 1, z0 + 0.5, java.util.Set.of(), -90, 0, false);   // yaw -90 looks east
                BasementFigure.tick(L, p, true);
            });
            int stood = BasementFigure.placed - before;
            long figures = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                return L.getEntitiesOfClass(WallflowerEntity.class, s.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(80)).stream().filter(w -> w.form() == WallflowerEntity.AWAKE).count();
            });
            System.out.println("[figure] placed " + stood + ", standing " + figures);
            if (stood != 1 || figures != 1) throw new AssertionError("the figure did not stand: placed " + stood + ", standing " + figures);
            // it never moves
            double[] a = server.computeOnServer(s -> { var w = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0).getEntitiesOfClass(WallflowerEntity.class, s.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(80)).get(0); return new double[]{w.getX(), w.getZ()}; });
            ctx.waitTicks(60);
            double[] b = server.computeOnServer(s -> { var w = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0).getEntitiesOfClass(WallflowerEntity.class, s.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(80)).get(0); return new double[]{w.getX(), w.getZ()}; });
            if (Math.abs(a[0] - b[0]) > 0.01 || Math.abs(a[1] - b[1]) > 0.01) throw new AssertionError("the figure moved");
            // walk toward it: gone
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.teleportTo(L, a[0] - 8, net.lal.backrooms.Strata.BASEMENT_FLOOR + 1, a[1], java.util.Set.of(), -90, 0, false);
                BasementFigure.tick(L, p, false);
            });
            long after = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                return L.getEntitiesOfClass(WallflowerEntity.class, s.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(80)).stream().filter(w -> !w.isRemoved()).count();
            });
            if (after != 0) throw new AssertionError("the figure did not vanish when approached: " + after);
            System.out.println("[figure] vanished when approached");
        }
    }
}
