package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.LevelLinks;
import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.client.MapPage;
import net.lal.backrooms.panel.client.PanelScreen;
import net.lal.backrooms.panel.map.MapSource;
import net.lal.backrooms.panel.map.Maps;
import net.lal.backrooms.panel.map.Real;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/**
 * Every level's map: it has one (or says it only shows what's been explored), drawing it loads and builds nothing, what's built is what it said, what
 * {@code /backrooms locate} finds is on it, and how long it takes. {@code -Dmaps=word,word} looks at only those.
 */
public class LevelMapsClientTest implements FabricClientGameTest {
    private static void check(boolean b, String why) { if (!b) throw new AssertionError(why); }

    private ClientGameTestContext ctx;
    private TestSingleplayerContext w;

    private <T> T wait(String word, java.util.function.Function<ServerLevel, CompletableFuture<T>> go, String what) {
        List<CompletableFuture<T>> f = new ArrayList<>();
        w.getServer().runOnServer(s -> f.add(go.apply(s.getLevel(Locator.level(word).dim()))));
        for (int t = 0; t < 2400 && !f.getFirst().isDone(); t++) ctx.waitTick();
        check(f.getFirst().isDone(), word + ": " + what + " never came");
        return f.getFirst().join();
    }

    private CompoundTag tile(String word, int floor, int detail, int i, int j) { return wait(word, L -> Maps.tile(L, word, Maps.of(word), floor, detail, i, j), "a square of the map"); }

