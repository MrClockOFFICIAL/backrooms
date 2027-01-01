package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.level1.halls.Drift;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.Region;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** How much of the Halls the trick can be done in: from places all over them, looking along the grid as walkers do, in how many is there a move that wouldn't show; and what gave it away in the rest. */
public class DriftRateClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext c) {
        Map<Long, Region> made = new ConcurrentHashMap<>();
        long seed = 1234567L;
        List<long[]> all = new ArrayList<>();
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) all.add(new long[]{i, j});
        all.parallelStream().forEach(a -> made.put(a[0] * 100 + a[1], new Region(spec(seed, (int) a[0], (int) a[1]))));
        Drift.There there = new Drift.There() {
            @Override
            public BlockState at(int x, int y, int z) { Region g = made.get(Math.floorDiv(x, Halls.SIZE) * 100L + Math.floorDiv(z, Halls.SIZE)); return g == null ? null : g.get(x, y, z); }
            @Override
            public int light(int x, int y, int z) { return 0; }
        };
        List<Integer> tries = new ArrayList<>();
        for (int t = 0; t < 1500; t++) tries.add(t);
        Map<String, Integer> by = Collections.synchronizedMap(new TreeMap<>()), gave = Collections.synchronizedMap(new TreeMap<>()), why = Collections.synchronizedMap(new TreeMap<>());
        tries.parallelStream().forEach(t -> {
            Random r = new Random(t * 7L + 3);
            int f = Halls.LOW + r.nextInt(Halls.FLOORS), x, z, y = Halls.floorY(f);
            Region g;
            do { x = 144 + r.nextInt(432); z = 144 + r.nextInt(432); g = made.get(Math.floorDiv(x, Halls.SIZE) * 100L + Math.floorDiv(z, Halls.SIZE)); } while (!there.at(x, y, z).isAir() || !there.at(x, y + 1, z).isAir() || there.at(x, y - 1, z).isAir());
            float yaw = r.nextInt(4) * 90 + (float) r.nextGaussian() * 12;
            Vec3 eye = new Vec3(x + .5, y + 1.62, z + .5);
            String sector = g.spec.sector().name();
            by.merge(sector + " tried", 1, Integer::sum);
            boolean any = false;
            for (int[] d : Drift.WAYS) if (Drift.alike(there, there, eye, yaw, d[0], d[1])) { any = true; break; }
            for (int view : new int[]{6, 8, 10, 12, 16, 24}) for (int[] d : Drift.WAYS) if (Drift.alike(there, there, eye, yaw, d[0], d[1], view * 16)) { by.merge("(all, seeing " + view + " chunks)", 1, Integer::sum); break; }
            if (any) by.merge(sector + " can", 1, Integer::sum);
            else for (int[] d : Drift.WAYS) {
                Drift.alike(there, there, eye, yaw, d[0], d[1]);
                String w = Drift.last.get();
                int[] q = Drift.where.get();
                boolean home = Math.floorDiv(q[0], 144) == Math.floorDiv(x, 144) && Math.floorDiv(q[2], 144) == Math.floorDiv(z, 144), lands = Math.floorDiv(x + d[0], 144) == Math.floorDiv(x, 144) && Math.floorDiv(z + d[1], 144) == Math.floorDiv(z, 144), dest = Math.floorDiv(q[0] + d[0], 144) == Math.floorDiv(x, 144) && Math.floorDiv(q[2] + d[1], 144) == Math.floorDiv(z, 144);
                int far = (int) Math.hypot(q[0] - x, q[2] - z) / 16 * 16;
                why.merge(!lands ? "lands in another region" : !home ? "sees another region from here" : !dest ? "sees another region from there" : "same region, " + far + "+ away", 1, Integer::sum);
if (lands && home && dest && !w.startsWith("lit")) {
                    BlockState m = there.at(q[0], q[1], q[2]), n = there.at(q[0] + d[0], q[1], q[2] + d[1]);
                    String a = m.getBlock().getDescriptionId().substring(6), b = n.getBlock().getDescriptionId().substring(6);
                    gave.merge(a.equals(b) ? a + " another way" : a.compareTo(b) < 0 ? a + " / " + b : b + " / " + a, 1, Integer::sum);
                }
            }
            if (false) { String w = Drift.why; int s = w.indexOf("{"), e = w.indexOf("}"); if (s >= 0) gave.merge(w.substring(s + 1, e), 1, Integer::sum); }
        });
        System.out.println("[rate] " + by);
        System.out.println("[rate] why not: " + why);
        gave.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(40).forEach(e -> System.out.println("[rate]   " + e.getValue() + " " + e.getKey()));
        int can = by.entrySet().stream().filter(e -> e.getKey().endsWith("can")).mapToInt(Map.Entry::getValue).sum();
        System.out.println("[rate] in all, " + can + " of " + tries.size());

        // walkers: straight on till something's in the way, then another way; looked at twice a second, and moved wherever they can be
        List<Integer> walkers = new ArrayList<>();
        for (int t = 0; t < 48; t++) walkers.add(t);
        List<Double> took = Collections.synchronizedList(new ArrayList<>());
        double MINUTES = 12;
        walkers.parallelStream().forEach(t -> {
            Random r = new Random(t * 31L + 5);
            int f = Halls.LOW + t % Halls.FLOORS, y = Halls.floorY(f), way = r.nextInt(4), since = -1;
            double x, z, last = 0;
            do { x = 200.5 + r.nextInt(320); z = 200.5 + r.nextInt(320); } while (!clear(there, x, y, z));
            for (int k = 0; k < MINUTES * 120; k++) {
                int vx = way == 0 ? 1 : way == 1 ? -1 : 0, vz = way == 2 ? 1 : way == 3 ? -1 : 0;
                boolean ok = true;
                for (int q = 1; q <= 3 && ok; q++) ok = clear(there, x + vx * q, y, z + vz * q);
                if (!ok || r.nextInt(60) == 0 || x < 150 || z < 150 || x > 570 || z > 570) {
                    int w = r.nextInt(4);
                    if (x < 150) w = 0; else if (x > 570) w = 1; else if (z < 150) w = 2; else if (z > 570) w = 3;
                    way = w;
                    if (!ok && r.nextInt(30) == 0) { do { x = 200.5 + r.nextInt(320); z = 200.5 + r.nextInt(320); } while (!clear(there, x, y, z)); }
                    continue;
                }
                x += vx * 2.15; z += vz * 2.15;
                Vec3 eye = new Vec3(x, y + 1.62, z);
                float yaw = vx > 0 ? -90 : vx < 0 ? 90 : vz > 0 ? 0 : 180;
                if (since < 0) since = k;                                                                       // (two seconds after turning, their game has the places ready)
                else if (k - since >= 4) for (int[] d : Drift.WAYS) if (clear(there, x + d[0], y, z + d[1]) && Drift.alike(there, there, eye, yaw, d[0], d[1])) {
                    took.add(k / 120. - last); last = k / 120.; x += d[0]; z += d[1]; since = -1;
                    break;
                }
            }
        });
        double mean = MINUTES * walkers.size() / Math.max(1, took.size());
        System.out.printf("[rate] walkers: %d moves in %.0f minutes of walking: one every %.1f minutes, trying all the time%n", took.size(), MINUTES * walkers.size(), mean);
        if (can < tries.size() / 50) throw new AssertionError("the trick can hardly ever be done: " + can + " of " + tries.size());
    }

    /** Regions as they are in play: about one cell in twenty-two the Ouroboros Sector's, one in seventy the Fabled's. */
    private static Region.Spec spec(long seed, int i, int j) {
        Region.Spec p = HallsPlanClientTest.plan(seed, i, j);
        Random r = new Random(i * 131L + j);
        List<Halls.Sector> cells = new ArrayList<>();
        for (int q = 0; q < 9; q++) cells.add(p.sector() != Halls.Sector.AQUILA ? p.sector() : r.nextInt(22) == 0 ? Halls.Sector.OUROBOROS : r.nextInt(70) == 0 ? Halls.Sector.FABLED : p.sector());
        return new Region.Spec(seed, i, j, p.sector(), p.old(), p.mouth(), p.gildWest(), p.gildNorth(), cells, p.near());
    }

    private static boolean clear(Drift.There t, double x, int y, double z) {
        int i = net.minecraft.util.Mth.floor(x), k = net.minecraft.util.Mth.floor(z);
        var a = t.at(i, y, k); var b = t.at(i, y + 1, k); var c = t.at(i, y - 1, k);
        return a != null && a.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty() && b.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO).isEmpty() && !c.isAir();
    }
}
