package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.UpperFloors;
import net.lal.backrooms.level0.L0Dice;
import net.lal.backrooms.panel.client.MapPage;
import net.lal.backrooms.panel.client.PanelScreen;
import net.lal.backrooms.panel.map.MapSource;
import net.lal.backrooms.panel.map.Maps;
import net.lal.backrooms.panel.map.Real;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;

/** Level 0's map against Level 0: the same walls, the same rare places; made without loading a chunk; and how long it takes. */
public class Level0MapClientTest implements FabricClientGameTest {
    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    private ClientGameTestContext ctx;
    private TestSingleplayerContext w;

    /** Asks on the server's thread, waits on this one. */
    private <T> T wait(java.util.function.Function<ServerLevel, CompletableFuture<T>> go, String what) {
        List<CompletableFuture<T>> f = new ArrayList<>();
        w.getServer().runOnServer(s -> f.add(go.apply(s.getLevel(BackroomsDims.LEVEL0))));
        for (int t = 0; t < 1200 && !f.getFirst().isDone(); t++) ctx.waitTick();
        check(f.getFirst().isDone(), what + " never came");
        return f.getFirst().join();
    }

    private CompoundTag tile(int floor, int detail, int i, int j) { return wait(L -> Maps.tile(L, "level0", Maps.of("level0"), floor, detail, i, j), "a square of the map"); }

    private static int chunks(ServerLevel L) { return L.getChunkSource().getLoadedChunksCount(); }

