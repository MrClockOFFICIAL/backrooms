package net.lal.backrooms.test;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;

import javax.imageio.ImageIO;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsGenerator.Room;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Exercises the Backrooms Generator: real right-click, layout sanity over many seeds, screenshots. */
public class GeneratorClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private static final long SHOWCASE_SEED = 7;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        checkLayouts();

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");

            // ---- 1. the real thing: place the block and right-click it as the player
            BlockPos gen = new BlockPos(300, -60, 0);
            server.runCommand("tp @p 300.5 -60 3.5 180 0");
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            server.runCommand("setblock 300 -60 0 backrooms:backrooms_generator");
            ctx.waitTicks(2);
            long t0 = System.nanoTime();
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                var state = level.getBlockState(gen);
                if (!state.is(BackroomsMod.BACKROOMS_GENERATOR)) throw new AssertionError("generator not placed");
                var hit = new BlockHitResult(Vec3.atCenterOf(gen), Direction.SOUTH, gen, false);
                state.useWithoutItem(level, player, hit);
            });
            System.out.println("[backrooms-test] right-click generation took " + (System.nanoTime() - t0) / 1_000_000 + " ms");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                var level = s.overworld();
                var player = s.getPlayerList().getPlayers().getFirst();
                if (!level.getBlockState(gen).is(Blocks.AIR)) throw new AssertionError("generator not used up");
                if (!level.getBlockState(gen.below()).is(BackroomsMod.LEVEL0_CARPET)) throw new AssertionError("no carpet floor");
                var above = level.getBlockState(gen.above(BackroomsGenerator.NORMAL));
                if (!above.is(BackroomsMod.LEVEL0_CEILING_TILE) && !above.is(BackroomsMod.LEVEL0_LIGHT)
                        && !above.is(BackroomsMod.LEVEL0_FLICKERING_LIGHT))
                    throw new AssertionError("no ceiling over spawn: " + above);
                if (player.blockPosition().distManhattan(gen) > 1) throw new AssertionError("player not moved in: " + player.blockPosition());
            });

            // ---- 2. a fixed-seed section with the rare tall hall, for photos and a map
            BlockPos centre = new BlockPos(600, -60, 0);
            server.runCommand("tp @p 600.5 -60 0.5 0 0");
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            Layout L = server.computeOnServer(s ->
                    BackroomsGenerator.generate(s.overworld(), centre, RandomSource.create(SHOWCASE_SEED), true));
            writeMap(L, Path.of("screenshots", "20_layout_map.png"));
            ctx.waitTicks(20);
            sp.getConnection().waitForChunksRender();

            ctx.getInput().pressKey(o -> o.keyToggleGui);
            int fy = L.origin.getY() + 1;
            int n = 21;
            float[] yaws = {0, -90, 180, 90};
            for (int k = 0; k < 4; k++) {
                shoot(ctx, sp, server, String.format("%02d_generated_view_%d", n++, k + 1),
                        centre.getX() + 0.5, fy, centre.getZ() + 0.5, yaws[k], 4);
            }
            for (Room room : L.rooms) {
                // stand just inside the room's corner and look diagonally across it
                int x = room.i0() * BackroomsGenerator.PITCH + 1, z = room.j0() * BackroomsGenerator.PITCH + 1;
                if (L.airTop[x][z] < 2) continue;
                boolean tall = room.style() == BackroomsGenerator.Style.TALL_HALL;
                shoot(ctx, sp, server, String.format("%02d_room_%s", n++, room.style().name().toLowerCase()),
                        L.origin.getX() + x + 0.5, fy, L.origin.getZ() + z + 0.5, -45, tall ? -18 : 6);
            }
            // a cramped 2-high zone
            outer:
            for (int i = 0; i < BackroomsGenerator.CELLS; i++)
                for (int j = 0; j < BackroomsGenerator.CELLS; j++)
                    if (L.height[i][j] == BackroomsGenerator.LOW) {
                        int x = i * BackroomsGenerator.PITCH + 1, z = j * BackroomsGenerator.PITCH + 1;
                        shoot(ctx, sp, server, String.format("%02d_low_zone", n++),
                                L.origin.getX() + x + 0.5, fy, L.origin.getZ() + z + 0.5, -45, 0);
                        break outer;
                    }
            ctx.getInput().pressKey(o -> o.keyToggleGui);
        }
    }

    private static void shoot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server,
                              String name, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(java.util.Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(15);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix()
                .withDestinationDir(Path.of("screenshots")));
    }

    /** Plan many sections and check every open cell is reachable from the spawn. */
    private static void checkLayouts() {
        int seeds = 300, tall = 0, worst = 100;
        int[] styleCount = new int[BackroomsGenerator.Style.values().length];
        for (int seed = 0; seed < seeds; seed++) {
            Layout L = BackroomsGenerator.plan(RandomSource.create(seed), false);
            for (Room room : L.rooms) styleCount[room.style().ordinal()]++;
            if (L.rooms.stream().anyMatch(rm -> rm.style() == BackroomsGenerator.Style.TALL_HALL)) tall++;
            int pct = reachablePercent(L);
            worst = Math.min(worst, pct);
            if (pct < 100) throw new AssertionError("seed " + seed + ": only " + pct + "% of cells reachable");
        }
        StringBuilder sb = new StringBuilder();
        for (var st : BackroomsGenerator.Style.values()) sb.append(st.name().toLowerCase()).append('=').append(styleCount[st.ordinal()]).append(' ');
        System.out.println("[backrooms-test] " + seeds + " layouts: all cells reachable in every one; tall hall in "
                + tall + " (" + (100 * tall / seeds) + "%); rooms by style: " + sb.toString().trim());
    }

    /** Walkable = at least 2 air above the floor. Counts cell centres reached by flood fill from spawn. */
    private static int reachablePercent(Layout L) {
        int S = BackroomsGenerator.SIZE, P = BackroomsGenerator.PITCH, C = BackroomsGenerator.CELLS;
        boolean[][] seen = new boolean[S][S];
        int s = C / 2 * P + 2;
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{s, s});
        seen[s][s] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0], z = c[1] + d[1];
                if (x < 0 || z < 0 || x >= S || z >= S || seen[x][z] || L.airTop[x][z] < 2) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        int open = 0, reached = 0;
        for (int i = 0; i < C; i++)
            for (int j = 0; j < C; j++) {
                // a cell counts if any of its interior columns is reachable (a sealed box may fill its centre)
                boolean any = false, anyOpen = false;
                for (int a = 1; a <= 4; a++)
                    for (int b = 1; b <= 4; b++) {
                        int x = i * P + a, z = j * P + b;
                        if (L.airTop[x][z] >= 2) anyOpen = true;
                        if (seen[x][z]) any = true;
                    }
                if (!anyOpen) continue;
                // the sealed room-within-a-room is meant to be unreachable
                final int ci = i, cj = j;
                boolean sealedRoom = L.rooms.stream().anyMatch(rm ->
                        rm.style() == BackroomsGenerator.Style.ROOM_IN_ROOM
                                && ci >= rm.i0() && ci <= rm.i1() && cj >= rm.j0() && cj <= rm.j1());
                if (sealedRoom && !any) continue;
                open++;
                if (any) reached++;
            }
        return 100 * reached / Math.max(1, open);
    }

    /** Top-down plan: walls, headroom by colour, lights. */
    private static void writeMap(Layout L, Path out) {
        int S = BackroomsGenerator.SIZE, k = 10;
        BufferedImage img = new BufferedImage(S * k, S * k, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int rgb;
                if (L.airTop[x][z] == 0) rgb = 0x6b5a1e;                     // wallpaper wall
                else if (L.airTop[x][z] < L.ceil[x][z]) rgb = 0xa08a3c;     // soffit over an opening
                else if (L.ceil[x][z] == BackroomsGenerator.LOW) rgb = 0xd99a4e;
                else if (L.ceil[x][z] == BackroomsGenerator.TALL) rgb = 0x9cc3d9;
                else rgb = 0xe8d9a0;
                if (L.light[x][z] == 1) rgb = 0xffffff;
                if (L.light[x][z] == 2) rgb = 0xff6060;
                for (int a = 0; a < k; a++) for (int b = 0; b < k; b++) img.setRGB(x * k + a, z * k + b, rgb);
            }
        for (int[] e : L.extras) {
            int rgb = e[3] == 0 ? 0x8a6d1c : e[3] == 2 ? 0x5a3d8a : 0xb07a50;
            for (int a = 2; a < k - 2; a++) for (int b = 2; b < k - 2; b++) img.setRGB(e[0] * k + a, e[2] * k + b, rgb);
        }
        int s = (BackroomsGenerator.CELLS / 2 * BackroomsGenerator.PITCH + 2) * k;
        for (int a = -k; a < 2 * k; a++) for (int b = -k; b < 2 * k; b++)
            if (Math.abs(a - k / 2) + Math.abs(b - k / 2) < k) img.setRGB(s + a, s + b, 0x20a020);
        try {
            Files.createDirectories(out.getParent());
            ImageIO.write(img, "png", out.toFile());
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }
}
