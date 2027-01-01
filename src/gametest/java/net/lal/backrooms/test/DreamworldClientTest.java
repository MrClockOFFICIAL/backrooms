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
 * The Dreamworld: the player standing on something at each arrival, every slit clear and leading where the layout says, the outdoor places joined on foot,
 * a fall from the Sky Platform landing in another area, the cliff giving you back, the crater leading to Motion, and nothing alive in it.
 */
public class DreamworldClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 1000;

    @Override
    public void runTest(ClientGameTestContext ctx) {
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
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });

            // ---- 1. every area: arrive in it, standing on something, with room to stand, and photograph it
            for (int a = 0; a < DreamLayout.AREAS; a++) {
                final int area = a;
                boolean ok = server.computeOnServer(s -> Dreamworld.sendToArea(s.getPlayerList().getPlayers().get(0), area));
                check(ok, "no Dreamworld in this world");
                ctx.waitTicks(5);
                String bad = server.computeOnServer(s -> {
                    ServerLevel L = Dreamworld.level(s);
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    if (p.level() != L) return "not in the Dreamworld";
                    int in = DreamLayout.areaOf(p.getX(), p.getZ());
                    if (in != area) return "arrived in " + DreamLayout.NAMES[in];
                    BlockPos at = p.blockPosition();
                    if (L.getBlockState(at.below()).getCollisionShape(L, at.below()).isEmpty()) return "nothing underfoot at " + at;
                    for (int k = 0; k < 2; k++) if (!L.getBlockState(at.above(k)).getCollisionShape(L, at.above(k)).isEmpty()) return "stuck in " + L.getBlockState(at.above(k)) + " at " + at;
                    return "";
                });
                check(bad.isEmpty(), DreamLayout.NAMES[area] + ": " + bad);
                System.out.println("[dreamworld] " + DreamLayout.NAMES[area] + ": arrived and standing on something");
                snap(ctx, sp, "arrive_" + DreamLayout.IDS[area]);
            }

            // ---- 2. every slit: you can walk up to it, its gap is clear, and it leads where the layout says
            for (DreamLayout.Slit s0 : DreamLayout.slits()) {
                final DreamLayout.Slit sl = s0;
                String name = DreamLayout.NAMES[sl.area()] + " -> " + DreamLayout.NAMES[sl.to()];
                String blocked = server.computeOnServer(s -> {
                    ServerLevel L = Dreamworld.level(s);
                    Dreamworld.ensureAround(L, sl.x(), sl.z(), 1);
                    for (int d = 0; d <= 1; d++) for (int k = 0; k < 2; k++) {
                        BlockPos at = new BlockPos(sl.x(), sl.y() + k, sl.z() - sl.dir() * d);
                        if (!(L.getBlockState(at).getBlock() instanceof net.minecraft.world.level.block.DoorBlock) && !L.getBlockState(at).getCollisionShape(L, at).isEmpty()) return L.getBlockState(at) + " at " + at;
                    }
                    BlockPos w = new BlockPos(sl.x() + 1, sl.y(), sl.z());
                    return L.getBlockState(w).isAir() ? "no wall round it at " + w : "";
                });
                check(blocked.isEmpty(), name + ": " + blocked);
                look(ctx, server, sl.x() + 0.5, sl.y(), sl.z() + 0.5 - sl.dir() * 1.45, new Vec3(sl.x() + 0.5, sl.y() + 1.3, sl.z() + 0.5 + sl.dir() * 5));
                ctx.waitTicks(40);
                snap(ctx, sp, "slit_" + DreamLayout.IDS[sl.area()] + "_to_" + DreamLayout.IDS[sl.to()]);
                int before = server.computeOnServer(s -> DreamLayout.areaOf(s.getPlayerList().getPlayers().get(0).getX(), s.getPlayerList().getPlayers().get(0).getZ()));
                check(before == sl.area(), name + ": standing before it you're already in " + DreamLayout.NAMES[before]);
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %.2f %.2f %.2f", sl.x() + 0.5, (double) sl.y(), sl.z() + 0.5));
                ctx.waitTicks(8);
                int landed = server.computeOnServer(s -> DreamLayout.areaOf(s.getPlayerList().getPlayers().get(0).getX(), s.getPlayerList().getPlayers().get(0).getZ()));
                System.out.println("[dreamworld] slit " + name + ": landed in " + DreamLayout.NAMES[landed]);
                check(landed == sl.to(), name + ": led to " + DreamLayout.NAMES[landed]);
            }
            // slits further off in the open country work as well, and now and then one leads to a rarer place instead
            int same = 0, other = 0;
            for (int i = 3; i < 40 && (same == 0 || other == 0); i++) {
                if (DreamLayout.outdoor(i, 0) != DreamLayout.HILLS) continue;
                DreamLayout.Slit home = DreamLayout.slits().get(0), there = DreamLayout.of(home, i, 0);
                if (there.to() == home.to() ? same++ > 0 : other++ > 0) continue;
                ctx.waitTicks(45);
                int fx = i * DreamLayout.REGION + DreamLayout.SLIT_HILLS_X, fy = DreamLayout.natural(fx, DreamLayout.SLIT_HILLS_Z) + 1;
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %.2f %d %.2f", fx + 0.5, fy, DreamLayout.SLIT_HILLS_Z + 0.5));
                ctx.waitTicks(20);
                int far = server.computeOnServer(s -> DreamLayout.areaOf(s.getPlayerList().getPlayers().get(0).getX(), s.getPlayerList().getPlayers().get(0).getZ()));
                System.out.println("[dreamworld] the slit in the Village Hills " + i + " along led to " + DreamLayout.NAMES[far]);
                check(far == there.to(), "the slit in the Village Hills " + i + " along led to " + DreamLayout.NAMES[far] + ", not " + DreamLayout.NAMES[there.to()]);
            }
            check(same > 0 && other > 0, "only one kind of slit found further off");

            // ---- 3. the open world: you can walk from any outdoor place to the next
            int[][] walk = {{DreamLayout.HILLS, DreamLayout.WIND}, {DreamLayout.HILLS, DreamLayout.POPPY}, {DreamLayout.WIND, DreamLayout.LONELY}, {DreamLayout.POPPY, DreamLayout.LONELY},
                    {DreamLayout.HILLS, DreamLayout.BEACH}, {DreamLayout.HILLS, DreamLayout.MEADOW}, {DreamLayout.BEACH, DreamLayout.BALLOONS}, {DreamLayout.MEADOW, DreamLayout.BALLOONS}};
            for (int[] w : walk) {
                int steps = walkable(DreamLayout.arrival(w[0]), DreamLayout.arrival(w[1]));
                System.out.println("[dreamworld] on foot from " + DreamLayout.NAMES[w[0]] + " to " + DreamLayout.NAMES[w[1]] + ": " + steps + " blocks");
                check(steps > 0, "no way on foot from " + DreamLayout.NAMES[w[0]] + " to " + DreamLayout.NAMES[w[1]]);
            }

            // ---- 4. falling off the Sky Platform lands in some other area
            ctx.waitTicks(45);
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %d 97 38", DreamLayout.cx(DreamLayout.SKY) + 12));
            ctx.waitTicks(8);
            int after = server.computeOnServer(s -> DreamLayout.areaOf(s.getPlayerList().getPlayers().get(0).getX(), s.getPlayerList().getPlayers().get(0).getZ()));
            check(after != DreamLayout.SKY, "fell from the Sky Platform and stayed there");
            System.out.println("[dreamworld] fell from the Sky Platform into " + DreamLayout.NAMES[after]);
            ctx.waitTicks(45);

            // ---- 5. off the cliff by the blue house: back where you came in, not dead
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %d 7 %d", DreamLayout.REGION - 100, DreamLayout.REGION));
            ctx.waitTicks(8);
            double[] back = server.computeOnServer(s -> new double[]{s.getPlayerList().getPlayers().get(0).getY(), s.getPlayerList().getPlayers().get(0).getHealth()});
            check(back[0] > 100 && back[1] > 0, "off the cliff you end at y " + back[0]);
            ctx.waitTicks(45);

            // ---- 6. the crater: down the shaft, back to Motion
            var cfg = net.lal.backrooms.dreamworld.DreamConfig.get();
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %d 18 %d", cfg.craterX, cfg.craterZ));
            ctx.waitTicks(10);
            boolean inMotion = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension() == net.lal.backrooms.level94.Level94.KEY);
            check(inMotion, "the crater did not lead back to Motion");

            // ---- 7. nothing alive in it
            server.runOnServer(s -> Dreamworld.sendToArea(s.getPlayerList().getPlayers().get(0), DreamLayout.WIND));
            ctx.waitTicks(100);
            int alive = server.computeOnServer(s -> {
                int n = 0;
                java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
                for (Entity e : Dreamworld.level(s).getAllEntities()) if (!(e instanceof ServerPlayer || e instanceof net.lal.backrooms.dreamworld.DreamRide)) { n++; kinds.merge(e.getType().toShortString(), 1, Integer::sum); }
                System.out.println("[dreamworld] entities: " + kinds);
                return n;
            });
            check(alive == 0, "something is alive in the Dreamworld (" + alive + ")");
        } finally {
            Dreamworld.pauseBuilding = false;
        }
    }

    /** Steps from one arrival to the other over the bare ground, climbing one block and dropping no more than three; 0 if there's no way. */
    private static int walkable(DreamLayout.Arrival from, DreamLayout.Arrival to) {
        int R = 1100, W2 = 2 * R + 1, ox = (int) (from.x() + to.x()) / 2 - R, oz = (int) (from.z() + to.z()) / 2 - R;
        int[] dist = new int[W2 * W2];
        java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
        int start = ((int) Math.floor(from.x()) - ox) * W2 + (int) Math.floor(from.z()) - oz, goal = ((int) Math.floor(to.x()) - ox) * W2 + (int) Math.floor(to.z()) - oz;
        dist[start] = 1;
        q.add(start);
        while (!q.isEmpty()) {
            int k = q.poll(), i = k / W2, j = k % W2;
            if (k == goal) return dist[k];
            int g = DreamLayout.ground(ox + i, oz + j);
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int a = i + d[0], b = j + d[1];
                if (a < 0 || b < 0 || a >= W2 || b >= W2 || dist[a * W2 + b] != 0) continue;
                int h = DreamLayout.ground(ox + a, oz + b);
                if (h == DreamLayout.NOTHING || h > g + 1 || h < g - 3) continue;
                dist[a * W2 + b] = dist[k] + 1;
                q.add(a * W2 + b);
            }
        }
        return 0;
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
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_dream_%s", shot++, name)).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
