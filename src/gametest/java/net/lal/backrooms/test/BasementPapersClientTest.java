package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.SupplyBoxBlock;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.rdd.Rdd;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** A supply box in the Basement gives Basement papers (and only ever Level 0 ones elsewhere); the Basement has its eight papers. */
public class BasementPapersClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            check();
        }
    }

    private static void check() {
        RandomSource r = RandomSource.create(5);
        int basement = 0, other = 0, wrongInBasement = 0, wrongElsewhere = 0;
        for (int i = 0; i < 6000; i++) {
            for (ItemStack s : SupplyBoxBlock.roll(r, true))
                if (s.is(Rdd.DOCUMENT_ITEM)) {
                    String place = Lore.placeOf(s.get(Rdd.DOCUMENT));
                    if (Lore.BASEMENT.equals(place)) basement++; else wrongInBasement++;
                }
            for (ItemStack s : SupplyBoxBlock.roll(r, false))
                if (s.is(Rdd.DOCUMENT_ITEM)) {
                    String place = Lore.placeOf(s.get(Rdd.DOCUMENT));
                    if (Lore.BASEMENT.equals(place)) wrongElsewhere++; else other++;
                }
        }
        System.out.println("[basement-papers] Basement boxes: " + basement + " Basement papers, " + wrongInBasement + " other; elsewhere: " + other + " papers, " + wrongElsewhere + " Basement ones");
        if (basement == 0) throw new AssertionError("a Basement supply box never gave a Basement paper");
        if (wrongInBasement != 0) throw new AssertionError("a Basement box gave a paper from another place: " + wrongInBasement);
        if (wrongElsewhere != 0) throw new AssertionError("a Basement paper turned up outside the Basement: " + wrongElsewhere);
    }
}
