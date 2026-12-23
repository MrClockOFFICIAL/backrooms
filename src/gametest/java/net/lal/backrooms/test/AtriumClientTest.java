package net.lal.backrooms.test;

import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.util.RandomSource;

/** An upper floor's atrium: the floor cut away over an 8 x 8 void, walled, a pool three deep at the bottom, a ladder up, a rim with railings, and the drop is survivable. */
public class AtriumClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            BackroomsGenerator.forceStairs = true;
            BackroomsGenerator.forceAtrium = true;
            Layout low = null;
            try {
                for (int t = 0; t < 12 && low == null; t++) {
                    final int tt = t;
                    Layout L = server.computeOnServer(s -> BackroomsGenerator.generateFloor(net.lal.backrooms.Level0Dimension.level(s), 300 + tt, 14, 0, 64, null, RandomSource.create(500 + tt)));
                    if (L != null && L.otherFloor != null && !L.atria.isEmpty()) low = L;
                }
            } finally {
                BackroomsGenerator.forceStairs = false;
                BackroomsGenerator.forceAtrium = false;
            }
            if (low == null) throw new AssertionError("no atrium in 12 forced sections");
            final Layout L = low;
            int[] a = L.atria.get(0);
            Layout O = L.otherFloor;
            int Fl = L.origin.getY(), Fu = O.origin.getY();
            int[] r = server.computeOnServer(s -> {
                var lv = net.lal.backrooms.Level0Dimension.level(s);
                int cx = L.origin.getX() + a[0] + 6, cz = L.origin.getZ() + a[1] + 6;
                int water = 0, ladders = 0, bars = 0, cut = 0, rim = 0;
                for (int y = Fl + 1; y <= Fl + 3; y++) if (lv.getBlockState(new BlockPos(cx, y, cz)).is(Blocks.WATER)) water++;
                for (int y = Fl + 1; y <= Fu; y++) if (lv.getBlockState(new BlockPos(L.origin.getX() + a[0] + 5, y, L.origin.getZ() + a[1] + 2)).is(Blocks.LADDER)) ladders++;
                for (int x = a[0] + 1; x <= a[0] + 10; x++) if (lv.getBlockState(new BlockPos(O.origin.getX() + x, Fu + 1, O.origin.getZ() + a[1] + 10)).is(Blocks.IRON_BARS)) bars++;
                if (lv.getBlockState(new BlockPos(cx, Fu, cz)).isAir()) cut = 1;
                if (lv.getBlockState(new BlockPos(O.origin.getX() + a[0] + 1, Fu, O.origin.getZ() + a[1] + 6)).is(BackroomsMod.LEVEL0_CARPET)) rim = 1;
                return new int[]{water, ladders, bars, cut, rim};
            });
            System.out.printf(Locale.ROOT, "[atrium] pool depth %d, ladder blocks %d (of %d), railing bars %d (of 10), floor cut %d, rim carpet %d%n", r[0], r[1], Fu - Fl, r[2], r[3], r[4]);
            if (r[0] != 3) throw new AssertionError("the pool isn't three deep: " + r[0]);
            if (r[1] != Fu - Fl) throw new AssertionError("the ladder is incomplete: " + r[1]);
            if (r[2] != 10 || r[3] != 1 || r[4] != 1) throw new AssertionError("the balcony rim, railing or cut is wrong");
            // a drop from the balcony level into the pool is survivable
            server.runCommand("gamemode survival @p");
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                var lv = net.lal.backrooms.Level0Dimension.level(s);
                p.teleportTo(lv, L.origin.getX() + a[0] + 6.5, Fu + 1.2, L.origin.getZ() + a[1] + 6.5, java.util.Set.of(), 0, 0, false);
            });
            ctx.waitTicks(100);
            float hp = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getHealth());
            boolean wet = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).isInWater());
            System.out.printf(Locale.ROOT, "[atrium] after the drop: health %.1f, in the pool %b%n", hp, wet);
            if (hp < 12f || !wet) throw new AssertionError("the drop into the pool hurt or missed: health " + hp + ", in water " + wet);
        }
    }
}
