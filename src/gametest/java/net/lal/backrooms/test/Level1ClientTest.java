package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.Level1Builder;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.level1.WorkerEntity;
import net.lal.backrooms.level1.client.Level1Client;
import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Level 1: the stairwell down from Level 0 and its steel door; the garage (floors, pillars lettered by
 * floor, tubes, ducts and pipes, puddles, dead cars, stairwells, ramps, walls with doors, signs,
 * outlets and lockers); the heat, the fog and the blackouts; thirst; the outlets charging a
 * flashlight, scrap off the cars, the crowbar on a locker, puddle water and Hydrolitis; and back up.
 */
public class Level1ClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        Thirst.paused = true;
        Level1.noEvents = true;
        Level1.noWorkers = true;
        Level1.noSmilers = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            Level1Builder.legacy = true;                                                       // the old garage, as it is in worlds from before the Halls (HallsLifeClientTest has the new ground)
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p saturation 99999 5 true");

            // 1. a Level 0 section with the stairwell down, and the door at its foot
            Level0Basement.forceLevel1 = true;
            BackroomsGenerator.Layout L;
            try {
                L = server.computeOnServer(s -> BackroomsGenerator.generate(L0(s), new BlockPos(1400, 60, 1400), RandomSource.create(11), false));
            } finally {
                Level0Basement.forceLevel1 = false;
            }
            check(L.level1Door != null, "no stairwell down to Level 1 in the section");
            BlockPos door0 = L.level1Door;
            Direction out0 = server.computeOnServer(s -> L0(s).getBlockState(door0).getValue(DecorBlock.FACING));
            check(server.computeOnServer(s -> L0(s).getBlockState(door0).is(Level1Blocks.STAIR_DOOR)), "no steel door at the foot of the stairs");
            System.out.printf(Locale.ROOT, "[l1-test] Level 0 stairwell door at %s facing %s%n", door0.toShortString(), out0);
            // photos: from the top of the stairs, looking down; and the door at the foot
            BlockPos top = door0.relative(out0, 3 + Level0Basement.DEPTH).above(Level0Basement.DEPTH);
            tpLook(server, "backrooms:level0", Vec3.atBottomCenterOf(top.relative(out0, 2)), Vec3.atCenterOf(door0));
            shot(ctx, sp, "l1_level0_stairs_down");
            tpLook(server, "backrooms:level0", Vec3.atBottomCenterOf(door0.relative(out0, 3)), Vec3.atCenterOf(door0).add(0, 0.5, 0));
            shot(ctx, sp, "l1_level0_stair_door");

            // 2. through it: Level 1, by the first stairwell's door
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                L0(s).getBlockState(door0).useWithoutItem(L0(s), p, new BlockHitResult(Vec3.atCenterOf(door0), out0, door0, false));
                check(p.level().dimension() == Level1.KEY, "the door didn't go to Level 1: " + p.level().dimension());
            });
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            shot(ctx, sp, "l1_arrival");
            Level1.pauseBuilding = true;
            Level1Builder b = server.computeOnServer(s -> {
                ServerLevel L1 = L1(s);
                long t0 = System.nanoTime();
                Level1Builder t = Level1.buildAround(L1, 0, 0, 2);
                System.out.printf(Locale.ROOT, "[l1-test] built %d cells in %.1f s: %d stairwells, %d ramps, %d cars, %d walls, %d lockers, %d stair doors, "
                                + "%d puddles, %d outlets, %d signs%n", t.cellsBuilt, (System.nanoTime() - t0) / 1e9, t.stairwells, t.ramps, t.cars, t.walls, t.lockers,
                        t.stairDoors, t.puddles, t.outlets, t.signs);
                check(Level1.Data.get(L1).cellCount() >= 25, "only " + Level1.Data.get(L1).cellCount() + " cells");
                check(t.stairwells >= 25, "only " + t.stairwells + " stairwells");
                check(t.ramps >= 2, "only " + t.ramps + " ramps");
                check(t.cars >= 6, "only " + t.cars + " cars");
                check(t.lockers >= 4, "only " + t.lockers + " lockers");
                check(t.stairDoors >= 4, "only " + t.stairDoors + " stairwell doors back up");
                check(t.puddles >= 200, "only " + t.puddles + " puddle blocks");
                check(t.outlets >= 20, "only " + t.outlets + " outlets");
                check(t.signs >= 10, "only " + t.signs + " signs");
                // every floor's pillars are where they should be, and lettered ones carry their floor's letter
                for (int f = 0; f < Level1Builder.FLOORS; f++) {
                    BlockState pil = L1.getBlockState(new BlockPos(8, Level1Builder.floorY(f) + 2, 0));
                    check(pil.is(Level1Blocks.PILLAR) || pil.is(Level1Blocks.PILLAR_LETTERS.get(f)) || pil.getBlock() == Level1Blocks.WALL
                            || pil.is(Level1Blocks.WALL_CRACKED) || pil.is(Level1Blocks.WALL_CRACK2), "floor " + f + ": no pillar at 8,0 but " + pil);
                }
                // every stairwell can be walked up, floor to floor, without hitting your head
                int walked = 0;
                for (BlockPos q : t.stairwellSpots)
                    for (int f = 0; f < Level1Builder.FLOORS - 1; f++) {
                        if (!L1.isLoaded(q) || !L1.isLoaded(q.offset(7, 0, 7))) continue;      // (only what's loaded can be walked)
                        String bump = walkUp(L1, q.getX(), q.getZ(), Level1Builder.floorY(f));
                        check(bump == null, "can't walk up the stairwell at " + q.getX() + "," + q.getZ() + " from floor " + f + ": " + bump);
                        walked++;
                    }
                System.out.println("[l1-test] walked up " + walked + " flights of stairs: no bumped heads");
                // and an old world's stairwell (built before the headroom): opened up when you come by
                BlockPos q0 = t.stairwellSpots.getFirst();
                for (int x = q0.getX() + 4; x <= q0.getX() + 6; x++) L1.setBlock(new BlockPos(x, Level1Builder.floorY(0) + 5, q0.getZ() + 3), Level1Blocks.CONCRETE.defaultBlockState(), 3);
                check(walkUp(L1, q0.getX(), q0.getZ(), Level1Builder.floorY(0)) != null, "the old stairwell didn't bump your head");
                check(t.headroom(Level1Builder.cellOf(q0.getX() + 3), Level1Builder.cellOf(q0.getZ() + 3)), "couldn't open the old stairwell's headroom");
                check(walkUp(L1, q0.getX(), q0.getZ(), Level1Builder.floorY(0)) == null, "the old stairwell still bumps your head");
                return t;
            });
            check(server.computeOnServer(s -> player(s).getY()) >= Level1Builder.floorY(0), "arrived below the bottom floor");

            // 3. photos round the garage
            BlockPos sw = server.computeOnServer(s -> b.stairwellSpots.getFirst());
            int y0 = Level1Builder.floorY(1);
            view(ctx, sp, server, new Vec3(-20.5, y0, 9.5), new Vec3(30, y0 + 1.5, 11), "l1_aisle");
            view(ctx, sp, server, new Vec3(-40.5, y0, 3.5), new Vec3(10, y0 + 2, 25), "l1_bays");
            view(ctx, sp, server, new Vec3(4.5, y0 + 1, 7.5), new Vec3(8.5, y0 + 2.5, 1.0), "l1_pillar_letter");
            for (int f = 0; f < Level1Builder.FLOORS; f += 3)
                view(ctx, sp, server, new Vec3(-12.5, Level1Builder.floorY(f), 30.5), new Vec3(20, Level1Builder.floorY(f) + 1.5, -10), "l1_floor_" + "ABCD".charAt(f));
            for (int k = 0; k < Math.min(3, b.carSpots.size()); k++) {
                BlockPos c = b.carSpots.get(k);
                BlockState st = server.computeOnServer(s -> L1(s).getBlockState(c));
                Direction f = st.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
                Vec3 eye = Vec3.atBottomCenterOf(c.relative(f.getOpposite(), 9).relative(f.getClockWise(), 3));
                view(ctx, sp, server, eye, Vec3.atCenterOf(c.relative(f.getOpposite(), 2)), "l1_car_" + k);
            }
            BlockPos swd = sw;
            view(ctx, sp, server, new Vec3(swd.getX() + 2.5, Level1Builder.floorY(1), swd.getZ() - 5.5),
                    new Vec3(swd.getX() + 3.5, Level1Builder.floorY(1) + 1.5, swd.getZ() + 3), "l1_stairwell");
            view(ctx, sp, server, new Vec3(swd.getX() + 2.0, Level1Builder.floorY(1) + 3, swd.getZ() + 5.3),
                    new Vec3(swd.getX() + 5.5, Level1Builder.floorY(1) + 5, swd.getZ() - 1), "l1_stairwell_inside");
            if (!b.rampSpots.isEmpty()) {
                BlockPos r = b.rampSpots.getFirst();
                view(ctx, sp, server, new Vec3(r.getX() - 0.5, r.getY(), r.getZ() + 2), new Vec3(r.getX() + 12, r.getY() + 4.5, r.getZ() + 2), "l1_ramp");
            }
            if (!b.stairDoorSpots.isEmpty()) {
                BlockPos d = b.stairDoorSpots.get(1 % b.stairDoorSpots.size());
                view(ctx, sp, server, new Vec3(d.getX() + 0.5, d.getY(), d.getZ() + 5.5), Vec3.atCenterOf(d).add(0, 0.5, 0), "l1_stair_door");
            }
            BlockPos locker = b.lockerSpots.getFirst();
            Direction lf = server.computeOnServer(s -> L1(s).getBlockState(locker).getValue(DecorBlock.FACING));
            view(ctx, sp, server, Vec3.atBottomCenterOf(locker.relative(lf, 3)), Vec3.atCenterOf(locker).add(0, 0.4, 0), "l1_locker");
            BlockPos outlet = b.outletSpots.getFirst();
            Direction of = server.computeOnServer(s -> L1(s).getBlockState(outlet).getValue(DecorBlock.FACING));
            view(ctx, sp, server, Vec3.atBottomCenterOf(outlet.relative(of, 2)), Vec3.atCenterOf(outlet), "l1_outlet");
            BlockPos puddle = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(-40, y0, -40, 40, y0, 40))
                    if (L1(s).getBlockState(q).is(Level1Blocks.PUDDLE) && L1(s).getBlockState(q.east()).is(Level1Blocks.PUDDLE)
                            && L1(s).getBlockState(q.south()).is(Level1Blocks.PUDDLE)) return q.immutable();
                return null;
            });
            check(puddle != null, "no puddles on floor B");
            view(ctx, sp, server, Vec3.atBottomCenterOf(puddle).add(-4, 0, -4), Vec3.atBottomCenterOf(puddle), "l1_puddles");
            // a walk down the aisle, for a GIF
            for (int i = 0; i < 24; i++)
                view(ctx, sp, server, new Vec3(-40.5 + i * 1.5, y0, 10.5), new Vec3(0 + i * 1.5 + 20, y0 + 1.6, 10.5), String.format(Locale.ROOT, "l1_walk_%02d", i));

            // 3b. the Gild Sector: a warehouse region, with partition rooms, panel lights, and crates
            int[] gc = server.computeOnServer(s -> {
                Level1Builder bb = Level1.builder(L1(s));
                int[] best = null;
                for (int r = 1; r < 12 && best == null; r++)
                    for (int i = -r; i <= r && best == null; i++)
                        for (int j = -r; j <= r && best == null; j++)
                            if (bb.gild(i * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)
                                    && bb.gild((i - 1) * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)
                                    && bb.gild((i + 1) * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)) best = new int[]{i, j};
                return best;
            });
            check(gc != null, "no Gild Sector anywhere near");
            int gx = gc[0] * Level1Builder.CELL + 24, gz = gc[1] * Level1Builder.CELL + 24;
            Level1Builder g = server.computeOnServer(s -> {
                Level1Builder t = Level1.buildAround(L1(s), gx, gz, 1);
                System.out.printf(Locale.ROOT, "[l1-test] Gild Sector at %d %d: %d gild cells, %d rooms, %d crates, %d panel lights%n", gx, gz, t.gildCells, t.rooms, t.crates, t.panels);
                check(t.gildCells >= 3, "only " + t.gildCells + " Gild cells");
                check(t.rooms >= 6, "only " + t.rooms + " partition rooms");
                check(t.crates >= 60, "only " + t.crates + " crates");
                check(t.panels >= 300, "only " + t.panels + " panel lights");
                return t;
            });
            int gy = Level1Builder.floorY(1);
            view(ctx, sp, server, new Vec3(gx - 20.5, gy, gz + 6.5), new Vec3(gx + 20, gy + 1.5, gz + 2), "l1_gild");
            view(ctx, sp, server, new Vec3(gx + 0.5, gy, gz - 15.5), new Vec3(gx, gy + 1.5, gz + 20), "l1_gild_2");
            BlockPos room = server.computeOnServer(s -> {
                for (BlockPos q : g.roomSpots) if (q.getY() == gy && L1(s).getBlockState(q.offset(1, 0, 0)).getBlock() != net.minecraft.world.level.block.Blocks.AIR) return q;
                return g.roomSpots.getFirst();
            });
            view(ctx, sp, server, new Vec3(room.getX() - 4.5, room.getY(), room.getZ() - 6.5), Vec3.atCenterOf(room.offset(4, 1, 3)), "l1_gild_room");
            BlockPos crate = server.computeOnServer(s -> {
                for (BlockPos q : g.crateSpots)
                    if (q.getY() == Level1Builder.floorY(1) && L1(s).getBlockState(q.above()).getBlock() instanceof Level1Blocks.Crate) return q;
                return g.crateSpots.getFirst();
            });
            view(ctx, sp, server, new Vec3(crate.getX() + 0.5, crate.getY(), crate.getZ() - 4.5), Vec3.atCenterOf(crate).add(0, 0.5, 0), "l1_gild_crates");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                int got = 0;
                for (int k = 0; k < Math.min(8, g.crateSpots.size()); k++) {
                    BlockPos q = g.crateSpots.get(k);
                    BlockState cs = L1(s).getBlockState(q);
                    if (!(cs.getBlock() instanceof Level1Blocks.Crate)) continue;
                    cs.useWithoutItem(L1(s), p, new BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false));
                    check(L1(s).getBlockState(q).getValue(Level1Blocks.Crate.OPENED), "the crate didn't open");
                    got++;
                }
                int food = p.getInventory().countItem(SanityItems.CRACKERS) + p.getInventory().countItem(SanityItems.ALMOND_WATER)
                        + p.getInventory().countItem(Items.GLASS_BOTTLE) + p.getInventory().countItem(net.lal.backrooms.fisher_mill.FisherMillItems.OLD_BREAD)
                        + p.getInventory().countItem(net.lal.backrooms.fisher_mill.FisherMillItems.CANNED_PEACHES);
                System.out.printf(Locale.ROOT, "[l1-test] opened %d crates: %d food and bottles%n", got, food);
                check(got >= 4 && food >= got, "crates gave only " + food + " things from " + got);
                p.getInventory().clearContent();
            });
            view(ctx, sp, server, new Vec3(crate.getX() + 0.5, crate.getY() + 1, crate.getZ() - 3.5), Vec3.atCenterOf(crate).add(0, 0.5, 0), "l1_gild_crates_opened");
            view(ctx, sp, server, new Vec3(gx - 20.5, gy, gz + 6.5), new Vec3(gx + 20, gy + 1.5, gz + 2), "l1_gild_before_blackout");
            server.runOnServer(s -> Level1.startBlackout(L1(s), 200));
            ctx.waitTicks(10);
            view(ctx, sp, server, new Vec3(gx - 20.5, gy, gz + 6.5), new Vec3(gx + 20, gy + 1.5, gz + 2), "l1_gild_blackout");
            int gl = server.computeOnServer(s -> {
                int n = 0;
                for (BlockPos q : BlockPos.betweenClosed(gx - 20, gy + 4, gz - 20, gx + 20, gy + 4, gz + 20))
                    if (L1(s).getBlockState(q).is(Level1Blocks.PANEL_LIGHT) && L1(s).getBlockState(q).getValue(Level1Blocks.Tube.LIT)) n++;
                return n;
            });
            check(gl == 0, gl + " panel lights still on in a blackout");
            server.runOnServer(s -> Level1.endBlackout(L1(s)));

            // 3c. the Gothic Sector: round columns flaring into arches
            int[] tc = server.computeOnServer(s -> {
                Level1Builder bb = Level1.builder(L1(s));
                for (int r = 1; r < 14; r++)
                    for (int i = -r; i <= r; i++)
                        for (int j = -r; j <= r; j++)
                            if (bb.gothic(i * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)
                                    && bb.gothic((i - 1) * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)
                                    && bb.gothic((i + 1) * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)) return new int[]{i, j};
                return null;
            });
            check(tc != null, "no Gothic Sector anywhere near");
            int tx = tc[0] * Level1Builder.CELL + 24, tz = tc[1] * Level1Builder.CELL + 24;
            server.runOnServer(s -> {
                Level1Builder t = Level1.buildAround(L1(s), tx, tz, 1);
                System.out.printf(Locale.ROOT, "[l1-test] Gothic Sector at %d %d: %d gothic cells, %d round columns, %d arches%n", tx, tz, t.gothicCells, t.gothicColumns, t.arches);
                check(t.gothicCells >= 3, "only " + t.gothicCells + " Gothic cells");
                check(t.gothicColumns >= 300, "only " + t.gothicColumns + " round columns");
                check(t.arches >= 600, "only " + t.arches + " arches");
                BlockPos col = new BlockPos(Math.floorDiv(tx, 8) * 8, Level1Builder.floorY(1) + 2, Math.floorDiv(tz, 8) * 8);
                BlockState cs = L1(s).getBlockState(col);
                check(cs.is(Level1Blocks.GOTHIC_COLUMN) || L1(s).getBlockState(col.below(2)).isAir() == false, "no column at " + col.toShortString() + ": " + cs);
            });
            int ty = Level1Builder.floorY(2);
            int cx8 = Math.floorDiv(tx, 8) * 8, cz8 = Math.floorDiv(tz, 8) * 8;
            view(ctx, sp, server, new Vec3(cx8 + 4.5, ty, cz8 - 12 + 0.5), new Vec3(cx8 + 4.5, ty + 2.6, cz8 + 30), "l1_gothic");
            view(ctx, sp, server, new Vec3(cx8 + 1.5, ty, cz8 + 1.6), new Vec3(cx8 + 26, ty + 2.4, cz8 + 20), "l1_gothic_2");
            view(ctx, sp, server, new Vec3(cx8 + 3.5, ty, cz8 + 3.5), new Vec3(cx8 + 0.5, ty + 3.2, cz8 + 0.5), "l1_gothic_column");

            // 3d. the Ouroboros Sector: one cell, forever under construction, and its workers
            int[] oc = server.computeOnServer(s -> {
                Level1Builder bb = Level1.builder(L1(s));
                for (int r = 1; r < 30; r++)
                    for (int i = -r; i <= r; i++)
                        for (int j = -r; j <= r; j++)
                            if ((Math.abs(i) == r || Math.abs(j) == r) && bb.ouroboros(i * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)) return new int[]{i, j};
                return null;
            });
            check(oc != null, "no Ouroboros Sector anywhere near");
            int ox = oc[0] * Level1Builder.CELL, oz = oc[1] * Level1Builder.CELL, oy = Level1Builder.floorY(1);
            Level1Builder ob = server.computeOnServer(s -> {
                Level1Builder t = Level1.buildAround(L1(s), ox + 24, oz + 24, 0);
                System.out.printf(Locale.ROOT, "[l1-test] Ouroboros Sector at %d %d: %d cells, %d scaffolds, %d machines, %d unfinished walls%n", ox, oz, t.ouroCells, t.scaffolds,
                        t.contraptions, t.cinderWalls);
                check(t.ouroCells >= 1, "no Ouroboros cell built");
                check(t.scaffolds >= 4, "only " + t.scaffolds + " scaffolds");
                check(t.contraptions >= 4, "only " + t.contraptions + " machines");
                check(t.cinderWalls >= 8, "only " + t.cinderWalls + " unfinished walls");
                return t;
            });
            server.runCommand("gamemode survival @a");
            Level1.noWorkers = false;
            Level1.noSmilers = false;
            BlockPos firstScaf = ob.scaffoldSpots.stream().filter(q -> q.getY() == oy + 3).findFirst().orElse(ob.scaffoldSpots.getFirst());
            Vec3 oEye = Vec3.atBottomCenterOf(firstScaf.below(3)).add(-9, 0, -7), oAt = Vec3.atCenterOf(firstScaf).add(4, -1, 4);
            tpLook(server, "backrooms:level1", oEye, oAt);
            ctx.waitTicks(400);
            int nWorkers = server.computeOnServer(s -> WorkerEntity.near(L1(s), player(s), 48).size());
            System.out.println("[l1-test] workers about: " + nWorkers);
            check(nWorkers >= 3, "only " + nWorkers + " workers about");
            view(ctx, sp, server, oEye, oAt, "l1_ouroboros");
            view(ctx, sp, server, new Vec3(ox + 40.5, oy, oz + 3.5), new Vec3(ox + 10, oy + 2, oz + 30), "l1_ouroboros_2");
            Level1.noWorkers = true;
            server.runOnServer(s -> { for (WorkerEntity w : WorkerEntity.near(L1(s), player(s), 200)) w.discard(); });
            // a worker takes a pillar's block out, hammers at it, and puts it back exactly as it was; and its swing catches you
            BlockPos pil = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(ox, oy + 1, oz, ox + 47, oy + 1, oz + 47))
                    if (L1(s).getBlockState(q).is(Level1Blocks.PATCHED_WALL) || L1(s).getBlockState(q).is(Level1Blocks.PATCHED_WALL_2))
                        if (Level1Builder.isPillar(q.getX(), q.getZ()) && L1(s).getBlockState(q.south()).isAir() && L1(s).getBlockState(q.south(2)).isAir()) return q.immutable();
                return null;
            });
            check(pil != null, "no patched pillar to work on");
            BlockState pilState = server.computeOnServer(s -> L1(s).getBlockState(pil));
            WorkerEntity.swingsLanded = WorkerEntity.repairsDone = WorkerEntity.machineHurts = WorkerEntity.shoves = WorkerEntity.drops = 0;
            server.runOnServer(s -> {
                WorkerEntity w = net.lal.backrooms.level1.Level1Entities.WORKER.create(L1(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                w.snapTo(pil.getX() + 0.5, oy, pil.getZ() + 1.5, 0, 0);
                L1(s).addFreshEntity(w);
                w.forceWork(L1(s), pil, false);
                check(L1(s).getBlockState(pil).isAir(), "the worker didn't take the block out");
                check(w.working(), "the worker isn't working: " + w.describe());
            });
            BlockPos workerAt = server.computeOnServer(s -> WorkerEntity.near(L1(s), player(s), 300).getFirst().blockPosition());
            tpLook(server, "backrooms:level1", Vec3.atBottomCenterOf(workerAt.relative(Direction.SOUTH, 1)).add(0.3, 0, 0), Vec3.atCenterOf(pil));
            ctx.waitTicks(30);
            shot(ctx, sp, "l1_ouroboros_worker");
            ctx.waitTicks(260);
            check(WorkerEntity.swingsLanded > 0, "never caught by a swing, standing right in front of it");
            check(server.computeOnServer(s -> L1(s).getBlockState(pil)).equals(pilState), "the block wasn't put back as it was: " + server.computeOnServer(s -> L1(s).getBlockState(pil)));
            check(WorkerEntity.repairsDone >= 1, "no repair finished");
            // a machine, running, hurts whoever's close
            BlockPos mach = ob.contraptionSpots.stream().filter(q -> q.getY() == oy).findFirst().orElse(ob.contraptionSpots.getFirst());
            server.runOnServer(s -> {
                for (WorkerEntity w : WorkerEntity.near(L1(s), player(s), 300)) w.discard();
                WorkerEntity w = net.lal.backrooms.level1.Level1Entities.WORKER.create(L1(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                w.snapTo(mach.getX() + 0.5, mach.getY(), mach.getZ() + 1.5, 0, 0);
                L1(s).addFreshEntity(w);
                w.forceWork(L1(s), mach, true);
                check(L1(s).getBlockState(mach).getValue(Level1Blocks.Contraption.ON), "the machine didn't start");
            });
            tpLook(server, "backrooms:level1", Vec3.atBottomCenterOf(mach).add(1.3, 0, -1.2), Vec3.atCenterOf(mach));
            ctx.waitTicks(40);
            shot(ctx, sp, "l1_ouroboros_machine");
            check(WorkerEntity.machineHurts > 0, "the running machine never hurt anyone beside it");
            // walking to its next job, it shoves straight through you
            server.runOnServer(s -> {
                for (WorkerEntity w : WorkerEntity.near(L1(s), player(s), 300)) w.discard();
                ServerPlayer p = player(s);
                BlockPos from = null, to = null;
                for (int dz = -6; dz <= 6 && to == null; dz++)
                    for (int dx = -6; dx <= 6 && to == null; dx++) {
                        BlockPos a = new BlockPos(ox + 20 + dx, oy, oz + 20 + dz), c = a.east(8);
                        boolean clear = true;
                        for (int k = 0; k <= 8 && clear; k++) clear = L1(s).getBlockState(a.east(k)).isAir() && L1(s).getBlockState(a.east(k).above()).isAir();
                        if (clear) { from = a; to = c; }
                    }
                check(to != null, "nowhere to walk");
                p.teleportTo(L1(s), from.getX() + 4.5, oy, from.getZ() + 0.5, java.util.Set.of(), 90, 0, false);
                WorkerEntity w = net.lal.backrooms.level1.Level1Entities.WORKER.create(L1(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                w.snapTo(from.getX() + 0.5, oy, from.getZ() + 0.5, -90, 0);
                L1(s).addFreshEntity(w);
                w.walkTo(to);
            });
            for (int k = 0; k < 20 && WorkerEntity.shoves == 0; k++) {               // keep stepping into its way
                server.runOnServer(s -> {
                    var ws = WorkerEntity.near(L1(s), player(s), 40);
                    if (ws.isEmpty()) return;
                    WorkerEntity w = ws.getFirst();
                    Vec3 ahead = w.position().add(w.getDeltaMovement().multiply(1, 0, 1).normalize().scale(0.7));
                    player(s).teleportTo(L1(s), ahead.x, w.getY(), ahead.z, java.util.Set.of(), player(s).getYRot(), 0, false);
                });
                ctx.waitTicks(10);
            }
            check(WorkerEntity.shoves > 0, "the walking worker never shoved through");
            // up on the scaffolding, something comes down on whoever's under it
            BlockPos scaf = ob.scaffoldSpots.stream().filter(q -> q.getY() == oy + 3).findFirst().orElse(ob.scaffoldSpots.getFirst());
            server.runOnServer(s -> {
                for (WorkerEntity w : WorkerEntity.near(L1(s), player(s), 300)) w.discard();
                WorkerEntity w = net.lal.backrooms.level1.Level1Entities.WORKER.create(L1(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                w.snapTo(scaf.getX() + 0.5, scaf.getY(), scaf.getZ() + 0.5, 0, 0);
                w.putOnScaffold();
                L1(s).addFreshEntity(w);
            });
            view(ctx, sp, server, Vec3.atBottomCenterOf(scaf.below(3)).add(-5, 0, -5), Vec3.atCenterOf(scaf).add(0, 0.6, 0), "l1_ouroboros_scaffold");
            tpLook(server, "backrooms:level1", Vec3.atBottomCenterOf(scaf.below(3)).add(-1.2, 0, -1.2), Vec3.atCenterOf(scaf).add(0, 1, 0));
            server.runOnServer(s -> { for (WorkerEntity w : WorkerEntity.near(L1(s), player(s), 300)) w.dropSoon(); });
            ctx.waitTicks(40);
            check(WorkerEntity.drops > 0, "nothing came down off the scaffolding");
            System.out.printf(Locale.ROOT, "[l1-test] accidents: %d swings, %d machine, %d shoves, %d drops; %d repairs%n", WorkerEntity.swingsLanded, WorkerEntity.machineHurts,
                    WorkerEntity.shoves, WorkerEntity.drops, WorkerEntity.repairsDone);
            server.runOnServer(s -> { for (WorkerEntity w : WorkerEntity.near(L1(s), player(s), 300)) w.discard(); });
            server.runCommand("effect give @p instant_health 1 5 true");
            server.runOnServer(s -> player(s).clearFire());

            // 3e. the Fabled Sector, the rarest: old wood and vermilion, overrun by neon and cables
            int[] fc = server.computeOnServer(s -> {
                Level1Builder bb = Level1.builder(L1(s));
                for (int r = 1; r < 60; r++)
                    for (int i = -r; i <= r; i++)
                        for (int j = -r; j <= r; j++)
                            if ((Math.abs(i) == r || Math.abs(j) == r) && bb.fabled(i * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)) return new int[]{i, j};
                return null;
            });
            check(fc != null, "no Fabled Sector anywhere near");
            int fx = fc[0] * Level1Builder.CELL, fz = fc[1] * Level1Builder.CELL, fy = Level1Builder.floorY(1);
            Level1Builder fb = server.computeOnServer(s -> {
                // the rarest: fewer cells than the Ouroboros Sector's, over a wide area
                Level1Builder bb = Level1.builder(L1(s));
                int fab = 0, our = 0;
                for (int i = -40; i < 40; i++)
                    for (int j = -40; j < 40; j++) {
                        if (bb.fabled(i * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)) fab++;
                        if (bb.ouroboros(i * Level1Builder.CELL + 24, j * Level1Builder.CELL + 24)) our++;
                    }
                System.out.printf(Locale.ROOT, "[l1-test] in 6400 cells: %d Fabled, %d Ouroboros%n", fab, our);
                check(fab > 0 && fab < our, "the Fabled Sector isn't the rarest: " + fab + " vs " + our);
                Level1Builder t = Level1.buildAround(L1(s), fx + 24, fz + 24, 0);
                System.out.printf(Locale.ROOT, "[l1-test] Fabled Sector at %d %d: %d cells, %d rooms, %d neon tubes, %d glazed doors%n", fx, fz, t.fabledCells, t.fabledRooms,
                        t.neons, t.fabledDoorSpots.size());
                check(t.fabledCells >= 1, "no Fabled cell built");
                check(t.fabledRooms >= 6, "only " + t.fabledRooms + " rooms");
                check(t.neons >= 20, "only " + t.neons + " neon tubes");
                check(L1(s).getBlockState(new BlockPos(fx + 20, fy - 1, fz + 20)).is(Level1Blocks.FABLED_FLOOR), "no plank floor");
                return t;
            });
            view(ctx, sp, server, new Vec3(fx + 3.5, fy, fz + 3.5), new Vec3(fx + 30, fy + 1.8, fz + 28), "l1_fabled");
            view(ctx, sp, server, new Vec3(fx + 44.5, fy, fz + 44.5), new Vec3(fx + 18, fy + 1.8, fz + 20), "l1_fabled_2");
            BlockPos fdoor = fb.fabledDoorSpots.stream().filter(q -> q.getY() == fy).findFirst().orElse(fb.fabledDoorSpots.getFirst());
            Direction fdf = server.computeOnServer(s -> L1(s).getBlockState(fdoor).getValue(DecorBlock.FACING));
            view(ctx, sp, server, Vec3.atBottomCenterOf(fdoor.relative(fdf, 5).relative(fdf.getClockWise(), 2)), Vec3.atCenterOf(fdoor).add(0, 1, 0), "l1_fabled_door");
            BlockPos fneon = fb.neonSpots.stream().filter(q -> q.getY() == fy + 3).findFirst().orElse(fb.neonSpots.getFirst());
            Direction fnf = server.computeOnServer(s -> L1(s).getBlockState(fneon).getValue(DecorBlock.FACING));
            view(ctx, sp, server, Vec3.atBottomCenterOf(fneon.below(3).relative(fnf, 5)), Vec3.atCenterOf(fneon).add(0, -1, 0), "l1_fabled_neon");

            // 3f. the wall fittings: thermostats (Celsius and Fahrenheit, the only way to read the temperature), switches, alarms, the rest
            server.runOnServer(s -> {
                System.out.printf(Locale.ROOT, "[l1-test] fittings: %d thermostats, %d others%n", b.thermostats, b.fittings);
                check(b.thermostats >= 20, "only " + b.thermostats + " thermostats");
                check(b.fittings >= 50, "only " + b.fittings + " other fittings");
                long f = b.thermostatSpots.stream().filter(q -> L1(s).getBlockState(q).is(net.lal.backrooms.level1.Level1Decor.THERMOSTAT)
                        && L1(s).getBlockState(q).getValue(net.lal.backrooms.level1.Level1Decor.Thermostat.FAHRENHEIT)).count();
                check(f > 0 && f < b.thermostatSpots.size(), f + " of " + b.thermostatSpots.size() + " thermostats in Fahrenheit");
            });
            ctx.waitTicks(80);
            BlockPos[] thermo = new BlockPos[2];
            server.runOnServer(s -> {
                for (BlockPos q : b.thermostatSpots) {
                    BlockState st = L1(s).getBlockState(q);
                    if (!st.is(net.lal.backrooms.level1.Level1Decor.THERMOSTAT) || q.getY() != Level1Builder.floorY(1) + 1) continue;
                    boolean fh = st.getValue(net.lal.backrooms.level1.Level1Decor.Thermostat.FAHRENHEIT);
                    int want = net.lal.backrooms.level1.Level1Decor.Thermostat.reading(Level1.temperatureAt(L1(s), q), fh);
                    int shown = net.lal.backrooms.level1.Level1Decor.Thermostat.shown(st);
                    if (Math.abs(want - shown) > 1 && L1(s).isLoaded(q)) System.out.println("[l1-test] thermostat at " + q.toShortString() + " shows " + shown + " wants " + want);
                    if (thermo[fh ? 1 : 0] == null && Math.abs(want - shown) <= 1) thermo[fh ? 1 : 0] = q;
                }
                check(thermo[0] != null && thermo[1] != null, "no live thermostats in both scales on floor B");
            });
            for (int k = 0; k < 2; k++) {
                BlockPos q = thermo[k];
                Direction tf = server.computeOnServer(s -> L1(s).getBlockState(q).getValue(DecorBlock.FACING));
                view(ctx, sp, server, Vec3.atBottomCenterOf(q.relative(tf, 2)).add(0, -1, 0), Vec3.atCenterOf(q), k == 0 ? "l1_thermostat_c" : "l1_thermostat_f");
            }
            BlockPos sw0 = b.switchSpots.stream().filter(q -> q.getY() == Level1Builder.floorY(1) + 1).findFirst().orElse(b.switchSpots.getFirst());
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                BlockState st = L1(s).getBlockState(sw0);
                st.useWithoutItem(L1(s), p, new BlockHitResult(Vec3.atCenterOf(sw0), Direction.UP, sw0, false));
                check(!L1(s).getBlockState(sw0).getValue(net.lal.backrooms.level1.Level1Decor.LightSwitch.ON), "the switch didn't flip");
                L1(s).getBlockState(sw0).useWithoutItem(L1(s), p, new BlockHitResult(Vec3.atCenterOf(sw0), Direction.UP, sw0, false));
                check(L1(s).getBlockState(sw0).getValue(net.lal.backrooms.level1.Level1Decor.LightSwitch.ON), "the switch didn't flip back");
                if (!b.alarmSpots.isEmpty()) {
                    BlockPos al = b.alarmSpots.getFirst();
                    L1(s).getBlockState(al).useWithoutItem(L1(s), p, new BlockHitResult(Vec3.atCenterOf(al), Direction.UP, al, false));
                    check(L1(s).getBlockState(al).getValue(net.lal.backrooms.level1.Level1Decor.FireAlarm.PULLED), "the alarm didn't pull");
                }
            });
            Direction swf = server.computeOnServer(s -> L1(s).getBlockState(sw0).getValue(DecorBlock.FACING));
            view(ctx, sp, server, Vec3.atBottomCenterOf(sw0.relative(swf, 4).relative(swf.getClockWise(), 1)).add(0, -1, 0), Vec3.atCenterOf(sw0), "l1_fittings");

            // 3g. the items: a thermometer, a key fob, a glow stick, a pocket fan
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.THERMOMETER));
                p.getMainHandItem().use(L1(s), p, InteractionHand.MAIN_HAND);
                BlockPos car = b.carSpots.getFirst();
                p.teleportTo(L1(s), car.getX() + 0.5, car.getY(), car.getZ() + 6.5, java.util.Set.of(), 180, 0, false);
                check(Level1.nearestCar(L1(s), p.blockPosition(), 24) != null, "the key fob finds no car");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.KEY_FOB));
                p.getMainHandItem().use(L1(s), p, InteractionHand.MAIN_HAND);
                check(p.getMainHandItem().getDamageValue() == 1, "the key fob's battery didn't go down");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.GLOW_STICK));
                p.getMainHandItem().use(L1(s), p, InteractionHand.MAIN_HAND);
                check(p.getMainHandItem().is(Level1Items.GLOW_STICK_LIT), "the glow stick didn't light: " + p.getMainHandItem());
                ItemStack fan = new ItemStack(Level1Items.POCKET_FAN);
                net.lal.backrooms.lights.Lights.setOn(fan, true);
                p.setItemInHand(InteractionHand.OFF_HAND, fan);
                check(Level1Items.fanning(p), "the fan isn't running");
            });
            ctx.waitTicks(60);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(p.getMainHandItem().getDamageValue() >= 2, "the glow stick isn't burning down");
                check(p.getOffhandItem().getDamageValue() >= 2, "the fan's battery isn't running down");
            });
            shot(ctx, sp, "l1_items_held");
            server.runOnServer(s -> {
                player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.THERMOMETER));
                player(s).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Level1Items.KEY_FOB));
            });
            shot(ctx, sp, "l1_items_held_2");
            server.runOnServer(s -> { player(s).getInventory().clearContent(); player(s).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY); });

            // 3h. Smilers: in the dark (a blackout), they come; a flashlight's beam, and they're gone
            server.runOnServer(s -> Level1.startBlackout(L1(s), 2400));
            tpLook(server, "backrooms:level1", new Vec3(-20.5, Level1Builder.floorY(1), 9.5), new Vec3(30, Level1Builder.floorY(1) + 1.5, 11));
            ctx.waitTicks(20);
            Level1.noSmilers = false;
            int before0 = Level1.smilersSpawned;
            ctx.waitTicks(600);
            Level1.noSmilers = true;
            System.out.println("[l1-test] Smilers come in a blackout: " + (Level1.smilersSpawned - before0));
            check(Level1.smilersSpawned > before0, "no Smiler came in half a minute of blackout");
            server.runOnServer(s -> { for (var e : L1(s).getEntitiesOfClass(net.lal.backrooms.level1.SmilerEntity.class, player(s).getBoundingBox().inflate(200))) e.discard(); });
            Vec3 sEye = new Vec3(-20.5, Level1Builder.floorY(1), 10.5), sAt = new Vec3(-15.5, Level1Builder.floorY(1), 10.5);
            server.runOnServer(s -> {
                var sm = net.lal.backrooms.level1.Level1Entities.SMILER.create(L1(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                sm.snapTo(sAt.x, sAt.y, sAt.z, 90, 0);
                sm.setYBodyRot(90);
                sm.setYHeadRot(90);
                sm.setNoAi(true);
                L1(s).addFreshEntity(sm);
            });
            tpLook(server, "backrooms:level1", sEye, sAt.add(0, 1.7, 0));
            ctx.waitTicks(20);
            shot(ctx, sp, "l1_smiler");
            server.runOnServer(s -> {
                ItemStack fl = new ItemStack(net.lal.backrooms.lights.Lights.FLASHLIGHT);
                net.lal.backrooms.lights.Lights.setOn(fl, true);
                player(s).setItemInHand(InteractionHand.MAIN_HAND, fl);
            });
            int vanished0 = net.lal.backrooms.level1.SmilerEntity.vanishedInBeam;
            ctx.waitTicks(40);
            check(net.lal.backrooms.level1.SmilerEntity.vanishedInBeam > vanished0, "the Smiler stood in the flashlight's beam");
            server.runOnServer(s -> {
                player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                Level1.endBlackout(L1(s));
            });
            // and under the lights, one fades away
            int faded0 = net.lal.backrooms.level1.SmilerEntity.fadedInLight;
            server.runOnServer(s -> {
                var sm = net.lal.backrooms.level1.Level1Entities.SMILER.create(L1(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                sm.snapTo(4.5, Level1Builder.floorY(1), 10.5, 0, 0);
                sm.setNoAi(true);
                L1(s).addFreshEntity(sm);
            });
            ctx.waitTicks(120);
            check(net.lal.backrooms.level1.SmilerEntity.fadedInLight > faded0, "the Smiler lasted under the lights");

            // 4. the blackout
            Vec3 bv = new Vec3(-20.5, y0, 9.5), bl = new Vec3(30, y0 + 1.5, 11);
            server.runOnServer(s -> Level1.startBlackout(L1(s), 400));
            ctx.waitTicks(10);
            String dbg = server.computeOnServer(s -> Level1.debug(L1(s)));
            System.out.println("[l1-test] blackout: " + dbg);
            check(server.computeOnServer(s -> Level1.blackout()), "no blackout");
            int lit = server.computeOnServer(s -> litTubes(L1(s), player(s).blockPosition(), 24));
            check(lit == 0, lit + " tubes still lit in the blackout");
            view(ctx, sp, server, bv, bl, "l1_blackout");
            check(ctx.computeOnClient(c -> Level1Client.blackout()), "the client didn't hear about the blackout");
            server.runOnServer(s -> Level1.endBlackout(L1(s)));
            ctx.waitTicks(10);
            int relit = server.computeOnServer(s -> litTubes(L1(s), player(s).blockPosition(), 24));
            check(relit > 10, "only " + relit + " tubes back on after the blackout");
            view(ctx, sp, server, bv, bl, "l1_after_blackout");

            // 5. thirst, the heat and the fog
            server.runCommand("gamemode survival @a");
            server.runOnServer(s -> Thirst.set(player(s), 70));
            server.runOnServer(s -> Level1.startHeat(L1(s), 1200));
            ctx.waitTicks(330);
            float temp = server.computeOnServer(s -> Level1.temperature(L1(s).getGameTime()));
            check(temp > 48, "the heat spike only got to " + temp);
            check(ctx.computeOnClient(c -> Level1Client.last()).temperature() > 46, "the client thinks it's " + ctx.computeOnClient(c -> Level1Client.last()).temperature());
            float hot = Thirst.rate(temp, 0), cool = Thirst.rate(Level1.COOL, 0), foggy = Thirst.rate(Level1.COOL, 1);
            check(hot > cool * 2.5f && foggy > cool * 1.9f, "thirst rates: cool " + cool + " hot " + hot + " fog " + foggy);
            Thirst.paused = false;
            float t0 = server.computeOnServer(s -> Thirst.get(player(s)));
            ctx.waitTicks(200);
            float t1 = server.computeOnServer(s -> Thirst.get(player(s)));
            System.out.printf(Locale.ROOT, "[l1-test] heat %.1f: thirst %.2f -> %.2f in 10 s%n", temp, t0, t1);
            check(t1 < t0 - 1.5f, "thirst barely dropped in the heat: " + t0 + " -> " + t1);
            view(ctx, sp, server, bv, bl, "l1_heat");
            server.runOnServer(s -> Level1.startFog(L1(s), 1200));
            ctx.waitTicks(220);
            view(ctx, sp, server, bv, bl, "l1_fog");
            check(ctx.computeOnClient(c -> Level1Client.last()).fog() > 0.9f, "the client's fog is " + ctx.computeOnClient(c -> Level1Client.last()).fog());
            server.runOnServer(s -> Level1.clear());
            Thirst.paused = true;
            // drinking
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                Thirst.set(p, 30);
                new ItemStack(SanityItems.ALMOND_WATER).finishUsingItem(L1(s), p);
                check(Math.abs(Thirst.get(p) - 70) < 0.5f, "Almond Water left thirst at " + Thirst.get(p));
            });
            // empty: slow, and then it hurts
            Thirst.paused = false;
            server.runOnServer(s -> Thirst.set(player(s), 0));
            server.runCommand("effect clear @p");
            server.runOnServer(s -> { player(s).getFoodData().setFoodLevel(10); player(s).getFoodData().setSaturation(0); });
            float hp0 = server.computeOnServer(s -> player(s).getHealth());
            ctx.waitTicks(220);
            boolean slow = server.computeOnServer(s -> player(s).hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS));
            float hp1 = server.computeOnServer(s -> player(s).getHealth());
            check(slow, "not slowed with no thirst left");
            check(hp1 < hp0, "no damage with no thirst left: " + hp0 + " -> " + hp1);
            Thirst.paused = true;
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p instant_health 1 5 true");
            server.runCommand("effect give @p saturation 99999 5 true");
            server.runOnServer(s -> Thirst.set(player(s), 80));

            // 6. puddle water: a bottle from a puddle, and drinking it
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
                L1(s).getBlockState(puddle).useItemOn(p.getMainHandItem(), L1(s), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(puddle), Direction.UP, puddle, false));
                check(p.getMainHandItem().is(Level1Items.PUDDLE_WATER), "no puddle water from the puddle: " + p.getMainHandItem());
                Thirst.set(p, 50);
                Sanity.set(p, 80);
                p.getMainHandItem().finishUsingItem(L1(s), p);
                check(Math.abs(Thirst.get(p) - 75) < 0.5f, "puddle water left thirst at " + Thirst.get(p));
                check(p.hasEffect(Level1Items.HYDROLITIS), "no Hydrolitis from puddle water");
                check(p.hasEffect(net.minecraft.world.effect.MobEffects.NAUSEA) && p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "no nausea and poison from puddle water");
                check(Sanity.get(p) <= 70.5f, "puddle water didn't hurt sanity: " + Sanity.get(p));
                p.removeAllEffects();
            });
            server.runCommand("effect give @p resistance 99999 255 true");

            // 7. an outlet charges a flashlight
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ItemStack fl = new ItemStack(Lights.FLASHLIGHT);
                fl.setDamageValue(fl.getMaxDamage() - 5);
                p.setItemInHand(InteractionHand.MAIN_HAND, fl);
                L1(s).getBlockState(outlet).useItemOn(fl, L1(s), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(outlet), of, outlet, false));
                check(p.getMainHandItem().getDamageValue() == 0, "the outlet didn't charge the flashlight: " + p.getMainHandItem().getDamageValue());
            });

            server.runCommand("gamemode survival @a");
            // 8. scrap off a car, by hand and with a crowbar; a crowbar on a locker
            BlockPos car = b.carSpots.getFirst();
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);                // (in creative, tools don't wear)
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));   // (so the scrap goes elsewhere in the inventory)
                BlockState cs = L1(s).getBlockState(car);
                cs.useWithoutItem(L1(s), p, new BlockHitResult(Vec3.atCenterOf(car), Direction.UP, car, false));   // (the stick's no use: by hand)
                check(p.getInventory().countItem(Level1Items.SCRAP_ALLOY) == 1, "no scrap by hand: " + p.getInventory().countItem(Level1Items.SCRAP_ALLOY));
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.CROWBAR));
                cs.useItemOn(p.getMainHandItem(), L1(s), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(car), Direction.UP, car, false));
                check(p.getInventory().countItem(Level1Items.SCRAP_ALLOY) == 3, "the crowbar didn't get two more: " + p.getInventory().countItem(Level1Items.SCRAP_ALLOY));
                cs.useItemOn(p.getMainHandItem(), L1(s), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(car), Direction.UP, car, false));
                check(p.getInventory().countItem(Level1Items.SCRAP_ALLOY) == 3, "more than three off one car");
                check(p.getMainHandItem().getDamageValue() == 1, "the crowbar didn't wear: " + p.getMainHandItem().getDamageValue());
                // the crowbar on a locker
                BlockState ls = L1(s).getBlockState(locker);
                ls.useWithoutItem(L1(s), p, new BlockHitResult(Vec3.atCenterOf(locker), lf, locker, false));
                check(!L1(s).getBlockState(locker).getValue(Level1Blocks.Locker.OPENED), "opened without a crowbar");
                int before = p.getInventory().countItem(SanityItems.ALMOND_WATER);
                ls.useItemOn(p.getMainHandItem(), L1(s), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(locker), lf, locker, false));
                check(L1(s).getBlockState(locker).getValue(Level1Blocks.Locker.OPENED), "the crowbar didn't open the locker");
                check(p.getInventory().countItem(SanityItems.ALMOND_WATER) > before, "nothing in the locker");
                // the recipes
                var rm = s.getRecipeManager();
                check(rm.byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", "crowbar"))).isPresent(), "no crowbar recipe");
                check(rm.byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", "alloy_pipe"))).isPresent(), "no alloy pipe recipe");
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.CROWBAR));
                p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Level1Items.SCRAP_ALLOY, 3));
            });
            view(ctx, sp, server, Vec3.atBottomCenterOf(locker.relative(lf, 3)), Vec3.atCenterOf(locker).add(0, 0.4, 0), "l1_locker_opened");
            // the HUD: thirst and the thermometer, in survival
            server.runOnServer(s -> Thirst.set(player(s), 42));
            view(ctx, sp, server, bv, bl, "l1_hud");

            // 9. back up through a stairwell door
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                BlockPos d = b.stairDoorSpots.getFirst();
                L1(s).getBlockState(d).useWithoutItem(L1(s), p, new BlockHitResult(Vec3.atCenterOf(d), Direction.SOUTH, d, false));
                check(p.level().dimension() == BackroomsDims.LEVEL0, "the stairwell door didn't go back to Level 0: " + p.level().dimension());
                check(p.blockPosition().distManhattan(door0.relative(out0)) <= 2, "came back up somewhere else: " + p.blockPosition().toShortString());
            });
            ctx.waitTicks(20);
            System.out.println("[l1-test] all good");
        } finally {
            Sanity.paused = false;
            Thirst.paused = false;
            Level1.noEvents = false;
            Level1.noWorkers = false;
            Level1.pauseBuilding = false;
            net.lal.backrooms.Level0Dimension.paused = false;
            net.lal.backrooms.scare.client.Unreal.paused = false;
        }
    }

    private static int litTubes(ServerLevel L, BlockPos c, int r) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(c.getX() - r, Level1Builder.floorY(0), c.getZ() - r, c.getX() + r, Level1Builder.floorY(Level1Builder.FLOORS - 1) + 4, c.getZ() + r))
            if (Level1Builder.isTubeSpot(q.getX(), q.getZ())) {
                BlockState s = L.getBlockState(q);
                if (s.is(Level1Blocks.TUBE) && s.getValue(Level1Blocks.Tube.LIT)) n++;
            }
        return n;
    }

    private static void view(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Vec3 eye, Vec3 at, String name) {
        tpLook(server, "backrooms:level1", eye, at);
        shot(ctx, sp, name);
    }

    private static void tpLook(TestServerContext server, String dim, Vec3 eye, Vec3 at) {
        double dx = at.x - eye.x, dy = at.y - (eye.y + 1.62), dz = at.z - eye.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.2f %.2f %.2f %.1f %.1f", dim, eye.x, eye.y, eye.z, yaw, pitch));
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(20);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(40);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/l1")));
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static ServerLevel L0(MinecraftServer s) {
        return s.getLevel(BackroomsDims.LEVEL0);
    }

    private static ServerLevel L1(MinecraftServer s) {
        return s.getLevel(Level1.KEY);
    }

    /**
     * Walks a player-sized box up one floor of a stairwell (west wall wx, first step z0, feet at y): south up the first flight,
     * across the landing, north up the second onto the floor above. It may step up at most 0.6 (as a player can); if the way
     * ahead needs more, or there's no room at all, returns where (or null if it got up).
     */
    static String walkUp(ServerLevel L, int wx, int z0, int y) {
        double[] h = {y};
        java.util.function.BiFunction<Double, Double, String> at = (x, z) -> {
            for (double c = h[0] - 1.0; c <= h[0] + 0.6 + 1e-9; c += 1 / 16.0)
                if (L.noCollision(new net.minecraft.world.phys.AABB(x - 0.3, c, z - 0.3, x + 0.3, c + 1.8, z + 0.3))) {
                    h[0] = c;
                    return null;
                }
            return String.format(Locale.ROOT, "stuck at %.1f, %.2f, %.1f", x, h[0], z);
        };
        String e;
        for (double z = z0 - 0.5; z <= z0 + 4.5; z += 0.1) if ((e = at.apply(wx + 2.0, z)) != null) return "first flight: " + e;
        for (double x = wx + 2.0; x <= wx + 5.5; x += 0.1) if ((e = at.apply(x, z0 + 4.5)) != null) return "landing: " + e;
        for (double z = z0 + 4.5; z >= z0 - 0.8; z -= 0.1) if ((e = at.apply(wx + 5.5, z)) != null) return "second flight: " + e;
        return h[0] >= y + Level1Builder.STOREY - 0.01 ? null : "ended at " + h[0] + ", not the floor above";
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
