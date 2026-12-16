package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.layers.Layers;
import net.lal.backrooms.level0.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** A rotten patch in the Basement's floor gives way when stood on, and you fall into Water Damage. */
public class BasementDropClientTest implements FabricClientGameTest {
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
            server.runCommand("gamemode survival @p");
            server.runCommand("execute as @p at @p run backrooms go basement");
            ctx.waitTicks(40);
            int patches = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Layers.BASEMENT);
                int n = 0;
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++)
                    if (L.getBlockState(new BlockPos(x, Layers.FLOOR_Y, z)).is(WaterBlocks.FLOOR_ROTTEN)) n++;
                return n;
            });
            System.out.println("[drop] rotten blocks in the first Basement section: " + patches + " (0 or a multiple of 9)");
            // force one under the player, whatever the dice said
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(Layers.BASEMENT);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BlockPos at = p.blockPosition().below();
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    BlockPos q = at.offset(dx, 0, dz);
                    if (L.getBlockState(q).is(net.minecraft.world.level.block.Blocks.AIR)) continue;
                    L.setBlock(q, WaterBlocks.FLOOR_ROTTEN.defaultBlockState(), 3);
                }
                p.setShiftKeyDown(false);
            });
            String dim = "";
            for (int i = 0; i < 12 && !dim.equals("backrooms:water_damage"); i++) {
                server.runCommand("execute as @p at @p run tp @p ~0.3 ~ ~");
                ctx.waitTicks(20);
                dim = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().toString());
            }
            String where = server.computeOnServer(s -> { var p = s.getPlayerList().getPlayers().get(0); return p.level().dimension().identifier() + " " + p.blockPosition(); });
            System.out.println("[drop] after standing on rotten floor: " + where);
            if (!dim.equals("backrooms:water_damage")) throw new AssertionError("did not fall into Water Damage: " + where);
        }
    }
}
