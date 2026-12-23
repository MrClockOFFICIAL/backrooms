package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.level0.L0Config;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Photographs of a section made as split-level as it can be (every section, most zones), to show the steepest ramps and the most stairs there are. */
public class SplitLevelPhotoClientTest implements FabricClientGameTest {
    private int shot;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        L0Config.get().splitSections = 1.0;
        L0Config.get().splitShare = 0.9;
        net.lal.backrooms.Level0Basement.never = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            Layout best = null;
            int bestSpan = -1, bx = 0, bz = 0, bdir = 0;
            for (int t = 0; t < 6; t++) {
                final int tt = t;
                Layout L = server.computeOnServer(s -> BackroomsGenerator.generateFloor(s.overworld(), 40 + tt, 40, 0, 64, null, RandomSource.create(700 + tt)));
                if (L == null) continue;
                int n = BackroomsGenerator.SIZE;
                for (int x = 10; x < n - 10; x += 2)
                    for (int z = 10; z < n - 18; z += 2) {
                        if (L.airTop[x][z] < 2 || L.airTop[x][z + 12] < 2) continue;
                        int span = Math.abs(L.rise[x][z + 12] - L.rise[x][z]);
                        boolean open = true;
                        for (int q = 0; q <= 12 && open; q++) open = L.airTop[x][z + q] >= 3;
                        if (open && span > bestSpan) { bestSpan = span; best = L; bx = x; bz = z; bdir = L.rise[x][z + 12] > L.rise[x][z] ? 1 : -1; }
                    }
            }
            if (best == null) throw new AssertionError("no split section was built");
            System.out.printf(Locale.ROOT, "[split] steepest slope found: %d half blocks over 12 columns%n", bestSpan);
            int floor = best.origin.getY();
            int lowZ = bdir > 0 ? bz : bz + 12, highZ = bdir > 0 ? bz + 12 : bz;
            double lowY = floor + Math.floorDiv(best.rise[bx][lowZ] + 1, 2) + 1, highY = floor + Math.floorDiv(best.rise[bx][highZ] + 1, 2) + 1;
            double wx = best.origin.getX() + bx + 0.5, wlz = best.origin.getZ() + lowZ + 0.5, whz = best.origin.getZ() + highZ + 0.5;
            look(ctx, server, wx, lowY, wlz, new Vec3(wx, highY + 1.5, whz));
            snap(ctx, sp, "split_ramp_from_the_bottom");
            look(ctx, server, wx, highY, whz, new Vec3(wx, lowY + 1.0, wlz));
            snap(ctx, sp, "split_ramp_from_the_top");
            double mx = wx, mz = (wlz + whz) / 2, my = (lowY + highY) / 2;
            look(ctx, server, mx + 5, my + 6, mz, new Vec3(mx, my, mz));
            snap(ctx, sp, "split_ramp_from_the_side");
        } finally {
            L0Config.get().splitSections = 0.02;
            L0Config.get().splitShare = 0.30;
        }
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z,
                (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))));
        ctx.waitTicks(3);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(20);
        try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(200); }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_%s", shot++, name)).withSize(1600, 900)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
