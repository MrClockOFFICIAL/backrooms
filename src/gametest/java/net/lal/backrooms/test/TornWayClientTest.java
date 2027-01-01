package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillPortal;
import net.lal.backrooms.fisher_mill.TearBlocks;
import net.lal.backrooms.fisher_mill.TornWay;
import net.lal.backrooms.level0.L0Style;
import net.lal.backrooms.pipes.Maze;
import net.lal.backrooms.pipes.PipeDreams;
import net.lal.backrooms.pipes.Rooms;
import net.lal.backrooms.pipes.client.HeldPicture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The walls torn open into the Fisher Mill: how rare they are, that the plans round them hold together, walking in from Level 0 and from Pipe Dreams without a loading screen, and that there's no way back. */
public class TornWayClientTest implements FabricClientGameTest {
    private static BlockPos tear;

    @Override
    public void runTest(ClientGameTestContext c) {
        plans();
        var faults = L0PlanClientTest.bad;
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            c.getInput().resizeWindow(1280, 800);
            BackroomsGenerator.CRAWL_RARITY = 1;
            w.getServer().runOnServer(s -> {
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                me(s).setGameMode(GameType.CREATIVE);
                for (int t = 0; t < 6 && tear == null; t++) {
                    Layout l = BackroomsGenerator.generate(L, new BlockPos(-6000 - t * 400, 65, 6000), net.minecraft.util.RandomSource.create(77 + t), false);
                    if (l != null && l.tear != null) tear = l.origin.offset(l.tear[0], 1, l.tear[1]);
                }
                if (tear == null) throw new AssertionError("no torn wall in six sections, at 1 in 1");
            });
            BackroomsGenerator.CRAWL_RARITY = 14;
            walk(c, w, BackroomsDims.LEVEL0, "level0", 0);
            BlockPos first = tear;
            // the way behind is gone: every column of it has something in it, a little way back
            w.getServer().runOnServer(s -> {
                ServerLevel M = FisherMillPortal.millLevel(s);
                FisherMillPortal.Links links = FisherMillPortal.Links.get(s);
                if (links.count() != 1 || !links.isTorn(0) || links.outer(BackroomsDims.LEVEL0, first) != 0) throw new AssertionError("the mill isn't written down as this wall's");
                if (links.grate(0) == null) throw new AssertionError("a mill with no way out");
                BlockPos at = links.inner(0).offset(-15, 0, -13);
                for (int u = -1; u <= 3; u++) for (int v = 0; v <= 2; v++) for (int y = 0; y < 4; y++) if (!M.getBlockState(at.offset(u, y, v)).is(TearBlocks.CAVE)) throw new AssertionError("a gap in the cave-in at " + u + " " + y + " " + v);
                me(s).teleportTo(M, at.getX() + 1.5, at.getY(), at.getZ() + 5.5, java.util.Set.of(), 180, 5, false);
            });
            c.waitTicks(60);
            c.takeScreenshot("torn_caved_in");
            if (!w.getServer().computeOnServer(s -> me(s).level().dimension() == BackroomsDims.FISHER_MILL)) throw new AssertionError("it leads back");
            // from Pipe Dreams, into the mill there already is
            w.getServer().runOnServer(s -> {
                long seed = PipeDreams.level(s).getSeed();
                tear = null;
                for (int i = 1; i < 200 && tear == null; i++) for (int j = 1; j < 30 && tear == null; j++) tear = Rooms.torn(Maze.of(seed, i, j, 0));
            });
            walk(c, w, PipeDreams.KEY, "pipes", 1);
            w.getServer().runOnServer(s -> { if (FisherMillPortal.Links.get(s).count() != 1) throw new AssertionError("Pipe Dreams built a mill of its own"); });
            if (!faults.isEmpty()) throw new AssertionError("plans with a torn wall in them have faults: " + faults);
        } finally {
            BackroomsGenerator.CRAWL_RARITY = 14;
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    /** How many sections have one, and that a section with one is as whole as any other. */
    private static void plans() {
        int all = 0, n = 0;
        for (L0Style st : L0Style.values()) {
            int have = 0, tried = 0;
            BackroomsGenerator.CRAWL_RARITY = 1;
            for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
                Layout L = L0PlanClientTest.make(4242L, st, 3 + i, 5 + j, 0, new int[]{1, 1, 1, 1});
                L0PlanClientTest.check(L);
                tried++;
                if (L.tear != null) have++;
            }
            BackroomsGenerator.CRAWL_RARITY = 14;
            for (int i = 0; i < 14; i++) for (int j = 0; j < 14; j++) { all++; if (L0PlanClientTest.plain(99L, st, i, j + 40).tear != null) n++; }
            BackroomsMod.LOGGER.info("[torn] {}: room for one in {} of {} sections", st, have, tried);
            if (have < tried * .8) throw new AssertionError("hardly any room for one in " + st);
        }
        BackroomsMod.LOGGER.info("[torn] Level 0: {} in {} sections, 1 in {}", n, all, all / Math.max(1., n));
        if (all / (double) n < 9 || all / (double) n > 23) throw new AssertionError("not 1 in 14");
    }

