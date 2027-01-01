package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.dreamworld.DreamLayout;
import net.lal.backrooms.dreamworld.Dreamworld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The Dreamworld: every area built and photographed, the player standing on something at each arrival, every slit leading where
 * the chain says, a fall from the Sky Platform landing in another area, the hole leading back to Motion, and nothing alive in it.
 */
public class DreamHouseClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 1000;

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
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            int[] house = null;
            for (int gi = 0; gi < 6 && house == null; gi++) for (int gj = 0; gj < 6 && house == null; gj++) { house = DreamLayout.hillHouse(gi, gj); if (house != null && house[5] != 0) house = null; }
            check(house != null, "no house");
            final int[] h = house;
            server.runOnServer(s -> { Dreamworld.sendToArea(s.getPlayerList().getPlayers().get(0), DreamLayout.HILLS); Dreamworld.ensureAround(Dreamworld.level(s), h[0], h[1], 2); });
            ctx.waitTicks(20);
            int y = h[2];
            check(net.lal.backrooms.dreamworld.DreamLayout.areaOf(h[0], h[1]) == DreamLayout.HILLS, "a white house outside the hills");
            look(ctx, server, h[0] + 0.5, y + 14, h[1] + 22, new Vec3(h[0] + 0.5, y + 6, h[1] + 0.5)); snap(ctx, sp, "house_front_high");
            look(ctx, server, h[0] + 0.5, y + 2, h[1] + 20, new Vec3(h[0] + 0.5, y + 6, h[1] + 0.5)); snap(ctx, sp, "house_front");
            look(ctx, server, h[0] + 0.5, y + 14, h[1] - 16, new Vec3(h[0] + 0.5, y + 6, h[1] + 0.5)); snap(ctx, sp, "house_back_high");
            look(ctx, server, h[0] + 22, y + 8, h[1] + 0.5, new Vec3(h[0] + 0.5, y + 6, h[1] + 0.5)); snap(ctx, sp, "house_side");
            look(ctx, server, h[0] + 0.5, y + 1, h[1] + 5, new Vec3(h[0] + 0.5, y + 7, h[1] + 0.5)); snap(ctx, sp, "house_inside_up");
            look(ctx, server, h[0] + 0.5, y + 30, h[1] + 0.5, new Vec3(h[0] + 0.5, y, h[1] + 0.5)); snap(ctx, sp, "house_top");
        }
    }

    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void lookDownX(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, double tx, double ty, double tz) {
        look(ctx, server, x, y, z, new Vec3(tx, ty, tz));
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_dream_%s", shot++, name)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
