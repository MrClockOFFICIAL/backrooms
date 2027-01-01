package net.lal.backrooms.test;

import java.util.*;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.lal.backrooms.collective.*;
import net.lal.backrooms.collective.plan.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;

/** Her photographs: each on a wall, at eye height, over a floor; about one stretch of tunnel in five and one of corridor in twelve; the odd one, rarely; and none where they never hang. */
public class CollectivePhotosClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode creative @p");
            Gen g = server.computeOnServer(s -> Collective.gen(Collective.level(s)));

            check(g.photoUnder == 5 && g.photoMain == 12, "the odds have changed: 1 in " + g.photoUnder + ", 1 in " + g.photoMain);
            double[] even = new double[Gen.Area.values().length];
            Arrays.fill(even, 1);
            int[][] n = new int[2][];
            int odd = 0, seen = 0;
            for (int turn = 0; turn < 2; turn++) {                                                   // as it is; and with one wherever there could be
                Gen h = new Gen(g.seed, even, .33, .25);
                h.exits = h.loops = h.camps = 0;
                if (turn == 1) h.photoUnder = h.photoMain = .01;
                n[turn] = new int[2];
                for (int sx = 0; sx < 6; sx++) for (int sz = 0; sz < 6; sz++) {
                    int ox = sx * Gen.SECTOR, oz = sz * Gen.SECTOR;
                    Vox v = h.vox(ox, oz, ox + 255, oz + 255);
                    Gen.Area a = h.area(sx, sz);
                    for (int x = ox; x < ox + 256; x++) for (int z = oz; z < oz + 256; z++) for (int y = 1; y < 130; y++) {
                        int c = v.result(x, y, z);
                        if (c <= 0 || Mat.of(c) != Mat.PHOTO) continue;
                        boolean up = y >= Gen.MAIN;
                        n[turn][up ? 1 : 0]++;
                        seen++;
                        if ((c & 255) >> 2 == 5) odd++;
                        int d = c & 3, wx = d == 1 ? 1 : d == 3 ? -1 : 0, wz = d == 0 ? -1 : d == 2 ? 1 : 0;
                        int behind = v.result(x + wx, y, z + wz);
                        check(behind != 0 && (behind < 0 || Mat.of(behind).solid), "one with no wall behind it, in " + a + " at " + x + " " + y + " " + z);
                        check(v.stand(x, y - 1, z), "one that isn't at eye height, in " + a + " at " + x + " " + y + " " + z);
                        check(!up || a != Gen.Area.VOID && (a != Gen.Area.PLAZA || y < 100) && a != Gen.Area.CISTERN, "one on the main level in " + a);
                    }
                }
            }
            double under = n[0][0] / (double) n[1][0], main = n[0][1] / (double) n[1][1];
            System.out.printf(Locale.ROOT, "[photos] tunnels %d of %d, main level %d of %d, the odd one %d of %d%n", n[0][0], n[1][0], n[0][1], n[1][1], odd, seen);
            check(n[1][0] > 200 && n[1][1] > 200, "hardly anywhere for one to hang");
            check(under > .12 && under < .36, "the tunnels' share is off: " + under);
            check(main > .015 && main < .14, "the main level's share is off: " + main);
            check(odd > 0 && odd < seen * .02, "the odd one isn't one in two hundred or so: " + odd + " of " + seen);
            // and in the game: the real blocks, one of each height
            server.runOnServer(s -> {
                ServerLevel L = Collective.level(s);
                int got = 0;
                for (int sx = 0; sx < 8 && got < 4; sx++) {
                    Vox v = g.vox(sx * Gen.SECTOR, 0, sx * Gen.SECTOR + 255, 255);
                    for (int x = sx * Gen.SECTOR; x < sx * Gen.SECTOR + 256 && got < 4; x++) for (int z = 0; z < 256 && got < 4; z++) for (int y = 1; y < 130; y++) {
                        int c = v.result(x, y, z);
                        if (c <= 0 || Mat.of(c) != Mat.PHOTO) continue;
                        got++;
                        check(L.getBlockState(new BlockPos(x, y, z)).is(CollectiveBlocks.MOMO_PHOTO), "it isn't there in the game");
                    }
                }
                check(got > 0, "none at all in eight areas");
            });
            System.out.println("[photos] all good");
        } finally {
            net.lal.backrooms.Level0Dimension.paused = false;
        }
    }

    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
