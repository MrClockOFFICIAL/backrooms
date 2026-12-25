package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolBuilder.Col;
import net.lal.backrooms.pools.PoolMaze;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The great pool halls: how much of the ground they are, every style walked all over from its doorways and back, ground from before them left as it was, and pictures (screenshots/pr/great_*.png). */
public class PoolGreatClientTest implements FabricClientGameTest {
    private static final int D = PoolBuilder.WALK[PoolBuilder.MAIN];
    private static final String[] STYLES = {"pillars", "round", "blue", "arches"};

    private record View(String name, double x, double y, double z, float yaw, float pitch) {}

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        net.lal.backrooms.pools.PoolConfig.get().layout = "v3";                         // this test is about the one floor of maze
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode spectator @a");
            Poolrooms.pauseBuilding = true;
            List<View> views = server.computeOnServer(s -> look(s.getLevel(Poolrooms.KEY)));
            server.runCommand("effect give @a water_breathing 9999 0 true");
            for (View w : views) {
                server.runOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    p.teleportTo(s.getLevel(Poolrooms.KEY), w.x, w.y, w.z, Set.of(), w.yaw, w.pitch, false);
                });
                ctx.waitTicks(50);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot(TestScreenshotOptions.of("great_" + w.name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
            }
        } finally {
            Poolrooms.pauseBuilding = false;
        }
    }

    private static List<View> look(ServerLevel L) {
        PoolBuilder b = Poolrooms.builder(L);
        // ground from before: an open region written down as 1, and one built with nothing written down
        try {
            var d = Poolrooms.Data.get(L);
            var write = d.getClass().getDeclaredMethod("write", String.class);
            var deck = d.getClass().getDeclaredMethod("addDeck", int.class, int.class, boolean.class);
            write.setAccessible(true);
            deck.setAccessible(true);
            write.invoke(d, "o|50|50|1");
            write.invoke(d, "o|50|54|g2");
            deck.invoke(d, 120, 120, true);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        for (int[] q : new int[][]{{50, 50}, {60, 60}}) {
            check(b.mazeOf(q[0], q[1]) == null && b.greatAt(q[0], q[1]) == null, "an open region from before is not as it was at " + q[0]);
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if ((i | j) != 0) check(b.mazeOf(q[0] + i, q[1] + j) != null, "an open region right against one from before: " + (q[0] + i) + "," + (q[1] + j) + " by " + q[0] + " " + java.util.Arrays.toString(b.greatAt(q[0] + i, q[1] + j)));
        }
        check(b.greatAt(50, 54)[0] == 2, "a style written down was not kept");
        // how much
        int open = 0, n = 0;
        int[] styles = new int[4];
        int low = 0, great = 0;
        double ground = 0;
        int[][] region = new int[5][], room = new int[4][];
        for (int d = 0; d <= 14; d++) for (int x = -d; x <= d; x++) for (int z = -d; z <= d; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != d) continue;
            n++;
            int[] g = b.greatAt(x, z);
            PoolMaze m = g == null ? b.mazeOf(x, z) : null;
            if (m == null) {
                open++;
                ground++;
                if (g == null) continue;
                great++;
                styles[g[0]]++;
                if (g[1] < 10) low++;
                if (g[1] >= 10 && region[g[0]] == null) region[g[0]] = new int[]{x, z};
                if (g[1] < 10 && region[4] == null && g[0] == 0) region[4] = new int[]{x, z};
                continue;
            }
            for (var q : m.spaces) if (q.kind == PoolMaze.Kind.GREAT) {
                ground += q.w * q.d / 1024.0;
                String t = b.placeName(x * 128 + q.a * 4 + 5, z * 128 + q.b * 4 + 5);
                int k = t.contains("blue") ? 2 : t.contains("round") ? 1 : t.contains("arches") ? 3 : 0;
                if (room[k] == null) room[k] = new int[]{x, z, q.a * 4 + 1, q.b * 4 + 1, q.wide(), q.deep()};
            }
        }
        System.out.printf("[great] %d of %d regions open, %d of them great halls (styles %s, %d low); large pools are %.1f%% of the ground%n", open, n, great, java.util.Arrays.toString(styles), low, 100 * ground / n);
        check(ground / n > 0.19 && ground / n < 0.31, "large pools are " + 100 * ground / n + "% of the ground");
        check(low > 0 && low < great / 2, low + " of " + great + " are low");
        List<View> v = new ArrayList<>();
        for (int k = 0; k < 5; k++) if (region[k] != null) {
            int[] q = region[k];
            build(L, q);
            String name = k == 4 ? "low" : STYLES[k];
            System.out.println("[great] " + name + " region " + q[0] + "," + q[1] + ": " + walk(L, b, q[0], q[1], 0, 0, 128, 128));
            v.add(view(b, name + "_region", q[0] * 128 + 4, q[1] * 128 + 4, 120, 120, 162));
        }
        for (int k = 0; k < 4; k++) if (room[k] != null) {
            int[] q = room[k];
            build(L, q);
            System.out.println("[great] " + STYLES[k] + " room " + q[4] + " x " + q[5] + " in " + q[0] + "," + q[1] + ": " + walk(L, b, q[0], q[1], q[2], q[3], q[4], q[5]));
            System.out.println("[great] " + PoolMazeClientTest.reach(L, b, b.mazeOf(q[0], q[1]), q[0], q[1]));
            v.add(view(b, STYLES[k] + "_room", q[0] * 128 + q[2], q[1] * 128 + q[3], q[4], q[5], 162));
        }
        for (int k = 0; k < 4; k++) check(region[k] != null || room[k] != null, "no hall of " + STYLES[k]);
        return v;
    }

    private static void build(ServerLevel L, int[] q) {
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) Poolrooms.ensure(L, q[0] * 2 + i, q[1] * 2 + j, 0);
    }

    /** From one spot in the hall to every other column of it, and back. */
    private static String walk(ServerLevel L, PoolBuilder b, int rx, int rz, int x0, int z0, int w, int d) {
        PoolWalk p = new PoolWalk(L, rx, rz);
        int start = -1, all = 0, got = 0, wet = 0;
        for (int x = x0 + 4; x < x0 + w && start < 0; x++) for (int z = z0 + 4; z < z0 + d && start < 0; z++)
            if (b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z).kind == Col.OPEN) start = p.stand(x, z);
        check(start >= 0, "nowhere to stand");
        BitSet both = p.flood(start, false);
        both.and(p.flood(start, true));
        StringBuilder bad = new StringBuilder();
        for (int x = x0; x < x0 + w; x++) for (int z = z0; z < z0 + d; z++) {
            Col c = b.column(PoolBuilder.MAIN, rx * 128 + x, rz * 128 + z);
            if (c.kind != Col.OPEN || c.noFloor) continue;
            all++;
            if (c.water >= D - 1) wet++;
            if (PoolWalk.any(both, x, z)) got++;
            else if (bad.length() < 200) bad.append(" ").append(x).append(",").append(z);
        }
        check(got > all * 0.97, "only " + got + " of " + all + " columns can be got to and left again:" + bad);
        check(wet > all / 5, "only " + wet + " of " + all + " columns are water");
        return got + " of " + all + " columns got to and left again, " + wet + " of them water";
    }

    /** From a dry spot near a side, along the longest clear line. */
    private static View view(PoolBuilder b, String name, int x0, int z0, int w, int d, double y) {
        double best = -1;
        View v = null;
        for (int x = x0 + 2; x < x0 + w / 2; x += 2) for (int z = z0 + 2; z < z0 + d / 2; z += 2) for (int yaw = -80; yaw <= -10; yaw += 10) {
            double dx = -Math.sin(Math.toRadians(yaw)), dz = Math.cos(Math.toRadians(yaw));
            int t = 0;
            while (t < 60 && x + dx * t < x0 + w && z + dz * t < z0 + d && b.column(PoolBuilder.MAIN, (int) Math.floor(x + 0.5 + dx * t), (int) Math.floor(z + 0.5 + dz * t)).kind == Col.OPEN) t++;
            double score = t - 0.3 * Math.min(x - x0, z - z0);
            if (score > best) {
                best = score;
                v = new View(name, x + 0.5, y, z + 0.5, yaw, 6);
            }
        }
        return v;
    }
}
