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

/** The Dreamworld from where the reference photos were taken: only pictures, for looking at beside them. */
public class DreamPhotosClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    protected int shot = 2000;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(320, 180);                    // waiting is quick in a small window; the pictures are drawn at their own size
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Dreamworld.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p saturation 99999 5 true");
            server.runCommand("gamemode spectator @p");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(4); mc.options.simulationDistance().set(5); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });

            shots(ctx, sp, server);
        } finally {
            Dreamworld.pauseBuilding = false;
        }
    }

    /** Every picture there is to take. */
    protected void shots(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        var k = net.lal.backrooms.dreamworld.DreamConfig.get();
        int[] h = null;
        for (int r = 0; r < 6 && h == null; r++) for (int gi = -r; gi <= r && h == null; gi++) for (int gj = -r; gj <= r && h == null; gj++) {
            int[] q = DreamLayout.hillHouse(gi, gj);
            if (q != null && q[5] == 0 && q[4] == 0 && (q[3] & 1) == 0) h = q;
        }
        double hx = h[0], hz = h[1], CX = k.craterX, CZ = k.craterZ, SX = DreamLayout.cx(DreamLayout.SKY), KX = DreamLayout.cx(DreamLayout.CORRIDOR), RX = DreamLayout.cx(DreamLayout.ROOM),
                LX = DreamLayout.cx(DreamLayout.LONELY), LZ = DreamLayout.cz(DreamLayout.LONELY), DZ = DreamLayout.cz(DreamLayout.POPPY), QX = DreamLayout.cx(DreamLayout.HALLS), WX = DreamLayout.cx(DreamLayout.WIND);
        // the nearest carriage with its side open
        double DXa = 0, DZa = DZ, DXb = 0, DZb = DZ;
        for (int i = 0; i < k.trainCarriages; i++) {
            int z0 = (int) DZ - k.trainCarriages * 11 + i * 22 + 1;
            if (DreamLayout.unit(i, (int) DZ, 51) >= 0.45) continue;
            int side = DreamLayout.unit(0, z0, 52) < 0.5 ? 1 : -1;
            DXa = side * 4.2 + 0.5; DZa = z0 + 11.4; DXb = -side * 1.5; DZb = z0 + 1;
            if (i > 8) break;
        }
        shoot(ctx, sp, server, "house", hx+11.5, DreamLayout.ground((int) Math.floor(hx+11.5), (int) Math.floor(hz+15.5)) + 1, hz+15.5, hx+3.5, (DreamLayout.ground((int) Math.floor(hx+11.5), (int) Math.floor(hz+15.5)) + 1) +4, hz+0.5);
        shoot(ctx, sp, server, "hills_houses", -20.5, DreamLayout.ground((int) Math.floor(-20.5), (int) Math.floor(-90.5)) + 1, -90.5, 90.5, (DreamLayout.ground((int) Math.floor(-20.5), (int) Math.floor(-90.5)) + 1) +6, -300.5);
        shoot(ctx, sp, server, "crater_rim", CX-150.5, DreamLayout.ground((int) Math.floor(CX-150.5), (int) Math.floor(CZ+40.5)) + 1, CZ+40.5, CX+20.5, (DreamLayout.ground((int) Math.floor(CX-150.5), (int) Math.floor(CZ+40.5)) + 1) -8, CZ-10.5);
        shoot(ctx, sp, server, "crater_slope", CX-62.5, DreamLayout.ground((int) Math.floor(CX-62.5), (int) Math.floor(CZ+8.5)) + 1, CZ+8.5, CX+16.5, (DreamLayout.ground((int) Math.floor(CX-62.5), (int) Math.floor(CZ+8.5)) + 1) -60, CZ+0.5);
        shoot(ctx, sp, server, "crater_wall", CX-90.5, DreamLayout.ground((int) Math.floor(CX-90.5), (int) Math.floor(CZ+4.5)) + 1, CZ+4.5, CX-160.5, (DreamLayout.ground((int) Math.floor(CX-90.5), (int) Math.floor(CZ+4.5)) + 1) +22, CZ-90.5);
        shoot(ctx, sp, server, "sky_window", SX+2.6, 201, 9.4, SX+40.5, 188, 40.5);
        shoot(ctx, sp, server, "sky_open", SX+0.5, 201, 20.5, SX+0.5, 202, 90.5);
        shoot(ctx, sp, server, "corridor", KX+1.8, 129, 20.5, KX+0.1, 130.4, 90.5);
        shoot(ctx, sp, server, "corridor_window", KX+0.5, 129, 31.5, KX-4.5, 131, 38.5);
        shoot(ctx, sp, server, "room_slit", RX+1.9, 129, 5.2, RX+0.6, 130.3, -1);
        shoot(ctx, sp, server, "room_wide", RX-6.5, 129, 11.5, RX+6.5, 130.6, -1);
        shoot(ctx, sp, server, "blue_house", LX-66.5, 152, LZ-84.5, LX-34.5, 122, LZ-134.5);
        shoot(ctx, sp, server, "blue_yard", LX-12.5, 129, LZ-118.5, LX-28.5, 132, LZ-134.5);
        shoot(ctx, sp, server, "pink_road", LX+47.5, 129, LZ+99.5, LX+112.5, 134, LZ+119.5);
        shoot(ctx, sp, server, "pink_pit", LX+69.5, 129, LZ+118.2, LX+76.5, 106, LZ+107.5);
        shoot(ctx, sp, server, "pink_front", LX+92.5, 129, LZ+120.5, LX+112.5, 134, LZ+120.5);
        shoot(ctx, sp, server, "striped", LX+238.5, 129, LZ-195.5, LX+238.5, 132, LZ-300.5);
        shoot(ctx, sp, server, "train_a", 13.5, 129, DZ-60.5, 1.5, 131.5, DZ+40.5);
        shoot(ctx, sp, server, "train_b", 16.5, 129, DZ-20.5, 4.5, 132, DZ-80.5);
        shoot(ctx, sp, server, "train_inside", 0.5, 129, DZ+2.5, 0.5, 130.7, DZ+30.5);
        shoot(ctx, sp, server, "train_door", DXa, 129, DZa, DXb, 130.2, DZb);
        shoot(ctx, sp, server, "halls_a", QX+0.5, 129, 6.5, QX+4.5, 134, 60.5);
        shoot(ctx, sp, server, "halls_b", QX+1.5, 129, 22.5, QX+9.5, 135, -40.5);
        shoot(ctx, sp, server, "wind_road", WX+12.5, 129, 120.5, WX-30.5, 170, 250.5);
        shoot(ctx, sp, server, "wind_villa", WX+34.5, 129, 72.5, WX+2.5, 142, 0.5);
        shoot(ctx, sp, server, "wind_up", WX+8.5, 129, 30.5, WX+22.5, 172, -60.5);
        shoot(ctx, sp, server, "villa_stream", WX+26.5, 129, 2.5, WX-20.5, 130, 2.5);
        shoot(ctx, sp, server, "villa_shelf", WX-14.5, 129, -3.5, WX-14.5, 131, -11.5);
        shoot(ctx, sp, server, "villa_sofa", WX-24.5, 129, 8.5, WX-33.5, 130, 2.5);
        shoot(ctx, sp, server, "villa_plants", WX+5.5, 129, -2.5, WX+5.5, 131, -9.5);
        shoot(ctx, sp, server, "villa_side", WX+38.5, 129, 7.5, WX+38.5, 130.5, -5.5);
        shoot(ctx, sp, server, "villa_window", WX-4.5, 129, 4.5, WX+4.5, 131, 18.5);
        shoot(ctx, sp, server, "villa_up", WX+16.5, 135, -9.5, WX+26.5, 136, -2.5);
    }

    protected void shoot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String name, double x, double y, double z, double tx, double ty, double tz) {
        String only = System.getenv("DREAM_SHOTS");
        shot++;
        if (only != null && !only.isEmpty() && !java.util.Arrays.asList(only.split(",")).contains(name)) return;
        shot--;
        // inside, only what's near needs drawing (the sandbox draws in software)
        boolean near = name.startsWith("villa") || name.startsWith("room") || name.startsWith("train_i") || name.startsWith("train_d") || name.equals("sky_window") || name.equals("corridor_window") || name.startsWith("blue_y") || name.equals("pink_pit");
        int view = near ? 4 : Integer.getInteger("dream.view", 14);
        ctx.runOnClient(mc -> { mc.options.renderDistance().set(view); mc.options.broadcastOptions(); });      // (and tell the server)
        look(ctx, server, x, y, z, new Vec3(tx, ty, tz));
        ctx.waitTicks(10);
        snap(ctx, sp, name);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        int v = ctx.computeOnClient(mc -> mc.options.renderDistance().get());
        int last = -1, still = 0, waited = 0, want = (int) (Math.PI * v * v * 0.9);        // the whole circle of chunks, not just what's come so far
        while ((still < 4 || last < want) && waited < 600) {                                               // (the built-in wait wants every chunk in range, corners too, and runs to its limit)
            ctx.waitTicks(5);
            waited += 5;
            int[] n = new int[2];
            ctx.runOnClient(mc -> { n[0] = mc.level.getChunkSource().getLoadedChunksCount(); n[1] = mc.levelRenderer.hasRenderedAllSections() ? 1 : 0;
                int px = mc.player.chunkPosition().x(), pz = mc.player.chunkPosition().z(), e = v - 1;             // (and here, not where we were a moment ago)
                for (int[] d : new int[][]{{0, 0}, {e, 0}, {-e, 0}, {0, e}, {0, -e}}) if (!mc.level.getChunkSource().hasChunk(px + d[0], pz + d[1])) n[1] = 0;
            });
            still = n[0] == last && n[1] == 1 ? still + 1 : 0;
            last = n[0];
        }
        System.out.println("[dreamphotos] " + name + ": " + last + " chunks after " + waited + " ticks");
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_dream_%s", shot++, name)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
