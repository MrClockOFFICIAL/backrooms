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
import net.lal.backrooms.level94.MotionBlocks;
import net.lal.backrooms.level94.MotionCastle;
import net.lal.backrooms.level94.MotionPlan;
import net.lal.backrooms.level94.MotionPlan.Kind;
import net.lal.backrooms.level94.MotionPlan.Spot;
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
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Level94.noSpawns = true;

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
            MotionPlan plan = server.computeOnServer(s -> MotionPlan.of(L94(s)));
            int G = MotionPlan.GROUND;
            BlockPos castle = new BlockPos(MotionPlan.CASTLE_X, MotionCastle.TOP, MotionPlan.CASTLE_Z);
            List<Spot> houses = plan.spots.stream().filter(h -> h.kind() == Kind.HOUSE).toList();
            Spot cellar = plan.nearest(0, 400, 9, h -> h.kind() == Kind.CELLAR);
            int[] things = new int[8];
            plan.things.forEach(t -> things[t.kind()]++);
            server.runOnServer(s -> {
                ServerLevel L94 = L94(s);
                long t0 = System.nanoTime();
                for (int cx = -9; cx <= 8; cx++) for (int cz = -9; cz <= 8; cz++) L94.getChunk(cx, cz);
                System.out.printf(Locale.ROOT, "[l94-test] 324 chunks in %.1f s; the plan: %d houses, %d signs with stop on, %d no-outlet, %d curve, %d cars, %d milk vans, %d trees, %d sirens%n",
                        (System.nanoTime() - t0) / 1e9, houses.size(), things[3], things[2], things[4], things[5], things[6], things[7], things[1]);
                check(houses.size() >= 20, "only " + houses.size() + " houses in the town");
                List<Spot> homes = new java.util.ArrayList<>(plan.spots);                    // every house stands on a hill, in the town and out of it
                for (int i = -12; i < 12; i++) for (int j = -12; j < 12; j++) if (plan.cell(i, j).spot() != null) homes.add(plan.cell(i, j).spot());
                homes.removeIf(h -> h.kind() != Kind.HOUSE && h.kind() != Kind.COTTAGE);
                double least = 99;
                for (Spot h : homes) {
                    double round = 0;
                    for (int k = 0; k < 24; k++) round += plan.height((int) (h.x() + Math.cos(k * Math.PI / 12) * 28), (int) (h.z() + Math.sin(k * Math.PI / 12) * 28)) / 24;
                    check(h.hill() && h.y() - G >= 6, "a house on the flat at " + h.x() + ", " + h.z());
                    least = Math.min(least, h.y() - round);
                }
                System.out.printf(Locale.ROOT, "[l94-test] %d houses, every one on a hill; the least it stands above what's round it: %.1f%n", homes.size(), least);
                List<MotionPlan.Path> ways = new java.util.ArrayList<>(plan.paths);           // and you can walk up every path: never more than a block at a time
                for (int i = -5; i < 5; i++) for (int j = -5; j < 5; j++) ways.addAll(plan.cell(i, j).paths());
                double step = 0;
                for (MotionPlan.Path w : ways) {
                    double len = Math.hypot(w.x1() - w.x0(), w.z1() - w.z0()), was = -1;
                    int px = 0, pz = 0;
                    for (double d = len; d >= 0; d -= .1) {
                        int x = (int) Math.floor(w.x0() + (w.x1() - w.x0()) * d / len), z = (int) Math.floor(w.z0() + (w.z1() - w.z0()) * d / len);
                        if (was >= 0 && x == px && z == pz) continue;
                        double y = plan.height(x, z), up = y - was;
                        if (was >= 0 && x != px && z != pz) {                                // round the corner, whichever way is easier
                            double a = plan.height(px, z), b = plan.height(x, pz);
                            up = Math.min(Math.max(a - was, y - a), Math.max(b - was, y - b));
                        }
                        if (was >= 0) step = Math.max(step, up);
                        was = y;
                        px = x;
                        pz = z;
                    }
                }
                System.out.printf(Locale.ROOT, "[l94-test] %d paths; the highest step on any: %.2f%n", ways.size(), step);
                check(step <= 1.2, "a path too steep to walk up: a step of " + step);
                check(least >= 3, "a house that isn't on top of its hill: " + least);
                check(plan.spots.stream().filter(h -> h.kind() == Kind.TOWER || h.kind() == Kind.TREE).count() >= 3, "no water towers or trees on the hills");
                check(things[3] >= 4, "only " + things[3] + " stop signs");
                check(things[5] >= 2 && things[6] >= 1, "no cars or milk van parked");
                check(plan.sirens(0, 0, 150).size() >= 3, "only " + plan.sirens(0, 0, 150).size() + " siren poles and towers");
                check(L94.getBlockState(new BlockPos(0, G + 7, 0)).is(Level94Blocks.FOUNTAIN_SPOUT), "no fountain spout");
                check(L94.getBlockState(new BlockPos(3, G, 3)).is(Level94Blocks.ALMOND_WATER), "no Almond Water in the fountain");
                check(L94.getBlockState(MotionPlan.DOOR).is(Level94Blocks.DOOR), "no door back");
                check(L94.getBlockState(new BlockPos(-MotionPlan.SQ_X + 2, G + 3, 0)).is(Level94Blocks.BILLBOARD), "no welcome billboard");
                int road = 0, kerb = 0, soft = 0, path = 0;
                for (BlockPos q : BlockPos.betweenClosed(-100, G - 1, -100, 100, G + 32, 100)) {
                    BlockState st = L94.getBlockState(q);
                    if (st.is(MotionBlocks.ROAD)) road++;
                    if (st.is(MotionBlocks.KERB)) kerb++;
                    if (st.is(MotionBlocks.PATH)) path++;
                    if (st.is(MotionBlocks.TURF) && st.getValue(MotionBlocks.Layer.LAYERS) < 8) soft++;
                }
                System.out.printf(Locale.ROOT, "[l94-test] within 100 of the square: %d road, %d kerb, %d part layers of turf, %d path%n", road, kerb, soft, path);
                check(road > 2000 && kerb > 400 && soft > 5000 && path > 30, "the roads or hills are missing");
            });
            // round the town by air, for a clip
            ctx.runOnClient(c -> c.options.renderDistance().set(10));
            for (int f = 0; f < 40; f++) {
                double a = f / 40.0 * Math.PI * 2;
                tpLook(server, "backrooms:level94", new Vec3(Math.sin(a) * 95, G + 55, Math.cos(a) * 95), new Vec3(0, G + 10, 0));
                ctx.waitTicks(3);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "fly_%02d", f)).withSize(W, H).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/l94")));
            }

            // 2a. it never ends
            server.runOnServer(s -> {
                for (int k = 1; k <= 3; k++) {
                    int x = k * 5000, z = -k * 7000;
                    int y = Level94.surface(L94(s), x, z);
                    check(y >= G - 4 && !L94(s).getBlockState(new BlockPos(x, y - 1, z)).isAir(), "nothing out at " + x + ", " + z);
                }
            });

            // 2b. the insides: rooms and fixtures in the houses, a cellar in a hill, the castle's rooms
            server.runOnServer(s -> {
                ServerLevel LL = L94(s);
                int hc = Math.min(20, houses.size());
                int[] n = new int[8];
                for (Spot h : houses.subList(0, hc))
                    for (BlockPos q : BlockPos.betweenClosed(h.x() - 14, h.y() - 3, h.z() - 14, h.x() + 14, h.y() + 14, h.z() + 14)) {
                        BlockState st = LL.getBlockState(q);
                        if (st.is(Level94Blocks.STOVE)) n[0]++;
                        if (st.is(Level94Blocks.FIREPLACE)) n[1]++;
                        if (st.is(Level94Blocks.BED)) n[2]++;
                        if (st.is(Level94Blocks.BATHTUB)) n[3]++;
                        if (st.is(Level94Blocks.CUPBOARD) || st.is(Level94Blocks.DRESSER)) n[4]++;
                        if (st.is(net.minecraft.world.level.block.Blocks.LADDER)) n[5]++;
                        if (st.is(Level94Blocks.PICKET_FENCE)) n[6]++;
                    }
                System.out.printf(Locale.ROOT, "[l94-test] %d houses' insides: %d ranges, %d fireplaces, %d beds, %d tubs, %d hutches/dressers, %d ladder rungs; %d pickets round the yards%n",
                        hc, n[0], n[1], n[2], n[3], n[4], n[5], n[6]);
                // (some houses are empty or odd, on purpose; only some have a bathroom)
                check(n[0] >= hc / 2 && n[1] >= hc / 2 && n[2] >= hc / 2 && n[3] >= hc / 5 && n[4] >= hc && n[5] >= 5 * hc && n[6] >= 20 * hc, "houses' insides or yards missing");
                check(cellar != null, "no cellar in the hills");
                int shelves = 0;
                for (BlockPos q : BlockPos.betweenClosed(cellar.x() - 9, cellar.y() - 7, cellar.z() - 9, cellar.x() + 9, cellar.y() - 2, cellar.z() + 9)) if (LL.getBlockState(q).is(Level94Blocks.PRESERVES_SHELF)) shelves++;
                check(shelves >= 2, "no preserves in the cellar");
                BlockPos c = castle;
                check(LL.getBlockState(c.offset(0, 1, -11)).is(Level94Blocks.THRONE), "no throne in the castle");
                check(LL.getBlockState(c.offset(4, 0, -7)).is(Level94Blocks.CANDY_PILLAR), "no striped pillars");
                check(LL.getBlockState(c.offset(3, -1, 0)).is(MotionBlocks.CHECK_BLUE) || LL.getBlockState(c.offset(3, -1, 0)).is(MotionBlocks.CHECK_BLACK), "no checkered floor");
                int coffers = 0;
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-10, 0, -14), c.offset(10, 16, 6))) if (LL.getBlockState(q).is(Level94Blocks.COFFER)) coffers++;
                check(coffers >= 2, "no coffers in the castle");
            });
            // loot: a castle coffer
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                ServerLevel LL = L94(s);
                BlockPos c = castle;
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-10, 0, -14), c.offset(10, 16, 6)))
                    if (LL.getBlockState(q).is(Level94Blocks.COFFER)) {
                        LL.getBlockState(q).useWithoutItem(LL, p, new BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false));
                        check(LL.getBlockState(q).getValue(net.lal.backrooms.level94.LootFixtureBlock.OPENED), "the coffer didn't open");
                        break;
                    }
                check(p.getInventory().countItem(net.lal.backrooms.level94.Level94Items.POCKET_SUNBEAM) >= 1, "no Pocket Sunbeam from the coffer");
                check(p.getInventory().countItem(net.lal.backrooms.level94.Level94Items.TIN_WHISTLE) >= 1, "no Tin Whistle from the coffer");
            });

            // 3. a bottle of Almond Milk from the milk van by the plaza; Almond Water from the fountain
            MotionPlan.Thing vt = plan.things.stream().filter(t -> t.kind() == 6).min(java.util.Comparator.comparingDouble(t -> Math.hypot(t.x(), t.z()))).orElseThrow();
            BlockPos van = new BlockPos(vt.x(), G, vt.z());
            check(server.computeOnServer(s -> L94(s).getBlockState(van).is(Level94Blocks.MILK_VAN)), "no milk van at " + van);
            view(ctx, sp, server, Vec3.atBottomCenterOf(van).add(4.5, 1.5, 4.5), Vec3.atCenterOf(van).add(0, 0, 2), "motion_milk_van");
            MotionPlan.Thing ct = plan.things.stream().filter(t -> t.kind() == 5).min(java.util.Comparator.comparingDouble(t -> Math.hypot(t.x(), t.z()))).orElseThrow();
            BlockPos car = new BlockPos(ct.x(), G, ct.z());
            view(ctx, sp, server, Vec3.atBottomCenterOf(car).add(6, 1, 4), Vec3.atCenterOf(car).add(0, 0, 0), "motion_parked_car");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                L94(s).getBlockState(van).useWithoutItem(L94(s), p, new BlockHitResult(Vec3.atCenterOf(van), Direction.UP, van, false));
                check(p.getInventory().countItem(SanityItems.ALMOND_MILK) == 1, "no Almond Milk from the van");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
                BlockPos pool = new BlockPos(3, G, 3);
                L94(s).getBlockState(pool).useItemOn(p.getMainHandItem(), L94(s), p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pool), Direction.UP, pool, false));
                check(p.getInventory().countItem(SanityItems.ALMOND_WATER) >= 1, "no Almond Water from the fountain");
            });

            // 5. night: the Animations come out, and chase you once they see you
            server.runCommand("execute in backrooms:level94 run time set 14000");
            ctx.waitTicks(5);
            server.runOnServer(s -> check(Level94.isNight(L94(s)), "not night"));
            server.runCommand("gamemode survival @a");
            server.runCommand("effect give @p night_vision 99999 0 true");
            server.runCommand("execute in backrooms:level94 run tp @p 6.5 " + G + " 30.5 180 0");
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
            server.runCommand("execute in backrooms:level94 run tp @p 6.5 " + G + " 30.5 180 0");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                for (int v = 0; v < 5; v++) {
                    AnimationEntity a = Level94Entities.ANIMATION.create(L94(s), EntitySpawnReason.COMMAND);
                    a.snapTo(2.5 + v * 2, G, 24.5, 0, 0);
                    a.setVariant(v);
                    a.setNoAi(true);
                    L94(s).addFreshEntity(a);
                }
            });
            ctx.waitTicks(20);
            shot(ctx, sp, "l94_animations_lineup");
            server.runOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).forEach(a -> a.discard()));
            // one sees you, and comes at you: filmed
            server.runCommand("execute in backrooms:level94 run tp @p 6.5 " + G + " 30.5 180 6");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                AnimationEntity a = Level94Entities.ANIMATION.create(L94(s), EntitySpawnReason.COMMAND);
                a.snapTo(6.5, G, 9.5, 0, 0);
                a.setVariant(0);
                L94(s).addFreshEntity(a);
            });
            // it stands and stares first, then comes closer, stares again, and only after the third time does it run
            boolean chased = false, watched = false;
            int most = 0, shots = 0;
            double first = -1, nearestStare = 99;
            for (int f = 0; f < 420 && !chased; f++) {
                ctx.waitTicks(4);
                server.runCommand("effect give @p resistance 5 4 true");
                double[] q = server.computeOnServer(s -> L94(s).getEntitiesOfClass(AnimationEntity.class, new AABB(BlockPos.ZERO).inflate(300)).stream()
                        .map(a -> new double[]{a.distanceTo(player(s)), a.isWatching() ? 1 : 0, a.isChasing() ? 1 : 0, a.stares()}).findFirst().orElse(null));
                check(q != null, "the Animation has gone");
                if (first < 0 && q[1] > 0) first = q[0];
                watched |= q[1] > 0;
                if (q[1] > 0) nearestStare = Math.min(nearestStare, q[0]);
                most = Math.max(most, (int) q[3]);
                chased = q[2] > 0;
                if (chased) check(most >= AnimationEntity.STARES, "it ran at you after only " + most + " stares");
                if (f % 25 == 0 || chased) ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "stalk_%02d", shots++)).withSize(W, H).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/l94")));
            }
            for (int f = 0; f < 14; f++) {
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "chase_%02d", f)).withSize(W, H).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/l94")));
            }
            System.out.printf(Locale.ROOT, "[l94-test] the Animation stared first from %.1f blocks, and nearest from %.1f, %d times before it ran%n", first, nearestStare, most);
            check(watched, "the Animation didn't stop to stare");
            check(nearestStare < first - 5, "it never came closer to stare");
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
                BlockPos door = MotionPlan.DOOR;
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

    private static void view(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Vec3 eye, Vec3 at, String name) {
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
