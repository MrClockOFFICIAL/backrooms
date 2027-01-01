package net.lal.backrooms.test;

import java.util.*;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.*;
import net.lal.backrooms.collective.*;
import net.lal.backrooms.collective.plan.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;

/**
 * The void: its middle tower stands on the bottom of the world; nothing floats; the bridges can be walked from every side and have a rail wherever there's a drop; and the tunnels
 * next door that come out over it have a rail across them.
 */
public class CollectiveVoidClientTest implements FabricClientGameTest {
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

            List<int[]> voids = new ArrayList<>();
            for (int d = 0; d <= 40 && voids.size() < 3; d++) for (int sx = -d; sx <= d; sx++) for (int sz = -d; sz <= d; sz++)
                if (voids.size() < 3 && Math.max(Math.abs(sx), Math.abs(sz)) == d && g.area(sx, sz) == Gen.Area.VOID) voids.add(new int[]{sx, sz});
            check(!voids.isEmpty(), "no void");
            for (int[] at : voids) {
                int ox = at[0] * Gen.SECTOR, oz = at[1] * Gen.SECTOR, N = 256, H = 170, mx = ox + 128, mz = oz + 128;
                Vox v = g.vox(ox - 8, oz - 8, ox + 263, oz + 263);
                int cx = ox + 8 + 7 * 16, cz = oz + 8 + 7 * 16;
                for (int y = 1; y < Gen.MAIN; y++) check(v.result(cx, y, cz) != 0, "a gap in the middle tower at " + y);
                // what stands on something, or comes out of the walls round it
                BitSet held = new BitSet(N * N * H);
                ArrayDeque<int[]> q = new ArrayDeque<>();
                for (int x = 0; x < N; x++) for (int z = 0; z < N; z++) for (int y = 0; y < H; y++)
                    if ((y == 0 || x == 0 || z == 0 || x == N - 1 || z == N - 1) && body(v, ox + x, y, oz + z)) { held.set((x * N + z) * H + y); q.add(new int[]{x, y, z}); }
                while (!q.isEmpty()) {
                    int[] c = q.poll();
                    for (Direction d : Direction.values()) {
                        int x = c[0] + d.getStepX(), y = c[1] + d.getStepY(), z = c[2] + d.getStepZ();
                        if (x < 0 || y < 0 || z < 0 || x >= N || y >= H || z >= N || held.get((x * N + z) * H + y) || !body(v, ox + x, y, oz + z)) continue;
                        held.set((x * N + z) * H + y);
                        q.add(new int[]{x, y, z});
                    }
                }
                int loose = 0, drops = 0;
                String first = "";
                for (int x = 0; x < N; x++) for (int z = 0; z < N; z++) for (int y = 1; y < H; y++)
                    if (body(v, ox + x, y, oz + z) && !held.get((x * N + z) * H + y)) { if (loose++ == 0) first = (ox + x) + " " + y + " " + (oz + z); }
                // walk it from the north gate: every other gate, and no edge without a rail
                boolean[][] been = new boolean[N][N];
                ArrayDeque<int[]> w = new ArrayDeque<>();
                int y = Gen.MAIN + 1, gx = g.gate(at[0], at[1], 0) * 16 + 8;
                w.add(new int[]{gx, 1});
                been[gx][1] = true;
                while (!w.isEmpty()) {
                    int[] c = w.poll();
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                        if (x < 0 || z < 0 || x >= N || z >= N || been[x][z]) continue;
                        int here = v.result(ox + c[0], y, oz + c[1]), there = v.result(ox + x, y, oz + z);
                        if (there > 0 && (Mat.of(there).solid || Mat.of(there) == Mat.RAILING) || there < 0) continue;
                        if (!v.stand(ox + x, y, oz + z)) { if (v.result(ox + x, y - 1, oz + z) == 0 && !(here > 0 && Mat.of(here) == Mat.RAILING)) { if (drops++ == 0) first += " drop " + (ox + x) + " " + (oz + z); } continue; }
                        been[x][z] = true;
                        w.add(new int[]{x, z});
                    }
                }
                int gates = 0;
                if (been[g.gate(at[0], at[1], 2) * 16 + 8][N - 2]) gates++;
                if (been[N - 2][g.gate(at[0], at[1], 1) * 16 + 8]) gates++;
                if (been[1][g.gate(at[0], at[1], 3) * 16 + 8]) gates++;
                System.out.printf(Locale.ROOT, "[void] %d,%d: %d blocks floating, %d edges with no rail, %d of the other 3 gates reached %s%n", at[0], at[1], loose, drops, gates, first);
                check(loose == 0, loose + " blocks hang in the air, the first at " + first);
                check(drops == 0, drops + " edges have no rail");
                check(gates == 3, "only " + gates + " of the other three gates can be walked to");
            }
            System.out.println("[void] all good");
        } finally {
            net.lal.backrooms.Level0Dimension.paused = false;
        }
    }

    /** Something with a body to it: not air, not one of the lights in the fog. */
    private static boolean body(Vox v, int x, int y, int z) {
        int c = v.result(x, y, z);
        return c < 0 || c > 0 && Mat.of(c).solid;
    }

    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
