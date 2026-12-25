package net.lal.backrooms.test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.Strata;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.offices.OfficePlan;
import net.lal.backrooms.offices.Offices;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The newer areas of the Office Floors: nothing cut off in the plans, the big spaces can be walked from floor to floor, old ground keeps its plans, everything can be located; and pictures. */
public class OfficeAreasClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(s -> { Offices.paused = true; me(s).setGameMode(GameType.SPECTATOR); });
            System.out.println("[areas] " + server.computeOnServer(s -> {
                long seed = Level0Dimension.level(s).getSeed(), t = System.nanoTime();
                Map<OfficePlan.Kind, Integer> kinds = new EnumMap<>(OfficePlan.Kind.class);
                Map<String, Integer> rare = new TreeMap<>();
                int cut = 0, all = 0;
                StringBuilder where = new StringBuilder();
                for (int f = 0; f < 6; f++) for (int i = -9; i < 9; i++) for (int j = -9; j < 9; j++) {
                    OfficePlan p = OfficePlan.of(seed, f, i, j);
                    int[] r = p.reach();
                    all++;
                    if (r[0] < r[1] * .985) { cut++; if (where.length() < 400) where.append(f).append(' ').append(i).append(' ').append(j).append(p.hall == null ? "" : " " + p.hall.kind()).append(' ').append(r[0]).append('/').append(r[1]).append("; "); }
                    for (OfficePlan.Area a : p.areas) { kinds.merge(a.kind, 1, Integer::sum); if (a.rare != null) rare.merge(a.rare, 1, Integer::sum); }
                }
                String o = all + " sections in " + (System.nanoTime() - t) / 1000000 + " ms, cut off " + cut + " (" + where + ") " + kinds + " " + rare;
                System.out.println("[areas] " + o);
                check(cut <= all * .004, "cut off: " + o);
                for (OfficePlan.Kind k : OfficePlan.Kind.values()) check(kinds.getOrDefault(k, 0) > 0, "there is no " + k);
                return "planned";
            }));
            // each big space, from its lowest floor to its highest on foot
            StringBuilder missing = new StringBuilder();
            for (OfficePlan.Kind k : new OfficePlan.Kind[]{OfficePlan.Kind.ATRIUM, OfficePlan.Kind.MEZZANINE, OfficePlan.Kind.AUDITORIUM}) {
                int[] at = server.computeOnServer(s -> {
                    ServerLevel L = Level0Dimension.level(s);
                    int[] g = null;
                    for (int f = 0; f < 5 && g == null; f++) { int[] q = Offices.find(L.getSeed(), f, 0, 0, 14, (p, a) -> a.kind == k); if (q != null) g = new int[]{f, q[0], q[1]}; }
                    check(g != null, "no " + k);
                    OfficePlan p = OfficePlan.of(L.getSeed(), g[0], g[1], g[2]);
                    var h = p.hall;
                    for (int f = h.lo(); f <= h.hi(); f++) Offices.ensure(L, f, g[1], g[2]);
                    int[] c = h.cell(k == OfficePlan.Kind.AUDITORIUM ? 11 : 2, k == OfficePlan.Kind.AUDITORIUM ? 8 : 23);
                    BlockPos from = new BlockPos(g[1] * 64 + c[0], Offices.y(h.lo()) + 1, g[2] * 64 + c[1]);
                    Set<Long> got = OfficesClientTest.walk(L, from, g[1] * 64, g[2] * 64);
                    StringBuilder o = new StringBuilder();
                    boolean ok = true;
                    for (int f = h.lo(); f <= h.hi(); f++) {
                        OfficePlan q = OfficePlan.of(L.getSeed(), f, g[1], g[2]);
                        int n = 0, in = 0;
                        for (int x = h.x() + 1; x < h.x() + h.w(); x++) for (int z = h.z() + 1; z < h.z() + h.d(); z++) if (q.cell[x][z] == OfficePlan.FREE) { n++; if (got.contains(new BlockPos(g[1] * 64 + x, Offices.y(f) + 1, g[2] * 64 + z).asLong())) in++; }
                        o.append(in).append('/').append(n).append(' ');
                        ok &= in > n * .9;
                    }
                    System.out.println("[areas] " + k + " walked " + o);
                    check(ok, k + " can't be walked: " + o);
                    return new int[]{g[1], g[2], h.lo(), h.hi()};
                });
                for (int shot = 0; shot < 3; shot++) {
                    int n = shot;
                    server.runOnServer(s -> {
                        ServerLevel L = Level0Dimension.level(s);
                        var h = OfficePlan.of(L.getSeed(), at[2], at[0], at[1]).hall;
                        double[] v = k == OfficePlan.Kind.ATRIUM ? n == 0 ? new double[]{23, 23, 1, 0, -28} : n == 1 ? new double[]{23, 22, 7 * (at[3] - at[2]) + 1, 0, 40} : new double[]{12, 24, 8, 0, 8}
                                : k == OfficePlan.Kind.MEZZANINE ? n == 0 ? new double[]{28, 24, 1, 0, -10} : n == 1 ? new double[]{27, 3, 8, 2, 22} : new double[]{8, 24, 1, 0, -8} : n == 0 ? new double[]{11, 26, 9, 0, 28} : n == 1 ? new double[]{4, 3, 3, 2, -8} : new double[]{19, 9, 1, 2, -14};
                        int[] c = h.cell((int) v[0], (int) v[1]), to = h.cell(h.A() / 2, n == 1 && k != OfficePlan.Kind.ATRIUM ? h.B() - 4 : 4);
                        double x = at[0] * 64 + c[0] + .5, z = at[1] * 64 + c[1] + .5;
                        float yaw = (float) Math.toDegrees(Math.atan2(-(to[0] - c[0]), to[1] - c[1]));
                        me(s).teleportTo(L, x, Offices.y(at[2]) + v[2] + .1, z, Set.of(), yaw, (float) v[4], false);
                    });
                    ctx.waitTicks(16);
                    sp.getConnection().waitForChunksRender();
                    ctx.takeScreenshot("areas_" + k.name().toLowerCase() + "_" + n);
                }
            }
            for (String t : new String[]{"CAFETERIA", "CALLS", "BOARDROOM", "NURSE", "MOTHERS", "GYM", "SUPPLY", "BOILER", "AIR", "LOADING", "SECURITY", "PRINT", "PHONES", "GALLERY", "PARKING", "SHRINK", "lawn", "flooded", "sheets", "seventies"}) {
                boolean seen = server.computeOnServer(s -> {
                    ServerLevel L = Level0Dimension.level(s);
                    int f = t.equals("PARKING") ? 0 : 1;
                    int[] g = Offices.find(L.getSeed(), f, 0, 0, 24, (p, a) -> (t.equals(a.kind.name()) || t.equals(a.rare)) && !a.dark && !a.decayed);
                    if (g == null) return false;
                    Offices.ensure(L, f, g[0], g[1]);
                    OfficePlan p = OfficePlan.of(L.getSeed(), f, g[0], g[1]);
                    OfficePlan.Area A = p.areas.get(g[2]);
                    double best = -1;
                    int[] v = null;
                    float yaw = 0;
                    for (int x = Math.max(1, A.x0 + 1); x < Math.min(63, A.x1); x++) for (int z = Math.max(1, A.z0 + 1); z < Math.min(63, A.z1); z++) {
                        if (p.area[x][z] != g[2] || p.cell[x][z] != OfficePlan.FREE) continue;
                        for (int d = 0; d < 12; d++) {
                            double dx = -Math.sin(Math.toRadians(d * 30 + 12)), dz = Math.cos(Math.toRadians(d * 30 + 12)), r = 0, side = 0;
                            while (r < 18) {
                                int u = (int) Math.floor(x + .5 + dx * r), q = (int) Math.floor(z + .5 + dz * r);
                                if (u < 0 || q < 0 || u > 63 || q > 63 || p.area[u][q] != g[2] || p.cell[u][q] == OfficePlan.WALL || p.cell[u][q] == OfficePlan.SOLID || r < 3 && p.cell[u][q] != OfficePlan.FREE) break;
                                r += .5;
                            }
                            for (OfficePlan.Thing q : p.things) { double ax = q.x() - x, az = q.z() - z, l = Math.hypot(ax, az); if (l > 2 && l < r + 1 && q.y() < 4 && (ax * dx + az * dz) / l > .8) side += q.y() > 1 ? .6 : 1; }
                            double score = t.equals("SHRINK") ? r * 3 : r * .6 + Math.min(16, side);
                            if (t.equals("SHRINK") && (OfficePlan.ceiling(A, x, z) < 5 || r < 14)) score = -2;
                            if (r > 3 && score > best) { best = score; v = new int[]{x, z}; yaw = d * 30 + 12; }
                        }
                    }
                    for (OfficePlan.Thing q : p.things) if (t.equals("SECURITY") && q.name().equals("camera_wall") && p.area[q.x()][q.z()] == g[2]) {
                        int[] dx = {0, 1, 0, -1}, dz = {-1, 0, 1, 0};
                        v = new int[]{q.x() + dx[q.f() + 1 & 3] + dx[q.f()] * 4, q.z() + dz[q.f() + 1 & 3] + dz[q.f()] * 4};
                        yaw = q.f() * 90;
                    }
                    if (v == null) return false;
                    me(s).teleportTo(L, p.i * 64 + v[0] + .5, Offices.y(f) + 1.1, p.j * 64 + v[1] + .5, Set.of(), yaw, 9, false);
                    return true;
                });
                if (!seen) { missing.append(t).append("; "); continue; }
                ctx.waitTicks(12);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot("areas_" + t.toLowerCase());
            }
            System.out.println("[areas] not pictured: " + missing);
            check(missing.length() < 24, "not found: " + missing);
            // located, each of them, on some floor
            server.runOnServer(s -> {
                ServerLevel L = Level0Dimension.level(s);
                for (String t : new String[]{"cafeteria", "call_centre", "atrium", "auditorium", "mezzanine", "security_room", "boiler_room", "window_gallery"}) check(!Offices.locate(L, t, new BlockPos(0, Offices.y(1) + 1, 0)).isEmpty(), "can't locate " + t);
                // ground that was built before keeps the plan it had
                java.util.Set<Long> was = OfficePlan.OLD;
                java.util.Set<Long> old = new java.util.HashSet<>();
                for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) old.add(OfficePlan.column(i, j));
                OfficePlan.OLD = java.util.Set.copyOf(old);
                OfficePlan.forget();
                for (int f = 0; f < Strata.OFFICE_COUNT; f++) for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) for (OfficePlan.Area a : OfficePlan.of(L.getSeed(), f, i, j).areas)
                    check(a.kind.ordinal() <= OfficePlan.Kind.SUNKEN.ordinal() && !java.util.List.of("lawn", "flooded", "sheets", "seventies").contains("" + a.rare), "a new " + a.kind + " on old ground");
                OfficePlan.OLD = was;
                OfficePlan.forget();
            });
        } finally {
            Offices.paused = false;
        }
    }
}
