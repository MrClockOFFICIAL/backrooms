package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.level0.L0Config;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.shop.EndProps;
import net.lal.backrooms.shop.EndShop;
import net.lal.backrooms.shop.EndShop.Shop;
import net.lal.backrooms.shop.EndShops;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** The End Is Near: how rare and how far apart, its ways in, every bit of the shop floor reachable (all four ways round), how long it takes to build, /backrooms go, and pictures from the author's five angles. */
public class TheEndClientTest implements FabricClientGameTest {
    static final int T = BackroomsGenerator.TILE;

    static void quiet() {
        BackroomsGenerator.legacyPlanner = false;
        BackroomsGenerator.v2Only = false;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        Level0Basement.never = true;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        quiet();
        rarity();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"time set 6000", "difficulty peaceful", "gamemode creative @p", "effect give @p resistance 99999 4 true"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            List<String> bad = new ArrayList<>();
            // 1. all four ways round
            EndShop.force = true;
            java.util.Set<Direction> ways = java.util.EnumSet.noneOf(Direction.class);
            long shopTime = 0, plainTime = 0;
            for (int i = 0; i < 80 && ways.size() < 4; i++) {
                int tx = 40 + 3 * i;
                Shop s = server.computeOnServer(q -> EndShop.of(q.overworld().getSeed(), tx, 40));
                if (s == null || !ways.add(s.look())) continue;
                BlockPos gen = new BlockPos(tx * T + 100, 1, 40 * T + 100);
                tp(ctx, server, gen.getX(), 60, gen.getZ(), 0, 0);
                long t0 = System.nanoTime();
                Layout L = server.computeOnServer(q -> BackroomsGenerator.generate(q.overworld(), gen, RandomSource.create(5), false));
                shopTime += System.nanoTime() - t0;
                check(L != null && L.shop != null, "section " + tx + " was built without its shop");
                String say = server.computeOnServer(q -> reach(q.overworld(), L.shop, L.origin.getY()));
                System.out.println("[end] looking " + s.look() + ": " + say);
                if (!say.startsWith("ok")) bad.add(s.look() + ": " + say);
                EndShop.force = false;
                BlockPos other = new BlockPos((tx + 1) * T + 100, 1, 43 * T + 100);
                t0 = System.nanoTime();
                server.computeOnServer(q -> BackroomsGenerator.generate(q.overworld(), other, RandomSource.create(5), false) != null);
                plainTime += System.nanoTime() - t0;
                EndShop.force = true;
            }
            // about one stockroom in ten has the real way out
            int[] out = server.computeOnServer(q -> { int n = 0, of = 0, f = -1; for (int i = 0; i < 3000; i++) { Shop s = EndShop.of(q.overworld().getSeed(), 2000 + i, 60); if (s == null) continue; of++; if (s.exit()) { n++; if (f < 0) f = 2000 + i; } } return new int[]{n, of, f}; });
            System.out.println("[end] " + out[0] + " of " + out[1] + " stockrooms have the way out");
            check(out[0] > out[1] * .07 && out[0] < out[1] * .13, "not one in ten: " + out[0] + " of " + out[1]);
            BlockPos far = new BlockPos(out[2] * T + 100, 1, 60 * T + 100);
            boolean doorThere = server.computeOnServer(q -> {
                Layout L = BackroomsGenerator.generate(q.overworld(), far, RandomSource.create(5), false);
                for (int dy = 1; dy <= 3; dy++) for (int u = 38; u < 46; u++) for (int v = EndShop.D - 4; v < EndShop.D; v++)
                    if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(q.overworld().getBlockState(L.shop.at(L.origin.getY(), u, dy, v)).getBlock()).getPath().contains("exit")) return true;
                return false;
            });
            if (!doorThere) bad.add("the way out isn't in the stockroom that should have it");
            EndShop.force = false;
            System.out.printf(Locale.ROOT, "[end] build: a shop section %.0f ms, another section %.0f ms%n", shopTime / 1e6 / ways.size(), plainTime / 1e6 / ways.size());
            if (shopTime > plainTime * 1.5) bad.add("slower to build than other sections");
            // 2. go
            server.runCommand("execute as @p at @p run backrooms go level0");
            ctx.waitTicks(200);
            long t0 = System.currentTimeMillis();
            server.runCommand("execute as @p at @p run backrooms go level0 the_end_is_near");
            boolean there = false;
            for (int i = 0; i < 300 && !there; i++) {
                ctx.waitTicks(20);
                there = server.computeOnServer(q -> { var p = q.getPlayerList().getPlayers().get(0); return p.level().dimension() == BackroomsDims.LEVEL0 && EndShops.inside((ServerLevel) p.level(), p.blockPosition()) != null; });
            }
            String where = server.computeOnServer(q -> { var p = q.getPlayerList().getPlayers().get(0); return p.level().dimension() + " " + p.blockPosition().toShortString(); });
            System.out.println("[end] go: " + there + " after " + (System.currentTimeMillis() - t0) / 1000 + " s, at " + where);
            check(there, "/backrooms go level0 the_end_is_near didn't get there: " + where);
            Object[] at = server.computeOnServer(q -> { var p = q.getPlayerList().getPlayers().get(0); var r = EndShops.inside((ServerLevel) p.level(), p.blockPosition()); return new Object[]{r.shop((ServerLevel) p.level()), r.y0()}; });
            pictures(ctx, sp, server, (Shop) at[0], (int) at[1]);
            check(bad.isEmpty(), String.join("; ", bad));
            System.out.println("[end] ok");
        } finally {
            EndShop.force = false;
        }
    }

    private static void rarity() {
        int n = EndShop.square(), side = 60, count = 0;
        double near = 1e9;
        int[][] at = new int[side * side][];
        for (int i = 0; i < side; i++) for (int j = 0; j < side; j++) if ((at[i * side + j] = EndShop.section(1234567, i - 30, j - 30)) != null) {
            count++;
            check(EndShop.of(1234567, at[i * side + j][0], at[i * side + j][1]) != null, "a picked section says it has no shop");
        }
        for (int i = 0; i < side; i++) for (int j = 0; j < side; j++) for (int a = 0; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (a == 0 && b <= 0 || i + a >= side || j + b < 0 || j + b >= side) continue;
            Shop p = EndShop.of(1234567, at[i * side + j][0], at[i * side + j][1]), q = EndShop.of(1234567, at[(i + a) * side + j + b][0], at[(i + a) * side + j + b][1]);
            double dx = Math.max(0, Math.abs((p.tx() - q.tx()) * T + p.x0() - q.x0()) - 84), dz = Math.max(0, Math.abs((p.tz() - q.tz()) * T + p.z0() - q.z0()) - 84);
            near = Math.min(near, Math.hypot(dx, dz));
        }
        double one = (double) n * n * side * side / count;
        System.out.printf(Locale.ROOT, "[end] 1 section in %.0f has one (setting %d); the two closest of %d are %.0f blocks apart%n", one, L0Config.get().theEndIsNear, count, near);
        check(one > L0Config.get().theEndIsNear * .8 && one < L0Config.get().theEndIsNear * 1.25, "the wrong rarity");
        check(near >= L0Config.get().endSpacing, "two shops only " + (int) near + " blocks apart");
    }

    static boolean stand(ServerLevel l, BlockPos p) {
        return l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getBlockState(p.above()).getCollisionShape(l, p.above()).isEmpty() && !l.getBlockState(p.below()).getCollisionShape(l, p.below()).isEmpty();
    }

    /** On foot from where go puts you: all of the shop floor, out by every way in, and not into the stockroom while it's shut. */
    static String reach(ServerLevel l, Shop s, int y0) {
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        BlockPos from = EndShop.arrive(s, y0);
        if (!stand(l, from)) return "can't stand where go puts you: " + l.getBlockState(from) + " over " + l.getBlockState(from.below());
        seen.add(from);
        q.add(from);
        while (!q.isEmpty()) {
            BlockPos a = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos b = a.relative(d);
                int[] c = s.uv(b.getX(), b.getZ());
                if (c[0] < -6 || c[1] < -6 || c[0] > EndShop.W + 5 || c[1] > EndShop.D + 5) continue;
                if (doorway(l, b) || stand(l, b)) { if (seen.add(b)) q.add(b); }
            }
        }
        int lost = 0, all = 0;
        BlockPos eg = null;
        for (int u = 1; u < EndShop.W - 1; u++) for (int v = 1; v < EndShop.BACK; v++) {
            BlockPos b = s.at(y0, u, 1, v);
            if (stand(l, b)) { all++; if (!seen.contains(b)) { lost++; eg = b; } }
        }
        int out = 0;
        List<int[]> w = s.ways();
        for (int[] k : w) {
            boolean got = false;
            for (int t = 0; t < 6; t++) {
                int u = k[2] == 0 ? k[0] + t - 2 : k[2] == 1 ? EndShop.W + 2 : -3, v = k[2] == 0 ? -3 : k[1] + t - 2;
                if (seen.contains(s.at(y0, u, 1, v))) got = true;
            }
            if (got) out++;
        }
        for (int u = 1; u < EndShop.W - 1; u++) for (int v = EndShop.BACK + 1; v < EndShop.D - 1; v++) if (seen.contains(s.at(y0, u, 1, v))) return "the stockroom can be walked into while the shop's open";
        int rows = EndShop.rows(l, s, y0).size(), lamps = EndShop.rows(l, s, y0).stream().mapToInt(List::size).sum();
        String say = all + " spots, " + lost + " cut off" + (eg == null ? "" : " (as at " + java.util.Arrays.toString(s.uv(eg.getX(), eg.getZ())) + ")") + "; " + out + " of " + w.size() + " ways in; " + rows + " rows of lights, " + lamps + " panels; glass " + s.glass() + ", exit " + s.exit();
        return (lost <= 6 && out == w.size() && w.size() >= 2 && all > 1500 && rows > 8 ? "ok " : "WRONG ") + say;
    }

    private static boolean doorway(ServerLevel l, BlockPos b) { return l.getBlockState(b).getBlock() instanceof net.minecraft.world.level.block.DoorBlock; }

    private void pictures(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Shop s, int y0) {
        // u, v, degrees to the right of straight in, down, lens; as the author's 01 to 05, and round the rest
        double[][] at = {{20, 6, -4, 2, 62}, {52, 6, 24, -4, 70}, {46, 9, 40, -6, 70}, {46, 18, 62, -8, 65}, {19, 10, 0, -4, 70}, {25, 2, 0, 0, 75}, {20, 30, 0, -10, 65}, {58, 14, 10, -10, 45}, {80, 44, -110, 0, 75}, {60, 36, 20, 5, 75}, {19, 18, -30, 25, 55}, {40, 58, -90, 5, 75}, {15, 59, 95, 5, 75}, {9, 59, -100, 15, 70}, {25, -6, 0, 0, 70}};
        for (int k = 0; k < at.length; k++) {
            double[] a = at[k];
            int fov = (int) a[4];
            ctx.runOnClient(mc -> mc.options.fov().set(fov));
            view(ctx, sp, server, s, y0, a[0], a[1], (float) a[2], (float) a[3], String.format("end_%02d", k + 1));
        }
        ctx.runOnClient(mc -> mc.options.fov().set(70));
    }

    static void view(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Shop s, int y0, double u, double v, float right, float down, String name) {
        BlockPos b = s.at(y0, (int) Math.floor(u), 1, (int) Math.floor(v));
        tp(ctx, server, b.getX() + .5, b.getY(), b.getZ() + .5, s.look().toYRot() + right, down);
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 800).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "execute as @p at @p run tp @s %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