    /** From in front of the hole, in through it, and out in the mill. */
    private static void walk(ClientGameTestContext c, TestSingleplayerContext w, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim, String name, int before) {
        put(w, dim, 1.5, 0, -3.4, 0);
        c.waitTicks(30);
        for (int t = 0; t < 400 && !w.getServer().computeOnServer(s -> s.getLevel(dim).getBlockState(tear.offset(-1, 1, 0)).is(TearBlocks.TORN_WALL)); t++) c.waitTick();
        put(w, dim, 1.5, 0, -3.4, 0);
        c.waitTicks(120);
        w.getConnection().waitForChunksRender();
        c.takeScreenshot("torn_" + name + "_1_front");
        put(w, dim, .4, 0, -2.6, -25);
        c.waitTicks(20);
        c.takeScreenshot("torn_" + name + "_2_side");
        put(w, dim, 1.5, 0, 1.5, 0);
        c.waitTicks(20);
        c.takeScreenshot("torn_" + name + "_3_inside");
        put(w, dim, 1.6, 0, 6.1, -90);
        c.waitTicks(40);
        c.takeScreenshot("torn_" + name + "_4_bend");
        w.getServer().runOnServer(s -> {
            FisherMillPortal.Links links = FisherMillPortal.Links.get(s);
            if (links.count() == 0) throw new AssertionError("no mill built by the time you're inside");
            BlockPos there = links.inner(0).offset(-15, 0, -13);
            ServerLevel M = FisherMillPortal.millLevel(s);
            int bad = 0;
            for (int u = -1; u <= 12; u++) for (int v = 3; v <= 9; v++) for (int y = -1; y <= 4; y++) {
                var a = s.getLevel(dim).getBlockState(tear.offset(u, y, v));
                var b = M.getBlockState(there.offset(u, y, v));
                if (TornWay.at(0, u, v, y) != null && a != b) { if (bad++ < 5) BackroomsMod.LOGGER.info("[torn] at {} {} {}: {} here, {} there", u, y, v, a, b); }
            }
            if (bad > 0) throw new AssertionError(bad + " blocks differ between the two sides");
        });
        c.getInput().holdKey(o -> o.keyUp);
        for (int t = 0; t < 100 && TornWay.moved == before; t++) {
            c.waitTick();
            if (w.getServer().computeOnServer(s -> me(s).getX() - tear.getX()) > 5.5 && t % 100 != 99 && !shot) { shot = true; c.takeScreenshot("torn_" + name + "_5_before"); }
        }
        c.getInput().releaseKey(o -> o.keyUp);
        shot = false;
        c.waitTicks(1);
        c.takeScreenshot("torn_" + name + "_6_during");
        c.waitTicks(30);
        c.takeScreenshot("torn_" + name + "_7_after");
        if (TornWay.moved != before + 1 || !w.getServer().computeOnServer(s -> me(s).level().dimension() == BackroomsDims.FISHER_MILL)) throw new AssertionError("walking in from " + name + " doesn't bring you to the mill");
        if (HeldPicture.stoodIn < 1) throw new AssertionError("the loading screen wasn't covered");
        BackroomsMod.LOGGER.info("[torn] {}: the picture was held for {} ms", name, HeldPicture.longest);
        // on, round the second bend, and out
        at(w, 10.5, 6, 0);
        c.waitTicks(20);
        c.takeScreenshot("torn_" + name + "_8_second_bend");
        at(w, 10.5, 13.5, -90);
        c.waitTicks(20);
        c.takeScreenshot("torn_" + name + "_9_last");
        c.getInput().holdKey(o -> o.keyUp);
        c.waitTicks(60);
        c.getInput().releaseKey(o -> o.keyUp);
        double out = w.getServer().computeOnServer(s -> me(s).getX() - FisherMillPortal.Links.get(s).inner(0).getX());
        if (out < 2) throw new AssertionError("you can't walk out into the mill: stuck " + out + " blocks from its wall");
        at(w, 20.5, 13.5, 90);
        c.waitTicks(40);
        c.takeScreenshot("torn_" + name + "_10_from_the_mill");
    }

    private static boolean shot;

    private static ServerPlayer me(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }

    private static void put(TestSingleplayerContext w, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim, double u, double y, double v, float yaw) {
        w.getServer().runOnServer(s -> me(s).teleportTo(s.getLevel(dim), tear.getX() + u, tear.getY() + y, tear.getZ() + v, java.util.Set.of(), yaw, 4, false));
    }

    /** In the mill's copy of the passage. */
    private static void at(TestSingleplayerContext w, double u, double v, float yaw) {
        w.getServer().runOnServer(s -> {
            BlockPos o = FisherMillPortal.Links.get(s).inner(0).offset(-15, 0, -13);
            me(s).teleportTo(FisherMillPortal.millLevel(s), o.getX() + u, o.getY(), o.getZ() + v, java.util.Set.of(), yaw, 4, false);
        });
    }
}
