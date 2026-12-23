package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.layers.Layers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** The Basement's workshops (crafting table, grindstone, anvil) and storage closets (barrels, a supply box) are set against its walls. */
public class BasementFurnishClientTest implements FabricClientGameTest {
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
            server.runCommand("execute as @p at @p run backrooms go basement");
            Trip.arrive(ctx, server);
            ctx.waitTicks(40);
            int[] n = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                int[] c = new int[4];
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++) {
                    var b = L.getBlockState(new BlockPos(x, net.lal.backrooms.Strata.BASEMENT_FLOOR + 1, z));
                    if (b.is(Blocks.ANVIL)) c[0]++;
                    else if (b.is(Blocks.GRINDSTONE)) c[1]++;
                    else if (b.is(Blocks.BARREL)) c[2]++;
                    else if (b.is(BackroomsMod.SUPPLY_BOX)) c[3]++;
                }
                return c;
            });
            System.out.println("[furnish] anvils " + n[0] + ", grindstones " + n[1] + ", barrels " + n[2] + ", supply boxes " + n[3]);
            if (n[0] == 0 || n[1] == 0) throw new AssertionError("no workshop was built: anvils " + n[0] + ", grindstones " + n[1]);
            if (n[2] < 2) throw new AssertionError("no storage closet was built: barrels " + n[2]);
        }
    }
}
