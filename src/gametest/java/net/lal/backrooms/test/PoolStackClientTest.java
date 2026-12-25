package net.lal.backrooms.test;

import java.util.BitSet;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.pools.Floors;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolBuilder.Col;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.PoolMaze;
import net.lal.backrooms.pools.Poolrooms;
import net.lal.backrooms.pools.Stack;
import net.lal.backrooms.pools.Ways;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The stack of six floors: over several seeds, every room and passage of every floor can be walked to from where you come in and back again; no water leaks or could; there are always at
 * least two solid blocks between a pool and the room under it; the arrival and the way out are on the main floor; and nothing changes when it is built in another order.
 */
public class PoolStackClientTest implements FabricClientGameTest {
    private static final int D = PoolBuilder.WALK[PoolBuilder.MAIN];
    private static final long[] SEEDS = {11, 4242, -90210};

    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        PoolConfig.get().layout = "v4";
        config();
        Poolrooms.pauseBuilding = true;
        try {
            for (int k = 0; k < SEEDS.length; k++) {
                long seed = SEEDS[k];
                try (TestSingleplayerContext sp = ctx.worldBuilder().adjustSettings(c -> c.setSeed(Long.toString(seed))).create()) {
                    TestServerContext server = sp.getServer();
                    server.runCommand("gamerule doMobSpawning false");
                    server.runCommand("effect give @p resistance 99999 255 true");
                    int[][] regions = k == 0 ? new int[][]{{0, 0}, {5, -3}} : new int[][]{{k * 3, 2}};
                    for (int[] r : regions) System.out.println("[stack] seed " + seed + " " + server.computeOnServer(s -> region(s.getLevel(Poolrooms.KEY), r[0], r[1])));
                    if (k == 0) {
                        System.out.println("[stack] " + server.computeOnServer(s -> order(s.getLevel(Poolrooms.KEY))));
                        System.out.println("[stack] " + server.computeOnServer(s -> arrival(s.getLevel(Poolrooms.KEY))));
                        server.runOnServer(s -> cut(s.getLevel(Poolrooms.KEY), 5, -3));
                        photos(ctx, sp, server);
                    }
                }
            }
        } finally {
            Poolrooms.pauseBuilding = false;
        }
    }

    private static void config() {
        for (int n = 4; n <= 8; n++) {
            Floors.Kind[] f = Floors.stack(n);
            check(f.length == n && f[0] == Floors.Kind.ROOF && f[n - 1] == Floors.Kind.DEEP && List.of(f).contains(Floors.Kind.MAIN), "a stack of " + n);
            for (int k = 0; k < n; k++) {
                check(Floors.at(n, Floors.walk(n, k)) == k && Floors.at(n, Floors.walk(n, k) - 14) == k && Floors.at(n, Floors.walk(n, k) + 14) == k, "floor " + k + " of " + n);
                check(Floors.walk(n, k) - 32 >= -64 && Floors.walk(n, k) + 40 < 320, "floor " + k + " of " + n + " does not fit the world");
            }
        }
        check(Floors.walk(6, 0) == 224 && Floors.walk(6, 2) == 160 && Floors.walk(6, 5) == 64, "the six floors' heights");
    }

    static String region(ServerLevel L, int rx, int rz) {
        Stack s = Poolrooms.stack(L);
        long t = System.nanoTime();
        s.buildAll(rx, rz);
        double ms = (System.nanoTime() - t) / 1e6 / (4 * s.count);
        StringBuilder out = new StringBuilder("region " + rx + "," + rz + String.format(Locale.ROOT, ": %.0f ms a cell and floor", ms));
        Map<Ways, Integer> ways = new EnumMap<>(Ways.class);
        for (Stack.Feature f : s.of(rx, rz)) ways.merge(f.type, 1, Integer::sum);
        out.append("; ").append(ways);
        for (int f = 0; f + 1 < s.count; f++) {
            boolean joined = false;
            for (Stack.Feature q : s.of(rx, rz)) joined |= q.top <= f && q.bottom > f;
            check(joined, "no way between floors " + f + " and " + (f + 1) + " in region " + rx + "," + rz);
        }
        Leaks k = new Leaks().scan(L, rx * 128, rz * 128, rx * 128 + 128, rz * 128 + 128, -63, 300);
        k.check("region " + rx + "," + rz + " floors " + floorsOf(s, k));
        out.append("; ").append(k);
        out.append("; ").append(reach(L, s, rx, rz));
        return out.toString();
    }

    private static String floorsOf(Stack s, Leaks k) {
        Map<String, String> m = new TreeMap<>();
        k.first.forEach((w, p) -> {
            Stack.Feature f = s.within(p.getX(), p.getY(), p.getZ());
            PoolBuilder b = s.floor(Floors.at(s.count, p.getY()));
            m.put(w, b.kind + " " + (f != null ? f.type.toString() + " at " + (p.getX() - f.x0) + "," + (p.getZ() - f.z0) : b.placeName(p.getX(), p.getZ())));
        });
        return m.toString();
    }

    /** Every room and every passage of every floor, both ways from the first room of the main floor, and through nothing but this region. */
    static String reach(ServerLevel L, Stack s, int rx, int rz) {
        StackWalk w = new StackWalk(L, rx, rz);
        PoolBuilder main = s.floor(s.main());
        PoolMaze m = main.mazeOf(rx, rz);
        int start = -1;
        PoolMaze.Space first = m.spaces.getFirst();
        for (int x = first.a * 4 + 1; x < (first.a + first.w) * 4 && start < 0; x++)
            for (int z = first.b * 4 + 1; z < (first.b + first.d) * 4 && start < 0; z++) if (main.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z).kind == Col.OPEN) start = w.stand(x, z, D);
        check(start >= 0, "nowhere to stand in the first room");
        BitSet out = w.flood(start, false), back = w.flood(start, true), both = (BitSet) out.clone();
        both.and(back);
        StringBuilder bad = new StringBuilder(), n = new StringBuilder();
        for (int f = 0; f < s.count; f++) {
            PoolBuilder b = s.floor(f);
            PoolMaze q = b.mazeOf(rx, rz);
            if (q == null) {
                n.append(" ").append(b.kind).append(" (open)");
                continue;
            }
            int lo = s.walk(f) - 14, hi = s.walk(f) + 13;
            for (PoolMaze.Space e : q.spaces) if (!in(both, e.a * 4 + 1, e.b * 4 + 1, e.w * 4 - 1, e.d * 4 - 1, lo, hi)) bad.append("\n").append(b.kind).append(" ").append(e.kind).append(" at ").append(e.a).append(",").append(e.b)
                    .append(in(out, e.a * 4 + 1, e.b * 4 + 1, e.w * 4 - 1, e.d * 4 - 1, lo, hi) ? " (no way back)" : in(back, e.a * 4 + 1, e.b * 4 + 1, e.w * 4 - 1, e.d * 4 - 1, lo, hi) ? " (no way in)" : "");
            int halls = 0;
            for (int a = 0; a < 32; a++) for (int c = 0; c < 32; c++) if (q.owner[a][c] == PoolMaze.HALL) {
                halls++;
                if (!in(both, a * 4 + 1, c * 4 + 1, 3, 3, lo, hi) && bad.length() < 5000) {
                    bad.append("\n").append(b.kind).append(" passage ").append(a).append(",").append(c).append(q.run[a][c] > 0 ? " " + q.runs.get(q.run[a][c] - 1) : "");
                    if (!bad.toString().contains("  |")) for (int x = Math.max(0, a * 4 - 9); x < Math.min(128, a * 4 + 16); x++) {        // what is round it, from above, x down the page: b both, o only out, k only back
                        for (int z = Math.max(0, c * 4 - 14); z < Math.min(128, c * 4 + 22); z++) if (w.stand(x, z, s.walk(f)) < 0 && b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z).kind == Col.OPEN) {
                            bad.append("\n  shut: " + x + "," + z + " owners " + q.owner[x / 4][z / 4] + "," + q.owner[x / 4][Math.max(0, z / 4 - 1)] + "," + q.owner[Math.max(0, x / 4 - 1)][z / 4] + " run " + q.run[x / 4][z / 4]);
                            for (int y = -2; y < 4; y++) bad.append(" ").append(Leaks.id(L.getBlockState(new BlockPos(rx * 128 + x, s.walk(f) + y, rz * 128 + z))));
                        }
                        bad.append("\n  |");
                        for (int z = Math.max(0, c * 4 - 14); z < Math.min(128, c * 4 + 22); z++)
                            bad.append(in(both, x, z, 1, 1, lo, hi) ? 'b' : in(out, x, z, 1, 1, lo, hi) ? 'o' : in(back, x, z, 1, 1, lo, hi) ? 'k' : w.stand(x, z, s.walk(f)) >= 0 ? '?' : b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z).kind == Col.OPEN ? 'x' : '#');
                    }
                }
            }
            n.append(" ").append(b.kind).append(" ").append(q.spaces.size()).append("+").append(halls);
        }
        check(bad.isEmpty(), "cannot be got to and left again in region " + rx + "," + rz + ":" + bad);
        return "all reached and left again (rooms + passage nodes):" + n;
    }

    private static boolean in(BitSet s, int x, int z, int w, int d, int lo, int hi) {
        for (int i = x; i < x + w; i++) for (int j = z; j < z + d; j++) {
            int k = s.nextSetBit(StackWalk.id(i, lo - StackWalk.Y0, j));
            if (k >= 0 && k <= StackWalk.id(i, hi - StackWalk.Y0, j)) return true;
        }
        return false;
    }

    /** One region built from the bottom floor up and one cell after another the other way round is the same as the plan, after a restart. */
    private static String order(ServerLevel L) {
        int rx = 5, rz = -3;
        BlockState[] before = blocks(L, rx, rz);
        Poolrooms.clear();
        Stack s = Poolrooms.stack(L);
        for (int f = s.count - 1; f >= 0; f--) for (int k = 3; k >= 0; k--) s.floor(f).build(rx * 2 + (k & 1), rz * 2 + (k >> 1), PoolBuilder.MAIN);
        BlockState[] now = blocks(L, rx, rz);
        StringBuilder diff = new StringBuilder();
        int n = 0;
        for (int k = 0; k < now.length; k++) if (plain(now[k]) != plain(before[k]) && !(now[k].hasBlockEntity() && now[k].is(before[k].getBlock())) && n++ < 12) {
            int x = k / 238 / 128, z = k / 238 % 128, y = k % 238 + 32;
            diff.append(" ").append(x).append(",").append(y).append(",").append(z).append(": ").append(before[k]).append(" -> ").append(now[k]).append(";");
        }
        check(n == 0, "built again in another order, a region is not the same: " + n + " blocks:" + diff);
        return "the same in any order";
    }

    /** Without the corner that the game itself gives to stairs when something beside them changes. */
    private static BlockState plain(BlockState s) {
        var shape = net.minecraft.world.level.block.state.properties.BlockStateProperties.STAIRS_SHAPE;
        return s.hasProperty(shape) ? s.setValue(shape, net.minecraft.world.level.block.state.properties.StairsShape.STRAIGHT) : s;
    }

    private static BlockState[] blocks(ServerLevel L, int rx, int rz) {
        BlockState[] a = new BlockState[128 * 128 * 238];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int x = 0; x < 128; x++) for (int z = 0; z < 128; z++) for (int y = 32; y < 270; y++) a[n++] = L.getBlockState(p.set(rx * 128 + x, y, rz * 128 + z));
        return a;
    }

    /** The floors cut through from the side, as a drawing: the slice of the region with the most water in it, a block to eight dots. */
    private static void cut(ServerLevel L, int rx, int rz) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int best = 0, most = -1;
        for (int z = 8; z < 120; z += 2) {
            int n = 0;
            for (int x = 0; x < 128; x++) for (int y = 32; y < 250; y++) if (!L.getFluidState(p.set(rx * 128 + x, y, rz * 128 + z)).isEmpty()) n++;
            if (n > most) {
                most = n;
                best = z;
            }
        }
        int k = 8, lo = 40, hi = 250;
        var img = new java.awt.image.BufferedImage(128 * k, (hi - lo) * k, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var g = img.createGraphics();
        for (int x = 0; x < 128; x++)
            for (int y = lo; y < hi; y++) {
                BlockState s = L.getBlockState(p.set(rx * 128 + x, y, rz * 128 + best));
                int c = s.getMapColor(L, p).col, dy = (hi - 1 - y) * k;
                if (!L.getFluidState(p).isEmpty()) c = 0x3FA9B8;
                else if (s.isAir()) c = 0xF3F1E6;
                else if (s.isCollisionShapeFullBlock(L, p)) c = ((c >> 1) & 0x7F7F7F) + 0x202020;
                g.setColor(new java.awt.Color(s.isAir() || c != 0 ? c : 0xD8D4C4));
                g.fillRect(x * k, dy, k, k);
                if (!s.isAir()) {
                    g.setColor(new java.awt.Color(0, 0, 0, 24));
                    g.drawRect(x * k, dy, k, k);
                }
            }
        try {
            java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("screenshots");
            java.nio.file.Files.createDirectories(dir);
            javax.imageio.ImageIO.write(img, "png", dir.resolve("stack_cut.png").toFile());
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    private static String arrival(ServerLevel L) {
        BlockPos p = Poolrooms.arrival(L);
        check(Math.abs(p.getY() - D) < 8, "you come in at " + p);
        List<BlockPos> hole = Poolrooms.find(L, "manhole", 0, 0);
        check(!hole.isEmpty() && Math.abs(hole.getFirst().getY() - D) < 24, "no way out on the main floor: " + hole);
        return "you come in at " + p.toShortString() + ", the way out is at " + hole.getFirst().toShortString();
    }

    // ------------------------------------------------------------------ pictures

    record View(double x, double y, double z, float yaw, float pitch) {}

    static View look(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y - 1.62, dz = tz - z;
        return new View(x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    static void shoot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String name, View v) {
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            p.teleportTo(s.getLevel(Poolrooms.KEY), v.x, v.y, v.z, Set.of(), v.yaw, v.pitch, false);
        });
        ctx.waitTicks(25);
        sp.getConnection().waitForChunksRender();
        ctx.waitTicks(25);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix());
    }

    private static void photos(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        Map<String, View> at = server.computeOnServer(sv -> {
            Stack s = Poolrooms.stack(sv.getLevel(Poolrooms.KEY));
            Map<String, View> out = new TreeMap<>();
            for (int f = 0; f < s.count; f++) {
                PoolBuilder b = s.floor(f);
                PoolMaze m = b.mazeOf(5, -3);
                if (m == null) continue;
                int k = 0;
                for (PoolMaze.Space e : m.spaces.stream().filter(e -> e.kind.ordinal() >= PoolMaze.Kind.POOL.ordinal()).sorted((p, q) -> q.w * q.d - p.w * p.d).toList()) {
                    int x = 5 * 128 + e.a * 4, z = -3 * 128 + e.b * 4;
                    out.put("stack_" + f + "_" + b.kind.name().toLowerCase(Locale.ROOT) + "_" + k, look(x + 2.5, s.walk(f) + 0.2, z + 2.5, x + e.w * 4 - 3, s.walk(f), z + e.d * 4 - 3));
                    if (++k == 2) break;
                }
            }
            for (Stack.Feature f : s.of(5, -3)) out.put("stack_way_" + f.top + "_" + f.type.name().toLowerCase(Locale.ROOT), look(f.x0 + 0.6, f.hi + 1.5, f.z0 + f.deep - 0.6, f.x0 + f.wide / 2.0, f.hi - 3, f.z0 + f.deep / 2.0));
            return out;
        });
        at.forEach((n, v) -> shoot(ctx, sp, server, n, v));
    }
}
