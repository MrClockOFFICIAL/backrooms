package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.level1.halls.Check;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.Region;

/** The Parking Lot's Halls, worked out but not built: thousands of cells, every one of them whole and walkable. */
public class HallsPlanClientTest implements FabricClientGameTest {
    private static Halls.Sector sector(int i, int j) { return switch (Math.floorMod(i * 2 + j, 5)) { case 1 -> Halls.Sector.GILD; case 3 -> Halls.Sector.GOTHIC; default -> Halls.Sector.AQUILA; }; }

    /** Every sector, far more of the rare ones than there are. */
    static Region.Spec plan(long seed, int i, int j) {
        Halls.Sector s = sector(i, j);
        List<Halls.Sector> cells = new ArrayList<>();
        for (int q = 0; q < 9; q++) cells.add(s != Halls.Sector.AQUILA || q % 4 != 1 && q != 3 ? s : q == 3 ? Halls.Sector.GARDEN : q == 1 ? Halls.Sector.OUROBOROS : Halls.Sector.FABLED);
        return new Region.Spec(seed, i, j, s, Collections.nCopies(25, false), List.of(), sector(i - 1, j) == Halls.Sector.GILD, sector(i, j - 1) == Halls.Sector.GILD, cells);
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        List<String> wrong = Collections.synchronizedList(new ArrayList<>());
        var counts = new TreeMap<String, Integer>();
        long[] sum = new long[5];
        int SEEDS = 4, R = 4;                                                       // 4 worlds, 9 x 9 regions, 9 cells each: 2916 cells on 8 floors
        List<int[]> all = new ArrayList<>();
        for (int s = 0; s < SEEDS; s++) for (int i = -R; i <= R; i++) for (int j = -R; j <= R; j++) all.add(new int[]{s, i, j});
        all.parallelStream().forEach(a -> {
            long t = System.nanoTime();
            var spec = plan(1234567L + a[0] * 7919L, a[1], a[2]);
            if (a[0] == SEEDS - 1) {                                                // the last world has bits of old garage all over it
                var r = new java.util.Random(a[1] * 31L + a[2]);
                List<Boolean> old = new ArrayList<>();
                for (int q = 0; q < 25; q++) old.add(r.nextInt(4) == 0);
                spec = new Region.Spec(spec.seed(), a[1], a[2], spec.sector(), old, List.of(), spec.gildWest(), spec.gildNorth(), spec.cells());
            }
            Region g = new Region(spec);
            long planned = System.nanoTime() - t;
            Check k = new Check(g);
            synchronized (counts) {
                sum[0] += planned; sum[1] = Math.max(sum[1], planned); sum[2] += k.floor; sum[3] += k.walked; sum[4] += g.opened;
                g.marks.forEach((n, l) -> counts.merge(n, l.size(), Integer::sum));
                counts.merge("car", g.late.size(), Integer::sum);
            }
            String shaft = net.lal.backrooms.level1.halls.Lifts.blocked(g);
            if (!shaft.isEmpty()) wrong.add("world " + a[0] + ", region " + a[1] + "," + a[2] + ": in the way of a lift: " + shaft);
            for (String w : k.wrong) wrong.add("world " + a[0] + ", region " + a[1] + "," + a[2] + ": " + w);
        });
        System.out.printf("[halls] %d cells: %.0f ms a region (at most %.0f); %d of %d blocks of floor walked to; %d ways opened; %s%n", all.size() * 9, sum[0] / 1e6 / all.size(), sum[1] / 1e6, sum[3], sum[2], sum[4], counts);
        wrong.stream().limit(40).forEach(w -> System.out.println("[halls] " + w));
        if (!wrong.isEmpty()) throw new AssertionError(wrong.size() + " things wrong, first: " + wrong.getFirst());
    }
}
