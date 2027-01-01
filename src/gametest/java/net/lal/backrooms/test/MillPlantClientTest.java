package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillPlant;
import net.lal.backrooms.fisher_mill.MillPower;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The two giant rooms under the mill: got to on foot, sealed, lit with coal, started, and dangerous when they're going; with pictures. */
public class MillPlantClientTest implements FabricClientGameTest {
    private static FisherMillGenerator.Mill mill;
    private static int shot;

    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static BlockHitResult hit(BlockPos p) { return new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false); }

    @Override
    public void runTest(ClientGameTestContext c) {
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        MillPower.HEARD_START = MillPower.HEARD_MINUTE = 0;
        MillPlant.WARM = 20;
        MillPlant.QUIET = 170;
        MillPlant.BURN = 1500;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                mill = FisherMillGenerator.generate(l, new BlockPos(0, 40, 3000), Direction.EAST, RandomSource.create(77));
                check(mill != null, "no room for a mill");
                built(l);
            });
            c.getInput().resizeWindow(1280, 800);
            c.runOnClient(m -> { if (!m.gui.hud.isHidden()) m.gui.hud.toggle(); });
            w.getServer().runOnServer(s -> { player(s).setGameMode(GameType.SPECTATOR); player(s).addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1)); });
            shoot(c, w, "boilers_from_gallery", 88.6, -6, 21.6, 70, -8.5, 38);
            shoot(c, w, "boilers_fronts", 86.5, -11, 34.5, 75, -8, 34.5);
            shoot(c, w, "boiler_close", 80, -11, 33.6, 75, -8.8, 31.5);
            shoot(c, w, "boilers_behind", 61, -6, 47.4, 76, -7, 32);
            shoot(c, w, "walkway", 80.5, -6, 46.6, 80, -6.5, 30);
            shoot(c, w, "coal", 82.5, -11, 34.5, 88, -11, 31);
            shoot(c, w, "tunnel", 88.5, -11, 35.4, 98, -10.4, 34);
            shoot(c, w, "generators_from_gallery", 97.4, -6, 45.6, 109, -8, 35);
            shoot(c, w, "generator_front", 109.4, -11, 23.2, 103, -9, 31);
            shoot(c, w, "generator_wheel", 98.4, -11, 43.4, 103, -8.6, 37);
            shoot(c, w, "generators_between", 109.5, -11, 31, 112, -8.4, 39);
            shoot(c, w, "switchboard", 104.5, -11, 23.4, 104.5, -10, 26.6);
            shoot(c, w, "stairs_down", 107.9, -6, 22.6, 108.2, -9.6, 31);
            shoot(c, w, "small_ones", 118.5, -6, 23, 120.4, -5.6, 30);

            BlockPos o = mill.min();
            BlockPos fire = MillPlant.fires(o).get(1), board = MillPlant.boards(o).get(0);
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                ServerPlayer p = player(s);
                p.setGameMode(GameType.SURVIVAL);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1));
                at(s, 83.5, -11, 34.5);
                l.getBlockState(board).useWithoutItem(l, p, hit(board));
                check(!l.getBlockState(board).getValue(MillBlocks.ON) && !MillPower.get(l).running(o, 0), "a generator ran with no steam");
                BlockPos coal = null;                                                          // coal, by the handful
                for (BlockPos q : BlockPos.betweenClosed(o.offset(81, -11, 24), o.offset(90, -11, 46))) if (coal == null && l.getBlockState(q).is(MillPlant.HEAPS) && l.getBlockState(q).getValue(MillPlant.HEAP) >= 2) coal = q.immutable();
                check(coal != null, "no coal by the boilers");
                int was = l.getBlockState(coal).getValue(MillPlant.HEAP);
                l.getBlockState(coal).useWithoutItem(l, p, hit(coal));
                check(l.getBlockState(coal).getValue(MillPlant.HEAP) == was - 1 && p.getInventory().countItem(Items.COAL) == 1, "no lump of coal out of the heap");
                BlockPos side = fire.offset(-6, 1, 0);                                         // fed from the fire door, and from anywhere on the boiler
                ItemStack lump = new ItemStack(Items.COAL, 9);
                p.setItemInHand(InteractionHand.MAIN_HAND, lump);
                for (int k = 0; k < 3; k++) { BlockPos q = k == 1 ? side : fire; l.getBlockState(q).useItemOn(lump, l, p, InteractionHand.MAIN_HAND, hit(q)); }
                check(l.getBlockState(fire).getValue(MillPlant.FUEL) == 3 && lump.getCount() == 6, "three lumps should be in: " + l.getBlockState(fire) + ", " + lump.getCount() + " left");
            });
            c.waitTicks(80);
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                ServerPlayer p = player(s);
                check(l.getBlockState(fire).getValue(MillPlant.HEAT) == 0, "warm without a fire");
                ItemStack lump = p.getItemInHand(InteractionHand.MAIN_HAND);
                l.getBlockState(fire).useItemOn(lump, l, p, InteractionHand.MAIN_HAND, hit(fire));
                l.getBlockState(board).useWithoutItem(l, p, hit(board));
                check(!l.getBlockState(board).getValue(MillBlocks.ON), "started before the needle was up");
            });
            c.waitTicks(90);
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                check(l.getBlockState(fire).getValue(MillPlant.HEAT) == 3, "no steam: " + l.getBlockState(fire));
                check(l.getBlockState(MillPlant.fires(o).get(0)).getValue(MillPlant.HEAT) == 0, "the next boiler lit too");
                l.getBlockState(board).useWithoutItem(l, player(s), hit(board));
                check(l.getBlockState(board).getValue(MillBlocks.ON) && MillPower.get(l).running(o, 0), "it won't start with steam up");
                at(s, 109.5, -11, 31.5);
                player(s).setHealth(20);
            });
            c.waitTicks(40);
            w.getServer().runOnServer(s -> { check(player(s).getHealth() >= 20, "hurt with nothing near: " + player(s).getHealth()); at(s, 103.2, -11, 42.35); });
            c.waitTicks(45);
            w.getServer().runOnServer(s -> {
                check(player(s).getHealth() < 17, "the flywheel doesn't hurt: " + player(s).getHealth());
                player(s).setHealth(20);
                MillPlant.scalded = 0;
                at(s, 93.5, -11, 34.5);                                                          // in the tunnel, in front of the joint there
            });
            c.waitTicks(270);
            w.getServer().runOnServer(s -> {
                BackroomsMod.LOGGER.info("[plant] scalded {} times in a round, {} health left", MillPlant.scalded, player(s).getHealth());
                check(MillPlant.scalded >= 1 && MillPlant.scalded <= 10, "steam caught them " + MillPlant.scalded + " times");
                player(s).setGameMode(GameType.SPECTATOR);
                for (int k : new int[]{0, 2, 3}) MillPlant.heat(FisherMillPortal.millLevel(s), o, k);
                BlockPos b = MillPlant.boards(o).get(1);
                FisherMillPortal.millLevel(s).getBlockState(b).useWithoutItem(FisherMillPortal.millLevel(s), player(s), hit(b));
            });
            shoot(c, w, "fires_lit", 86.5, -11, 34.5, 75, -8.5, 34.5);
            shoot(c, w, "fire_door", 78.3, -11, 31.5, 75, -9.9, 31.5);
            for (int k = 0; k < 12; k++) shoot(c, w, "running_a", 98.2, -9, 44.6, 104, -8.4, 36);
            for (int k = 0; k < 6; k++) shoot(c, w, "running_b", 97.4, -6, 24.6, 105, -9, 37);
            for (int k = 0; k < 8; k++) shoot(c, w, "steam", 94.8, -11, 32.8, 92.6, -9.8, 36);
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                BlockPos b = MillPlant.boards(o).get(1);
                for (BlockPos q : MillPlant.boards(o)) if (!l.getBlockState(q).getValue(MillBlocks.ON)) l.getBlockState(q).useWithoutItem(l, player(s), hit(q));
                l.getBlockState(b).useWithoutItem(l, player(s), hit(b));
                check(MillPower.get(l).running(o, 0), "one still turning, and the power went");
                l.getBlockState(board).useWithoutItem(l, player(s), hit(board));
                check(!MillPower.get(l).running(o, 0), "both stopped, and the power stayed");
                l.getBlockState(board).useWithoutItem(l, player(s), hit(board));
                check(MillPower.get(l).running(o, 0), "it won't start again");
            });
            for (int k = 0; k < 16; k++) {                                                      // the fires burn out, and it all stops by itself
                c.waitTicks(100);
                boolean[] left = {false};
                w.getServer().runOnServer(s -> { for (BlockPos f : MillPlant.fires(o)) left[0] |= FisherMillPortal.millLevel(s).getBlockState(f).getValue(MillPlant.FUEL) > 0; });
                if (!left[0]) break;
            }
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                for (BlockPos f : MillPlant.fires(o)) check(l.getBlockState(f).getValue(MillPlant.FUEL) == 0 && l.getBlockState(f).getValue(MillPlant.HEAT) == 0, "still burning: " + l.getBlockState(f));
                check(!l.getBlockState(board).getValue(MillBlocks.ON) && !MillPower.get(l).running(o, 0), "no fire, and still turning");
            });
        } finally { MillPlant.WARM = 300; MillPlant.QUIET = 600; MillPlant.BURN = 24000; }
    }

    /** Everything's there; you can walk to it and back; and there's no way out of the pits but the steps and the tunnel. */
    private static void built(ServerLevel l) {
        BlockPos o = mill.min();
        for (BlockPos p : MillPlant.fires(o)) check(l.getBlockState(p).is(MillPlant.FIREBOX), "no fire door at " + p.subtract(o));
        for (BlockPos p : MillPlant.boards(o)) check(l.getBlockState(p).is(MillPlant.SWITCHBOARD), "no switchboard at " + p.subtract(o));
        int[] n = new int[5];
        for (BlockPos q : BlockPos.betweenClosed(o.offset(58, -13, 18), o.offset(122, -1, 50))) {
            BlockState s = l.getBlockState(q);
            if (s.is(MillPlant.BOILER)) n[0]++; else if (s.is(MillPlant.ENGINE)) n[1]++; else if (s.is(MillPlant.HEAPS)) n[2]++; else if (s.is(MillPlant.STEAM_JOINT)) n[3]++; else if (s.is(BackroomsMod.GUARD_RAIL) || s.is(BackroomsMod.STAIR_RAIL)) n[4]++;
        }
        BackroomsMod.LOGGER.info("[plant] {} blocks of boiler, {} of generator, {} heaps of coal, {} joints, {} rails", n[0], n[1], n[2], n[3], n[4]);
        check(n[0] % 4 == 0 && n[0] > 1200 && n[1] % 2 == 0 && n[1] > 600 && n[2] >= 8 && n[3] == 6 && n[4] > 100, "something's missing or cut into");
        Set<BlockPos> walked = MillPlanClientTest.walk(l, mill, mill.innerHole().east(), "");
        for (int k = 0; k < 4; k++) check(walked.contains(MillPlant.fires(o).get(k).offset(2, -1, 0)), "nobody can get to fire door " + k);
        for (int k = 0; k < 2; k++) check(walked.contains(MillPlant.boards(o).get(k).north(2)) || walked.contains(MillPlant.boards(o).get(k).north()), "nobody can get to switchboard " + k);
        check(walked.contains(o.offset(93, -11, 34)), "nobody can get through the tunnel");
        check(walked.contains(o.offset(80, -6, 34)), "nobody can get along the walkway");
        int pit = 0;
        for (BlockPos p : walked) if (p.getY() < o.getY() - 7) { pit++; check(FisherMills.get(l).origin(p) != null, "not counted as in the mill at " + p.subtract(o)); }
        BackroomsMod.LOGGER.info("[plant] {} places to stand in the pits", pit);
        check(pit > 500, "only " + pit + " places to stand in the pits");
        // up again: from the far end of each pit to the crawl hole
        for (BlockPos from : new BlockPos[]{o.offset(63, -11, 24), o.offset(99, -11, 46)}) check(MillPlanClientTest.walk(l, mill, from, "").contains(mill.innerHole().east()), "no way back up from " + from.subtract(o));
    }

    private static void at(MinecraftServer s, double x, double y, double z) {
        BlockPos o = mill.min();
        player(s).teleportTo(FisherMillPortal.millLevel(s), o.getX() + x, o.getY() + y, o.getZ() + z, Set.of(), 0, 0, false);
    }

    private static void shoot(ClientGameTestContext c, TestSingleplayerContext w, String name, double x, double y, double z, double tx, double ty, double tz) {
        w.getServer().runOnServer(s -> {
            BlockPos o = mill.min();
            double dx = tx - x, dy = ty - y - 1.62, dz = tz - z;
            player(s).teleportTo(FisherMillPortal.millLevel(s), o.getX() + x, o.getY() + y, o.getZ() + z, Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), false);
        });
        boolean again = name.equals(last);
        c.waitTicks(shot == 0 ? 80 : again ? 4 : 20);
        if (!again) w.getConnection().waitForChunksRender();
        last = name;
        c.takeScreenshot(String.format("plant_%02d_%s", shot++, name));
    }

    private static String last = "";
}
