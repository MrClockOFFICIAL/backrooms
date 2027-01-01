package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.PassageBuilder;
import net.lal.backrooms.level1.halls.Passages;
import net.lal.backrooms.level1.halls.PushDoor;
import net.lal.backrooms.level1.halls.Region;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** The Corridors, worked out but not built: no gaps anywhere, all of it can be walked to, and every kind of room turns up. */
public class CorridorsPlanClientTest implements FabricClientGameTest {
    private static final int G = 4;                                                  // regions each way

    private static double tall(BlockState s) {
        if (s == null || s.isAir() || s.getBlock() instanceof PushDoor) return 0;
        var v = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        return v.isEmpty() ? 0 : v.max(Direction.Axis.Y);
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        List<String> wrong = new ArrayList<>();
        var kinds = new TreeMap<String, Integer>();
        int ways = 0, cells = 0, floor = 0, got = 0;
        for (long seed : new long[]{1234567L, 77L}) {
            Map<Long, Passages> all = new ConcurrentHashMap<>();
            List<int[]> regions = new ArrayList<>();
            for (int i = 0; i < G; i++) for (int j = 0; j < G; j++) regions.add(new int[]{i, j});
            regions.parallelStream().forEach(a -> {
                Region g = new Region(HallsPlanClientTest.plan(seed, a[0], a[1]));
                for (int q = 0; q < 9; q++) { int i = a[0] * 3 + q % 3, j = a[1] * 3 + q / 3; all.put((long) i << 32 | j, new Passages(seed, i, j, PassageBuilder.ways(g, i, j))); }
            });
            int S = G * Halls.SIZE, H = Passages.HIGH;
            BlockState[] at = new BlockState[S * S * H];
            for (Passages p : all.values()) {
                cells++;
                ways += p.ways.size();
                for (Passages.Put q : p.rooms) kinds.merge(q.of().name(), 1, Integer::sum);
                for (int y = 0; y < H; y++) for (int z = p.z0; z < p.z0 + 48; z++) for (int x = p.x0; x < p.x0 + 48; x++) at[(y * S + z) * S + x] = p.get(x, y + Passages.LOW, z);
            }
            double[] t = new double[at.length];
            for (int q = 0; q < at.length; q++) t[q] = at[q] == null ? 2 : tall(at[q]);
            for (int y = 0; y < H; y++) for (int z = 0; z < S; z++) for (int x = 0; x < S; x++) {
                BlockState s = at[(y * S + z) * S + x];
                if (s == null || !s.isAir()) continue;
                for (Direction d : Direction.values()) {
                    int a = x + d.getStepX(), b = y + d.getStepY(), e = z + d.getStepZ();
                    if (a < 0 || e < 0 || a >= S || e >= S) continue;
                    if (b < 0 || b >= H || at[(b * S + e) * S + a] == null) wrong.add("a gap at " + a + ", " + (b + Passages.LOW) + ", " + e + " (world " + seed + ")");
                }
            }
            // walk it
            boolean[] been = new boolean[at.length];
            var q = new ArrayDeque<int[]>();
            BlockPos m = all.get(0L).middle;
            q.add(new int[]{m.getX(), m.getY() - Passages.LOW, m.getZ()});
            been[((m.getY() - Passages.LOW) * S + m.getZ()) * S + m.getX()] = true;
            while (!q.isEmpty()) {
                int[] p = q.poll();
                for (Direction d : Direction.Plane.HORIZONTAL) for (int y = p[1] + 1; y >= p[1] - 1; y--) {
                    int x = p[0] + d.getStepX(), z = p[2] + d.getStepZ(), o = (y * S + z) * S + x;
                    if (x < 0 || z < 0 || x >= S || z >= S || y < 1 || y > H - 2 || been[o] || !stand(t, S, o)) continue;
                    if (y > p[1] && t[((p[1] + 2) * S + p[2]) * S + p[0]] > 0) continue;
                    been[o] = true;
                    q.add(new int[]{x, y, z});
                }
            }
            boolean[] seen = new boolean[at.length];
            for (int o = S * S; o < S * S * (H - 2); o++) {
                if (seen[o] || !stand(t, S, o)) continue;
                int n = 0, g = 0;
                var w = new ArrayDeque<Integer>(List.of(o));
                seen[o] = true;
                while (!w.isEmpty()) {
                    int p = w.poll(), x = p % S, z = p / S % S;
                    n++;
                    if (been[p]) g++;
                    for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int a = x + d[0], b = z + d[1], e = p + d[0] + d[1] * S;
                        if (a < 0 || b < 0 || a >= S || b >= S || seen[e] || !stand(t, S, e)) continue;
                        seen[e] = true;
                        w.add(e);
                    }
                }
                if (n < 6) continue;
                floor += n;
                got += g;
                if (g == 0 && wrong.isEmpty()) {
                    int x = o % S, y = o / S / S, z = o / S % S;
                    for (boolean along : new boolean[]{true, false}) for (int b = Math.min(H - 1, y + 5); b >= Math.max(0, y - 5); b--) {
                        StringBuilder l = new StringBuilder("[corridors] " + (along ? "x " : "z ") + (b + Passages.LOW) + " ");
                        for (int a = -12; a <= 14; a++) { int px = along ? x + a : x + 1, pz = along ? z + 1 : z + a, e = (b * S + pz) * S + px; l.append(px < 0 || pz < 0 || px >= S || pz >= S || at[e] == null ? ' ' : been[e] ? 'o' : t[e] >= 1 ? '#' : t[e] > 0 ? '-' : '.'); }
                        System.out.println(l);
                    }
                }
                if (g == 0) wrong.add(n + " blocks shut off at " + o % S + ", " + (o / S / S + Passages.LOW) + ", " + o / S % S + " (world " + seed + ")");
            }
        }
        System.out.println("[corridors] " + cells + " cells, " + ways + " ways in, " + got + " of " + floor + " blocks of floor walked to, rooms " + kinds);
        wrong.stream().limit(30).forEach(w -> System.out.println("[corridors] " + w));
        if (!wrong.isEmpty()) throw new AssertionError(wrong.size() + " things wrong, first: " + wrong.getFirst());
        for (Passages.Room k : Passages.Room.values()) if (!kinds.containsKey(k.name())) throw new AssertionError("no " + k);
        if (ways < cells * .6 || ways > cells * 1.2) throw new AssertionError(ways + " ways in for " + cells + " cells");
    }

    private static boolean stand(double[] t, int S, int o) { return t[o] <= .5 && t[o + S * S] == 0 && t[o - S * S] >= 1; }
}
