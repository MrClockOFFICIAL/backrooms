package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.level0.L0Build;
import net.lal.backrooms.level0.L0Plan;
import net.lal.backrooms.level0.L0Style;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** Pictures of what the new Level 0 is made of [BRIEF 28 Dec, section 7]. */
public class L0StylesPhotosClientTest implements FabricClientGameTest {
    static final int T = BackroomsGenerator.TILE;

    interface Spot { boolean at(Layout l, int x, int z); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            server.runCommand("gamemode spectator @a");
            boolean dim = ctx.computeOnClient(mc -> { boolean v = mc.options.vignette().get(); mc.options.vignette().set(false); return v; });
            ctx.waitTicks(200);                                                      // (the message about the game mode goes)
            // how the floor goes up and down
            find(ctx, sp, L0Style.OPEN, 0, 100, "two_steps", (l, x, z) -> l.rise[x][z] == 1 && l.rise[x + 1][z] == 2 && l.rise[x - 1][z] == 0, 90, 5);
            find(ctx, sp, L0Style.OPEN, 0, 110, "step_edge", (l, x, z) -> l.rise[x][z] == 0 && l.rise[x + 1][z] == 1 && l.rise[x + 2][z] == 1, 90, 5);
            find(ctx, sp, L0Style.OPEN, 0, 120, "sunken", (l, x, z) -> l.rise[x][z] == -1 && l.rise[x + 1][z] == -2 && l.rise[x - 1][z] == 0, -90, 5);
            find(ctx, sp, L0Style.OPEN, 0, 130, "platform", (l, x, z) -> l.rise[x][z] == 2 && l.rise[x - 1][z] == 1 && l.rise[x - 2][z] == 0, -90, 7);
            // changes of scale
            find(ctx, sp, L0Style.OPEN, 1, 140, "pillar_dark", in("pillar_dark"), 0, 0);
            find(ctx, sp, L0Style.OPEN, 2, 150, "pits", in("great_pits"), 0, 0);
            find(ctx, sp, L0Style.OPEN, 3, 160, "low_rooms", in("crawl_rooms"), 0, 0);
            find(ctx, sp, L0Style.OPEN, 4, 170, "empty_hall", in("empty_hall"), 0, 0);
            L0Style.forceLane = true;
            find(ctx, sp, L0Style.OPEN, 0, 175, "long_corridor", (l, x, z) -> in("long_corridor").at(l, x, z) || lane(l, x, z), 0, 0);
            L0Style.forceLane = false;
            // where the one gives way to the other
            find(ctx, sp, L0Style.HYBRID, 0, 180, "transition", (l, x, z) -> l.openFloor[x][z] && !l.openFloor[x + 9][z] && l.airTop[x + 7][z] >= 2 && l.airTop[x + 8][z] >= 2 && l.airTop[x + 9][z] >= 2, -90, 2);
            find(ctx, sp, L0Style.OPEN, 0, 190, "missing_tile", (l, x, z) -> l.light[x][z] == 3, -60, 3);
            ctx.runOnClient(mc -> mc.options.vignette().set(dim));
        } finally {
            L0Style.force = null;
            L0Plan.forceScale = 0;
            L0Style.forceLane = false;
            L0Build.before = false;
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    /** The middle of a zone of one name. */
    static Spot in(String variant) {
        return (l, x, z) -> {
            for (int i = 0; i < l.zones.size(); i++) {
                int[] o = l.zones.get(i);
                if (l.zoneVariants.get(i).equals(variant) && x > o[0] + 3 && x < o[2] - 24 && z > o[1] + 3 && z < o[3] - 3) return true;
            }
            return false;
        };
    }

    /** In the middle of the long corridor (its zone is too narrow for {@link #in}). */
    static boolean lane(Layout l, int x, int z) {
        for (int i = 0; i < l.zones.size(); i++) {
            int[] o = l.zones.get(i);
            if (l.zoneVariants.get(i).equals("long_corridor") && x == (o[2] - o[0] < 10 ? (o[0] + o[2]) / 2 : x) && z == (o[3] - o[1] < 10 ? (o[1] + o[3]) / 2 : z) && x >= o[0] && x <= o[2] && z >= o[1] && z <= o[3]) return true;
        }
        return false;
    }

    /** Builds sections until one has the thing, stands {@code back} blocks from it with a clear view, and takes its picture. */
    static void find(ClientGameTestContext ctx, TestSingleplayerContext sp, L0Style st, int scale, int at, String name, Spot what, float turn, int back) {
        L0Style.force = st;
        L0Plan.forceScale = scale;
        float[] cam = null;
        for (int t = 0; t < 6 && cam == null; t++) {
            int tz = 100 + 2 * t;
            List<Layout> got = new ArrayList<>();
            sp.getServer().runOnServer(s -> got.add(BackroomsGenerator.generateFloor(s.getLevel(BackroomsDims.LEVEL0), at, tz, 0, 64, null, RandomSource.create(at + tz))));
            if (got.getFirst() == null) continue;
            ctx.waitTicks(20);                                                       // (so it's saved, and let go of)
            Layout l = got.getFirst();
            int best = 0;
            for (int x = 14; x < T - 16; x++) for (int z = 14; z < T - 14; z++) {
                if (!what.at(l, x, z)) continue;
                for (int d = 0; d < 4; d++) {                                        // of the four ways to look at it, whichever sees most
                    int dx = d == 0 ? 1 : d == 1 ? -1 : 0, dz = d == 2 ? 1 : d == 3 ? -1 : 0, cx = x - dx * back, cz = z - dz * back;
                    if (back > 0 && turn != 0 && (d == 0) != (turn < 0) && Math.abs(turn) == 90) continue;
                    if (cx < 3 || cz < 3 || cx > T - 4 || cz > T - 4) continue;
                    int run = 0, wide = 0;
                    while (run < (name.equals("long_corridor") ? 150 : 40) && ok(l, cx + dx * run, cz + dz * run)) run++;
                    if (run <= back) continue;
                    for (int w = -4; w <= 4; w++) for (int n = 0; n < 12; n += 2) if (ok(l, cx + dx * n + dz * w, cz + dz * n + dx * w)) wide++;
                    int score = Math.min(run, 150) * (name.equals("long_corridor") ? 4 : 1) + (name.equals("long_corridor") ? 0 : wide);
                    if (score <= best) continue;
                    best = score;
                    cam = new float[]{l.origin.getX() + cx + .5f, 65 + l.rise[cx][cz] / 2f, l.origin.getZ() + cz + .5f, d == 0 ? -90 : d == 1 ? 90 : d == 2 ? 0 : 180, tz};
                }
            }
        }
        if (cam == null) { System.out.println("[styles] no " + name + " to be seen"); return; }
        float[] c = cam;
        boolean low = scale == 3;
        sp.getServer().runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(BackroomsDims.LEVEL0), c[0], c[1] - (low ? .6 : 0), c[2], java.util.Set.of(), c[3] + (name.equals("long_corridor") ? 0 : scale == 0 ? 8 : 14), name.equals("missing_tile") ? -22 : name.equals("long_corridor") ? 0 : scale == 0 ? 14 : 3, true));
        ctx.waitTicks(30);
        sp.getConnection().waitForChunksRender();
        ctx.waitTicks(10);
        ctx.takeScreenshot(TestScreenshotOptions.of("style_" + name).withSize(1200, 700).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
        System.out.println("[styles] " + name + " at " + c[0] + " " + c[1] + " " + c[2]);
    }

    private static boolean ok(Layout l, int x, int z) { return x > 0 && z > 0 && x < T && z < T && l.airTop[x][z] >= 2; }
}
