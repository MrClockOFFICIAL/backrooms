package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.achieve.Tally;
import net.lal.backrooms.baylin.BaylinEntities;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillLayout;
import net.lal.backrooms.fisher_mill.MillPower;
import net.lal.backrooms.fisher_mill.MomoDen;
import net.lal.backrooms.fisher_mill.MomolingEntity;
import net.lal.backrooms.fun.FunItems;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Entities;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.level1.halls.Bases;
import net.lal.backrooms.level1.halls.HallBlocks;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.potholes.DustStorm;
import net.lal.backrooms.potholes.Potholes;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The things somebody does: snapping a glow stick, honking a car, throwing a breaker, weighing in. Each through the block, item or creature that does it for a player. */
public class AchievementsDeedsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
    private static ServerPlayer me(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static void go(ClientGameTestContext c, TestSingleplayerContext w, String where) {
        w.getServer().runCommand("execute as @p at @p run backrooms go " + where);
        Trip.arrive(c, w.getServer());
        c.waitTicks(20);
    }

    private static void use(ServerPlayer p, BlockPos at, BlockState s) {
        p.level().setBlock(at, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        p.level().getBlockState(at).useWithoutItem(p.level(), p, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static <T extends Entity> T put(ServerPlayer p, EntityType<T> t, double dx) {
        T e = t.create(p.level(), EntitySpawnReason.COMMAND);
        e.setPos(p.getX() + dx, p.getY(), p.getZ());
        p.level().addFreshEntity(e);
        return e;
    }

    /** A floor under them and room round them, wherever they are. */
    private static void room(ServerPlayer p, int r) {
        BlockPos o = p.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-r, -1, -r), o.offset(r, 3, r)))
            p.level().setBlock(q, (q.getY() < o.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        c.getInput().resizeWindow(320, 180);
        net.lal.backrooms.Level0Dimension.paused = true;
        Sanity.paused = net.lal.backrooms.level1.Thirst.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        Level1.noEvents = Level1.noSmilers = true;
        DustStorm.disabled = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s -> { me(s).setGameMode(GameType.SURVIVAL); me(s).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000000, 4)); });

            go(c, w, "level0");
            // a flashlight run flat
            w.getServer().runOnServer(s -> { ItemStack f = new ItemStack(Lights.FLASHLIGHT); f.setDamageValue(f.getMaxDamage() - 3); Lights.setOn(f, true); me(s).setItemInHand(InteractionHand.MAIN_HAND, f); });
            c.waitTicks(80);
            Ach.check(w, "battery_life");
            // a very rare tape
            w.getServer().runOnServer(s -> me(s).getInventory().add(Cassettes.tapeOnly(0)));
            c.waitTicks(50);
            Ach.check(w, "tape_deck");
            // something that isn't there, seen with a mind that's going
            w.getServer().runOnServer(s -> Sanity.set(me(s), 80));
            c.waitTicks(5);
            c.runOnClient(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.lal.backrooms.scare.SawPayload()));
            c.waitTicks(10);
            check(!Ach.earned().contains("seeing_things"), "seeing things with a sound mind");
            w.getServer().runOnServer(s -> Sanity.set(me(s), 20));
            c.waitTicks(5);
            c.runOnClient(mc -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.lal.backrooms.scare.SawPayload()));
            c.waitTicks(10);
            Ach.check(w, "seeing_things");
            // Baylin: fifty emeralds in all
            w.getServer().runOnServer(s -> {
                Sanity.set(me(s), 100);
                room(me(s), 3);
                var b = put(me(s), BaylinEntities.BAYLIN, 2);
                b.setTradingPlayer(me(s));
                b.notifyTrade(new MerchantOffer(new ItemCost(Items.EMERALD, 30), new ItemStack(Items.STICK), 5, 0, 0));
            });
            c.waitTicks(5);
            check(!Ach.earned().contains("big_spender"), "a big spender with thirty");
            w.getServer().runOnServer(s -> {
                var b = me(s).level().getEntitiesOfClass(net.lal.backrooms.baylin.BaylinEntity.class, me(s).getBoundingBox().inflate(12)).getFirst();
                b.notifyTrade(new MerchantOffer(new ItemCost(Items.EMERALD, 20), new ItemStack(Items.STICK), 5, 0, 0));
                b.setTradingPlayer(null);
                b.discard();
            });
            c.waitTicks(5);
            Ach.check(w, "big_spender");

            // five doors that go nowhere
            w.getServer().runOnServer(s -> {
                net.lal.backrooms.level0.ExitDoors.forceKind = 2;
                for (int k = 0; k < 5; k++) {
                    room(me(s), 3);
                    BlockPos at = me(s).blockPosition().offset(2, 0, 0);
                    BlockState d = net.lal.backrooms.level0.ExitBlocks.DOOR.defaultBlockState().setValue(net.lal.backrooms.level0.ExitDoor.REAL, false);
                    for (int part = 0; part < 3; part++) me(s).level().setBlock(at.above(part), d.setValue(net.lal.backrooms.level0.ExitDoor.PART, part), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    net.lal.backrooms.level0.ExitDoors.open(me(s).level(), at, me(s).level().getBlockState(at), me(s));
                }
                net.lal.backrooms.level0.ExitDoors.forceKind = -1;
            });
            c.waitTicks(10);
            Ach.check(w, "fooled_you", "fool_me_twice");
            // the highest of the upper floors
            go(c, w, "level0");
            boolean up = w.getServer().computeOnServer(s -> {
                ServerLevel L = me(s).level();
                var tiles = net.lal.backrooms.BackroomsTiles.get(L);
                int tx = Math.floorDiv(me(s).getBlockX(), net.lal.backrooms.BackroomsGenerator.TILE), tz = Math.floorDiv(me(s).getBlockZ(), net.lal.backrooms.BackroomsGenerator.TILE), G = net.lal.backrooms.BackroomsGenerator.FLOOR_GAP, T = net.lal.backrooms.UpperFloors.TOP;
                int main = net.lal.backrooms.BackroomsTiles.get(L).floorY(tx, tz) instanceof Integer i ? i : me(s).getBlockY() - 1;
                System.out.println("[ach-deeds] upstairs from " + tx + ", " + tz + " at " + main + ", feet at " + me(s).position());
                for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                    int f = tiles.floorY(tx + dx, tz + dz) instanceof Integer i ? i : main;
                    for (int k = 0; k < 20 && !tiles.hasFloor(tx + dx, tz + dz, f + T * G); k++) if (!net.lal.backrooms.UpperFloors.step(L, tx + dx, tz + dz, f, T, net.minecraft.util.RandomSource.create(k))) break;
                    if (!tiles.hasFloor(tx + dx, tz + dz, f + T * G)) continue;
                    me(s).teleportTo((tx + dx + .5) * net.lal.backrooms.BackroomsGenerator.TILE, f + T * G + 1.1, (tz + dz + .5) * net.lal.backrooms.BackroomsGenerator.TILE);
                    room(me(s), 1);
                    return true;
                }
                return false;
            });
            check(up, "no fifth floor could be built");
            c.waitTicks(30);
            Ach.check(w, "upstairs", "top_of_the_stairs");
            // her: looked at till she went, and the fifth hunt of a visit
            w.getServer().runOnServer(s -> {
                var m = put(me(s), net.lal.backrooms.momo.MomoEntities.MOMO, 6);
                m.begin(me(s), net.lal.backrooms.momo.ai.MomoState.STALKING);
                m.outcome = "seen_stalking";
                m.vanishNow();
            });
            c.waitTicks(5);
            Ach.check(w, "stare_down");
            w.getServer().runOnServer(s -> { Tally.of(me(s)).set("visit.momo_hunts", 4); room(me(s), 14); put(me(s), net.lal.backrooms.momo.MomoEntities.MOMO, 13).begin(me(s), net.lal.backrooms.momo.ai.MomoState.HUNTING); });
            for (int t = 0; t < 30; t++) { c.waitTicks(2); w.getServer().runOnServer(s -> me(s).level().getEntitiesOfClass(net.lal.backrooms.momo.MomoEntity.class, me(s).getBoundingBox().inflate(64)).forEach(m -> m.setPos(me(s).getX() + 13, me(s).getY(), me(s).getZ()))); }   // (her touch kills, so she's kept at arm's length)
            check(!Ach.earned().contains("five_times_lucky"), "with her still after them");
            w.getServer().runOnServer(s -> me(s).level().getEntitiesOfClass(net.lal.backrooms.momo.MomoEntity.class, me(s).getBoundingBox().inflate(64)).forEach(net.lal.backrooms.momo.MomoEntity::vanishNow));
            w.getServer().runOnServer(s -> { check(me(s).isAlive(), "she got them"); });
            c.waitTicks(100);
            Ach.check(w, "close_call", "five_times_lucky");

            // the invitation, in the ticket machine
            go(c, w, "level_fun");
            w.getServer().runOnServer(s -> {
                room(me(s), 3);
                me(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FunItems.INVITATION));
                Block m = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("backrooms", "lf_ticket_machine"));
                check(m != Blocks.AIR, "no ticket machine");
                use(me(s), me(s).blockPosition().offset(2, 0, 0), m.defaultBlockState());
            });
            c.waitTicks(5);
            Ach.check(w, "youre_invited");

            // the slide in the pools
            go(c, w, "deep_pools");
            w.getServer().runOnServer(s -> {
                room(me(s), 2);
                BlockPos o = me(s).blockPosition();
                var slide = net.lal.backrooms.pools.PoolStyle.SLIDE.defaultBlockState().setValue(net.lal.backrooms.pools.PoolStyle.SlopeBlock.FACING, net.minecraft.core.Direction.NORTH);   // (it runs down to the south)
                for (int k = 0; k < 40; k++) for (int x = -1; x <= 1; x++) for (int y = -2; y <= 3; y++) {
                    BlockPos q = o.offset(x, y - k, k);
                    me(s).level().setBlock(q, y == -2 || x != 0 ? Blocks.STONE.defaultBlockState() : y == -1 ? slide : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                me(s).teleportTo(o.getX() + .5, o.getY() + .1, o.getZ() + .5);
            });
            c.waitTicks(80);
            System.out.println("[ach-deeds] down the slide to " + w.getServer().computeOnServer(s -> me(s).position()));
            Ach.check(w, "slide");

            // the car park: a horn and what turns to it, a light in a blackout, three cloths, and the people they lead to
            go(c, w, "parking_lot");
            w.getServer().runOnServer(s -> {
                room(me(s), 3);
                me(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.GLOW_STICK, 2));
                me(s).getMainHandItem().use(me(s).level(), me(s), InteractionHand.MAIN_HAND);
            });
            c.waitTicks(5);
            check(!Ach.earned().contains("glow_up"), "with the lights on");
            w.getServer().runOnServer(s -> Level1.startBlackout(Level1.level(s), 100));
            c.waitTicks(20);
            w.getServer().runOnServer(s -> { me(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.GLOW_STICK)); me(s).getMainHandItem().use(me(s).level(), me(s), InteractionHand.MAIN_HAND); });
            c.waitTicks(5);
            Ach.check(w, "glow_up");
            BlockPos car = w.getServer().computeOnServer(s -> {
                BlockPos at = Level1.nearestCar(me(s).level(), me(s).blockPosition(), 40);
                if (at != null) return at;                                                             // (none on every floor: then one's left here)
                room(me(s), 6);
                me(s).level().setBlock(me(s).blockPosition().offset(4, 0, 0), BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("backrooms", "l1_car_red")).defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                return Level1.nearestCar(me(s).level(), me(s).blockPosition(), 40);
            });
            check(car != null, "no car about");
            BlockPos parked = car;
            w.getServer().runOnServer(s -> {
                me(s).teleportTo(parked.getX() + 5.5, parked.getY() + .1, parked.getZ() + .5);                 // (a fob only reaches the cars on its own floor)
                me(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Level1Items.KEY_FOB));
                var sm = put(me(s), Level1Entities.SMILER, 6);
                me(s).getMainHandItem().use(me(s).level(), me(s), InteractionHand.MAIN_HAND);
                sm.discard();
            });
            c.waitTicks(5);
            Ach.check(w, "honk_honk");
            Bases.Base b = w.getServer().computeOnServer(s -> Bases.of(me(s).level()).nearest(0, me(s).getX(), me(s).getZ()));
            check(b != null, "no settlement");
            w.getServer().runOnServer(s -> { for (int k = 0; k < 3; k++) use(me(s), me(s).blockPosition().offset(k - 1, 6, 2), HallBlocks.PARCEL.defaultBlockState().setValue(HallBlocks.GROUP, 0).setValue(HallBlocks.FULL, false)); });
            c.waitTicks(20);
            check(!Ach.earned().contains("follow_the_cloth"), "before getting there");
            boolean[] there = {false};
            w.getServer().runOnServer(s -> net.lal.backrooms.Arrival.send(me(s), me(s).level(), "parking_lot", b.middle(), false, net.lal.backrooms.LevelLinks.COMMAND, q -> there[0] = q));    // (as a command would: the floor's made before they're on it)
            for (int t = 0; t < 1200 && !there[0]; t++) c.waitTick();
            check(there[0], "never got to the settlement");
            c.waitTicks(80);
            System.out.println("[ach-deeds] at " + w.getServer().computeOnServer(s -> me(s).blockPosition() + ", " + Bases.in(me(s)) + ", meant " + b + ", cloths " + Tally.of(me(s)).all("cloths.0")));
            Ach.check(w, "follow_the_cloth");

            w.getServer().runOnServer(s -> {
                var t = put(me(s), Level1Entities.SURVIVOR, 2);
                t.setTradingPlayer(me(s));
                t.notifyTrade(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(Items.STICK), 5, 0, 0));
                t.setTradingPlayer(null);
                t.discard();
            });
            c.waitTicks(5);
            Ach.check(w, "fair_trade");

            // Motion, at night: bitten, and then it isn't there any more
            go(c, w, "motion");
            w.getServer().runOnServer(s -> {
                me(s).removeEffect(MobEffects.RESISTANCE);
                var m = put(me(s), net.lal.backrooms.level94.Level94Entities.DEATHMOTH, 4);
                check(me(s).hurtServer(me(s).level(), me(s).damageSources().mobAttack(m), 2), "it couldn't bite");
                me(s).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000000, 4));
                m.discard();
            });
            c.waitTicks(5);
            Ach.check(w, "moth_to_a_flame");

            // the mill: its breakers, its scale, and the little ones
            go(c, w, "fisher_mill");
            BlockPos o = w.getServer().computeOnServer(s -> FisherMills.get(FisherMillPortal.millLevel(s)).origin(me(s).blockPosition()));
            w.getServer().runOnServer(s -> {
                use(me(s), o.offset(60, 2, 60), MillBlocks.DYNAMO.defaultBlockState().setValue(MillBlocks.ON, false));
                check(MillPower.get(me(s).level()).running(o, 0), "the engine isn't running");
                for (int f = MillPower.FIRST; f <= MillPower.LAST; f++) {
                    check(!Ach.earned().contains("power_to_the_floors"), "before the last breaker");
                    if (!MillPower.get(me(s).level()).running(o, f)) use(me(s), o.offset(60, (f - 1) * MillLayout.FH + 2, 60), MillBlocks.BREAKER.defaultBlockState());
                }
            });
            c.waitTicks(5);
            Ach.check(w, "power_to_the_floors");
            w.getServer().runOnServer(s -> me(s).teleportTo(o.getX() + 7.5, o.getY() + 1.2, o.getZ() + 37.5));
            c.waitTicks(60);
            Ach.check(w, "weigh_in");
            w.getServer().runOnServer(s -> { MomolingEntity m = put(me(s), net.lal.backrooms.momo.MomoEntities.MOMOLING, 3); MomoDen.disturbed(me(s).level(), me(s), me(s).blockPosition()); m.discard(); });
            c.waitTicks(5);
            Ach.check(w, "babysitter");
            w.getServer().runCommand("kill @e[type=backrooms:momo]");

            // the Dust Bowl, stood in and stood out
            go(c, w, "potholes");
            w.getServer().runOnServer(s -> { room(me(s), 3); DustStorm.start(Potholes.level(s), Direction.WEST); DustStorm.placeFront(Potholes.level(s), me(s).blockPosition(), Direction.WEST, -30); });
            c.waitTicks(40);
            check(!Ach.earned().contains("dust_bowl"), "in the middle of it");
            w.getServer().runOnServer(s -> { me(s).setHealth(20); DustStorm.placeFront(Potholes.level(s), me(s).blockPosition(), Direction.WEST, -DustStorm.THICKNESS - 20); });
            c.waitTicks(40);
            Ach.check(w, "uneven_ground", "dust_bowl");

            // and out of the place under them
            w.getServer().runOnServer(s -> Collective.enterFromShaft(me(s), me(s).blockPosition()));
            Trip.arrive(c, w.getServer());
            c.waitTicks(20);
            check(!Ach.earned().contains("room_for_one_more"), "by going in");
            w.getServer().runOnServer(s -> { room(me(s), 11); put(me(s), net.lal.backrooms.collective.CollectiveEntities.WALLFLOWER, 10).wake(me(s)); });
            for (int t = 0; t < 30; t++) { c.waitTicks(5); w.getServer().runOnServer(s -> me(s).setHealth(20)); }
            check(!Ach.earned().contains("wall_decor"), "with it still after them");
            w.getServer().runOnServer(s -> me(s).level().getEntitiesOfClass(net.lal.backrooms.collective.WallflowerEntity.class, me(s).getBoundingBox().inflate(40)).forEach(net.minecraft.world.entity.Entity::discard));
            c.waitTicks(80);
            Ach.check(w, "wall_decor");
            w.getServer().runOnServer(s -> Collective.leave(me(s)));
            c.waitTicks(20);
            Ach.check(w, "room_for_one_more");
        } finally { Level1.noEvents = Level1.noSmilers = DustStorm.disabled = Sanity.paused = net.lal.backrooms.level1.Thirst.paused = false; }
    }
}
