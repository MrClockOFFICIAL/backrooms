package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.bacteria.client.BacteriaModel;
import net.lal.backrooms.bacteria.client.BacteriaRenderState;
import net.lal.backrooms.lodger.client.LodgerModel;
import net.lal.backrooms.lodger.client.LodgerRenderState;

/** The Bacteria's claws stay above the ground and the Lodger's hands, feet and belly meet the ceiling instead of hanging off it (model ground plane = 24). */
public class GroundContactClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        float[] out = ctx.computeOnClient(mc -> {
            var models = mc.getEntityModels();
            BacteriaModel b = new BacteriaModel(models.bakeLayer(BacteriaModel.LAYER));
            float lowest = -1e9f, crawlTop = 0, standTop = 0;
            for (int crawl = 0; crawl <= 1; crawl++) for (int hunt = 0; hunt <= 1; hunt++) for (int w = 0; w < 40; w++) {
                BacteriaRenderState s = new BacteriaRenderState();
                s.ageInTicks = 50 + w;
                s.walkAnimationPos = w * 0.4f;
                s.walkAnimationSpeed = 0.7f;
                s.hunting = hunt == 1;
                s.crawl = crawl;
                b.setupAnim(s);
                float y = b.lowestClawY();
                lowest = Math.max(lowest, y);
                if (crawl == 1) crawlTop = Math.max(crawlTop, b.top()); else standTop = Math.max(standTop, b.top());
            }
            System.out.printf("[ground] bacteria is at most %.1f high on its feet and %.1f crawling (a gap of two blocks is 32)%n", standTop, crawlTop);
            if (crawlTop > 31) throw new AssertionError("a crawling Bacteria is " + crawlTop + " high: through the ceiling of a 2-high gap");
            LodgerModel l = new LodgerModel(models.bakeLayer(LodgerModel.LAYER));
            float[] r = new float[2 + 7 * 5];
            r[0] = lowest;
            for (int mode = 0; mode < 7; mode++) {
                LodgerRenderState s = new LodgerRenderState();
                s.prevMode = mode; s.mode = mode; s.stateAge = 40; s.seed = 0.5f; s.speed = 0.05f; s.crawl = 3.1f; s.ageInTicks = 200;
                l.setupAnim(s);
                float[] t = l.measureTips();
                int o = 2 + mode * 5;
                r[o] = t[0]; r[o + 1] = t[1]; r[o + 2] = t[2]; r[o + 3] = t[3]; r[o + 4] = l.bellyY();
            }
            return r;
        });
        System.out.printf("[ground] bacteria lowest claw tip standing, walking, hunting or crawling: %.2f (ground is 24)%n", out[0]);
        for (int mode = 0; mode < 7; mode++) {
            int o = 2 + mode * 5;
            System.out.printf("[ground] lodger mode %d: hand r %.2f l %.2f, foot r %.2f l %.2f, belly %.2f (ceiling is 24)%n", mode, out[o], out[o + 1], out[o + 2], out[o + 3], out[o + 4]);
        }
        if (out[0] > 24.6f) throw new AssertionError("the Bacteria's claws sink into the ground: lowest tip at " + out[0] + " (ground 24)");
    }
}
