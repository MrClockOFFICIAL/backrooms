package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.clock.TownCheck;

/** The whole clock town, drawn and gone over on several seeds: nothing impossible, nothing out of reach, no building that lets the sky in, none you can't go into, and no window you can't see through. */
public class TownLayoutClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        String seeds = System.getenv("CLOCK_SEEDS");
        int wrong = 0;
        for (String q : (seeds == null || seeds.isEmpty() ? "1234,7,-99" : seeds).split(",")) {
            long t = System.nanoTime();
            TownCheck.Report r = TownCheck.run(Long.parseLong(q));
            System.out.println("[town] seed " + q + ": " + r.marks + " places, " + r.drawn + " kinds of block, " + (System.nanoTime() - t) / 1000000 + " ms; broken " + r.broken.size() + ", out of reach " + r.unreached.size() + ", leaking " + r.leaks.size() + ", not to be entered " + r.closed.size() + ", windows blocked " + r.blind.size());
            System.out.println("[town] " + r.counts);
            var by = new java.util.TreeMap<String, Integer>();
            for (var list : java.util.List.of(r.broken, r.closed, r.blind, r.unreached, r.leaks)) {
                by.clear();
                for (String s : list) by.merge(s.replaceAll("[# ].*", ""), 1, Integer::sum);
                System.out.println("[town]   by type " + by);
                var said = new java.util.HashMap<String, Integer>();
                for (String s : list) if (said.merge(s.replaceAll("[# ].*", ""), 1, Integer::sum) <= 3) System.out.println("[town]   " + s);
            }
            wrong += r.broken.size() + r.closed.size() + r.blind.size() + r.unreached.size() + r.leaks.size();
        }
        // and the glass itself lets you see: most of every pane is nearly clear
        for (String n : new String[]{"sash_pane", "steel_window", "shop_window"}) try (var in = TownLayoutClientTest.class.getResourceAsStream("/assets/backrooms/textures/block/town_" + n + ".png")) {
            var i = javax.imageio.ImageIO.read(in);
            int clear = 0;
            for (int x = 0; x < i.getWidth(); x++) for (int y = 0; y < i.getHeight(); y++) if ((i.getRGB(x, y) >>> 24) < 64) clear++;
            if (clear * 10 < i.getWidth() * i.getHeight() * 6) throw new AssertionError(n + " can't be seen through");
        } catch (java.io.IOException e) { throw new AssertionError(e); }
        if (wrong > 0) throw new AssertionError(wrong + " things wrong with the town");
    }
}
