package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.UpperFloors;
import net.lal.backrooms.level0.L0Check;
import net.lal.backrooms.level0.L0Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * [BRIEF 28 Dec] Hundreds of sections built for real, in blocks of sixteen all over the level and in any order, so that they meet each other every way round;
 * each is looked over by the validator the moment it's finished. Not one hole. This one is Rooms; {@link L0ManyOpenClientTest} and {@link L0ManyHybridClientTest}.
 */
public class L0ManyClientTest implements FabricClientGameTest {
    static final int BLOCKS = 44, SIDE = 4;

    L0Style style() { return L0Style.ROOMS; }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        L0Style st = style();
        L0Style.force = st;
        Random r = new Random(4000 + st.ordinal());
        L0Check.SEEN.clear();
        L0Check.floors = 0;
        L0Check.nanos = 0;
        int[] n = {0, 0};
        long[] ns = {0};
        java.util.Map<String, Object[]> bare = new java.util.TreeMap<>();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runCommand("gamemode spectator @a");
            for (int b = 0; b < BLOCKS; b++) {
                int ax = 200 + (b % 8) * 9, az = -300 + (b / 8) * 9;
                List<int[]> order = new ArrayList<>();
                for (int i = 0; i < SIDE; i++) for (int j = 0; j < SIDE; j++) order.add(new int[]{ax + i, az + j});
                Collections.shuffle(order, r);
                for (int[] c : order) {
                    long roll = r.nextLong();
                    boolean up = r.nextInt(4) == 0;
                    server.runOnServer(s -> {
                        ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                        long t0 = System.nanoTime();
                        Layout l = BackroomsGenerator.generateFloor(L, c[0], c[1], 0, 64, null, RandomSource.create(roll));
                        ns[0] += System.nanoTime() - t0;
                        if (l != null) { n[0]++; bareTops(L, l, bare); }
                        if (up && UpperFloors.step(L, c[0], c[1], 64, 1, RandomSource.create(roll + 1))) n[1]++;
                    });
                }
                ctx.waitTicks(4);                                                    // (so what's built is saved, and let go of)
                if (b % 11 == 10) System.out.println("[many] " + st + ": " + n[0] + " sections, wrong so far: " + L0Check.SEEN);
            }
            System.out.printf("[many] %s: %d sections and %d floors in all looked over, %d ms a section; wrong: %s%n", st, n[0], L0Check.floors, ns[0] / 1_000_000 / Math.max(1, n[0]), L0Check.SEEN);
            if (n[0] < BLOCKS * SIDE * SIDE * 9 / 10) throw new AssertionError("only " + n[0] + " sections were built");
            bare.forEach((k, v) -> System.out.println("[many] no crown: " + k + " x" + v[0] + ", " + v[1]));
            if (!bare.isEmpty()) throw new AssertionError("walls with no crown molding under the ceiling: " + bare.keySet());
            if (!L0Check.SEEN.isEmpty()) throw new AssertionError("what was built isn't what was planned: " + L0Check.SEEN);
        } finally {
            L0Style.force = null;
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    /** Wall tops right under the ceiling that have no crown molding: what they are, how many, and where the first few stand. */
    static void bareTops(ServerLevel level, Layout L, java.util.Map<String, Object[]> out) {
        var q = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int x = 0; x < BackroomsGenerator.TILE; x++) for (int z = 0; z < BackroomsGenerator.TILE; z++) for (int y = 2; y <= 13; y++) {
            var b = level.getBlockState(q.set(L.origin.getX() + x, L.origin.getY() + y, L.origin.getZ() + z));
            if (!net.lal.backrooms.BackroomsMod.isWallpaper(b) || net.lal.backrooms.BackroomsMod.CROWNS.contains(b.getBlock())) continue;
            if (b.getBlock() instanceof net.lal.backrooms.DoorFrameBlock && b.getValue(net.lal.backrooms.DoorFrameBlock.TRIM) == net.lal.backrooms.DoorFrameBlock.Trim.CROWN) continue;
            var over = level.getBlockState(q.move(0, 1, 0));
            if (!over.is(net.lal.backrooms.BackroomsMod.LEVEL0_CEILING_TILE) && !over.is(net.lal.backrooms.BackroomsMod.LEVEL0_LIGHT) && !over.is(net.lal.backrooms.BackroomsMod.LEVEL0_FLICKERING_LIGHT)) continue;
            if (net.lal.backrooms.BackroomsMod.isWallpaper(level.getBlockState(q.move(0, 1, 0)))) continue;      // (a lamp set in a wall, as over the pools)
            String k = (net.lal.backrooms.BackroomsMod.BASEBOARDS.contains(b.getBlock()) ? "baseboard" : b.getBlock() instanceof net.lal.backrooms.DoorFrameBlock ? "door frame" : "plain paper")
                    + " (floor " + L.fy(x, z) + ", ceiling " + L.ceil[x][z] + ", air " + L.airTop[x][z] + ", at " + (y - L.fy(x, z)) + ")";
            Object[] o = out.computeIfAbsent(k, i -> new Object[]{0, ""});
            o[0] = (int) o[0] + 1;
            if (((String) o[1]).length() < 90) o[1] = o[1] + "[" + L.tileX + "," + L.tileZ + "] " + x + "," + y + "," + z + "; ";
        }
    }
}
