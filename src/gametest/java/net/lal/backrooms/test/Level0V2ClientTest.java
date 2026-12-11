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
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.level0.L0Config;
import net.lal.backrooms.level0.L0Planner;
import net.lal.backrooms.level0.L0Tower;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Beta 1.0's Level 0: many plans across seeds (the mix of kinds of space follows the weights, the garage
 * streets are rare, nothing is shut in), then a section built several floors high with a neighbour, and photos
 * of each kind of space, a tall space, a stairwell and the arches.
 */
public class Level0V2ClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 700;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.BackroomsGenerator.legacyPlanner = false;
        net.lal.backrooms.BackroomsGenerator.v2Only = true;                    // this test is about the Beta 1.0 twelve-floor tower (old sections must keep working)
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        Level0Basement.never = true;
        checkPlans();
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
            Layout[] floors = new Layout[3];
            floors[0] = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(5), false));
            check(floors[0] != null && floors[0].v2, "the generator didn't build a new-style section");
            int base = floors[0].origin.getY();
            for (int k = 1; k < 3; k++) {
                int kk = k;
                floors[k] = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), tx, tz, kk, base, null, RandomSource.create(9 + kk)));
                if (floors[k] == null) floors[k] = BackroomsGenerator.builtFloors.get(tx + "," + tz + "@" + (base + kk * L0Config.PITCH));
                check(floors[k] != null && floors[k].floorIndex == k, "floor " + k + " wasn't built");
            }
            Layout east = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), tx + 1, tz, 0, base, null, RandomSource.create(4)));
            check(east != null, "the neighbour wasn't built");
            System.out.printf(Locale.ROOT, "[level0v2] section at %s: %d zones on floor 0 (%s); neighbour openings %d%n", floors[0].origin,
                    floors[0].zones.size(), String.join(", ", floors[0].zoneVariants), east.boundaryOpenings);
            check(east.boundaryOpenings > 0, "no doorways between the section and its neighbour");

            // walk the built floor 0: every standable column with headroom is reachable from the spawn (through the neighbour too)
            int lost = server.computeOnServer(s -> unreachable(s.overworld(), floors[0].origin, floors[0].spawn));
            System.out.printf(Locale.ROOT, "[level0v2] built floor 0: %d standable columns not reachable from the spawn%n", lost);
            check(lost < 40, lost + " columns cut off on the built floor");

            // photos: one of each kind of space on the bottom floors
            Map<String, int[]> seen = new LinkedHashMap<>();
            for (Layout L : floors)
                for (int i = 0; i < L.zones.size(); i++) {
                    int[] z = L.zones.get(i);
                    String v = L.zoneVariants.get(i).isEmpty() ? L0Planner.Kind.values()[z[4]].name().toLowerCase(Locale.ROOT) : L.zoneVariants.get(i);
                    if (!seen.containsKey(v) && z[2] - z[0] > 14 && z[3] - z[1] > 14) seen.put(v, new int[]{z[0], z[1], z[2], z[3], L.floorIndex});
                }
            for (var e : seen.entrySet()) {
                int[] z = e.getValue();
                BlockPos o = floors[z[4]].origin;
                Vec3 mid = new Vec3(o.getX() + (z[0] + z[2]) / 2.0, o.getY() + 2.5, o.getZ() + (z[1] + z[3]) / 2.0);
                BlockPos stand = server.computeOnServer(s -> standNear(s.overworld(), o, z));
                if (stand == null) continue;
                look(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, mid);
                snap(ctx, sp, "zone_" + e.getKey());
            }

            // a tall space and a stairwell
            L0Tower tower = L0Tower.cached(server.computeOnServer(s -> s.overworld().getSeed()), tx, tz);
            boolean[] shotKind = new boolean[2];
            for (L0Tower.Tall t : tower.talls) {
                int kind = t.balconies() ? 0 : 1;
                if (shotKind[kind]) continue;
                shotKind[kind] = true;
                BlockPos o = floors[0].origin;
                for (int k = t.floor(); k <= Math.min(L0Config.FLOORS - 1, t.floor() + t.floors()); k++) {
                    int kk = k;
                    server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), tx, tz, kk, base, null, RandomSource.create(30 + kk)));
                }
                int top = t.floor() + t.floors() - 1;
                Vec3 bottom = new Vec3(o.getX() + (t.x0() + t.x1()) / 2.0, o.getY() + t.floor() * L0Config.PITCH + 1, o.getZ() + (t.z0() + t.z1()) / 2.0);
                String name = "tall_" + (t.balconies() ? "atrium_balconies" : "open_drop") + "_" + t.floors() + "_floors";
                BlockPos st = server.computeOnServer(s -> clearView(s.overworld(), o.getX() + t.x0() - 4, o.getZ() + t.z0() - 4, o.getX() + t.x1() + 4, o.getZ() + t.z1() + 4,
                        o.getY() + top * L0Config.PITCH + 1, bottom, 200));
                if (st != null) {
                    look(ctx, server, st.getX() + 0.5, st.getY(), st.getZ() + 0.5, bottom);
                    snap(ctx, sp, name + "_from_top");
                }
                Vec3 up = new Vec3(bottom.x, o.getY() + top * L0Config.PITCH + 3, bottom.z);
                BlockPos lo = server.computeOnServer(s -> clearView(s.overworld(), o.getX() + t.x0() + 1, o.getZ() + t.z0() + 1, o.getX() + t.x1() - 1, o.getZ() + t.z1() - 1,
                        o.getY() + t.floor() * L0Config.PITCH + 1, up, 200));
                if (lo != null) {
                    look(ctx, server, lo.getX() + 0.5, lo.getY(), lo.getZ() + 0.5, up);
                    snap(ctx, sp, name + "_from_bottom");
                }
                System.out.printf(Locale.ROOT, "[level0v2] %s: floors %d-%d, %s%n", name, t.floor(), top, t.balconies() ? "ring " + t.ring() : "sheer");
                if (shotKind[0] && shotKind[1]) break;
            }
            for (L0Tower.Stair st : tower.stairs) {
                if (st.floor() > 1) continue;
                BlockPos o = floors[0].origin;
                int[] foot = st.at(-1, 1), topp = st.at(9, 1);
                look(ctx, server, o.getX() + foot[0] + 0.5, o.getY() + st.floor() * L0Config.PITCH + 1, o.getZ() + foot[1] + 0.5,
                        new Vec3(o.getX() + topp[0] + 0.5, o.getY() + (st.floor() + 1) * L0Config.PITCH + 1, o.getZ() + topp[1] + 0.5));
                snap(ctx, sp, "stairwell");
                break;
            }
            // arches: a round-topped doorway and a big arch, if the floors have them
            boolean round = false, big = false;
            for (Layout L : floors)
                for (int[] a : L.arches) {
                    boolean isRound = a[3] == net.lal.backrooms.ArchBlock.Shape.CORNER.ordinal(), isBig = a[3] == net.lal.backrooms.ArchBlock.Shape.TOP.ordinal();
                    if (!(isRound && !round || isBig && !big)) continue;
                    BlockPos o = L.origin;
                    Vec3 at = new Vec3(o.getX() + a[0] + 0.5, o.getY() + a[1] - 0.5, o.getZ() + a[2] + 0.5);
                    int ax = o.getX() + a[0], az = o.getZ() + a[2];
                    BlockPos st = server.computeOnServer(s -> clearView(s.overworld(), ax - 7, az - 7, ax + 7, az + 7, o.getY() + 1, at, 8));
                    if (st == null) continue;
                    look(ctx, server, st.getX() + 0.5, st.getY(), st.getZ() + 0.5, at);
                    snap(ctx, sp, isRound ? "arch_round_doorway" : "arch_big");
                    if (isRound) round = true; else big = true;
                    if (round && big) break;
                }
            System.out.printf(Locale.ROOT, "[level0v2] arches on the built floors: %d pieces%n", java.util.Arrays.stream(floors).mapToInt(l -> l.arches.size()).sum());
        }
        Level0Basement.never = false;
        net.lal.backrooms.BackroomsGenerator.v2Only = false;
    }

    /** Lots of floors of lots of sections, planned without building: their kinds, and whether anything is shut in. */
    private static void checkPlans() {
        java.util.Arrays.fill(L0Planner.KIND_COUNT, 0);
        Map<String, Integer> variants = new LinkedHashMap<>();
        double[] area = new double[L0Planner.Kind.values().length];
        int plans = 0, shut = 0, floorsChecked = 0;
        long t0 = System.nanoTime();
        for (long seed = 1; seed <= 4; seed++)
            for (int tx = 0; tx < 3; tx++)
                for (int k = 0; k < L0Config.FLOORS; k += 2) {
                    Layout L = new Layout();
                    L0Planner.plan(L, seed * 7919, tx, (int) seed, k, -1, -1);
                    plans++;
                    for (int i = 0; i < L.zones.size(); i++) {
                        int[] z = L.zones.get(i);
                        area[z[4]] += (double) (z[2] - z[0]) * (z[3] - z[1]);
                        String v = L.zoneVariants.get(i).isEmpty() ? L0Planner.Kind.values()[z[4]].name().toLowerCase(Locale.ROOT) : L.zoneVariants.get(i);
                        variants.merge(v, 1, Integer::sum);
                    }
                    int lost = pockets(L);
                    if (lost > 0) shut++;
                    floorsChecked++;
                    if (lost > 0) {
                        System.out.printf(Locale.ROOT, "[level0v2] seed %d section %d floor %d: %d columns shut in%n", seed, tx, k, lost);
                        for (L0Tower.Stair st : L0Tower.cached(seed * 7919, tx, (int) seed).stairs)
                            if (Math.abs(st.floor() - k) <= 1) System.out.println("[level0v2]   stair " + st + " box " + java.util.Arrays.toString(st.box()));
                    }
                }
        double ms = (System.nanoTime() - t0) / 1e6 / plans;
        double tot = 0;
        for (double a : area) tot += a;
        StringBuilder sb = new StringBuilder();
        for (L0Planner.Kind kd : L0Planner.Kind.values())
            sb.append(String.format(Locale.ROOT, "%s %.0f%% (%d zones)  ", kd.name().toLowerCase(Locale.ROOT), 100 * area[kd.ordinal()] / tot, L0Planner.KIND_COUNT[kd.ordinal()]));
        System.out.printf(Locale.ROOT, "[level0v2] %d floor plans, %.1f ms each; by area: %s%n[level0v2] variants: %s; floors with pockets %d of %d; passages knocked %d%n",
                plans, ms, sb, variants, shut, floorsChecked, L0Planner.passagesKnocked);
        check(area[L0Planner.Kind.OFFICE.ordinal()] >= area[L0Planner.Kind.OPEN.ordinal()], "offices aren't the most common");
        check(L0Planner.KIND_COUNT[L0Planner.Kind.ATRIUM.ordinal()] > 0, "no tall spaces at all");
        check(shut == 0, shut + " floors have shut-in pockets");
    }

    /** Open columns on a plan not reachable from the first open one. */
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
