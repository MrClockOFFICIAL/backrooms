package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.dreamworld.Dreamworld;
import net.lal.backrooms.lattice.Lattice;
import net.lal.backrooms.lattice.LatticeCore;
import net.lal.backrooms.lattice.LatticeRoute;
import net.minecraft.server.level.ServerPlayer;

/** The Lattice: the route, the black block (visible only to those who finished it), being trapped, and the place itself. */
public class LatticeClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode survival @p");
            // ---- the route: arrive in each level in order
            var keys = new net.minecraft.resources.ResourceKey[]{net.lal.backrooms.collective.Collective.KEY, BackroomsDims.LEVEL0, BackroomsDims.FISHER_MILL,
                    net.lal.backrooms.potholes.PotholesData.DIMENSION, net.lal.backrooms.collective.Collective.KEY, BackroomsDims.LEVEL0,
                    net.lal.backrooms.level94.Level94.KEY, Dreamworld.KEY};
            int[] r = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                LatticeRoute.set(p, 0);
                int[] out = new int[4];
                net.minecraft.resources.ResourceKey prev = net.minecraft.world.level.Level.OVERWORLD;
                for (var k : keys) { LatticeRoute.arrived(p, prev, k); prev = k; }
                out[0] = LatticeRoute.progress(p);
                // a wrong step in the middle starts over
                LatticeRoute.set(p, 0);
                LatticeRoute.arrived(p, net.minecraft.world.level.Level.OVERWORLD, keys[0]);
                LatticeRoute.arrived(p, keys[0], keys[1]);
                LatticeRoute.arrived(p, keys[1], net.lal.backrooms.level1.Level1.KEY);
                out[1] = LatticeRoute.progress(p);
                // arriving in the Collective without coming from the Overworld doesn't begin it
                LatticeRoute.set(p, 0);
                LatticeRoute.arrived(p, BackroomsDims.LEVEL0, keys[0]);
                out[2] = LatticeRoute.progress(p);
                LatticeRoute.set(p, 0);
                return out;
            });
            System.out.println("[lattice] route done " + r[0] + " (8 wanted), after a wrong step " + r[1] + " (0), without the portal " + r[2] + " (0)");
            check(r[0] == 8 && r[1] == 0 && r[2] == 0, "the route should count only the exact order");
            // ---- the black block, seen by nobody yet
            server.runCommand("gamemode spectator @p");
            server.computeOnServer(s -> { Dreamworld.enter(s.getPlayerList().getPlayers().get(0)); return 0; });
            ctx.waitTicks(40);
            var pos = server.computeOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                var L = Dreamworld.level(s);
                var e = LatticeCore.place(L, p.getX() + 3, p.getY() + 1.5, p.getZ());
                return new double[]{e.getX(), e.getY(), e.getZ()};
            });
            ctx.waitTicks(30);
            long seenBefore = ctx.computeOnClient(mc -> mc.level.getEntitiesOfClass(net.lal.backrooms.lattice.LatticeCoreEntity.class, mc.player.getBoundingBox().inflate(40)).size());
            System.out.println("[lattice] black blocks the client can see before the route: " + seenBefore);
            check(seenBefore == 0, "nobody should see the black block before finishing the route");
            int onServer = server.computeOnServer(s -> Dreamworld.level(s).getEntitiesOfClass(net.lal.backrooms.lattice.LatticeCoreEntity.class, s.getPlayerList().getPlayers().get(0).getBoundingBox().inflate(40)).size());
            System.out.println("[lattice] black blocks on the server: " + onServer);
            server.computeOnServer(s -> { LatticeRoute.set(s.getPlayerList().getPlayers().get(0), 8); return 0; });
            // leave and come back so the server re-tracks the entity for this player
            server.runCommand("execute in backrooms:dreamworld run tp @p ~ ~ ~900");
            ctx.waitTicks(60);
            server.runCommand(String.format("execute in backrooms:dreamworld run tp @p %f %f %f", pos[0] - 4, pos[1], pos[2]));
            ctx.waitTicks(80);
            long seenAfter = ctx.computeOnClient(mc -> mc.level.getEntitiesOfClass(net.lal.backrooms.lattice.LatticeCoreEntity.class, mc.player.getBoundingBox().inflate(40)).size());
            System.out.println("[lattice] black blocks the client can see after the route: " + seenAfter);
            check(seenAfter == 1, "someone who finished the route should see the black block");
            server.runCommand(String.format("execute in backrooms:dreamworld run tp @p %f %f %f facing %f %f %f", pos[0] - 4, pos[1], pos[2], pos[0], pos[1], pos[2]));
            ctx.waitTicks(30);
            shot(ctx, "lattice_core");
            // ---- taken: the Lattice
            server.runCommand("gamemode survival @p");
            server.runCommand(String.format("execute in backrooms:dreamworld run tp @p %f %f %f", pos[0] - 1.2, pos[1] - 0.5, pos[2]));
            ctx.waitTicks(60);
            String dim = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().toString());
            System.out.println("[lattice] after touching the block: " + dim);
            check(dim.equals("backrooms:lattice"), "touching the black block should take you to the Lattice");
            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
            ctx.waitTicks(40);
            shot(ctx, "lattice_1");
            server.runCommand("gamemode spectator @p");
            server.runCommand("execute in backrooms:lattice run tp @p 120 150 90 facing 60 110 30");
            ctx.waitTicks(60);
            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
            shot(ctx, "lattice_2");
            server.runCommand("execute in backrooms:lattice run tp @p 24 120 24 facing 24 120 120");
            ctx.waitTicks(60);
            shot(ctx, "lattice_3");
            server.runCommand("gamemode survival @p");
            server.runCommand("execute in backrooms:lattice run tp @p 24.5 108 6.5");
            ctx.waitTicks(20);
            // ---- no way out for a survival player
            boolean[] t = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                boolean trapped = Lattice.trapped(p);
                BackroomsDims.send(p, s.overworld(), 0, 80, 0, 0);
                boolean still = p.level().dimension() == Lattice.KEY;
                return new boolean[]{trapped, still, LatticeRoute.progress(p) == 0};
            });
            System.out.println("[lattice] trapped " + t[0] + ", still inside after a send " + t[1] + ", route spent " + t[2]);
            check(t[0] && t[1], "a survival player should be held in the Lattice");
            // creative can go
            server.runCommand("gamemode creative @p");
            boolean left = server.computeOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(p, s.overworld(), 0, 80, 0, 0);
                return p.level().dimension() != Lattice.KEY;
            });
            check(left, "a creative player should be able to leave the Lattice");
            // falling off the bottom
            server.runCommand("gamemode survival @p");
            server.computeOnServer(s -> { Lattice.enter(s.getPlayerList().getPlayers().get(0)); return 0; });
            ctx.waitTicks(20);
            server.runCommand("execute in backrooms:lattice run tp @p 30 -63 30");
            ctx.waitTicks(30);
            double y = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getY());
            System.out.println("[lattice] y after dropping through the floor: " + y);
            check(y > 900, "the bottom (-64) should drop you back near the top (1024) (y " + y + ")");
            // the lattice runs from the void to the build limit, and a column built the old way (0 to 192) is extended when visited
            String h = server.computeOnServer(s -> {
                var L = Lattice.level(s);
                int low = 0, high = 0, den = 0;
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int yy = -64; yy < 1024; yy++) {
                    boolean solid = !L.getBlockState(new net.minecraft.core.BlockPos(x, yy, z)).isAir();
                    if (solid && yy < 0) low++;
                    if (solid && yy >= 300) high++;
                }
                Lattice.ensureAround(L, 8, 8, 0);
                return "low=" + low + " high=" + high + " minY=" + L.getMinY() + " maxY=" + L.getMaxY();
            });
            System.out.println("[lattice] height " + h);
            check(!h.contains("low=0 ") && !h.contains("high=0 ") && h.contains("minY=-64"), "the lattice should fill from -64 to 1024: " + h);
        }
    }
}
