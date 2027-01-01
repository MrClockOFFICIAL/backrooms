package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.MotionPlan;
import net.lal.backrooms.level94.MotionPlan.Kind;
import net.lal.backrooms.level94.MotionPlan.Spot;
import net.minecraft.core.Direction;

/** Motion from all over it: only pictures, for looking at. MOTION_SHOTS=a,b takes only those. */
public class MotionPhotosClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900, G = MotionPlan.GROUND;
    private int shot = 3000;
    private MotionPlan plan;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(320, 180);
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Level94.noSpawns = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode spectator @p");
            server.runCommand("execute in backrooms:level94 run time set 5000");
            server.runCommand("weather clear 999999");
            ctx.runOnClient(mc -> { mc.options.renderDistance().set(4); mc.options.simulationDistance().set(5); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            plan = server.computeOnServer(s -> MotionPlan.of(Level94.level(s)));
            shots(ctx, sp, server);
        } finally {
            Level94.noSpawns = false;
        }
    }

    private double g(double x, double z) { return plan.height((int) Math.floor(x), (int) Math.floor(z)); }

    private void shots(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        shoot(ctx, sp, server, "square", 12, 13.5, .1, 13.5, -4, 3, -10);
        shoot(ctx, sp, server, "square_arrive", 12, .5, .1, 9.5, .5, 2, -20);
        shoot(ctx, sp, server, "square_shops", 9, -6.5, .1, -9.5, -26, 3, -26);
        shoot(ctx, sp, server, "square_board", 6, -8.5, .1, 2.5, -16, 2.5, .5);
        shoot(ctx, sp, server, "town_above", 22, 150.5, 90, 170.5, 0, -10, 0);
        shoot(ctx, sp, server, "town_hills", 20, -20.5, 26, 110.5, 60, 6, 220);
        shoot(ctx, sp, server, "town_road", 14, 65.5, .1, 65.5, -10, 14, 150);
        shoot(ctx, sp, server, "town_down", 24, .5, 230, 60.5, .5, 0, .5);
        List<Spot> houses = plan.spots.stream().filter(s -> s.kind() == Kind.HOUSE).sorted((a, b) -> Double.compare(Math.hypot(a.x(), a.z()), Math.hypot(b.x(), b.z()))).toList();
        for (int k = 0; k < 4; k++) house(ctx, sp, server, "house" + k, houses.get(k * 5), k);
        Spot in = houses.get(0), in2 = houses.get(6);
        rooms(ctx, sp, server, "in_a", in);
        rooms(ctx, sp, server, "in_b", in2);
        Spot cot = plan.spots.stream().filter(s -> s.kind() == Kind.COTTAGE).findFirst().orElse(null);
        if (cot != null) { house(ctx, sp, server, "cottage", cot, 1); local(ctx, sp, server, "cottage_in", cot, 2, 1, -3, -3, 1.5, -1); }
        for (Kind k : new Kind[]{Kind.TOWER, Kind.BEDROOM, Kind.LONE_WALL, Kind.PARKED, Kind.CELLAR, Kind.POND, Kind.TREE}) {
            Spot s = plan.nearest(0, 400, 9, q -> q.kind() == k);
            if (s == null) { System.out.println("[motionphotos] no " + k); continue; }
            int out = k == Kind.TOWER ? 34 : k == Kind.POND ? 26 : k == Kind.PARKED ? 17 : 11;
            local(ctx, sp, server, k.name().toLowerCase(Locale.ROOT), s, out * .5, 1.5, -out, 0, k == Kind.TOWER ? 14 : .5, 0);
        }
        Spot lone = plan.nearest(500, 500, 9, q -> q.kind() == Kind.HOUSE && q.hill());
        if (lone != null) shoot(ctx, sp, server, "lone_hill", 20, lone.x() + 70.5, .1, lone.z() + 62.5, lone.x(), lone.y() - G + 4, lone.z());
        shoot(ctx, sp, server, "hills", 22, 520.5, 14, 430.5, 640, 2, 560);
        shoot(ctx, sp, server, "hills_above", 24, 700.5, 120, 700.5, 860, -20, 860);
        int cx = MotionPlan.CASTLE_X, cz = MotionPlan.CASTLE_Z, top = MotionPlan.CONE_H;
        shoot(ctx, sp, server, "castle_far", 20, 30.5, .1, -70.5, cx, top - 8, cz);
        shoot(ctx, sp, server, "castle_foot", 12, cx + 8.5, .1, cz + 96.5, cx, 30, cz);
        abs(ctx, sp, server, "castle_gate", 10, cx + 9.5, G + top + .1, cz + 28.5, cx, G + top + 6, cz + 6);
        abs(ctx, sp, server, "castle_yard", 6, cx + 13.5, G + top + .1, cz + 14.5, cx - 3, G + top + 9, cz);
        creatures(ctx, sp, server);
        abs(ctx, sp, server, "castle_above", 14, cx + 62.5, G + top + 44, cz + 62.5, cx, G + top, cz);
        abs(ctx, sp, server, "castle_edge", 14, cx + 31.5, G + top + 1.5, cz + 10.5, cx + 70, G + 10, cz + 60);
        abs(ctx, sp, server, "throne", 4, cx + .5, G + top + .1, cz + 3.5, cx + .5, G + top + 2.5, cz - 11);
        abs(ctx, sp, server, "great_hall", 4, cx + 5.5, G + top + 12.1, cz + 3.5, cx - 3, G + top + 13.5, cz - 11);
        int f = 40;
        abs(ctx, sp, server, "fun_a", 8, cx + 5.5, f + 1.5, cz + 21.5, cx + 26, f + 6, cz - 4);
        abs(ctx, sp, server, "fun_b", 8, cx + 42.5, f + 9, cz + 22.5, cx + 8, f + 2, cz - 6);
        abs(ctx, sp, server, "fun_c", 6, cx + 18.5, f + 1, cz - 14.5, cx + 40, f + 3, cz - 12);
        abs(ctx, sp, server, "fun_stair", 4, cx - 5.5, f + .1, cz - 4.5, cx - 14, f + 2, cz - 4.5);
        for (int k = 0; k < 5; k++) abs(ctx, sp, server, "fun_room" + k, 4, cx + 40 - k * 11 + .5, f + 1, cz - 20.5, cx + 40 - k * 11 + .5, f + 2, cz - 30);
        int px = MotionPlan.PIT_X, pz = MotionPlan.PIT_Z;
        shoot(ctx, sp, server, "pit", 12, px + 52.5, 5, pz + 10.5, px - 10, -14, pz);
    }

    private void house(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String n, Spot s, int k) {
        local(ctx, sp, server, n, s, k % 2 == 0 ? 14 : -15, .6, -21, 0, 6, 0);
    }

    private void rooms(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String n, Spot s) {
        local(ctx, sp, server, n + "_front", s, 3.5, 1.05, -2.6, -3, 2.2, -5);
        local(ctx, sp, server, n + "_kitchen", s, 1.5, 1.05, 1.4, -3, 2, 5);
        local(ctx, sp, server, n + "_bedroom", s, 3.2, 6.05, -2.4, -3, 7, -6);
        local(ctx, sp, server, n + "_back", s, 1, 6.05, 1.6, -4, 6.8, 5);
        local(ctx, sp, server, n + "_attic", s, 0, 11.05, 3.5, 0, 12, -6);
    }

    /** From a place in a house's own directions (across, up from its yard, back from its front) to another. */
    private void local(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String n, Spot s, double u, double dy, double v, double tu, double ty, double tv) {
        Direction back = s.face().getOpposite(), right = s.face().getClockWise();
        boolean flip = (s.seed() & 1) != 0 && s.kind() != Kind.CELLAR;
        double a = flip ? -u : u, b = flip ? -tu : tu;
        double x = s.x() + .5 + right.getStepX() * a + back.getStepX() * v, z = s.z() + .5 + right.getStepZ() * a + back.getStepZ() * v;
        double y = Math.abs(v) < 9 ? s.y() + dy : Math.max(s.y(), g(x, z)) + dy;
        abs(ctx, sp, server, n, Math.abs(v) < 9 ? 4 : 11, x, y, z, s.x() + .5 + right.getStepX() * b + back.getStepX() * tv, s.y() + ty, s.z() + .5 + right.getStepZ() * b + back.getStepZ() * tv);
    }

    private void shoot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String n, int view, double x, double up, double z, double tx, double tup, double tz) {
        abs(ctx, sp, server, n, view, x, g(x, z) + up, z, tx, G + tup, tz);
    }

    /** The new models, close to: a Robo-Man, the King, a Deathmoth, the cars and the milk van. */
    private void creatures(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        String only = System.getenv("MOTION_SHOTS");
        if (only != null && !only.isEmpty() && !only.contains("cr_") && !only.contains("an_")) return;
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p %.1f %d %.1f", 12.5, G + 2, 13.5));
        ctx.waitTicks(40);
        // every piece of furniture, on a floor of its own in the sky
        server.runOnServer(s -> {
            var L = Level94.level(s);
            var all = new java.util.ArrayList<net.minecraft.world.level.block.Block>(net.lal.backrooms.level94.Level94Blocks.INTERIOR);
            all.addAll(net.lal.backrooms.level94.Level94Blocks.FURNITURE);
            for (int row = 0; row < 3; row++)
                for (int x = 0; x < 34; x++) for (int z = 0; z < 5; z++) for (int y = 0; y <= 5; y++) if (y == 0 || z == 0)
                    L.setBlock(new net.minecraft.core.BlockPos(x, 200 + y, row * 20 + z), (y == 0 ? net.lal.backrooms.level94.MotionBlocks.FLOOR : net.lal.backrooms.level94.MotionBlocks.PAPER_GREEN).defaultBlockState(), 2);
            for (int i = 0; i < all.size(); i++) {
                var st = all.get(i).defaultBlockState();
                if (st.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)) st = st.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH);
                String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(all.get(i)).getPath();
                boolean up = n.contains("clock") || n.contains("picture") || n.contains("tapestry") || n.contains("ceiling") || n.contains("lantern");
                boolean out = n.contains("bed") || n.contains("bathtub") || n.contains("banquet");
                L.setBlock(new net.minecraft.core.BlockPos(2 + (i % 12) * 5 / 2 + (i % 12) / 4, 201 + (up ? 1 : 0), i / 12 * 20 + (out ? 2 : 1)), st, 2);
            }
        });
        for (int row = 0; row < 3; row++) for (int part = 0; part < 3; part++)
            abs(ctx, sp, server, "cr_furn" + row + part, 4, 7 + part * 10.5, 201.6, row * 20 + 8.2, 7 + part * 10.5, 201.9, row * 20);
        String at = "execute in backrooms:level94 run summon backrooms:";
        server.runCommand(at + "robo_man 13.5 " + G + " 6.5 {NoAI:1b,Rotation:[0f,0f]}");
        server.runCommand(at + "robo_man 15.5 " + G + " 6.5 {NoAI:1b,Rotation:[180f,0f]}");
        server.runCommand(at + "animated_king -13.5 " + G + " 6.5 {Rotation:[0f,0f]}");
        net.lal.backrooms.level94.AnimationEntity.stayByDay = true;
        // the Animations: one like the author's photo, on a hill; five side by side; one running; one ducked; by night, far off
        for (int v = 0; v < 5; v++) server.runCommand(at + String.format(Locale.ROOT, "animation %.1f %d 26.5 {NoAI:1b,Variant:%d,Rotation:[0f,0f]}", 2.5 + v * 2, G, v + 7));
        ctx.waitTicks(20);
        abs(ctx, sp, server, "an_five", 4, 6.5, G + 1.2, 33, 6.5, G + 1.6, 26.5);
        abs(ctx, sp, server, "an_one", 4, 5.6, G + .2, 29.6, 6.5, G + 1.7, 26.5);
        abs(ctx, sp, server, "an_face", 4, 6.5, G + 2.2, 28.4, 6.5, G + 2.4, 26.5);
        abs(ctx, sp, server, "an_side", 4, -3, G + 1.2, 27.5, 2.5, G + 1.6, 26.5);
        // and one alone on a hill, as in the photo
        server.runCommand("execute in backrooms:level94 run tp @p 430.5 120 330.5");
        ctx.waitTicks(100);
        int hy = server.computeOnServer(s -> Level94.surface(Level94.level(s), 430, 330)), cy = server.computeOnServer(s -> Level94.surface(Level94.level(s), 430, 336));
        server.runCommand("execute in backrooms:level94 run time set 11500");
        server.runCommand(at + "animation 430.5 " + hy + " 330.5 {NoAI:1b,Variant:20,Rotation:[0f,0f]}");
        ctx.waitTicks(20);
        abs(ctx, sp, server, "an_hill", 6, 430.5, cy + .1, 336.5, 430.5, hy + 1.9, 330.5);
        server.runCommand("execute in backrooms:level94 run time set 6000");
        server.runCommand("execute in backrooms:level94 run tp @p 6.5 " + (G + 2) + " 32.5");
        ctx.waitTicks(60);
        ctx.runOnClient(mc -> {
            for (var e : mc.level.entitiesForRendering()) if (e instanceof net.lal.backrooms.level94.AnimationEntity a && !(a instanceof net.lal.backrooms.level94.KingEntity)) {
                boolean run = a.getVariant() % 2 == 1;
                a.debugPose = run ? 1 : 2;
            }
        });
        ctx.waitTicks(25);
        abs(ctx, sp, server, "an_run_and_duck", 4, 4.5, G + 1.2, 32, 6.5, G + 1.4, 26.5);
        abs(ctx, sp, server, "an_run_side", 4, -2.5, G + 1.2, 30, 4.5, G + 1.4, 26.5);
        server.runCommand("execute in backrooms:level94 run time set 18000");
        ctx.waitTicks(20);
        server.runCommand(at + "deathmoth 6.5 " + (G + 4) + " 37.5 {NoAI:1b,NoGravity:1b,Rotation:[20f,0f]}");
        abs(ctx, sp, server, "an_night", 4, 6.5, G + 1.6, 50, 6.5, G + 1.6, 26.5);
        server.runCommand("effect give @a night_vision 999 0 true");
        ctx.waitTicks(10);
        abs(ctx, sp, server, "cr_moth", 4, 6.5, G + 4.2, 40.3, 6.5, G + 4.4, 37.5);
        abs(ctx, sp, server, "cr_moth_top", 4, 8.2, G + 6.2, 39.2, 6.5, G + 4.4, 37.5);
        server.runCommand("execute in backrooms:level94 run time set 6000");
        ctx.waitTicks(10);
        net.lal.backrooms.level94.AnimationEntity.stayByDay = false;
        ctx.waitTicks(10);
        abs(ctx, sp, server, "cr_robo", 4, 14.5, G + .1, 9.6, 14.5, G + 1.1, 6.5);
        abs(ctx, sp, server, "cr_king", 4, -12.7, G + .1, 9.8, -13.5, G + 1.3, 6.5);
        for (int kind = 5; kind <= 6; kind++) {
            int k = kind;
            MotionPlan.Thing t = plan.things.stream().filter(q -> q.kind() == k).min(java.util.Comparator.comparingDouble(q -> Math.hypot(q.x(), q.z()))).orElseThrow();
            int[] c = server.computeOnServer(s -> {                                                // which way it faces, and its middle
                var L = Level94.level(s);
                var st = L.getBlockState(new net.minecraft.core.BlockPos(t.x(), G, t.z()));
                if (!(st.getBlock() instanceof net.lal.backrooms.level94.VehicleBlock v)) return new int[]{0, -1, 0, 0};
                Direction f = st.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
                var o = v.origin(new net.minecraft.core.BlockPos(t.x(), G, t.z()), st).relative(f.getOpposite(), v.length / 2);
                return new int[]{f.getStepX(), f.getStepZ(), o.getX(), o.getZ()};
            });
            double fx = c[0], fz = c[1], rx = -fz, rz = fx, x = c[2] + .5 + rx * .5, z = c[3] + .5 + rz * .5;
            String n = k == 5 ? "cr_car" : "cr_van";
            abs(ctx, sp, server, n, 4, x + fx * 5 + rx * 3.6, G + .4, z + fz * 5 + rz * 3.6, x, G + .9, z);
            abs(ctx, sp, server, n + "_side", 4, x - rx * 5, G + .3, z - rz * 5, x, G + 1, z);
            abs(ctx, sp, server, n + "_back", 4, x - fx * 5.5 - rx * 2.6, G + .8, z - fz * 5.5 - rz * 2.6, x, G + .9, z);
        }
    }

    private void abs(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String n, int far, double x, double y, double z, double tx, double ty, double tz) {
        String only = System.getenv("MOTION_SHOTS");
        int id = shot++, view = Math.min(far, 14);                                          // (the sandbox draws in software, and has only so much memory)
        if (only != null && !only.isEmpty() && Arrays.stream(only.split(",")).noneMatch(q -> n.equals(q) || q.endsWith("_") && n.startsWith(q))) return;
        ctx.runOnClient(mc -> { mc.options.renderDistance().set(view); mc.options.broadcastOptions(); });
        double dx = tx - x, dy = ty - (y + 1.62), dz = tz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level94 run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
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
        System.out.println("[motionphotos] " + n + ": " + last + " chunks after " + waited + " ticks");
        ctx.takeScreenshot(TestScreenshotOptions.of(id + "_motion_" + n).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
