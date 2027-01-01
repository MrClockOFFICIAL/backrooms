package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillGenerator;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.FisherMills;
import net.lal.backrooms.fisher_mill.MillAreas;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.lal.backrooms.fisher_mill.MillPlant;
import net.lal.backrooms.fisher_mill.MillPower;
import net.lal.backrooms.fisher_mill.MillRooms;
import net.lal.backrooms.fisher_mill.MillYards;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The areas put into the plain rooms: the man-lift carries you up and lets you off, the chute drops you in the basement unhurt, and the microphone sends Momo off, or brings her. */
public class MillAreasClientTest implements FabricClientGameTest {
    private static FisherMillGenerator.Mill mill;
    private static int shot;
    private static double px, py, pz;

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
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, took, blocked) -> {     // what hurt them, where and how much
            if (e instanceof ServerPlayer p && mill != null) System.out.println("[areas] hit for " + took + " by " + src.getMsgId() + " from " + src.getEntity() + " at " + p.position().subtract(Vec3.atLowerCornerOf(mill.min())));
        });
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
            shoot(c, w, "plate", 136.4, 1, 60.5, 140, 2.4, 60.5);
            shoot(c, w, "name_on_packing", 92, 36, 50, 85, 38, 50);
            shoot(c, w, "control_room", 132.6, 46, 84.5, 139, 47, 73);
            shoot(c, w, "board", 135.6, 46, 74.5, 140, 47.6, 74.5);
            shoot(c, w, "microphone", 137.3, 46, 72.9, 139.6, 46.9, 74.6);
            shoot(c, w, "windows_out", 135, 46, 74.5, 126, 46.6, 74.5);
            shoot(c, w, "windows_in", 126.5, 46, 74.5, 133, 47, 74.5);
            shoot(c, w, "lift_door", 136.5, 46, 47.6, 142, 47, 46.4);
            shoot(c, w, "chute_mouth", 137.4, 36, 76.6, 143, 36.8, 75.4);
            shoot(c, w, "chute_outside", 141.3, 36.4, 75.5, 144, 34.5, 73.6);
            shoot(c, w, "chute_end", 139.4, -6, 69.6 + 3, 143, -5, 75.5);
            shoot(c, w, "speaker", 136, 46, 63.4, 139.6, 49, 61.5);

            shoot(c, w, "kitchen", 132.8, 41, 85.6, 139, 42, 76);
            shoot(c, w, "kitchen_ovens", 136.2, 41, 75.6, 140, 41.8, 72.4);
            shoot(c, w, "kitchen_bench", 137.2, 41, 80.4, 140, 42, 78);
            shoot(c, w, "dust_door", 127.6, 56, 78.9, 131, 57, 78.9);
            shoot(c, w, "dust_room", 133.2, 56, 79, 138, 57, 74);
            line(w);
            shoot(c, w, "packing_line", lx - 1.4, 36, lz + 2.6, lx + 12, 36.4, lz);
            shoot(c, w, "packing_sewing", lx + 13.4, 36, lz + 2.8, lx + 16.6, 37, lz);
            shoot(c, w, "packing_stacks", lx + 1.5, 36, lz + 5.6, lx + 14, 36.6, lz + 9);

            BlockPos car = MillYards.cars.getFirst();
            int cx = car.getX(), cz = car.getZ();
            shoot(c, w, "dock_platform", cx + 0.5, 2, cz - 1.2, cx + 16, 2.6, cz + .5);
            shoot(c, w, "dock_car_side", cx + 5, 1, cz + 8.4, cx + 4, 2.4, cz + 3);
            shoot(c, w, "dock_in_car", cx + 1.4, 2, cz + 2, cx + 14, 2.8, cz + 2);
            shoot(c, w, "dock_door", cx + 1.5, 1, cz + 6.4, 2, 2.6, cz + 1);
            shoot(c, w, "scale_plate", 12.4, 1, 46.5, 9, 1, 37);
            shoot(c, w, "scale_office", 11, 1, 40.6, 17, 2, 37);
            shoot(c, w, "scale_dial", 18.4, 1, 37.6, 16.5, 2.2, 36.5);
            shoot(c, w, "tunnel_down", 81.6, -6, 6.2, 79.2, -6, 5.4);
            shoot(c, w, "tunnel", 60.5, -11.4, 5.5, 50, -11, 5.2);
            shoot(c, w, "tunnel_corner", 33.4, -11.4, 5.5, 30.6, -11, 6.5);
            shoot(c, w, "tunnel_up", 28.6, -6, 94.7, 31.4, -5.4, 95.5);
            shoot(c, w, "cave_in", 137.6, -6, 87.6, 139.2, -5.2, 93);

            BlockPos o = mill.min(), board = MillPlant.boards(o).get(0), mic = MillAreas.microphone(o);
            // no power: down the lift hand under hand, unhurt, and nothing from the microphone
            w.getServer().runOnServer(s -> {
                player(s).setGameMode(GameType.SURVIVAL);
                player(s).setHealth(20);
                at(s, 142.5, 60, 46.5);
                MillAreas.speak(FisherMillPortal.millLevel(s), mic, player(s), .99f);
                check(MillAreas.lastFloor == null, "it worked with no power");
            });
            c.waitTicks(20);
            double a = where(w)[1];
            c.waitTicks(40);
            double sink = (a - where(w)[1]) / 40;
            BackroomsMod.LOGGER.info("[areas] down the still lift at {} a tick", sink);
            check(sink > .1 && sink < .2, "down the still lift at " + sink + " a tick");
            // power
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                for (int k = 0; k < 4; k++) MillPlant.heat(l, o, k);
                l.getBlockState(board).useWithoutItem(l, player(s), hit(board));
                check(MillPower.get(l).running(o, 0), "no power");
                check(l.getBlockState(o.offset(142, 46, 46)).getValue(MillBlocks.ON) && !l.getBlockState(MillAreas.panel(o, 9)).getValue(MillBlocks.ON), "the lift should be going, and nothing on 9");
                at(s, 142.5, 36.1, 46.5);
            });
            c.waitTicks(20);
            a = where(w)[1];
            c.waitTicks(20);
            double rise = (where(w)[1] - a) / 20;
            BackroomsMod.LOGGER.info("[areas] up the lift at {} a tick", rise);
            check(rise > .15 && rise < .21, "up the lift at " + rise + " a tick");
            for (int i = 0; i < 200 && where(w)[1] < 52; i++) c.waitTicks(1);
            face(w, 90);                                                                          // off at the next floor, by walking
            c.getInput().holdKeyFor(o2 -> o2.keyUp, 45);
            c.waitTicks(20);
            where(w);
            BackroomsMod.LOGGER.info("[areas] got off at {}, {}, {}", px, py, pz);
            check(px < 141.8 && Math.abs(py - 56) < .6, "didn't get off on 12: " + px + ", " + py + ", " + pz);
            w.getServer().runOnServer(s -> { check(player(s).getHealth() >= 20, "hurt on the lift: " + player(s).getHealth()); at(s, 142.5, 62, 46.5); });
            c.waitTicks(90);
            w.getServer().runOnServer(s -> { check(player(s).getHealth() < 20, "nothing at the top of the lift"); player(s).setHealth(20); at(s, 140.6, 36, 75.5); });
            // down the chute
            face(w, -90);
            c.getInput().holdKeyFor(o2 -> o2.keyUp, 12);
            int t = 0;
            for (; t < 400 && where(w)[1] > -5.9; t++) c.waitTicks(1);
            c.waitTicks(20);
            where(w);
            BackroomsMod.LOGGER.info("[areas] down the chute in {} ticks, out at {}, {}, {}", t, px, py, pz);
            check(t < 200 && py > -6.2 && py < -5.5 && pz < 74.4, "not out of the chute: " + px + ", " + py + ", " + pz);
            w.getServer().runOnServer(s -> check(player(s).getHealth() >= 20, "hurt in the chute: " + player(s).getHealth()));

            // the microphone: off to 3 with her, and the second time up here
            MillAreas.MIC_WAIT = 0;
            MomoEntity[] momo = new MomoEntity[1];
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                at(s, 137.5, 46, 74.5);
                MillAreas.speak(l, mic, player(s), .99f);
                check(MillAreas.lastFloor == null, "it spoke to no floor in particular");
                l.getBlockState(MillAreas.panel(o, 3)).useWithoutItem(l, player(s), hit(MillAreas.panel(o, 3)));
                l.getBlockState(MillAreas.panel(o, 4)).useWithoutItem(l, player(s), hit(MillAreas.panel(o, 4)));
                l.getBlockState(MillAreas.panel(o, 3)).useWithoutItem(l, player(s), hit(MillAreas.panel(o, 3)));
                int on = 0;
                for (int n = 1; n <= 15; n++) if (l.getBlockState(MillAreas.panel(o, n)).getValue(MillAreas.PICKED)) on++;
                check(on == 1, on + " floors picked");
                momo[0] = put(l, 134.5, 16, 62.5);                                                // a floor above it: down the stair she goes (she can't slide 3's taped door)
                MillAreas.speak(l, mic, player(s), .11f);
                check(Integer.valueOf(3).equals(MillAreas.lastFloor) && MillAreas.lastSent == 1, "the first call went to " + MillAreas.lastFloor + ", " + MillAreas.lastSent + " sent");
            });
            double near = near(c, w, momo, 136.5, 11, 62.5);
            check(near < 3, "she didn't go where the voice was: " + near);
            w.getServer().runOnServer(s -> {
                ServerLevel l = FisherMillPortal.millLevel(s);
                if (!momo[0].isRemoved()) momo[0].discard();
                momo[0] = put(l, 134.5, 46, 62.5);
                MillAreas.speak(l, mic, player(s), .19f);
                check(MillAreas.lastFloor == null && MillAreas.lastSent == 1, "the second call, at one in five, went to " + MillAreas.lastFloor);
            });
            near = near(c, w, momo, 136.5, 46, 74.5);
            check(near < 3, "she didn't come to the control room: " + near);
            w.getServer().runOnServer(s -> { if (!momo[0].isRemoved()) momo[0].discard(); player(s).setGameMode(GameType.SPECTATOR); });
            rooms(c, w, o);
            yards(c, w, o, cx, cz);
            for (int k = 0; k < 14; k++) shoot(c, w, "lift_going", 137.2, 46, 46.5, 142.5, 47.6, 46.5);
        } finally { MillPlant.WARM = 300; MillAreas.MIC_WAIT = 200; }
    }

    private static int lx, lz;

    /** Where the packing line starts, from the mill's corner. */
    private static void line(TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> {
            ServerLevel l = FisherMillPortal.millLevel(s);
            int n = 0;
            for (BlockPos q : BlockPos.betweenClosed(mill.min().offset(80, 36, 38), mill.min().offset(130, 36, 86))) {
                BlockState b = l.getBlockState(q);
                if (b.is(MillRooms.PACK_BELT)) { n++; if (b.getValue(MillRooms.HEAD)) { lx = q.getX() - mill.min().getX(); lz = q.getZ() - mill.min().getZ(); } }
            }
            check(n == 26 && lx > 0, "the packing line's " + n + " long");
        });
    }

    /** The packing line runs with its floor; and the dust room goes up at a flame, hurts a little, clears, and fills again. */
    private static void rooms(ClientGameTestContext c, TestSingleplayerContext w, BlockPos o) {
        BlockPos[] breaker = new BlockPos[1];
        w.getServer().runOnServer(s -> {
            ServerLevel l = FisherMillPortal.millLevel(s);
            for (BlockPos q : BlockPos.betweenClosed(o.offset(80, 36, 38), o.offset(141, 38, 87))) if (l.getBlockState(q).is(MillBlocks.BREAKER)) breaker[0] = q.immutable();
            check(breaker[0] != null, "no breaker on 8");
            l.getBlockState(breaker[0]).useWithoutItem(l, player(s), hit(breaker[0]));
            check(MillPower.get(l).running(o, 8) && l.getBlockState(o.offset(lx, 36, lz)).getValue(MillBlocks.ON), "the packing line isn't running");
            check(l.getBlockState(MillAreas.panel(o, 8)).getValue(MillBlocks.ON), "no lamp for 8 in the control room");
        });
        for (int k = 0; k < 14; k++) shoot(c, w, "packing_going", lx + 13.4, 36, lz + 2.8, lx + 16.6, 37, lz);
        shoot(c, w, "board_lit", 135.6, 46, 74.5, 140, 47.6, 74.5);
        BlockPos in = o.offset(135, 56, 78);
        int settle = MillRooms.SETTLE;
        MillRooms.SETTLE = 160;
        w.getServer().runOnServer(s -> {
            ServerLevel l = FisherMillPortal.millLevel(s);
            ServerPlayer p = player(s);
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(20);
            check(l.getBlockState(in.above()).is(MillRooms.AIR) && !l.getBlockState(in.above()).getValue(MillRooms.THIN), "no flour in the air");
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.REDSTONE_TORCH));
            at(s, 135.5, 56, 78.5);
        });
        c.waitTicks(20);
        w.getServer().runOnServer(s -> { check(MillRooms.blasts == 0, "it went up with no flame"); player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH)); });
        c.waitTicks(4);
        c.takeScreenshot("areas_90_flash");
        c.waitTicks(8);
        c.takeScreenshot("areas_91_after");
        w.getServer().runOnServer(s -> {
            ServerLevel l = FisherMillPortal.millLevel(s);
            float h = player(s).getHealth();
            BackroomsMod.LOGGER.info("[areas] the dust room went up {} times, {} health left", MillRooms.blasts, h);
            check(MillRooms.blasts == 1 && h < 20 && h >= 15, "went up " + MillRooms.blasts + " times, " + h + " health left");
            check(l.getBlockState(in.above()).getValue(MillRooms.THIN), "the air didn't clear");
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        c.waitTicks(200);
        w.getServer().runOnServer(s -> {
            ServerLevel l = FisherMillPortal.millLevel(s);
            check(MillRooms.blasts == 1 && !l.getBlockState(in.above()).getValue(MillRooms.THIN), "the flour didn't settle back");
            at(s, 128.5, 56, 70.5);
            l.setBlockAndUpdate(in, net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState());                                     // and one set down in there, with nobody near
            check(MillRooms.blasts == 2, "a torch on the floor didn't set it off: " + MillRooms.blasts);
            l.setBlockAndUpdate(in, MillRooms.AIR.defaultBlockState());
            player(s).setGameMode(GameType.SPECTATOR);
            MillRooms.SETTLE = settle;
        });
    }

    /** Through a grain car on foot; onto the scale; the length of the tunnel, crouched; and into the flour, that closes up again. */
    private static void yards(ClientGameTestContext c, TestSingleplayerContext w, BlockPos o, int cx, int cz) {
        MillYards.GHOST = 0;
        int back = MillYards.BACK;
        MillYards.BACK = 40;
        w.getServer().runOnServer(s -> { player(s).setGameMode(GameType.SURVIVAL); player(s).setHealth(20); at(s, cx + .6, 2, cz + 2); });
        c.waitTicks(20);
        face(w, -90);
        c.getInput().holdKeyFor(o2 -> o2.keyUp, 60);
        where(w);
        BackroomsMod.LOGGER.info("[areas] through a grain car to {}, {}, {} (it starts at {})", px, py, pz, cx);
        check(px > cx + 9, "stuck in a grain car at " + (px - cx));
        w.getServer().runOnServer(s -> at(s, 8.5, 1, 40.5));
        c.waitTicks(40);
        int[] load = new int[2];
        w.getServer().runOnServer(s -> { load[0] = FisherMillPortal.millLevel(s).getBlockState(o.offset(MillYards.DIAL_AT)).getValue(MillYards.LOAD); at(s, 18.5, 1, 37.5); });
        c.waitTicks(40);
        w.getServer().runOnServer(s -> { load[1] = FisherMillPortal.millLevel(s).getBlockState(o.offset(MillYards.DIAL_AT)).getValue(MillYards.LOAD); MillYards.GHOST = 1; });
        check(load[0] == 2 && load[1] == 0, "the scale said " + load[0] + " with somebody on it, and " + load[1] + " with nobody");
        c.waitTicks(70);
        w.getServer().runOnServer(s -> {
            int n = FisherMillPortal.millLevel(s).getBlockState(o.offset(MillYards.DIAL_AT)).getValue(MillYards.LOAD);
            check(n > 0, "nothing ever steps on it");
            MillYards.GHOST = 0;
        });
        shoot(c, w, "scale_ghost", 18.4, 1, 37.6, 16.5, 2.2, 36.5);
        // the tunnel: crouched, from the first ladder to the corner, and from the corner to the second; then up it
        w.getServer().runOnServer(s -> at(s, 79.5, -11, 5.5));
        c.getInput().holdKey(o2 -> o2.keyShift);
        c.waitTicks(15);
        face(w, 90);
        c.getInput().holdKeyFor(o2 -> o2.keyUp, 120);
        where(w);
        double got = 79.5 - px;
        BackroomsMod.LOGGER.info("[areas] crouched {} blocks along the tunnel in six seconds, at {}", got, py);
        check(got > 5 && py < -10.5, "stuck in the tunnel after " + got);
        w.getServer().runOnServer(s -> at(s, 31.5, -11, 90.5));
        c.waitTicks(10);
        face(w, 0);
        c.getInput().holdKeyFor(o2 -> o2.keyUp, 100);
        c.getInput().releaseKey(o2 -> o2.keyShift);
        c.waitTicks(4);
        c.getInput().holdKeyFor(o2 -> o2.keyJump, 90);
        where(w);
        BackroomsMod.LOGGER.info("[areas] up the ladder by the den to {}, {}, {}", px, py, pz);
        check(py > -7.2, "can't get up out of the tunnel: " + px + ", " + py + ", " + pz);
        // the flour
        w.getServer().runOnServer(s -> {
            ServerLevel l = FisherMillPortal.millLevel(s);
            at(s, 139, -6, 92.6);
            for (int y = -6; y <= -5; y++) for (int z = 93; z <= 95; z++) player(s).gameMode.destroyBlock(o.offset(138, y, z));
            check(!l.getBlockState(o.offset(138, -6, 94)).is(MillYards.FLOUR), "the flour can't be dug");
            at(s, 138.5, -6, 95.5);
        });
        c.waitTicks(140);
        w.getServer().runOnServer(s -> {
            ServerLevel l = FisherMillPortal.millLevel(s);
            check(l.getBlockState(o.offset(138, -6, 93)).is(MillYards.FLOUR) || l.getBlockState(o.offset(138, -5, 93)).is(MillYards.FLOUR), "it didn't slide back in behind");
            check(!l.getBlockState(o.offset(138, -6, 95)).is(MillYards.FLOUR) && player(s).getHealth() >= 20, "it came in on top of them: " + player(s).getHealth());
            player(s).setGameMode(GameType.SPECTATOR);
        });
        shoot(c, w, "in_the_flour", 138.5, -6, 95.5, 138.5, -5, 93);
        MillYards.BACK = back;
        MillYards.GHOST = 1 / 300f;
    }

    private static MomoEntity put(ServerLevel l, double x, double y, double z) {
        MomoEntity m = MomoEntities.MOMO.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        m.snapTo(mill.min().getX() + x, mill.min().getY() + y, mill.min().getZ() + z, 0, 0);
        l.addFreshEntity(m);
        return m;
    }

    private static double near(ClientGameTestContext c, TestSingleplayerContext w, MomoEntity[] m, double x, double y, double z) {
        double[] d = {99};
        for (int i = 0; i < 60 && d[0] >= 3; i++) {
            c.waitTicks(10);
            w.getServer().runOnServer(s -> d[0] = Math.min(d[0], m[0].position().distanceTo(new Vec3(mill.min().getX() + x, mill.min().getY() + y, mill.min().getZ() + z))));
        }
        return d[0];
    }

    private static double[] where(TestSingleplayerContext w) {
        w.getServer().runOnServer(s -> { ServerPlayer p = player(s); px = p.getX() - mill.min().getX(); py = p.getY() - mill.min().getY(); pz = p.getZ() - mill.min().getZ(); });
        return new double[]{px, py, pz};
    }

    private static void face(TestSingleplayerContext w, float yaw) {
        where(w);
        w.getServer().runOnServer(s -> player(s).teleportTo(FisherMillPortal.millLevel(s), mill.min().getX() + px, mill.min().getY() + py, mill.min().getZ() + pz, Set.of(), yaw, 0, false));
    }

    private static void built(ServerLevel l) {
        BlockPos o = mill.min();
        for (int n = 1; n <= 15; n++) check(l.getBlockState(MillAreas.panel(o, n)).is(MillAreas.PANEL) && l.getBlockState(MillAreas.panel(o, n)).getValue(MillAreas.FLOOR) == n, "no lamp for floor " + n);
        check(l.getBlockState(MillAreas.microphone(o)).is(MillAreas.MIC), "no microphone");
        int[] n = new int[4];
        for (BlockPos q : BlockPos.betweenClosed(o.offset(0, -7, 0), o.offset(149, 75, 124))) {
            BlockState s = l.getBlockState(q);
            if (s.is(MillAreas.LIFT)) n[0]++; else if (s.is(MillAreas.CHUTE)) n[1]++; else if (s.is(MillAreas.SPEAKER)) n[2]++;
            else if (s.is(MillBlocks.SIGNS) && s.getValue(MillBlocks.SIGN) >= MillBlocks.PLATE) n[3]++;
        }
        BackroomsMod.LOGGER.info("[areas] {} of lift, {} of chute, {} loudspeakers, {} signs with the name", n[0], n[1], n[2], n[3]);
        check(n[0] == 34 && n[1] == 43, "cut into: " + n[0] + " of lift, " + n[1] + " of chute");
        check(n[2] >= 14, n[2] + " loudspeakers");
        check(n[3] >= 5, "the name's missing: " + n[3]);
        Set<BlockPos> walked = MillPlanClientTest.walk(l, mill, mill.innerHole().east(), "");
        for (int f : new int[]{8, 9, 10, 12, 13, 14}) check(walked.contains(o.offset(140, (f - 1) * 5 + 1, 46)), "nobody can get to the lift on " + f);
        check(walked.contains(o.offset(137, 46, 74)) || walked.contains(o.offset(136, 46, 74)), "nobody can get to the control room's desk");
        check(walked.contains(o.offset(140, 36, 75)), "nobody can get to the chute");
        check(walked.contains(o.offset(143, -6, 73)), "nobody can get away from the end of the chute");
        check(walked.contains(o.offset(136, 41, 78)) && walked.contains(o.offset(135, 56, 78)), "nobody can get into the kitchen, or the dust room");
        // a floor under every room (the drop holes, the lift's and the chute's own openings aside), and nothing that hides the floor under it
        java.util.List<String> gaps = new java.util.ArrayList<>();
        for (var r : net.lal.backrooms.fisher_mill.MillLayout.ROOMS) {
            if (r.floor() < 1) continue;
            int fy = net.lal.backrooms.fisher_mill.MillLayout.floorY(r.floor());
            for (int x = r.x0(); x <= r.x1(); x++) for (int z = r.z0(); z <= r.z1(); z++) {
                BlockPos q = o.offset(x, fy, z);
                var under = l.getBlockState(q);
                var over = l.getBlockState(q.above());
                boolean hides = !(over.getBlock() instanceof net.minecraft.world.level.block.SlabBlock) && over.canOcclude() && !over.isSolidRender() && Block.isShapeFullBlock(over.getFaceOcclusionShape(net.minecraft.core.Direction.DOWN));
                if ((under.getCollisionShape(l, q).isEmpty() && r.floor() < 9 || hides) && gaps.size() < 40) gaps.add(x + "," + fy + "," + z + " " + under.getBlock() + " under " + over.getBlock());
            }
        }
        BackroomsMod.LOGGER.info("[areas] gaps in the floors: {}", gaps);
        // nothing in the mill that whoever's after you takes for open floor, and gets stuck on
        java.util.Set<net.minecraft.world.level.block.state.BlockState> all = new java.util.HashSet<>();
        for (BlockPos q : BlockPos.betweenClosed(o.offset(0, -12, 0), o.offset(149, 76, 124))) all.add(l.getBlockState(q));
        var mid = Block.box(3.2, 9.6, 3.2, 12.8, 16, 12.8);
        java.util.Set<String> traps = new java.util.TreeSet<>();
        for (var st : all)
            if (st.isPathfindable(net.minecraft.world.level.pathfinder.PathComputationType.LAND)
                    && net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(st.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO), mid, net.minecraft.world.phys.shapes.BooleanOp.AND)) traps.add(st.getBlock().toString());
        BackroomsMod.LOGGER.info("[areas] taken for open floor, of {} kinds of block: {}", all.size(), traps);
        check(traps.isEmpty(), "whoever's after you would get stuck on " + traps);
        check(gaps.isEmpty(), "gaps in the floors: " + gaps);
        for (int x = 5; x <= 10; x++) for (int z = 31; z <= 44; z++) for (int y = 1; y <= 3; y++) check(l.getBlockState(o.offset(x, y, z)).getCollisionShape(l, o.offset(x, y, z)).isEmpty() || net.lal.backrooms.fisher_mill.MillLayout.column(net.lal.backrooms.fisher_mill.MillLayout.room(1, "STORE-NW"), x, z), "something stands on the scale at " + x + ", " + z + ": " + l.getBlockState(o.offset(x, y, z)));
        BackroomsMod.LOGGER.info("[areas] {} grain cars at {}", MillYards.cars.size(), MillYards.cars);
        check(!MillYards.cars.isEmpty(), "no grain cars");
        for (BlockPos q : MillYards.cars) check(walked.contains(o.offset(q).offset(5, 1, 1)) || walked.contains(o.offset(q).offset(5, 1, 2)), "nobody can get into the car at " + q);
        check(l.getBlockState(o.offset(MillYards.DIAL_AT)).is(MillYards.DIAL) && walked.contains(o.offset(18, 1, 37)), "nobody can get to the scale's dial");
        check(walked.contains(o.offset(80, -6, 5)) && walked.contains(o.offset(30, -6, 95)), "nobody can get to the tunnel's ladders");
        check(l.getBlockState(o.offset(MillYards.BURIED)).is(BackroomsMod.RUSTED_CHEST) && walked.contains(o.offset(139, -6, 106)), "nobody can dig to the buried chest");
        check(!walked.contains(o.offset(142, 46, 46)), "something that isn't a player can get into the lift");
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
        c.takeScreenshot(String.format("areas_%02d_%s", shot++, name));
    }

    private static String last = "";
}
