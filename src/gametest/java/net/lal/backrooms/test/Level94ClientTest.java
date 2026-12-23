package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.PropBlock;
import net.lal.backrooms.level94.AnimationEntity;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Blocks;
import net.lal.backrooms.level94.Level94Entities;
import net.lal.backrooms.level94.Level94Town;
import net.lal.backrooms.sanity.Sanity;
import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Level 0's stray furniture, and Level 94: the odd door in Level 0, the town it opens onto (houses,
 * fountain, cars, milk vans, siren poles, hills, the floating castle), Almond Milk and Almond Water,
 * the tune by day, and the night: the music stops and the Animations come out, and chase you once
 * they've seen you; at sunrise they're gone. Then back out through the door.
 */
public class Level94ClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;          // the window's size: the film overlay covers the whole picture

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Level94.noSpawns = true;
        Level94.tunesPlayed = 0;

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("execute in backrooms:level94 run time set 1000");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p regeneration 99999 5 true");
            server.runCommand("effect give @p saturation 99999 5 true");

            // 1. a Level 0 section with the odd door, and its stray furniture
            BackroomsGenerator.forceOddDoor = true;
            BackroomsGenerator.Layout L;
            try {
                L = server.computeOnServer(s -> BackroomsGenerator.generate(L0(s), new BlockPos(1000, 60, 1000), RandomSource.create(7), false));
            } finally {
                BackroomsGenerator.forceOddDoor = false;
            }
            check(L.oddDoor != null, "no odd door in the section");
            check(L.props >= BackroomsGenerator.PROPS_MIN, "only " + L.props + " pieces of furniture");
            int[] styles = server.computeOnServer(s -> {
                int[] n = new int[4];
                for (BlockPos q : BlockPos.betweenClosed(L.origin.offset(0, 1, 0), L.origin.offset(BackroomsGenerator.TILE - 1, 1, BackroomsGenerator.TILE - 1))) {
                    BlockState st = L0(s).getBlockState(q);
                    if (st.getBlock() instanceof PropBlock) n[st.getValue(PropBlock.STYLE).ordinal()]++;
                }
                return n;
            });
            System.out.printf(Locale.ROOT, "[l94-test] section: %d props (standing %d, clipped %d, sunk %d, toppled %d); odd door at %s%n",
                    L.props, styles[0], styles[1], styles[2], styles[3], L.oddDoor.toShortString());
            // photos: the door, and a clipped piece of furniture
            Direction out = server.computeOnServer(s -> L0(s).getBlockState(L.oddDoor).getValue(net.lal.backrooms.level94.DecorBlock.FACING));
            BlockPos look = L.oddDoor.relative(out, 4);
            tpLook(server, "backrooms:level0", Vec3.atBottomCenterOf(look), Vec3.atCenterOf(L.oddDoor).add(0, 0.4, 0));
            shot(ctx, sp, "l94_level0_odd_door");
            for (PropBlock.Style want : PropBlock.Style.values()) {
                BlockPos prop = server.computeOnServer(s -> {
                    for (BlockPos q : BlockPos.betweenClosed(L.origin.offset(0, 1, 0), L.origin.offset(BackroomsGenerator.TILE - 1, 1, BackroomsGenerator.TILE - 1))) {
                        BlockState st = L0(s).getBlockState(q);
                        if (st.getBlock() instanceof PropBlock && st.getValue(PropBlock.STYLE) == want) return q.immutable();
                    }
                    return null;
                });
                if (prop == null) continue;
                Direction pf = server.computeOnServer(s -> L0(s).getBlockState(prop).getValue(PropBlock.FACING));
                tpLook(server, "backrooms:level0", Vec3.atBottomCenterOf(prop.relative(pf, 3).relative(pf.getClockWise(), 1)), Vec3.atCenterOf(prop));
                shot(ctx, sp, "l94_level0_furniture_" + want.name().toLowerCase(Locale.ROOT));
            }

            // 2. through the door: Motion is built round the plaza, and you're on it
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                BlockState d = L0(s).getBlockState(L.oddDoor);
                d.useWithoutItem(L0(s), p, new BlockHitResult(Vec3.atCenterOf(L.oddDoor), out, L.oddDoor, false));
                check(p.level().dimension() == Level94.KEY, "the door didn't go to Motion: " + p.level().dimension());
            });
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            shot(ctx, sp, "motion_arrival");
            Level94.pauseBuilding = true;
            Level94Town town = server.computeOnServer(s -> {
                ServerLevel L94 = L94(s);
                long t0 = System.nanoTime();
                Level94Town t = Level94.buildAround(L94, 0, 0, 2);               // 5 x 5 cells, 480 blocks across (normally it goes up around you as you go)
                System.out.printf(Locale.ROOT, "[l94-test] built %d cells in %.1f s: %d hilltop houses (%d with an odd door), %d water towers, %d trees, %d river stretches, "
                                + "%d stop signs, %d no-outlet signs, %d curve signs, %d fence runs, %d cars, %d milk vans, %d cellars%n",
                        t.cellsBuilt, (System.nanoTime() - t0) / 1e9, t.houseCount, t.oddDoors, t.towers, t.trees, t.rivers, t.stopSigns, t.noOutlets, t.curveSigns,
                        t.fences, t.cars, t.vans, Level94.Data.get(L94).cellars().size());
                check(t.cellsBuilt >= 25, "only " + t.cellsBuilt + " cells");
                check(t.houseCount >= 6, "only " + t.houseCount + " houses on the hills");
                check(t.towers + t.trees >= 3, "no water towers or trees on the hills");
                check(t.stopSigns >= 4, "only " + t.stopSigns + " stop signs");
                check(t.cars + t.vans >= 2 && t.vans >= 1, "no cars or milk van parked");
                Level94.Data data = Level94.Data.get(L94);
                check(data.built(), "Motion not built");
                check(data.sirens().size() >= 3, "only " + data.sirens().size() + " siren poles and towers");
                check(L94.getBlockState(new BlockPos(0, Level94Town.GROUND + 5, 0)).is(Level94Blocks.FOUNTAIN_SPOUT), "no fountain spout");
                check(L94.getBlockState(new BlockPos(3, Level94Town.GROUND, 3)).is(Level94Blocks.ALMOND_WATER), "no Almond Water in the fountain");
                check(L94.getBlockState(data.door()).is(Level94Blocks.DOOR), "no door back");
                check(L94.getBlockState(new BlockPos(Level94Town.ROAD + 4, Level94Town.GROUND + 3, Level94Town.PLAZA + 10)).is(Level94Blocks.BILLBOARD), "no welcome billboard");
                // roads with kerbs, hills mown in rings, grass slabs smoothing them
                int road = 0, curb = 0, line = 0, slabs = 0, path = 0;
                for (BlockPos q : BlockPos.betweenClosed(-100, Level94Town.GROUND - 1, -100, 100, Level94Town.GROUND - 1, 100)) {
                    BlockState st = L94.getBlockState(q);
                    if (st.is(Level94Blocks.ROAD)) road++;
                    if (st.is(Level94Blocks.CURB)) curb++;
                    if (st.is(Level94Blocks.ROAD_LINE)) line++;
                }
                for (BlockPos q : BlockPos.betweenClosed(-100, Level94Town.GROUND, -100, 100, Level94Town.GROUND + 32, 100)) {
                    BlockState st = L94.getBlockState(q);
                    if (st.is(Level94Blocks.GRASS_SLAB) || st.is(Level94Blocks.GRASS_DARK_SLAB)) slabs++;
                    if (st.is(Level94Blocks.PATH)) path++;
                }
                System.out.printf(Locale.ROOT, "[l94-test] within 100 of the plaza: %d road, %d kerb, %d centre line, %d grass slabs on the hills, %d path%n", road, curb, line, slabs, path);
                check(road > 2000 && curb > 400 && line > 50 && slabs > 500 && path > 30, "the roads or hills are missing");
                return t;
            });
            BlockPos castle = server.computeOnServer(s -> Level94.Data.get(L94(s)).castle());
            int G = Level94Town.GROUND;

            // the sights, by day, framed like the old photos of the place
            ctx.runOnClient(c -> c.options.renderDistance().set(8));
            view(ctx, sp, server, new Vec3(13.5, G + 2, 7.5), new Vec3(0, G + 2.5, 0), "motion_fountain_plaza");
            view(ctx, sp, server, new Vec3(-3.5, G, 22.5), new Vec3(Level94Town.ROAD + 4, G + 2.4, Level94Town.PLAZA + 11.5), "motion_welcome_billboard");
            view(ctx, sp, server, new Vec3(0.5, G + 0.3, 30.5), new Vec3(0.5, G + 9, 110), "motion_road_between_hills");
            view(ctx, sp, server, new Vec3(-30.5, G + 0.3, 1.5), new Vec3(-110, G + 9, 1), "motion_road_west");
            view(ctx, sp, server, new Vec3(-22, G + 4, 30), Vec3.atCenterOf(castle).add(0, -18, 0), "motion_castle_on_its_cone");
            view(ctx, sp, server, Vec3.atCenterOf(castle).add(18, -2, 40), Vec3.atCenterOf(castle).add(0, 6, 0), "motion_castle_close");
            view(ctx, sp, server, new Vec3(castle.getX() + 3.5, G, castle.getZ() + Level94Town.CONE_R + 8.5), new Vec3(castle.getX() + 3.5, G + 2, castle.getZ() + Level94Town.CONE_R), "motion_castle_door");
            for (int k = 0; k < Math.min(3, town.houseSpots.size()); k++) {
                BlockPos h = town.houseSpots.get(k);
                Vec3 away = Vec3.atCenterOf(h).add(new Vec3(h.getX(), 0, h.getZ()).normalize().scale(40));
                view(ctx, sp, server, new Vec3(away.x, G + 1, away.z), Vec3.atCenterOf(h).add(0, 4, 0), "motion_hilltop_house_" + (k + 1));
            }
            if (!town.houseSpots.isEmpty()) {
                BlockPos h = town.houseSpots.getFirst();
                view(ctx, sp, server, Vec3.atBottomCenterOf(h).add(9, 0, 9), Vec3.atCenterOf(h).add(0, 3, 0), "motion_house_yard_fence");
            }
            if (!town.towerSpots.isEmpty()) {
                BlockPos h = town.towerSpots.getFirst();
                view(ctx, sp, server, new Vec3(h.getX() + 34, G + 1, h.getZ() + 30), Vec3.atCenterOf(h).add(0, 10, 0), "motion_water_tower");
            }
            if (!town.stopSpots.isEmpty()) {
                BlockPos h = town.stopSpots.getFirst();
                view(ctx, sp, server, Vec3.atBottomCenterOf(h).add(7, 0, 6), Vec3.atCenterOf(h).add(0, 1, 0), "motion_stop_sign");
            }
            if (!town.noOutletSpots.isEmpty()) {
                BlockPos h = town.noOutletSpots.getFirst();
                view(ctx, sp, server, Vec3.atBottomCenterOf(h).add(5, 0, 5), Vec3.atCenterOf(h).add(0, 1, 0), "motion_no_outlet");
            }
            if (!town.curveSpots.isEmpty()) {
                BlockPos h = town.curveSpots.getFirst();
                view(ctx, sp, server, Vec3.atBottomCenterOf(h).add(5, 0, 5), Vec3.atCenterOf(h).add(0, 1, 0), "motion_curve_sign");
            }
            if (!town.riverSpots.isEmpty()) {
                BlockPos h = town.riverSpots.getFirst();
                view(ctx, sp, server, Vec3.atCenterOf(h).add(12, 6, 12), Vec3.atCenterOf(h), "motion_river");
            }
            view(ctx, sp, server, new Vec3(0, G + 70, 110), new Vec3(0, G, 0), "motion_from_the_air");
            for (int f = 0; f < 40; f++) {
                double a = f / 40.0 * Math.PI * 2;
                tpLook(server, "backrooms:level94", new Vec3(Math.sin(a) * 95, G + 55, Math.cos(a) * 95), new Vec3(0, G + 10, 0));
                ctx.waitTicks(3);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "fly_%02d", f)).withSize(W, H).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/l94")));
            }
            // a drive down the road south of the plaza, at eye height
            for (int f = 0; f < 36; f++) {
                double z = 22 + f * 2.0;
                tpLook(server, "backrooms:level94", new Vec3(1.5, G + 0.3, z), new Vec3(1.5, G + 4, z + 40));
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "drive_%02d", f)).withSize(W, H).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/l94")));
            }

            // 2a. it never ends: walk out a long way, and more is built around you
            Level94.pauseBuilding = false;
            server.runCommand("execute in backrooms:level94 run tp @p 600.5 " + (G + 40) + " 600.5");
            boolean grew = false;
            for (int k = 0; k < 600 && !grew; k += 20) {
                ctx.waitTicks(20);
                grew = server.computeOnServer(s -> Level94.Data.get(L94(s)).hasCell(Level94Town.cellOf(600), Level94Town.cellOf(600)));
            }
            int cells = server.computeOnServer(s -> Level94.Data.get(L94(s)).cellCount());
            System.out.println("[l94-test] walked 850 blocks out: the cell underfoot was built (" + grew + "); " + cells + " cells now");
            check(grew, "nothing was built where the player went");
            Level94.pauseBuilding = true;

            // 2b. the insides: rooms and fixtures in the houses, cellars in the hills, the castle's rooms, the rope ladder up the cone
            int[] fx = server.computeOnServer(s -> {
                int[] n = new int[8];
                for (BlockPos h : town.houseSpots)
                    for (BlockPos q : BlockPos.betweenClosed(h.offset(-6, 0, -6), h.offset(6, 7, 6))) {
                        BlockState st = L94(s).getBlockState(q);
                        if (st.is(Level94Blocks.STOVE)) n[0]++;
                        if (st.is(Level94Blocks.FIREPLACE)) n[1]++;
                        if (st.is(Level94Blocks.BED)) n[2]++;
                        if (st.is(Level94Blocks.BATHTUB)) n[3]++;
                        if (st.is(Level94Blocks.CUPBOARD) || st.is(Level94Blocks.DRESSER)) n[4]++;
                        if (st.is(net.minecraft.world.level.block.Blocks.LADDER)) n[5]++;
                        if (st.is(Level94Blocks.PICKET_FENCE)) n[6]++;
                    }
                return n;
            });
            System.out.printf(Locale.ROOT, "[l94-test] houses' insides: %d ranges, %d fireplaces, %d beds, %d tubs, %d hutches/dressers, %d ladder rungs; %d pickets round the yards%n",
                    fx[0], fx[1], fx[2], fx[3], fx[4], fx[5], fx[6]);
            int hc = town.houseSpots.size();
            check(fx[0] >= hc - 1 && fx[1] >= hc - 1 && fx[2] >= hc - 1 && fx[3] >= hc - 1 && fx[4] >= hc && fx[5] >= 5 * hc && fx[6] >= 20 * hc, "houses' insides or yards missing");
            List<BlockPos> cellars = server.computeOnServer(s -> Level94.Data.get(L94(s)).cellars());
            BlockPos ladderFoot = server.computeOnServer(s -> Level94.Data.get(L94(s)).ladderFoot());
            System.out.println("[l94-test] cellars at " + cellars + "; rope ladder up the cone from " + ladderFoot);
            check(ladderFoot != null, "no rope ladder");
            server.runOnServer(s -> {
                ServerLevel LL = L94(s);
                BlockState lad = LL.getBlockState(ladderFoot);
                check(lad.is(Level94Blocks.ROPE_LADDER) && lad.is(net.minecraft.tags.BlockTags.CLIMBABLE), "the rope ladder isn't climbable: " + lad);
                int rungs = 0;
                for (int y = ladderFoot.getY(); y < 200; y++) if (LL.getBlockState(ladderFoot.atY(y)).is(Level94Blocks.ROPE_LADDER)) rungs++;
                BlockPos c = Level94.Data.get(LL).castle();
                check(rungs > 55, "the rope ladder doesn't reach: " + rungs);
                check(LL.getBlockState(c.offset(0, 0, -4)).is(Level94Blocks.THRONE), "no throne in the castle");
                check(LL.getBlockState(c.offset(0, 0, -2)).is(Level94Blocks.STAR_RUG), "no star in the throne room's floor");
                check(LL.getBlockState(c.offset(2, 0, 2)).is(Level94Blocks.CANDY_PILLAR), "no striped pillars");
                check(LL.getBlockState(c.offset(1, -1, 0)).is(Level94Blocks.TILE_BLUE) || LL.getBlockState(c.offset(1, -1, 0)).is(Level94Blocks.TILE_YELLOW), "no checkered floor");
                int coffers = 0;
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-5, 0, -5), c.offset(5, 12, 5))) if (LL.getBlockState(q).is(Level94Blocks.COFFER)) coffers++;
                check(coffers >= 2, "no coffers in the castle");
            });
            // photos of the insides
            room(ctx, sp, server, Level94Blocks.STOVE, "motion_room_kitchen");
            room(ctx, sp, server, Level94Blocks.FIREPLACE, "motion_room_parlour");
            room(ctx, sp, server, Level94Blocks.BED, "motion_room_bedroom");
            room(ctx, sp, server, Level94Blocks.BATHTUB, "motion_room_bathroom");
            room(ctx, sp, server, Level94Blocks.PRESERVES_SHELF, "motion_room_cellar");
            if (!cellars.isEmpty()) {
                BlockPos cel = cellars.getFirst();
                view(ctx, sp, server, Vec3.atBottomCenterOf(cel).add(0, 0.2, 0).add(Vec3.atLowerCornerOf(towardOrigin(cel)).scale(-4)), Vec3.atCenterOf(cel).add(0, 1, 0), "motion_cellar_entrance");
            }
            view(ctx, sp, server, Vec3.atBottomCenterOf(castle).add(0, 0.1, 4), Vec3.atCenterOf(castle).add(0, 0.6, -4), "motion_castle_throne_room");
            view(ctx, sp, server, Vec3.atBottomCenterOf(castle).add(-3, 0.1, -3), Vec3.atCenterOf(castle).add(2, 0.5, 3), "motion_castle_throne_room_2");
            view(ctx, sp, server, Vec3.atBottomCenterOf(castle).add(3, 8.1, 3), Vec3.atCenterOf(castle).add(-2, 8.5, -2), "motion_castle_great_hall");
            view(ctx, sp, server, Vec3.atBottomCenterOf(ladderFoot).add(0, 0, 3), Vec3.atCenterOf(ladderFoot).add(0, 20, 0), "motion_cone_ladder");
            // loot: a castle coffer
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel LL = L94(s);
                BlockPos c = Level94.Data.get(LL).castle();
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-5, 0, -5), c.offset(5, 12, 5)))
                    if (LL.getBlockState(q).is(Level94Blocks.COFFER)) {
                        LL.getBlockState(q).useWithoutItem(LL, p, new BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false));
                        check(LL.getBlockState(q).getValue(net.lal.backrooms.level94.LootFixtureBlock.OPENED), "the coffer didn't open");
                        break;
                    }
                check(p.getInventory().countItem(net.lal.backrooms.level94.Level94Items.POCKET_SUNBEAM) >= 1, "no Pocket Sunbeam from the coffer");
                check(p.getInventory().countItem(net.lal.backrooms.level94.Level94Items.TIN_WHISTLE) >= 1, "no Tin Whistle from the coffer");
            });

            // 3. a bottle of Almond Milk from the milk van by the plaza; Almond Water from the fountain
            BlockPos van = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(-20, G, 0, 20, G, 70)) if (L94(s).getBlockState(q).is(Level94Blocks.MILK_VAN)) return q.immutable();
                return null;
            });
            check(van != null, "no milk van");
            view(ctx, sp, server, Vec3.atBottomCenterOf(van).add(4.5, 1.5, 4.5), Vec3.atCenterOf(van).add(0, 0, 2), "motion_milk_van");
            BlockPos car = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(-240, G, -240, 240, G, 240)) {
                    BlockState st = L94(s).getBlockState(q);
                    if (Level94Blocks.CARS.contains(st.getBlock()) && st.getValue(net.lal.backrooms.level94.VehicleBlock.Car.PART) == 0) return q.immutable();
                }
                return null;
            });
            if (car != null) view(ctx, sp, server, Vec3.atBottomCenterOf(car).add(6, 1, 4), Vec3.atCenterOf(car).add(0, 0, 0), "motion_parked_car");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                L94(s).getBlockState(van).useWithoutItem(L94(s), p, new BlockHitResult(Vec3.atCenterOf(van), Direction.UP, van, false));
                check(p.getInventory().countItem(SanityItems.ALMOND_MILK) == 1, "no Almond Milk from the van");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
                BlockPos pool = new BlockPos(3, G, 3);
                L94(s).getBlockState(pool).useItemOn(p.getMainHandItem(), L94(s), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pool), Direction.UP, pool, false));
                check(p.getInventory().countItem(SanityItems.ALMOND_WATER) >= 1, "no Almond Water from the fountain");
            });

            // 4. the tune, by day
            int tunes = 0;                                                  // (counted since the town was first entered)
            ctx.waitTicks(260);
            System.out.println("[l94-test] tunes played by day: " + (Level94.tunesPlayed - tunes) + "; " + server.computeOnServer(s -> Level94.debug(L94(s))));
            check(Level94.tunesPlayed > tunes, "the siren poles never played");

            // 5. night: the music stops; the Animations come out, and chase you once they see you
            server.runCommand("execute in backrooms:level94 run time set 14000");
            ctx.waitTicks(5);
            server.runOnServer(s -> check(Level94.isNight(L94(s)), "not night"));
            server.runCommand("gamemode survival @a");
            server.runCommand("effect give @p night_vision 99999 0 true");
            server.runCommand("execute in backrooms:level94 run tp @p 0.5 " + G + " 30.5 180 0");
            Level94.noSpawns = false;
            ctx.waitTicks(200);
            for (int k = 0; k < 40 && server.computeOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).isEmpty()); k++)
                server.runOnServer(s -> Level94.spawnAnimations(L94(s)));                // the night spawner itself, given a few more goes
            int spawned = server.computeOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).size());
            System.out.println("[l94-test] Animations out after 20 s of night: " + spawned);
            check(spawned > 0, "no Animations came out at night");
            Level94.noSpawns = true;
            server.runOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).forEach(a -> a.discard()));
            // one for each variant, lined up for a photo, standing still
            server.runCommand("execute in backrooms:level94 run tp @p 0.5 " + G + " 30.5 180 0");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                for (int v = 0; v < AnimationEntity.VARIANTS; v++) {
                    AnimationEntity a = Level94Entities.ANIMATION.create(L94(s), EntitySpawnReason.COMMAND);
                    a.snapTo(-1.5 + v * 1.5, G, 26.5, 0, 0);
                    a.setVariant(v);
                    a.setNoAi(true);
                    L94(s).addFreshEntity(a);
                }
            });
            ctx.waitTicks(20);
            shot(ctx, sp, "l94_animations_lineup");
            server.runOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).forEach(a -> a.discard()));
            // one sees you, and comes at you: filmed
            server.runCommand("execute in backrooms:level94 run tp @p 0.5 " + G + " 30.5 180 6");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                AnimationEntity a = Level94Entities.ANIMATION.create(L94(s), EntitySpawnReason.COMMAND);
                a.snapTo(0.5, G, 8.5, 0, 0);
                a.setVariant(0);
                L94(s).addFreshEntity(a);
            });
            boolean chased = false;
            for (int f = 0; f < 60; f++) {
                double dist = server.computeOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).stream()
                        .mapToDouble(a -> a.distanceTo(player(s))).min().orElse(99));
                if (dist < 2.2 && f > 5) break;
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "chase_%02d", f)).withSize(W, H).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/l94")));
                server.runCommand("execute in backrooms:level94 run tp @p 0.5 " + G + " 30.5 180 6");
                chased |= server.computeOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).stream().anyMatch(AnimationEntity::isChasing));
            }
            check(chased, "the Animation never came after you");

            // 5b. the tools: the whistle freezes them, the splicer cuts one out, the sunbeam clears them away
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel LL = L94(s);
                LL.getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).forEach(a -> a.discard());
                for (int k = 0; k < 3; k++) {
                    AnimationEntity a = Level94Entities.ANIMATION.create(LL, EntitySpawnReason.COMMAND);
                    a.snapTo(p.getX() + 3 + k, p.getY(), p.getZ() - 4, 0, 0);
                    LL.addFreshEntity(a);
                }
                new ItemStack(net.lal.backrooms.level94.Level94Items.TIN_WHISTLE).use(LL, p, InteractionHand.MAIN_HAND);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.lal.backrooms.level94.Level94Items.TIN_WHISTLE));
                p.getMainHandItem().use(LL, p, InteractionHand.MAIN_HAND);
                List<AnimationEntity> them = LL.getEntitiesOfClass(AnimationEntity.class, new AABB(p.blockPosition()).inflate(30));
                check(them.size() == 3 && them.stream().allMatch(AnimationEntity::isFrozen), "the whistle didn't freeze them");
                ItemStack splicer = new ItemStack(net.lal.backrooms.level94.Level94Items.FILM_SPLICER);
                p.setItemInHand(InteractionHand.MAIN_HAND, splicer);
                splicer.getItem().interactLivingEntity(splicer, p, them.getFirst(), InteractionHand.MAIN_HAND);
                check(them.getFirst().isRemoved() && splicer.getDamageValue() == 1, "the splicer didn't cut it out");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.lal.backrooms.level94.Level94Items.POCKET_SUNBEAM));
                p.getMainHandItem().use(LL, p, InteractionHand.MAIN_HAND);
                check(LL.getEntitiesOfClass(AnimationEntity.class, new AABB(p.blockPosition()).inflate(30)).isEmpty(), "the sunbeam didn't clear them");
                System.out.println("[l94-test] whistle froze 3; splicer cut 1; sunbeam cleared the rest");
            });

            // 6. sunrise: they're gone
            server.runCommand("execute in backrooms:level94 run time set 1000");
            ctx.waitTicks(30);
            int left = server.computeOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).size());
            check(left == 0, left + " Animations still out after sunrise");

            // 7. the tune, filmed by day: a walk round the square
            server.runCommand("gamemode creative @a");
            for (int f = 0; f < 40; f++) {
                double a = f / 40.0 * Math.PI * 2;
                Vec3 eye = new Vec3(Math.cos(a) * 18, G + 4, Math.sin(a) * 18);
                tpLook(server, "backrooms:level94", eye, new Vec3(0, G + 3, 0));
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "plaza_%02d", f)).withSize(W, H).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/l94")));
            }

            // 8. and back out through the door
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                BlockPos door = Level94.Data.get(L94(s)).door();
                L94(s).getBlockState(door).useWithoutItem(L94(s), p, new BlockHitResult(Vec3.atCenterOf(door), Direction.SOUTH, door, false));
                check(p.level().dimension() == BackroomsDims.LEVEL0, "the door back didn't go to Level 0: " + p.level().dimension());
                check(p.blockPosition().distManhattan(L.oddDoor) <= 3, "came back at " + p.blockPosition() + ", door at " + L.oddDoor);
            });
            // /backrooms go motion, from the overworld; and a door placed by hand (from the creative tab) in the overworld
            server.runCommand("execute in minecraft:overworld run tp @p 0.5 -60 0.5");
            ctx.waitTicks(5);
            server.runCommand("execute as @p at @p run backrooms go motion");
            Trip.arrive(ctx, server);
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> player(s).level().dimension()) == Level94.KEY, "/backrooms go motion didn't go there");
            server.runCommand("execute in minecraft:overworld run tp @p 4.5 -60 0.5 180 0");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel ow = s.overworld();
                BlockPos at = new BlockPos(4, -60, -2);
                ItemStack door = new ItemStack(Level94Blocks.DOOR);
                check(door.getHoverName().getString().equals("Door to Motion"), "the door's name: " + door.getHoverName().getString());
                p.setItemInHand(InteractionHand.MAIN_HAND, door);
                door.useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(at.below()), Direction.UP, at.below(), false)));
                BlockState placed = ow.getBlockState(at);
                check(placed.is(Level94Blocks.DOOR), "the door didn't place from the item: " + placed);
                placed.useWithoutItem(ow, p, new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
                check(p.level().dimension() == Level94.KEY, "the placed door didn't open onto Motion");
                System.out.println("[l94-test] /backrooms go motion works; a door placed by hand in the overworld opens onto Motion");
            });
            System.out.println("[l94-test] Motion (level 94) OK");
        }
    }

    /** A photo of a room with one of these in it: from the farthest indoor spot nearby with a clear view of it. */
    private static void room(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, net.minecraft.world.level.block.Block b, String name) {
        Vec3[] cam = server.computeOnServer(s -> {
            ServerLevel L = L94(s);
            Vec3[] best = null;
            double bestD = 0;
            int seen = 0;
            for (BlockPos q : BlockPos.betweenClosed(-240, Level94Town.GROUND - 2, -240, 240, Level94Town.GROUND + 36, 240)) {
                if (!L.getBlockState(q).is(b)) continue;
                if (++seen > 6) break;
                Vec3 target = Vec3.atCenterOf(q).add(0, -0.1, 0);
                for (int dx = -4; dx <= 4; dx++)
                    for (int dz = -4; dz <= 4; dz++) {
                        BlockPos e = q.offset(dx, 0, dz);
                        double d = Math.hypot(dx, dz);
                        if (d < 1.9 || d <= bestD) continue;
                        boolean floor = L.getBlockState(e).isAir() || L.getBlockState(e).is(Level94Blocks.RUG);
                        if (!floor || !L.getBlockState(e.above()).isAir() || L.canSeeSky(e.above())) continue;
                        Vec3 eye = Vec3.atBottomCenterOf(e).add(0, 1.62, 0);
                        var hit = L.clip(new net.minecraft.world.level.ClipContext(eye, target, net.minecraft.world.level.ClipContext.Block.VISUAL,
                                net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS && !hit.getBlockPos().equals(q)) continue;
                        bestD = d;
                        best = new Vec3[]{Vec3.atBottomCenterOf(e).add(0, L.getBlockState(e).is(Level94Blocks.RUG) ? 0.1 : 0, 0), target};
                    }
                if (bestD >= 3) break;
            }
            return best;
        });
        if (cam == null) {
            System.out.println("[l94-test] nowhere to photograph " + name + " from");
            return;
        }
        view(ctx, sp, server, cam[0], cam[1], name);
    }

    private static BlockPos towardOrigin(BlockPos p) {
        return Math.abs(p.getX()) > Math.abs(p.getZ()) ? new BlockPos(-Integer.signum(p.getX()), 0, 0) : new BlockPos(0, 0, -Integer.signum(p.getZ()));
    }

    private static void view(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Vec3 eye, Vec3 at, String name) {
        // never inside a hill: stand on the ground if the spot's under it (only out of doors)
        final Vec3 e0 = eye;
        double ground = server.computeOnServer(s -> (double) Level94.surface(L94(s), (int) Math.floor(e0.x), (int) Math.floor(e0.z)));
        // under the ground means inside a hill (hills are hollow shells): the top of the column is hillside, not a roof
        boolean underHill = eye.y < ground && server.computeOnServer(s -> {
            BlockState top = L94(s).getBlockState(BlockPos.containing(e0.x, ground - 1, e0.z));
            return top.is(Level94Blocks.GRASS) || top.is(Level94Blocks.GRASS_DARK) || top.is(Level94Blocks.GRASS_SLAB) || top.is(Level94Blocks.GRASS_DARK_SLAB)
                    || top.is(Level94Blocks.DIRT) || top.is(Level94Blocks.PATH) || top.is(Level94Blocks.LEAVES);
        });
        if (underHill) eye = new Vec3(eye.x, ground + 0.2, eye.z);
        tpLook(server, "backrooms:level94", eye, at);
        ctx.waitTicks(20);
        try {
            sp.getConnection().waitForChunksRender(600);
        } catch (AssertionError e) {
            ctx.waitTicks(40);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/l94")));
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
            sp.getConnection().waitForChunksRender(600);
        } catch (AssertionError e) {
            ctx.waitTicks(40);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/l94")));
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static ServerLevel L0(MinecraftServer s) {
        return s.getLevel(BackroomsDims.LEVEL0);
    }

    private static ServerLevel L94(MinecraftServer s) {
        return s.getLevel(Level94.KEY);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
