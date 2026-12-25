package net.lal.backrooms.test;

import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pools.FloorBlocks;
import net.lal.backrooms.pools.FloorBlocks.Fall.Part;
import net.lal.backrooms.pools.PoolStyle;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** The six floors' water [23 Dec]: the leak checker finds every kind of leak it is meant to; the waterfall block never flows, spreads or turns to water; nothing drips under a pool. */
public class PoolLeakClientTest implements FabricClientGameTest {
    private static void box(ServerLevel L, int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (BlockPos p : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) L.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState(), tile = PoolStyle.TILE.defaultBlockState(), dark = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            Poolrooms.pauseBuilding = true;
            server.runCommand("gamemode spectator @a");
            server.runCommand("execute in backrooms:poolrooms run tp @p 2010.5 205 2000.5 0 25");
            ctx.waitTicks(40);
            @SuppressWarnings("unchecked")
            Map<BlockPos, FluidState>[] was = new Map[1];
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                // a tall room, a sealed pool on its floor, and a weir high in its far wall
                box(L, 2000, 200, 2000, 2020, 224, 2020, air);
                box(L, 2004, 197, 2008, 2016, 199, 2016, water);
                box(L, 2000, 214, 2017, 2020, 217, 2024, tile);
                box(L, 2008, 217, 2018, 2012, 217, 2022, water);
                for (int x = 2008; x <= 2012; x++) {
                    L.setBlock(new BlockPos(x, 217, 2017), tile, Block.UPDATE_CLIENTS);
                    L.setBlock(new BlockPos(x, 218, 2017), FloorBlocks.fall(Part.FILM), Block.UPDATE_CLIENTS);
                    box(L, x, 200, 2016, x, 217, 2016, FloorBlocks.fall(Part.COLUMN));
                    for (int z = 2014; z <= 2015; z++) L.setBlock(new BlockPos(x, 200, z), FloorBlocks.fall(Part.FOAM), Block.UPDATE_CLIENTS);
                }
                box(L, 2009, 224, 2009, 2011, 224, 2011, PoolStyle.SKY.get(0).defaultBlockState().setValue(PoolStyle.FACE, net.minecraft.core.Direction.DOWN));
                for (int x = 2002; x <= 2018; x += 8) box(L, x, 203, 2020, x, 203, 2020, BackroomsMod.POOL_LIGHT.defaultBlockState());
                new Leaks().scan(L, 1998, 1998, 2030, 2030, 190, 230).check("the sealed pools");
                was[0] = Leaks.remember(L, new BlockPos(1998, 190, 1998), new BlockPos(2024, 230, 2024), true);
            });
            ctx.waitTicks(200);
            server.runOnServer(s -> {
                String c = Leaks.changed(s.getLevel(Poolrooms.KEY), was[0]);
                if (c != null) throw new AssertionError("the waterfall let water out: " + c);
            });
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(30);
            ctx.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of("leak_fall").withSize(854, 480).disableCounterPrefix());
            // one of every kind of leak: the checker finds each
            int before = Poolrooms.dripsStopped;
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                String[] want = {"beside air", "over a block that is not full", "fewer than two solid blocks", "flowing water", "over a block that is not full"};
                for (int k = 0; k < want.length; k++) {
                    String kind = want[k];
                    int x = 2040 + 12 * k, y = 200, z = 2004;
                    box(L, x, y, z, x + 2, y, z + 2, water);
                    switch (k) {
                        case 0 -> L.setBlock(new BlockPos(x + 3, y, z), air, Block.UPDATE_CLIENTS);
                        case 1 -> L.setBlock(new BlockPos(x, y - 1, z), air, Block.UPDATE_CLIENTS);
                        case 2 -> L.setBlock(new BlockPos(x, y - 3, z), air, Block.UPDATE_CLIENTS);
                        case 3 -> L.setBlock(new BlockPos(x, y, z), water.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, 3), Block.UPDATE_CLIENTS);
                        default -> L.setBlock(new BlockPos(x, y - 1, z), PoolStyle.slab(PoolStyle.TILE).defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    Leaks l = new Leaks().scan(L, x - 2, z - 2, x + 6, z + 6, 190, 210);
                    if (l.found.keySet().stream().noneMatch(f -> f.startsWith(kind))) throw new AssertionError("leak " + k + " (" + want[k] + ") was not found: " + l);
                }
                // a pool one thin block over the player's head, which would drip in any other dimension
                box(L, 2004, 207, 2002, 2016, 207, 2006, dark);
                box(L, 2005, 208, 2003, 2015, 208, 2005, water);
                box(L, 2004, 208, 2002, 2016, 208, 2002, dark);
                box(L, 2004, 208, 2006, 2016, 208, 2006, dark);
                for (int x : new int[]{2004, 2016}) box(L, x, 208, 2002, x, 208, 2006, dark);
            });
            ctx.waitTicks(200);
            if (Poolrooms.dripsStopped <= before) throw new AssertionError("no drip was stopped under a thin pool, so the drip blocker did not run");
            System.out.println("[leak] drips stopped: " + (Poolrooms.dripsStopped - before));
        } finally {
            Poolrooms.pauseBuilding = false;
        }
    }
}
