package net.lal.backrooms.test;

import java.util.Random;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.level0.L0Style;

/** Every doorway over an edge is really open in the plan, whichever of the sections round it are there already, on every floor. Plans only: nothing is built. */
public class L0EdgeClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        int quiet = 0;
        for (int i = 0; i < 40000; i++) if (net.lal.backrooms.client.Level0Hum.pocket(i % 200 * 7, 64, i / 200 * 7) > .5f) quiet++;
        System.out.println("[edge] near-silent pockets: " + quiet / 400.0 + "% of the floor");
        int wrong = 0, gates = 0, plans = 0;
        long end = System.nanoTime() + 60_000_000_000L;
        Random r = new Random(5);
        while (System.nanoTime() < end) {
            L0Style st = L0Style.values()[plans % 3];
            int k = r.nextInt(4), tx = r.nextInt(4000) - 2000, tz = r.nextInt(4000) - 2000;
            long seed = r.nextInt(50) * 7919L;
            int[] over = {r.nextInt(3), r.nextInt(3), r.nextInt(3), r.nextInt(3)};
            Layout L = L0PlanClientTest.make(seed, st, tx, tz, k, over);
            plans++;
            for (int[] g : L.gates) {
                if (over[g[0]] == 0) continue;
                gates++;
                for (int q = g[1]; q < g[1] + g[2]; q++) {
                    int x = g[0] == 0 ? 0 : g[0] == 1 ? 199 : q, z = g[0] == 2 ? 0 : g[0] == 3 ? 199 : q;
                    if (L.airTop[x][z] >= 2) continue;
                    if (wrong++ < 12) {
                        System.out.println("[edge] shut: " + st + " seed " + seed + " " + tx + "," + tz + " floor " + k + " over " + java.util.Arrays.toString(over) + " gate " + java.util.Arrays.toString(g) + " at " + x + "," + z + " air " + L.airTop[x][z] + " ceil " + L.ceil[x][z]);
                        L0PlanClientTest.bad("doorway shut", L, x, z);
                    }
                    break;
                }
            }
        }
        System.out.println("[edge] " + plans + " plans, " + gates + " doorways over edges, " + wrong + " shut");
        if (wrong > 0) throw new AssertionError(wrong + " of " + gates + " edge doorways are shut");
    }
}
