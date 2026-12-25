package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** Liminal Home's strange rooms and places: how often they come, that ground already walked has none, that each can be walked through from every one of its doorways, that you can crawl, and what they look like. */
public class HomeStrangeClientTest implements FabricClientGameTest {
    private static final int S = HomePlan.S;
    private static final String[] BIG = {"giant_room", "shrinking_hallway", "copied_bedrooms", "backyard", "house_of_stairs", "house_in_a_house", "carpeted_basement"};
    private static final int[] HIGH = {2, 1, 1, 2, 4, 3, 2};
    private static final HomePlan.Kind[] ROOM = {HomePlan.Kind.SQUASH, HomePlan.Kind.DOORS, HomePlan.Kind.SINKS, HomePlan.Kind.BEDS, HomePlan.Kind.SETS};

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        StringBuilder bad = new StringBuilder();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(s -> { Home.paused = true; me(s).setGameMode(GameType.SPECTATOR); });
            System.out.println("[strange] " + server.computeOnServer(s -> rate(Home.level(s).getSeed(), HomePlan.GROUND, bad) + "; below: " + rate(Home.level(s).getSeed(), 5, bad)));
            server.runOnServer(s -> plain(Home.level(s).getSeed(), bad));
            for (int n = 0; n < BIG.length; n++) {
                int t = n;
                for (int nth = 0; nth < 3; nth++) {
                    int which = nth;
                    int[] e = server.computeOnServer(s -> {
                        ServerLevel L = Home.level(s);
                        List<BlockPos> all = Home.locate(L, BIG[t], new BlockPos(0, Home.y(HomePlan.GROUND) + 1, 0));
                        if (t == 2) {                                                             // (one of each of its three ways of going wrong)
                            for (int q = 0; q < 60; q++) for (int i = -q; i <= q; i++) for (int j = -q; j <= q; j++) for (int k = 1; k < HomePlan.FLOORS; k++) {
                                if (Math.max(Math.abs(i), Math.abs(j)) != q || HomePlan.big(L.getSeed(), k, i, j) != 31) continue;
                                if (Math.floorMod(HomePlan.get(L.getSeed(), k, i, j).areas.get(0).roll >>> 11, 3L) == which) return new int[]{i * S + 5, Home.y(k) + 1, j * S + 5};
                            }
                        }
                        if (all.size() <= which) { if (which == 0) bad.append("no ").append(BIG[t]).append("; "); return null; }
                        BlockPos at = all.get(which);
                        return new int[]{at.getX(), at.getY(), at.getZ()};
                    });
                    if (e == null) continue;
                    int i = Math.floorDiv(e[0], S), j = Math.floorDiv(e[2], S);
                    server.runOnServer(s -> {
                        ServerLevel L = Home.level(s);
                        int k = floor(e[1]);
                        double most = 0;
                        for (int q = 0; q < HIGH[t]; q++) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { Home.ensure(L, k + q, i + a, j + b); if (a == 0 && b == 0) most = Math.max(most, Home.lastMs); }
                        through(L, t, k, i, j, e, which, most, bad);
                    });
                    double x = i * S, y = e[1], z = j * S;
                    double[][] v = nth > 0 && t != 2 ? new double[0][] : switch (t) {
                        case 0 -> new double[][]{{x + 17.5, y, z + 18.5, 145, -4}, {x + 23, y, z + 18, -145, -4}, {x + 10.5, y, z + 23, 180, -2}, {x + 23, y, z + 24, -45, -4}, {x + 4, y, z + 23, -40, -4}};
                        case 1 -> new double[][]{{x + 4, y, z + 4, -90, 5}, {x + 7, y, z + 34, 180, 5}, {x + 20.5, y - .3, z + 9.5, 0, 20}, {x + 24.4, y, z + 17.5, 60, 10}, {x + 3.5, y, z + 30, 180, 2}};
                        case 2 -> new double[][]{{x + 9.5, y, z + 5.5, 100, 12}, {x + 38.5, y, z + 8.5, 140, 12}, {x + 1.5, y, z + 18.5, -140, 12}, {x + 8.5, y, z + 38.5, 140, 12}, {x + 1.5, y, z + 38.5, -140, 12}, {x + 5.5, y, z + 32, 0, 5}};
                        case 3 -> new double[][]{{x + 26, y, z + 30, 160, -10}, {x + 34, y, z + 34, 135, -12}, {x + 4, y, z + 20, -90, -10}, {x + 20, y + 5, z + 20, 0, 15}, {x + 20, y + 5, z + 20, 90, 15}};
                        case 4 -> new double[][]{{x + 3, y, z + 20, -90, -30}, {x + 36, y + 13, z + 36, 135, 25}, {x + 20, y, z + 26, 180, -40}, {x + 8, y + 5, z + 8, -45, 5}, {x + 32, y + 10, z + 20, 90, 10}};
                        case 6 -> HomeCellarClientTest.views(x, y, z);
                        default -> new double[][]{{x + 20.5, y, z + 37, 180, -4}, {x + 6, y + 1, z + 36, -140, 0}, {x + 26.5, y, z + 25.5, 140, 10}, {x + 20.5, y, z + 25.5, 180, 25}, {x + 18, y - .8, z + 20.4, 200, -5}};
                    };
                    for (int q = 0; q < v.length; q++) shot(ctx, sp, v[q], "strange_" + BIG[n] + (t == 2 ? "_" + nth : "") + "_" + q);
                }
            }
            for (HomePlan.Kind kind : ROOM) {
                int[] w = server.computeOnServer(s -> HomeClientTest.view(Home.level(s), kind));
                if (w == null) { bad.append("no ").append(kind).append("; "); continue; }
                server.runOnServer(s -> {
                    ServerLevel L = Home.level(s);
                    Home.ensureAt(L, new BlockPos(w[0], w[1], w[2]));
                    // where it's too low to stand: the nearest place it isn't, looking back
                    for (int q = 1, x = w[0], z = w[2]; q < 12 && !L.getBlockState(new BlockPos(w[0], w[1] + 1, w[2])).isAir(); q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
                        BlockPos c = new BlockPos(x + a, w[1], z + b);
                        if (L.getBlockState(new BlockPos(w[0], w[1] + 1, w[2])).isAir() || !L.getBlockState(c).isAir() || !L.getBlockState(c.above()).isAir()) continue;
                        w[0] = x + a; w[2] = z + b; w[3] = (int) Math.toDegrees(Math.atan2(a, -b));
                    }
                    inside(L, kind, w, bad);
                });
                shot(ctx, sp, new double[]{w[0] + .5, w[1] + .1, w[2] + .5, w[3], 8}, "strange_" + kind.name().toLowerCase());
                if (kind == HomePlan.Kind.SQUASH) for (int q = 1; q < 6; q++) shot(ctx, sp, new double[]{w[0] + .5, w[1] + .1, w[2] + .5, w[3] + q * 60, 2}, "strange_squash_" + q);
            }
            crawl(ctx, sp, bad);
        } finally {
            Home.paused = false;
        }
        if (!bad.isEmpty()) throw new AssertionError(bad.toString());
    }

    static int floor(int y) { int k = 0; while (Home.y(k) + 1 < y) k++; return k; }

    static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, double[] q, String name) {
        sp.getServer().runOnServer(s -> me(s).teleportTo(Home.level(s), q[0], q[1], q[2], Set.of(), (float) q[3], (float) q[4], false));
        ctx.waitTicks(14);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(name);
    }

    /** Every doorway of it from the first, and everywhere in it there's floor to stand on. */
    static void through(ServerLevel L, int t, int k, int i, int j, int[] e, int nth, double ms, StringBuilder bad) {
        int x0 = i * S, z0 = j * S, doors = 0, open = 0, all = 0, in = 0, solid = 0;
        Set<Long> got = HomeClientTest.walk(L, new double[]{e[0], e[1], e[2]}, x0, z0, x0 + S, z0 + S);
        StringBuilder miss = new StringBuilder();
        for (int q = 0; q < HIGH[t]; q++) for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) {
            BlockPos p = new BlockPos(x0 + x, Home.y(k + q) + 1, z0 + z);
            boolean air = L.getBlockState(p).getCollisionShape(L, p).isEmpty() && L.getBlockState(p.above()).getCollisionShape(L, p.above()).isEmpty(), edge = x == 1 || z == 1 || x == S - 1 || z == S - 1;
            boolean stood = L.getBlockState(p.below()).isFaceSturdy(L, p.below(), net.minecraft.core.Direction.UP);
            if (!air || !stood) { if (q == 0) solid++; continue; }
            boolean at = got.contains(HomeClientTest.key(p.getX(), p.getZ(), 16 * p.getY()));
            if (edge && t != 2) { doors++; if (at) open++; else miss.append("door ").append(q).append(':').append(x).append(',').append(z).append(' '); }
            all++;
            if (at) in++; else if (miss.length() < 160) miss.append(q).append(':').append(x).append(',').append(z).append(' ');
        }
        System.out.printf("[strange] %s %d at %d %d floor %d: %.0f ms, doorways %d/%d, floor %d/%d %s%n", BIG[t], nth, x0, z0, k, ms, open, doors, in, all, miss);
        if (open < doors) bad.append(BIG[t]).append(" doorways cut off: ").append(miss).append("; ");
        if (t != 1 && t != 5 && in < all * .93) bad.append(BIG[t]).append(" floor cut off ").append(in).append('/').append(all).append(' ').append(miss).append("; ");
    }

    /** From where the picture's taken, the room's every doorway. */
    private static void inside(ServerLevel L, HomePlan.Kind kind, int[] w, StringBuilder bad) {
        int i = Math.floorDiv(w[0], S), j = Math.floorDiv(w[2], S);
        HomePlan p = HomePlan.get(L.getSeed(), w[4], i, j);
        Set<Long> got = HomeClientTest.walk(L, new double[]{w[0], w[1], w[2]}, i * S, j * S, i * S + S - 1, j * S + S - 1);
        Set<Integer> rooms = new HashSet<>();
        int all = 0, in = 0;
        for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) if (p.cell[x][z] == HomePlan.FREE && p.area[x][z] >= 0) {
            BlockPos q = new BlockPos(i * S + x, w[1], j * S + z);
            if (!L.getBlockState(q).getCollisionShape(L, q).isEmpty() || !L.getBlockState(q.above()).getCollisionShape(L, q.above()).isEmpty()) continue;
            all++;
            if (got.contains(HomeClientTest.key(q.getX(), q.getZ(), 16 * w[1]))) { in++; rooms.add((int) p.area[x][z]); }
        }
        System.out.println("[strange] " + kind + " at " + Arrays.toString(w) + " walked " + in + "/" + all + ", rooms " + rooms.size() + "/" + p.areas.size());
        if (rooms.size() < 2) bad.append(kind).append(" can't be left; ");
    }

    /** Somebody wandering about for hours, at a walk: minutes between one strange room and the next, and between big places. (Every step is one block, so corners are counted long.) */
    private static String rate(long seed, int k, StringBuilder bad) {
        Random r = new Random(5);
        int[] at = null;
        for (int x = 0; at == null; x++) if (cell(seed, k, x, 7) == HomePlan.FREE) at = new int[]{x, 7};
        long steps = 0;
        int rooms = 0, bigs = 0, trips = 0;
        Set<Long> been = new HashSet<>();
        long until = System.nanoTime() + 20_000_000_000L;
        double way = r.nextDouble() * 6.28;
        while (steps < 60000 && System.nanoTime() < until) {
            way += r.nextGaussian() * .7;                                                         // on, more or less the way they were going
            int R = 60, W = 2 * R + 1, tx = (int) (Math.cos(way) * 45), tz = (int) (Math.sin(way) * 45);
            int[] from = new int[W * W];
            Arrays.fill(from, -1);
            ArrayDeque<Integer> q = new ArrayDeque<>();
            q.add(R * W + R); from[R * W + R] = R * W + R;
            int best = R * W + R;
            double near = 1e9;
            while (!q.isEmpty()) {
                int c = q.poll(), cx = c / W, cz = c % W;
                double d = Math.hypot(cx - R - tx, cz - R - tz);
                if (d < near) { near = d; best = c; }
                if (d < 2) break;
                for (int f = 0; f < 4; f++) {
                    int u = cx + (f == 1 ? 1 : f == 3 ? -1 : 0), v = cz + (f == 0 ? -1 : f == 2 ? 1 : 0);
                    if (u < 0 || v < 0 || u >= W || v >= W || from[u * W + v] >= 0) continue;
                    int s = cell(seed, k, at[0] + u - R, at[1] + v - R);
                    if (s == HomePlan.WALL || s == HomePlan.SOLID || s == HomePlan.HOLE || s == HomePlan.VOID) continue;
                    from[u * W + v] = c;
                    q.add(u * W + v);
                }
            }
            int ox = at[0], oz = at[1];
            at = new int[]{ox + best / W - R, oz + best % W - R};
            trips++;
            for (int c = best; from[c] != c; c = from[c]) {
                steps++;
                int x = ox + c / W - R, z = oz + c % W - R, i = Math.floorDiv(x, S), j = Math.floorDiv(z, S);
                HomePlan p = HomePlan.get(seed, k, i, j);
                int a = p.area[Math.floorMod(x, S)][Math.floorMod(z, S)];
                if (a < 0) continue;
                HomePlan.Kind kind = p.areas.get(a).kind;
                if (kind.ordinal() >= HomePlan.Kind.SQUASH.ordinal() && been.add(((long) i << 40) ^ ((long) (j & 0xFFFFF) << 12) ^ a)) if (kind.big()) bigs++; else rooms++;
            }
        }
        double min = steps / 4.317 / 60;
        String o = String.format("floor %d: %.0f minutes of walking (%d trips): %d strange rooms, one in %.1f; %d big places, one in %.1f", k, min, trips, rooms, min / Math.max(1, rooms), bigs, min / Math.max(1, bigs));
        if (min < 60) bad.append("the wanderer got stuck: ").append(o).append("; ");
        return o;
    }

    private static int cell(long seed, int k, int x, int z) { return HomePlan.get(seed, k, Math.floorDiv(x, S), Math.floorDiv(z, S)).cell[Math.floorMod(x, S)][Math.floorMod(z, S)]; }

    /** A block somebody had been in is planned exactly as it would be with no strange places at all. */
    private static void plain(long seed, StringBuilder bad) {
        int room = HomePlan.STRANGE_ROOM, place = HomePlan.STRANGE_PLACE, differ = 0, n = 0;
        try {
            HomePlan.PLAIN = Set.of(HomePlan.block(0, 0), HomePlan.block(1, 0));
            for (int turn = 0; turn < 2; turn++) {
                long[] h = new long[8 * 4 * HomePlan.FLOORS];
                for (int pass = 0; pass < 2; pass++) {
                    HomePlan.STRANGE_ROOM = pass == 0 ? turn == 0 ? 2 : 1 : 0;
                    HomePlan.STRANGE_PLACE = pass == 0 ? turn == 0 ? 2 : 1 : 0;
                    HomePlan.forget();
                    for (int i = 0; i < 8; i++) for (int j = 0; j < 4; j++) for (int k = 0; k < HomePlan.FLOORS; k++) {
                        HomePlan p = HomePlan.get(seed, k, i, j);
                        long c = Arrays.deepHashCode(p.cell) * 31L + Arrays.deepHashCode(p.area);
                        for (var a : p.areas) c = c * 31 + a.kind.ordinal();
                        int at = (i * 4 + j) * HomePlan.FLOORS + k;
                        if (pass == 0) h[at] = c; else { n++; if (h[at] != c) differ++; }
                    }
                }
            }
        } finally {
            HomePlan.STRANGE_ROOM = room; HomePlan.STRANGE_PLACE = place; HomePlan.PLAIN = Set.of(); HomePlan.forget();
        }
        System.out.println("[strange] old ground: " + differ + " of " + n + " floors of sections differ");
        if (differ > 0) bad.append("old ground changed: ").append(differ).append(" of ").append(n).append("; ");
    }

    /** Down on your stomach and in, on the keys: the end of the hallway, there and back, and the house in the house. */
    private static void crawl(ClientGameTestContext ctx, TestSingleplayerContext sp, StringBuilder bad) {
        var server = sp.getServer();
        for (int n = 0; n < 3; n++) {
            int t = n;
            int[] e = server.computeOnServer(s -> { BlockPos b = Home.locate(Home.level(s), t < 2 ? BIG[1] : BIG[5], new BlockPos(0, Home.y(HomePlan.GROUND) + 1, 0)).get(0); return new int[]{Math.floorDiv(b.getX(), S) * S, b.getY(), Math.floorDiv(b.getZ(), S) * S}; });
            double[] from = t == 0 ? new double[]{20.5, 9.5, 0} : t == 1 ? new double[]{20.5, 17.5, 180} : new double[]{20.5, 23.5, 180};
            server.runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); me(s).teleportTo(Home.level(s), e[0] + from[0], e[1], e[2] + from[1], Set.of(), (float) from[2], 10, false); });
            ctx.waitTicks(20);
            ctx.getInput().holdKey(o -> o.keyShift);
            ctx.waitTicks(5);
            ctx.getInput().holdKey(o -> o.keyUp);
            ctx.waitTicks(60);
            String pose = server.computeOnServer(s -> me(s).getPose().name());
            ctx.takeScreenshot("strange_crawl_" + t);
            ctx.waitTicks(t == 2 ? 10 : 110);
            ctx.getInput().releaseKey(o -> o.keyUp);
            ctx.getInput().releaseKey(o -> o.keyShift);
            ctx.waitTicks(5);
            double z = server.computeOnServer(s -> me(s).getZ()) - e[2];
            System.out.printf("[strange] crawl %d: %s, from %.1f to %.1f%n", t, pose, from[1], z);
            if (t == 0 && z < 16 || t == 1 && z > 10.2 || t == 2 && z > 20.8) bad.append("couldn't crawl ").append(t).append(" (").append(z).append("); ");
        }
    }
}
