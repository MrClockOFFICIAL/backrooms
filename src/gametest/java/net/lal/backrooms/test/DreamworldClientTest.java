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
public class DreamworldClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 1000;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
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

            // ---- 1. every area: arrive, stand on something, photograph
            for (int a = 0; a < DreamLayout.AREAS; a++) {
                final int area = a;
                boolean ok = server.computeOnServer(s -> Dreamworld.sendToArea(s.getPlayerList().getPlayers().get(0), area));
                check(ok, "no Dreamworld in this world");
                ctx.waitTicks(5);
                DreamLayout.Arrival arr = DreamLayout.arrival(area);
                int below = server.computeOnServer(s -> {
                    ServerLevel L = Dreamworld.level(s);
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    check(p.level() == L, "area " + area + ": not in the Dreamworld");
                    check(DreamLayout.areaOf(p.getX()) == area, "area " + area + ": arrived in area " + DreamLayout.areaOf(p.getX()));
                    BlockPos under = BlockPos.containing(arr.x(), arr.y() - 1, arr.z());
                    return L.getBlockState(under).isAir() ? 0 : 1;
                });
                check(below == 1, DreamLayout.NAMES[area] + ": nothing under the arrival point");
                System.out.println("[dreamworld] " + DreamLayout.NAMES[area] + ": arrived and standing on something");
                view(ctx, sp, server, area);
            }

            // ---- 2. a Village Hills house, from a fair way off
            int[] house = null;
            for (int gi = 0; gi < 4 && house == null; gi++) for (int gj = 0; gj < 4 && house == null; gj++) house = DreamLayout.hillHouse(gi, gj);
            if (house != null) {
                final int[] h = house;
                server.runOnServer(s -> Dreamworld.ensureAround(Dreamworld.level(s), h[0], h[1], 3));
                look(ctx, server, h[0] + 4.5, DreamLayout.natural(h[0] + 4, h[1] - 40) + 2, h[1] - 40, new Vec3(h[0] + 4.5, h[2] + 4, h[1] + 3));
                snap(ctx, sp, "hills_house");
            }

            // ---- 2b. the dream tree, grown by hand on the hills, and a lamp post, from close by
            final int tx = 60, tz = -40;
            server.runOnServer(sv -> {
                ServerLevel L = Dreamworld.level(sv);
                Dreamworld.ensureAround(L, tx, tz, 2);
                int gy = DreamLayout.natural(tx, tz);
                Dreamworld.growTree(L, tx, gy, tz, 5);
            });
            int gy0 = DreamLayout.natural(tx, tz);
            look(ctx, server, tx + 3, DreamLayout.natural(tx + 3, tz - 22) + 2, tz - 22, new Vec3(tx, gy0 + 9, tz));
            snap(ctx, sp, "dream_tree");

            // ---- 3. the slits chain: step into each and land where the layout says
            for (DreamLayout.Slit s0 : DreamLayout.slits()) {
                final DreamLayout.Slit sl = s0;
                server.runOnServer(s -> Dreamworld.ensureAround(Dreamworld.level(s), sl.x(), sl.z() + 2, 2));
                server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %.2f %.2f %.2f", sl.x() + 0.5, (double) sl.y(), sl.z() + 1.9));
                ctx.waitTicks(8);
                int landed = server.computeOnServer(s -> DreamLayout.areaOf(s.getPlayerList().getPlayers().get(0).getX()));
                System.out.printf(Locale.ROOT, "[dreamworld] slit in %s -> %s%n", DreamLayout.NAMES[sl.area()], DreamLayout.NAMES[landed]);
                check(landed == sl.to(), DreamLayout.NAMES[sl.area()] + " slit led to " + DreamLayout.NAMES[landed] + ", not " + DreamLayout.NAMES[sl.to()]);
                ctx.waitTicks(45);
            }

            // ---- 4. falling off the Sky Platform lands in some other area
            server.runOnServer(s -> Dreamworld.ensureAround(Dreamworld.level(s), DreamLayout.cx(DreamLayout.SKY), 8, 2));
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %d 100 8", DreamLayout.cx(DreamLayout.SKY) + 8));
            ctx.waitTicks(8);
            int after = server.computeOnServer(s -> DreamLayout.areaOf(s.getPlayerList().getPlayers().get(0).getX()));
            check(after != DreamLayout.SKY, "fell from the Sky Platform and stayed there");
            System.out.println("[dreamworld] fell from the Sky Platform into " + DreamLayout.NAMES[after]);
            ctx.waitTicks(45);

            // ---- 5. the hole: down the shaft, back to Motion
            server.runOnServer(s -> Dreamworld.sendToArea(s.getPlayerList().getPlayers().get(0), DreamLayout.HILLS));
            ctx.waitTicks(45);
            var cfg = net.lal.backrooms.dreamworld.DreamConfig.get();
            server.runOnServer(s -> Dreamworld.ensureAround(Dreamworld.level(s), cfg.pitX, cfg.pitZ, 3));
            lookDown(ctx, server, cfg.pitX + cfg.pitRadius - 4, DreamLayout.natural(cfg.pitX + cfg.pitRadius - 4, cfg.pitZ) + 1, cfg.pitZ, cfg.pitX, DreamLayout.natural(cfg.pitX, cfg.pitZ) - 30, cfg.pitZ);
            snap(ctx, sp, "pit_from_rim");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:dreamworld run tp @p %d 22 %d", cfg.pitX, cfg.pitZ));
            ctx.waitTicks(10);
            boolean inMotion = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension() == net.lal.backrooms.level94.Level94.KEY);
            check(inMotion, "the hole did not lead back to Motion");

            // ---- 6. nothing alive in it
            server.runOnServer(s -> Dreamworld.sendToArea(s.getPlayerList().getPlayers().get(0), DreamLayout.WIND));
            ctx.waitTicks(100);
            int alive = server.computeOnServer(s -> {
                int n = 0;
                java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
                for (Entity e : Dreamworld.level(s).getAllEntities()) if (!(e instanceof ServerPlayer)) { n++; kinds.merge(e.getType().toShortString(), 1, Integer::sum); }
                System.out.println("[dreamworld] entities: " + kinds);
                return n;
            });
            System.out.println("[dreamworld] creatures in the Dreamworld: " + alive);
            check(alive == 0, "something is alive in the Dreamworld (" + alive + ")");
        } finally {
            Dreamworld.pauseBuilding = false;
        }
    }

    /** One photograph per area, from where you arrive. */
    private void view(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, int area) {
        DreamLayout.Arrival a = DreamLayout.arrival(area);
        Vec3 target = switch (area) {
            case DreamLayout.HILLS -> new Vec3(a.x() + 90, a.y() + 4, a.z() + 60);
            case DreamLayout.SKY -> new Vec3(a.x(), a.y() + 1.5, 200);
            case DreamLayout.CORRIDOR -> new Vec3(a.x(), a.y() + 1.5, 300);
            case DreamLayout.ROOM -> new Vec3(a.x() + 4, a.y() + 1.2, 12);
            case DreamLayout.LONELY -> new Vec3(a.x() - 60, a.y() + 2, a.z());
            case DreamLayout.POPPY -> new Vec3(a.x() + 7, a.y() + 1.5, 80);
            case DreamLayout.HALLS -> new Vec3(a.x(), a.y() + 6, 100);
            default -> new Vec3(a.x(), a.y() + 6, 0);
        };
        look(ctx, server, a.x(), a.y(), a.z(), target);
        snap(ctx, sp, "area_" + DreamLayout.IDS[area]);
        if (area == DreamLayout.WIND) {
            look(ctx, server, a.x() + 70, a.y(), 40, new Vec3(a.x() + 110, 120, 80));
            snap(ctx, sp, "area_wind_farm_sky");
        }
        if (area == DreamLayout.POPPY) {
            look(ctx, server, a.x() + 4, a.y(), 24, new Vec3(a.x() + 10, a.y() + 2, 60));
            snap(ctx, sp, "area_poppy_line_inside");
        }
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

    private static void lookDown(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, double tx, double ty, double tz) {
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