    @Override
    public void runTest(ClientGameTestContext c) {
        ctx = c;
        String only = System.getProperty("maps", System.getenv().getOrDefault("MAPS", ""));
        List<String> wrong = new ArrayList<>();
        try (TestSingleplayerContext world = c.worldBuilder().create()) {
            w = world;
            w.getConnection().waitForChunksRender();
            c.runOnClient(mc -> { mc.options.renderDistance().set(5); mc.options.simulationDistance().set(5); });
            c.getInput().resizeWindow(1600, 900);
            w.getServer().runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                ((net.minecraft.world.level.storage.PrimaryLevelData) s.getWorldData()).setAllowCommands(true);
                s.getPlayerList().sendPlayerPermissionLevel(p);
                p.setGameMode(GameType.CREATIVE);
            });
            for (Locator.Lvl v : Locator.LEVELS) {
                if (v.word().equals("level0") || !only.isEmpty() && !List.of(only.split(",")).contains(v.word())) continue;
                try { one(v); } catch (AssertionError | RuntimeException e) { System.out.println("[maps] WRONG " + v.word() + ": " + e); e.printStackTrace(System.out); wrong.add(v.word() + ": " + e.getMessage()); }
            }
        }
        check(wrong.isEmpty(), "maps that aren't right: " + wrong);
    }

    private void one(Locator.Lvl v) {
        String word = v.word();
        MapSource m = Maps.of(word);
        check(m != null, "no map at all");
        check(Maps.planned(word) || !m.note().isEmpty(), "a map of only what's explored has to say so");
        List<MapSource.Floor> floors = w.getServer().computeOnServer(s -> m.floors(s.getLevel(v.dim())));
        check(!floors.isEmpty(), "no floors");
        if (Maps.planned(word)) for (MapSource.Floor f : floors) for (int y = f.y1(); y >= f.low(); y--) {       // (every height somebody could be at, down the holes too)
            double[] q = f.at() == null ? new double[]{0, 0} : new double[]{f.at()[0], f.at()[1]};
            check(Maps.floorOf(floors, q[0], y, q[1]) >= 0, f.title() + " has nobody at " + y);
        }
        if (word.equals("poolrooms")) for (MapSource.Floor f : floors) check(f.low() <= f.y0() - 14, "the bottom of the pools of " + f.title() + " is on no floor");

        // Nobody has been anywhere: some of every floor, and the world's none the wiser
        int[] loaded = new int[2];
        w.getServer().runOnServer(s -> loaded[0] = s.getLevel(v.dim()).getChunkSource().getLoadedChunksCount());
        double[] ms = new double[2];
        for (int d = 0; d < 2; d++) {
            Maps.made = Maps.nanos = 0;
            int drawn = 0;
            for (int k = 0; k < floors.size(); k++) {
                int[] at = floors.get(k).at();
                int S = m.size(d), ci = at == null ? 3 : Math.floorDiv(at[0], S), cj = at == null ? 3 : Math.floorDiv(at[1], S);
                for (int n = 0; n < (floors.size() > 6 ? 2 : 4); n++) {
                    CompoundTag t = tile(word, k, d, ci + n % 2, cj + n / 2);
                    drawn += t.getListOrEmpty("p").size() + t.getIntArray("s").map(a -> a.length).orElse(0) + t.keySet().size();
                }
            }
            ms[d] = Maps.nanos / 1e6 / Math.max(1, Maps.made);
            check(drawn > 0 || word.equals("fisher_mill") || !Maps.planned(word), "nothing drawn at all");
        }
        w.getServer().runOnServer(s -> loaded[1] = s.getLevel(v.dim()).getChunkSource().getLoadedChunksCount());
        check(loaded[0] == loaded[1], "drawing the map loaded something: " + loaded[0] + " chunks before, " + loaded[1] + " after");
        System.out.printf("[maps] %s: %d floors, %.1f ms a square close to (%d blocks), %.1f ms from afar (%d blocks)%n", word, floors.size(), ms[1], m.size(1), ms[0], m.size(0));

        // Somebody goes there
        String[] how = {null};
        w.getServer().runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            s.getCommands().performPrefixedCommand(p.createCommandSourceStack(), "backrooms go " + v.straight());
        });
        for (int t = 0; t < 2400; t++) {
            c().waitTick();
            if (t % 200 == 100) System.out.println("[maps] on the way to " + word + ", " + t + ": " + w.getServer().computeOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); return p.level().dimension().identifier() + " " + p.position() + " waiting " + net.lal.backrooms.Ahead.waiting(p) + " alive " + p.isAlive(); }));
            if (w.getServer().computeOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().getFirst(); return LevelLinks.word(p.level(), p.getY()).equals(word); })) { how[0] = "there"; break; }
        }
        check(how[0] != null, "never got there by /backrooms go " + v.straight());
        c().waitTicks(60);
        w.getServer().runOnServer(s -> { var p = s.getPlayerList().getPlayers().getFirst(); p.setGameMode(GameType.SPECTATOR); p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); });
        c().waitTicks(60);
        double[] me = w.getServer().computeOnServer(s -> { var p = s.getPlayerList().getPlayers().getFirst(); return new double[]{p.getX(), p.getY(), p.getZ()}; });
        int k = Maps.floorOf(floors, me[0], me[1], me[2]);
        System.out.printf("[maps] %s: at %.1f %.1f %.1f, floor %s%n", word, me[0], me[1], me[2], k < 0 ? "none" : floors.get(k).title());
        check(k >= 0, "whoever's there isn't on any of the map's floors (" + me[1] + ")");

        // What was built against what was foretold
        int S = Real.SIZE, all = 0, bad = 0;
        java.util.Map<String, Integer> which = new java.util.TreeMap<>();
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            int i = Math.floorDiv((int) Math.floor(me[0]), S) + a, j = Math.floorDiv((int) Math.floor(me[2]), S) + b;
            var want = new java.util.concurrent.atomic.AtomicBoolean();
            int[] q = wait(word, L -> { var ch = m.check(L, k, i * S, j * S, S, S); if (ch == null) return CompletableFuture.completedFuture(null); want.set(true); return Real.checked(L, floors.get(k), i, j, ch); }, "the real blocks");
            if (q == null) continue;
            int no = 0, yes = 0;
            for (int x : q) { if (x != 0) yes++; if (x == Real.WRONG) no++; }
            all += yes; bad += no;
            which.put(a + "," + b, no);
        }
        System.out.printf("[maps] %s: %d of %d columns differ (%.2f%%) %s%n", word, bad, all, 100. * bad / Math.max(1, all), which);

        // What locate finds is on the map
        List<String> lost = new ArrayList<>();
        int found = 0;
        for (String thing : Locator.things(word, true)) {
            BlockPos p = w.getServer().computeOnServer(s -> { var l = Locator.findThing(s, word, thing, v.dim(), BlockPos.containing(me[0], me[1], me[2])); return l == null || l.isEmpty() ? null : l.getFirst().pos(); });
            if (p == null) continue;
            found++;
            int f = Maps.floorOf(floors, p.getX(), p.getY(), p.getZ());
            if (f < 0) { lost.add(thing + " (on no floor: y " + p.getY() + ")"); continue; }
            CompoundTag t = tile(word, f, 1, Math.floorDiv(p.getX(), m.size(1)), Math.floorDiv(p.getZ(), m.size(1)));
            if (t.getListOrEmpty("p").compoundStream().noneMatch(o -> Math.abs(o.getDoubleOr("x", 0) - p.getX()) < 32 && Math.abs(o.getDoubleOr("z", 0) - p.getZ()) < 32)) lost.add(thing);
        }
        System.out.println("[maps] " + word + ": " + found + " things located, not marked: " + lost);

        // On the screen
        c().getInput().pressKey(InputConstants.KEY_F8);
        c().waitTicks(20);
        PanelClientTest.click(c(), "tab:map");
        c().waitTicks(20);
        for (Object[] z : new Object[][]{{"far", .12}, {"middle", 1.0}, {"close", 5.0}}) {
            c().runOnClient(mc -> page(mc).put(word, k, me[0], me[2], (double) z[1]));
            settle(word + " " + z[0]);
            c().takeScreenshot("panel_level_" + word + "_" + z[0]);
        }
        c().runOnClient(mc -> { page(mc).put(word, k, me[0], me[2], 5); page(mc).layers(false, false, true); });
        settle(word + " mismatch");
        c().takeScreenshot("panel_level_" + word + "_mismatch");
        c().runOnClient(mc -> { page(mc).layers(false, true, false); });
        settle(word + " blocks");
        c().takeScreenshot("panel_level_" + word + "_blocks");
        c().runOnClient(mc -> { page(mc).layers(false, false, false); mc.gui.setScreen(null); });
        c().waitTicks(5);
        w.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().setGameMode(GameType.CREATIVE));
        check(!Maps.planned(word) || all > 1500, "nothing to hold against the plan: " + all);
        check(bad <= all / 50, "the map isn't what was built: " + bad + " of " + all + " columns differ");
    }

    private ClientGameTestContext c() { return ctx; }
    private static MapPage page(net.minecraft.client.Minecraft mc) { return (MapPage) ((PanelScreen) mc.gui.screen()).page(); }

    private void settle(String what) {
        ctx.waitTicks(3);
        for (int t = 0; t < 1200; t++) { if (ctx.computeOnClient(mc -> page(mc).drawn())) { ctx.waitTicks(4); return; } ctx.waitTick(); }
        throw new AssertionError("the map never finished drawing (" + what + ")");
    }
}