    @Override
    public void runTest(ClientGameTestContext c) {
        ctx = c;
        try (TestSingleplayerContext world = c.worldBuilder().create()) {
            w = world;
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { mc.options.renderDistance().set(5); mc.options.simulationDistance().set(5); });
            int T = BackroomsGenerator.TILE, G = BackroomsGenerator.FLOOR_GAP;

            // Before anybody has been anywhere: forty squares of map, and nothing in the world is any different
            int[] before = w.getServer().computeOnServer(s -> new int[]{chunks(s.getLevel(BackroomsDims.LEVEL0)), BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).count()});
            Maps.made = Maps.nanos = 0;
            for (int i = 0; i < 24; i++) tile(i % 3, 1, 40 + i % 6, -30 + i / 6);
            double near = Maps.nanos / 1e6 / Math.max(1, Maps.made);
            Maps.made = Maps.nanos = 0;
            for (int i = 0; i < 8; i++) tile(0, 0, 20 + i % 4, -20 + i / 4);
            double far = Maps.nanos / 1e6 / Math.max(1, Maps.made);
            int[] after = w.getServer().computeOnServer(s -> new int[]{chunks(s.getLevel(BackroomsDims.LEVEL0)), BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).count()});
            check(before[0] == after[0] && before[1] == after[1], "drawing the map loaded or built something: " + before[0] + " chunks and " + before[1] + " sections before, " + after[0] + " and " + after[1] + " after");
            System.out.printf("[map test] close to: %.1f ms a section; from afar: %.1f ms for 64 sections%n", near, far);

            // Some of Level 0 as it was foretold, then built
            int[][] at = new int[4][];
            w.getServer().runOnServer(s -> {
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                int n = 0;
                boolean[] had = new boolean[4];
                for (int i = 0; i < 4000 && n < 4; i++) {                       // (one with a door out or an odd one, one with stairs up twice, one with stairs down, a plain one)
                    int tx = 60 + i % 60, tz = 60 + i / 60, kind = L0Dice.exit(L.getSeed(), new net.minecraft.core.BlockPos(tx * T, 0, tz * T)) != 0 ? 0 : L0Dice.up(L.getSeed(), tx, tz, 0) && L0Dice.up(L.getSeed(), tx, tz, 1) ? 1 : L0Dice.basement(L.getSeed(), tx, tz) || L0Dice.lot(L.getSeed(), tx, tz) ? 2 : 3;
                    if (had[kind]) continue;
                    had[kind] = true;
                    at[n++] = new int[]{tx, tz, kind};
                }
                Level0Dimension.level(s);
            });
            StringBuilder said = new StringBuilder();
            for (int[] q : at) {
                check(q != null, "not enough kinds of section in 4000");
                CompoundTag told = tile(0, 1, q[0], q[1]);
                w.getServer().runOnServer(s -> {
                    ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                    for (int x = Math.floorDiv(q[0] * T, 16); x <= Math.floorDiv(q[0] * T + T, 16); x++) for (int z = Math.floorDiv(q[1] * T, 16); z <= Math.floorDiv(q[1] * T + T, 16); z++) L.setChunkForced(x, z, true);
                    s.getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE);
                    for (int n = 0; n < UpperFloors.TOP && UpperFloors.step(L, q[0], q[1], 0, 1, L.getRandom()); n++) { }
                });
                c.waitTicks(45);                                       // (what has been written down is looked through every two seconds)
                CompoundTag now = tile(0, 1, q[0], q[1]);
                List<String> lost = new ArrayList<>();
                for (CompoundTag p : told.getListOrEmpty("p").compoundStream().toList()) if (now.getListOrEmpty("p").compoundStream().noneMatch(o -> close(o, p))) lost.add(p.getStringOr("k", "") + " at " + p.getDoubleOr("x", 0) + ", " + p.getDoubleOr("z", 0));
                check(lost.isEmpty(), "foretold for section " + q[0] + ", " + q[1] + " and not there now it's built: " + lost);
                for (int k = 0; k <= 1; k++) {
                    int kk = k;
                    if (!w.getServer().computeOnServer(s -> BackroomsTiles.get(s.getLevel(BackroomsDims.LEVEL0)).hasFloor(q[0], q[1], kk * G))) continue;
                    int[] wrong = compare(q[0], q[1], k);
                    said.append(String.format("section %d, %d floor %d: %d of %d columns differ%n", q[0], q[1], k, wrong[0], wrong[1]));
                    check(wrong[1] > 20000, "nothing to compare in section " + q[0] + ", " + q[1] + " floor " + k);
                    check(wrong[0] < wrong[1] / 100, "the map of section " + q[0] + ", " + q[1] + " floor " + k + " isn't what was built: " + wrong[0] + " of " + wrong[1] + " columns differ");
                }
            }
            System.out.print("[map test] " + said.toString().replace("\n", "\n[map test] ") + "\n");

            // Every place written down as it was built is on the map, where it is
            List<Object[]> marks = new ArrayList<>();
            w.getServer().runOnServer(s -> {
                Landmarks l = Landmarks.get(s);
                for (String k : l.kinds()) if (k.startsWith("l0:")) for (var a : l.all(k)) if (a.dimension().equals(BackroomsDims.LEVEL0.identifier().toString()) && a.pos().getY() >= 0 && a.pos().getY() < 90) marks.add(new Object[]{k, a.pos()});
            });
            check(marks.size() >= 4, "hardly anything was written down: " + marks.size());
            for (Object[] m : marks) {
                var p = (net.minecraft.core.BlockPos) m[1];
                CompoundTag d = tile(Math.floorDiv(p.getY(), G), 1, Math.floorDiv(p.getX(), T), Math.floorDiv(p.getZ(), T));
                boolean there = d.getListOrEmpty("p").compoundStream().anyMatch(o -> Math.abs(o.getDoubleOr("x", 0) - p.getX()) < 24 && Math.abs(o.getDoubleOr("z", 0) - p.getZ()) < 24)
                        || m[0].equals("l0:furnished") && !d.getListOrEmpty("l").isEmpty();
                check(there, m[0] + " at " + p.toShortString() + " isn't on the map");
            }

            // On the screen, with the hands
            w.getServer().runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                ((net.minecraft.world.level.storage.PrimaryLevelData) s.getWorldData()).setAllowCommands(true);
                s.getPlayerList().sendPlayerPermissionLevel(p);
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                var spot = Level0Dimension.openSpot(L, at[1][0], at[1][1], L.getRandom());
                BackroomsDims.send(p, L, spot.getX() + .5, spot.getY(), spot.getZ() + .5, 40);
            });
            c.waitTicks(40);
            c.getInput().resizeWindow(1600, 900);
            c.getInput().pressKey(InputConstants.KEY_F8);
            c.waitTicks(20);
            PanelClientTest.click(c, "tab:map");
            c.waitTicks(20);
            double[] me = c.computeOnClient(mc -> new double[]{mc.player.getX(), mc.player.getZ()});
            for (Object[] v : new Object[][]{{"far", .09, 0}, {"middle", .45, 0}, {"rooms", 1.2, 0}, {"close", 4.0, 0}, {"walls", 11.0, 0}, {"upper_1", 1.2, 1}, {"upper_3", 1.2, 3}}) {
                c.runOnClient(mc -> page(mc).put("level0", (int) v[2], me[0], me[1], (double) v[1]));
                settle((String) v[0]);
                c.takeScreenshot("panel_map_" + v[0]);
            }
            c.runOnClient(mc -> { page(mc).put("level0", 0, me[0], me[1], 3); page(mc).layers(false, true, false); });
            settle("blocks");
            c.takeScreenshot("panel_map_blocks");
            c.runOnClient(mc -> { page(mc).put("level0", 0, me[0], me[1], 1.2); page(mc).layers(true, false, false); });
            settle("explored");
            c.takeScreenshot("panel_map_explored");
            // a wall that isn't where it should be
            w.getServer().runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                for (int x = 3; x < 7; x++) for (int z = 3; z < 7; z++) for (int y = 0; y < 3; y++) p.level().setBlockAndUpdate(p.blockPosition().offset(x, y, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            });
            c.runOnClient(mc -> { page(mc).put("level0", 0, me[0], me[1], 6); page(mc).layers(false, false, true); });
            settle("mismatch");
            c.takeScreenshot("panel_map_mismatch");
            c.runOnClient(mc -> page(mc).layers(false, false, false));

            // dragged, turned with the wheel, another floor by the lift, a card, the nearest of something
            c.runOnClient(mc -> page(mc).put("level0", 0, me[0], me[1], 4));
            settle("hands");
            double[] was = seen();
            int[] f = PanelClientTest.spot(c, "map:field");
            c.getInput().setCursorPos(f[0] - 120, f[1] + 90);
            c.waitTick();
            c.getInput().holdMouseFor(InputConstants.MOUSE_BUTTON_LEFT, 0);
            c.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
            c.waitTick();
            c.getInput().setCursorPos(f[0] - 20, f[1] + 130);
            c.waitTick();
            c.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
            c.waitTicks(2);
            check(seen()[0] < was[0] - 5 && seen()[1] < was[1] - 2, "dragging the map didn't move it");
            was = seen();
            c.getInput().scroll(2);
            c.waitTicks(2);
            check(seen()[2] > was[2] * 1.1, "the wheel didn't bring the map closer");
            PanelClientTest.click(c, "floor:level0:1");
            check(seen()[3] == 1, "the lift didn't go to the first upper floor");
            c.runOnClient(mc -> page(mc).put("level0", 0, me[0], me[1], 4));
            settle("marks");
            c.waitTicks(20);
            String name = c.computeOnClient(mc -> mc.player.getGameProfile().name());
            PanelClientTest.click(c, "player:" + name);
            c.waitTicks(5);
            c.takeScreenshot("panel_map_player");
            PanelClientTest.click(c, "card:Heal");
            c.waitTicks(5);
            c.runOnClient(mc -> check(((PanelScreen) mc.gui.screen()).pages.stream().anyMatch(q -> q instanceof MapPage m && m.show("place", "level0/odd")), "there's no looking for the odd door"));
            for (int t = 0; t < 600 && c.computeOnClient(mc -> !page(mc).drawn()); t++) c.waitTick();
            c.waitTicks(30);
            settle("nearest");
            c.takeScreenshot("panel_map_nearest");
            check(Math.hypot(seen()[0] - me[0], seen()[1] - me[1]) > 1, "nothing was found by looking for the nearest odd door");
        }
    }

    private static boolean close(CompoundTag a, CompoundTag b) {
        String k = a.getStringOr("k", ""), l = b.getStringOr("k", "");
        return k.equals(l) && Math.abs(a.getDoubleOr("x", 0) - b.getDoubleOr("x", 0)) < 3 && Math.abs(a.getDoubleOr("z", 0) - b.getDoubleOr("z", 0)) < 3;
    }

    private static MapPage page(net.minecraft.client.Minecraft mc) { return (MapPage) ((PanelScreen) mc.gui.screen()).page(); }
    private double[] seen() { return ctx.computeOnClient(mc -> page(mc).seen()); }

    private void settle(String what) {
        ctx.waitTicks(3);
        for (int t = 0; t < 1200; t++) { if (ctx.computeOnClient(mc -> page(mc).drawn())) { ctx.waitTicks(4); return; } ctx.waitTick(); }
        throw new AssertionError("the map never finished drawing (" + what + ")");
    }

    /** Columns that aren't what the plan says, and how many it had something to say of. */
    private int[] compare(int tx, int tz, int k) {
        int T = BackroomsGenerator.TILE, S = Real.SIZE, bad = 0, all = 0, none = 0;
        MapSource m = Maps.of("level0");
        for (int i = Math.floorDiv(tx * T, S); i <= Math.floorDiv(tx * T + T - 1, S); i++) for (int j = Math.floorDiv(tz * T, S); j <= Math.floorDiv(tz * T + T - 1, S); j++) {
            int a = i, b = j;
            int[] c = wait(L -> Real.checked(L, m.floors(L).get(k), a, b, m.check(L, k, a * S, b * S, S, S)), "the real blocks");
            if (c == null) { none++; continue; }
            for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) {
                if (Math.floorDiv(i * S + x, T) != tx || Math.floorDiv(j * S + z, T) != tz) continue;
                int q = c[z * S + x];
                if (q != 0) all++;
                if (q == Real.WRONG) bad++;
            }
        }
        System.out.printf("[map test] %d, %d floor %d: %d squares with nothing in the world, %d columns held against the plan%n", tx, tz, k, none, all);
        return new int[]{bad, all};
    }
}
