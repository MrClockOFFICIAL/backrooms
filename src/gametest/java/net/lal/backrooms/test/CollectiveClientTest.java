package net.lal.backrooms.test;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.plan.Gen;
import net.lal.backrooms.collective.plan.Vox;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The Collective: every kind of area, never two alike side by side; what the game holds is what was worked out; and a picture of each. */
public class CollectiveClientTest implements FabricClientGameTest {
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
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode spectator @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.renderDistance().set(12); });
            Gen g = server.computeOnServer(s -> Collective.gen(Collective.level(s)));

            // ---- 1. the kinds, and the rule about neighbours
            Map<Gen.Area, Integer> count = new EnumMap<>(Gen.Area.class);
            Map<Gen.Area, int[]> where = new EnumMap<>(Gen.Area.class);
            for (int d = 0; d <= 30; d++) for (int sx = -d; sx <= d; sx++) for (int sz = -d; sz <= d; sz++) {
                if (Math.max(Math.abs(sx), Math.abs(sz)) != d) continue;
                Gen.Area a = g.area(sx, sz);
                count.merge(a, 1, Integer::sum);
                where.putIfAbsent(a, new int[]{sx, sz});
                check((a != g.area(sx + 1, sz) || a == Gen.Area.HALL && g.endless(sx, sz) && g.endless(sx + 1, sz)) && (a != g.area(sx, sz + 1) || a == Gen.Area.HALL && g.endless(sx, sz) && g.endless(sx, sz + 1)), "two alike side by side at " + sx + " " + sz);
            }
            System.out.println("[collective] kinds " + count);

            // ---- everything /backrooms locate offers in here can be found, and is what it says
            String lost = server.computeOnServer(x -> {
                StringBuilder b = new StringBuilder();
                var L = Collective.level(x);
                for (String t : Collective.things()) {
                    var q = Collective.nearest(L, t, new net.minecraft.core.BlockPos(700, 61, -900));
                    if (q == null) { b.append(t).append(" nowhere; "); continue; }
                    int sx = Math.floorDiv(q.getX(), Gen.SECTOR), sz = Math.floorDiv(q.getZ(), Gen.SECTOR);
                    boolean kind = java.util.Arrays.stream(Gen.Area.values()).anyMatch(k -> k.name().equalsIgnoreCase(t));
                    if (kind && !g.area(sx, sz).name().equalsIgnoreCase(t)) b.append(t).append(" is ").append(g.area(sx, sz)).append("; ");
                }
                return b.toString();
            });
            check(lost.isEmpty(), "locate: " + lost);

            // ---- 2. a picture of each
            for (Map.Entry<Gen.Area, int[]> e : where.entrySet()) {
                int ox = e.getValue()[0] * Gen.SECTOR, oz = e.getValue()[1] * Gen.SECTOR;
                String n = e.getKey().name().toLowerCase(Locale.ROOT);
                switch (e.getKey()) {
                    case HALL -> { look(ctx, server, ox + 30, 64, oz + 24, ox + 200, 74, oz + 160); snap(ctx, sp, n + "_1"); look(ctx, server, ox + 6, 84, oz + 120, ox + 120, 70, oz + 200); snap(ctx, sp, n + "_2"); }
                    case VOID -> { int gx = g.gate(e.getValue()[0], e.getValue()[1], 0) * 16 + 8; look(ctx, server, ox + gx, 62.7, oz + 20, ox + 120, 66, oz + 120); snap(ctx, sp, n + "_1"); look(ctx, server, ox + 40, 96, oz + 30, ox + 128, 50, oz + 128); snap(ctx, sp, n + "_2"); }
                    case PLAZA -> { look(ctx, server, ox + 20, 114.7, oz + 20, ox + 200, 130, oz + 170); snap(ctx, sp, n + "_1"); look(ctx, server, ox + 30, 150, oz + 30, ox + 128, 112, oz + 128); snap(ctx, sp, n + "_2"); }
                    case CISTERN -> { look(ctx, server, ox + 40, 20.7, oz + 24, ox + 90, 28, oz + 120); snap(ctx, sp, n + "_1"); street(ctx, sp, server, g, e.getValue(), n + "_2"); }
                    case COPIES, HOUSING, MACHINES, ARCHIVE -> {
                        int[] q = null;
                        for (int d = 0; d <= 20 && q == null; d++) for (int sx = -d; sx <= d && q == null; sx++) for (int sz = -d; sz <= d && q == null; sz++) if (g.area(sx, sz) == e.getKey()) q = g.great(sx, sz);
                        check(q != null, "nothing great in any " + n);
                        boolean flats = e.getKey() == Gen.Area.HOUSING;                               // (a court: from inside it, not from the way in)
                        look(ctx, server, flats ? q[4] + (q[0] - q[4]) * .45 : q[4], 63.5, flats ? q[5] + (q[1] - q[5]) * .45 : q[5], q[0], e.getKey() == Gen.Area.HOUSING ? 74 : e.getKey() == Gen.Area.ARCHIVE ? 57 : 66, q[1]); snap(ctx, sp, n + "_great");
                        if (e.getKey() == Gen.Area.HOUSING) { look(ctx, server, q[0], 80, q[1], q[0] + 20, 76, q[1] + 26); snap(ctx, sp, n + "_great2"); }
                        inside(ctx, sp, server, g, ox, oz, n + "_1"); inside(ctx, sp, server, g, ox + 90, oz + 60, n + "_2");
                        room(ctx, sp, server, g, ox, oz, n + "_room");
                    }
                    default -> { street(ctx, sp, server, g, e.getValue(), n + "_street"); inside(ctx, sp, server, g, ox, oz, n + "_1"); inside(ctx, sp, server, g, ox + 90, oz + 60, n + "_2"); }
                }
            }
            // a well, from three heights
            int[] w = null;
            for (int d = 0; d <= 12 && w == null; d++) for (int sx = -d; sx <= d && w == null; sx++) for (int sz = -d; sz <= d && w == null; sz++) if (g.well(sx, sz) != null) w = g.well(sx, sz);
            check(w != null, "no well anywhere near");
            look(ctx, server, w[0] + 4, 126, w[1] + 4, w[0] + 24, 60, w[1] + 26); snap(ctx, sp, "well_1");
            look(ctx, server, w[0] + 2, 62.7, w[1] + 20, w[0] + 36, 70, w[1] + 26); snap(ctx, sp, "well_2");
            look(ctx, server, w[0] + 8, 20.7, w[1] + 30, w[0] + 30, 60, w[1] + 8); snap(ctx, sp, "well_3");
            inside(ctx, sp, server, g, Math.floorDiv(w[0], Gen.SECTOR) * Gen.SECTOR, Math.floorDiv(w[1], Gen.SECTOR) * Gen.SECTOR, Gen.UNDER, "tunnel");

            // the things to talk about
            int[][] at = new int[6][];
            for (int d = 0; d <= 40; d++) for (int sx = -d; sx <= d; sx++) for (int sz = -d; sz <= d; sz++) {
                if (Math.max(Math.abs(sx), Math.abs(sz)) != d) continue;
                if (at[0] == null) at[0] = g.exit(sx, sz);
                if (at[1] == null) at[1] = g.loop(sx, sz);
                if (at[2] == null) at[2] = g.camp(sx, sz);
                if (at[3] == null) at[3] = g.cylinders(sx, sz);
                if (at[4] == null) at[4] = g.doors(sx, sz);
                if (at[5] == null && g.endless(sx, sz)) at[5] = new int[]{sx * Gen.SECTOR + 20, sz * Gen.SECTOR + 40};
            }
            for (int k = 0; k < 6; k++) check(at[k] != null, "no landmark of kind " + k + " within forty areas");
            look(ctx, server, at[3][0] - 80, 124, at[3][1] - 78, at[3][0], 122, at[3][1]); snap(ctx, sp, "round_1");
            look(ctx, server, at[3][0] - 14, 114.7, at[3][1] - 3, at[3][0], 104, at[3][1]); snap(ctx, sp, "round_2");
            look(ctx, server, at[3][0] + 1, 107, at[3][1], at[3][0], 5, at[3][1]); snap(ctx, sp, "grate");
            look(ctx, server, at[3][0] - 16, 7, at[3][1] - 6, at[3][0], 7, at[3][1] + 2); snap(ctx, sp, "under_1");
            look(ctx, server, at[3][0] - 3, 6.7, at[3][1] + 12, at[3][0], 8, at[3][1] + 20); snap(ctx, sp, "under_2");
            look(ctx, server, at[4][0] + 1, 62.7, at[4][1], at[4][0] + 60, 62.4, at[4][1]); snap(ctx, sp, "doors");
            look(ctx, server, at[5][0], 62.7, at[5][1], at[5][0] + 200, 74, at[5][1] + 260); snap(ctx, sp, "endless");
            look(ctx, server, at[2][0] - 7, 62.9, at[2][1] - 6, at[2][0] - 2, 61.6, at[2][1]); snap(ctx, sp, "camp");
            check(server.computeOnServer(s -> Collective.level(s).getBlockEntity(new BlockPos(at[2][0], 61, at[2][1])) instanceof net.minecraft.world.Container c && !c.isEmpty()), "the camp's chest is empty");
            // the way out
            look(ctx, server, at[0][0], 82.7, at[0][1] + 5, at[0][0], 82.3, at[0][1] + 3); snap(ctx, sp, "exit");
            pit(ctx, sp, server, g);
            // the stair with no top: from the third landing you're on the second
            server.runCommand("gamemode creative @p");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.1f 77 %.1f 0 0", at[1][0] + .5, at[1][1] - 2 + .5));
            ctx.waitTicks(20); snap(ctx, sp, "loop");
            double y0 = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getY());
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.1f 77 %.1f 0 0", at[1][0] + .5, at[1][1] + .5));
            ctx.waitTicks(10);
            double y1 = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getY());
            check(Math.abs(y0 - y1 - 8) < .1, "the stair let go of you: " + y0 + " then " + y1);
            // the long ladder comes out beside a pool
            boolean up = server.computeOnServer(s -> net.lal.backrooms.pools.Poolrooms.enterFromBelow(s.getPlayerList().getPlayers().get(0)));
            ctx.waitTicks(60);
            check(up && server.computeOnServer(s -> { var q = s.getPlayerList().getPlayers().get(0); return q.level().dimension() == net.lal.backrooms.pools.Poolrooms.KEY && q.level().getBlockState(q.blockPosition().below()).is(net.lal.backrooms.pools.PoolBlocks.DRAIN); }), "the ladder doesn't come out of a drain in the poolrooms");
            snap(ctx, sp, "ladder_top");
            server.runCommand("gamemode spectator @p");

            // ---- 3. what's there is what was worked out
            int[] sec = where.get(Gen.Area.CORRIDORS);
            int bad = server.computeOnServer(s -> {
                var L = Collective.level(s);
                int x0 = sec[0] * Gen.SECTOR + 96, z0 = sec[1] * Gen.SECTOR + 96, n = 0;
                Vox v = g.vox(x0, z0, x0 + 47, z0 + 47);
                for (int x = x0; x < x0 + 48; x++) for (int z = z0; z < z0 + 48; z++) for (int y = 1; y < Vox.HIGH; y++) {
                    int r = v.result(x, y, z);
                    if (r > 0 && net.lal.backrooms.collective.plan.Mat.of(r).solid && !L.getBlockState(new BlockPos(x, y, z)).is(net.lal.backrooms.collective.CollectiveGen.state(r).getBlock())) n++;
                    if (r == 0 && !L.getBlockState(new BlockPos(x, y, z)).isAir()) n++;
                }
                return n;
            });
            check(bad == 0, bad + " blocks aren't as they were worked out");
            // ---- 4. it builds while nobody's looking
            look(ctx, server, sec[0] * Gen.SECTOR + g.gate(sec[0], sec[1], 0) * 16 + 8, 62.7, sec[1] * Gen.SECTOR + 40, sec[0] * Gen.SECTOR + g.gate(sec[0], sec[1], 0) * 16 + 8, 62.7, sec[1] * Gen.SECTOR + 90);
            boolean[] kinds = new boolean[3];
            for (int n = 0; n < 14; n++) {
                int had = net.lal.backrooms.collective.Growing.built;
                net.lal.backrooms.collective.Growing.now = true;
                ctx.waitFor(mc -> net.lal.backrooms.collective.Growing.built > had, 2400);
                kinds[net.lal.backrooms.collective.Growing.lastKind] = true;
                System.out.println("[collective] built " + net.lal.backrooms.collective.Growing.lastKind + " at " + net.lal.backrooms.collective.Growing.last.toShortString());
            }
            check(kinds[Gen.OPEN] || kinds[Gen.ROOM], "it never opened anything");
            BlockPos lately = net.lal.backrooms.collective.Growing.last;
            int off = server.computeOnServer(s -> {                                            // and still knows what it built when it's asked afresh
                var L = Collective.level(s);
                Collective.clear();
                Gen again = Collective.gen(L);
                Vox v = again.vox(lately.getX() - 12, lately.getZ() - 12, lately.getX() + 12, lately.getZ() + 12);
                int n = 0;
                for (int x = lately.getX() - 11; x < lately.getX() + 11; x++) for (int z = lately.getZ() - 11; z < lately.getZ() + 11; z++) for (int y = 58; y < 70; y++) if (v.result(x, y, z) == 0 != L.getBlockState(new BlockPos(x, y, z)).isAir()) n++;
                return n;
            });
            check(off == 0, off + " blocks of what it built aren't what it remembers building");
            System.out.println("[collective] done");
        } finally {
            net.lal.backrooms.Level0Dimension.paused = false;
        }
    }

    /** Along the wide street, from its gate. */
    private void street(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Gen g, int[] s, String name) {
        int x = s[0] * Gen.SECTOR + g.gate(s[0], s[1], 0) * 16 + 8, z = s[1] * Gen.SECTOR;
        look(ctx, server, x + 1.5, 62.7, z + 14, x, 64.5, z + 70);
        snap(ctx, sp, name);
    }

    /** From somewhere on the main level there, down the longest view. */
    private void inside(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Gen g, int ox, int oz, String name) { inside(ctx, sp, server, g, ox, oz, Gen.MAIN, name); }

    private void inside(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Gen g, int ox, int oz, int floor, String name) {
        int[] best = server.computeOnServer(s -> {
            Vox v = g.vox(ox + 24, oz + 24, ox + 130, oz + 130);
            int[] b = null;
            int bd = 0;
            for (int x = ox + 26; x < ox + 128; x += 3) for (int z = oz + 26; z < oz + 128; z += 3) {
                if (!v.stand(x, floor + 1, z) || v.stand(x + 4, floor + 1, z + 4) && v.stand(x - 4, floor + 1, z - 4)) continue;
                for (int d = 0; d < 4; d++) {
                    int dx = d == 0 ? 1 : d == 1 ? -1 : 0, dz = d == 2 ? 1 : d == 3 ? -1 : 0, q = 0;
                    while (q < 48 && v.stand(x + dx * (q + 1), floor + 1, z + dz * (q + 1))) q++;
                    if (q > bd) { bd = q; b = new int[]{x, z, dx, dz}; }
                }
            }
            return b;
        });
        look(ctx, server, best[0], floor + 2.7, best[1], best[0] + best[2] * 20, floor + 2.3, best[1] + best[3] * 20);
        snap(ctx, sp, name);
    }

    /** Where a street's floor has gone. */
    private void pit(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Gen g) {
        int[] at = server.computeOnServer(s -> {
            for (int sx = 0; sx < 12; sx++) {
                Vox v = g.vox(sx * Gen.SECTOR, 0, sx * Gen.SECTOR + 255, 255);
                for (int x = sx * Gen.SECTOR; x < sx * Gen.SECTOR + 256; x++) for (int z = 0; z < 256; z++) {
                    int c = v.result(x, Gen.MAIN, z);
                    if (c > 0 && net.lal.backrooms.collective.plan.Mat.of(c) == net.lal.backrooms.collective.plan.Mat.LADDER) return new int[]{x, z, c & 3};
                }
            }
            return null;
        });
        check(at != null, "no street with its floor gone in twelve areas");
        int ex = at[2] == 3 ? 1 : 0, ez = 1 - ex;
        look(ctx, server, at[0] - ex * 5 + ez * 3, 63.2, at[1] - ez * 5 + ex * 3, at[0] + ex * 3, 58, at[1] + ez * 3);
        snap(ctx, sp, "pit");
    }

    /** Inside the first room with furniture in it. */
    private void room(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Gen g, int ox, int oz, String name) {
        int[] at = server.computeOnServer(s -> {
            Vox v = g.vox(ox, oz, ox + 220, oz + 130);
            for (int x = ox + 24; x < ox + 190; x += 16) for (int z = oz + 24; z < oz + 112; z += 16) {
                int n = 0, bx = 0, bz = 0;
                for (int a = x - 12; a <= x - 4; a++) for (int b = z - 12; b <= z - 4; b++) if (v.result(a, 61, b) >= net.lal.backrooms.collective.plan.Things.FIRST) { n++; bx += a; bz += b; }
                if (n < 5) continue;
                int[] best = null;
                double far = 0;
                for (int a = x - 12; a <= x - 4; a++) for (int b = z - 12; b <= z - 4; b++) if (v.stand(a, 61, b) && v.result(a, 61, b) == 0 && Math.hypot(a - bx / (double) n, b - bz / (double) n) > far) { far = Math.hypot(a - bx / (double) n, b - bz / (double) n); best = new int[]{a, b, bx / n, bz / n}; }
                if (best != null) return best;
            }
            return null;
        });
        if (at == null) return;
        look(ctx, server, at[0], 62.9, at[1], at[2], 61.8, at[3]);
        snap(ctx, sp, name);
    }

    private void look(ClientGameTestContext ctx, TestServerContext server, double x, double eye, double z, double tx, double ty, double tz) {
        double dx = tx - x, dz = tz - z, dy = ty - eye;
        int far = Math.clamp((int) (Math.hypot(dx, dz) / 16) + 3, 6, 12);                               // (no more of it than the picture needs: the rest is slow)
        ctx.runOnClient(mc -> mc.options.renderDistance().set(far));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f %.2f %.2f", x + .5, eye - 1.62, z + .5,
                Math.toDegrees(Math.atan2(-dx, dz)), -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))));
        ctx.waitTicks(20);
        for (int t = 0; t < 40 && !ctx.computeOnClient(mc -> { int cx = mc.player.chunkPosition().x(), cz = mc.player.chunkPosition().z(); for (int a = 1 - far; a < far; a++) for (int b = 1 - far; b < far; b++) if (!mc.level.getChunkSource().hasChunk(cx + a, cz + b)) return false; return true; }); t++) ctx.waitTicks(10);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        sp.getConnection().waitForChunksRender(false, 2400);
        ctx.waitTicks(10);
        ctx.takeScreenshot(TestScreenshotOptions.of("col_" + name).withSize(1280, 720));
    }

    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
}
