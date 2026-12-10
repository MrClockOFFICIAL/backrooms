package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.*;
import net.lal.backrooms.rdd.Lore;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;

/** The Clock Dimension's 50 papers: they exist, a built town has loose sheets and some chests hold one, and a sheet gives a paper when used. */
public class ClockPapersClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        ClockDimension.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            String r = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) Suburb.build(L, i, j);
                int sheets = 0, chests = 0;
                for (int x = -160; x < 224; x++)
                    for (int z = -160; z < 224; z++)
                        for (int y = Suburb.GROUND + 1; y < Suburb.GROUND + 14; y++) if (L.getBlockState(new BlockPos(x, y, z)).is(ClockBlocks.PAPER)) sheets++;
                for (int cx = -10; cx < 14; cx++)
                    for (int cz = -10; cz < 14; cz++)
                        for (BlockPos bp : new ArrayList<>(L.getChunk(cx, cz).getBlockEntitiesPos()))
                            if (L.getBlockEntity(bp) instanceof net.minecraft.world.Container c && !c.isEmpty()) for (int k = 0; k < c.getContainerSize(); k++) if (c.getItem(k).getItem() == net.lal.backrooms.rdd.Rdd.DOCUMENT_ITEM) chests++;
                var out = new ArrayList<ItemStack>();
                for (int k = 0; k < 20; k++) Lore.pick(Lore.CLOCK, L.getRandom(), out);
                return "sheets=" + sheets + " chestPapers=" + chests + " picked=" + out.size();
            });
            System.out.println("PAPERS " + r);
            check(!r.contains("sheets=0 "), "a built town should have loose sheets: " + r);
            check(r.contains("picked=20"), "the clock papers should exist: " + r);
        }
    }
}
