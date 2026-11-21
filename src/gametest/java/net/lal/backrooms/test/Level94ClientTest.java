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
            server.runCommand("time set 1000");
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

            // 2. through the door: Level 94 is built, and you're in the square
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                BlockState d = L0(s).getBlockState(L.oddDoor);
                d.useWithoutItem(L0(s), p, new BlockHitResult(Vec3.atCenterOf(L.oddDoor), out, L.oddDoor, false));
                check(p.level().dimension() == Level94.KEY, "the door didn't go to Level 94: " + p.level().dimension());
                ServerLevel L94 = L94(s);
                long t0 = System.nanoTime();
                var town = Level94.finishBuilding(L94);                            // (normally the rest goes up over the next minute or so)
                System.out.printf(Locale.ROOT, "[l94-test] built the whole town (%d jobs) in %.1f s: %d houses, %d cars, %d milk vans%n",
                        town.total(), (System.nanoTime() - t0) / 1e9, town.houseCount, town.cars, town.vans);
                check(town.houseCount >= 200 && town.cars >= 40 && town.vans >= 8, "a small town");
                Level94.Data data = Level94.Data.get(L94);
                check(data.built(), "Level 94 not built");
                check(data.sirens().size() >= 10, "only " + data.sirens().size() + " siren poles");
                check(L94.getBlockState(new BlockPos(0, Level94Town.GROUND + 5, 0)).is(Level94Blocks.FOUNTAIN_SPOUT), "no fountain spout");
                check(L94.getBlockState(new BlockPos(3, Level94Town.GROUND, 3)).is(Level94Blocks.ALMOND_WATER), "no Almond Water in the fountain");
                check(L94.getBlockState(data.door()).is(Level94Blocks.DOOR), "no door back");
                int houses = 0, cars = 0, vans = 0, furniture = 0;
                for (BlockPos q : BlockPos.betweenClosed(-60, Level94Town.GROUND, -60, 60, Level94Town.GROUND, 60)) {
                    BlockState st = L94.getBlockState(q);
                    if (Level94Blocks.CARS.contains(st.getBlock())) cars++;
                    if (st.is(Level94Blocks.MILK_VAN)) vans++;
                    if (Level94Blocks.FURNITURE.contains(st.getBlock())) furniture++;
                    if (st.is(Level94Blocks.HOUSE_DOOR)) houses++;
                }
                System.out.printf(Locale.ROOT, "[l94-test] town: %d houses, %d cars, %d milk vans, %d pieces of furniture, %d siren poles, castle at %s%n",
                        houses, cars, vans, furniture, data.sirens().size(), data.castle());
                check(houses >= 8 && cars >= 8 && vans >= 1 && furniture >= 20, "a thin town");
            });
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            shot(ctx, sp, "l94_arrival");

            // the sights, by day
            BlockPos castle = server.computeOnServer(s -> Level94.Data.get(L94(s)).castle());
            int G = Level94Town.GROUND;
            view(ctx, sp, server, new Vec3(13.5, G + 2, 0.5), new Vec3(0, G + 2, 0), "l94_fountain");
            view(ctx, sp, server, new Vec3(0.5, G + 8, 40.5), new Vec3(0.5, G + 2, 10), "l94_main_street");
            view(ctx, sp, server, new Vec3(0.5, G + 2, 30.5), new Vec3(10.5, G + 3, 30.5), "l94_houses");
            view(ctx, sp, server, new Vec3(30.5, G + 2, 0.5), new Vec3(30.5, G + 1, 10.5), "l94_cars");
            view(ctx, sp, server, new Vec3(0, G + 30, 90), new Vec3(0, G + 5, 0), "l94_overview");
            view(ctx, sp, server, new Vec3(0.5, G + 2, 70.5), Vec3.atCenterOf(castle).add(0, -6, 0), "l94_castle_from_town");
            view(ctx, sp, server, Vec3.atCenterOf(castle).add(35, 5, 35), Vec3.atCenterOf(castle).add(0, -8, 0), "l94_castle_close");
            view(ctx, sp, server, Vec3.atCenterOf(castle).add(70, -6, 0), Vec3.atCenterOf(castle).add(0, 4, 0), "l94_castle_side");
            view(ctx, sp, server, new Vec3(-60, G + 25, -60), new Vec3(-110, G + 15, -110), "l94_hills");
            // inside a house
            BlockPos inside = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(-50, G, -50, 50, G, 50))
                    if (Level94Blocks.FURNITURE.contains(L94(s).getBlockState(q).getBlock()) && L94(s).getBlockState(q.above(4)).is(net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS))
                        return q.immutable();
                return null;
            });
            if (inside != null) {
                BlockPos stand = server.computeOnServer(s -> {
                    for (Direction d : Direction.Plane.HORIZONTAL)
                        for (int k = 3; k >= 1; k--) {
                            BlockPos q = inside.relative(d, k);
                            if (L94(s).getBlockState(q).isAir() && L94(s).getBlockState(q.above()).isAir()
                                    && L94(s).getBlockState(q.above(4)).is(net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS)) return q;     // inside, under the upstairs floor
                        }
                    return inside.above();
                });
                view(ctx, sp, server, Vec3.atBottomCenterOf(stand).add(0, 0.2, 0), Vec3.atCenterOf(inside), "l94_house_inside");
            }

            // full-size vehicles, and the whole (much bigger) town from the air
            BlockPos car = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(-100, G, -100, 100, G, 100)) {
                    BlockState st = L94(s).getBlockState(q);
                    if (Level94Blocks.CARS.contains(st.getBlock()) && st.getValue(net.lal.backrooms.level94.VehicleBlock.Car.PART) == 0) return q.immutable();
                }
                return null;
            });
            check(car != null, "no full-size car");
            Direction cf = server.computeOnServer(s -> L94(s).getBlockState(car).getValue(net.lal.backrooms.level94.VehicleBlock.FACING));
            Vec3 carMid = Vec3.atBottomCenterOf(car.relative(cf.getOpposite(), 2)).add(Vec3.atLowerCornerOf(cf.getClockWise().getUnitVec3i()).scale(0.5));
            view(ctx, sp, server, carMid.add(Vec3.atLowerCornerOf(cf.getClockWise().getUnitVec3i()).scale(7)).add(Vec3.atLowerCornerOf(cf.getUnitVec3i()).scale(3)),
                    carMid.add(0, 0.8, 0), "l94_car_full_size");
            view(ctx, sp, server, carMid.add(Vec3.atLowerCornerOf(cf.getUnitVec3i()).scale(8)).add(0, 1, 0), carMid.add(0, 0.8, 0), "l94_car_front");
            ctx.runOnClient(c -> c.options.renderDistance().set(16));
            view(ctx, sp, server, new Vec3(0, G + 75, 150), new Vec3(0, G, 10), "l94_town_from_the_air");
            for (int f = 0; f < 72; f++) {
                double a = f / 72.0 * Math.PI * 2;
                tpLook(server, "backrooms:level94", new Vec3(Math.sin(a) * 130, G + 60, Math.cos(a) * 130), new Vec3(0, G, 0));
                ctx.waitTicks(3);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "fly_%02d", f)).withSize(W, H).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/l94")));
            }

            // 2b. the insides: rooms and fixtures in the houses, cellars in the hills, the castle's rooms, the rope ladder up
            int[] fx = server.computeOnServer(s -> {
                int[] n = new int[8];
                for (BlockPos q : BlockPos.betweenClosed(-60, G, -60, 60, G + 6, 60)) {
                    BlockState st = L94(s).getBlockState(q);
                    if (st.is(Level94Blocks.STOVE)) n[0]++;
                    if (st.is(Level94Blocks.FIREPLACE)) n[1]++;
                    if (st.is(Level94Blocks.BED)) n[2]++;
                    if (st.is(Level94Blocks.BATHTUB)) n[3]++;
                    if (st.is(Level94Blocks.CUPBOARD) || st.is(Level94Blocks.DRESSER)) n[4]++;
                    if (st.is(net.minecraft.world.level.block.Blocks.LADDER)) n[5]++;
                }
                return n;
            });
            System.out.printf(Locale.ROOT, "[l94-test] houses' insides: %d ranges, %d fireplaces, %d beds, %d tubs, %d hutches/dressers, %d ladder rungs%n",
                    fx[0], fx[1], fx[2], fx[3], fx[4], fx[5]);
            check(fx[0] >= 8 && fx[1] >= 8 && fx[2] >= 8 && fx[3] >= 8 && fx[4] >= 16 && fx[5] >= 40, "houses' insides missing");
            List<BlockPos> cellars = server.computeOnServer(s -> Level94.Data.get(L94(s)).cellars());
            BlockPos ladderFoot = server.computeOnServer(s -> Level94.Data.get(L94(s)).ladderFoot());
            System.out.println("[l94-test] cellars at " + cellars + "; rope ladder down at " + ladderFoot);
            check(!cellars.isEmpty(), "no cellars in the hills");
            check(ladderFoot != null, "no rope ladder");
            server.runOnServer(s -> {
                ServerLevel LL = L94(s);
                BlockState lad = LL.getBlockState(ladderFoot);
                check(lad.is(Level94Blocks.ROPE_LADDER) && lad.is(net.minecraft.tags.BlockTags.CLIMBABLE), "the rope ladder isn't climbable: " + lad);
                int rungs = 0;
                for (int y = ladderFoot.getY(); y < 200; y++) if (LL.getBlockState(ladderFoot.atY(y)).is(Level94Blocks.ROPE_LADDER)) rungs++;
                BlockPos c = Level94.Data.get(LL).castle();
                check(rungs > 70, "the rope ladder doesn't reach: " + rungs);
                check(LL.getBlockState(c.offset(0, 0, -4)).is(Level94Blocks.THRONE), "no throne in the castle");
                int coffers = 0;
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-5, 0, -5), c.offset(5, 12, 5))) if (LL.getBlockState(q).is(Level94Blocks.COFFER)) coffers++;
                check(coffers >= 2, "no coffers in the castle");
            });
            // photos of the insides
            room(ctx, sp, server, Level94Blocks.STOVE, "l94_room_kitchen");
            room(ctx, sp, server, Level94Blocks.FIREPLACE, "l94_room_parlour");
            room(ctx, sp, server, Level94Blocks.BED, "l94_room_bedroom");
            room(ctx, sp, server, Level94Blocks.BATHTUB, "l94_room_bathroom");
            room(ctx, sp, server, Level94Blocks.PRESERVES_SHELF, "l94_room_cellar");
            BlockPos cel = cellars.getFirst();
            view(ctx, sp, server, Vec3.atBottomCenterOf(cel).add(0, 0.2, 0).add(Vec3.atLowerCornerOf(towardOrigin(cel)).scale(-4)), Vec3.atCenterOf(cel).add(0, 1, 0), "l94_cellar_entrance");
            view(ctx, sp, server, Vec3.atBottomCenterOf(castle).add(0, 0.1, 4), Vec3.atCenterOf(castle).add(0, 1, -4), "l94_castle_throne_room");
            view(ctx, sp, server, Vec3.atBottomCenterOf(castle).add(3, 8.1, 3), Vec3.atCenterOf(castle).add(-2, 8.5, -2), "l94_castle_great_hall");
            view(ctx, sp, server, Vec3.atBottomCenterOf(ladderFoot).add(3, 0, 6), Vec3.atCenterOf(ladderFoot).add(0, 40, 0), "l94_rope_ladder");
            // loot: a cellar's preserves, a castle coffer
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

            // 3. a bottle of Almond Milk from a milk van; Almond Water from the fountain
            BlockPos van = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(-80, G, -80, 80, G, 80)) if (L94(s).getBlockState(q).is(Level94Blocks.MILK_VAN)) return q.immutable();
                return null;
            });
            check(van != null, "no milk van");
            view(ctx, sp, server, Vec3.atBottomCenterOf(van).add(3.5, 1.5, 2.5), Vec3.atCenterOf(van), "l94_milk_van");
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
            server.runCommand("time set 14000");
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
            server.runCommand("time set 1000");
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
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "square_%02d", f)).withSize(W, H).disableCounterPrefix()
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
            // /backrooms go dreamed_hills, from the overworld; and a door placed by hand (from the creative tab) in the overworld
            server.runCommand("execute in minecraft:overworld run tp @p 0.5 -60 0.5");
            ctx.waitTicks(5);
            server.runCommand("execute as @p at @p run backrooms go dreamed_hills");
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> player(s).level().dimension()) == Level94.KEY, "/backrooms go dreamed_hills didn't go there");
            server.runCommand("execute in minecraft:overworld run tp @p 4.5 -60 0.5 180 0");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel ow = s.overworld();
                BlockPos at = new BlockPos(4, -60, -2);
                ItemStack door = new ItemStack(Level94Blocks.DOOR);
                check(door.getHoverName().getString().equals("Door to the Dreamed Hills"), "the door's name: " + door.getHoverName().getString());
                p.setItemInHand(InteractionHand.MAIN_HAND, door);
                door.useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(at.below()), Direction.UP, at.below(), false)));
                BlockState placed = ow.getBlockState(at);
                check(placed.is(Level94Blocks.DOOR), "the door didn't place from the item: " + placed);
                placed.useWithoutItem(ow, p, new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
                check(p.level().dimension() == Level94.KEY, "the placed door didn't open onto the Dreamed Hills");
                System.out.println("[l94-test] /backrooms go dreamed_hills works; a door placed by hand in the overworld opens onto the Dreamed Hills");
            });
            System.out.println("[l94-test] level 94 OK");
        }
    }

    /** A photo of a room with one of these in it: from the farthest indoor spot nearby with a clear view of it. */
    private static void room(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, net.minecraft.world.level.block.Block b, String name) {
        Vec3[] cam = server.computeOnServer(s -> {
            ServerLevel L = L94(s);
            Vec3[] best = null;
            double bestD = 0;
            int seen = 0;
            for (BlockPos q : BlockPos.betweenClosed(-130, Level94Town.GROUND - 2, -130, 130, Level94Town.GROUND + 40, 130)) {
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
        tpLook(server, "backrooms:level94", eye, at);
        ctx.waitTicks(20);
        try {
            sp.getConnection().waitForChunksRender();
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
            sp.getConnection().waitForChunksRender();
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
