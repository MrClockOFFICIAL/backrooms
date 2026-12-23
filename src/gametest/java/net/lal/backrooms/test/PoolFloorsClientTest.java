package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.pools.DeckFloors;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolStyle;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stage 5 of the Deep Poolrooms redesign: the floors under and over the deck. Counts the plans over many regions (one manhole in each 8 x 8), then builds a region of each kind
 * and walks it, on the real blocks: from a doorway of the deck, every spot you can stand on in the lower floor, on the walkways, by the manhole and on a round terrace can be
 * reached without a jump, and you can get back to the deck from it. No water stands open to the air beside it. The cells' order of building makes no difference.
 */
public class PoolFloorsClientTest implements FabricClientGameTest {
    private static final int Y0 = 110, H = 90, N = 128, LW = 139, D = 160;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        net.lal.backrooms.pools.PoolConfig.get().layout = "v2";
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            Poolrooms.pauseBuilding = true;
            List<String> bad = new ArrayList<>(server.computeOnServer(s -> counts(Poolrooms.builder(s.getLevel(Poolrooms.KEY)))));
            Map<String, int[]> want = server.computeOnServer(s -> pick(Poolrooms.builder(s.getLevel(Poolrooms.KEY))));
            for (var e : want.entrySet()) bad.addAll(server.computeOnServer(s -> region(s.getLevel(Poolrooms.KEY), e.getKey(), e.getValue()[0], e.getValue()[1])));

