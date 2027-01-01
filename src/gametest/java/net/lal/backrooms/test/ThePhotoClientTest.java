package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.level0.L0Blocks;
import net.lal.backrooms.level0.L0Config;
import net.lal.backrooms.level0.L0Planner;
import net.lal.backrooms.level0.ThePhoto;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** The Photo: how rare, every block of the photograph's room, all of it reachable, /backrooms go, and pictures from where the photograph was taken. */
public class ThePhotoClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        BackroomsGenerator.legacyPlanner = false;
        BackroomsGenerator.v2Only = false;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        Level0Basement.never = true;
        rarity();
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"time set 6000", "difficulty peaceful", "gamemode creative @p", "effect give @p resistance 99999 4 true"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            // 1. all four ways round, each block by block
            ThePhoto.force = true;
            java.util.Set<Direction> ways = java.util.EnumSet.noneOf(Direction.class);
            Layout first = null;
            for (int i = 0; i < 60 && ways.size() < 4; i++) {
                int tx = 30 + 3 * i;
                boolean want = server.computeOnServer(s -> {
                    Layout p = plan(s.overworld().getSeed(), tx, 30);
                    return p.photo != null;                          // (which way it looks can come out differently when it's built: what else is in the section is dealt then)
                });
                if (!want) continue;
                BlockPos gen = new BlockPos(tx * BackroomsGenerator.TILE + 100, 1, 30 * BackroomsGenerator.TILE + 100);
                tp(ctx, server, gen.getX(), 40, gen.getZ(), 0, 0);
                Layout L = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(5), false));
                check(L != null && L.photo != null, "section " + tx + " was built without The Photo");
                ways.add(L.photo.look());
                String bad = server.computeOnServer(s -> compare(s.overworld(), L));
                System.out.println("[photo] section " + tx + ", looking " + L.photo.look() + ": " + (bad.isEmpty() ? "every block right" : bad));
                check(bad.isEmpty(), bad);
                String lost = server.computeOnServer(s -> reach(s.overworld(), L));
                System.out.println("[photo] " + lost);
                check(lost.startsWith("0 "), lost);
                if (first == null || L.photo.look() == Direction.NORTH) first = L;
                if (ways.size() == 1) pictures(ctx, sp, server, L);
            }
            ThePhoto.force = false;
            check(ways.size() == 4, "only built it looking " + ways);
            // 2. /backrooms go: builds the nearest one, and stands you where the photograph was taken from
            server.runCommand("execute as @p at @p run backrooms go level0");
            ctx.waitTicks(200);
            long t0 = System.currentTimeMillis();
            server.runCommand("execute as @p at @p run backrooms go level0 the_photo");
            boolean there = false;
            for (int i = 0; i < 300 && !there; i++) {
                ctx.waitTicks(20);
                there = server.computeOnServer(s -> {
                    var p = s.getPlayerList().getPlayers().get(0);
                    return p.level().dimension() == BackroomsDims.LEVEL0 && p.level().getBlockState(p.blockPosition().below()).is(BackroomsMod.LEVEL0_CARPET_TAN);
                });
            }
            String where = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                return p.level().dimension() + " " + p.blockPosition().toShortString() + ", written down: " + Landmarks.get(s).all("l0:the_photo").size();
            });
            System.out.println("[photo] go: " + there + " after " + (System.currentTimeMillis() - t0) / 1000 + " s, at " + where);
            check(there, "/backrooms go level0 the_photo didn't get there: " + where);
            System.out.println("[photo] ok");
        } finally {
            ThePhoto.force = false;
        }
    }

    private static Layout plan(long seed, int tx, int tz) {
        return L0PlanClientTest.make(seed, net.lal.backrooms.level0.L0Style.ROOMS, tx, tz, 0, new int[]{1, 1, 1, 1});
    }

    /** About one section in photoRarity, and nearly every one of those has a zone large enough. */
    private static void rarity() {
        int n = 0, side = 400, planned = 0, built = 0;
        for (int x = 0; x < side; x++) for (int z = 0; z < side; z++) if (ThePhoto.here(1234567, x - 200, z - 200)) {
            n++;
            if (planned < 60) {
                planned++;
                if (plan(1234567, x - 200, z - 200).photo != null) built++;
            }
        }
        double one = (double) side * side / n;
        System.out.printf(Locale.ROOT, "[photo] 1 section in %.0f is picked (setting %d); %d of %d of those had the room for it%n", one, L0Config.get().photoRarity, built, planned);
        check(one > L0Config.get().photoRarity * 0.8 && one < L0Config.get().photoRarity * 1.25, "the wrong rarity");
        check(built >= planned * 0.9, "too many sections have no zone large enough");
    }

    private static String compare(ServerLevel lv, Layout L) {
        ThePhoto.Frame f = L.photo;
        int lights = 0;
        for (int u = ThePhoto.U0; u <= ThePhoto.U1; u++) for (int v = ThePhoto.V0; v <= ThePhoto.V1; v++) {
            int[] p = f.at(u, v);
            BlockPos at = L.origin.offset(p[0], 0, p[1]);
            for (int y = 1; y <= 3; y++) {
                var s = lv.getBlockState(at.above(y));
                if (ThePhoto.wall(u, v)) {
                    if (u == -7 && v == 14 ? !s.is(L0Blocks.WALL_OLIVE) : !s.is(L0Blocks.THIN_WALL)) return "at " + u + "," + v + "," + y + " a wall is missing: " + s;
                } else if (!s.isAir() && !(y == 1 && (s.is(L0Blocks.WALL_RAIL) || s.is(L0Blocks.WALL_RAIL_CORNER) || s.is(L0Blocks.SMALL_OUTLET))))
                    return "at " + u + "," + v + "," + y + " there is " + s;
            }
            if (ThePhoto.wall(u, v)) continue;
            if (!lv.getBlockState(at).is(BackroomsMod.LEVEL0_CARPET_TAN)) return "at " + u + "," + v + " the floor is " + lv.getBlockState(at);
            var c = lv.getBlockState(at.above(4));
            if (c.getBlock() instanceof LightPanelBlock) lights++;
            else if (!c.is(BackroomsMod.LEVEL0_CEILING_PLAIN)) return "at " + u + "," + v + " the ceiling is " + c;
        }
        for (int v = 6; v <= 15; v += 3) {
            int[] p = f.at(-2, v);
            if (!(lv.getBlockState(L.origin.offset(p[0], 4, p[1])).getBlock() instanceof LightPanelBlock)) return "one of the row of four lights is missing, at " + v;
        }
        int[] o = f.at(0, 3);
        if (!lv.getBlockState(L.origin.offset(o[0], 1, o[1])).is(L0Blocks.SMALL_OUTLET)) return "the outlet is missing";
        return lights == 11 ? "" : lights + " lights, not 11";
    }

    /** From the camera, on foot: every spot of the cream rooms, and a good part of the section round them. */
    private static String reach(ServerLevel lv, Layout L) {
        int n = BackroomsGenerator.SIZE, zi = L.zoneVariants.indexOf(ThePhoto.NAME);
        int[] z = L.zones.get(zi);
        boolean[][] seen = new boolean[n][n];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int[] s = L.photo.at(0, 0);
        q.add(s);
        seen[s[0]][s[1]] = true;
        int out = 0, lost = 0, all = 0;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            if (p[0] < z[0] || p[0] > z[2] || p[1] < z[1] || p[1] > z[3]) out++;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p[0] + d[0], w = p[1] + d[1];
                if (x < 1 || w < 1 || x >= n - 1 || w >= n - 1 || seen[x][w] || !standable(lv, L.origin.offset(x, 1, w))) continue;
                seen[x][w] = true;
                q.add(new int[]{x, w});
            }
        }
        for (int x = Math.max(1, z[0]); x <= Math.min(n - 2, z[2]); x++) for (int w = Math.max(1, z[1]); w <= Math.min(n - 2, z[3]); w++)
            if (standable(lv, L.origin.offset(x, 1, w))) { all++; if (!seen[x][w]) lost++; }
        return (out < 300 ? lost + 100000 : lost) + " of " + all + " spots cut off in its zone (" + (z[2] - z[0] + 1) + " by " + (z[3] - z[1] + 1) + "); " + out + " more reached outside it";
    }

    private static boolean standable(ServerLevel lv, BlockPos p) {
        return lv.getBlockState(p).getCollisionShape(lv, p).isEmpty() && lv.getBlockState(p.above()).getCollisionShape(lv, p.above()).isEmpty()
                && lv.getBlockState(p.below()).isFaceSturdy(lv, p.below(), Direction.UP);
    }

    private void pictures(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Layout L) {
        float yaw = L.photo.look().toYRot();
        // as the photograph: a little to the left, a little down, through its lens
        ctx.runOnClient(mc -> mc.options.fov().set(47));
        view(ctx, sp, server, L, -0.75, 0.35, yaw - 4, 12, "photo_0", 1032, 774);
        ctx.runOnClient(mc -> mc.options.fov().set(70));
        view(ctx, sp, server, L, -1, 5, yaw + 15, 5, "photo_1", 1280, 720);
        view(ctx, sp, server, L, 1, 19, yaw + 165, 5, "photo_2", 1280, 720);
        view(ctx, sp, server, L, 0, 1, yaw + 150, 5, "photo_3", 1280, 720);
        view(ctx, sp, server, L, -4, 9, yaw - 80, 5, "photo_4", 1280, 720);
        view(ctx, sp, server, L, 8, 9, yaw + 90, 5, "photo_5", 1280, 720);
    }

    private void view(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Layout L, double u, double v, float yaw, float pitch, String name, int w, int h) {
        Direction ahead = L.photo.look(), right = ahead.getClockWise();
        tp(ctx, server, L.origin.getX() + L.photo.x() + 0.5 + u * right.getStepX() + v * ahead.getStepX(), L.origin.getY() + 1,
                L.origin.getZ() + L.photo.z() + 0.5 + u * right.getStepZ() + v * ahead.getStepZ(), yaw, pitch);
        ctx.waitTicks(20);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(w, h).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
