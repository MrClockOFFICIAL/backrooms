package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.dreamworld.DreamLayout;
import net.lal.backrooms.dreamworld.DreamPockets;
import net.lal.backrooms.dreamworld.DreamRide;
import net.minecraft.world.phys.Vec3;

/** Pictures of the Dreamworld's eleven rarer places. */
public class DreamPlacesPhotosClientTest extends DreamPhotosClientTest {
    private static double x(int area) { return DreamLayout.cx(area); }
    private static double z(int area) { return DreamLayout.cz(area); }

    @Override
    protected void shots(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        shot = 3000;
        double B = x(DreamLayout.BEACH), BZ = z(DreamLayout.BEACH), M = x(DreamLayout.MEADOW), MZ = z(DreamLayout.MEADOW), F = x(DreamLayout.BALLOONS), FZ = z(DreamLayout.BALLOONS);
        shoot(ctx, sp, server, "beach_a", B - 8.5, 129, BZ - 34.5, B + 4.5, 131, BZ + 6.5);
        shoot(ctx, sp, server, "beach_b", B + 11.5, 129, BZ - 22.5, B + 2.5, 130, BZ - 6.5);
        server.runOnServer(s -> {                                                                    // (somebody's left it open)
            var L = net.lal.backrooms.dreamworld.Dreamworld.level(s);
            for (int k = 0; k < 2; k++) {
                var at = new net.minecraft.core.BlockPos((int) B + 4, 129 + k, (int) BZ - 10);
                var st = L.getBlockState(at);
                if (st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) L.setBlock(at, st.setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true), 18);
            }
        });
        shoot(ctx, sp, server, "beach_door", B + 2.5, 129, BZ - 14.5, B + 4.7, 130.2, BZ - 9.5);
        shoot(ctx, sp, server, "beach_air", B - 60.5, 160, BZ - 90.5, B + 10.5, 128, BZ + 10.5);
        shoot(ctx, sp, server, "meadow_a", M + 0.5, 129, MZ + 0.5, M + 27.5, 131, MZ + 20.5);
        shoot(ctx, sp, server, "meadow_b", M + 44.5, 132, MZ + 40.5, M + 20.5, 129, MZ - 10.5);
        shoot(ctx, sp, server, "meadow_water", M + 8.5, 129.2, MZ + 8.5, M + 12.5, 128, MZ + 14.5);
        int g = DreamLayout.ground((int) F, (int) FZ) + 1;
        shoot(ctx, sp, server, "balloon_a", F + 0.5, g, FZ + 0.5, F - 60.5, g + 14, FZ - 60.5);
        shoot(ctx, sp, server, "balloon_b", F - 70.5, g + 26, FZ + 60.5, F + 10.5, g + 4, FZ - 10.5);
        long t = server.computeOnServer(s -> s.overworld().getGameTime()) + 60;
        Vec3 d = DreamRide.Balloon.drift(-1, -1, 0, t);
        shoot(ctx, sp, server, "balloon_loose", F + 0.5 + (d.x - F) * 0.45, g + 3, FZ + 0.5 + (d.z - FZ) * 0.45, d.x, d.y + 5, d.z);
        double H = x(DreamLayout.SKYHALL), I = x(DreamLayout.INHILLS), G = x(DreamLayout.GLASS), C = x(DreamLayout.CLASS);
        shoot(ctx, sp, server, "hall_a", H + 0.5, 201, 8.5, H + 0.5, 202.2, 60.5);
        shoot(ctx, sp, server, "hall_b", H - 1.2, 201, 44.5, H + 3.5, 202.4, 50.5);
        shoot(ctx, sp, server, "inhills_a", I + 24.5, 129, -84.5, I - 20.5, 140, 30.5);
        shoot(ctx, sp, server, "inhills_b", I + 2.5, 134, -20.5, I - 20.5, 138, 24.5);
        shoot(ctx, sp, server, "glass_a", G + 0.5, 129, 6.5, G + 0.5, 131.5, 60.5);
        shoot(ctx, sp, server, "glass_b", G + 6.5, 131, 15.5, G - 8.5, 132, 34.5);
        shoot(ctx, sp, server, "class_a", C - 3.5, 129, 4 * DreamPockets.ROOM + 12.5, C + 3.5, 131, 4 * DreamPockets.ROOM + 2.5);
        shoot(ctx, sp, server, "class_b", C - 3.5, 129, 5 * DreamPockets.ROOM + 3.5, C + 7.5, 131, 5 * DreamPockets.ROOM + 9.5);
        shoot(ctx, sp, server, "class_field", C + 30.5, 132, 66.5, C + 5.5, 131, 84.5);
        double R = x(DreamLayout.RAIL), L = x(DreamLayout.FLOAT), N = x(DreamLayout.MOON), S = x(DreamLayout.STAIRS);
        shoot(ctx, sp, server, "rail_station", R - 4.5, 118, -10.5, R - 5.5, 119.4, 6.5);
        shoot(ctx, sp, server, "rail_line", R - 34.5, 134, 30.5, R + 0.5, 114, 120.5);
        for (int k = 0; k < 40 && (only == null || only.contains("rail_train")); k++) {                                // until it's standing at the first station
            double at = server.computeOnServer(s -> DreamRide.Train.along(s.overworld().getGameTime()));
            if (at < 30) break;
            ctx.waitTicks(80);
        }
        shoot(ctx, sp, server, "rail_train", R - 6.5, 118, -5.5, R + 0.5, 118.8, 2.5);
        shoot(ctx, sp, server, "float_a", L - 30.5, 206, -44.5, L + 6.5, 186, 10.5);
        shoot(ctx, sp, server, "float_b", L + 0.5, 187, -6.5, L + 40.5, 188, 0.5);
        shoot(ctx, sp, server, "float_bridge", L + 9.5, 187, 0.5, L + 40.5, 187, 0.5);
        shoot(ctx, sp, server, "moon_a", N + 0.5, 169, 12.5 - DreamPockets.GARDEN_R, N + 0.5, 205, 40.5);
        shoot(ctx, sp, server, "moon_b", N + 36.5, 184, -50.5, N + 0.5, 180, 20.5);
        shoot(ctx, sp, server, "stairs_a", S + 9.5, 113, 0.5, S - 8.5, 126, 20.5);
        shoot(ctx, sp, server, "stairs_out", S + 62.5, 180, -52.5, S + 0.5, 196, 0.5);
        shoot(ctx, sp, server, "stairs_top", S + 0.5, 281, -4.5, S + 0.5, 282, 3.5);
    }

    private final String only = System.getenv("DREAM_SHOTS");
}
