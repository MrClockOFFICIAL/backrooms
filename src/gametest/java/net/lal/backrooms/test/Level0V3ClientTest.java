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

/** the Level 0 update's Level 0 (V3): one main floor, no tower. Stage 2 checks grow here as the height model is built. */
public class Level0V3ClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 1200;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        BackroomsGenerator.legacyPlanner = false;
        BackroomsGenerator.v2Only = false;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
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
            for (boolean v2 : new boolean[]{true, false}) {          // timing: 6 sections each way (V3 second, so the JIT is already warm for it: the comparison favours V3 if anything)
                BackroomsGenerator.v2Only = v2;
                int row = v2 ? 40 : 44;
                long t0 = System.nanoTime();
                server.runOnServer(s -> { for (int i = 0; i < 6; i++) BackroomsGenerator.generateFloor(s.overworld(), 40 + i, row + (v2 ? 0 : 1), 0, base, null, RandomSource.create(i)); });
                System.out.printf(Locale.ROOT, "[level0v3] timing: 6 %s sections in %d ms%n", v2 ? "V2" : "V3", (System.nanoTime() - t0) / 1_000_000);
            }
            BackroomsGenerator.v2Only = false;
            int lost = server.computeOnServer(s -> walk(s.overworld(), main.origin, main.spawn));
            System.out.printf(Locale.ROOT, "[level0v3] main floor and its neighbour: %d zones, %d standable columns not reachable, neighbour openings %d%n", main.zones.size(), lost, east.boundaryOpenings);
            check(lost < 40, lost + " columns cut off on the main floor (stepping up or down no more than half a block at a time)");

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
            // the new unusual kinds, forced so they turn up: a section each, photographed from inside
            String[] unusualNames = {"pit_grid", "long_hall", "thresholds", "dead_lights", "break_room", "lone_chair", "living_corner", "low_rooms", "exhibit_corridor", "leaning_pillars", "chamfered_passages", "overhang", "showroom", "deep_frames", "auditorium", "attic", "mannequins", "store", "window_wall"};
            for (int kind0 = 6; kind0 <= 24; kind0++) {
                final int kind = kind0;
                String vname = unusualNames[kind - 6];
                net.lal.backrooms.level0.L0Modules.forceUnusual = kind;
                Layout got = null;
                for (int t = 0; t < 19 && got == null; t++) {
                    final int tt = t;
                    Layout Lx = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), 60 + (kind - 6) * 20 + tt, 70, 0, base, null, RandomSource.create(100 + tt)));
                    if (Lx != null && Lx.zoneVariants.contains(vname)) got = Lx;
                }
                net.lal.backrooms.level0.L0Modules.forceUnusual = -1;
                if (got == null) { System.out.println("[level0v3] no " + vname + " zone in 19 forced sections"); continue; }
                int zi = got.zoneVariants.indexOf(vname);
                int[] zz = got.zones.get(zi);
                final Layout g = got;
                System.out.println("[level0v3] " + vname + " zone " + (zz[2] - zz[0] + 1) + " x " + (zz[3] - zz[1] + 1));
                if (vname.equals("auditorium")) zz = new int[]{zz[0], zz[1], Math.min(zz[2], zz[0] + 46), Math.min(zz[3], zz[1] + 38), zz[4]};      // (the room itself is at the zone's near corner)
                final int[] zr = zz;
                BlockPos stand = server.computeOnServer(s -> standNear(s.overworld(), g.origin, zr));
                Vec3 mid = new Vec3(got.origin.getX() + (zz[0] + zz[2]) / 2.0, got.origin.getY() + 1.5, got.origin.getZ() + (zz[1] + zz[3]) / 2.0);
                if (stand != null) { look(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, mid); snap(ctx, sp, "v3_" + vname); }
                if (kind >= 19) checkNewArea(server, g, zz, vname);
                if (stand != null && vname.equals("chamfered_passages")) {         // and close up, along the passage toward a chamfered frame
                    for (int[] a : got.arches) if (a[3] == net.lal.backrooms.ArchBlock.Shape.CHAMFER.ordinal()) {
                        boolean alongX = a[4] == net.minecraft.core.Direction.SOUTH.ordinal() || a[4] == net.minecraft.core.Direction.NORTH.ordinal();
                        double fx = got.origin.getX() + a[0] + 0.5, fz = got.origin.getZ() + a[2] + 0.5;
                        double sx = alongX ? fx - 5 : fx + (a[4] == net.minecraft.core.Direction.EAST.ordinal() ? 0.5 : -0.5), sz = alongX ? fz + (a[4] == net.minecraft.core.Direction.SOUTH.ordinal() ? 0.5 : -0.5) : fz - 5;
                        look(ctx, server, sx, stand.getY(), sz, new Vec3(fx, got.origin.getY() + 4.2, fz));
                        snap(ctx, sp, "v3_chamfer_frame");
                        break;
                    }
                }
            }
            // the new furnished kinds, forced: a section each, photographed from inside
            for (String vname : new String[]{"waiting_room", "manor_suite", "study", "lounge"}) {
                net.lal.backrooms.level0.L0Home.force = vname;
                Layout got = null;
                for (int t = 0; t < 16 && got == null; t++) {
                    final int tt = t;
                    Layout Lx = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), 90 + tt, 40 + vname.length(), 0, base, null, RandomSource.create(300 + tt)));
                    if (Lx != null && Lx.zoneVariants.contains(vname)) got = Lx;
                }
                net.lal.backrooms.level0.L0Home.force = null;
                if (got == null) { System.out.println("[level0v3] no " + vname + " zone in 16 forced sections"); continue; }
                int zi = got.zoneVariants.indexOf(vname);
                int[] zz = got.zones.get(zi);
                final Layout g = got;
                BlockPos stand = server.computeOnServer(s -> standNear(s.overworld(), g.origin, zz));
                Vec3 mid = new Vec3(got.origin.getX() + (zz[0] + zz[2]) / 2.0, got.origin.getY() + 1.5, got.origin.getZ() + (zz[1] + zz[3]) / 2.0);
                System.out.println("[level0v3] " + vname + " zone " + (zz[2] - zz[0] + 1) + " x " + (zz[3] - zz[1] + 1));
                if (stand != null) { look(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, mid); snap(ctx, sp, "v3_" + vname); }
            }
            // a crawlspace, forced: the ladder in the room, and inside the tunnel above
            {
                BackroomsGenerator.forceCrawl = true;
                Layout got = null;
                for (int t = 0; t < 6 && got == null; t++) {
                    final int tt = t;
                    Layout Lx = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), 120 + tt, 55, 0, base, null, RandomSource.create(500 + tt)));
                    if (Lx != null && Lx.crawl.size() >= 2) got = Lx;
                }
                BackroomsGenerator.forceCrawl = false;
                if (got == null) throw new AssertionError("no crawlspace was built in 6 forced sections");
                final Layout g = got;
                int[] h0 = g.crawl.get(0), h1 = g.crawl.get(1);
                // every ladder is continuous from its floor to the tunnel, and the tunnel's floor is planks with two clear blocks above
                for (int[] h : g.crawl) {
                    boolean ok = server.computeOnServer(s -> {
                        var lv = s.overworld();
                        int b = g.origin.getY() + g.fy(h[0], h[1]);
                        for (int y = b + 1; y <= g.origin.getY() + BackroomsGenerator.CRAWL_UNDER + 2; y++)
                            if (!lv.getBlockState(new BlockPos(g.origin.getX() + h[0], y, g.origin.getZ() + h[1])).is(net.lal.backrooms.level0.HomeBlocks.METAL_LADDER)) {
                                System.out.println("[level0v3] ladder gap at dy " + (y - b) + " (ceil " + g.ceil[h[0]][h[1]] + ", airTop " + g.airTop[h[0]][h[1]] + "): " + lv.getBlockState(new BlockPos(g.origin.getX() + h[0], y, g.origin.getZ() + h[1])));
                                return false;
                            }
                        net.minecraft.core.Direction d = net.minecraft.core.Direction.values()[h[2]];
                        BlockPos f = new BlockPos(g.origin.getX() + h[0] - d.getStepX(), g.origin.getY() + BackroomsGenerator.CRAWL_UNDER, g.origin.getZ() + h[1] - d.getStepZ());
                        int fx = h[0] - d.getStepX(), fz = h[1] - d.getStepZ();         // the side you step off to is walled from its ceiling up to the tunnel's floor
                        for (int y = g.origin.getY() + g.fy(fx, fz) + g.ceil[fx][fz] + 1; y < g.origin.getY() + BackroomsGenerator.CRAWL_UNDER; y++)
                            if (lv.getBlockState(new BlockPos(g.origin.getX() + fx, y, g.origin.getZ() + fz)).isAir()) {
                                System.out.println("[level0v3] ladder shaft open on its front side at y " + y);
                                return false;
                            }
                        return lv.getBlockState(f).isSolid() && lv.getBlockState(f.above()).isAir() && lv.getBlockState(f.above(2)).isAir();
                    });
                    if (!ok) throw new AssertionError("crawlspace ladder at " + h[0] + "," + h[1] + " is broken");
                }
                System.out.println("[level0v3] crawlspace: " + g.crawl.size() + " hatches, ladders and tunnel mouths checked");
                net.minecraft.core.Direction d0 = net.minecraft.core.Direction.values()[h0[2]];
                BlockPos mouth = g.origin.offset(h0[0] - d0.getStepX(), BackroomsGenerator.CRAWL_UNDER + 1, h0[1] - d0.getStepZ());
                BlockPos room = g.origin.offset(h0[0] - d0.getStepX() * 3, g.fy(h0[0], h0[1]) + 1, h0[1] - d0.getStepZ() * 3);
                look(ctx, server, room.getX() + 0.5, room.getY(), room.getZ() + 0.5, new Vec3(g.origin.getX() + h0[0] + 0.5, room.getY() + 2.5, g.origin.getZ() + h0[1] + 0.5));
                snap(ctx, sp, "v3_crawl_ladder");
                look(ctx, server, room.getX() + 0.5, room.getY(), room.getZ() + 0.5, new Vec3(g.origin.getX() + h0[0] + 0.5, room.getY() + 1.4, g.origin.getZ() + h0[1] + 0.5));
                server.runOnServer(s -> s.overworld().setBlock(g.origin.offset(h0[0] - d0.getStepX() * 2, g.fy(h0[0], h0[1]) + 1, h0[1] - d0.getStepZ() * 2), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3));
                snap(ctx, sp, "v3_crawl_ladder_close");
                int[] m1 = g.crawl.get(1);
                look(ctx, server, mouth.getX() + 0.5, mouth.getY(), mouth.getZ() + 0.5, new Vec3(g.origin.getX() + m1[0] + 0.5, mouth.getY() + 1, g.origin.getZ() + m1[1] + 0.5));
                snap(ctx, sp, "v3_crawl_tunnel");
            }
            // a photo of a hanging tube
            {
                BlockPos at = server.computeOnServer(s -> {
                    var lv = s.overworld();
                    for (Layout Lx : new Layout[]{main, east})
                        for (int x = 12; x < BackroomsGenerator.SIZE - 12; x++)
                            for (int z = 12; z < BackroomsGenerator.SIZE - 12; z++) {
                                if (Lx.rise[x][z] != 0 || !Lx.hang[x][z] || Lx.airTop[x][z - 3] < Lx.ceil[x][z] || Lx.rise[x][z - 3] != 0 || Lx.airTop[x][z - 2] < Lx.ceil[x][z] || Lx.airTop[x][z - 1] < Lx.ceil[x][z]) continue;
                                BlockPos q = Lx.origin.offset(x, Lx.ceil[x][z], z);
                                if (lv.getBlockState(q).is(net.lal.backrooms.BackroomsMod.LEVEL0_HANGING_TUBE)) return q;
                            }
                    return null;
                });
                if (at == null) System.out.println("[level0v3] no hanging tube in the two sections");
                else {
                    look(ctx, server, at.getX() + 0.5, main.origin.getY() + 1, at.getZ() - 2.5, new Vec3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5));
                    snap(ctx, sp, "v3_hanging_tube");
                }
            }
            // a photo looking up at each new light style
            for (int style = 1; style <= 3; style++) {
                final int st = style;
                BlockPos at = server.computeOnServer(s -> {
                    var lv = s.overworld();
                    for (Layout Lx : new Layout[]{main, east})
                        for (int x = 12; x < BackroomsGenerator.SIZE - 12; x++)
                            for (int z = 12; z < BackroomsGenerator.SIZE - 12; z++) {
                                if (Lx.rise[x][z] != 0 || Lx.light[x][z] != 1 || Lx.lightStyle[x][z] != st) continue;
                                BlockPos q = Lx.origin.offset(x, Lx.ceil[x][z] + 1, z);
                                if (lv.getBlockState(q).getBlock() instanceof net.lal.backrooms.LightPanelBlock && lv.getBlockState(q).getValue(net.lal.backrooms.LightPanelBlock.STYLE) == st) return q;
                            }
                    return null;
                });
                if (at == null) { System.out.println("[level0v3] no light of style " + st + " in the two sections"); continue; }
                look(ctx, server, at.getX() + 0.5, at.getY() - Math.min(3, at.getY() - main.origin.getY() - 1), at.getZ() - 2.5, new Vec3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5));
                snap(ctx, sp, "v3_light_style" + st);
            }
            // a photo of the new furniture: one of each in a row on a clear patch of the main floor
            {
                var pieces = new net.minecraft.world.level.block.Block[]{net.lal.backrooms.level0.HomeBlocks.RADIATOR, net.lal.backrooms.level0.HomeBlocks.WATER_COOLER,
                        net.lal.backrooms.level0.HomeBlocks.WAITING_CHAIR, net.lal.backrooms.level0.HomeBlocks.BENTWOOD_CHAIR, net.lal.backrooms.level0.HomeBlocks.OCTAGONAL_TABLE,
                        net.lal.backrooms.level0.HomeBlocks.CABINET_DESK, net.lal.backrooms.level0.HomeBlocks.WARDROBE, net.lal.backrooms.level0.HomeBlocks.WALL_TV};
                BlockPos at = server.computeOnServer(s -> {
                    var lv = s.overworld();
                    for (Layout Lx : new Layout[]{main, east})
                        for (int x = 12; x < BackroomsGenerator.SIZE - 20; x += 2)
                            for (int z = 12; z < BackroomsGenerator.SIZE - 12; z += 2) {
                                BlockPos q = Lx.origin.offset(x, 0, z);
                                boolean ok = true;
                                for (int dx = 0; dx < 9 && ok; dx++) for (int dz = -4; dz <= 1 && ok; dz++) {
                                    ok = lv.getBlockState(q.offset(dx, 1, dz)).isAir() && lv.getBlockState(q.offset(dx, 3, dz)).isAir() && lv.getBlockState(q.offset(dx, 0, dz)).isSolid();
                                }
                                if (ok) return q;
                            }
                    return null;
                });
                if (at == null) System.out.println("[level0v3] no clear patch for the furniture photo");
                else {
                    server.runOnServer(s -> {
                        for (int i = 0; i < pieces.length; i++) {
                            var st = pieces[i].defaultBlockState();
                            if (pieces[i] instanceof net.lal.backrooms.level94.DecorBlock) st = st.setValue(net.lal.backrooms.level94.DecorBlock.FACING, net.minecraft.core.Direction.NORTH);
                            s.overworld().setBlock(at.offset(i, 1, 0), st, 3);
                        }
                    });
                    look(ctx, server, at.getX() + 4.5, at.getY() + 1, at.getZ() - 3.5, new Vec3(at.getX() + 4.5, at.getY() + 1.5, at.getZ() + 0.5));
                    snap(ctx, sp, "v3_furniture");
                }
            }
            // a photo of each new floor: the first 7x7 patch of it on the main floors (the section and its neighbour)
            net.minecraft.world.level.block.Block[] floorsToFind = {net.lal.backrooms.BackroomsMod.LEVEL0_FLOOR_WOOD, net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_MUSTARD,
                    net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_PALE, net.lal.backrooms.level0.HomeBlocks.RED_CARPET};
            for (var fb : floorsToFind) {
                BlockPos at = server.computeOnServer(s -> {
                    var lv = s.overworld();
                    for (Layout Lx : new Layout[]{main, east})
                        for (int x = 12; x < BackroomsGenerator.SIZE - 12; x += 2)
                            for (int z = 12; z < BackroomsGenerator.SIZE - 12; z += 2) {
                                BlockPos q = Lx.origin.offset(x, 0, z);
                                boolean ok = true;
                                for (int dx = -3; dx <= 3 && ok; dx++) for (int dz = -3; dz <= 3 && ok; dz++) {
                                    var st = lv.getBlockState(q.offset(dx, 0, dz));
                                    ok = st.is(fb) && lv.getBlockState(q.offset(dx, 1, dz)).isAir() && lv.getBlockState(q.offset(dx, 3, dz)).isAir();
                                }
                                if (ok) return q;
                            }
                    return null;
                });
                if (at == null) { System.out.println("[level0v3] no 7x7 patch of " + fb.getDescriptionId() + " in the two sections"); continue; }
                look(ctx, server, at.getX() + 0.5, at.getY() + 1, at.getZ() - 2.5, new Vec3(at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 3.5));
                snap(ctx, sp, "v3_floor_" + fb.getDescriptionId().replace("block.backrooms.", "").replace("home_", ""));
            }
        }
        Level0Basement.never = false;
    }


    /** Many V3 plans without building: heights, steps and ceilings. */
    private static void checkPlans() {
        int lowHead = 0, plans = 0, cells = 0, off = 0, steps = 0, badStep = 0, edgeBad = 0, minR = 0, maxR = 0;
        int[] ceilCount = new int[16];
        net.lal.backrooms.level0.L0Modules.finStats = new long[6][3];
        Map<String, Integer> variantCount = new java.util.TreeMap<>();
        net.lal.backrooms.level0.L0Config.get().splitSections = 0.25;           // (in play only about 1 section in 50 has split levels: measure them on more)
        for (long seed = 1; seed <= 6; seed++)
            for (int tx = 0; tx < 4; tx++) {
                Layout L = new Layout();
                L.v2 = true;
                L.v3 = true;
                L0Planner.plan(L, seed * 7919, tx, (int) seed, 0, -1, -1);
                plans++;
                for (String vv : L.zoneVariants) variantCount.merge(vv.isEmpty() ? "-" : vv, 1, Integer::sum);
                int n = BackroomsGenerator.SIZE;
                for (int x = 0; x < n; x++)
                    for (int z = 0; z < n; z++) {
                        if (L.airTop[x][z] == 0) continue;
                        cells++;
                        int h = L.rise[x][z];
                        if (h != 0) off++;
                        if (Math.min(L.airTop[x][z], L.ceil[x][z]) < 2) {
                            lowHead++;
                            if (lowHead <= 5) {
                                String vv = "?";
                                for (int zi = 0; zi < L.zones.size(); zi++) { int[] zr = L.zones.get(zi); if (x >= zr[0] && x <= zr[2] && z >= zr[1] && z <= zr[3]) vv = L.zoneVariants.get(zi) + "/" + L0Planner.Kind.values()[zr[4]]; }
                                System.out.printf(Locale.ROOT, "[level0v3]   low headroom at %d,%d: air %d ceil %d rise %d in %s%n", x, z, L.airTop[x][z], L.ceil[x][z], L.rise[x][z], vv);
                            }
                        }
                        minR = Math.min(minR, h);
                        maxR = Math.max(maxR, h);
                        ceilCount[Math.min(15, L.ceil[x][z] + (L.fy(x, z)) * 0)]++;
                        if ((x < 9 || z < 9 || x >= n - 9 || z >= n - 9) && h != 0) edgeBad++;
                        for (int[] d : new int[][]{{1, 0}, {0, 1}}) {
                            int nx = x + d[0], nz = z + d[1];
                            if (nx >= n || nz >= n || L.airTop[nx][nz] == 0) continue;
                            int dh = Math.abs(h - L.rise[nx][nz]);
                            if (dh > 1) { if (badStep++ < 6) System.out.printf(Locale.ROOT, "[level0v3]   bad step at %d,%d: %d vs %d (air %d / %d, owner zones %s)%n", x, z, h, L.rise[nx][nz], L.airTop[x][z], L.airTop[nx][nz], L.zones.size()); }
                            else if (dh == 1) steps++;
                        }
                    }
            }
        for (long seed = 1; seed <= 6; seed++) {
            Layout L = new Layout();
            L.v2 = true;
            L.v3 = true;
            L0Planner.plan(L, seed * 7919, 1, (int) seed, 0, -1, -1);
            int n = BackroomsGenerator.SIZE;
            int[][] comp = new int[n][n];
            int comps = 0;
            int[] sizes = new int[400];
            for (int x = 1; x < n - 1; x++)
                for (int z = 1; z < n - 1; z++) {
                    if (L.airTop[x][z] < 2 || comp[x][z] != 0 || comps >= 399) continue;
                    comps++;
                    ArrayDeque<int[]> q = new ArrayDeque<>();
                    q.add(new int[]{x, z});
                    comp[x][z] = comps;
                    while (!q.isEmpty()) {
                        int[] p = q.poll();
                        sizes[comps]++;
                        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                            int a = p[0] + d[0], b = p[1] + d[1];
                            if (a < 1 || b < 1 || a >= n - 1 || b >= n - 1 || comp[a][b] != 0 || L.airTop[a][b] < 2 || Math.abs(L.rise[a][b] - L.rise[p[0]][p[1]]) > 1) continue;
                            comp[a][b] = comps;
                            q.add(new int[]{a, b});
                        }
                    }
                }
            int total = 0, best = 0;
            for (int i = 1; i <= comps; i++) { total += sizes[i]; best = Math.max(best, sizes[i]); }
            System.out.printf(Locale.ROOT, "[level0v3] plan seed %d: %d walkable components, largest %d of %d columns%n", seed, comps, best, total);
        }
        System.out.printf(Locale.ROOT, "[level0v3] %d plans: %.1f%% of open columns off the main floor (rise %d..%d half-blocks), %d half-steps, %d steps over half a block, %d off-main columns in the edge strip; ceilings %s%n",
                plans, 100.0 * off / cells, minR, maxR, steps, badStep, edgeBad, java.util.Arrays.toString(ceilCount));
        long[][] st = net.lal.backrooms.level0.L0Modules.finStats;
        net.lal.backrooms.level0.L0Modules.finStats = null;
        long[] finArea = new long[6], finSunk = new long[6], finRaised = new long[6];
        long fa = 0, fs = 0, fr = 0;
        for (int i = 0; i < 6; i++) { finArea[i] = st[i][0] + st[i][1] + st[i][2]; finSunk[i] = st[i][1]; finRaised[i] = st[i][2]; fa += finArea[i]; fs += finSunk[i]; fr += finRaised[i]; }
        String[] fn = {"classic", "pale", "arcade", "manor", "waiting", "red"};
        StringBuilder fsb = new StringBuilder("[level0v3] finishes (share of zone area; of sunken; of raised):");
        for (int i = 0; i < 6; i++) fsb.append(String.format(Locale.ROOT, " %s %.1f%%/%.1f%%/%.1f%%", fn[i], 100.0 * finArea[i] / fa, 100.0 * finSunk[i] / Math.max(1, fs), 100.0 * finRaised[i] / Math.max(1, fr)));
        System.out.println(fsb);
        check(finArea[0] > 0.85 * fa && finArea[0] < 0.995 * fa, "classic yellow should be about 95% of the area [ANSWER 16 Dec]: " + 100.0 * finArea[0] / fa);
        check(fa - finArea[0] > 0, "no other finish appears");
        System.out.println("[level0v3] zone variants over the plans: " + variantCount);
        check(lowHead == 0, lowHead + " open columns have less than 2 blocks of headroom");
        check(badStep == 0, badStep + " neighbouring open columns differ by more than a half step");
        check(edgeBad == 0, edgeBad + " columns near a section edge are off the main floor");
        check(off > 0 && 100.0 * off / cells < 40, "split levels should be a minority of the floor");
    }

    private static boolean floorBlock(net.minecraft.world.level.block.state.BlockState st) {
        var b = st.getBlock();
        return b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET || b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_SLAB || b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_STAIRS
                || b == net.lal.backrooms.BackroomsMod.FISHER_MILL_CONCRETE || b == net.lal.backrooms.BackroomsMod.LEVEL0_CONCRETE || b == net.lal.backrooms.BackroomsMod.POTHOLES_ASPHALT
                || b == net.lal.backrooms.BackroomsMod.POTHOLES_ASPHALT_LINE || b == net.lal.backrooms.level0.HomeBlocks.RED_CARPET || b == net.lal.backrooms.BackroomsMod.LEVEL0_FLOOR_WOOD || b == net.lal.backrooms.BackroomsMod.LEVEL0_FLOOR_WOOD_SLAB || b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_MUSTARD || b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_MUSTARD_SLAB || b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_PALE || b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_PALE_SLAB || b == net.lal.backrooms.BackroomsMod.PITFALL_WALL;
    }

    /** The height you stand at in a column (the top of the highest thing under a clear 2 blocks), or NaN. */
    private static double surface(ServerLevel lv, int x, int z, int yLo, int yHi) {
        for (int y = yHi; y >= yLo; y--) {
            BlockPos p = new BlockPos(x, y, z);
            var st = lv.getBlockState(p);
            var shape = st.getCollisionShape(lv, p);
            if (shape.isEmpty()) continue;
            if (!floorBlock(st)) continue;                                      // furniture, a lamp, a lintel: not a floor (a floor under it only counts with 2 clear blocks)
            double top = y + shape.max(net.minecraft.core.Direction.Axis.Y);
            if (lv.getBlockState(p.above()).getCollisionShape(lv, p.above()).isEmpty() && lv.getBlockState(p.above(2)).getCollisionShape(lv, p.above(2)).isEmpty()
) return top;
            return Double.NaN;
        }
        return Double.NaN;
    }

    /** Walk two side-by-side built V3 floors (west first) like a player: step to a neighbouring column if its floor is no more than half a block higher or lower. Returns the standable columns (away from the outer edge) not reached from the start. */
    private static int walk(ServerLevel lv, BlockPos o, BlockPos spawn) {
        int n = BackroomsGenerator.SIZE, w = 2 * n, yLo = o.getY() - 4, yHi = o.getY() + 2;      // floors run from 3 sunken to 2 raised; the ceilings are above that
        double[][] surf = new double[w][n];
        for (int x = 0; x < w; x++) for (int z = 0; z < n; z++) surf[x][z] = surface(lv, o.getX() + x, o.getZ() + z, yLo, yHi);
        int sx = -1, sz = -1;
        if (spawn != null && !Double.isNaN(surf[spawn.getX() - o.getX()][spawn.getZ() - o.getZ()])) { sx = spawn.getX() - o.getX(); sz = spawn.getZ() - o.getZ(); }
        for (int x = 9; x < n - 9 && sx < 0; x++) for (int z = 9; z < n - 9 && sx < 0; z++) if (!Double.isNaN(surf[x][z])) { sx = x; sz = z; }
        boolean[][] seen = new boolean[w][n];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{sx, sz});
        seen[sx][sz] = true;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p[0] + d[0], z = p[1] + d[1];
                if (x < 1 || z < 1 || x >= w - 1 || z >= n - 1 || seen[x][z] || Double.isNaN(surf[x][z])) continue;
                if (Math.abs(surf[x][z] - surf[p[0]][p[1]]) > 0.5 + 1e-6) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        int lost = 0;
        for (int x = 1; x < w - 1; x++)
            for (int z = 1; z < n - 1; z++)
                if (!seen[x][z] && !Double.isNaN(surf[x][z])) {
                    lost++;
                    if (lost <= 12) System.out.printf(Locale.ROOT, "[level0v3]   cut off %d,%d at height %.1f%n", x, z, surf[x][z]);
                    if (lost == 1) for (int xx = x - 2; xx < x + 4; xx++) {
                        StringBuilder sb = new StringBuilder("[level0v3] col " + xx + ":");
                        for (int yy = yHi + 4; yy >= yLo; yy--) sb.append(' ').append(yy - o.getY()).append('=').append(lv.getBlockState(new BlockPos(o.getX() + xx, yy, o.getZ() + z)).getBlock().getDescriptionId().replace("block.backrooms.", ""));
                        System.out.println(sb);
                    }
                    if (lost == 1) for (int zz = Math.max(0, z - 6); zz < z + 14; zz++) {
                        StringBuilder sb = new StringBuilder(String.format("[level0v3] map z=%3d ", zz));
                        for (int xx = x - 30; xx < x + 6; xx++) sb.append(xx < 0 || xx >= w ? ' ' : Double.isNaN(surf[xx][zz]) ? (lv.getBlockState(new BlockPos(o.getX() + xx, o.getY() + 1, o.getZ() + zz)).isAir() ? '_' : '#') : seen[xx][zz] ? '.' : 'o');
                        System.out.println(sb);
                    }
                }
        return lost;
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
    /** What each of the 20 Dec areas must contain, counted in the built blocks of its zone. */
    private static void checkNewArea(TestServerContext server, Layout g, int[] zz, String vname) {
        java.util.Map<String, Integer> n = server.computeOnServer(s -> {
            var lv = s.overworld();
            java.util.Map<String, Integer> m = new java.util.HashMap<>();
            java.util.Set<Integer> heights = new java.util.HashSet<>();
            for (int x = zz[0]; x <= zz[2]; x++) for (int q = zz[1]; q <= zz[3]; q++) {
                if (g.airTop[x][q] > 0) heights.add(g.airTop[x][q]);
                for (int y = 0; y <= 9; y++) {
                    var b = lv.getBlockState(g.origin.offset(x, g.fy(x, q) + y, q)).getBlock();
                    String key = b == net.lal.backrooms.level0.HomeBlocks.BENTWOOD_CHAIR ? "chair" : b == net.lal.backrooms.level0.HomeBlocks.MANNEQUIN || b == net.lal.backrooms.level0.HomeBlocks.MANNEQUIN_SEATED
                            || b == net.lal.backrooms.level0.HomeBlocks.MANNEQUIN_LYING ? "mannequin" : b == net.lal.backrooms.level0.HomeBlocks.CHANDELIER ? "chandelier"
                            : b == net.lal.backrooms.level0.HomeBlocks.MONITOR_RACK ? "rack" : b == net.lal.backrooms.level0.HomeBlocks.METAL_LADDER ? "ladder"
                            : b == net.lal.backrooms.BackroomsMod.LEVEL0_CEILING_TIN ? "tin" : b == net.lal.backrooms.BackroomsMod.LEVEL0_SKYLIGHT ? "skylight"
                            : b == net.lal.backrooms.BackroomsMod.WALLPAPER_GREEN || b == net.lal.backrooms.BackroomsMod.BASEBOARDS.get(14) || b == net.lal.backrooms.BackroomsMod.CROWNS.get(14) ? "green"
                            : b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_STORE || b == net.lal.backrooms.BackroomsMod.LEVEL0_CARPET_STORE_SLAB ? "storecarpet"
                            : b == net.lal.backrooms.level0.HomeBlocks.FLOOR_DECAL ? "decal" : b == net.lal.backrooms.level0.HomeBlocks.FOLDING_CHAIR ? "folding" : null;
                    if (key != null) m.merge(key, 1, Integer::sum);
                }
            }
            m.put("heights", heights.size());
            return m;
        });
        System.out.println("[level0v3] " + vname + " contents: " + n);
        switch (vname) {
            case "auditorium" -> check(n.getOrDefault("chair", 0) >= 20, "the auditorium has only " + n.getOrDefault("chair", 0) + " chairs");
            case "mannequins" -> check(n.getOrDefault("mannequin", 0) >= 4, "the mannequin room has only " + n.getOrDefault("mannequin", 0) + " mannequins");
            case "attic" -> { check(n.getOrDefault("heights", 0) >= 3, "the attic's ceiling doesn't slope (" + n.getOrDefault("heights", 0) + " heights)"); check(n.getOrDefault("chandelier", 0) >= 1, "the attic has no chandelier");
                check(n.getOrDefault("tin", 0) >= 50, "the attic has no pressed-tin ceiling (" + n.getOrDefault("tin", 0) + ")"); check(n.getOrDefault("skylight", 0) >= 2, "the attic has no skylights");
                check(n.getOrDefault("green", 0) >= 4, "the attic's columns aren't green"); }
            case "window_wall" -> { check(n.getOrDefault("rack", 0) >= 1, "no monitor rack in the window wall's security room"); check(n.getOrDefault("ladder", 0) >= 3, "no ladder up the window wall"); check(n.getOrDefault("folding", 0) >= 1, "no lone folding chair"); }
            case "store" -> { check(n.getOrDefault("decal", 0) >= 1, "no floor decal in the store"); check(n.getOrDefault("storecarpet", 0) >= 100, "the store's carpet isn't the store carpet (" + n.getOrDefault("storecarpet", 0) + ")"); }
            default -> { }
        }
    }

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
