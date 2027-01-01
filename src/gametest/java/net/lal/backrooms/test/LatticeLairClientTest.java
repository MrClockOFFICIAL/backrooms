package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.lattice.Lair;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.LatticeBlocks;
import net.lal.backrooms.lattice.OosnaDen;
import net.lal.backrooms.lattice.Wreck;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The new Lattice: every room of Oosna's lair can be walked to from the hole in the roof, the wrecks are where they're said to be and rare enough, and what it all looks like. */
public class LatticeLairClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static final String[] ROOMS = {"the row", "the feeding room", "the watching room", "the store", "the room that was his", "the warren", "its lookout", "the cage's door"};
    private static final int[][] PLACES = {{100, 58, 40}, {60, 60, 45}, {60, 34, 85}, {41, 40, 92}, {13, 40, 97}, {36, 35, 81}, {41, 30, 67}, {53, 10, 59}};

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode spectator @p");
            int[] o = server.computeOnServer(s -> OosnaDen.origin(Lattice.level(s).getSeed()));
            server.computeOnServer(s -> {
                ServerLevel L = Lattice.level(s);
                Lattice.ensureAround(L, o[0] + 60, o[2] + 60, 5);
                walk(L, o);
                chests(L, o);
                wrecks(L);
                return 0;
            });
            // ---- pictures: the lair from outside, then room by room
            Object[][] shots = {{"lair_roof", 4., 90., 26., -145f, 28f}, {"lair_drop", 24.5, 70., 15.5, 135f, -12f}, {"lair_passage", 30.5, 69., 13., -90f, 14f}, {"lair_row", 101., 59., 12., 0f, 4f},
                    {"lair_row_2", 101., 62., 64., 160f, 16f}, {"lair_feeding", 53.5, 60., 52.5, -45f, 22f}, {"lair_shaft", 59.5, 61.5, 57.2, 0f, 82f}, {"lair_watching", 60., 35., 91.5, 180f, 8f}, {"lair_slit", 59.5, 34., 80.3, 180f, 46f},
                    {"lair_store", 32.5, 40., 101.5, -145f, 14f}, {"lair_his", 24.5, 40.5, 102.5, 150f, 14f}, {"lair_warren", 12.5, 25., 72.5, -90f, 0f}, {"lair_reveal", 34.5, 12., 59.5, -90f, 4f}, {"lair_hall", 46.5, 10., 72.5, -140f, -10f},
                    {"lair_hall_down", 46., 44., 46., -45f, 48f}, {"lair_scratches", 60.7, 9.9, 59.5, -90f, 4f}, {"lair_outside", -46., 96., -30., -52f, 14f}, {"lair_outside", -46., 96., -30., -52f, 14f}};
            for (Object[] q : shots) at(server, ctx, (String) q[0], o[0] + (double) q[1], o[1] + (double) q[2], o[2] + (double) q[3], (float) q[4], (float) q[5]);
            // ---- the Lattice itself
            at(server, ctx, "lattice_in", 24.5, 108, 6.5, -90, 0);
            at(server, ctx, "lattice_over", 120, 150, 90, 135, 30);
            at(server, ctx, "lattice_up", 30, 300, 30, 20, -70);
            at(server, ctx, "lattice_along", 400, 205, 330, -40, 12);
            at(server, ctx, "lattice_down", 700, 640, 260, 60, 55);
            // ---- a wreck of every kind
            boolean[] seen = new boolean[Wreck.FROM.length];
            for (int i = 0; i < 40; i++) {
                int n = i;
                Wreck.Spot w = server.computeOnServer(s -> Wreck.in(Lattice.level(s).getSeed(), n % 7, n / 7));
                if (seen[w.kind()]) continue;
                seen[w.kind()] = true;
                server.computeOnServer(s -> { Lattice.ensureAround(Lattice.level(s), w.x(), w.z(), 2); return 0; });
                at(server, ctx, "wreck_" + w.kind(), w.x() + 7.5, w.y() + 2.2, w.z() + 8.5, 138, 10);
            }
            at(server, ctx, "wreck_far", server.computeOnServer(s -> Wreck.in(Lattice.level(s).getSeed(), 0, 0)).x() + 30, server.computeOnServer(s -> Wreck.in(Lattice.level(s).getSeed(), 0, 0)).y() + 14,
                    server.computeOnServer(s -> Wreck.in(Lattice.level(s).getSeed(), 0, 0)).z() + 34, 139, 18);
        }
    }

    private static void at(TestServerContext server, ClientGameTestContext ctx, String name, double x, double y, double z, float yaw, float pitch) {
        long took = server.computeOnServer(s -> {
            long t = System.nanoTime();
            Lattice.ensureAround(Lattice.level(s), x, z, 6);
            return (System.nanoTime() - t) / 1000000;
        });
        System.out.println("[lair] " + name + ": the ground was there in " + took + " ms");
        server.computeOnServer(s -> { BackroomsDims.send(s.getPlayerList().getPlayers().get(0), Lattice.level(s), x, y, z, yaw); return 0; });
        server.runCommand(String.format("execute in backrooms:lattice run tp @p %f %f %f %f %f", x, y, z, yaw, pitch));
        ctx.waitTicks(80);
        try { ctx.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), 400); } catch (AssertionError e) { System.out.println("[lair] not everything drawn for " + name); }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    // ------------------------------------------------------------------ on foot

    private static boolean open(ServerLevel L, BlockPos p) {
        BlockState s = L.getBlockState(p);
        return s.getBlock() instanceof DoorBlock || s.getBlock() instanceof LadderBlock || !s.is(Blocks.IRON_BARS) && (s.getCollisionShape(L, p).isEmpty() || s.getCollisionShape(L, p).max(net.minecraft.core.Direction.Axis.Y) < .3);
    }

    /** Walks from the pile under the hole: a step or a jump up, a drop of three down, ladders. */
    private static void walk(ServerLevel L, int[] o) {
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        Map<BlockPos, Integer> seen = new HashMap<>();
        BlockPos from = new BlockPos(o[0] + 18, o[1] + 74, o[2] + 7);
        q.add(from);
        seen.put(from, 0);
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            java.util.List<BlockPos> next = new java.util.ArrayList<>();
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -3; dy--) {
                BlockPos n = p.relative(d).above(dy);
                if (!open(L, n) || !open(L, n.above())) { if (dy <= 0) break; else continue; }
                if (dy == 1 && !open(L, p.above(2))) continue;
                if (!open(L, n.below()) || L.getBlockState(n).getBlock() instanceof LadderBlock) { next.add(n); break; }
            }
            if (L.getBlockState(p).getBlock() instanceof LadderBlock || L.getBlockState(p.below()).getBlock() instanceof LadderBlock) for (int s = -1; s <= 1; s += 2) if (open(L, p.above(s))) next.add(p.above(s));
            for (BlockPos n : next) if (n.getX() >= o[0] && n.getX() < o[0] + Lair.W && n.getZ() >= o[2] && n.getZ() < o[2] + Lair.W && seen.putIfAbsent(n.immutable(), seen.get(p) + 1) == null) q.add(n.immutable());
        }
        StringBuilder b = new StringBuilder();
        String missing = "";
        for (int i = 0; i < ROOMS.length; i++) {
            Integer d = seen.get(new BlockPos(o[0] + PLACES[i][0], o[1] + PLACES[i][1], o[2] + PLACES[i][2]));
            b.append(ROOMS[i]).append(' ').append(d).append(", ");
            if (d == null) missing += ROOMS[i] + ", ";
        }
        System.out.println("[lair] steps from the hole: " + b + "places reached " + seen.size());
        check(missing.isEmpty(), "can't be walked to: " + missing);
        int bars = 0, gone = 0;
        for (var e : Lair.late().entrySet()) {
            int[] a = Lair.place(e.getKey());
            bars++;
            if (L.getBlockState(new BlockPos(o[0] + a[0], o[1] + a[1], o[2] + a[2])).getBlock() != e.getValue().getBlock()) gone++;
        }
        System.out.println("[lair] things put in " + bars + ", missing " + gone);
        check(gone == 0, gone + " things of the lair's are missing");
        check(!OosnaDen.cageBroken(L), "his cage should be whole");
        for (int[] g : Lair.GAPS) for (int y = Lattice.MIN_Y; y < o[1] + 30; y++) check(L.getBlockState(new BlockPos(o[0] + g[0] + 1, y, o[2] + g[1] + 1)).isAir(), "the gap at " + g[0] + ", " + g[1] + " is stopped up at " + (y - o[1]));
    }

    private static void chests(ServerLevel L, int[] o) {
        int n = 0, alloy = 0;
        for (int x = 0; x < Lair.W; x++) for (int z = 0; z < Lair.W; z++) for (int y : new int[]{40, 70}) {
            if (!(L.getBlockEntity(new BlockPos(o[0] + x, o[1] + y, o[2] + z)) instanceof Container c)) continue;
            n++;
            check(!c.isEmpty(), "an empty box at " + x + ", " + y + ", " + z);
            for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(net.lal.backrooms.clock.ClockBlocks.SHIELDED_ALLOY.asItem())) alloy += c.getItem(i).getCount();
        }
        System.out.println("[lair] boxes " + n + ", alloys " + alloy);
        check(alloy == 1, "there should be one Shielded Anomalous Alloy, not " + alloy);
    }

    private static void wrecks(ServerLevel L) {
        double near = 0;
        int n = 0;
        for (int x = -15000; x < 15000; x += 700) for (int z = -15000; z < 15000; z += 700) {
            Wreck.Spot w = Wreck.nearest(L.getSeed(), x, z);
            near += Math.hypot(w.x() - x, w.z() - z);
            n++;
        }
        System.out.println("[lair] the nearest wreck is " + Math.round(near / n) + " blocks away, on average");
        Wreck.Spot w = Wreck.in(L.getSeed(), 0, 0);
        Lattice.ensureAround(L, w.x(), w.z(), 2);
        check(L.getBlockEntity(new BlockPos(w.x() - 7, w.y(), w.z() - 7)) instanceof Container c && !c.isEmpty(), "a wreck has a barrel with something in it");
        check(!L.getBlockState(new BlockPos(w.x() - 4, w.y() - 1, w.z() - 4)).isAir() && !L.getBlockState(new BlockPos(w.x() - 4, w.y() - 1, w.z() - 4)).is(LatticeBlocks.GRAY), "a wreck has its own floor");
    }
}
