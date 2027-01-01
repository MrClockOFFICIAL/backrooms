package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.clock.ClockDimension;
import net.lal.backrooms.clock.TownPlan;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The clock town from all over it: only pictures, for looking at. CLOCK_SHOTS=a,b takes only those ("in_" takes all that begin so). */
public class TownPhotosClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900, Y = TownPlan.Y;
    private int shot = 4000;
    private TownPlan plan;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(320, 180);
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
            server.runCommand("gamemode spectator @p");
            server.runCommand("execute in backrooms:clock run time set " + (System.getenv("CLOCK_HOUR") == null ? 4500 : Math.floorMod((int) (Double.parseDouble(System.getenv("CLOCK_HOUR")) * 1000) - 6000, 24000)));
            server.runCommand("weather clear 999999");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(4); mc.options.simulationDistance().set(5); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            plan = server.computeOnServer(s -> TownPlan.of(ClockDimension.level(s)));
            if (System.getenv("CLOCK_FILMS") != null) films(ctx, sp, server);
            if (System.getenv("CLOCK_FILMS") != null) { server.runCommand("gamerule advance_time false"); hour(server, 10.5); }
            if (System.getenv("CLOCK_FILMS") == null || System.getenv("CLOCK_SHOTS") != null) shots(ctx, sp, server);
        }
    }

    /** Moving pictures: CLOCK_FILMS=crowd,cars,... each a run of frames, two ticks apart unless it says otherwise. */
    private void films(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        java.util.List<String> want = Arrays.asList(System.getenv("CLOCK_FILMS").split(","));
        server.runCommand("gamerule advance_time true");
        for (double[] h : new double[][]{{8.04, 0}, {12.04, 1}, {17.04, 2}}) if (want.contains("crowd" + (int) h[1])) {
            hour(server, h[0]);
            int k = (int) h[1] == 0 ? 2 : (int) h[1] == 1 ? 1 : 6;
            double f = 150;
            abs(ctx, sp, server, "film", 8, TownPlan.px(k, f) + 9 * Math.cos(Math.toRadians(k * 30)), Y + 1.2, TownPlan.pz(k, f) + 9 * Math.sin(Math.toRadians(k * 30)), TownPlan.px(k, 0), Y + 1, TownPlan.pz(k, 0));
            hour(server, h[0]);
            ctx.waitTicks(80);
            double[] v = null;
            for (int i = 0; i < 20 && v == null; i++) { ctx.waitTicks(20); v = server.computeOnServer(s -> net.lal.backrooms.clock.TownLook.ahead(ClockDimension.level(s))); }
            if (v == null) { System.out.println("[clockphotos] nobody walking"); continue; }
            look(ctx, server, v);
            run(ctx, "crowd" + (int) h[1], 44, 2);
        }
        if (want.contains("cars")) {
            hour(server, 17.1);
            abs(ctx, sp, server, "film", 10, 9.5, Y + 2.5, -140.5, -1, Y + 1, -200);
            for (int i = 0; i < 40 && server.computeOnServer(s -> ClockDimension.level(s).getEntitiesOfClass(net.lal.backrooms.clock.CarEntity.class, new net.minecraft.world.phys.AABB(-12, Y - 2, -205, 12, Y + 5, -150)).size()) < 2; i++) ctx.waitTicks(10);
            run(ctx, "cars", 50, 3);
        }
        if (want.contains("gears")) {
            abs(ctx, sp, server, "film", 5, 8.5, Y + 88, 8.5, 0, Y + 88 + 11, -2);
            run(ctx, "gears", 40, 2);
        }
        if (want.contains("pendulum")) {
            abs(ctx, sp, server, "film", 5, 7.5, Y + 2, 8.5, 0, Y + 26, -2);
            run(ctx, "pendulum", 40, 4);
        }
        if (want.contains("works")) {
            abs(ctx, sp, server, "film", 6, TownPlan.px(7, 273), 82, TownPlan.pz(7, 273), TownPlan.px(7, 500), 79, TownPlan.pz(7, 500));
            run(ctx, "works", 44, 2);
        }
        if (want.contains("day")) {
            abs(ctx, sp, server, "film", 14, 60.5, Y + 62, -150.5, 0, Y + 78, 0);
            for (int i = 0; i < 60; i++) { hour(server, i * 24 / 60.0 + 5); ctx.waitTicks(4); frame(ctx, "day", i); }
        }
        if (want.contains("hourless")) {
            hour(server, 23.8);
            server.runCommand("gamemode survival @p");
            abs(ctx, sp, server, "film", 8, 9.5, Y, -299.5, 9.0, Y + 1.6, -200);
            ctx.waitTicks(60);
            server.runOnServer(s -> net.lal.backrooms.clock.TownThirteen.begin(ClockDimension.level(s), false));
            for (int i = 0; i < 160 && server.computeOnServer(s -> net.lal.backrooms.clock.TownThirteen.walker() == null); i++) ctx.waitTicks(10);
            server.runOnServer(s -> { var c = net.lal.backrooms.clock.TownThirteen.walker(); if (c != null) c.teleportTo(9.5, Y, -274.5); });
            run(ctx, "hourless", 64, 3);
        }
    }

    private static void hour(TestServerContext server, double h) { server.runCommand("execute in backrooms:clock run time set " + Math.floorMod((int) (h * 1000) - 6000, 24000)); }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double[] v) {
        double dx = v[3] - v[0], dy = v[4] - v[1] - 1.62, dz = v[5] - v[2];
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %.2f %.2f %.2f %.1f %.1f", v[0], v[1], v[2], Math.toDegrees(Math.atan2(-dx, dz)), -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
        ctx.waitTicks(4);
    }

    private static void run(ClientGameTestContext ctx, String n, int frames, int step) {
        for (int i = 0; i < frames; i++) { frame(ctx, n, i); ctx.waitTicks(step); }
    }

    private static void frame(ClientGameTestContext ctx, String n, int i) {
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "townfilm_%s_%02d", n, i)).withSize(960, 540).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private void shots(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        abs(ctx, sp, server, "arrive", 14, .5, Y, -595.5, .5, Y + 40, -300);
        abs(ctx, sp, server, "rim", 9, 30.5, Y + 6, -540.5, 0, Y + 22, -612);
        abs(ctx, sp, server, "rim_out", 9, 40.5, Y + 4, -690.5, 0, Y + 16, -626);
        abs(ctx, sp, server, "plaza", 9, 45.5, Y, -45.5, 0, Y + 50, 0);
        abs(ctx, sp, server, "tower", 14, 90.5, Y + 40, -130.5, 0, Y + 85, 0);
        abs(ctx, sp, server, "tower_face", 9, 20.5, Y + 105, -62.5, 0, Y + 104, -13);
        abs(ctx, sp, server, "above", 14, 120.5, Y + 130, 120.5, 0, Y - 20, -40);
        for (int h = 0; h < 12; h++) {
            abs(ctx, sp, server, "district" + h, 12, TownPlan.px(h + .1, 280) + .5, Y + 48, TownPlan.pz(h + .1, 280) + .5, TownPlan.px(h + .2, 400), Y, TownPlan.pz(h + .2, 400));
            abs(ctx, sp, server, "street" + h, 9, TownPlan.px(h, 345) + .5, Y + 1, TownPlan.pz(h, 345) + .5, TownPlan.px(h + .06, 260), Y + 7, TownPlan.pz(h + .06, 260));
        }
        for (Type t : Type.values()) {
            Lot l = plan.nearest(0, 0, q -> q.type() == t);
            if (l == null) { System.out.println("[clockphotos] no " + t); continue; }
            String n = t.name().toLowerCase(Locale.ROOT);
            int hw = t.w / 2, d = t.d;
            local(ctx, sp, server, "out_" + n, 7, l, hw * .7 + 4, 4, -Math.max(9, hw * 1.1), 0, 5, 1);
            local(ctx, sp, server, "in_" + n + "_a", 4, l, l.doorU(), 0, 1.2, -hw * .3, 1.2, d * .6);
            local(ctx, sp, server, "in_" + n + "_b", 4, l, -hw + 2, .4, d - 2.5, hw * .3, 1, 2);
            local(ctx, sp, server, "in_" + n + "_up", 4, l, hw - 2, 5.3, 2.5, -hw * .5, 6, d - 2);
        }
        abs(ctx, sp, server, "u_tunnel", 5, .5, 129, -60.5, .5, 130, -100);
        abs(ctx, sp, server, "u_ring", 5, TownPlan.px(.5, 150), 129, TownPlan.pz(.5, 150), TownPlan.px(.7, 150), 130, TownPlan.pz(.7, 150));
        for (int k = 0; k < 12; k++) for (int i = 0; i < 3; i++) abs(ctx, sp, server, "u_hall" + k + "_" + i, 6, TownPlan.px(k, new int[]{110, 290, 490}[i] - 17), 82, TownPlan.pz(k, new int[]{110, 290, 490}[i] - 17), TownPlan.px(k, 500), 79, TownPlan.pz(k, 500));
        abs(ctx, sp, server, "u_floor", 6, TownPlan.px(4, 97), 62, TownPlan.pz(4, 97), TownPlan.px(4.1, 122), 76, TownPlan.pz(4.1, 122));
        abs(ctx, sp, server, "u_side", 6, TownPlan.px(1, 110) + 14, 84, TownPlan.pz(1, 110) + 9, TownPlan.px(1, 110), 78, TownPlan.pz(1, 110));
        abs(ctx, sp, server, "u_gallery", 6, .5, 82, -40.5, .5, 85, -90);
        abs(ctx, sp, server, "u_shaft", 6, 24, 82, .5, 0, 40, -3);
        abs(ctx, sp, server, "u_spring", 6, 20.5, 26, 0, 0, 25, 0);
        net.lal.backrooms.clock.TownWorks.views(plan).forEach((n, v) -> abs(ctx, sp, server, n, 5, v[0], v[1], v[2], v[3], v[4], v[5]));
        tears(ctx, sp, server);
        BlockPos e = net.lal.backrooms.clock.TownWorks.deep(plan, 0), s = net.lal.backrooms.clock.TownWorks.deep(plan, 1), q = net.lal.backrooms.clock.TownWorks.deep(plan, 2);
        if (e != null) { abs(ctx, sp, server, "u_base_rows", 5, e.getX() - 13, 113, e.getZ() + 3.5, e.getX() + 6, 114, e.getZ() + 9); abs(ctx, sp, server, "u_base_glass", 5, e.getX() + 6, 113, e.getZ() - 4, e.getX() + 8.5, 114.5, e.getZ() - 10); abs(ctx, sp, server, "u_base_hand", 5, e.getX() - 5, 113, e.getZ() - 4, e.getX() - 8, 113, e.getZ() - 9); }
        if (q != null) { abs(ctx, sp, server, "u_stair", 6, q.getX() + 6, Y + 4, q.getZ() - 6, q.getX(), Y - 4, q.getZ() + 8); }
        if (s != null) abs(ctx, sp, server, "u_shed", 5, s.getX() + .5, 129, s.getZ() / 2.0, s.getX() + .5, 130, s.getZ());
        abs(ctx, sp, server, "land_a", 14, 20.5, Y + 30, -700.5, 160, Y - 6, -900);
        abs(ctx, sp, server, "land_b", 14, 1200.5, Y + 40, 900.5, 1320, Y - 10, 1000);
        abs(ctx, sp, server, "land_road", 14, .5, Y + 12, -1100.5, 0, Y, -1200);
    }

    /** What is seen through the tears (tear_src: the pictures tools/make_tear.py is given), the lump, the tear it leaves, and the soldiers' machine running. */
    private void tears(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        String only = System.getenv("CLOCK_SHOTS");
        if (only != null && !only.isEmpty() && !only.contains("tear") && !only.contains("g_open")) return;
        BlockPos den = server.computeOnServer(s -> { var L = net.lal.backrooms.lattice.Lattice.level(s); BlockPos q = net.lal.backrooms.lattice.OosnaDen.doorSpot(L.getSeed()); L.getChunk(q); return q; });
        String lat = server.computeOnServer(s -> net.lal.backrooms.lattice.Lattice.level(s).dimension().identifier().toString());
        if (only == null || only.contains("tear_src")) {
            ctx.runOnClient(mc -> mc.options.fov().set(110));
            abs(ctx, sp, server, "tear_src_town", 14, 6.5, Y + 16, -215.5, 6.5, Y + 17.62, -100);
            still(ctx, "tear_town", 768, 768);
            server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.1f %d %.1f 0 0", lat, den.getX() + .5, den.getY(), den.getZ() + .5));
            ctx.waitTicks(160);
            for (int a = 0; a < 4; a++) { server.runCommand("execute as @p at @s run tp @s ~ ~ ~ " + a * 90 + " 0"); ctx.waitTicks(10); still(ctx, "tear_den" + a, 768, 768); }
            ctx.runOnClient(mc -> mc.options.fov().set(70));
        }
        if (only == null || only.contains("tear_see")) {
            server.runCommand("execute in minecraft:overworld run tp @p 0.5 150 0.5 0 5");
            ctx.waitTicks(60);
            server.runCommand("execute in minecraft:overworld run fill -9 149 -9 9 149 9 minecraft:stone_bricks");
            server.runCommand("execute in minecraft:overworld run setblock 0 150 4 backrooms:shielded_anomalous_alloy");
            server.runCommand("execute in minecraft:overworld run setblock -6 150 5 backrooms:clock_crack");
            server.runCommand("execute in minecraft:overworld run setblock 6 150 5 backrooms:clock_crack[axis=z]");
            server.runCommand("execute in minecraft:overworld run setblock 6 150 -5 backrooms:shielded_anomalous_alloy");
            double[][] at = {{.5, 150, 2.2, 0, 32}, {-1.2, 150, 2.6, -38, 24}, {-5.5, 150, 1.5, 0, -2}, {-3, 150, 1.8, 35, -2}, {-8.4, 150, 2.2, -42, -2}, {1.5, 150, 5.5, -90, 0}, {-5.5, 150, 8.6, 180, 0}, {0, 151, -6, 0, 6}};
            for (int i = 0; i < at.length; i++) {
                server.runCommand(String.format(Locale.ROOT, "execute in minecraft:overworld run tp @p %.2f %.2f %.2f %.1f %.1f", at[i][0], at[i][1], at[i][2], at[i][3], at[i][4]));
                ctx.waitTicks(30);
                still(ctx, "tear_see" + i, 960, 540);
            }
        }
        if (only == null || only.contains("g_open")) {
            var v = net.lal.backrooms.clock.TownWorks.views(plan);
            server.runOnServer(s -> {
                var L = ClockDimension.level(s);
                BlockPos r = net.lal.backrooms.clock.TownGate.ring(plan);
                for (BlockPos q : BlockPos.betweenClosed(r.offset(0, 0, -2), r.offset(0, 4, 2))) { L.getChunk(q); L.setBlock(q, net.lal.backrooms.clock.ClockBlocks.CLOCK_CRACK.defaultBlockState().setValue(net.lal.backrooms.clock.ClockBlocks.CrackBlock.AXIS, Direction.Axis.Z)
                        .setValue(net.lal.backrooms.clock.ClockBlocks.CrackBlock.TILE, q.equals(r) ? 0 : 1), 3); }
            });
            for (String n : new String[]{"g_hall", "g_hall_far"}) { double[] q = v.get(n); abs(ctx, sp, server, "film", 5, q[0], q[1], q[2], q[3], q[4], q[5]); ctx.waitTicks(20); still(ctx, n.replace("g_", "g_open_"), W, H); }
        }
    }

    private static void still(ClientGameTestContext ctx, String n, int w, int h) { ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(w, h).disableCounterPrefix().withDestinationDir(Path.of("screenshots"))); }

    /** From a place in a building's own directions (across, up from its floor, back from its front) to another. */
    private void local(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String n, int view, Lot l, double u, double dy, double v, double tu, double ty, double tv) {
        Direction back = l.front().getOpposite(), right = l.front().getClockWise();
        double bx = l.doorX() + back.getStepX() - right.getStepX() * l.doorU() + .5, bz = l.doorZ() + back.getStepZ() - right.getStepZ() * l.doorU() + .5;
        abs(ctx, sp, server, n, view, bx + right.getStepX() * u + back.getStepX() * v, l.y() + dy, bz + right.getStepZ() * u + back.getStepZ() * v,
                bx + right.getStepX() * tu + back.getStepX() * tv, l.y() + ty, bz + right.getStepZ() * tu + back.getStepZ() * tv);
    }

    private void abs(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String n, int far, double x, double y, double z, double tx, double ty, double tz) {
        String only = System.getenv("CLOCK_SHOTS");
        int id = shot++, view = Math.min(far, 14);                                          // (the sandbox draws in software, and has only so much memory)
        if (!n.equals("film") && only != null && !only.isEmpty() && Arrays.stream(only.split(",")).noneMatch(q -> n.equals(q) || q.endsWith("_") && n.startsWith(q))) return;
        ctx.runOnClient(mc -> { mc.options.renderDistance().set(view); mc.options.broadcastOptions(); });
        double dx = tx - x, dy = ty - (y + 1.62), dz = tz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:clock run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(13);
        int last = -1, still = 0, waited = 0, want = (int) (Math.PI * view * view * 0.9);
        while ((still < 4 || last < want) && waited < 600) {
            ctx.waitTicks(5);
            waited += 5;
            int[] c = new int[2];
            ctx.runOnClient(mc -> {
                c[0] = mc.level.getChunkSource().getLoadedChunksCount();
                c[1] = mc.levelRenderer.hasRenderedAllSections() ? 1 : 0;
                int px = mc.player.chunkPosition().x(), pz = mc.player.chunkPosition().z(), e = view - 1;
                for (int[] d : new int[][]{{0, 0}, {e, 0}, {-e, 0}, {0, e}, {0, -e}}) if (!mc.level.getChunkSource().hasChunk(px + d[0], pz + d[1])) c[1] = 0;
            });
            still = c[0] == last && c[1] == 1 ? still + 1 : 0;
            last = c[0];
        }
        System.out.println("[clockphotos] " + n + ": " + last + " chunks after " + waited + " ticks");
        if (n.equals("film")) return;
        ctx.takeScreenshot(TestScreenshotOptions.of(id + "_clock_" + n).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
