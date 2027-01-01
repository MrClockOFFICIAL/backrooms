package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.level0.HomeBlocks;
import net.lal.backrooms.level0.L0Config;
import net.lal.backrooms.level0.L0Planner;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Beta 1.1.1's furnished rooms in Level 0: how common the new zones are (against the weight) and that nothing is shut in
 * or changed about the older kinds, then one section built for each of the six kinds of room and photographed.
 */
public class HomeRoomsClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 800;
    private static final String[] THEMES = {"piano_room", "dining_room", "laundry_storage", "lounge", "conference_room", "red_hall"};

    @Override
    public void runTest(ClientGameTestContext ctx) {
        BackroomsGenerator.legacyPlanner = false;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        Level0Basement.never = BackroomsGenerator.noStairs = true;
        net.lal.backrooms.level0.L0Style.force = net.lal.backrooms.level0.L0Style.ROOMS;
        stats();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p resistance 99999 4 true");
            server.runCommand("effect give @p night_vision 99999 0 true");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            BackroomsGenerator.recordFloors = true;
            BlockPos gen = new BlockPos(30 * BackroomsGenerator.TILE + 100, 1, 30 * BackroomsGenerator.TILE + 100);
            tp(ctx, server, gen.getX() + 0.5, 3, gen.getZ() + 0.5, 0, 0);
            Layout first = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(5), false));
            check(first != null && first.v2, "no new-style section");
            int base = first.origin.getY();
            long seed = server.computeOnServer(s -> s.overworld().getSeed());
            Set<Integer> shotIdx = new HashSet<>();
            int[] want = {HomeBlocks.I_PIANO, HomeBlocks.I_FIREPLACE, HomeBlocks.I_FRAME_CARVED, HomeBlocks.I_FRAME_PATCH, HomeBlocks.I_FRAME_MINT, HomeBlocks.I_WINDOW,
                    HomeBlocks.I_TABLE, HomeBlocks.I_SOFA, HomeBlocks.I_NAVY, HomeBlocks.I_WASHER, HomeBlocks.I_BARREL, HomeBlocks.I_PAINTING, HomeBlocks.I_EASEL,
                    HomeBlocks.I_WHEEL, HomeBlocks.I_PLANKS, HomeBlocks.I_BOOKSHELF, HomeBlocks.I_SAFE, HomeBlocks.I_BENCH, HomeBlocks.I_TYRE};
            for (int ti = 0; ti < THEMES.length; ti++) {
                String theme = THEMES[ti];
                net.lal.backrooms.level0.L0Home.force = theme;
                int ftx = -1, ftz = -1;
                search:
                for (int tx = 40 + ti * 12; tx < 120; tx++)
                    for (int tz = 40; tz < 44; tz++) {
                        Layout L = L0PlanClientTest.plain(seed, net.lal.backrooms.level0.L0Style.ROOMS, tx, tz);
                        for (int i = 0; i < L.zones.size(); i++) {
                            int[] z = L.zones.get(i);
                            if (theme.equals(L.zoneVariants.get(i)) && z[2] - z[0] >= 24 && z[3] - z[1] >= 24) { ftx = tx; ftz = tz; break search; }
                        }
                    }
                check(ftx >= 0, "no section has a " + theme + " zone");
                int fx = ftx, fz = ftz;
                Layout L = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), fx, fz, 0, base, null, RandomSource.create(7)));
                if (L == null) L = BackroomsGenerator.builtFloors.get(fx + "," + fz + "@" + base);
                check(L != null, "the " + theme + " section wasn't built");
                int pieces = 0;
                Map<Integer, Integer> byIdx = new LinkedHashMap<>();
                for (int[] e : L.extras) if (e[3] == BackroomsGenerator.K_HOME) { pieces++; byIdx.merge(e[5], 1, Integer::sum); }
                System.out.printf(Locale.ROOT, "[home] %s: section %d,%d, %d furnishings by kind %s%n", theme, ftx, ftz, pieces, byIdx);
                check(pieces > 0, theme + " has no furnishings");
                // a piece really is in the world
                final Layout built = L;
                int[] sample = built.extras.stream().filter(e -> e[3] == BackroomsGenerator.K_HOME && HomeBlocks.blocksWalking(e[5])).findFirst().orElseThrow();
                BlockPos sp0 = built.origin.offset(sample[0], sample[1], sample[2]);
                boolean there = server.computeOnServer(s -> s.overworld().getBlockState(sp0).getBlock() == HomeBlocks.BY_INDEX.get(sample[5]));
                check(there, theme + ": a piece wasn't placed in the world at " + sp0);

                // photos: an overview of the zone, and a close one of each kind of piece it has that we haven't shown
                String last = theme;
                for (int i = 0; i < L.zones.size(); i++) {
                    int[] z = L.zones.get(i);
                    if (!theme.equals(L.zoneVariants.get(i)) || z[2] - z[0] < 24) continue;
                    BlockPos o = built.origin;
                    Vec3 mid = new Vec3(o.getX() + (z[0] + z[2]) / 2.0, o.getY() + 2.0, o.getZ() + (z[1] + z[3]) / 2.0);
                    BlockPos st = server.computeOnServer(s -> clearView(s.overworld(), o.getX() + z[0] + 1, o.getZ() + z[1] + 1, o.getX() + z[2] - 1, o.getZ() + z[3] - 1, o.getY() + 1, mid, 16));
                    if (st != null) { look(ctx, server, st.getX() + 0.5, st.getY(), st.getZ() + 0.5, mid); snap(ctx, sp, theme + "_overview"); }
                    break;
                }
                for (int idx : want) {
                    if (shotIdx.contains(idx)) continue;
                    int[] best = null;
                    for (int[] e : built.extras) if (e[3] == BackroomsGenerator.K_HOME && e[5] == idx && (idx != HomeBlocks.I_FRAME_CARVED && idx != HomeBlocks.I_FRAME_PATCH && idx != HomeBlocks.I_FRAME_MINT || e[6] == 2)) { best = e; break; }
                    if (best == null) continue;
                    BlockPos o = built.origin;
                    Vec3 at = new Vec3(o.getX() + best[0] + 0.5, o.getY() + best[1] + (idx == HomeBlocks.I_FRAME_CARVED ? 0.6 : 0.4), o.getZ() + best[2] + 0.5);
                    int ax = o.getX() + best[0], az = o.getZ() + best[2];
                    BlockPos st = server.computeOnServer(s -> clearView(s.overworld(), ax - 6, az - 6, ax + 6, az + 6, o.getY() + 1, at, 5.5));
                    if (st == null) continue;
                    look(ctx, server, st.getX() + 0.5, st.getY(), st.getZ() + 0.5, at);
                    snap(ctx, sp, "piece_" + idx + "_" + theme);
                    shotIdx.add(idx);
                }
            }
            net.lal.backrooms.level0.L0Home.force = null;
        }
        Level0Basement.never = BackroomsGenerator.noStairs = false;
        net.lal.backrooms.level0.L0Style.force = null;
    }

    /** Many plans: how common furnished zones are, the rates of the older kinds, and that nothing is shut in. */
    private static void stats() {
        java.util.Arrays.fill(L0Planner.KIND_COUNT, 0);
        int plans = 0, shut = 0, tiny = 0, furnishedZones = 0, zones = 0, garage = 0, labs = 0, unusualZones = 0, pieces = 0;
        double fArea = 0, totArea = 0;
        Map<String, Integer> variants = new LinkedHashMap<>();
        for (long seed = 1; seed <= 6; seed++)
            for (int tx = 0; tx < 6; tx++)
                for (int k = 0; k < L0Config.FLOORS; k += 2) {
                    Layout L = L0PlanClientTest.make(seed * 7919, net.lal.backrooms.level0.L0Style.ROOMS, tx, (int) seed, k, new int[]{1, 1, 1, 1});
                    plans++;
                    for (int i = 0; i < L.zones.size(); i++) {
                        int[] z = L.zones.get(i);
                        double a = (double) (z[2] - z[0]) * (z[3] - z[1]);
                        zones++;
                        totArea += a;
                        String v = L.zoneVariants.get(i);
                        if (z[4] == L0Planner.Kind.FURNISHED.ordinal()) { furnishedZones++; fArea += a; variants.merge(v, 1, Integer::sum); }
                        if (z[4] == L0Planner.Kind.UNUSUAL.ordinal()) {
                            unusualZones++;
                            if (v.equals("garage_street")) garage++;
                            if (v.equals("laboratory")) labs++;
                        }
                    }
                    for (int[] e : L.extras) if (e[3] == BackroomsGenerator.K_HOME) pieces++;
                    { int lost = pockets(L); if (lost > 0) tiny++; if (lost > 3) shut++; }
                }
        System.out.printf(Locale.ROOT, "[home] %d floor plans, %d zones: furnished %d zones (%.1f%% of zones, %.1f%% of area) %s; unusual %d (garage street %d = %.2f%% of zones, labs %d = %.2f%%); %d furnishings; floors with an unreachable cell or two %d (more than three cells: %d)%n",
                plans, zones, furnishedZones, 100.0 * furnishedZones / zones, 100 * fArea / totArea, variants, unusualZones, garage, 100.0 * garage / zones, labs, 100.0 * labs / zones, pieces, tiny, shut);
        check(furnishedZones > 0, "no furnished zones at all");
        check(shut == 0, shut + " floors have shut-in pockets of more than three cells");
    }

    private static boolean open(Layout L, int x, int z) {
        return L.airTop[x][z] >= 2 && !L.noFloor[x][z] && !L.pit[x][z];
    }

    /** Open columns on a plan (furniture counted as in the way) not reachable from the first open one. */
    private static int pockets(Layout L) {
        int n = BackroomsGenerator.SIZE;
        boolean[][] block = new boolean[n][n];
        for (int[] e : L.extras)
            if ((e[1] == 1 || e[1] == 2) && (e[3] == BackroomsGenerator.K_PROP || e[3] == BackroomsGenerator.K_HOME && HomeBlocks.blocksWalking(e[5]))) block[e[0]][e[2]] = true;
        boolean[][] seen = new boolean[n][n];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int total = 0;
        for (int x = 1; x < n - 1; x++)
            for (int z = 1; z < n - 1; z++)
                if (open(L, x, z) && !block[x][z]) {
                    total++;
                    if (q.isEmpty() && !seen[x][z]) { seen[x][z] = true; q.add(new int[]{x, z}); }
                }
        int got = q.size();
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p[0] + d[0], z = p[1] + d[1];
                if (x < 1 || z < 1 || x >= n - 1 || z >= n - 1 || seen[x][z] || !open(L, x, z) || block[x][z]) continue;
                seen[x][z] = true;
                got++;
                q.add(new int[]{x, z});
            }
        }
        if (total - got > 0) {
            int x0 = n, z0 = n, x1 = 0, z1 = 0;
            for (int x = 1; x < n - 1; x++)
                for (int z = 1; z < n - 1; z++)
                    if (open(L, x, z) && !block[x][z] && !seen[x][z]) { x0 = Math.min(x0, x); z0 = Math.min(z0, z); x1 = Math.max(x1, x); z1 = Math.max(z1, z); }
            StringBuilder sb = new StringBuilder();
            for (int z = Math.max(0, z0 - 2); z <= Math.min(n - 1, z1 + 2); z++) {
                for (int x = Math.max(0, x0 - 2); x <= Math.min(n - 1, x1 + 2); x++)
                    sb.append(!open(L, x, z) ? '#' : block[x][z] ? 'F' : seen[x][z] ? '.' : 'o');
                sb.append('\n');
            }
            System.out.printf(Locale.ROOT, "[home] pocket %d cells, box %d,%d..%d,%d floor %d%n%s", total - got, x0, z0, x1, z1, L.floorIndex, sb);
        }
        return total - got;
    }

    private static boolean standable(ServerLevel lv, BlockPos p) {
        return lv.getBlockState(p).getCollisionShape(lv, p).isEmpty() && lv.getBlockState(p.above()).getCollisionShape(lv, p.above()).isEmpty()
                && lv.getBlockState(p.below()).isFaceSturdy(lv, p.below(), Direction.UP);
    }

    private static BlockPos clearView(ServerLevel lv, int x0, int z0, int x1, int z1, int y, Vec3 at, double maxDist) {
        BlockPos best = null;
        double bestD = -1;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                BlockPos p = new BlockPos(x, y, z);
                Vec3 eye = new Vec3(x + 0.5, y + 1.62, z + 0.5);
                double d = eye.distanceTo(at);
                if (d <= bestD || d > maxDist || d < 2.5 || !standable(lv, p)) continue;
                var hit = lv.clip(new net.minecraft.world.level.ClipContext(eye, at, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS && hit.getLocation().distanceTo(at) > 1.5) continue;
                best = p;
                bestD = d;
            }
        return best;
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        tp(ctx, server, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(20);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(200);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
