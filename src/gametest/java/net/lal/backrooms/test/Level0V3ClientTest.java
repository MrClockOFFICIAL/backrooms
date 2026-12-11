package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.level0.L0Planner;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Beta 1.2's Level 0 (V3): one main floor, no tower. Stage 2 checks grow here as the height model is built. */
public class Level0V3ClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 1200;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        BackroomsGenerator.legacyPlanner = false;
        BackroomsGenerator.v2Only = false;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        Level0Basement.never = true;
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
            int tx = 30, tz = 30;
            BlockPos gen = new BlockPos(tx * BackroomsGenerator.TILE + 100, 1, tz * BackroomsGenerator.TILE + 100);
            tp(ctx, server, gen.getX() + 0.5, 3, gen.getZ() + 0.5, 0, 0);
            Layout main = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(5), false));
            check(main != null && main.v3, "the generator didn't build a V3 section");
            BackroomsTiles tiles = server.computeOnServer(s -> BackroomsTiles.get(s.overworld()));
            check(tiles.isV3(tx, tz) && !tiles.isV2(tx, tz), "the section isn't marked V3 (and only V3)");
            int base = main.origin.getY();
            Layout none = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), tx, tz, 1, base, null, RandomSource.create(9)));
            check(none == null, "a V3 section grew a second stacked floor");
            Layout east = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), tx + 1, tz, 0, base, null, RandomSource.create(4)));
            check(east != null && east.v3, "the neighbour wasn't built as V3");
            check(east.origin.getY() == base, "the neighbour's main floor isn't at the same height");
            check(east.boundaryOpenings > 0, "no doorways between the section and its neighbour");
            int lost = server.computeOnServer(s -> unreachable(s.overworld(), main.origin, main.spawn));
            System.out.printf(Locale.ROOT, "[level0v3] main floor: %d zones, %d standable columns not reachable, neighbour openings %d%n", main.zones.size(), lost, east.boundaryOpenings);
            check(lost < 40, lost + " columns cut off on the main floor");
            Map<String, int[]> seen = new LinkedHashMap<>();
            for (int i = 0; i < main.zones.size(); i++) {
                int[] z = main.zones.get(i);
                String v = main.zoneVariants.get(i).isEmpty() ? L0Planner.Kind.values()[z[4]].name().toLowerCase(Locale.ROOT) : main.zoneVariants.get(i);
                if (!seen.containsKey(v) && z[2] - z[0] > 14 && z[3] - z[1] > 14) seen.put(v, new int[]{z[0], z[1], z[2], z[3], 0});
            }
            for (var e : seen.entrySet()) {
                int[] z = e.getValue();
                BlockPos o = main.origin;
                Vec3 mid = new Vec3(o.getX() + (z[0] + z[2]) / 2.0, o.getY() + 2.5, o.getZ() + (z[1] + z[3]) / 2.0);
                BlockPos stand = server.computeOnServer(s -> standNear(s.overworld(), o, z));
                if (stand == null) continue;
                look(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, mid);
                snap(ctx, sp, "v3_zone_" + e.getKey());
            }
        }
        Level0Basement.never = false;
    }

    private static int pockets(Layout L) {
        int n = BackroomsGenerator.SIZE;
        boolean[][] seen = new boolean[n][n];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int total = 0;
        for (int x = 1; x < n - 1; x++)
            for (int z = 1; z < n - 1; z++)
                if (open(L, x, z)) {
                    total++;
                    if (q.isEmpty() && !seen[x][z]) { seen[x][z] = true; q.add(new int[]{x, z}); }
                }
        int got = q.size();
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p[0] + d[0], z = p[1] + d[1];
                if (x < 1 || z < 1 || x >= n - 1 || z >= n - 1 || seen[x][z] || !open(L, x, z)) continue;
                seen[x][z] = true;
                got++;
                q.add(new int[]{x, z});
            }
        }
        if (total - got > 0) {
            int x0 = n, z0 = n, x1 = 0, z1 = 0;
            for (int x = 1; x < n - 1; x++)
                for (int z = 1; z < n - 1; z++)
                    if (open(L, x, z) && !seen[x][z]) { x0 = Math.min(x0, x); z0 = Math.min(z0, z); x1 = Math.max(x1, x); z1 = Math.max(z1, z); }
            System.out.printf(Locale.ROOT, "[level0v2]   pocket box %d,%d..%d,%d; airTop/ceil at corner %d/%d%n", x0, z0, x1, z1, L.airTop[x0][z0], L.ceil[x0][z0]);
            StringBuilder sb = new StringBuilder();
            for (int z = z0 - 2; z <= z1 + 2; z++) {
                for (int x = x0 - 2; x <= x1 + 2; x++) sb.append(L.noFloor[x][z] ? 'v' : !open(L, x, z) ? '#' : seen[x][z] ? '.' : 'o');
                sb.append('\n');
            }
            System.out.print(sb);
        }
        return total - got;
    }

    private static boolean open(Layout L, int x, int z) {
        return L.airTop[x][z] >= 2 && !L.noFloor[x][z] && !L.pit[x][z];
    }

    private static boolean standable(ServerLevel lv, BlockPos p) {
        return lv.getBlockState(p).getCollisionShape(lv, p).isEmpty() && lv.getBlockState(p.above()).getCollisionShape(lv, p.above()).isEmpty()
                && lv.getBlockState(p.below()).isFaceSturdy(lv, p.below(), Direction.UP);
    }

    /** Built floor 0: standable columns within the section (and a bit of the neighbour) that the spawn can't walk to. */
    private static int unreachable(ServerLevel lv, BlockPos o, BlockPos spawn) {
        int n = BackroomsGenerator.SIZE, y = o.getY() + 1;
        boolean[][] seen = new boolean[n][n];
        BlockPos s = spawn != null && standable(lv, spawn) ? spawn : null;
        if (s == null)
            for (int x = 1; x < n - 1 && s == null; x++) for (int z = 1; z < n - 1 && s == null; z++) if (standable(lv, o.offset(x, 1, z))) s = o.offset(x, 1, z);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{s.getX() - o.getX(), s.getZ() - o.getZ()});
        seen[s.getX() - o.getX()][s.getZ() - o.getZ()] = true;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p[0] + d[0], z = p[1] + d[1];
                if (x < 1 || z < 1 || x >= n - 1 || z >= n - 1 || seen[x][z]) continue;
                if (!standable(lv, new BlockPos(o.getX() + x, y, o.getZ() + z))) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        int lost = 0;
        for (int x = 1; x < n - 1; x++)
            for (int z = 1; z < n - 1; z++)
                if (!seen[x][z] && standable(lv, new BlockPos(o.getX() + x, y, o.getZ() + z))) {
                    lost++;
                    if (lost < 80) System.out.printf(Locale.ROOT, "[level0v2]   cut off %d,%d below %s%n", x, z, lv.getBlockState(new BlockPos(o.getX() + x, y - 1, o.getZ() + z)).getBlock());
                    if (lost == 1) dump(lv, o, seen, x - 4, z - 4);
                }
        return lost;
    }

    private static void dump(ServerLevel lv, BlockPos o, boolean[][] seen, int x0, int z0) {
        for (int z = z0; z < z0 + 24; z++) {
            StringBuilder sb = new StringBuilder("[level0v2] map z=" + z + " ");
            for (int x = x0; x < x0 + 24; x++) {
                if (x < 0 || z < 0 || x >= BackroomsGenerator.SIZE + 3 || z >= BackroomsGenerator.SIZE + 3) { sb.append(' '); continue; }
                BlockPos p = new BlockPos(o.getX() + x, o.getY() + 1, o.getZ() + z);
                var st = lv.getBlockState(p);
                var st2 = lv.getBlockState(p.above());
                char ch = standable(lv, p) ? (x < seen.length && z < seen.length && seen[x][z] ? '.' : 'o')
                        : st.isAir() && st2.isAir() ? '_' : net.lal.backrooms.BackroomsMod.isWallpaper(st2) ? '#' : '?';
                sb.append(ch);
                if (ch == '?') System.out.println("[level0v2] what " + x + "," + z + ": " + st + " / " + st2);
            }
            System.out.println(sb);
        }
    }

    /** A spot to stand in a zone, as far back from its middle as possible with a clear view of it, so the photo takes in the room. */
    private static BlockPos standNear(ServerLevel lv, BlockPos o, int[] z) {
        Vec3 mid = new Vec3(o.getX() + (z[0] + z[2]) / 2.0, o.getY() + 2.5, o.getZ() + (z[1] + z[3]) / 2.0);
        return clearView(lv, o.getX() + z[0] + 1, o.getZ() + z[1] + 1, o.getX() + z[2] - 1, o.getZ() + z[3] - 1, o.getY() + 1, mid, 40);
    }

    private static BlockPos clearView(ServerLevel lv, int x0, int z0, int x1, int z1, int y, Vec3 at, double maxDist) {
        BlockPos best = null;
        double bestD = -1;
        for (int x = x0; x <= x1; x += 2)
            for (int z = z0; z <= z1; z += 2) {
                BlockPos p = new BlockPos(x, y, z);
                Vec3 eye = new Vec3(x + 0.5, y + 1.62, z + 0.5);
                double d = eye.distanceTo(at);
                if (d <= bestD || d > maxDist || !standable(lv, p)) continue;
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
        } catch (AssertionError e) {                                            // a view down through many floors can take a while to settle
            ctx.waitTicks(200);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
