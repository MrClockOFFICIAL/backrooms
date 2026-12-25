package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.home.Home;
import net.lal.backrooms.home.HomePlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The carpeted basement of Liminal Home: how rare it is, that nobody's old ground has one, that every doorway on both floors joins up (by the stairs), that the stairs can be walked on the keys, and what it looks like. */
public class HomeCellarClientTest implements FabricClientGameTest {
    private static final int S = HomePlan.S;

    static double[][] views(double x, double y, double z) {
        return new double[][]{{x + 20.7, y - .55, z + 25.2, 180, 0}, {x + 21, y, z + 25.4, 180, 2}, {x + 24, y, z + 20, 180, 4}, {x + 26.5, y, z + 13.6, 200, 6}, {x + 16, y, z + 19, 160, 2}, {x + 14, y, z + 11, 0, 4},
                {x + 21.3, y + 2.2, z + 15.8, 165, -4}, {x + 9, y + 5, z + 14, -90, 6}, {x + 24, y, z + 13, 0, 6}, {x + 3.5, y, z + 8, -45, 4}};
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        StringBuilder bad = new StringBuilder();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runOnServer(s -> {
                Home.paused = true;
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.setGameMode(GameType.SPECTATOR);
                long seed = Home.level(s).getSeed();
                int[] n = new int[7];
                for (int i = -150; i < 150; i++) for (int j = -150; j < 150; j++) for (int k = HomePlan.LOW; k <= HomePlan.HIGH; k++) { int g = HomePlan.big(seed, k, i, j); if (g % 10 == 1) n[g / 10 - 1]++; }
                int others = 0;
                for (int t = 0; t < 6; t++) others += n[t];
                System.out.println("[cellar] strange places in 90,000 sections: " + java.util.Arrays.toString(n) + ", so " + String.format("%.2f", n[6] * 6. / others) + " as likely as one of the others");
                if (n[6] * 6. / others < .2 || n[6] * 6. / others > .5) bad.append("not a third as likely; ");
                // where somebody had been before it was made there is none, and what there was stays
                int in = HomePlan.CELLAR_IN, wrong = 0;
                Set<Long> all = new java.util.HashSet<>();
                for (int i = -10; i < 10; i++) for (int j = -10; j < 10; j++) all.add(HomePlan.block(i, j));
                int[] was = new int[80 * 80 * HomePlan.FLOORS];
                for (int pass = 0; pass < 2; pass++) {
                    HomePlan.CELLAR_IN = pass == 0 ? 0 : 1;
                    HomePlan.NO_CELLAR = pass == 0 ? Set.of() : all;
                    for (int i = 0; i < 80; i++) for (int j = 0; j < 80; j++) for (int k = 0; k < HomePlan.FLOORS; k++) { int g = HomePlan.big(seed, k, i - 40, j - 40), at = (i * 80 + j) * HomePlan.FLOORS + k; if (pass == 0) was[at] = g; else if (was[at] != g) wrong++; }
                }
                HomePlan.CELLAR_IN = in; HomePlan.NO_CELLAR = Set.of(); HomePlan.forget();
                System.out.println("[cellar] old ground: " + wrong + " floors differ");
                if (wrong > 0) bad.append("old ground changed; ");
            });
            for (int nth = 0; nth < 3; nth++) {
                int which = nth;
                int[] e = server.computeOnServer(s -> { var all = Home.locate(Home.level(s), "carpeted_basement", new BlockPos(0, Home.y(HomePlan.GROUND) + 1, 0)); if (all.size() <= which) return null; BlockPos b = all.get(which); return new int[]{b.getX(), b.getY(), b.getZ()}; });
                if (e == null) { if (nth == 0) bad.append("none to be found; "); continue; }
                int i = Math.floorDiv(e[0], S), j = Math.floorDiv(e[2], S);
                server.runOnServer(s -> {
                    ServerLevel L = Home.level(s);
                    int k = HomeStrangeClientTest.floor(e[1]);
                    double most = 0;
                    for (int q = 0; q < 2; q++) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { Home.ensure(L, k + q, i + a, j + b); if (a == 0 && b == 0) most = Math.max(most, Home.lastMs); }
                    HomeStrangeClientTest.through(L, 6, k, i, j, e, which, most, bad);
                    System.out.println("[cellar] " + Home.where(L, new BlockPos(e[0], e[1], e[2])));
                });
                if (nth > 0) continue;
                double[][] v = views(i * S, e[1], j * S);
                for (int q = 0; q < v.length; q++) {
                    int fov = q == 0 ? 42 : 70;                                                      // (the first as the photograph's own lens would see it)
                    ctx.runOnClient(mc -> mc.options.fov().set(fov));
                    HomeStrangeClientTest.shot(ctx, sp, v[q], "cellar_" + q);
                }
                // up the stairs on the keys, and round to the left at the top
                server.runOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().get(0); p.setGameMode(GameType.SURVIVAL); p.teleportTo(Home.level(s), i * S + 21.2, e[1], j * S + 19.8, Set.of(), 180, 0, false); });
                ctx.waitTicks(10);
                ctx.getInput().holdKey(o -> o.keyUp);
                ctx.getInput().holdKey(o -> o.keyJump);
                ctx.waitTicks(50);
                ctx.getInput().releaseKey(o -> o.keyJump);
                ctx.runOnClient(mc -> mc.player.setYRot(90));
                ctx.waitTicks(30);
                ctx.getInput().releaseKey(o -> o.keyUp);
                double[] at = server.computeOnServer(s -> { ServerPlayer p = s.getPlayerList().getPlayers().get(0); return new double[]{p.getX() - i * S, p.getY() - e[1], p.getZ() - j * S}; });
                System.out.printf("[cellar] up the stairs: at %.1f %.1f %.1f%n", at[0], at[1], at[2]);
                if (at[1] < 4.9 || at[0] > 18.5) bad.append("couldn't walk up the stairs; ");
                server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).setGameMode(GameType.SPECTATOR));
            }
        } finally {
            Home.paused = false;
        }
        if (!bad.isEmpty()) throw new AssertionError(bad.toString());
    }
}
