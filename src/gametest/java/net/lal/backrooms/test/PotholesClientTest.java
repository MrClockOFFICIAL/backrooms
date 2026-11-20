package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.potholes.ObeliskItems;
import net.lal.backrooms.potholes.PotholesBuilder;
import net.lal.backrooms.potholes.PotholesData;
import net.lal.backrooms.potholes.PotholesGenerator;
import net.lal.backrooms.potholes.PotholesGenerator.Obelisk;
import net.lal.backrooms.potholes.PotholesGenerator.Pothole;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Potholes, thousands of blocks across in a dimension of its own, built a chunk at a time
 * round whoever's in it. Layouts over big areas (pillars four square about every twenty blocks,
 * lots of potholes of every size and depth, obelisks of every height and width with about one in
 * ten hollow, every chunk the same whoever builds it), then the real thing: in by the generator,
 * the roof fifty up, the pillars to it, the chunks joining seamlessly, building following you a
 * thousand blocks out to the wall, a hollow obelisk's rooms and relics, and back out.
 */
public class PotholesClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 401;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        checkLayouts();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode creative @p");

            // use a Potholes Generator, out on the grass
            BlockPos gen = new BlockPos(40, -60, 40);
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(gen, BackroomsMod.POTHOLES_GENERATOR.defaultBlockState()));
            long t0 = System.nanoTime();
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                s.overworld().getBlockState(gen).useWithoutItem(s.overworld(), p, new BlockHitResult(Vec3.atCenterOf(gen), Direction.UP, gen, false));
            });
            System.out.printf(Locale.ROOT, "[potholes] in, with %d chunks round the way in built, in %.1f s%n",
                    server.computeOnServer(s -> PotholesData.get(s).builtCount()), (System.nanoTime() - t0) / 1e9);
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            String[] where = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                PotholesData d = PotholesData.get(s);
                return new String[]{p.level().dimension().identifier().toString(), "" + d.containing(p.level(), p.blockPosition()), p.blockPosition().toShortString(),
                        "" + s.overworld().getBlockState(gen).is(BackroomsMod.POTHOLES_MANHOLE)};
            });
            System.out.printf(Locale.ROOT, "[potholes] the player is in %s, Potholes number %s, at %s; the generator became a manhole: %s%n", (Object[]) where);
            check(where[0].equals("backrooms:potholes") && where[1].equals("0"), "the player wasn't taken into the Potholes");
            check(where[3].equals("true"), "the generator didn't become a manhole");
            BlockPos origin = PotholesGenerator.originOf(0);
            int F = origin.getY();
            PotholesGenerator.World layout = server.computeOnServer(s -> PotholesBuilder.world(s, 0));
            int c = PotholesGenerator.SIZE / 2;

            // round the way in: roof fifty up, pillars to it, holes dug just as the layout says (across chunk seams too), lamps lit
            int[] world = server.computeOnServer(s -> {
                ServerLevel lv = lvl(s);
                int roof = 0, cols = 0, pillarCols = 0, pillarFull = 0, dug = 0, wrong = 0, deepest = 0, lamps = 0, water = 0;
                for (int x = c - 40; x < c + 40; x++)
                    for (int z = c - 40; z < c + 40; z++) {
                        cols++;
                        BlockPos q = origin.offset(x, 0, z);
                        BlockState r = lv.getBlockState(q.above(PotholesGenerator.HEADROOM + 1));
                        if (r.is(BackroomsMod.POTHOLES_ROOF) || r.is(BackroomsMod.POTHOLES_LAMP)) roof++;
                        if (r.is(BackroomsMod.POTHOLES_LAMP)) lamps++;
                        if (lv.getBlockState(q.above(1)).is(BackroomsMod.POTHOLES_PILLAR)) {
                            pillarCols++;
                            if (lv.getBlockState(q.above(PotholesGenerator.HEADROOM)).is(BackroomsMod.POTHOLES_PILLAR)) pillarFull++;
                        }
                        int d = 0;
                        while (d < 20 && !lv.getBlockState(q.below(d)).isSolid()) {
                            if (lv.getBlockState(q.below(d)).is(Blocks.WATER)) water++;
                            d++;
                        }
                        if (layout.occ(x, z) == 0) {
                            if (d != layout.dug(x, z)[0]) wrong++;
                            if (d > 0) dug++;
                            deepest = Math.max(deepest, d);
                        }
                    }
                return new int[]{roof, cols, pillarCols, pillarFull, dug, wrong, deepest, lamps, water};
            });
            System.out.printf(Locale.ROOT, "[potholes] round the way in (80x80): roof over %d of %d columns (%d lamps in it); pillar columns %d (%d reach the roof); "
                    + "dug-out columns %d, deepest %d, %d water blocks; columns not as the layout says: %d%n",
                    world[0], world[1], world[7], world[2], world[3], world[4], world[6], world[8], world[5]);
            check(world[0] == world[1], "the roof isn't whole");
            check(world[2] > 200 && world[3] == world[2], "the pillars don't reach the roof");
            check(world[4] > 300 && world[5] == 0, "the potholes aren't dug as planned (or don't join across chunks)");

            // sanity knows where you are
            String place = server.computeOnServer(s -> Sanity.place(lvl(s), s.getPlayerList().getPlayers().getFirst()).name());
            System.out.println("[potholes] sanity place: " + place);
            check(place.equals("POTHOLES"), "sanity doesn't know the Potholes: " + place);

            // photos round the way in
            server.runCommand("gamemode spectator @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            BlockPos sp0 = origin.offset(c, 1, c);
            look(ctx, server, sp0.getX() + 0.5, sp0.getY(), sp0.getZ() + 0.5, Vec3.atCenterOf(sp0.offset(30, 4, 12)));
            snap(ctx, sp, "potholes_arrival");
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            look(ctx, server, sp0.getX() + 0.5, sp0.getY(), sp0.getZ() + 0.5, Vec3.atCenterOf(sp0.offset(30, 4, 12)));
            snap(ctx, sp, "potholes_arrival_lit");
            look(ctx, server, sp0.getX() + 0.5, F + 2, sp0.getZ() + 0.5, Vec3.atCenterOf(sp0.offset(0, 50, 20)));
            snap(ctx, sp, "potholes_roof");

            // the biggest hole near the way in, from its rim
            Pothole big = layout.potholesIn(c - 90, c - 90, c + 90, c + 90).stream().max(Comparator.comparingDouble(h -> h.r() * h.depth())).orElseThrow();
            goTo(ctx, server, origin.offset(big.x(), 1, big.z()));
            Vec3 bc = Vec3.atCenterOf(origin.offset(big.x(), -big.depth() + 1, big.z()));
            double back = big.r() * 1.4 + 2;
            look(ctx, server, origin.getX() + big.x() + 0.5 - back, F + 4, origin.getZ() + big.z() + 0.5, bc);
            snap(ctx, sp, "potholes_crater");
            look(ctx, server, origin.getX() + big.x() + 0.5, F + 14, origin.getZ() + big.z() + 0.5 - 1, bc);
            snap(ctx, sp, "potholes_crater_above");
            System.out.printf(Locale.ROOT, "[potholes] biggest pothole near the way in: %.1f across, %d deep, water %d%n", big.r() * 2, big.depth(), big.water());

            // the tallest obelisk near the way in
            Obelisk tallest = layout.obelisksIn(c - 120, c - 120, c + 120, c + 120).stream().filter(o -> !o.interior()).max(Comparator.comparingInt(Obelisk::h)).orElseThrow();
            BlockPos tall = origin.offset(tallest.x0(), 0, tallest.z0());
            goTo(ctx, server, tall);
            look(ctx, server, tall.getX() - 14.5, F + 2, tall.getZ() - 10.5, Vec3.atCenterOf(tall.above(18)));
            snap(ctx, sp, "potholes_obelisk_tall");
            look(ctx, server, tall.getX() - 30.5, F + 6, tall.getZ() - 30.5, Vec3.atCenterOf(tall.above(10)));
            snap(ctx, sp, "potholes_across");

            // a hollow obelisk: the nearest to the way in. Walk in through its doorway; ladder, supply box, rooms, relics
            Obelisk hollow = layout.obelisksIn(c - 400, c - 400, c + 400, c + 400).stream().filter(Obelisk::interior)
                    .min(Comparator.comparingDouble(o -> Math.hypot(o.x0() - c, o.z0() - c))).orElseThrow();
            BlockPos door = doorOf(hollow, origin);
            goTo(ctx, server, door.relative(hollow.door(), 3));
            PotholesGenerator.Canvas canvas = server.computeOnServer(s -> layout.canvas(hollow));
            int[] inside = server.computeOnServer(s -> {
                ServerLevel lv = lvl(s);
                int ladders = 0, boxes = 0, lampsIn = 0, rel = 0, glyphs = 0, embers = 0;
                for (BlockPos q : BlockPos.betweenClosed(origin.offset(hollow.x0(), 1, hollow.z0()), origin.offset(hollow.x0() + hollow.w() - 1, hollow.h(), hollow.z0() + hollow.d() - 1))) {
                    BlockState b = lv.getBlockState(q);
                    if (b.is(BackroomsMod.POTHOLES_LADDER)) ladders++;
                    if (b.is(BackroomsMod.SUPPLY_BOX)) boxes++;
                    if (b.is(BackroomsMod.POTHOLES_LAMP)) lampsIn++;
                    if (b.is(BackroomsMod.OBELISK_RELIQUARY)) rel++;
                    if (b.is(BackroomsMod.OBELISK_GLYPH)) glyphs++;
                    if (b.is(BackroomsMod.OBELISK_EMBER)) embers++;
                }
                return new int[]{ladders, boxes, lampsIn, rel, glyphs, embers};
            });
            BlockPos within = origin.offset(hollow.x0() + hollow.w() / 2, 1, hollow.z0() + hollow.d() / 2);
            boolean walksIn = server.computeOnServer(s -> walk(lvl(s), door.relative(hollow.door(), 2), within, 12));
            StringBuilder rooms = new StringBuilder();
            for (int[] rm : canvas.rooms) rooms.append(PotholesGenerator.ROOM_NAMES[rm[3]]).append(' ');
            System.out.printf(Locale.ROOT, "[potholes] nearest hollow obelisk %s, %.0f blocks from the way in: rooms %s; %d ladder blocks, %d supply boxes, "
                            + "%d lamps, %d reliquaries, %d glyphs, %d embers; walk in from outside: %s%n",
                    hollow, Math.hypot(hollow.x0() - c, hollow.z0() - c), rooms.toString().trim(), inside[0], inside[1], inside[2], inside[3], inside[4], inside[5], walksIn);
            check(walksIn, "can't walk into the hollow obelisk");
            check(inside[0] >= 6 && inside[1] >= 1 && inside[2] >= 1 && inside[3] >= 1 && inside[4] >= 6, "the hollow obelisk is bare");

            // open its reliquary; then each relic does its thing
            int[] top = canvas.rooms.getLast();
            BlockPos rq = origin.offset(top[0], top[1] + 1, top[2]);
            String relics = server.computeOnServer(s -> {
                ServerLevel lv = lvl(s);
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                check(lv.getBlockState(rq).is(BackroomsMod.OBELISK_RELIQUARY), "no reliquary on the top shrine's pedestal");
                lv.getBlockState(rq).useWithoutItem(lv, p, new BlockHitResult(Vec3.atCenterOf(rq), Direction.UP, rq, false));
                StringBuilder sb = new StringBuilder();
                for (var e : lv.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(rq).inflate(2))) {
                    check(ObeliskItems.ALL.contains(e.getItem().getItem()), "a reliquary gave " + e.getItem());
                    sb.append(e.getItem().getCount()).append(' ').append(e.getItem().getHoverName().getString()).append("; ");
                    e.discard();
                }
                check(lv.getBlockState(rq).getValue(net.lal.backrooms.potholes.ReliquaryBlock.OPEN), "the reliquary didn't open");
                return sb.toString();
            });
            System.out.println("[potholes] the reliquary held: " + relics);
            check(!relics.isEmpty(), "the reliquary was empty");
            goTo(ctx, server, sp0.offset(-6, 0, 0));
            String[] uses = server.computeOnServer(s -> relics(s, lvl(s)));
            System.out.println("[potholes] relics: shard -> the way out is " + uses[0] + "; stone -> " + uses[1] + "; vial -> " + uses[2]
                    + "; feather -> " + uses[3] + "; ember -> " + uses[4]);

            // photos of the hollow obelisk: its door, inside, its ladder, and each strange room
            goTo(ctx, server, door.relative(hollow.door(), 3));
            BlockPos out = door.relative(hollow.door(), 5);
            look(ctx, server, out.getX() + 0.5, F + 1, out.getZ() + 0.5, Vec3.atCenterOf(door.above(4)));
            snap(ctx, sp, "potholes_obelisk_door");
            look(ctx, server, within.getX() + 0.5, within.getY(), within.getZ() + 0.5, Vec3.atCenterOf(within.relative(hollow.door().getOpposite(), 2).above(3)));
            snap(ctx, sp, "potholes_obelisk_inside");
            java.util.Set<Integer> shotKinds = new java.util.HashSet<>();
            List<Obelisk> hollows = layout.obelisksIn(c - 400, c - 400, c + 400, c + 400).stream().filter(Obelisk::interior)
                    .sorted(Comparator.comparingDouble(o -> Math.hypot(o.x0() - c, o.z0() - c))).toList();
            for (Obelisk o : hollows) {
                if (shotKinds.size() >= 4) break;
                PotholesGenerator.Canvas cv = server.computeOnServer(s -> layout.canvas(o));
                for (int[] rm : cv.rooms) {
                    if (rm[3] == PotholesGenerator.ROOM_ENTRY || shotKinds.contains(rm[3])) continue;
                    shotKinds.add(rm[3]);
                    goTo(ctx, server, doorOf(o, origin).relative(o.door(), 3));
                    Direction in = o.door().getOpposite();
                    int ix0 = o.x0() + 2, iz0 = o.z0() + 2, ix1 = o.x0() + o.w() - 3, iz1 = o.z0() + o.d() - 3;
                    int cx = in.getStepX() > 0 ? ix0 : in.getStepX() < 0 ? ix1 : (rm[0] == ix0 ? ix1 : ix0);
                    int cz = in.getStepZ() > 0 ? iz0 : in.getStepZ() < 0 ? iz1 : iz0;
                    BlockPos cam = origin.offset(cx, rm[1], cz);
                    double up = rm[3] == PotholesGenerator.ROOM_INVERTED ? 3.5 : 1.6;
                    look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5,
                            new Vec3(origin.getX() + rm[0] + 0.5 + in.getStepX() * 1.5, rm[1] + F + up, origin.getZ() + rm[2] + 0.5 + in.getStepZ() * 1.5));
                    snap(ctx, sp, "potholes_room_" + PotholesGenerator.ROOM_NAMES[rm[3]]);
                }
            }
            System.out.println("[potholes] room photos: " + shotKinds.size() + " kinds, from " + hollows.size() + " hollow obelisks within 400 blocks");

            // a thousand blocks out: the building follows you right to the east wall
            server.runCommand("effect clear @p minecraft:night_vision");
            BlockPos far = origin.offset(PotholesGenerator.SIZE - 30, 1, c);
            int before = server.computeOnServer(s -> PotholesData.get(s).builtCount());
            tp(ctx, server, far.getX() + 0.5, far.getY() + 3, far.getZ() + 0.5, -90, 0);
            int waited = waitBuilt(ctx, server, far, PotholesBuilder.RADIUS);
            int after = server.computeOnServer(s -> PotholesData.get(s).builtCount());
            int[] wall = server.computeOnServer(s -> {
                ServerLevel lv = lvl(s);
                int full = 0, roofed = 0;
                for (int z = c - 20; z <= c + 20; z++) {
                    boolean ok = true;
                    for (int dy = 1; dy <= PotholesGenerator.HEADROOM; dy++) ok &= lv.getBlockState(origin.offset(PotholesGenerator.SIZE - 1, dy, z)).is(BackroomsMod.POTHOLES_PILLAR);
                    if (ok) full++;
                    if (lv.getBlockState(origin.offset(PotholesGenerator.SIZE - 20, PotholesGenerator.HEADROOM + 1, z)).isSolid()) roofed++;
                }
                return new int[]{full, roofed};
            });
            System.out.printf(Locale.ROOT, "[potholes] %d blocks out (by the east wall): %d more chunks built in %d ticks (%d in all); the wall stands full height on %d of 41 columns, roof on %d%n",
                    PotholesGenerator.SIZE - 30 - c, after - before, waited, after, wall[0], wall[1]);
            check(after - before >= 100 && wall[0] == 41 && wall[1] == 41, "the building didn't follow the player out to the wall");
            ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            ctx.runOnClient(mc -> mc.gui.hud.toggle());
            look(ctx, server, far.getX() - 10.5, F + 2, far.getZ() + 0.5, Vec3.atCenterOf(origin.offset(PotholesGenerator.SIZE - 1, 12, c + 6)));
            snap(ctx, sp, "potholes_east_wall");
            look(ctx, server, far.getX() + 0.5, F + 2, far.getZ() + 0.5, Vec3.atCenterOf(origin.offset(c, 6, c)));
            snap(ctx, sp, "potholes_fog");
            ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });

            // and out again by the manhole, and back down by the one left where the generator was
            server.runCommand("gamemode creative @p");
            tp(ctx, server, sp0.getX() - 1.5, sp0.getY(), sp0.getZ() + 0.5, 0, 0);
            String[] trip = server.computeOnServer(s -> {
                ServerLevel lv = lvl(s);
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                BlockPos exit = PotholesGenerator.exitOf(0);
                lv.getBlockState(exit).useWithoutItem(lv, p, new BlockHitResult(Vec3.atCenterOf(exit), Direction.UP, exit, false));
                String backIn = p.level().dimension().identifier() + " " + p.blockPosition().distManhattan(gen);
                ServerLevel ow = s.overworld();
                ow.getBlockState(gen).useWithoutItem(ow, p, new BlockHitResult(Vec3.atCenterOf(gen), Direction.UP, gen, false));
                return new String[]{backIn, p.level().dimension().identifier() + " " + PotholesData.get(s).containing(p.level(), p.blockPosition())};
            });
            System.out.printf(Locale.ROOT, "[potholes] out by the manhole: %s blocks from where the generator was; back down by that one: %s%n", trip[0], trip[1]);
            check(trip[0].equals("minecraft:overworld 0") || trip[0].equals("minecraft:overworld 1"), "the manhole out didn't lead back");
            check(trip[1].equals("backrooms:potholes 0"), "the manhole in didn't lead back down");
            System.out.println("[potholes] done");
        }
    }

    // ---------------------------------------------------------------- layouts

    private static void checkLayouts() {
        int seeds = 4, R = 300;
        int hollow = 0, obelisks = 0, holes = 0, wet = 0, minW = 99, maxW = 0, minH = 99, maxH = 0, deep = 0, wide = 0, posts = 0, pillars = 0;
        java.util.Set<Integer> depths = new java.util.TreeSet<>();
        double spacing = 0;
        int pairs = 0;
        long t0 = System.nanoTime();
        for (int seed = 0; seed < seeds; seed++) {
            PotholesGenerator.World L = new PotholesGenerator.World(9000 + seed, 0);
            int c = PotholesGenerator.SIZE / 2;
            List<int[]> pl = L.pillarsIn(c - R, c - R, c + R, c + R);
            pillars += pl.size();
            for (int[] a : pl) {
                if (Math.abs(a[0] - c) > R - 30 || Math.abs(a[1] - c) > R - 30) continue;
                double best = 1e9;
                for (int[] b : pl) if (a != b) best = Math.min(best, Math.hypot(a[0] - b[0], a[1] - b[1]));
                spacing += best;
                pairs++;
            }
            for (Obelisk o : L.obelisksIn(c - R, c - R, c + R, c + R)) {
                obelisks++;
                if (o.interior()) hollow++;
                minW = Math.min(minW, Math.min(o.w(), o.d()));
                maxW = Math.max(maxW, Math.max(o.w(), o.d()));
                minH = Math.min(minH, o.h());
                maxH = Math.max(maxH, o.h());
            }
            for (Pothole h : L.potholesIn(c - R, c - R, c + R, c + R)) {
                holes++;
                depths.add(h.depth());
                if (h.water() > 0) wet++;
                if (h.depth() >= 10) deep++;
                if (h.r() >= 6) wide++;
            }
            posts += L.postsIn(c - R, c - R, c + R, c + R).size();
            if (seed == 0) writePlan(L, c - 150, c - 150, 300, Path.of("screenshots", "400_potholes_plan.png"));
        }
        // the same seed gives the same Potholes, column for column and obelisk for obelisk, whoever works it out
        PotholesGenerator.World a = new PotholesGenerator.World(4242, 0), b = new PotholesGenerator.World(4242, 0);
        int same = 0, diff = 0;
        for (int x = 900; x < 1000; x += 3)
            for (int z = 900; z < 1000; z += 3) {
                if (a.occ(x, z) == b.occ(x, z) && java.util.Arrays.equals(a.dug(x, z), b.dug(x, z))) same++;
                else diff++;
            }
        for (Obelisk o : a.obelisksIn(800, 800, 1200, 1200))
            if (o.interior() && !a.canvas(o).blocks.equals(b.canvas(o).blocks)) diff++;
        int area = (2 * R) * (2 * R) * seeds / 1000;
        System.out.printf(Locale.ROOT, "[potholes] layouts: %d areas of %dx%d (in %.1f s): %d pillars, %.1f blocks apart on average (nearest neighbour); %d obelisks, "
                        + "%d hollow (%.0f%%), %d-%d wide, %d-%d high; %d potholes, depths %s, %d at least 10 deep, %d at least 12 across, %d with water; %d street lamps; "
                        + "worked out twice: %d columns the same, %d different%n",
                seeds, 2 * R, 2 * R, (System.nanoTime() - t0) / 1e9, pillars, spacing / pairs, obelisks, hollow, 100.0 * hollow / obelisks, minW, maxW, minH, maxH,
                holes, depths, deep, wide, wet, posts, same, diff);
        check(spacing / pairs > 16 && spacing / pairs < 24, "pillars aren't about 20 apart");
        check(pillars >= area * 2, "too few pillars");
        check(hollow * 100 >= obelisks * 6 && hollow * 100 <= obelisks * 15, "about one obelisk in ten should be hollow");
        check(minW <= 2 && maxW >= 9 && minH <= 8 && maxH >= 40, "obelisks don't vary enough");
        check(depths.size() >= 12 && deep >= seeds * 20 && wide >= seeds * 20 && wet > seeds * 100, "potholes don't vary enough");
        check(diff == 0, "the same seed didn't give the same Potholes");
    }

    private static void writePlan(PotholesGenerator.World L, int x0, int z0, int n, Path file) {
        int k = 3;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(n * k, n * k, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < n; x++)
            for (int z = 0; z < n; z++) {
                int lx = x0 + x, lz = z0 + z, o = L.occ(lx, lz), rgb;
                if (o == 1) rgb = 0xb8b4aa;
                else if (o == 2) rgb = L.obeliskNear(lx, lz, 0) != null && L.obeliskNear(lx, lz, 0).interior() ? 0xd0a030 : 0x6a2a8a;
                else if (o == 5) rgb = 0xff9030;
                else if (o == 3) rgb = 0x202020;
                else {
                    int[] d = L.dug(lx, lz);
                    rgb = d[0] > 0 ? (d[1] > 0 && d[0] > d[1] ? 0x2a5a7a : Math.max(0, 120 - d[0] * 8) * 0x010101) : 0x45454a;
                }
                for (int a = 0; a < k; a++) for (int b = 0; b < k; b++) img.setRGB(x * k + a, z * k + b, rgb);
            }
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            javax.imageio.ImageIO.write(img, "png", file.toFile());
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** Uses each relic, as a survival player, and checks it does what it should. */
    private static String[] relics(net.minecraft.server.MinecraftServer s, ServerLevel lv) {
        ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
        String[] out = new String[5];
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        out[0] = ObeliskItems.describe(p.blockPosition(), PotholesGenerator.exitOf(0));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ObeliskItems.WAYFINDING_SHARD));
        p.getMainHandItem().use(lv, p, InteractionHand.MAIN_HAND);
        var pig = net.minecraft.world.entity.EntityTypes.PIG.create(lv, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        pig.snapTo(p.getX() + 5, p.getY(), p.getZ(), 0, 0);
        lv.addFreshEntity(pig);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ObeliskItems.HUMMING_STONE));
        p.getMainHandItem().use(lv, p, InteractionHand.MAIN_HAND);
        out[1] = "pig glowing " + pig.hasEffect(MobEffects.GLOWING) + ", on cooldown " + p.getCooldowns().isOnCooldown(p.getMainHandItem());
        check(pig.hasEffect(MobEffects.GLOWING), "the humming stone didn't light up the pig");
        pig.discard();
        Sanity.set(p, 40);
        p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200));
        new ItemStack(ObeliskItems.STILLWATER_VIAL).finishUsingItem(lv, p);
        out[2] = "sanity 40 -> " + Sanity.get(p) + ", night vision " + p.hasEffect(MobEffects.NIGHT_VISION) + ", darkness " + p.hasEffect(MobEffects.DARKNESS);
        check(Sanity.get(p) >= 64 && p.hasEffect(MobEffects.NIGHT_VISION) && !p.hasEffect(MobEffects.DARKNESS), "the vial didn't work");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ObeliskItems.HOLLOW_FEATHER));
        p.getMainHandItem().use(lv, p, InteractionHand.MAIN_HAND);
        out[3] = "slow falling " + p.hasEffect(MobEffects.SLOW_FALLING);
        check(p.hasEffect(MobEffects.SLOW_FALLING), "the feather didn't work");
        BlockPos floor = p.blockPosition().below().relative(Direction.NORTH, 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ObeliskItems.SODIUM_EMBER, 3));
        p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
        out[4] = "ember placed " + lv.getBlockState(floor.above()).is(BackroomsMod.OBELISK_EMBER) + ", light " + BackroomsMod.OBELISK_EMBER.defaultBlockState().getLightEmission()
                + ", " + p.getMainHandItem().getCount() + " left";
        check(lv.getBlockState(floor.above()).is(BackroomsMod.OBELISK_EMBER) && p.getMainHandItem().getCount() == 2, "the ember didn't go down");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.removeEffect(MobEffects.NIGHT_VISION);
        p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        return out;
    }

    // ---------------------------------------------------------------- helpers

    private static ServerLevel lvl(net.minecraft.server.MinecraftServer s) {
        return s.getLevel(PotholesData.DIMENSION);
    }

    /** Teleports there (in the Potholes) and waits until the builder has put up everything round it. */
    private static void goTo(ClientGameTestContext ctx, TestServerContext server, BlockPos at) {
        tp(ctx, server, at.getX() + 0.5, PotholesGenerator.FLOOR_Y + 3, at.getZ() + 0.5, 0, 0);
        waitBuilt(ctx, server, at, 3);
    }

    /** Waits (up to 60 s) until every chunk within {@code radius} of {@code at} is built; returns the ticks waited. */
    private static int waitBuilt(ClientGameTestContext ctx, TestServerContext server, BlockPos at, int radius) {
        for (int t = 0; t < 1200; t += 10) {
            boolean done = server.computeOnServer(s -> {
                PotholesData d = PotholesData.get(s);
                for (int cx = (at.getX() >> 4) - radius; cx <= (at.getX() >> 4) + radius; cx++)
                    for (int cz = (at.getZ() >> 4) - radius; cz <= (at.getZ() >> 4) + radius; cz++) {
                        int lx = cx * 16 - PotholesGenerator.originOf(0).getX(), lz = cz * 16;
                        if (lx < 0 || lz < 0 || lx >= PotholesGenerator.SIZE || lz >= PotholesGenerator.SIZE) continue;
                        if (!d.isBuilt(cx, cz)) return false;
                    }
                return true;
            });
            if (done) return t;
            ctx.waitTicks(10);
        }
        throw new AssertionError("the builder didn't keep up round " + at);
    }

    private static BlockPos doorOf(Obelisk o, BlockPos origin) {
        int mx = o.x0() + o.w() / 2, mz = o.z0() + o.d() / 2;
        Direction d = o.door();
        int ex = d.getStepX() > 0 ? o.x0() + o.w() - 1 : d.getStepX() < 0 ? o.x0() : mx;
        int ez = d.getStepZ() > 0 ? o.z0() + o.d() - 1 : d.getStepZ() < 0 ? o.z0() : mz;
        return origin.offset(ex, 1, ez);
    }

    private static boolean passable(ServerLevel lv, BlockPos p) {
        return lv.getBlockState(p).getCollisionShape(lv, p).isEmpty();
    }

    private static boolean standable(ServerLevel lv, BlockPos p) {
        return passable(lv, p) && passable(lv, p.above()) && !passable(lv, p.below());
    }

    /** Walks like a player from {@code start} toward {@code goal}: along, a block up, and down drops of up to three. */
    private static boolean walk(ServerLevel lv, BlockPos start, BlockPos goal, int r) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> q = new java.util.ArrayDeque<>();
        seen.add(start);
        q.add(start);
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            if (p.getX() == goal.getX() && p.getZ() == goal.getZ() && Math.abs(p.getY() - goal.getY()) <= 1) return true;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                if (Math.abs(n.getX() - goal.getX()) > r || Math.abs(n.getZ() - goal.getZ()) > r) continue;
                BlockPos to = null;
                if (standable(lv, n)) to = n;
                else if (standable(lv, n.above()) && passable(lv, p.above(2))) to = n.above();
                else if (passable(lv, n) && passable(lv, n.above()))
                    for (int k = 1; k <= 3 && to == null; k++) {
                        if (!passable(lv, n.below(k - 1))) break;
                        if (standable(lv, n.below(k))) to = n.below(k);
                    }
                if (to != null && seen.add(to)) q.add(to);
            }
        }
        return false;
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:potholes run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        tp(ctx, server, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(25);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