            // the slide, ridden by a real player
            BlockPos top = server.computeOnServer(s -> {
                PoolBuilder b = Poolrooms.builder(s.getLevel(Poolrooms.KEY));
                return b.slideSpots.isEmpty() ? null : b.slideSpots.getLast();
            });
            if (top == null) bad.add("no slide was built");
            else {
                server.runOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.teleportTo(s.getLevel(Poolrooms.KEY), top.getX() + 0.5, top.getY() + 1.05, top.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
                });
                ctx.waitTicks(80);
                String r = server.computeOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    return p.isInWater() && p.getY() < D && p.getHealth() >= p.getMaxHealth() ? "" : "the slide at " + top + " left you at " + p.position() + " water " + p.isInWater() + " health " + p.getHealth();
                });
                if (!r.isEmpty()) bad.add(r);
            }
            System.out.println("[floors] result: " + (bad.isEmpty() ? "all good" : bad.size() + " problems:\n  " + String.join("\n  ", bad)));
            if (!bad.isEmpty()) throw new AssertionError(bad.size() + " problems: " + String.join("; ", bad.subList(0, Math.min(4, bad.size()))));
        }
    }

    private static List<String> counts(PoolBuilder b) {
        List<String> out = new ArrayList<>();
        int[] lower = new int[5];
        int basin = 0, glass = 0, upper = 0, slide = 0, spiral = 0, all = 0;
        for (int gx = -3; gx < 3; gx++)
            for (int gz = -3; gz < 3; gz++) {
                int m = 0;
                for (int rx = gx * 8; rx < gx * 8 + 8; rx++)
                    for (int rz = gz * 8; rz < gz * 8 + 8; rz++) {
                        var p = DeckFloors.plan(b, rx, rz);
                        all++;
                        lower[p.lower]++;
                        if (p.basin) basin++;
                        if (p.glass) glass++;
                        if (p.upper()) upper++;
                        if (p.slide >= 0) slide++;
                        if (p.spiral != null) spiral++;
                        if (p.manhole) m++;
                    }
                if (m != 1) out.add("the 8 x 8 regions at " + gx + "," + gz + " have " + m + " manholes");
            }
        System.out.println("[floors] of " + all + " regions: lower none/plant/service/undercroft/deep " + java.util.Arrays.toString(lower) + ", basins " + basin + ", glass floors " + glass
                + ", walkways " + upper + ", slides " + slide + ", round terraces " + spiral);
        return out;
    }

    /** The nearest region of each kind. */
    private static Map<String, int[]> pick(PoolBuilder b) {
        Map<String, Predicate<DeckFloors.Plan>> want = new LinkedHashMap<>();
        for (int k = 1; k <= 4; k++) {
            int kind = k;
            want.put(DeckFloors.LOWER_NAMES[k], p -> p.lower == kind && !p.basin);
            want.put(DeckFloors.LOWER_NAMES[k] + "+basin", p -> p.lower == kind && p.basin);
        }
        want.put("glass", p -> p.glass);
        want.put("spiral", p -> p.spiral != null);
        want.put("manhole", p -> p.manhole);
        for (int z : new int[]{0, 2, 9, 14, 15, 16, 18, 19}) want.put("walkway in zone " + z, p -> p.upper() && p.zone == z);
        for (int z : new int[]{3, 6, 7, 10, 11, 12, 13, 17, 20}) want.put("zone " + z, p -> p.zone == z);
        want.put("slide", p -> p.slide >= 0);
        Map<String, int[]> out = new LinkedHashMap<>();
        for (var e : want.entrySet())
            find:
            for (int d = 0; d < 60; d++)
                for (int i = -d; i <= d; i++)
                    for (int j = -d; j <= d; j++)
                        if (Math.max(Math.abs(i), Math.abs(j)) == d && e.getValue().test(DeckFloors.plan(b, i, j))) {
                            out.put(e.getKey(), new int[]{i, j});
                            break find;
                        }
        return out;
    }

    // ---- one region, on its real blocks

    private static final int SOLID = 0, AIR = 1, WATER = 2, LADDER = 3, EASY = 4, FALL = 5;      // EASY: stairs, slabs and slopes: solid, but stepped onto without a jump

    private static int kind(ServerLevel L, BlockPos.MutableBlockPos q) {
        BlockState s = L.getBlockState(q);
        if (s.getBlock() instanceof LadderBlock) return LADDER;
        if (s.getBlock() instanceof StairBlock || s.getBlock() instanceof SlabBlock || s.getBlock() instanceof PoolStyle.SlopeBlock) return EASY;
        if (!s.getCollisionShape(L, q).isEmpty()) return SOLID;
        return s.getFluidState().isEmpty() ? AIR : s.getFluidState().isSource() ? WATER : FALL;
    }

    private static int id(int x, int y, int z) {
        return (y * N + z) * N + x;
    }

    private static List<String> region(ServerLevel L, String name, int rx, int rz) {
        long t0 = System.nanoTime();
        List<String> out = new ArrayList<>();
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) Poolrooms.ensure(L, rx * 2 + i, rz * 2 + j, 0);
        PoolBuilder b = Poolrooms.builder(L);
        var p = DeckFloors.plan(b, rx, rz);
        byte[] g = read(L, rx, rz);
        if (name.equals("plant_rooms") || name.equals("walkway in zone 2") || name.equals("dark_deep+basin")) {            // the other way round: the same blocks?
            for (int i = 1; i >= 0; i--) for (int j = 1; j >= 0; j--) b.build(rx * 2 + i, rz * 2 + j, PoolBuilder.MAIN);
            byte[] h = read(L, rx, rz);
            for (int k = 0; k < g.length; k++)
                if (g[k] != h[k]) {
                    out.add(name + ": building the cells in the other order changes " + at(k, rx, rz) + " from " + g[k] + " to " + h[k]);
                    break;
                }
        }
        // from a doorway of the region (on the west wall), there and back
        int door = -1;
        for (int z = 12; z < 128 && door < 0; z += 32) if (stand(g, id(0, D - Y0, z + 1))) door = id(0, D - Y0, z + 1);
        if (door < 0) return List.of(name + ": no doorway");
        boolean[] to = flood(g, door, true), back = flood(g, door, false);
        for (int k = 0; k < 16; k++) {                                                   // every doorway of the region leads into it, and they are all joined
            int t = (k & 3) * 32 + 13, s = k >> 2, d = id(s == 0 ? 0 : s == 1 ? N - 1 : t, D - Y0, s == 2 ? 0 : s == 3 ? N - 1 : t);
            if (!to[d] || !back[d]) {
                out.add(name + " (zone " + p.zone + "): the doorway at " + at(d, rx, rz) + " doesn't join the others");
                break;
            }
        }
        int lower = 0, walk = 0, miss = 0, stuck = 0, leaks = 0;
        String first = "", firstLeak = "";
        for (int k = 0; k < g.length; k++) {
            int y = k / (N * N) + Y0, x = k % N, z = k / N % N;
            if (g[k] == WATER && x > 0 && z > 0 && x < N - 1 && z < N - 1) {
                if (g[k - 1] == AIR || g[k + 1] == AIR || g[k - N] == AIR || g[k + N] == AIR || y > Y0 && g[k - N * N] == AIR) {
                    leaks++;
                    if (firstLeak.isEmpty()) firstLeak = at(k, rx, rz);
                }
            }
            if (!stand(g, k)) continue;
            var c = b.column(PoolBuilder.MAIN, rx * N + x, rz * N + z);
            boolean low = y < D - 12, up = c.kind == PoolBuilder.Col.OPEN && c.mid != PoolBuilder.Col.NO_MID && y == c.mid + 1 && !p.glass;
            if (!low && !up) continue;
            if (low) lower++;
            else walk++;
            if (!to[k] || !back[k]) {
                if (!to[k]) miss++;
                else stuck++;
                if (first.isEmpty()) first = at(k, rx, rz) + (to[k] ? " (no way back)" : " (no way there)");
            }
        }
        if (miss + stuck > 0) out.add(name + ": of " + (lower + walk) + " spots " + miss + " can't be reached and " + stuck + " can't be left, first " + first);
        if (leaks > 0) out.add(name + " (zone " + p.zone + "): " + leaks + " water blocks open to the air, first " + firstLeak);
        if (p.lower != 0 && lower < (p.lower == 3 ? 100 : 300)) out.add(name + ": only " + lower + " spots to stand on below");
        if (p.upper() && walk < 300) out.add(name + ": only " + walk + " spots on the walkways");
        if (p.manhole) {
            int[] q = p.exit();
            int cy = b.column(PoolBuilder.MAIN, q[0], q[1]).ceil, k = id(q[0] - rx * N, cy - 2 - Y0, q[1] - rz * N);
            if (!L.getBlockState(new BlockPos(q[0], cy, q[1])).is(net.lal.backrooms.pools.PoolBlocks.MANHOLE)) out.add(name + ": no manhole at the top");
            if (g[k] != LADDER || !to[k]) out.add(name + ": the manhole can't be reached");
        }
        if (p.well != null && g[id(p.well[0] - rx * N, LW - Y0, p.well[1] + 1 - rz * N)] == WATER) out.add(name + ": water in the stairwell");
        System.out.printf("[floors] %-24s region %d,%d zone %d lower %d: %d spots below, %d on walkways, missed %d, stuck %d, open water %d (%.1f s)%n", name, rx, rz, p.zone, p.lower, lower, walk, miss, stuck, leaks,
                (System.nanoTime() - t0) / 1e9);
        return out;
    }

    private static String at(int k, int rx, int rz) {
        return (rx * N + k % N) + " " + (k / (N * N) + Y0) + " " + (rz * N + k / N % N);
    }

    private static byte[] read(ServerLevel L, int rx, int rz) {
        byte[] g = new byte[N * N * H];
        var q = new BlockPos.MutableBlockPos();
        for (int y = 0; y < H; y++) for (int z = 0; z < N; z++) for (int x = 0; x < N; x++) g[id(x, y, z)] = (byte) kind(L, q.set(rx * N + x, y + Y0, rz * N + z));
        return g;
    }

    private static boolean free(byte k) {
        return k != SOLID && k != EASY;
    }

    /** Room for a player with their feet in this block. */
    private static boolean room(byte[] g, int k) {
        return k >= 0 && k + N * N < g.length && free(g[k]) && free(g[k + N * N]);
    }

    private static boolean floats(byte k) {
        return k == WATER || k == LADDER || k == FALL;
    }

    private static boolean stand(byte[] g, int k) {
        return k >= N * N && room(g, k) && !floats(g[k]) && !free(g[k - N * N]);
    }

    private static boolean rest(byte[] g, int k) {
        return room(g, k) && (floats(g[k]) || k >= N * N && !free(g[k - N * N]));
    }

    /** Whether you can go from a to b (next to it, up to 3 below or 1 above): up only onto a stair, a slab or a slope, or out of water or off a ladder. */
    private static boolean step(byte[] g, int a, int b, int dy) {
        if (!rest(g, a) || !rest(g, b)) return false;
        if (dy == 0) return true;
        if (dy > 0) return (g[b - N * N] == EASY || floats(g[a])) && room(g, a + N * N);
        for (int k = 1; k <= -dy; k++) if (!room(g, b + k * N * N)) return false;
        return true;
    }

    private static boolean[] flood(byte[] g, int from, boolean forward) {
        boolean[] seen = new boolean[g.length];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        seen[from] = true;
        q.add(from);
        while (!q.isEmpty()) {
            int a = q.poll(), x = a % N, z = a / N % N;
            for (int d = 0; d < 4; d++) {
                int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), nz = z + (d == 2 ? 1 : d == 3 ? -1 : 0);
                if (nx < 0 || nz < 0 || nx >= N || nz >= N) continue;
                for (int dy = -3; dy <= 3; dy++) {
                    if (forward ? dy > 1 : dy < -1) continue;
                    int b = a + (nx - x) + (nz - z) * N + dy * N * N;
                    if (b < 0 || b >= g.length || seen[b]) continue;
                    if (forward ? step(g, a, b, dy) : step(g, b, a, -dy)) {
                        seen[b] = true;
                        q.add(b);
                    }
                }
            }
            for (int s : new int[]{N * N, -N * N}) {                                      // up and down in water, falling water and on ladders
                int b = a + s;
                if (b < 0 || b >= g.length || seen[b] || !room(g, b)) continue;
                int lo = Math.min(a, b), hi = Math.max(a, b);
                if (floats(g[lo]) && (floats(g[hi]) || g[lo] == LADDER || forward == (s < 0))) {
                    seen[b] = true;
                    q.add(b);
                }
            }
        }
        return seen;
    }
}
