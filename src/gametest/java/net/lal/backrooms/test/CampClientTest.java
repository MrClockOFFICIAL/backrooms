package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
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
import net.lal.backrooms.camp.CampBlocks;
import net.lal.backrooms.camp.CampBlocks.Mat;
import net.lal.backrooms.camp.CampGear;
import net.lal.backrooms.camp.CampItems;
import net.lal.backrooms.camp.CampThrown;
import net.lal.backrooms.camp.Camps;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Builder;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The camps: the building blocks (all four shapes of all eight materials, and that they break and drop);
 * every kind of camp, built on a stage and found for real in Level 0, the Parking Lot and the Fisher Mill
 * (photographed); rope across a room and down from a ceiling (and climbing it); tripwires (and cans);
 * nails; the sleeping bag (spawn, sanity, waking alone, waking to company); the stash; the slingshot, a
 * bottle bomb, a road flare; the headlamp; the lights; warmth by a stove; the items in hand.
 */
public class CampClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;
    /** The stage: an enclosed backrooms room, high over the overworld. */
    private static final int X0 = 10000, Y0 = 200, Z0 = 10000, IW = 17, ID = 15, IH = 6;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Level1.noEvents = true;
        Level1.noSmilers = true;
        Level1.noWorkers = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule sendCommandFeedback false");
            server.runCommand("gamerule commandBlockOutput false");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("time set midnight");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p saturation 99999 5 true");
            server.runCommand("gamemode creative @p");

            // ---- 1. the building blocks: every shape of every material, on show
            stage(server, true);
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                Mat[] ms = Mat.values();
                for (int i = 0; i < ms.length; i++) {
                    int x = X0 + 1 + i * 2;
                    L.setBlockAndUpdate(new BlockPos(x, Y0, Z0 + 3), CampBlocks.full(ms[i]).defaultBlockState());
                    L.setBlockAndUpdate(new BlockPos(x, Y0 + 1, Z0 + 3), CampBlocks.slab(ms[i]).defaultBlockState());
                    L.setBlockAndUpdate(new BlockPos(x, Y0, Z0 + 5), CampBlocks.vertical(ms[i]).defaultBlockState().setValue(CampBlocks.VerticalSlab.FACING, Direction.NORTH));
                    L.setBlockAndUpdate(new BlockPos(x, Y0, Z0 + 7), CampBlocks.thin(ms[i]).defaultBlockState());
                    L.setBlockAndUpdate(new BlockPos(x, Y0 + 1, Z0 + 1), CampBlocks.thin(ms[i]).defaultBlockState().setValue(CampBlocks.ThinSlab.FACING, Direction.NORTH));
                }
                // the tent pieces: a little slope, a ridge, poles
                L.setBlockAndUpdate(new BlockPos(X0 + 2, Y0, Z0 + 10), CampBlocks.CLOTH_SLOPE.defaultBlockState().setValue(CampBlocks.Slope.FACING, Direction.EAST));
                L.setBlockAndUpdate(new BlockPos(X0 + 3, Y0 + 1, Z0 + 10), CampBlocks.CLOTH_RIDGE.defaultBlockState().setValue(CampBlocks.Ridge.AXIS, Direction.Axis.Z));
                L.setBlockAndUpdate(new BlockPos(X0 + 4, Y0, Z0 + 10), CampBlocks.CLOTH_SLOPE.defaultBlockState().setValue(CampBlocks.Slope.FACING, Direction.WEST));
                L.setBlockAndUpdate(new BlockPos(X0 + 6, Y0, Z0 + 10), CampBlocks.TARP_SLOPE.defaultBlockState().setValue(CampBlocks.Slope.FACING, Direction.EAST));
                L.setBlockAndUpdate(new BlockPos(X0 + 7, Y0 + 1, Z0 + 10), CampBlocks.TARP_RIDGE.defaultBlockState().setValue(CampBlocks.Ridge.AXIS, Direction.Axis.Z));
                L.setBlockAndUpdate(new BlockPos(X0 + 8, Y0, Z0 + 10), CampBlocks.TARP_SLOPE.defaultBlockState().setValue(CampBlocks.Slope.FACING, Direction.WEST));
                L.setBlockAndUpdate(new BlockPos(X0 + 10, Y0, Z0 + 10), CampBlocks.POLE.defaultBlockState());
                L.setBlockAndUpdate(new BlockPos(X0 + 11, Y0, Z0 + 10), CampBlocks.POLE_SLOPE.defaultBlockState().setValue(CampBlocks.Slope.FACING, Direction.EAST));
                L.setBlockAndUpdate(new BlockPos(X0 + 12, Y0 + 1, Z0 + 10), CampBlocks.POLE_CROSS.defaultBlockState().setValue(CampBlocks.Ridge.AXIS, Direction.Axis.Z));
                L.setBlockAndUpdate(new BlockPos(X0 + 13, Y0, Z0 + 10), CampBlocks.POLE_SLOPE.defaultBlockState().setValue(CampBlocks.Slope.FACING, Direction.WEST));
            });
            look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0 + 2.2, Z0 + 13.5), new Vec3(X0 + 8.5, Y0, Z0 + 4));
            shot(ctx, sp, "camp_blocks");
            look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0 + 0.5, Z0 + 14.5), new Vec3(X0 + 8.5, Y0 + 0.8, Z0 + 10));
            shot(ctx, sp, "camp_tent_pieces");
            // they break, and drop themselves
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                ServerPlayer p = player(s);
                for (Mat m : Mat.values()) {
                    BlockPos q = new BlockPos(X0 + 1 + m.ordinal() * 2, Y0, Z0 + 7);
                    p.teleportTo(L, q.getX() + 0.5, Y0, q.getZ() + 1.5, java.util.Set.of(), 0, 0, false);
                    check(p.gameMode.destroyBlock(q), "couldn't break " + m.id + "'s thin slab");
                    check(L.getBlockState(q).isAir(), m.id + "'s thin slab is still there");
                    boolean dropped = !L.getEntitiesOfClass(ItemEntity.class, new AABB(q).inflate(2), e -> e.getItem().is(CampBlocks.thin(m).asItem())).isEmpty();
                    check(dropped, m.id + "'s thin slab dropped nothing");
                }
                System.out.println("[camp-test] every material's thin slab breaks by hand and drops itself");
            });
            server.runCommand("gamemode creative @p");

            // ---- 2. every kind of camp, on the stage
            for (Camps.Kind k : Camps.Kind.values()) {
                stage(server, false);
                BlockPos at = server.computeOnServer(s -> {
                    ServerLevel L = s.overworld();
                    if (k == Camps.Kind.LEAN_TO) {
                        BlockPos o = new BlockPos(X0 + 7, Y0, Z0 + ID - 3);           // up against the far wall
                        check(Camps.build(L, o, Rotation.NONE, k, RandomSource.create(3), Block.UPDATE_ALL), "no room on the stage for a " + k);
                    } else check(Camps.build(L, new BlockPos(X0 + 5, Y0, Z0 + 4), Rotation.NONE, k, RandomSource.create(3), Block.UPDATE_ALL), "no room on the stage for a " + k);
                    return Camps.BUILT.getLast();
                });
                lights(server, true);
                Vec3 eye = server.computeOnServer(s -> viewOf(s.overworld(), at));
                look(server, "minecraft:overworld", eye, Vec3.atBottomCenterOf(at).add(0, 1, 0));
                shot(ctx, sp, "camp_" + k.name().toLowerCase(Locale.ROOT));
                if (k == Camps.Kind.TENT) {                                     // and from inside, in the dark, by its lantern
                    lights(server, false);
                    look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0, Z0 + 4.2), new Vec3(X0 + 8.5, Y0 + 0.5, Z0 + 10));
                    shot(ctx, sp, "camp_tent_inside");
                    look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0 + 0.3, Z0 + 1.5), new Vec3(X0 + 8.5, Y0 + 1.5, Z0 + 7));
                    shot(ctx, sp, "camp_tent_front_dark");
                }
            }

            // ---- 3. camps for real: in Level 0, the Parking Lot, and the Fisher Mill
            BackroomsGenerator.CAMP_RARITY = 1;
            List<BlockPos> l0 = new ArrayList<>();
            List<Camps.Kind> l0k = new ArrayList<>();
            server.runOnServer(s -> {
                ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                for (int t = 0; t < 10 && l0.size() < 3; t++) {
                    int before = Camps.BUILT.size(), piles = Camps.PILES;
                    BackroomsGenerator.generate(L0, new BlockPos(40000 + t * 400, 65, 40000), RandomSource.create(77 + t), false);
                    System.out.printf(Locale.ROOT, "[camp-test] Level 0 section %d: %d camps, %d piles%n", t, Camps.BUILT.size() - before, Camps.PILES - piles);
                    for (int i = before; i < Camps.BUILT.size(); i++) {
                        l0.add(Camps.BUILT.get(i));
                        l0k.add(Camps.BUILT_KIND.get(i));
                    }
                }
            });
            BackroomsGenerator.CAMP_RARITY = 24;
            check(!l0.isEmpty(), "no camps in Level 0, even at 1 in 1");
            for (int i = 0; i < l0.size(); i++) {
                BlockPos c = l0.get(i);
                Vec3 eye = server.computeOnServer(s -> viewOf(s.getLevel(BackroomsDims.LEVEL0), c));
                look(server, "backrooms:level0", eye, Vec3.atBottomCenterOf(c).add(0, 1, 0));
                shot(ctx, sp, "camp_level0_" + i + "_" + l0k.get(i).name().toLowerCase(Locale.ROOT));
            }
            // the Parking Lot
            Level1Builder.CAMP_RARITY = 1;
            BlockPos l1 = server.computeOnServer(s -> {
                ServerLevel L1 = s.getLevel(Level1.KEY);
                Level1Builder bb = Level1.builder(L1);
                int ci = 30;
                while (true) {                                                    // a plain garage cell, not one of the sectors
                    int x = ci * Level1Builder.CELL, z = 30 * Level1Builder.CELL;
                    if (!bb.gothic(x, z) && !bb.gild(x, z) && !bb.ouroboros(x, z) && !bb.fabled(x, z)) break;
                    ci++;
                }
                Level1Builder b = Level1.buildAround(L1, ci * Level1Builder.CELL + 24, 30 * Level1Builder.CELL + 24, 0);
                System.out.printf(Locale.ROOT, "[camp-test] Parking Lot cell: %d camps%n", b.camps.size());
                return b.camps.isEmpty() ? null : Camps.BUILT.getLast();
            });
            Level1Builder.CAMP_RARITY = 90;
            check(l1 != null, "no camp in the Parking Lot, even at 1 in 1");
            Vec3 e1 = server.computeOnServer(s -> viewOf(s.getLevel(Level1.KEY), l1));
            look(server, "backrooms:level1", e1, Vec3.atBottomCenterOf(l1).add(0, 1, 0));
            shot(ctx, sp, "camp_parking_lot");
            // sleeping there, and waking to company: a Smiler
            server.runCommand("gamemode survival @p");
            BlockPos bag = server.computeOnServer(s -> find(s.getLevel(Level1.KEY), l1, 9, CampGear.SLEEPING_BAG));
            check(bag != null, "no sleeping bag in the Parking Lot camp");
            Camps.REST_TICKS = 60;
            Camps.WAKE_CHANCE = 100;
            server.runOnServer(s -> {
                ServerLevel L1 = s.getLevel(Level1.KEY);
                ServerPlayer p = player(s);
                p.teleportTo(L1, bag.getX() + 0.5, bag.getY() + 0.2, bag.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
                L1.getBlockState(bag).useWithoutItem(L1, p, new BlockHitResult(Vec3.atCenterOf(bag), Direction.UP, bag, false));
                check(p.isSleeping(), "didn't lie down in the sleeping bag");
            });
            ctx.waitTicks(20);
            shot(ctx, sp, "camp_sleeping");
            ctx.waitTicks(70);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(!p.isSleeping(), "still asleep");
                check("company".equals(Camps.lastWake), "woke " + Camps.lastWake + ", not to company");
                check(Camps.lastCompany != null && Camps.lastCompany.contains("Smiler"), "no Smiler came while you slept: " + Camps.lastCompany);
                var sm = s.getLevel(Level1.KEY).getEntitiesOfClass(net.lal.backrooms.level1.SmilerEntity.class, p.getBoundingBox().inflate(24));
                System.out.println("[camp-test] slept in the Parking Lot, woke to a Smiler (" + sm.size() + " still about)");
                sm.forEach(net.minecraft.world.entity.Entity::discard);
            });
            Camps.WAKE_CHANCE = 25;
            // the Fisher Mill
            FisherMillGenerator.CAMP_RARITY = 1;
            BlockPos mc = server.computeOnServer(s -> {
                for (int t = 0; t < 3; t++) {
                    int before = Camps.BUILT.size();
                    FisherMillGenerator.generate(s.overworld(), new BlockPos(6000 + t * 300, 0, 6000), Direction.WEST, RandomSource.create(41 + t));
                    if (FisherMillGenerator.lastCamp != null && Camps.BUILT.size() > before) return Camps.BUILT.getLast();
                }
                return null;
            });
            FisherMillGenerator.CAMP_RARITY = 3;
            check(mc != null, "no camp in the Fisher Mill, even at 1 in 1");
            Vec3 em = server.computeOnServer(s -> viewOf(s.overworld(), mc));
            look(server, "minecraft:overworld", em, Vec3.atBottomCenterOf(mc).add(0, 1, 0));
            shot(ctx, sp, "camp_fisher_mill");

            // ---- 4. the things, on the stage
            stage(server, false);
            lights(server, true);
            server.runCommand("gamemode survival @p");
            // rope: across the room from wall to wall (a tripwire), and down from the ceiling (to climb)
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                ServerPlayer p = player(s);
                p.teleportTo(L, X0 + 2.5, Y0, Z0 + 6.5, java.util.Set.of(), 0, 0, false);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CampItems.ROPE, 4));
                BlockPos wall = new BlockPos(X0 - 1, Y0, Z0 + 6);
                var r1 = CampItems.ROPE.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wall), Direction.EAST, wall, false)));
                check(r1.consumesAction(), "the rope wouldn't tie to the wall");
                int n = 0;
                for (int x = X0; x < X0 + IW; x++) if (L.getBlockState(new BlockPos(x, Y0, Z0 + 6)).is(CampGear.TRIPWIRE)) n++;
                check(n == IW, "the tripwire is " + n + " long, not " + IW);
                check(p.getMainHandItem().getCount() == 3, "the rope wasn't used up");
                BlockPos ceil = new BlockPos(X0 + 14, Y0 + IH, Z0 + 2);
                CampItems.ROPE.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ceil), Direction.DOWN, ceil, false)));
                int h = 0;
                for (int y = Y0; y < Y0 + IH; y++) if (L.getBlockState(new BlockPos(X0 + 14, y, Z0 + 2)).is(CampGear.HANGING_ROPE)) h++;
                check(h == IH, "the hanging rope is " + h + " long, not " + IH);
                p.teleportTo(L, X0 + 14.5, Y0 + 1, Z0 + 2.5, java.util.Set.of(), 0, 0, false);
            });
            ctx.waitTicks(5);
            check(server.computeOnServer(s -> player(s).onClimbable()), "can't climb the hanging rope");
            // fairy lights across the room, up high
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CampItems.FAIRY_STRING, 2));
                for (int z : new int[]{Z0 + 3, Z0 + 10}) {
                    BlockPos wall = new BlockPos(X0 - 1, Y0 + 4, z);
                    CampItems.FAIRY_STRING.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wall), Direction.EAST, wall, false)));
                }
                check(L.getBlockState(new BlockPos(X0 + 8, Y0 + 4, Z0 + 3)).is(CampGear.FAIRY_LIGHTS), "no fairy lights strung");
                // the lights, set out
                L.setBlockAndUpdate(new BlockPos(X0 + 4, Y0, Z0 + 9), CampGear.CAMP_LANTERN.defaultBlockState());
                L.setBlockAndUpdate(new BlockPos(X0 + 6, Y0, Z0 + 9), CampGear.JAR_CANDLE.defaultBlockState());
                L.setBlockAndUpdate(new BlockPos(X0 + 8, Y0, Z0 + 9), CampGear.CAN_STOVE.defaultBlockState());
                for (int i = 0; i < CampGear.CHEM_LIGHTS.size(); i++)
                    L.setBlockAndUpdate(new BlockPos(X0 + 10 + i, Y0, Z0 + 9), CampGear.CHEM_LIGHTS.get(i).defaultBlockState());
                L.setBlockAndUpdate(new BlockPos(X0 + 3, Y0 + 2, Z0 + ID - 1), CampGear.CHEM_LIGHTS.get(1).defaultBlockState().setValue(CampGear.ChemLight.FACING, Direction.SOUTH));
                L.setBlockAndUpdate(new BlockPos(X0 + 12, Y0, Z0 + 12), CampGear.SPIKE_BOARD.defaultBlockState());
            });
            lights(server, false);
            look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0 + 1, Z0 + 1.5), new Vec3(X0 + 8.5, Y0 + 0.5, Z0 + 9.5));
            shot(ctx, sp, "camp_lights");
            look(server, "minecraft:overworld", new Vec3(X0 + 1.5, Y0 + 1, Z0 + 4.5), new Vec3(X0 + 16, Y0 + 0.2, Z0 + 6.5));
            shot(ctx, sp, "camp_tripwire");
            // warmth by the stove
            int warm0 = Camps.warmed;
            server.runOnServer(s -> player(s).teleportTo(s.overworld(), X0 + 8.5, Y0, Z0 + 7.5, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(90);
            check(Camps.warmed > warm0, "sitting by the stove did nothing");
            // tripwires: a zombie walks into one, and then into one with cans on it
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                Zombie z = zombie(L, X0 + 5.5, Z0 + 6.5);
                Camps.lastTripped = null;
                z.teleportTo(X0 + 5.5, Y0, Z0 + 6.5);
            });
            ctx.waitTicks(10);
            check(server.computeOnServer(s -> Camps.lastTripped != null && !Camps.lastRattled), "the zombie didn't trip the wire: " + Camps.lastTripped);
            check(server.computeOnServer(s -> s.overworld().getEntitiesOfClass(Zombie.class, new AABB(X0, Y0, Z0, X0 + IW, Y0 + IH, Z0 + ID)).getFirst().hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS)),
                    "the tripwire didn't trip it up");
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CampItems.EMPTY_CAN));
                BlockPos w = new BlockPos(X0 + 10, Y0, Z0 + 6);
                L.getBlockState(w).useItemOn(p.getMainHandItem(), L, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(w), Direction.UP, w, false));
                check(L.getBlockState(w).getValue(CampGear.TripLine.CANS), "the can didn't hang on the wire");
                for (Zombie z : L.getEntitiesOfClass(Zombie.class, new AABB(X0, Y0, Z0, X0 + IW, Y0 + IH, Z0 + ID))) z.discard();
                Zombie z = zombie(L, X0 + 12.5, Z0 + 4.5);
                Camps.lastTripped = null;
                z.teleportTo(X0 + 12.5, Y0, Z0 + 6.5);
            });
            ctx.waitTicks(10);
            check(server.computeOnServer(s -> Camps.lastTripped != null && Camps.lastRattled), "the cans didn't rattle");
            System.out.println("[camp-test] tripwires: a twang, then cans rattling (" + Camps.lastTripped + ")");
            // nails
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                for (Zombie z : L.getEntitiesOfClass(Zombie.class, new AABB(X0, Y0, Z0, X0 + IW, Y0 + IH, Z0 + ID))) z.discard();
                Zombie z = zombie(L, X0 + 12.5, Z0 + 12.5);
            });
            ctx.waitTicks(10);
            check(server.computeOnServer(s -> {
                Zombie z = s.overworld().getEntitiesOfClass(Zombie.class, new AABB(X0, Y0, Z0, X0 + IW, Y0 + IH, Z0 + ID)).getFirst();
                return z.getHealth() < z.getMaxHealth();
            }), "the nails didn't hurt");
            // the slingshot, at a zombie
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                for (Zombie z : L.getEntitiesOfClass(Zombie.class, new AABB(X0, Y0, Z0, X0 + IW, Y0 + IH, Z0 + ID))) z.discard();
                zombie(L, X0 + 8.5, Z0 + 12.5);
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CampItems.SLINGSHOT));
                p.getInventory().add(new ItemStack(CampItems.BALL_BEARINGS, 8));
            });
            look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0, Z0 + 6.5), new Vec3(X0 + 8.5, Y0 + 1.0, Z0 + 12.5));
            ctx.waitTicks(5);
            int shots = 0;
            boolean hit = false;
            while (!hit && shots < 3) {                                           // it's a slingshot: it may take a shot or two
                server.runOnServer(s -> {
                    ServerPlayer p = player(s);
                    p.getMainHandItem().use(s.overworld(), p, InteractionHand.MAIN_HAND);
                });
                shots++;
                ctx.waitTicks(20);
                hit = server.computeOnServer(s -> {
                    Zombie z = s.overworld().getEntitiesOfClass(Zombie.class, new AABB(X0, Y0, Z0, X0 + IW, Y0 + IH, Z0 + ID)).getFirst();
                    return z.getHealth() < z.getMaxHealth();
                });
            }
            check(hit, "the slingshot missed three times");
            final int fired = shots;
            check(server.computeOnServer(s -> player(s).getInventory().countItem(CampItems.BALL_BEARINGS) == 8 - fired), "the slingshot didn't use a ball bearing a shot");
            // a bottle bomb, into two zombies
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                zombie(L, X0 + 9.5, Z0 + 12.5);
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CampItems.BOTTLE_BOMB, 2));
                CampThrown.bombHits = 0;
                p.getMainHandItem().use(L, p, InteractionHand.MAIN_HAND);
            });
            ctx.waitTicks(4);
            shot(ctx, sp, "camp_bottle_bomb");
            ctx.waitTicks(20);
            check(CampThrown.bombHits >= 1, "the bottle bomb hurt nothing");
            System.out.println("[camp-test] the bottle bomb hit " + CampThrown.bombHits);
            // a road flare, thrown down the room in the dark
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                for (Zombie z : L.getEntitiesOfClass(Zombie.class, new AABB(X0, Y0, Z0, X0 + IW, Y0 + IH, Z0 + ID))) z.discard();
                for (BlockPos q : BlockPos.betweenClosed(X0, Y0, Z0, X0 + IW - 1, Y0 + IH - 1, Z0 + ID - 1))
                    if (!L.getBlockState(q).isAir()) L.setBlockAndUpdate(q, Blocks.AIR.defaultBlockState());
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CampItems.ROAD_FLARE, 3));
            });
            look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0, Z0 + 1.5), new Vec3(X0 + 8.5, Y0 + 2, Z0 + 9));
            ctx.waitTicks(5);
            server.runOnServer(s -> player(s).getMainHandItem().use(s.overworld(), player(s), InteractionHand.MAIN_HAND));
            ctx.waitTicks(50);
            BlockPos flare = server.computeOnServer(s -> find(s.overworld(), new BlockPos(X0 + 8, Y0, Z0 + 7), 9, CampGear.FLARE));
            check(flare != null, "the road flare didn't land burning");
            look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0, Z0 + 1.5), Vec3.atCenterOf(flare));
            shot(ctx, sp, "camp_road_flare");
            // the headlamp, in the dark
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                L.setBlockAndUpdate(flare, Blocks.AIR.defaultBlockState());
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CampItems.HEADLAMP));
                for (int i = 0; i < 6; i++) L.setBlockAndUpdate(new BlockPos(X0 + 2 + i * 2, Y0, Z0 + 12), CampBlocks.full(Mat.values()[i]).defaultBlockState());
            });
            look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0, Z0 + 1.5), new Vec3(X0 + 6.5, Y0 + 0.5, Z0 + 12.5));
            ctx.waitTicks(10);
            int lit = server.computeOnServer(s -> {
                int n = 0;
                for (BlockPos q : BlockPos.betweenClosed(X0, Y0, Z0, X0 + IW - 1, Y0 + IH - 1, Z0 + ID - 1)) if (s.overworld().getBlockState(q).is(Lights.HELD_LIGHT)) n++;
                return n;
            });
            check(lit >= 2, "the headlamp lights nothing (" + lit + ")");
            shot(ctx, sp, "camp_headlamp");
            server.runOnServer(s -> player(s).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
            // the stash: open it (its contents), and it shuts again after
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                BlockPos q = new BlockPos(X0 + 8, Y0, Z0 + 5);
                L.setBlockAndUpdate(q, CampGear.STASH.defaultBlockState());
                if (L.getBlockEntity(q) instanceof CampGear.StashEntity be) Camps.fill(be, RandomSource.create(9));
                ServerPlayer p = player(s);
                p.teleportTo(L, X0 + 8.5, Y0, Z0 + 3.5, java.util.Set.of(), 0, 0, false);
                L.getBlockState(q).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(q), Direction.UP, q, false));
                check(p.containerMenu instanceof ChestMenu, "the stash didn't open");
                int n = 0;
                for (int i = 0; i < 27; i++) if (!((ChestMenu) p.containerMenu).getContainer().getItem(i).isEmpty()) n++;
                check(n >= 5, "the stash has only " + n + " things in it");
                boolean weapon = false;
                for (int i = 0; i < 27; i++) for (var it : CampItems.WEAPONS) if (((ChestMenu) p.containerMenu).getContainer().getItem(i).is(it)) weapon = true;
                check(weapon, "no weapon in the stash");
                check(L.getBlockState(q).getValue(CampGear.Stash.OPEN), "the stash's lid isn't up");
            });
            ctx.waitTicks(20);
            ctx.takeScreenshot(TestScreenshotOptions.of("camp_stash_gui").withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/camp")));
            server.runOnServer(s -> player(s).closeContainer());
            ctx.waitTicks(30);
            check(!server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(X0 + 8, Y0, Z0 + 5)).getValue(CampGear.Stash.OPEN)), "the stash didn't shut");
            // the sleeping bag: lie down, and wake alone, steadier, with your spawn there
            Camps.REST_TICKS = 60;
            Camps.WAKE_CHANCE = 0;
            BlockPos head = new BlockPos(X0 + 4, Y0, Z0 + 4);
            float[] san = new float[1];
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                BlockState f = CampGear.SLEEPING_BAG.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractBedBlock.FACING, Direction.SOUTH);
                L.setBlockAndUpdate(head.north(), f.setValue(net.minecraft.world.level.block.AbstractBedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
                L.setBlockAndUpdate(head, f.setValue(net.minecraft.world.level.block.AbstractBedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
                ServerPlayer p = player(s);
                Sanity.set(p, 50);
                san[0] = Sanity.get(p);
                L.getBlockState(head.north()).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(head.north()), Direction.UP, head.north(), false));
                check(p.isSleeping(), "didn't lie down");
            });
            ctx.waitTicks(80);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                check(!p.isSleeping(), "still asleep");
                check("alone".equals(Camps.lastWake), "woke " + Camps.lastWake);
                check(Sanity.get(p) > san[0] + 5, "resting didn't help: " + san[0] + " -> " + Sanity.get(p));
                check(p.getRespawnConfig() != null && p.getRespawnConfig().respawnData().pos().equals(head), "your spawn isn't at the sleeping bag");
                System.out.printf(Locale.ROOT, "[camp-test] rested: sanity %.0f -> %.0f, spawn at the bag%n", san[0], Sanity.get(p));
            });
            // the things in hand, one after another (a GIF)
            List<ItemStack> held = new ArrayList<>();
            for (var it : CampItems.ALL) held.add(new ItemStack(it));
            held.add(new ItemStack(CampGear.CAMP_LANTERN));
            held.add(new ItemStack(CampGear.JAR_CANDLE));
            held.add(new ItemStack(CampGear.SLEEPING_BAG));
            held.add(new ItemStack(CampGear.STASH));
            lights(server, true);
            look(server, "minecraft:overworld", new Vec3(X0 + 8.5, Y0, Z0 + 2.5), new Vec3(X0 + 8.5, Y0 + 1.2, Z0 + 12));
            for (int i = 0; i < held.size(); i++) {
                ItemStack st = held.get(i);
                server.runOnServer(s -> {
                    player(s).setItemInHand(InteractionHand.MAIN_HAND, st.copy());
                    player(s).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                });
                ctx.waitTicks(45);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "camp_held_%02d", i)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/camp")));
            }
            System.out.println("[camp-test] all done");
        }
    }

    /** The stage: carpet, wallpaper, ceiling tiles (and lights in them), the inside empty. */
    private static void stage(TestServerContext server, boolean first) {
        server.runOnServer(s -> {
            ServerLevel L = s.overworld();
            for (int x = X0 - 1; x <= X0 + IW; x++)
                for (int z = Z0 - 1; z <= Z0 + ID; z++)
                    for (int y = Y0 - 1; y <= Y0 + IH; y++) {
                        boolean edge = x == X0 - 1 || x == X0 + IW || z == Z0 - 1 || z == Z0 + ID;
                        BlockState st = y == Y0 - 1 ? BackroomsMod.LEVEL0_CARPET.defaultBlockState() : y == Y0 + IH ? BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState()
                                : edge ? BackroomsMod.LEVEL0_WALLPAPER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                        L.setBlock(new BlockPos(x, y, z), st, Block.UPDATE_CLIENTS);
                    }
            for (var e : L.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new AABB(X0 - 2, Y0 - 2, Z0 - 2, X0 + IW + 2, Y0 + IH + 2, Z0 + ID + 2), e -> !(e instanceof ServerPlayer)))
                e.discard();
        });
        lights(server, true);
    }

    private static void lights(TestServerContext server, boolean on) {
        server.runOnServer(s -> {
            ServerLevel L = s.overworld();
            for (int x = X0 + 2; x < X0 + IW; x += 4)
                for (int z = Z0 + 2; z < Z0 + ID; z += 4)
                    L.setBlockAndUpdate(new BlockPos(x, Y0 + IH, z), (on ? BackroomsMod.LEVEL0_LIGHT : BackroomsMod.LEVEL0_CEILING_TILE).defaultBlockState());
        });
    }

    private static Zombie zombie(ServerLevel L, double x, double z) {
        Zombie zb = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(L, EntitySpawnReason.COMMAND);
        zb.snapTo(x, Y0, z, 0, 0);
        zb.setNoAi(true);
        zb.setPersistenceRequired();
        L.addFreshEntity(zb);
        return zb;
    }

    private static BlockPos find(ServerLevel L, BlockPos c, int r, Block b) {
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 3, r))) if (L.getBlockState(q).is(b)) return q.immutable();
        return null;
    }

    /** Somewhere to stand and look at a camp from: clear, on the floor, a good way off, and seeing as much of the camp as can be. */
    private static Vec3 viewOf(ServerLevel L, BlockPos c) {
        Vec3 best = Vec3.atBottomCenterOf(c).add(0, 0, -7);
        double bestScore = -1;
        for (int k = 0; k < 32; k++) {
            double a = k * Math.PI * 2 / 32;
            for (double d = 5; d <= 12; d += 1) {
                BlockPos foot = BlockPos.containing(c.getX() + 0.5 + Math.cos(a) * d, c.getY(), c.getZ() + 0.5 + Math.sin(a) * d);
                if (!L.getBlockState(foot).isAir() || !L.getBlockState(foot.above()).isAir() || L.getBlockState(foot.below()).isAir()) continue;
                Vec3 eye = Vec3.atBottomCenterOf(foot).add(0, 1.62, 0);
                int seen = 0;
                for (int dx = -3; dx <= 3; dx++)                              // how many points round the camp it can see
                    for (int dz = -3; dz <= 3; dz++)
                        for (double dy : new double[]{0.3, 1.5}) {
                            Vec3 t = new Vec3(c.getX() + 0.5 + dx, c.getY() + dy, c.getZ() + 0.5 + dz);
                            var hit = L.clip(new ClipContext(eye, t, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                            if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(t) < 0.8 || camp(L.getBlockState(hit.getBlockPos()))) seen++;
                        }
                double score = seen + Math.min(d, 9) * 0.5;
                if (score > bestScore) {
                    bestScore = score;
                    best = Vec3.atBottomCenterOf(foot);
                }
            }
        }
        return best;
    }

    private static boolean camp(BlockState s) {
        return CampBlocks.isCampBlock(s) || CampGear.ALL.contains(s.getBlock()) || s.getBlock() instanceof CampGear.Line;
    }

    private static void look(TestServerContext server, String dim, Vec3 eye, Vec3 at) {
        double dx = at.x - eye.x, dy = at.y - (eye.y + 1.62), dz = at.z - eye.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.2f %.2f %.2f %.1f %.1f", dim, eye.x, eye.y, eye.z, yaw, pitch));
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(40);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/camp")));
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
