package net.lal.backrooms.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.UpperFloors;
import net.lal.backrooms.level0.L0Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The floors over Level 0's main one go on past the section you climbed up in, and have staircases down of their own. */
public class Level0UpperClientTest implements FabricClientGameTest {
    /** How high over the main floor the crawlspace runs: under the floor above it, in the new generator. */
    static final int C = BackroomsGenerator.CRAWL_UNDER;

    static final int T = BackroomsGenerator.TILE, G = BackroomsGenerator.FLOOR_GAP, F = 64;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        net.lal.backrooms.stilllife.StillLifeConfig.get().enabled = false;
        net.lal.backrooms.studio.Studio.paused = true;
        Level0Basement.never = true;
        Level0Dimension.paused = true;
        L0Config cfg = L0Config.get();
        double crawl = cfg.crawl, upChance = cfg.upperStairsUp;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode creative @p");
            BackroomsGenerator.recordFloors = true;
            cfg.crawl = 0;
            cfg.upperStairsUp = 0;

            // 1. a section with stairs up, then the floor upstairs going on over the four round it and one further out
            BackroomsGenerator.forceStairs = true;
            Layout home = null;
            int hx = 0;
            for (int t = 0; t < 10 && home == null; t++) {
                final int tx = 400 + 4 * t;
                Layout L = server.computeOnServer(s -> BackroomsGenerator.generateFloor(L0(s), tx, 20, 0, F, null, RandomSource.create(900 + tx)));
                if (L != null && L.staircase != null) { home = L; hx = tx; }
            }
            BackroomsGenerator.forceStairs = false;
            check(home != null, "no upper floor in ten forced sections");
            BackroomsGenerator.noStairs = true;
            UpperFloors.forceDown = true;
            final int X = hx;
            final int[] first = home.staircase;
            int[][] round = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}};
            long worst = 0;
            for (int[] d : round) {
                int steps = 0;
                while (server.computeOnServer(s -> UpperFloors.step(L0(s), X + d[0], 20 + d[1], F, 1, RandomSource.create(31 * d[0] + d[1] + 7)))) check(++steps < 5, "it never finishes building");
                worst = Math.max(worst, UpperFloors.lastMs);
                check(steps == 2, "the main floor, then the one over it: that's two steps, not " + steps);
                Layout O = floor(X + d[0], 20 + d[1], 1);
                System.out.println("[upper] next door " + d[0] + "," + d[1] + ": " + O.boundaryOpenings + " doorways, " + O.stairs.size() + " staircases, " + O.atria.size() + " atria");
                check(O.boundaryOpenings >= 3, "only " + O.boundaryOpenings + " doorways to the floor next door");
                check(O.stairs.size() == 1, "no staircase down");
            }
            System.out.println("[upper] a stretch of upper floor took at most " + worst + " ms");

            // on foot, never leaving that floor: from the head of the first stairs to all of it, everywhere; and down the new stairs to the main floor
            server.runOnServer(s -> {
                ServerLevel L = L0(s);
                BlockPos head = head(home0(X), first);
                Set<Long> got = walk(L, head, (X - 1) * T, 19 * T, (X + 3) * T, 22 * T, F + G - 2, F + G + 4);
                int all = 0, reached = 0;
                for (int[] d : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}}) {
                    Layout O = floor(X + d[0], 20 + d[1], 1);
                    int a = 0, r = 0;
                    for (int x = 2; x < T - 1; x++)
                        for (int z = 2; z < T - 1; z++) {
                            if (O.airTop[x][z] < 2 || O.rise[x][z] != 0) continue;
                            int wx = O.origin.getX() + x, wz = O.origin.getZ() + z;
                            if (!StrataWalk.stand(L, wx, F + G + 1, wz)) continue;
                            a++;
                            if (got.contains(key(wx, F + G + 1, wz))) r++;
                        }
                    System.out.printf("[upper] section %d,%d: %d of %d places upstairs can be walked to%n", d[0], d[1], r, a);
                    check(r > a * 0.97, "part of the floor upstairs is shut off: " + r + " of " + a);
                    all += a; reached += r;
                }
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}}) {
                    Layout O = floor(X + d[0], 20 + d[1], 1);
                    int[] st = O.stairs.get(0);
                    BlockPos h = head(O, st), foot = foot(O, st);
                    check(got.contains(key(h.getX(), h.getY(), h.getZ())), "the head of the new stairs can't be walked to");
                    int n = StrataWalk.walk(L, h, foot, foot.getX() - 40, foot.getZ() - 40, foot.getX() + 40, foot.getZ() + 40, F + 1, F + G + 1);
                    int m = StrataWalk.walk(L, foot, h, foot.getX() - 40, foot.getZ() - 40, foot.getX() + 40, foot.getZ() + 40, F + 1, F + G + 1);
                    check(n > 0 && m > 0, "the new stairs can't be walked: " + n + " down, " + m + " up");
                    // and from their foot out into the main floor, back to the very first stairs
                    int far = walk(L, foot, O.origin.getX(), O.origin.getZ(), O.origin.getX() + T, O.origin.getZ() + T, F - 3, F + 4).size();
                    check(far > 5000, "the foot of the new stairs is shut in: " + far);
                }
                leaks(L, X + 1, 20, 1);
                leaks(L, X, 21, 1);
            });

            // 2. over a section with a crawlspace: its tunnel is left just as it was, and the floor still joins up round it
            cfg.crawl = 1;
            BackroomsGenerator.forceCrawl = true;
            server.runOnServer(s -> {
                ServerLevel L = L0(s);
                Layout m = null;
                int tx = 0;
                for (int t = 0; t < 8 && (m == null || m.crawl.size() < 2); t++) m = BackroomsGenerator.generateFloor(L, tx = 440 + 3 * t, 30, 0, F, null, RandomSource.create(50 + t));
                check(m != null && m.crawl.size() >= 2, "no crawlspace");
                Map<BlockPos, BlockState> was = new HashMap<>();
                for (int x = 1; x < T; x++) for (int z = 1; z < T; z++) for (int y = F + C; y <= F + C + 3; y++) {
                    BlockPos p = new BlockPos(tx * T + x, y, 30 * T + z);
                    BlockState b = L.getBlockState(p);
                    if (!b.isAir()) was.put(p, b);
                }
                check(UpperFloors.step(L, tx, 30, F, 1, RandomSource.create(5)), "nothing was built over the crawlspace");
                int changed = 0;
                for (var e : was.entrySet()) if (L.getBlockState(e.getKey()) != e.getValue()) changed++;
                Layout O = floor(tx, 30, 1);
                int[] h0 = m.crawl.get(0), h1 = m.crawl.get(1);
                BlockPos a = mouth(m, h0), b = mouth(m, h1);
                int n = StrataWalk.walk(L, a, b, tx * T, 30 * T, tx * T + T, 30 * T + T, F + C, F + C + 3);
                BlockPos head = head(O, O.stairs.get(0));
                Set<Long> got = walk(L, head, tx * T, 30 * T, tx * T + T, 30 * T + T, F + G - 2, F + G + 4);
                int all = 0, r = 0;
                for (int x = 2; x < T - 1; x++) for (int z = 2; z < T - 1; z++) {
                    if (O.airTop[x][z] < 2 || O.rise[x][z] != 0 || !StrataWalk.stand(L, tx * T + x, F + G + 1, 30 * T + z)) continue;
                    all++;
                    if (got.contains(key(tx * T + x, F + G + 1, 30 * T + z))) r++;
                }
                System.out.printf("[upper] over a crawlspace: %d of its %d blocks changed, %d steps through the tunnel, %d of %d places can be walked to%n", changed, was.size(), n, r, all);
                check(!was.isEmpty(), "there was no tunnel where it was looked for");
                check(changed == 0, "the crawlspace was cut into");
                check(n > 0, "the crawlspace's tunnel is blocked");
                check(!got.contains(key(a.getX(), a.getY(), a.getZ())), "the tunnel is open to the floor round it");
                check(r > all * 0.95, "part of the floor over the crawlspace is shut off: " + r + " of " + all);
            });
            BackroomsGenerator.forceCrawl = false;
            cfg.crawl = 0;

            // 3. the third floor going on into ground where nothing is built: main, second, third, joined by stairs; and stairs up by chance
            server.runOnServer(s -> {
                ServerLevel L = L0(s);
                int n = 0;
                while (UpperFloors.step(L, 480, 40, F, 2, RandomSource.create(77 + n))) check(++n < 6, "it never finishes building");
                check(n == 3, "main, second and third floor are three steps, not " + n);
                Layout two = floor(480, 40, 2), one = floor(480, 40, 1);
                BlockPos top = head(two, two.stairs.get(0)), mid = foot(two, two.stairs.get(0)), low = foot(one, one.stairs.get(0));
                Set<Long> got = walk(L, top, 480 * T, 40 * T, 481 * T, 41 * T, F - 3, F + 2 * G + 4);
                check(got.contains(key(mid.getX(), mid.getY(), mid.getZ())) && got.contains(key(low.getX(), low.getY(), low.getZ())), "no way down from the third floor to the first");
                leaks(L, 480, 40, 2);
                BackroomsGenerator.noStairs = false;
                cfg.upperStairsUp = 1;
                check(UpperFloors.step(L, 481, 40, F, 1, RandomSource.create(3)) && (UpperFloors.step(L, 481, 40, F, 1, RandomSource.create(4)) || BackroomsTiles.get(L).hasFloor(481, 40, F + G)), "nothing upstairs");
                check(BackroomsTiles.get(L).hasFloor(481, 40, F + 2 * G), "no stairs up from the second floor, though they were certain");
                cfg.upperStairsUp = 0;
                // an atrium over a floor that was there before it: only cut where that floor was empty, and both floors still whole
                BackroomsGenerator.noStairs = true;
                BackroomsGenerator.forceAtrium = true;
                Layout with = null;
                int ax = 0;
                for (int t = 0; t < 10 && with == null; t++) {
                    for (int i = 0; i < 2; i++) UpperFloors.step(L, ax = 500 + 2 * t, 44, F, 1, RandomSource.create(600 + t));
                    if (!floor(ax, 44, 1).atria.isEmpty()) with = floor(ax, 44, 1);
                }
                BackroomsGenerator.forceAtrium = false;
                check(with != null, "no atrium in ten stretches of upper floor");
                int[] at = with.atria.get(0);
                check(L.getBlockState(with.origin.offset(at[0] + 6, 1 - G, at[1] + 6)).is(Blocks.WATER) && L.getBlockState(with.origin.offset(at[0] + 6, 0, at[1] + 6)).isAir(), "the atrium has no pool under it");
                BlockPos ah = head(with, with.stairs.get(0)), af = foot(with, with.stairs.get(0));
                int upthere = walk(L, ah, ax * T, 44 * T, ax * T + T, 45 * T, F + G - 2, F + G + 4).size(), down = walk(L, af, ax * T, 44 * T, ax * T + T, 45 * T, F - 3, F + 4).size();
                System.out.println("[upper] an atrium came after " + ((ax - 500) / 2 + 1) + " tries; with it: " + upthere + " places upstairs, " + down + " downstairs");
                check(upthere > 5000 && down > 5000, "the atrium cut a floor in two");
                leaks(L, ax, 44, 1);
                BackroomsGenerator.noStairs = false;
                // how often there are stairs down, left to chance
                UpperFloors.forceDown = null;
                System.out.println("[upper] odds: down " + cfg.upperStairsDown + ", up " + upChance);
            });

            // 4. somebody walking: near the edge upstairs, the floor is there before they are
            BackroomsGenerator.noStairs = true;
            Level0Dimension.paused = false;
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                Layout O = floor(X + 2, 20, 1);
                BlockPos at = null;
                for (int x = T - 12; x > T - 46 && at == null; x--) for (int z = 80; z < 120 && at == null; z++)
                    if (O.airTop[x][z] >= 3 && StrataWalk.stand(L0(s), O.origin.getX() + x, F + G + 1, O.origin.getZ() + z)) at = O.origin.offset(x, 1, z);
                check(at != null, "nowhere to stand near the edge");
                p.teleportTo(L0(s), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), -90, 0, false);
            });
            int waited = 0;
            while (!server.computeOnServer(s -> BackroomsTiles.get(L0(s)).hasFloor(X + 3, 20, F + G)) && waited < 1200) { ctx.waitTicks(20); waited += 20; }
            System.out.println("[upper] walking up to the edge: the next stretch came after " + waited + " ticks");
            check(waited < 1200, "the floor upstairs didn't go on for a player walking to its edge");
            Level0Dimension.paused = true;

            // pictures: a doorway from one section into the next, and the head of a new staircase
            Layout east = floor(X + 1, 20, 1);
            int[] door = server.computeOnServer(s -> {
                for (int z = 5; z < T - 5; z++) if (east.airTop[0][z] >= 2 && StrataWalk.stand(L0(s), east.origin.getX() - 4, F + G + 1, east.origin.getZ() + z)
                        && StrataWalk.stand(L0(s), east.origin.getX() + 4, F + G + 1, east.origin.getZ() + z)) return new int[]{z};
                return new int[]{100};
            });
            server.runCommand("effect give @p night_vision infinite 0 true");
            shot(ctx, sp, "upper_seam", east.origin.getX() - 3.5, F + G + 1, east.origin.getZ() + door[0] + 0.5, -90, 5);
            int[] st = east.stairs.get(0);
            Direction dir = Direction.values()[st[2]];
            BlockPos h = head(east, st);
            shot(ctx, sp, "upper_stairs_down", h.getX() + 0.5 + dir.getStepX(), h.getY(), h.getZ() + 0.5 + dir.getStepZ(), dir.getOpposite().toYRot(), 25);
            BlockPos ft = foot(east, st);
            shot(ctx, sp, "upper_stairs_foot", ft.getX() + 0.5 - dir.getStepX(), ft.getY(), ft.getZ() + 0.5 - dir.getStepZ(), dir.toYRot(), -20);
            System.out.println("[upper] ok");
        } finally {
            cfg.crawl = crawl;
            cfg.upperStairsUp = upChance;
            UpperFloors.forceDown = null;
            BackroomsGenerator.noStairs = BackroomsGenerator.forceStairs = BackroomsGenerator.forceCrawl = BackroomsGenerator.recordFloors = false;
            Level0Dimension.paused = false;
        }
    }

    static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name, double x, double y, double z, float yaw, float pitch) {
        sp.getServer().runOnServer(s -> s.getPlayerList().getPlayers().get(0).teleportTo(L0(s), x, y, z, Set.of(), yaw, pitch, false));
        ctx.waitTicks(10);
        sp.getConnection().waitForChunksRender();
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
        ctx.waitTick();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720));
    }

    static ServerLevel L0(net.minecraft.server.MinecraftServer s) { return Level0Dimension.level(s); }

    static Layout floor(int tx, int tz, int k) { return BackroomsGenerator.builtFloors.get(tx + "," + tz + "@" + (F + k * G)); }

    static Layout home0(int tx) { return floor(tx, 20, 1); }

    static BlockPos head(Layout O, int[] s) {
        Direction d = Direction.values()[s[2]];
        return new BlockPos(O.origin.getX() + s[0], s[4] + 1, O.origin.getZ() + s[1]).relative(d, BackroomsGenerator.STAIR_LEN + 2);
    }

    static BlockPos foot(Layout O, int[] s) { return new BlockPos(O.origin.getX() + s[0], s[3] + 1, O.origin.getZ() + s[1]); }

    static BlockPos mouth(Layout m, int[] h) {
        Direction d = Direction.values()[h[2]].getOpposite();
        return new BlockPos(m.origin.getX() + h[0] + d.getStepX(), F + C + 1, m.origin.getZ() + h[1] + d.getStepZ());
    }

    /** Air must not get out of a floor, up past its ceilings or down through its floor (the stairs down are shut off for this). */
    static void leaks(ServerLevel L, int tx, int tz, int k) {
        Layout O = floor(tx, tz, k);
        int y = F + k * G, out = 0;
        Set<Long> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        BlockPos h = head(O, O.stairs.get(0));
        q.add(h);
        seen.add(h.asLong());
        List<BlockPos> where = new ArrayList<>();
        while (!q.isEmpty()) {
            BlockPos c = q.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = c.relative(d);
                int x = n.getX() - tx * T, z = n.getZ() - tz * T;
                if (x < 1 || z < 1 || x > T - 1 || z > T - 1 || seen.contains(n.asLong())) continue;
                if (n.getY() < y - 3 || n.getY() > y + G) continue;
                BlockState b = L.getBlockState(n);
                if (b.isCollisionShapeFullBlock(L, n) || b.is(Blocks.WATER)) continue;
                seen.add(n.asLong());
                if (n.getY() >= y + G) { out++; if (where.size() < 4) where.add(n); continue; }
                q.add(n);
            }
        }
        System.out.println("[upper] floor " + k + " of " + tx + "," + tz + ": " + seen.size() + " air blocks, " + out + " got out over the ceilings " + where);
        check(out == 0, "there are holes in the ceilings upstairs: " + where);
    }

    static Set<Long> walk(ServerLevel L, BlockPos from, int x0, int z0, int x1, int z1, int y0, int y1) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        check(StrataWalk.stand(L, from.getX(), from.getY(), from.getZ()), "can't stand at " + from);
        q.add(new int[]{from.getX(), from.getY(), from.getZ()});
        seen.add(key(from.getX(), from.getY(), from.getZ()));
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : dirs)
                for (int dy = -1; dy <= 1; dy++) {
                    int nx = c[0] + d[0], nz = c[2] + d[1], ny = c[1] + dy;
                    if (nx < x0 || nx > x1 || nz < z0 || nz > z1 || ny < y0 || ny > y1 || seen.contains(key(nx, ny, nz)) || !StrataWalk.stand(L, nx, ny, nz)) continue;
                    BlockPos over = dy == 1 ? new BlockPos(c[0], c[1] + 2, c[2]) : new BlockPos(nx, c[1] + 1, nz);
                    if (dy != 0 && !L.getBlockState(over).getCollisionShape(L, over).isEmpty()) continue;
                    seen.add(key(nx, ny, nz));
                    q.add(new int[]{nx, ny, nz});
                }
        }
        return seen;
    }

    private static long key(int x, int y, int z) { return BlockPos.asLong(x, y, z); }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
