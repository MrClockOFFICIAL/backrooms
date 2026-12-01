package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.bacteria.BacteriaEntities;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.MachineBlock;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Fisher Mill: a generator in a Level 0 wall turns into a crawl hole; crawling through
 * lands you inside a dark, boarded-up mill full of rusted machinery, and the hole inside
 * takes you back. Only Momo turns up in there, never the Bacteria.
 */
public class FisherMillClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 120;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.mind.Deception.legacy = true;          // her old, predictable answers: these check her basics
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.BackroomsGenerator.legacyPlanner = true;   // these check the alpha Level 0 layout
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.fisher_mill.FisherMillPortal.inPlace = true;   // the mill built over the hole, in the test world
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty normal");
            server.runCommand("gamemode survival @p");

            // Momo's screams and stalking sounds, and the mill's ambience, are all loaded
            for (String id : new String[]{"entity.momo.scream", "entity.momo.attack_scream", "entity.momo.stalk", "ambient.backrooms.mill",
                    "ambient.backrooms.mill.creak", "ambient.backrooms.mill.bang", "ambient.backrooms.mill.creepy"}) {
                boolean loaded = ctx.computeOnClient(mc -> mc.getSoundManager().getSoundEvent(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", id)) != null);
                check(loaded, "sound not loaded: " + id);
            }
            BlockPos gen = new BlockPos(1500, 0, 1500);
            tp(ctx, server, 1500.5, 0, 1502.5, 180, 0);
            // a wall east of the spawn point, at floor level (a big open hall can have none in reach: then another layout)
            BlockPos[] wall = null;
            for (int seed = 0; wall == null && seed < 8; seed++) {
                long sd = 1234 + seed;
                wall = server.computeOnServer(s -> {
                    BackroomsGenerator.Layout L = BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(sd), false);
                    BlockPos p = L.spawn;
                    for (int i = 1; i < 40; i++) {
                        BlockPos q = p.east(i);
                        if (!lvl(s).getBlockState(q).isAir() && !lvl(s).getBlockState(q.above()).isAir())
                            return new BlockPos[]{q, q.west()};
                    }
                    return null;
                });
            }
            check(wall != null, "no wall east of the spawn");
            BlockPos w = wall[0], stand = wall[1];
            tp(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 0);   // facing east, at the wall
            server.runCommand("setblock " + w.getX() + " " + w.getY() + " " + w.getZ() + " backrooms:fisher_mill_generator");
            ctx.waitTicks(2);
            long t0 = System.nanoTime();
            server.runOnServer(s -> lvl(s).getBlockState(w).useWithoutItem(lvl(s), player(s),
                    new BlockHitResult(Vec3.atCenterOf(w), Direction.WEST, w, false)));
            long ms = (System.nanoTime() - t0) / 1_000_000;
            ctx.waitTicks(20);
            FisherMillGenerator.Mill mill = FisherMillGenerator.last;
            check(mill != null, "no mill built");
            System.out.printf(Locale.ROOT, "[mill-test] built in %d ms at %s..%s: %d machines, %d boarded windows, %d bulbs, %d rooms%n",
                    ms, mill.min(), mill.max(), mill.machines(), mill.boards(), mill.bulbs(), mill.rooms());
            check(server.computeOnServer(s -> lvl(s).getBlockState(w).is(BackroomsMod.CRAWL_HOLE)
                    && lvl(s).getBlockState(w).getValue(net.lal.backrooms.fisher_mill.CrawlHoleBlock.FACING) == Direction.WEST), "the generator didn't become a crawl hole facing you");
            check(mill.machines() >= 400, "too little machinery");
            System.out.println("[mill-test] full-size forklifts: " + net.lal.backrooms.fisher_mill.FisherMillGenerator.lastForklifts);
            check(net.lal.backrooms.fisher_mill.FisherMillGenerator.lastForklifts >= 2, "no full-size forklifts");
            // a photo of one, from in front of its forks
            BlockPos fork = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(mill.min(), mill.max()))
                    if (lvl(s).getBlockState(q).is(BackroomsMod.BIG_FORKLIFT)
                            && lvl(s).getBlockState(q).getValue(net.lal.backrooms.level94.VehicleBlock.Forklift.PART) == 0) return q.immutable();
                return null;
            });
            if (fork != null) {
                Direction fd = server.computeOnServer(s -> lvl(s).getBlockState(fork).getValue(net.lal.backrooms.level94.VehicleBlock.FACING));
                Vec3 eye = Vec3.atBottomCenterOf(fork.relative(fd, 4).relative(fd.getClockWise(), 2));
                server.runCommand("effect give @p night_vision 60 0 true");
                look(ctx, server, eye.x, eye.y, eye.z, Vec3.atCenterOf(fork.relative(fd.getOpposite(), 1)).add(0, 0.3, 0));
                snap(ctx, sp, "forklift_full_size");
            }
            check(mill.rooms() >= 30, "too few rooms off the hallways");
            check(mill.boards() >= 20, "too few boarded windows");
            check(mill.bulbs() >= 30 && mill.bulbs() <= 400, "bulb count off");

            int[] survey = server.computeOnServer(s -> survey(lvl(s), mill));
            // the lighting engine can still be catching up with a freshly built mill (it lags when the server is busy): give it time
            for (int wait = 0; wait < 30 && survey[4] > 0; wait++) {
                ctx.waitTicks(20);
                survey = server.computeOnServer(s -> survey(lvl(s), mill));
            }
            System.out.printf(Locale.ROOT, "[mill-test] kinds of machine %d, plywood %d, interior air %d, dark %d%% (block<=3, sky 0), sky-lit %d%n",
                    survey[0], survey[1], survey[2], survey[3] * 100 / Math.max(1, survey[2]), survey[4]);
            check(survey[0] >= 30, "not enough kinds of machinery and fittings");
            // every floor can be walked to from the way in, and nearly all of each floor
            int[][] reach = server.computeOnServer(s -> reach(lvl(s), mill));
            for (int f = 0; f < FisherMillGenerator.FLOORS; f++) {
                System.out.printf(Locale.ROOT, "[mill-test] floor %d: %d of %d floor spots reachable (%d%%)%n",
                        f + 1, reach[f][0], reach[f][1], reach[f][0] * 100 / Math.max(1, reach[f][1]));
                check(reach[f][0] * 100 >= reach[f][1] * 85, "floor " + (f + 1) + " is mostly cut off");
            }
            check(survey[3] * 100 >= survey[2] * 70, "the mill isn't dark enough");
            check(survey[4] == 0, "daylight gets into the mill");
            check(survey[5] == 0, "plywood can be broken");

            // the generator side, before going in
            hud(ctx, false);
            look(ctx, server, stand.getX() - 2.5, stand.getY(), stand.getZ() + 0.5, Vec3.atCenterOf(w).add(0, -0.3, 0));
            snap(ctx, sp, "fisher_mill_crawl_hole_level0");

            // crawl in
            tp(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, -90, 30);
            server.runOnServer(s -> lvl(s).getBlockState(w).useWithoutItem(lvl(s), player(s),
                    new BlockHitResult(Vec3.atCenterOf(w), Direction.WEST, w, false)));
            ctx.waitTicks(40);
            boolean inside = server.computeOnServer(s -> FisherMills.inMill(lvl(s), player(s)));
            boolean backrooms = server.computeOnServer(s -> MomoSpawner.inBackrooms(lvl(s), player(s)));
            BlockPos at = server.computeOnServer(s -> player(s).blockPosition());
            System.out.printf(Locale.ROOT, "[mill-test] crawled in to %s: inMill=%s inBackrooms=%s%n", at, inside, backrooms);
            check(inside, "crawling didn't take you into the mill");
            check(!backrooms, "the mill counts as the backrooms");
            check(at.distManhattan(mill.innerHole().east()) <= 1, "arrived away from the inner hole");

            // Bacteria never spawn in there, even when they always would
            BacteriaConfig.get().spawnChance = 1;
            BacteriaConfig.get().cooldownTicks = 0;
            ctx.waitTicks(Math.max(20, BacteriaConfig.get().spawnCheckIntervalTicks) * 2 + 10);
            int bacteria = server.computeOnServer(s -> lvl(s).getEntities(BacteriaEntities.BACTERIA, e -> e.isAlive()).size());
            BacteriaConfig.get().spawnChance = 0;
            check(bacteria == 0, "the Bacteria spawned in the mill");

            // Momo does
            MomoConfig.get().spawnChance = 1;
            MomoConfig.get().apparitionChance = 0;
            int momo = 0;
            for (int i = 0; i < 12 && momo == 0; i++) {
                ctx.waitTicks(Math.max(20, MomoConfig.get().spawnCheckIntervalTicks));
                momo = server.computeOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive()).size()
                        + (net.lal.backrooms.momo.encounter.EncounterTracker.get(lvl(s)).get(player(s).getUUID()).lastEncounter() > 0 ? 1 : 0));
            }
            MomoConfig.get().spawnChance = 0;
            System.out.printf(Locale.ROOT, "[mill-test] momo in the mill: %d%n", momo);
            check(momo > 0, "Momo never turned up in the mill");
            server.runCommand("kill @e[type=backrooms:momo]");
            ctx.waitTicks(5);

            // photos: as dark as it is, then with night vision to see the machinery
            BlockPos mn = mill.min();
            int fx = mn.getX(), fy = mn.getY(), fz = mn.getZ();
            double ey = fy + 1;
            look(ctx, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, new Vec3(fx + 20, ey + 1.5, fz + FisherMillGenerator.D / 2.0));
            ctx.waitTicks(200);
            snap(ctx, sp, "fisher_mill_inside_dark");
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            snap(ctx, sp, "fisher_mill_inside_ground_floor");
            int FH = FisherMillGenerator.FH, MW = FisherMillGenerator.W, MD = FisherMillGenerator.D;
            for (int f = 0; f < 3; f++) {                                     // down the hallways
                int y = fy + f * FH + 1;
                look(ctx, server, fx + 19.5, y, fz + 3.5, new Vec3(fx + 19.5, y + 1.3, fz + 40));
                snap(ctx, sp, "fisher_mill_floor" + (f + 1) + "_hallway");
            }
            int[] room = {0};
            for (MachineBlock.Kind k : new MachineBlock.Kind[]{MachineBlock.Kind.PIPE_SHELF, MachineBlock.Kind.TOOL_RACK, MachineBlock.Kind.DESK,
                    MachineBlock.Kind.CONTROL_DESK, MachineBlock.Kind.BOILER, MachineBlock.Kind.CLOCK, MachineBlock.Kind.BUTTON_STATION}) {
                BlockPos[] cam = server.computeOnServer(s -> roomShot(lvl(s), mill, k));
                if (cam == null) { System.out.println("[mill-test] no camera spot for " + k); continue; }
                look(ctx, server, cam[0].getX() + 0.5, cam[0].getY(), cam[0].getZ() + 0.5, Vec3.atCenterOf(cam[1]));
                snap(ctx, sp, "fisher_mill_storage_" + k.name().toLowerCase(Locale.ROOT));
                room[0]++;
            }
            check(room[0] >= 5, "couldn't find the offices, control rooms, utility rooms and the rest");
            String[] halls = {"roller_mills", "purifiers", "sifters", "packing", "bins", "drive_floor"};
            for (int f = FisherMillGenerator.STORAGE_FLOORS; f < FisherMillGenerator.FLOORS; f++) {
                int y = fy + f * FH + 1;
                look(ctx, server, fx + 3.5, y, fz + 3.5, new Vec3(fx + MW * 0.57, y + 1, fz + MD * 0.5));
                snap(ctx, sp, "fisher_mill_floor" + (f + 1) + "_" + halls[f - FisherMillGenerator.STORAGE_FLOORS]);
            }
            // the bottom of the stairs, looking up
            check(mill.stairwells().size() == 4, "a stairwell on each side");
            var north = mill.stairwells().get(0);
            look(ctx, server, local(north, 8, fy + 1, 9), local(north, 1.5, fy + 4, 4));
            snap(ctx, sp, "fisher_mill_stairs");
            // the stairwell: concrete flights with yellow pipe handrails, walled in, tagged all over
            int concreteSteps = server.computeOnServer(s -> count(lvl(s), mill.min(), mill.max(), BackroomsMod.FISHER_MILL_CONCRETE_STAIRS));
            System.out.printf(Locale.ROOT, "[mill-test] stairwell: %d concrete steps, %d handrail pieces, %d tags and sheets on its walls%n",
                    concreteSteps, mill.stairRails(), mill.stairwellTags());
            check(concreteSteps >= (FisherMillGenerator.FLOORS - 1) * 14, "the stairs aren't concrete");
            check(server.computeOnServer(s -> count(lvl(s), mill.min(), mill.max(), BackroomsMod.FISHER_MILL_STAIRS)) == 0, "wooden stairs left");
            check(mill.stairRails() >= (FisherMillGenerator.FLOORS - 1) * 12, "handrails missing");
            check(mill.stairwellTags() >= FisherMillGenerator.FLOORS * 10, "no old tags or sheet metal in the stairwells");
            int decalBlocks = server.computeOnServer(s -> count(lvl(s), mill.min(), mill.max(), BackroomsMod.GRAFFITI_DECAL));
            int kindsUsed = server.computeOnServer(s -> {
                java.util.Set<Integer> tiles = new java.util.HashSet<>();
                for (BlockPos q : BlockPos.betweenClosed(mill.min(), mill.max())) {
                    var st = lvl(s).getBlockState(q);
                    if (st.is(BackroomsMod.GRAFFITI_DECAL)) tiles.add(st.getValue(net.lal.backrooms.fisher_mill.GraffitiDecalBlock.TILE));
                }
                return tiles.size();
            });
            System.out.printf(Locale.ROOT, "[mill-test] graffiti: %d pieces sprayed, %d decal blocks, %d of %d different tiles%n",
                    mill.graffitiPieces(), decalBlocks, kindsUsed, net.lal.backrooms.fisher_mill.GraffitiPieces.TILES);
            check(mill.graffitiPieces() >= 600, "too little graffiti");
            check(kindsUsed >= net.lal.backrooms.fisher_mill.GraffitiPieces.TILES / 2, "the same few pieces over and over");
            // no piece near another copy of itself, and they don't all sit square on the grid
            int[] spacing = server.computeOnServer(s -> {
                var pieces = net.lal.backrooms.fisher_mill.GraffitiPieces.PIECES;
                java.util.Map<Integer, java.util.List<BlockPos>> firsts = new java.util.HashMap<>();
                java.util.Set<Integer> offsets = new java.util.HashSet<>();
                for (BlockPos q : BlockPos.betweenClosed(mill.min(), mill.max())) {
                    var st = lvl(s).getBlockState(q);
                    if (!st.is(BackroomsMod.GRAFFITI_DECAL)) continue;
                    offsets.add(st.getValue(net.lal.backrooms.fisher_mill.GraffitiDecalBlock.OFFSET));
                    int tile = st.getValue(net.lal.backrooms.fisher_mill.GraffitiDecalBlock.TILE);
                    for (int i = 0; i < pieces.length; i++)
                        if (tile == pieces[i][2] + (pieces[i][1] - 1) * pieces[i][0]) firsts.computeIfAbsent(i, k -> new java.util.ArrayList<>()).add(q.immutable());
                }
                int closest = Integer.MAX_VALUE;
                for (var list : firsts.values())
                    for (int a = 0; a < list.size(); a++)
                        for (int c = a + 1; c < list.size(); c++) closest = Math.min(closest, list.get(a).distManhattan(list.get(c)));
                return new int[]{closest, offsets.size()};
            });
            System.out.printf(Locale.ROOT, "[mill-test] graffiti: closest repeat of a piece %d blocks apart; %d different offsets in use%n", spacing[0], spacing[1]);
            check(spacing[0] >= FisherMillGenerator.REPEAT_GAP - 2, "the same piece sprayed close to itself");
            check(spacing[1] >= 6, "the pieces all sit the same way on their blocks");
            int oldGap = server.computeOnServer(s -> {
                java.util.Map<net.minecraft.world.level.block.Block, java.util.List<BlockPos>> byTag = new java.util.HashMap<>();
                for (BlockPos q : BlockPos.betweenClosed(mill.min(), mill.max())) {
                    var bl = lvl(s).getBlockState(q).getBlock();
                    if (BackroomsMod.FISHER_MILL_GRAFFITI.contains(bl)) byTag.computeIfAbsent(bl, k -> new java.util.ArrayList<>()).add(q.immutable());
                }
                int closest = Integer.MAX_VALUE;
                for (var list : byTag.values())
                    for (int a = 0; a < list.size(); a++)
                        for (int c = a + 1; c < list.size(); c++) closest = Math.min(closest, list.get(a).distManhattan(list.get(c)));
                return closest;
            });
            System.out.printf(Locale.ROOT, "[mill-test] old tag blocks: closest repeat %d blocks apart%n", oldGap);
            check(oldGap >= FisherMillGenerator.REPEAT_GAP, "the same tag block sprayed close to itself");
            int f2y = fy + 2 * FH + 1;
            look(ctx, server, local(north, 5, f2y, 9.5), local(north, 5, fy + FH + 3, 2));                // down the flight from floor 3
            snap(ctx, sp, "fisher_mill_stairwell_down");
            int f5y = fy + 4 * FH + 1;
            look(ctx, server, local(north, 1, f5y, 9.5), local(north, 10, f5y + 1.5, 4.5));                // across the landing to the area door
            snap(ctx, sp, "fisher_mill_stairwell_landing");
            look(ctx, server, local(north, 0.5, f5y, 0.5), local(north, 2, f5y + 3, 6));                  // up the next flight
            snap(ctx, sp, "fisher_mill_stairwell_up");
            // a lamp that still works
            BlockPos lamp = server.computeOnServer(s -> findLitLamp(lvl(s), mill));
            check(lamp != null, "no lit industrial lamps");
            BlockPos lampCam = server.computeOnServer(s -> {
                BlockPos fl = lamp.below(FisherMillGenerator.FH - 2);
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos c = fl.relative(d, 4);
                    if (passable(lvl(s), c) && passable(lvl(s), c.above()) && !passable(lvl(s), c.below())) return c;
                }
                return fl;
            });
            look(ctx, server, lampCam.getX() + 0.5, lampCam.getY(), lampCam.getZ() + 0.5, Vec3.atCenterOf(lamp));
            snap(ctx, sp, "fisher_mill_industrial_lamp");

            // the sliding doors off the stair landings: one per floor; the rusted ones stay put, the rest slide open and shut
            check(mill.areas().size() == 4 * FisherMillGenerator.FLOORS, "an area off every stairwell on every floor");
            int stuck = 0, asb = 0;
            for (FisherMillGenerator.Area a : mill.areas()) {
                check(server.computeOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.door(lvl(s), a.door()).size()) == 6, "a door isn't 2 x 3");
                check(server.computeOnServer(s -> lvl(s).getBlockState(a.door().above(3)).is(BackroomsMod.DOOR_RAIL)), "no rail over a door");
                int fibres = server.computeOnServer(s -> count(lvl(s), a.min(), a.max(), BackroomsMod.ASBESTOS_AIR));
                check(a.asbestos() == (fibres > 20), "asbestos air where it shouldn't be, or none where it should: asbestos " + a.asbestos() + ", " + fibres + " fibres in " + a.min() + " to " + a.max());
                boolean tape = server.computeOnServer(s -> lvl(s).getBlockState(a.door().relative(a.facing())).is(BackroomsMod.FALLEN_TAPE));
                check(a.asbestos() == tape, "fallen tape doesn't match the asbestos areas");
                String msg = server.computeOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.slide(lvl(s), a.door()));
                boolean moved = !server.computeOnServer(s -> lvl(s).getBlockState(a.door()).is(BackroomsMod.SLIDING_DOOR));
                if (a.stuck()) {
                    stuck++;
                    check(!moved && msg.contains("budge"), "a rusted door moved");
                } else {
                    check(moved, "a door wouldn't open: " + msg);
                    check(server.computeOnServer(s -> lvl(s).getBlockState(a.open()).is(BackroomsMod.SLIDING_DOOR)), "the door didn't slide along its rail");
                    String back = server.computeOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.slide(lvl(s), a.open()));
                    check(server.computeOnServer(s -> lvl(s).getBlockState(a.door()).is(BackroomsMod.SLIDING_DOOR)), "the door didn't slide shut: " + back);
                }
                if (a.asbestos()) asb++;
            }
            System.out.printf(Locale.ROOT, "[mill-test] stair doors: %d of %d rusted shut, %d asbestos areas%n", stuck, mill.areas().size(), asb);
            // the stairwells' doors onto their hallways: one a floor in each, and every one opens
            check(mill.stairDoors().size() == 4 * FisherMillGenerator.FLOORS, "a hallway door on every landing");
            for (var d : mill.stairDoors()) {
                check(server.computeOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.door(lvl(s), d.door()).size()) == 6, "a stairwell door isn't 2 x 3");
                Direction facing = server.computeOnServer(s -> lvl(s).getBlockState(d.door()).getValue(net.lal.backrooms.fisher_mill.SlidingDoorBlock.FACING));
                String msg = server.computeOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.slide(lvl(s), d.door()));
                check(server.computeOnServer(s -> lvl(s).getBlockState(d.open()).is(BackroomsMod.SLIDING_DOOR)), "a stairwell door wouldn't open: " + msg);
                BlockPos way = d.door().relative(facing.getOpposite());
                check(server.computeOnServer(s -> lvl(s).getBlockState(way).getCollisionShape(lvl(s), way).isEmpty()), "no way through the stairwell door");
                server.runOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.slide(lvl(s), d.open()));
                check(server.computeOnServer(s -> lvl(s).getBlockState(d.door()).is(BackroomsMod.SLIDING_DOOR)), "a stairwell door didn't shut");
            }
            // photos: up a stairwell, its door open onto the hallway, the hallway out to the hall
            var east = mill.stairwells().get(1);
            var nd = mill.stairDoors().get(FisherMillGenerator.FLOORS + 5);
            int ny = nd.door().getY();
            look(ctx, server, local(east, 8, ny, 9), local(east, 2, ny + 3, 2));
            snap(ctx, sp, "fisher_mill_nw_stairwell");
            server.runOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.slide(lvl(s), nd.door()));
            look(ctx, server, local(east, 3, ny, 8), local(east, 7.5, ny + 1.2, 12));
            snap(ctx, sp, "fisher_mill_nw_stairwell_door_open");
            look(ctx, server, local(east, 7.5, ny, 12.5), local(east, 7.5, ny + 1.2, 30));
            snap(ctx, sp, "fisher_mill_nw_hallway");
            server.runOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.slide(lvl(s), nd.open()));
            java.util.Set<Integer> sheets = new java.util.TreeSet<>();
            for (FisherMillGenerator.Area a : mill.areas())
                sheets.add(server.computeOnServer(s -> lvl(s).getBlockState(a.door()).getValue(net.lal.backrooms.fisher_mill.SlidingDoorBlock.VARIANT)));
            System.out.println("[mill-test] door sheets used (0 = bare): " + sheets);
            check(sheets.size() >= 2, "every door has the same sheet");

            // an asbestos area (building more mills until one turns up)
            FisherMillGenerator.Area asbestos = mill.areas().stream().filter(FisherMillGenerator.Area::asbestos).findFirst().orElse(null);
            for (int k = 0; k < 12 && asbestos == null; k++) {
                BlockPos at3 = new BlockPos(3200 + k * 120, 0, 3200);
                FisherMillGenerator.Mill m3 = server.computeOnServer(s -> FisherMillGenerator.generate(lvl(s), at3, Direction.WEST, RandomSource.create()));
                asbestos = m3.areas().stream().filter(FisherMillGenerator.Area::asbestos).findFirst().orElse(null);
            }
            check(asbestos != null, "no asbestos areas in a dozen mills");
            FisherMillGenerator.Area as = asbestos;
            BlockPos dz = as.door();
            ctx.waitTicks(20);
            Direction af = as.facing();
            BlockPos cam = dz.relative(af, 4).relative(af.getCounterClockWise());
            look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, Vec3.atCenterOf(dz).add(0, 0.7, 0));
            snap(ctx, sp, "fisher_mill_asbestos_door_taped");
            server.runOnServer(s -> net.lal.backrooms.fisher_mill.SlidingDoorBlock.slide(lvl(s), dz));
            snap(ctx, sp, "fisher_mill_asbestos_door_open");
            server.runOnServer(s -> {
                player(s).setHealth(20);
                player(s).getFoodData().setFoodLevel(17);                     // no natural healing to hide the damage
                player(s).getFoodData().setSaturation(0);
            });
            double cx = (as.min().getX() + as.max().getX()) / 2.0 + 0.5, cz = (as.min().getZ() + as.max().getZ()) / 2.0 + 0.5;
            // first with a respirator on: nothing gets through
            server.runOnServer(s -> player(s).setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.RESPIRATOR)));
            tp(ctx, server, cx, as.min().getY(), cz, 0, 0);
            ctx.waitTicks(60);
            check(!server.computeOnServer(s -> player(s).hasEffect(BackroomsMod.FISHER_MILLS_DISEASE)), "the respirator didn't keep the asbestos out");
            check(server.computeOnServer(s -> player(s).getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).getDamageValue()) > 0, "the respirator doesn't wear");
            server.runOnServer(s -> player(s).setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY));
            look(ctx, server, cx, as.min().getY(), cz, new Vec3(as.min().getX() + 0.5, as.min().getY() + 1.5, as.max().getZ()));
            ctx.waitTicks(20);
            boolean sick = server.computeOnServer(s -> player(s).hasEffect(BackroomsMod.FISHER_MILLS_DISEASE));
            check(sick, "breathing the asbestos didn't give you Fisher Mill's Disease");
            snap(ctx, sp, "fisher_mill_asbestos_area");
            ctx.waitTicks(420);
            float hp = server.computeOnServer(s -> player(s).getHealth());
            System.out.printf(Locale.ROOT, "[mill-test] after ~22 s in the asbestos: health %.1f of 20%n", hp);
            check(hp <= 18.01f && hp >= 16.99f, "Fisher Mill's Disease should take 1 HP every 10 seconds (health " + hp + ")");
            BlockPos outside = dz.relative(af, 2);
            tp(ctx, server, outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5, 90, 0);
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> player(s).hasEffect(BackroomsMod.FISHER_MILLS_DISEASE)), "the disease should linger after you leave");
            // and your vision shakes: the camera wobbles off where you're facing (frames for a little film of it)
            float shakeMax = 0;
            java.util.Set<Long> seen = new java.util.HashSet<>();
            for (int k = 0; k < 24; k++) {
                ctx.waitTicks(2);
                float[] d = ctx.computeOnClient(mc -> new float[]{Mth.wrapDegrees(mc.gameRenderer.mainCamera().yRot() - mc.player.getYRot()),
                        mc.gameRenderer.mainCamera().xRot() - mc.player.getXRot()});
                shakeMax = Math.max(shakeMax, Math.max(Math.abs(d[0]), Math.abs(d[1])));
                seen.add(Math.round(d[0] * 100) * 100000L + Math.round(d[1] * 100));
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format("shake_%02d", k)).withSize(800, 450).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots", "shake")));
            }
            System.out.printf(Locale.ROOT, "[mill-test] diseased: vision shaking up to %.2f degrees off, %d different positions in 24 frames%n", shakeMax, seen.size());
            check(shakeMax > 0.3f && seen.size() > 12, "Fisher Mill's Disease should make your vision shake");
            server.runOnServer(s -> player(s).setHealth(20));
            // and old medicine cures it
            server.runOnServer(s -> new net.minecraft.world.item.ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.OLD_MEDICINE).finishUsingItem(lvl(s), player(s)));
            check(!server.computeOnServer(s -> player(s).hasEffect(BackroomsMod.FISHER_MILLS_DISEASE)), "old medicine didn't cure the disease");
            ctx.waitTicks(40);
            float still = ctx.computeOnClient(mc -> Math.abs(Mth.wrapDegrees(mc.gameRenderer.mainCamera().yRot() - mc.player.getYRot()))
                    + Math.abs(mc.gameRenderer.mainCamera().xRot() - mc.player.getXRot()));
            System.out.printf(Locale.ROOT, "[mill-test] cured: vision %.3f degrees off%n", still);
            check(still < 0.01f, "your vision should settle once you're cured");

            // rusted chests: plenty, each opens once and spills something; ward candles are rare in them
            System.out.printf(Locale.ROOT, "[mill-test] rusted chests: %d%n", mill.chests());
            check(mill.chests() >= 60 && mill.chests() <= 400, "rusted chests: too few or too many");
            int wards = 0, rolls = 4000;
            for (int k = 0; k < rolls; k++)
                if (net.lal.backrooms.fisher_mill.RustedChestBlock.roll(RandomSource.create(k)).stream().anyMatch(st -> st.is(BackroomsMod.WARD_CANDLE.asItem()))) wards++;
            System.out.printf(Locale.ROOT, "[mill-test] a ward candle in %.1f%% of chests%n", wards * 100.0 / rolls);
            check(wards * 100 >= rolls * 2 && wards * 100 <= rolls * 9, "ward candles should be rare (a few chests in a hundred)");
            BlockPos chestAt = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(mill.min(), mill.max())) if (lvl(s).getBlockState(q).is(BackroomsMod.RUSTED_CHEST)) return q.immutable();
                return null;
            });
            check(chestAt != null, "no chest found");
            tp(ctx, server, chestAt.getX() + 0.5, chestAt.getY() + 1, chestAt.getZ() + 0.5, 0, 0);
            server.runOnServer(s -> lvl(s).getBlockState(chestAt).useWithoutItem(lvl(s), player(s), new BlockHitResult(Vec3.atCenterOf(chestAt), Direction.UP, chestAt, false)));
            ctx.waitTicks(5);
            int dropped = server.computeOnServer(s -> lvl(s).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(chestAt).inflate(3)).size());
            check(dropped >= 1, "the chest had nothing in it");
            check(server.computeOnServer(s -> lvl(s).getBlockState(chestAt).getValue(net.lal.backrooms.fisher_mill.RustedChestBlock.OPEN)), "the chest didn't stay open");
            server.runCommand("kill @e[type=item]");

            // a ward candle: Momo won't appear near it, and if she comes close she's gone
            BlockPos here = server.computeOnServer(s -> player(s).blockPosition());
            server.runCommand("setblock " + here.getX() + " " + here.getY() + " " + here.getZ() + " backrooms:ward_candle");
            check(server.computeOnServer(s -> MomoSpawner.spawnMomo(lvl(s), player(s), net.lal.backrooms.momo.ai.MomoState.HUNTING, false)) == null,
                    "Momo appeared next to a ward candle");
            server.runCommand("summon backrooms:momo " + (here.getX() + 4) + " " + here.getY() + " " + here.getZ());
            ctx.waitTicks(45);
            int momoLeft = server.computeOnServer(s -> lvl(s).getEntities(MomoEntities.MOMO, e -> e.isAlive()).size());
            check(momoLeft == 0, "Momo stayed beside a ward candle");
            server.runCommand("setblock " + here.getX() + " " + here.getY() + " " + here.getZ() + " minecraft:air");

            server.runCommand("effect clear @p");
            hud(ctx, true);

            // and crawl back out
            BlockPos inner = mill.innerHole();
            server.runOnServer(s -> lvl(s).getBlockState(inner).useWithoutItem(lvl(s), player(s),
                    new BlockHitResult(Vec3.atCenterOf(inner), Direction.EAST, inner, false)));
            ctx.waitTicks(40);
            BlockPos back = server.computeOnServer(s -> player(s).blockPosition());
            System.out.printf(Locale.ROOT, "[mill-test] crawled back out to %s (stood at %s)%n", back, stand);
            check(back.equals(stand), "crawling out didn't bring you back to the generator");
            check(!server.computeOnServer(s -> FisherMills.inMill(lvl(s), player(s))), "still in the mill after crawling out");
            // more mills, to be sure every layout can be walked
            for (int k = 0; k < 10; k++) {
                BlockPos at2 = new BlockPos(2200 + k * 120, 0, 2200);
                int[][] rr = server.computeOnServer(s -> {
                    FisherMillGenerator.Mill m2 = FisherMillGenerator.generate(lvl(s), at2, Direction.WEST, RandomSource.create());
                    int[][] out = reach(lvl(s), m2);
                    for (int f = 0; f < FisherMillGenerator.FLOORS; f++) if (out[f][0] * 100 < out[f][1] * 90) dumpFloor(lvl(s), m2, f);
                    return out;
                });
                StringBuilder sb = new StringBuilder();
                for (int f = 0; f < FisherMillGenerator.FLOORS; f++) {
                    sb.append(' ').append(rr[f][0] * 100 / Math.max(1, rr[f][1])).append('%');
                    check(rr[f][0] * 100 >= rr[f][1] * 85, "extra mill " + k + ": floor " + (f + 1) + " is mostly cut off");
                }
                System.out.println("[mill-test] extra mill " + k + " reachable per floor:" + sb);
            }

            // every kind of machine in a row, in daylight, with the pipe, duct, plywood and bulb
            int sx = 1600, sy = -60, sz = 1600;
            server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d minecraft:air", sx - 2, sy, sz - 40, sx + 80, sy + 6, sz + 4));
            int i = 0;
            for (MachineBlock.Kind k : MachineBlock.Kind.values()) {
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:fisher_mill_%s[facing=north]",
                        sx + (i % 13) * 2, sy, sz + (i / 13) * 3, k.name().toLowerCase(Locale.ROOT)));
                i++;
            }
            String[] extra = {"rusted_pipe[axis=y]", "fisher_mill_duct[axis=x]", "plywood[facing=north]", "fisher_mill_debris", "fisher_mill_rusted_chest[facing=north]", "fisher_mill_rusted_chest[facing=north,open=true]", "ward_candle"};
            for (String e : extra) {
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:%s", sx + (i % 13) * 2, sy, sz + (i / 13) * 3, e));
                i++;
            }
            hud(ctx, false);
            server.runCommand("time set 6000");
            look(ctx, server, sx + 12, sy + 4, sz - 9, new Vec3(sx + 12, sy + 0.5, sz + 2));
            snap(ctx, sp, "fisher_mill_machines_lineup");
            look(ctx, server, sx + 3.5, sy + 1, sz - 3.5, new Vec3(sx + 3, sy + 0.5, sz + 0.5));
            snap(ctx, sp, "fisher_mill_machines_closeup");
            // the rusted chest, shut and pried open, and a ward candle
            look(ctx, server, sx + 6.5, sy + 1, sz + 7.6, new Vec3(sx + 6.5, sy + 0.4, sz + 9.5));
            snap(ctx, sp, "fisher_mill_chest_and_ward_candle");
            // a short flight with its handrail, side on, to see the posts meet the rail
            int rx = sx + 20, rz = sz + 14;
            for (int k = 0; k < 5; k++) {
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:fisher_mill_concrete_stairs[facing=south]", rx, sy + k, rz + k));
                for (int u = 0; u < k; u++) server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:fisher_mill_concrete", rx, sy + u, rz + k));
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:fisher_mill_stair_rail[facing=south,right=true,top=%s]",
                        rx, sy + k + 1, rz + k, k == 4 ? "true" : "false"));
            }
            // the floor above alongside the top of the flight, with the guard rail on its edge
            for (int z = rz + 2; z <= rz + 4; z++) {
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:fisher_mill_concrete", rx - 1, sy + 4, z));
                server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:fisher_mill_guard_rail[facing=east]", rx - 1, sy + 5, z));
            }
            server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d backrooms:fisher_mill_concrete", rx - 1, sy + 4, rz + 5, rx, sy + 4, rz + 7));
            look(ctx, server, rx + 5.5, sy + 2, rz + 2.5, new Vec3(rx + 0.5, sy + 3, rz + 2.5));
            snap(ctx, sp, "fisher_mill_stair_rail_side");
            look(ctx, server, rx + 3.5, sy + 6, rz + 8.5, new Vec3(rx + 0.2, sy + 5.5, rz + 3.5));
            snap(ctx, sp, "fisher_mill_stair_rail_top");

            // the four door sheets side by side: bare, and three coats of graffiti
            int dz0 = sz + 12;
            for (int v = 0; v < net.lal.backrooms.fisher_mill.SlidingDoorBlock.VARIANTS; v++)
                for (int col = 0; col < 2; col++)
                    for (int row = 0; row < 3; row++)
                        server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d backrooms:fisher_mill_sliding_door[facing=north,part=%d,variant=%d]",
                                sx + v * 3 + 1 - col, sy + row, dz0, col + 2 * row, v));
            look(ctx, server, sx + 5.5, sy + 1, dz0 - 9, new Vec3(sx + 5.5, sy + 1.5, dz0 + 0.5));
            snap(ctx, sp, "fisher_mill_sliding_door_sheets");
            hud(ctx, true);
            System.out.println("[mill-test] all checks passed");
        }
    }

    /** {kinds of machine, plywood, interior air, dark air, sky-lit air, plywood that breaks}. */
    private static int[] survey(ServerLevel level, FisherMillGenerator.Mill m) {
        java.util.Set<MachineBlock.Kind> kinds = java.util.EnumSet.noneOf(MachineBlock.Kind.class);
        int ply = 0, air = 0, dark = 0, sky = 0, breaks = 0;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int x = m.min().getX() + 2; x <= m.max().getX() - 2; x++)
            for (int y = m.min().getY(); y <= m.max().getY(); y++)
                for (int z = m.min().getZ() + 2; z <= m.max().getZ() - 2; z++) {
                    q.set(x, y, z);
                    var st = level.getBlockState(q);
                    if (st.getBlock() instanceof MachineBlock mb) kinds.add(mb.kind);
                    if (st.isAir()) {
                        air++;
                        int b = level.getBrightness(LightLayer.BLOCK, q), s = level.getBrightness(LightLayer.SKY, q);
                        if (b <= 3 && s == 0) dark++;
                        if (s > 0) sky++;
                    }
                }
        for (int x = m.min().getX(); x <= m.max().getX(); x++)
            for (int y = m.min().getY(); y <= m.max().getY(); y++)
                for (int z = m.min().getZ(); z <= m.max().getZ(); z++) {
                    q.set(x, y, z);
                    var st = level.getBlockState(q);
                    if (st.is(BackroomsMod.PLYWOOD)) {
                        ply++;
                        if (st.getDestroySpeed(level, q) >= 0) breaks++;
                    }
                }
        return new int[]{kinds.size(), ply, air, dark, sky, breaks};
    }

    /** A camera spot in front of a piece of {@code kind} anywhere in the mill: {camera, target}. */
    private static BlockPos[] roomShot(ServerLevel level, FisherMillGenerator.Mill m, MachineBlock.Kind kind) {
        for (int f = 0; f < FisherMillGenerator.FLOORS; f++) {
            int y = m.min().getY() + f * FisherMillGenerator.FH + 1;
            for (int x = m.min().getX() + 3; x < m.max().getX() - 2; x++)
                for (int z = m.min().getZ() + 3; z < m.max().getZ() - 2; z++)
                    for (int dy = 0; dy < 3; dy++) {
                        BlockPos p = new BlockPos(x, y + dy, z);
                        var st = level.getBlockState(p);
                        if (!(st.getBlock() instanceof MachineBlock mb) || mb.kind != kind) continue;
                        Direction f0 = st.getValue(MachineBlock.FACING);
                        BlockPos foot = p.below(dy);
                        for (Direction d : new Direction[]{f0, f0.getClockWise(), f0.getCounterClockWise(), f0.getOpposite()})
                        for (int k = 4; k >= 2; k--) for (int side = -1; side <= 1; side++) {
                            BlockPos cam = foot.relative(d, k).relative(d.getClockWise(), side);
                            boolean clear = true;
                            for (int j = 1; j <= k && clear; j++) clear = passable(level, foot.relative(d, j)) && passable(level, foot.relative(d, j).above());
                            if (clear && passable(level, cam) && passable(level, cam.above())) return new BlockPos[]{cam, p};
                        }
                    }
        }
        return null;
    }

    private static BlockPos findLitLamp(ServerLevel level, FisherMillGenerator.Mill m) {
        for (BlockPos p : BlockPos.betweenClosed(m.min(), m.max())) {
            var st = level.getBlockState(p);
            if (st.is(BackroomsMod.INDUSTRIAL_LAMP) && st.getValue(net.lal.backrooms.fisher_mill.IndustrialLampBlock.LIT)) return p.immutable();
        }
        return null;
    }

    private static int count(ServerLevel level, BlockPos a, BlockPos b, net.minecraft.world.level.block.Block block) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(a, b)) if (level.getBlockState(p).is(block)) n++;
        return n;
    }

    private static java.util.Set<BlockPos> lastSeen = java.util.Set.of();

    /** A map of one floor: '.' reached, 'X' standable but not reached, '#' solid, ' ' other. */
    private static void dumpFloor(ServerLevel level, FisherMillGenerator.Mill m, int f) {
        int y = m.min().getY() + f * FisherMillGenerator.FH + 1;
        for (int z = m.min().getZ(); z <= m.max().getZ(); z++) {
            StringBuilder sb = new StringBuilder("[mill-map] ");
            for (int x = m.min().getX(); x <= m.max().getX(); x++) {
                BlockPos p = new BlockPos(x, y, z);
                var st = level.getBlockState(p);
                char c = lastSeen.contains(p) ? '.' : standable(level, p) ? 'X' : st.isSolidRender() ? '#'
                        : st.getBlock() instanceof MachineBlock ? 'm' : st.getBlock() instanceof net.lal.backrooms.fisher_mill.SlidingDoorBlock ? 'D'
                        : st.isAir() ? ' ' : '+';
                sb.append(c);
            }
            System.out.println(sb);
        }
    }

    /** A point in a stairwell's own frame (lx across, lz in from its outside wall), in the world. */
    private static Vec3 local(FisherMillGenerator.Stairwell s, double lx, double y, double lz) {
        return new Vec3(s.origin().getX() + 0.5 + s.across().getStepX() * lx + s.in().getStepX() * lz, y,
                s.origin().getZ() + 0.5 + s.across().getStepZ() * lx + s.in().getStepZ() * lz);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, Vec3 from, Vec3 at) {
        look(ctx, server, from.x, from.y, from.z, at);
    }

    private static boolean passable(ServerLevel level, BlockPos p) {
        var st = level.getBlockState(p);
        if (st.getBlock() instanceof net.lal.backrooms.fisher_mill.SlidingDoorBlock && !st.getValue(net.lal.backrooms.fisher_mill.SlidingDoorBlock.STUCK)) return true;   // you can open it
        var shape = st.getCollisionShape(level, p);
        return shape.isEmpty() || shape.max(net.minecraft.core.Direction.Axis.Y) <= 0.1;
    }

    private static boolean standable(ServerLevel level, BlockPos p) {
        return passable(level, p) && passable(level, p.above()) && !passable(level, p.below());
    }

    /**
     * Walks the mill from the inner crawl hole: steps, one-block climbs, stairs, and drops
     * through holes. Per floor: {floor-level spots reached, floor-level spots standable}.
     */
    private static int[][] reach(ServerLevel level, FisherMillGenerator.Mill m) {
        int FH = FisherMillGenerator.FH, y0 = m.min().getY();
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>();
        BlockPos start = m.innerHole().east();
        seen.add(start);
        todo.add(start);
        while (!todo.isEmpty()) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                if (n.getX() <= m.min().getX() || n.getX() >= m.max().getX() || n.getZ() <= m.min().getZ() || n.getZ() >= m.max().getZ()) continue;
                BlockPos to = null;
                if (standable(level, n)) to = n;
                else if (standable(level, n.above()) && passable(level, p.above(2))) to = n.above();
                else if (passable(level, n) && passable(level, n.above())) {
                    BlockPos q = n.below();
                    while (q.getY() > y0 && passable(level, q) && !standable(level, q)) q = q.below();
                    if (standable(level, q)) to = q;
                }
                if (to != null && seen.add(to)) todo.add(to);
            }
        }
        lastSeen = seen;
        int[][] out = new int[FisherMillGenerator.FLOORS][2];
        for (int f = 0; f < FisherMillGenerator.FLOORS; f++) {
            int y = y0 + f * FH + 1;
            for (int x = m.min().getX() + 2; x <= m.max().getX() - 2; x++)
                for (int z = m.min().getZ() + 2; z <= m.max().getZ() - 2; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!standable(level, p)) continue;
                    out[f][1]++;
                    if (seen.contains(p)) out[f][0]++;
                }
        }
        return out;
    }

    private static void hud(ClientGameTestContext ctx, boolean shown) {
        ctx.runOnClient(mc -> {
            if (mc.gui.hud.isHidden() == shown) mc.gui.hud.toggle();
        });
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static ServerLevel lvl(MinecraftServer s) {
        return s.overworld();
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        tp(ctx, server, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(15);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
