package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.level0.L0Style;

/** [BRIEF 28 Dec, section 5] What Level 0 has must work in Open as well: tests that were there already, over again in a Level 0 that's nothing but Open. */
public class L0OpenFeaturesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.level0.L0Config cfg = net.lal.backrooms.level0.L0Config.get();
        double speakers = cfg.openSpeakers;
        cfg.openSpeakers = 1;                                                 // (there are fewer of them in Open on purpose; the test counts on the usual number)
        StringBuilder bad = new StringBuilder();
        for (FabricClientGameTest t : new FabricClientGameTest[]{new LodgerClientTest(), new IntercomClientTest(), new ExitClientTest(), new LayersClientTest()}) {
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
        cfg.openSpeakers = speakers;
        if (!bad.isEmpty()) throw new AssertionError(bad.toString());
    }
}
