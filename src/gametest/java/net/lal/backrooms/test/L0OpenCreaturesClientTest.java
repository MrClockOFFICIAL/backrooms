package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.level0.L0Style;

/** [BRIEF 28 Dec, section 5] What Level 0 has must work in Open as well: tests that were there already, over again in a Level 0 that's nothing but Open. */
public class L0OpenCreaturesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        StringBuilder bad = new StringBuilder();
        for (FabricClientGameTest t : new FabricClientGameTest[]{new BacteriaBrainClientTest(), new MomoMindClientTest(), new StillLifeSpawnClientTest(), new Level0StairsClientTest()}) {
            L0Style.force = L0Style.OPEN;
            try {
                t.runTest(ctx);
                System.out.println("[open] " + t.getClass().getSimpleName() + " passes in Open");
            } catch (AssertionError e) {
                System.out.println("[open] " + t.getClass().getSimpleName() + " FAILS in Open: " + e.getMessage());
                bad.append(t.getClass().getSimpleName()).append(": ").append(e.getMessage()).append("; ");
            } finally {
                L0Style.force = null;
            }
        }
        if (!bad.isEmpty()) throw new AssertionError(bad.toString());
    }
}
