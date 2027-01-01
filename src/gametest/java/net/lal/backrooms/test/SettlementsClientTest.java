package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.halls.Bases;
import net.lal.backrooms.level1.halls.Check;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.Region;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The three settlements: where they are, that each is whole and can be walked into, and what they look like. */
public class SettlementsClientTest implements FabricClientGameTest {
    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static void check(boolean b, String what) { if (!b) throw new AssertionError(what); }

    @Override
    public void runTest(ClientGameTestContext c) {
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            Level1.noEvents = Level1.noSmilers = Level1.noWorkers = true;
            List<Bases.Base> all = w.getServer().computeOnServer(s -> {
                Level1.enter(player(s));
                Bases b = Bases.of(Level1.level(s));
                List<Bases.Base> l = new ArrayList<>();
                for (int g = 0; g < 3; g++) for (int[] at : new int[][]{{0, 0}, {5040, 0}, {0, -5040}, {-5040, 5040}}) { Bases.Base a = b.nearest(g, at[0], at[1]); if (a != null && !l.contains(a)) l.add(a); }
                return l;
            });
            List<String> wrong = new ArrayList<>();
            for (Bases.Base a : all) {
                w.getServer().runOnServer(s -> {
                    Region g = Level1.builder(Level1.level(s)).halls.region(a.ri() * 3, a.rj() * 3);
                    Check k = new Check(g);
                    System.out.printf("[bases] %s %s: %.0f blocks off; marks %s; wrong %s%n", Bases.NAMES[a.group()], a, a.far(24, 26), g.marks.entrySet().stream().filter(e -> e.getKey().matches("post.*|bunk|cloth.*|settlement|board|map|radio|generator|bench|strongroom")).map(e -> e.getKey() + " " + e.getValue().size()).toList(), k.wrong);
                    for (String x : k.wrong) wrong.add(a + ": " + x);
                    if (!g.marks.containsKey("settlement")) wrong.add(a + ": isn't there");
                });
            }
            w.getServer().runOnServer(s -> {
                Bases.Base first = Bases.of(Level1.level(s)).nearest(0, 0, 0);
                check(first != null && first.far(24, 26) >= 1000 && first.far(24, 26) <= 1500, "the first is " + first);
                for (int g = 0; g < 3; g++) check(Bases.of(Level1.level(s)).nearest(g, 0, 0) != null, "none of group " + g);
            });
            c.getInput().resizeWindow(1280, 716);
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.renderDistance().set(5); mc.options.fov().set(85); });
            for (int g = 0; g < 3; g++) {
                int G = g;
                Bases.Base a = all.stream().filter(q -> q.group() == G).findFirst().orElseThrow();
                w.getServer().runOnServer(s -> { Level1.buildAround(Level1.level(s), (int) (a.x() + 31), (int) (a.z() + 13), 1); player(s).setGameMode(GameType.CREATIVE); });
                double[][] views = {{31, 30, 180, 2}, {31, 24, 180, 5}, {45, 19, 90, 6}, {17, 19, -90, 6}, {9, 11, 180, 8}, {32, 10, 180, 5}, {54, 10, 180, 6}, {22, 20, 180, 5}, {40, 11, 130, 8}, {52, 17, -60, 8}};
                for (int k = 0; k < views.length; k++) {
                    double[] v = views[k];
                    w.getServer().runOnServer(s -> player(s).teleportTo(Level1.level(s), a.x() + v[0] + .5, a.y(), a.z() + v[1] + .5, Set.of(), (float) v[2], (float) v[3], false));
                    c.waitTicks(k == 0 ? 220 : 25);
                    c.takeScreenshot(TestScreenshotOptions.of("base_" + g + "_" + k));
                }
            }
            check(wrong.isEmpty(), wrong.size() + " wrong: " + (wrong.isEmpty() ? "" : wrong.getFirst()));
        }
    }
}
