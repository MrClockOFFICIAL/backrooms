package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomePlan;
import net.lal.backrooms.home.HomeProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;

/** Liminal Home: it builds, nothing's left out or cut off on foot, everything stands on something; and what its rooms look like. */
public class HomeClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(s -> { Home.paused = true; me(s).setGameMode(GameType.SPECTATOR); });
            System.out.println("[home] " + server.computeOnServer(s -> {
                ServerLevel L = Home.level(s);
                check(L != null, "no such dimension");
                double ms = 0, most = 0;
                int n = 0, S = HomePlan.S;
                for (int k = 6; k <= 10; k++) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { Home.ensure(L, k, a, b); if (n++ > 8) { ms += Home.lastMs; most = Math.max(most, Home.lastMs); } }
                int[] at = Home.arrival(L, 0, 0);
                check(at != null, "no office to arrive in");
                Set<Long> got = walk(L, new double[]{at[0], at[1], at[2]}, -S, -S, 2 * S - 1, 2 * S - 1);
                StringBuilder o = new StringBuilder(), miss = new StringBuilder(), bad = new StringBuilder();
                for (int k = 7; k <= 9; k++) {
                    HomePlan p = HomePlan.of(L.getSeed(), k, 0, 0);
                    int all = 0, in = 0, missed = 0;
                    for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) {
                        if (p.cell[x][z] != HomePlan.FREE) continue;
                        BlockPos q = new BlockPos(x, Home.y(k) + 1, z);
                        if (!L.getBlockState(q).getCollisionShape(L, q).isEmpty() || !L.getBlockState(q.above()).getCollisionShape(L, q.above()).isEmpty()) continue;
                        all++;
                        if (got.contains(key(x, z, 16 * Home.y(k) + 16))) in++;
                        else if (missed++ < 4) miss.append(k).append(':').append(x).append(',').append(z).append(' ').append(p.areas.get(Math.max(0, p.area[x][z])).kind).append("; ");
                    }
                    o.append(in).append('/').append(all).append(' ');
                    if (in <= all * .97) bad.append("floor ").append(k).append(' ');
                }
                if (!bad.isEmpty()) {
                    for (int k = 6; k <= 10; k++) for (int b = -1; b <= 1; b++) for (int a = -1; a <= 1; a++) {
                        HomePlan p = HomePlan.of(L.getSeed(), k, a, b);
                        StringBuilder w = new StringBuilder("[map] " + k + " " + a + " " + b + " sub " + p.sub + " street " + p.street + "\n");
                        for (int z = 0; z < S; z++) { for (int x = 0; x < S; x++) w.append(got.contains(key(a * S + x, b * S + z, 16 * Home.y(k) + 16)) ? '+' : ".#%/hvlTOSr".charAt(p.cell[x][z])); w.append('\n'); }
                        System.out.println(w);
                    }
                    check(false, bad + ": " + o + miss + " from " + at[0] + "," + at[1] + "," + at[2]);
                }
                return String.format("%.0f ms a section (most %.0f); walked %s missed %s", ms / (n - 9), most, o, miss);
            }));
            StringBuilder missing = new StringBuilder();
            for (HomePlan.Kind kind : HomePlan.Kind.values()) {
                if (kind.ordinal() >= HomePlan.Kind.SQUASH.ordinal()) continue;                 // (the strange ones: HomeStrangeClientTest)
                int[] where = server.computeOnServer(s -> kind == HomePlan.Kind.STREET || kind == HomePlan.Kind.STAIRWELL ? landmark(Home.level(s), kind) : view(Home.level(s), kind));
                if (where == null) { missing.append(kind).append(' '); continue; }
                server.runOnServer(s -> {
                    ServerLevel L = Home.level(s);
                    int S = HomePlan.S;
                    Home.ensureAt(L, new BlockPos(where[0], where[1], where[2]));
                    if (kind == HomePlan.Kind.STREET || kind == HomePlan.Kind.BLACK) for (int a = -2; a <= 2; a++) for (int k = -1; k <= 2; k++) Home.ensure(L, where[4] + k, Math.floorDiv(where[0], S) + a, Math.floorDiv(where[2], S));
                    if (kind == HomePlan.Kind.STAIRWELL) for (int k = 0; k < HomePlan.FLOORS; k++) Home.ensure(L, k, Math.floorDiv(where[0], S), Math.floorDiv(where[2], S));
                    me(s).teleportTo(L, where[0] + .5, where[1] + .1, where[2] + .5, Set.of(), where[3], kind == HomePlan.Kind.STAIRWELL ? 48 : kind == HomePlan.Kind.STREET ? -6 : 7, false);
                });
                ctx.waitTicks(14);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot("home_" + kind.name().toLowerCase());
            }
            int[] front = server.computeOnServer(s -> houseFront(Home.level(s)));
            check(front != null, "no house front inside a house");
            server.runOnServer(s -> { Home.ensureAt(Home.level(s), new BlockPos(front[0], front[1], front[2])); me(s).teleportTo(Home.level(s), front[0] + .5, front[1] + .1, front[2] + .5, Set.of(), front[3], 0, false); });
            ctx.waitTicks(14);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("home_house_front");
            // a street with houses on it: along the road, one house's front, from an upstairs window's height, and in through its door
            int[] st = server.computeOnServer(s -> suburb(Home.level(s)));
            check(st != null, "no street with houses on it");
            server.runOnServer(s -> {
                ServerLevel L = Home.level(s);
                int S = HomePlan.S;
                long t = System.nanoTime();
                for (int a = 0; a < 4; a++) for (int b = 0; b < 2; b++) for (int k = -1; k < 5; k++) Home.ensure(L, st[2] + k, st[0] + a, st[1] + b);
                System.out.println("[home] a street in " + (System.nanoTime() - t) / 1000000 + " ms");
                double y = Home.y(st[2]) + 1;
                Set<Long> got = walk(L, new double[]{st[0] * S + 60, y, st[1] * S + 40}, st[0] * S, st[1] * S, st[0] * S + 4 * S - 1, st[1] * S + 2 * S - 1);
                StringBuilder o = new StringBuilder();
                for (int a = 0; a < 4; a++) for (int b = 0; b < 2; b++) for (int k = 0; k < 2; k++) {
                    HomePlan p = HomePlan.of(L.getSeed(), st[2] + k, st[0] + a, st[1] + b);
                    int all = 0, in = 0;
                    for (int x = 1; x < S; x++) for (int z = 1; z < S; z++) {
                        BlockPos q = new BlockPos((st[0] + a) * S + x, Home.y(st[2] + k) + 1, (st[1] + b) * S + z);
                        if (p.cell[x][z] != HomePlan.FREE || !L.getBlockState(q).getCollisionShape(L, q).isEmpty() || !L.getBlockState(q.above()).getCollisionShape(L, q.above()).isEmpty()) continue;
                        all++;
                        if (got.contains(key(q.getX(), q.getZ(), 16 * q.getY()))) in++;
                    }
                    o.append(in).append('/').append(all).append(' ');
                    check(in >= all * .97, "a street house can't be walked through: " + a + " " + b + " " + k + ": " + o);
                }
                System.out.println("[home] walked the street and its houses " + o);
            });
            double sx = st[0] * HomePlan.S, sz = st[1] * HomePlan.S, sy = Home.y(st[2]) + 1;
            double[][] looks = {{sx + 4, sy, sz + 40, -90, -4}, {sx + 66, sy, sz + 39, 152, -6}, {sx + 50.5, sy, sz + 29, 180, -8}, {sx + 100, sy + 9, sz + 40, 90, 20}, {sx + 10.5, sy, sz + 18.6, 180, 4}, {sx + 156, sy, sz + 36, 72, -4}};
            for (int n = 0; n < looks.length; n++) {
                double[] q = looks[n];
                server.runOnServer(s -> me(s).teleportTo(Home.level(s), q[0], q[1], q[2], Set.of(), (float) q[3], (float) q[4], false));
                ctx.waitTicks(20);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot("home_suburb_" + n);
            }
            // in at a front door and round the house: the hall, and up on the landing
            System.out.println("[home] not found: " + missing);
            // the command, the name of the place, and the ground going on under a player's feet
            server.runOnServer(s -> Home.paused = false);
            server.runCommand("execute as @p run backrooms go liminal_home");
            ctx.waitTicks(160);
            server.runOnServer(s -> {
                ServerPlayer p = me(s);
                ServerLevel L = Home.level(s);
                check(p.level() == L, "the command went to " + p.level().dimension().identifier());
                System.out.println("[home] " + Home.where(L, p.blockPosition()));
                check(Home.where(L, p.blockPosition()).startsWith("Liminal Home, an office, ground floor"), Home.where(L, p.blockPosition()));
                check(Home.Data.get(L).hasKey(HomePlan.GROUND + "|1|1"), "nothing built next door");
                check(L.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.LivingEntity.class), e -> !(e instanceof ServerPlayer)).isEmpty(), "something's here");
            });
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot("home_arrival");
        } finally {
            Home.paused = false;
        }
    }

    /** Across the room from a house front with its door, a little to one side. */
    static int[] houseFront(ServerLevel L) {
        int S = HomePlan.S;
        for (int q = 0; q < 14; q++) for (int i = -q; i <= q; i++) for (int j = -q; j <= q; j++) for (int k = 5; k < 11; k++) {
            if (Math.max(Math.abs(i), Math.abs(j)) != q) continue;
            HomePlan p = HomePlan.get(L.getSeed(), k, i, j);
            for (HomePlan.Area a : p.areas) {
                int f = HomePlan.houseFront(a);
                if (f < 0 || Math.min(a.w(), a.d()) < 5) continue;
                int[] d = new net.lal.backrooms.home.HomeRooms(p).house;
                if (d == null || (f == 0) != (d[2] == 2)) continue;
                int x = f == 0 ? d[0] + 2 : d[0] + 5, z = f == 0 ? d[1] + 5 : d[1] + 2;
                if (x >= S || z >= S || p.cell[x][z] != HomePlan.FREE) continue;
                return new int[]{i * S + x, Home.y(k) + 1, j * S + z, f == 0 ? 158 : 112, k};
            }
        }
        return null;
    }

    /** The nearest street with houses on it: its first section, and its floor. */
    static int[] suburb(ServerLevel L) {
        for (int q = 0; q < 30; q++) for (int i = -q; i <= q; i++) for (int j = -q; j <= q; j++) if (Math.max(Math.abs(i), Math.abs(j)) == q && Math.floorMod(i, 4) == 0 && HomePlan.suburb(L.getSeed(), HomePlan.GROUND, i, j) == 1) return new int[]{i, j, HomePlan.GROUND};
        return null;
    }

    /** The street from one end of it, looking along; the endless stairwell from its edge, looking down. */
    static int[] landmark(ServerLevel L, HomePlan.Kind kind) {
        int S = HomePlan.S;
        for (int q = 0; q < 14; q++) for (int i = -q; i <= q; i++) for (int j = -q; j <= q; j++) for (int k = 0; k < HomePlan.FLOORS; k++) {
            if (Math.max(Math.abs(i), Math.abs(j)) != q) continue;
            HomePlan p = HomePlan.get(L.getSeed(), k, i, j);
            if (kind == HomePlan.Kind.STREET) { if (p.street == 1 && p.half == 0 || p.sub == 1 && p.side == 0 && Math.floorMod(i, 4) == 0) return new int[]{i * S + 2, Home.y(k) + 1, j * S + 20, -90, k}; continue; }
            if (k < 7 || p.areas.stream().noneMatch(a -> a.kind == kind)) continue;
            double mx = 0, mz = 0, best = 1e9;
            int n = 0, bx = 0, bz = 0;
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) if (p.cell[x][z] == HomePlan.HOLE) { mx += x; mz += z; n++; }
            if (n == 0) continue;
            mx /= n; mz /= n;
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) if (p.cell[x][z] == HomePlan.FREE) { double d = Math.abs(Math.hypot(x - mx, z - mz) - 4); if (d < best && p.area[x][z] >= 0 && p.areas.get(p.area[x][z]).kind == kind) { best = d; bx = x; bz = z; } }
            return new int[]{i * S + bx, Home.y(k) + 1, j * S + bz, (int) Math.toDegrees(Math.atan2(-(mx - bx), mz - bz)), k};
        }
        return null;
    }

    /** Somewhere to stand for a picture of a sort of room: the longest look in one, with most in it. {x, y, z, yaw, floor}. */
    static int[] view(ServerLevel L, HomePlan.Kind kind) {
        int S = HomePlan.S;
        long until = System.nanoTime() + (kind.ordinal() >= HomePlan.Kind.SQUASH.ordinal() ? 40_000_000_000L : 6_000_000_000L);           // (the strange ones are rarer)
        int[] v = null;
        double best = 0;
        int seen = 0;
        for (int q = 0; q < 40 && System.nanoTime() < until && seen < 6; q++) for (int i = -q; i <= q; i++) for (int j = -q; j <= q; j++) for (int k = 0; k < HomePlan.FLOORS; k++) {
            if (Math.max(Math.abs(i), Math.abs(j)) != q || seen >= 6 || System.nanoTime() > until) continue;
            HomePlan p = HomePlan.get(L.getSeed(), k, i, j);
            for (int n = 0; n < p.areas.size(); n++) {
                HomePlan.Area a = p.areas.get(n);
                if (a.kind != kind) continue;
                seen++;
                var things = new net.lal.backrooms.home.HomeRooms(p).things;
                for (int x = a.x0 + 1; x < Math.min(S, a.x1); x++) for (int z = a.z0 + 1; z < Math.min(S, a.z1); z++) {
                    if (p.cell[x][z] != HomePlan.FREE || p.area[x][z] != n) continue;
                    int fx = x, fz = z;
                    if (things.stream().anyMatch(t -> t.y() < 3 && Math.abs(t.x() - fx) + Math.abs(t.z() - fz) < (kind.ordinal() >= HomePlan.Kind.SQUASH.ordinal() ? 1 : 2))) continue;
                    for (int d = 0; d < 8; d++) {
                        double yaw = d * 45 + 14, dx = -Math.sin(Math.toRadians(yaw)), dz = Math.cos(Math.toRadians(yaw)), r = 0, more = 0;
                        for (int o = -36; o <= 36; o += 12) {                                    // (how open it is over the whole width of the picture)
                            double ox = -Math.sin(Math.toRadians(yaw + o)), oz = Math.cos(Math.toRadians(yaw + o)), l = 0;
                            while (l < 9) {
                                int u = (int) Math.floor(x + .5 + ox * l), w = (int) Math.floor(z + .5 + oz * l);
                                if (u < 0 || w < 0 || u >= S || w >= S || p.cell[u][w] == HomePlan.WALL || p.cell[u][w] == HomePlan.SOLID) break;
                                l += .5;
                            }
                            r += l / 4;
                        }
                        for (var t : things) { double ax = t.x() - x, az = t.z() - z, l = Math.hypot(ax, az); if (l > 1.5 && l < 11 && t.x() > a.x0 && t.x() < a.x1 && t.z() > a.z0 && t.z() < a.z1 && (ax * dx + az * dz) / l > .78) more += 2; }
                        if (Math.min(r, 14) + Math.min(more, 14) > best) { best = Math.min(r, 14) + Math.min(more, 14); v = new int[]{i * S + x, Home.y(k) + 1, j * S + z, (int) yaw, k}; }
                    }
                }
            }
        }
        return v;
    }

    static long key(int x, int z, int h) { return ((long) x + 100000) << 40 | ((long) z + 100000) << 16 | h + 4096; }

    /** Everywhere a walking player gets to, by the tops of what they stand on: a jump up of one, a drop of three. (Doors open.) */
    static Set<Long> walk(ServerLevel L, double[] from, int x0, int z0, int x1, int z1) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int[] s = {(int) from[0], (int) from[2], (int) from[1] * 16};
        q.add(s);
        seen.add(key(s[0], s[1], s[2]));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                if (x < x0 || z < z0 || x > x1 || z > z1) continue;
                int hy = Math.floorDiv(c[2], 16);
                for (int y = hy + 1; y >= hy - 4; y--) {
                    double[] b = span(L, m.set(x, y, z));
                    if (b == null) continue;
                    int top = (int) Math.round((y + b[1]) * 16);
                    if (top - c[2] > 18) continue;
                    if (!clear(L, m, x, z, top) || top > c[2] && !clear(L, m, c[0], c[1], top) || top <= c[2] && !clear(L, m, x, z, c[2])) { if (top <= c[2]) break; continue; }
                    if (c[2] - top > 56) break;
                    if (seen.add(key(x, z, top))) q.add(new int[]{x, z, top});
                    break;
                }
            }
        }
        return seen;
    }

    private static double[] span(ServerLevel L, BlockPos p) {
        BlockState s = L.getBlockState(p);
        if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) return null;
        var c = s.getCollisionShape(L, p);
        return c.isEmpty() ? null : new double[]{c.min(Direction.Axis.Y), c.max(Direction.Axis.Y)};
    }

    private static boolean clear(ServerLevel L, BlockPos.MutableBlockPos m, int x, int z, int feet) {
        double lo = feet / 16. + .01, hi = lo + 1.78;
        for (int y = (int) Math.floor(lo); y <= Math.floor(hi); y++) {
            double[] b = span(L, m.set(x, y, z));
            if (b != null && y + b[0] < hi && y + b[1] > lo) return false;
        }
        return true;
    }
}
