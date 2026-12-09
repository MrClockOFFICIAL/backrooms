package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.CollectiveBlocks;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.lal.backrooms.collective.CollectiveConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The Collective's way out (the stairwell up to Level 0): the door is two blocks tall and walking into it takes you out, and the
 * stairwell has no holes in its walls or ceiling (found by flooding the air inside it and looking for a way out of the shell).
 */
public class CollectiveExitClientTest implements FabricClientGameTest {
    private int shot = 950;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Collective.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            CollectiveConfig cfg = CollectiveConfig.get();
            cfg.exitChance = 1;
            cfg.loopChance = 0;
            int leaks = 0, doors = 0;
            for (int k = 0; k < 6; k++) {
                int cx = 40 + 2 * k, cz = 40 + k;
                server.runOnServer(s -> Collective.ensure(Collective.level(s), cx, cz));
                BlockPos door = server.computeOnServer(s -> find(Collective.level(s), cx, cz, CollectiveBlocks.EXIT_DOOR));
                if (door == null) continue;
                doors++;
                boolean top = server.computeOnServer(s -> Collective.level(s).getBlockState(door.above()).is(CollectiveBlocks.EXIT_DOOR_TOP));
                check(top, "the exit door is not two blocks tall");
                Set<String> found = server.computeOnServer(s -> leaks(Collective.level(s), door));
                System.out.printf(Locale.ROOT, "[exit] cell %d,%d door %s: %d leaks %s%n", cx, cz, door, found.size(), found.stream().limit(12).toList());
                leaks += found.size();
                if (doors == 1) {
                    shotAt(ctx, sp, server, door.getX() + 0.5, door.getY(), door.getZ() - 2.5, new Vec3(door.getX() + 0.5, door.getY() + 1, door.getZ() + 0.5), "exit_door_close");
                    shotAt(ctx, sp, server, door.getX() + 0.5, door.getY() - 6, door.getZ() - 9.5, new Vec3(door.getX() + 0.5, door.getY() - 3, door.getZ() - 2), "exit_flight_up");
                    shotAt(ctx, sp, server, door.getX() + 0.5, door.getY(), door.getZ() - 2.5, new Vec3(door.getX() + 0.5, door.getY() + 6, door.getZ() - 6), "exit_ceiling");
                    // walking into it takes you out
                    server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %d %.2f 0 0", door.getX() + 0.5, door.getY(), door.getZ() + 0.35));
                    ctx.waitTicks(40);
                    String dim = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().getPath());
                    check(dim.equals("level0"), "walking into the exit door didn't take the player out (in " + dim + ")");
                }
            }
            check(doors > 0, "no exit doors built");
            check(leaks == 0, "the exit stairwells have holes: " + leaks);
        }
    }

    /** Air blocks on the stairwell's walls or roof that the air inside reaches (a hole). */
    private static Set<String> leaks(ServerLevel L, BlockPos door) {
        Set<String> out = new HashSet<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        BlockPos start = door.north();
        q.add(start);
        seen.add(start);
        int x0 = door.getX() - 2, x1 = door.getX() + 2, zlo = door.getZ() - 26, zhi = door.getZ() + 1, ylo = door.getY() - 24, yhi = door.getY() + 8;
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            if (p.getX() < x0 || p.getX() > x1 || p.getZ() < zlo || p.getZ() > zhi || p.getY() < ylo || p.getY() > yhi) { out.add("box " + p.toShortString()); continue; }
            if (p.getX() == x0 || p.getX() == x1) { out.add("wall " + p.toShortString()); continue; }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.contains(n) || !L.getBlockState(n).getCollisionShape(L, n).isEmpty()) continue;
                if (d == Direction.SOUTH && n.getZ() > door.getZ()) continue;
                // the foot of the stair opens into its corridor: stop following it there
                if (n.getZ() < door.getZ() - 21) continue;
                seen.add(n);
                q.add(n);
            }
        }
        return out;
    }

    private static BlockPos find(ServerLevel L, int cx, int cz, net.minecraft.world.level.block.Block b) {
        for (BlockPos p : BlockPos.betweenClosed(cx * 32, CollectiveBuilder.MAIN - 2, cz * 32, cx * 32 + 31, CollectiveBuilder.MAIN + 40, cz * 32 + 31))
            if (L.getBlockState(p).is(b)) return p.immutable();
        return null;
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private void shotAt(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, double x, double y, double z, Vec3 at, String name) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
