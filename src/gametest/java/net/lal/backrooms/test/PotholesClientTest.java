package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.potholes.PotholesData;
import net.lal.backrooms.potholes.PotholesGenerator;
import net.lal.backrooms.potholes.PotholesGenerator.Obelisk;
import net.lal.backrooms.potholes.PotholesGenerator.Plan;
import net.lal.backrooms.potholes.PotholesGenerator.Pothole;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Potholes: plans (pillars four square about every twenty blocks, lots of potholes of every
 * size and depth, obelisks of every height and width with about one in ten hollow), then the real
 * thing, entered by using a Potholes Generator: the roof fifty up, the pillars to the roof, the
 * holes dug, a hollow obelisk you can walk into, the manholes in and out, and photos.
 */
public class PotholesClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 401;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        checkPlans();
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
            System.out.printf(Locale.ROOT, "[potholes] built in %.1f s%n", (System.nanoTime() - t0) / 1e9);
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            // the plan it built, again (same index, so the same place), for reference: the world is checked against it
            int[] where = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                PotholesData d = PotholesData.get(s.overworld());
                return new int[]{d.count(), d.containing(p.blockPosition()), p.getBlockX(), p.getBlockY(), p.getBlockZ(),
                        s.overworld().getBlockState(gen).is(BackroomsMod.POTHOLES_MANHOLE) ? 1 : 0};
            });
            System.out.printf(Locale.ROOT, "[potholes] %d Potholes; the player is in number %d at %d %d %d; the generator became a manhole: %s%n",
                    where[0], where[1], where[2], where[3], where[4], where[5] == 1);
            check(where[0] == 1 && where[1] == 0, "the player wasn't taken into the Potholes");
            check(where[5] == 1, "the generator didn't become a manhole");
            BlockPos origin = PotholesGenerator.originOf(0);
            int F = origin.getY();

            // the world: roof fifty up, pillars to it, holes dug, lamps lit
            int[] world = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                int roof = 0, open = 0, pillarCols = 0, pillarFull = 0, holes = 0, deepest = 0, water = 0, lamps = 0, obel = 0;
                for (int x = 2; x < PotholesGenerator.SIZE - 2; x += 1)
                    for (int z = 2; z < PotholesGenerator.SIZE - 2; z += 1) {
                        BlockPos c = origin.offset(x, 0, z);
                        BlockState r = lv.getBlockState(c.above(PotholesGenerator.HEADROOM + 1));
                        if (r.is(BackroomsMod.POTHOLES_ROOF) || r.is(BackroomsMod.POTHOLES_LAMP)) roof++;
                        if (r.is(BackroomsMod.POTHOLES_LAMP)) lamps++;
                        BlockState mid = lv.getBlockState(c.above(30));
                        if (mid.isAir() && lv.getBlockState(c.above(PotholesGenerator.HEADROOM)).isAir()) open++;
                        if (lv.getBlockState(c.above(1)).is(BackroomsMod.POTHOLES_PILLAR)) {
                            pillarCols++;
                            if (lv.getBlockState(c.above(PotholesGenerator.HEADROOM)).is(BackroomsMod.POTHOLES_PILLAR)) pillarFull++;
                        }
                        if (lv.getBlockState(c.above(1)).is(BackroomsMod.POTHOLES_OBELISK)) obel++;
                        if (lv.getBlockState(c).isAir() || lv.getBlockState(c).is(Blocks.WATER)) {
                            holes++;
                            int d = 0;
                            while (d < 30 && (lv.getBlockState(c.below(d)).isAir() || lv.getBlockState(c.below(d)).is(Blocks.WATER))) {
                                if (lv.getBlockState(c.below(d)).is(Blocks.WATER)) water++;
                                d++;
                            }
                            deepest = Math.max(deepest, d);
                        }
                    }
                return new int[]{roof, open, pillarCols, pillarFull, holes, deepest, water, lamps, obel};
            });
            System.out.printf(Locale.ROOT, "[potholes] roof over %d columns (%d lamps in it); %d open floor to roof; pillar columns %d (%d reach the roof); "
                            + "obelisk columns %d; dug-out columns %d, deepest %d; water blocks %d%n",
                    world[0], world[7], world[1], world[2], world[3], world[8], world[4], world[5], world[6]);
            int inner = (PotholesGenerator.SIZE - 4) * (PotholesGenerator.SIZE - 4);
            check(world[0] == inner, "the roof isn't whole");
            check(world[2] > 60 * PotholesGenerator.PILLAR * PotholesGenerator.PILLAR && world[3] == world[2], "the pillars don't reach the roof");
            check(world[4] > 2500 && world[5] >= 10, "not enough potholes, or not deep");
            check(world[6] > 50, "no water in the potholes");
            check(world[7] >= 100, "too few lamps");
            int posts = server.computeOnServer(s -> {
                int n = 0;
                for (int[] l : PotholesGenerator.lastBuilt.posts) if (s.overworld().getBlockState(origin.offset(l[0], l[2] + 1, l[1])).is(BackroomsMod.POTHOLES_LAMP)) n++;
                return n;
            });
            System.out.println("[potholes] street lamps: " + posts);
            check(posts >= 30, "too few street lamps");

            // a hollow obelisk: walk in through its doorway, and find the ladder and a supply box inside
            Plan plan = PotholesGenerator.lastBuilt;
            check(plan != null && plan.origin.equals(origin), "no plan for the Potholes built");
            Obelisk hollow = plan.obelisks.stream().filter(Obelisk::interior).findFirst().orElse(null);
            check(hollow != null, "no hollow obelisk in the world");
            int[] inside = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                int ladders = 0, boxes = 0, lampsIn = 0;
                for (int x = hollow.x0(); x < hollow.x0() + hollow.w(); x++)
                    for (int z = hollow.z0(); z < hollow.z0() + hollow.d(); z++)
                        for (int k = 1; k <= hollow.h(); k++) {
                            BlockState b = lv.getBlockState(origin.offset(x, k, z));
                            if (b.is(BackroomsMod.POTHOLES_LADDER)) ladders++;
                            if (b.is(BackroomsMod.SUPPLY_BOX)) boxes++;
                            if (b.is(BackroomsMod.POTHOLES_LAMP)) lampsIn++;
                        }
                return new int[]{ladders, boxes, lampsIn};
            });
            BlockPos door = doorOf(hollow, origin);
            BlockPos within = origin.offset(hollow.x0() + hollow.w() / 2, 1, hollow.z0() + hollow.d() / 2);
            boolean walksIn = server.computeOnServer(s -> walk(s.overworld(), door.relative(hollow.door(), 2), within, 12));
            System.out.printf(Locale.ROOT, "[potholes] hollow obelisk %s: %d ladder blocks, %d supply boxes, %d lamps inside; walk in from outside: %s%n",
                    hollow, inside[0], inside[1], inside[2], walksIn);
            check(walksIn, "can't walk into the hollow obelisk");
            check(inside[0] >= 6 && inside[1] >= 1 && inside[2] >= 1, "the hollow obelisk is bare");

            // the strange rooms: every hollow obelisk has some, and a shrine with a reliquary at the top
            java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
            for (int[] rm : plan.rooms) kinds.merge(PotholesGenerator.ROOM_NAMES[rm[3]], 1, Integer::sum);
            int[] strange = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                int rel = 0, glyphs = 0, embers = 0;
                for (Obelisk o : plan.obelisks) {
                    if (!o.interior()) continue;
                    for (BlockPos q : BlockPos.betweenClosed(origin.offset(o.x0(), 1, o.z0()), origin.offset(o.x0() + o.w() - 1, o.h(), o.z0() + o.d() - 1))) {
                        BlockState b = lv.getBlockState(q);
                        if (b.is(BackroomsMod.OBELISK_RELIQUARY)) rel++;
                        if (b.is(BackroomsMod.OBELISK_GLYPH)) glyphs++;
                        if (b.is(BackroomsMod.OBELISK_EMBER)) embers++;
                    }
                }
                return new int[]{rel, glyphs, embers};
            });
            long hollows = plan.obelisks.stream().filter(Obelisk::interior).count();
            System.out.printf(Locale.ROOT, "[potholes] %d hollow obelisks, %d rooms: %s; %d reliquaries, %d glyphs, %d embers%n",
                    hollows, plan.rooms.size(), kinds, strange[0], strange[1], strange[2]);
            check(strange[0] >= hollows && strange[1] >= hollows * 6 && strange[2] >= hollows, "the obelisks' rooms aren't strange enough");
            check(kinds.getOrDefault("shrine", 0) >= hollows, "a hollow obelisk has no shrine");

            // open a reliquary: one or two relics come out; and each relic does its thing
            BlockPos rq = server.computeOnServer(s -> {
                for (int[] rm : plan.rooms) {
                    if (rm[3] != PotholesGenerator.ROOM_SHRINE) continue;
                    BlockPos q = origin.offset(rm[0], rm[1] + 1, rm[2]);
                    if (s.overworld().getBlockState(q).is(BackroomsMod.OBELISK_RELIQUARY)) return q;
                }
                return null;
            });
            check(rq != null, "no reliquary on a shrine's pedestal");
            String relics = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                lv.getBlockState(rq).useWithoutItem(lv, p, new BlockHitResult(Vec3.atCenterOf(rq), Direction.UP, rq, false));
                StringBuilder sb = new StringBuilder();
                for (var e : lv.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(rq).inflate(2))) {
                    check(net.lal.backrooms.potholes.ObeliskItems.ALL.contains(e.getItem().getItem()), "a reliquary gave " + e.getItem());
                    sb.append(e.getItem().getCount()).append(' ').append(e.getItem().getHoverName().getString()).append("; ");
                    e.discard();
                }
                check(lv.getBlockState(rq).getValue(net.lal.backrooms.potholes.ReliquaryBlock.OPEN), "the reliquary didn't open");
                return sb.toString();
            });
            System.out.println("[potholes] a reliquary held: " + relics);
            check(!relics.isEmpty(), "the reliquary was empty");
            String[] uses = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                var items = net.lal.backrooms.potholes.ObeliskItems.class;
                String[] out = new String[5];
                p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                // the shard: says which way the exit is
                BlockPos exit = PotholesData.get(lv).spawn(0).offset(2, 0, 0);
                out[0] = net.lal.backrooms.potholes.ObeliskItems.describe(p.blockPosition(), exit);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.lal.backrooms.potholes.ObeliskItems.WAYFINDING_SHARD));
                p.getMainHandItem().use(lv, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                // the humming stone: a pig nearby starts to glow
                var pig = net.minecraft.world.entity.EntityTypes.PIG.create(lv, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                pig.snapTo(p.getX() + 5, p.getY(), p.getZ(), 0, 0);
                lv.addFreshEntity(pig);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.lal.backrooms.potholes.ObeliskItems.HUMMING_STONE));
                p.getMainHandItem().use(lv, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                out[1] = "pig glowing " + pig.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING) + ", on cooldown " + p.getCooldowns().isOnCooldown(p.getMainHandItem());
                check(pig.hasEffect(net.minecraft.world.effect.MobEffects.GLOWING), "the humming stone didn't light up the pig");
                pig.discard();
                // the vial: sanity, night vision, no darkness
                Sanity.set(p, 40);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, 200));
                new net.minecraft.world.item.ItemStack(net.lal.backrooms.potholes.ObeliskItems.STILLWATER_VIAL).finishUsingItem(lv, p);
                out[2] = "sanity 40 -> " + Sanity.get(p) + ", night vision " + p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)
                        + ", darkness " + p.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS);
                check(Sanity.get(p) >= 64 && p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION) && !p.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS), "the vial didn't work");
                // the feather: slow falling
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.lal.backrooms.potholes.ObeliskItems.HOLLOW_FEATHER));
                p.getMainHandItem().use(lv, p, net.minecraft.world.InteractionHand.MAIN_HAND);
                out[3] = "slow falling " + p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING);
                check(p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING), "the feather didn't work");
                // the ember: set on the floor beside you, it glows
                BlockPos floor = p.blockPosition().below().relative(Direction.WEST, 2);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.lal.backrooms.potholes.ObeliskItems.SODIUM_EMBER, 3));
                p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
                out[4] = "ember placed " + lv.getBlockState(floor.above()).is(BackroomsMod.OBELISK_EMBER) + ", light " + BackroomsMod.OBELISK_EMBER.defaultBlockState().getLightEmission()
                        + ", " + p.getMainHandItem().getCount() + " left";
                check(lv.getBlockState(floor.above()).is(BackroomsMod.OBELISK_EMBER) && p.getMainHandItem().getCount() == 2, "the ember didn't go down");
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                p.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                return out;
            });
            System.out.println("[potholes] relics: shard -> the way out is " + uses[0] + "; stone -> " + uses[1] + "; vial -> " + uses[2]
                    + "; feather -> " + uses[3] + "; ember -> " + uses[4]);

            // sanity knows where you are
            String place = server.computeOnServer(s -> Sanity.place(s.overworld(), s.getPlayerList().getPlayers().getFirst()).name());
            System.out.println("[potholes] sanity place: " + place);
            check(place.equals("POTHOLES"), "sanity doesn't know the Potholes: " + place);

            // photos (with the view reaching right across the lot)
            server.runCommand("gamemode spectator @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            BlockPos sp0 = origin.offset(PotholesGenerator.SIZE / 2, 1, PotholesGenerator.SIZE / 2);
            look(ctx, server, sp0.getX() + 0.5, sp0.getY(), sp0.getZ() + 0.5, Vec3.atCenterOf(sp0.offset(30, 4, 12)));
            snap(ctx, sp, "potholes_arrival");
            server.runCommand("effect give @p minecraft:night_vision infinite 0 true");
            look(ctx, server, sp0.getX() + 0.5, sp0.getY(), sp0.getZ() + 0.5, Vec3.atCenterOf(sp0.offset(30, 4, 12)));
            snap(ctx, sp, "potholes_arrival_lit");
            // the biggest hole, from its rim
            Pothole big = plan.potholes.stream().max(java.util.Comparator.comparingDouble(h -> h.r() * h.depth())).orElse(null);
            if (big != null) {
                Vec3 c = Vec3.atCenterOf(origin.offset(big.x(), -big.depth() + 1, big.z()));
                // from the rim, on the side toward the middle of the lot (always inside the walls)
                double ax = PotholesGenerator.SIZE / 2.0 - big.x(), az = PotholesGenerator.SIZE / 2.0 - big.z(), al = Math.max(1, Math.hypot(ax, az));
                double back = big.r() * 1.4 + 2;
                look(ctx, server, origin.getX() + big.x() + 0.5 + ax / al * back, F + 4, origin.getZ() + big.z() + 0.5 + az / al * back, c);
                snap(ctx, sp, "potholes_crater");
                look(ctx, server, origin.getX() + big.x() + 0.5, F + 14, origin.getZ() + big.z() + 0.5 - 1, c);
                snap(ctx, sp, "potholes_crater_above");
            }
            // obelisks and pillars, across the lot
            look(ctx, server, origin.getX() + 6.5, F + 6, origin.getZ() + 6.5, Vec3.atCenterOf(origin.offset(100, 14, 100)));
            snap(ctx, sp, "potholes_across");
            look(ctx, server, sp0.getX() + 0.5, F + 2, sp0.getZ() + 0.5, Vec3.atCenterOf(sp0.offset(0, 50, 20)));
            snap(ctx, sp, "potholes_roof");
            Obelisk tallest = plan.obelisks.stream().filter(o -> !o.interior()).max(java.util.Comparator.comparingInt(Obelisk::h)).orElseThrow();
            BlockPos tall = origin.offset(tallest.x0(), 0, tallest.z0());
            System.out.printf(Locale.ROOT, "[potholes] tallest obelisk %s; biggest pothole %.1f across x %d deep, water %d%n",
                    tallest, big.r() * 2, big.depth(), big.water());
            if (tall != null) {
                look(ctx, server, tall.getX() - 14.5, F + 2, tall.getZ() - 10.5, Vec3.atCenterOf(tall.above(18)));
                snap(ctx, sp, "potholes_obelisk_tall");
            }
            BlockPos out = door.relative(hollow.door(), 5);
            look(ctx, server, out.getX() + 0.5, F + 1, out.getZ() + 0.5, Vec3.atCenterOf(door.above(4)));
            snap(ctx, sp, "potholes_obelisk_door");
            look(ctx, server, within.getX() + 0.5 - hollow.door().getStepX() * 0.0, within.getY(), within.getZ() + 0.5, Vec3.atCenterOf(within.relative(hollow.door().getOpposite(), 2).above(3)));
            snap(ctx, sp, "potholes_obelisk_inside");
            BlockPos rung = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(origin.offset(hollow.x0(), 1, hollow.z0()), origin.offset(hollow.x0() + hollow.w(), 3, hollow.z0() + hollow.d())))
                    if (s.overworld().getBlockState(q).is(BackroomsMod.POTHOLES_LADDER)) return q.immutable();
                return null;
            });
            if (rung != null) {
                Direction face = server.computeOnServer(s -> s.overworld().getBlockState(rung).getValue(net.minecraft.world.level.block.LadderBlock.FACING));
                // from the side, a block and a half off, so the rails, brackets and round rungs show
                BlockPos eye = server.computeOnServer(s -> {
                    for (Direction side : new Direction[]{face.getClockWise(), face.getCounterClockWise()}) {
                        BlockPos q = rung.relative(face, 1).relative(side, 1);
                        if (passable(s.overworld(), q) && passable(s.overworld(), q.above())) return q;
                    }
                    return rung.relative(face, 2);
                });
                look(ctx, server, eye.getX() + 0.5 - face.getStepX() * 0.3, rung.getY() - 0.6, eye.getZ() + 0.5 - face.getStepZ() * 0.3,
                        Vec3.atCenterOf(rung).add(0, 1.2, 0).add(Vec3.atLowerCornerOf(face.getOpposite().getUnitVec3i()).scale(0.3)));
                snap(ctx, sp, "potholes_metal_ladder");
            }
            // one of each kind of strange room
            java.util.Set<Integer> shot = new java.util.HashSet<>();
            for (int[] rm : plan.rooms) {
                if (rm[3] == PotholesGenerator.ROOM_ENTRY || !shot.add(rm[3])) continue;
                Obelisk o = plan.obelisks.stream().filter(q -> q.interior() && rm[0] >= q.x0() && rm[0] < q.x0() + q.w() && rm[2] >= q.z0() && rm[2] < q.z0() + q.d()).findFirst().orElseThrow();
                // stand in a corner of the room by the doorway's side, looking across and a little up
                Direction in = o.door().getOpposite();
                int ix0 = o.x0() + 2, iz0 = o.z0() + 2, ix1 = o.x0() + o.w() - 3, iz1 = o.z0() + o.d() - 3;
                int cx = in.getStepX() > 0 ? ix0 : in.getStepX() < 0 ? ix1 : (rm[0] == ix0 ? ix1 : ix0);
                int cz = in.getStepZ() > 0 ? iz0 : in.getStepZ() < 0 ? iz1 : iz0;
                BlockPos cam = origin.offset(cx, rm[1], cz);
                double up = rm[3] == PotholesGenerator.ROOM_INVERTED ? 3.5 : 1.6;
                look(ctx, server, cam.getX() + 0.5, cam.getY(), cam.getZ() + 0.5, new Vec3(origin.getX() + rm[0] + 0.5 + in.getStepX() * 1.5, rm[1] + origin.getY() + up, origin.getZ() + rm[2] + 0.5 + in.getStepZ() * 1.5));
                snap(ctx, sp, "potholes_room_" + PotholesGenerator.ROOM_NAMES[rm[3]]);
            }
            ctx.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });

            // and out again by the manhole, and back down by the one left where the generator was
            server.runCommand("gamemode creative @p");
            int[] trip = server.computeOnServer(s -> {
                ServerLevel lv = s.overworld();
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                PotholesData d = PotholesData.get(lv);
                BlockPos exit = d.spawn(0).offset(2, 0, 0);
                lv.getBlockState(exit).useWithoutItem(lv, p, new BlockHitResult(Vec3.atCenterOf(exit), Direction.UP, exit, false));
                int back = p.blockPosition().distManhattan(gen);
                lv.getBlockState(gen).useWithoutItem(lv, p, new BlockHitResult(Vec3.atCenterOf(gen), Direction.UP, gen, false));
                int down = d.containing(p.blockPosition());
                return new int[]{back, down};
            });
            System.out.printf(Locale.ROOT, "[potholes] out by the manhole: %d blocks from where the generator was; back down by that one: in number %d%n", trip[0], trip[1]);
            check(trip[0] <= 1, "the manhole out didn't lead back");
            check(trip[1] == 0, "the manhole in didn't lead back down");
            System.out.println("[potholes] done");
        }
    }

    // ---------------------------------------------------------------- plans

    private static void checkPlans() {
        int n = 20, hollow = 0, obelisks = 0, holes = 0, wet = 0, minW = 99, maxW = 0, minH = 99, maxH = 0, deep = 0, wide = 0;
        java.util.Set<Integer> depths = new java.util.TreeSet<>();
        double spacing = 0;
        int pairs = 0, pillars = 0;
        for (int seed = 0; seed < n; seed++) {
            Plan P = PotholesGenerator.plan(RandomSource.create(500 + seed), new BlockPos(0, 120, 0));
            pillars += P.pillars.size();
            for (int[] a : P.pillars) {
                double best = 1e9;
                for (int[] b : P.pillars) if (a != b) best = Math.min(best, Math.hypot(a[0] - b[0], a[1] - b[1]));
                spacing += best;
                pairs++;
            }
            for (Obelisk o : P.obelisks) {
                obelisks++;
                if (o.interior()) hollow++;
                minW = Math.min(minW, Math.min(o.w(), o.d()));
                maxW = Math.max(maxW, Math.max(o.w(), o.d()));
                minH = Math.min(minH, o.h());
                maxH = Math.max(maxH, o.h());
            }
            for (Pothole h : P.potholes) {
                holes++;
                depths.add(h.depth());
                if (h.water() > 0) wet++;
                if (h.depth() >= 10) deep++;
                if (h.r() >= 6) wide++;
            }
            if (seed == 0) writePlan(P, Path.of("screenshots", "400_potholes_plan.png"));
        }
        System.out.printf(Locale.ROOT, "[potholes] %d plans: %.1f pillars each, %.1f blocks apart on average (nearest neighbour); %.1f obelisks each, "
                        + "%d of %d hollow (%.0f%%), %d-%d wide, %d-%d high; %.1f potholes each, depths %s, %d at least 10 deep, %d at least 12 across, %d with water%n",
                n, pillars / (double) n, spacing / pairs, obelisks / (double) n, hollow, obelisks, 100.0 * hollow / obelisks, minW, maxW, minH, maxH,
                holes / (double) n, depths, deep, wide, wet);
        check(spacing / pairs > 16 && spacing / pairs < 24, "pillars aren't about 20 apart");
        check(pillars / n >= 70, "too few pillars");
        check(hollow * 100 >= obelisks * 6 && hollow * 100 <= obelisks * 16, "about one obelisk in ten should be hollow");
        check(minW <= 2 && maxW >= 7 && minH <= 8 && maxH >= 40, "obelisks don't vary enough");
        check(holes / n >= 150 && depths.size() >= 10 && deep >= n * 3 && wide >= n * 3 && wet > n * 10, "potholes don't vary enough");
    }

    private static void writePlan(Plan P, Path file) {
        int S = PotholesGenerator.SIZE, k = 4;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(S * k, S * k, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int rgb;
                if (P.occ[x][z] == 3) rgb = 0x202020;
                else if (P.occ[x][z] == 1) rgb = 0xb8b4aa;
                else if (P.occ[x][z] == 2) rgb = 0x6a2a8a;
                else if (P.hole[x][z] > 0) {
                    int d = P.hole[x][z];
                    rgb = P.water[x][z] > 0 && d > P.water[x][z] ? 0x2a5a7a : (Math.max(0, 120 - d * 8) * 0x010101);
                } else {
                    var b = P.surface[x][z];
                    rgb = b == BackroomsMod.POTHOLES_CONCRETE || b == BackroomsMod.POTHOLES_CONCRETE_CRACKED || b == BackroomsMod.POTHOLES_CONCRETE_STAINED ? 0x9a978f
                            : b == BackroomsMod.POTHOLES_ASPHALT_LINE ? 0xc8a440 : b == BackroomsMod.POTHOLES_ASPHALT_WORN ? 0x6a6864 : 0x45454a;
                }
                for (int a = 0; a < k; a++) for (int c = 0; c < k; c++) img.setRGB(x * k + a, z * k + c, rgb);
            }
        for (Obelisk o : P.obelisks)
            if (o.interior())
                for (int x = o.x0(); x < o.x0() + o.w(); x++) for (int a = 0; a < k; a++) img.setRGB(x * k + a, o.z0() * k, 0xffd040);
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            javax.imageio.ImageIO.write(img, "png", file.toFile());
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    // ---------------------------------------------------------------- reading the world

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

    /** Walks like a player from {@code start} toward {@code goal}: along, and down drops of up to three. */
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
                else if (standable(lv, n.above()) && passable(lv, p.above(2))) to = n.above();      // a block up (onto the plinth)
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
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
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
