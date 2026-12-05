package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.CollectiveBlocks;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.lal.backrooms.collective.CollectiveBuilder.Style;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The void's sectors: open air with towers and bridges, and nothing under them. No tunnels beneath (they showed through the void), the
 * towers and the walls round the sector run all the way down to the bottom of the world, and the tunnels of the sectors beside it stop
 * short of it with rock between, rather than opening onto it. And nothing hangs in the open air (no floating boxes): outside the towers,
 * only the bridges, their railings and the lights are there. Photographed from a bridge.
 */
public class CollectiveVoidClientTest implements FabricClientGameTest {
    static final int CELL = CollectiveBuilder.CELL, SECTOR = CollectiveBuilder.SECTOR, UNDER = CollectiveBuilder.UNDER, MAIN = CollectiveBuilder.MAIN;

    @Override
    public void runTest(ClientGameTestContext ctx) {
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
            long seed = server.computeOnServer(s -> Collective.level(s).getSeed());

            // a void sector with something else to its west (the corner where the tunnels of the sector beside it end)
            int[] sec = null;
            for (int d = 0; d < 80 && sec == null; d++)
                for (int sx = -d; sx <= d && sec == null; sx++)
                    for (int sz = -d; sz <= d && sec == null; sz++)
                        if (Math.max(Math.abs(sx), Math.abs(sz)) == d && CollectiveBuilder.style(seed, sx, sz) == Style.VOID && CollectiveBuilder.style(seed, sx - 1, sz) != Style.VOID
                                && CollectiveBuilder.style(seed, sx - 1, sz) != Style.PILLAR_HALL && CollectiveBuilder.style(seed, sx - 1, sz) != Style.CISTERN) sec = new int[]{sx, sz};
            check(sec != null, "no void sector with a different sector to its west");
            int cx0 = sec[0] * SECTOR, cz0 = sec[1] * SECTOR;
            // the cell holding the nearest tower centre (every 48 blocks, at 24) inside the sector, away from its edge cells
            int tcx = 0, tcz = 0;
            boolean found = false;
            for (int cx = cx0 + 1; cx < cx0 + SECTOR - 1 && !found; cx++)
                for (int cz = cz0 + 1; cz < cz0 + SECTOR - 1 && !found; cz++)
                    for (int x = 0; x < CELL && !found; x++)
                        for (int z = 0; z < CELL && !found; z++)
                            if (Math.floorMod(cx * CELL + x, 48) == 24 && Math.floorMod(cz * CELL + z, 48) == 24) { tcx = cx; tcz = cz; found = true; }
            check(found, "no tower in the sector");
            int fcx = tcx, fcz = tcz;
            int towerX = 0, towerZ = 0;
            for (int x = 0; x < CELL; x++) for (int z = 0; z < CELL; z++)
                if (Math.floorMod(fcx * CELL + x, 48) == 24 && Math.floorMod(fcz * CELL + z, 48) == 24) { towerX = fcx * CELL + x; towerZ = fcz * CELL + z; }
            int tx = towerX, tz = towerZ;

            int[] result = server.computeOnServer(s -> {
                ServerLevel L = Collective.level(s);
                for (int i = cx0 - 1; i <= cx0 + 1; i++) for (int j = cz0; j <= cz0 + 1; j++) Collective.ensure(L, i, j);   // the corner, and the cell beside it to the west
                Collective.ensure(L, fcx, fcz);
                int[] r = new int[8];
                int minY = L.getMinY(), maxY = L.getMaxY();
                // 1. rock in the tunnels' band, anywhere in the void's cells: none
                for (int x = 0; x < CELL; x++) for (int z = 0; z < CELL; z++)
                    for (int y = UNDER - 1; y <= UNDER + 8; y++)
                        if (L.getBlockState(new BlockPos(fcx * CELL + x, y, fcz * CELL + z)).is(CollectiveBlocks.ROCK)) r[0]++;
                // 2. the tower, from the bottom of the world up past the bridges
                for (int y = minY; y < MAIN + 30; y++) if (L.getBlockState(new BlockPos(tx, y, tz)).isAir()) r[1]++;
                // 3. the sector's wall (its west edge): any column that's wall at the main level is wall all the way down
                int solidCols = 0;
                for (int z = 0; z < CELL; z++) {
                    BlockPos top = new BlockPos(cx0 * CELL, MAIN + 2, cz0 * CELL + z);
                    if (L.getBlockState(top).isAir()) continue;
                    solidCols++;
                    for (int y = minY; y < maxY; y++) if (L.getBlockState(new BlockPos(cx0 * CELL, y, cz0 * CELL + z)).isAir()) { r[2]++; break; }
                }
                r[3] = solidCols;
                // 4. the tunnels of the cell beside it stop short of the void: where the last open tunnel column (the third from the cell's edge) is open,
                //    the column after it is rock (a tunnel that went on would open onto the void)
                int open = 0;
                for (int z = 0; z < CELL; z++) for (int y = UNDER + 1; y <= UNDER + 3; y++)
                    if (L.getBlockState(new BlockPos(cx0 * CELL - 3, y, cz0 * CELL + z)).isAir() && L.getBlockState(new BlockPos(cx0 * CELL - 2, y, cz0 * CELL + z)).isAir()
                            && L.getBlockState(new BlockPos(cx0 * CELL - 3, y - 1, cz0 * CELL + z)).isSolidRender()) open++;
                r[4] = open;
                // and some tunnel is there at all, further in (the cell isn't just solid)
                int air = 0;
                for (int x = 0; x < CELL - 3; x++) for (int z = 0; z < CELL; z++) if (L.getBlockState(new BlockPos((cx0 - 1) * CELL + x, UNDER + 1, cz0 * CELL + z)).isAir()) air++;
                r[5] = air;
                return r;
            });
            System.out.printf(Locale.ROOT, "[void] rock in the tunnel band under the void: %d; air in the tower: %d; wall columns %d, with gaps %d; open tunnel at the void's edge: %d; tunnel further in: %d%n",
                    result[0], result[1], result[3], result[2], result[4], result[5]);
            check(result[0] == 0, "there's still tunnel rock under the void: " + result[0] + " blocks");
            check(result[1] == 0, "the tower has " + result[1] + " air blocks between the bottom of the world and the bridges");
            check(result[3] > 0, "found no wall on the sector's edge to check");
            check(result[2] == 0, result[2] + " columns of the sector's wall have a gap in them");
            check(result[4] == 0, "the tunnels beside the void open onto it (" + result[4] + " open blocks at its edge)");
            check(result[5] > 0, "the tunnel cell beside the void has no tunnels at all any more");

            // 6. nothing floats: 16 cells in the middle of the sector, every block between the bridges' height and the top, and from there down
            //    into the fog, outside the towers and the drums round them: air (a bridge's floor, railings and the lights are all within 3 of the floor)
            int px = (cx0 + 3) * CELL + 15, pz = (cz0 + 3) * CELL + 15;
            int[] hang = server.computeOnServer(s -> {
                ServerLevel L = Collective.level(s);
                int n = 0, fx = 0, fy = 0, fz = 0;
                for (int i = cx0 + 2; i <= cx0 + 5; i++) for (int j = cz0 + 2; j <= cz0 + 5; j++) Collective.ensure(L, i, j);
                for (int x = (cx0 + 2) * CELL; x < (cx0 + 6) * CELL; x++)
                    for (int z = (cz0 + 2) * CELL; z < (cz0 + 6) * CELL; z++) {
                        if (Math.abs(Math.floorMod(x, 48) - 24) < 7 && Math.abs(Math.floorMod(z, 48) - 24) < 7) continue;
                        for (int y = MAIN - 30; y <= MAIN + 45; y++) {
                            if (y > MAIN - 4 && y < MAIN + 4) continue;
                            if (!L.getBlockState(new BlockPos(x, y, z)).isAir()) {
                                if (n++ == 0) { fx = x; fy = y; fz = z; }
                            }
                        }
                    }
                return new int[]{n, fx, fy, fz};
            });
            System.out.printf(Locale.ROOT, "[void] blocks hanging in the open air in 16 cells: %d%s%n", hang[0], hang[0] > 0 ? " (the first at " + hang[1] + " " + hang[2] + " " + hang[3] + ")" : "");

            // a look at a tower where the tunnels used to be: just the tower going down into the fog, nothing round it
            server.runOnServer(s -> {
                ServerLevel L = Collective.level(s);
                for (int i = fcx - 1; i <= fcx + 1; i++) for (int j = fcz - 1; j <= fcz + 1; j++) Collective.ensure(L, i, j);
            });
            server.runCommand("gamemode spectator @p");
            shoot(ctx, server, new Vec3(tx + 12.5, UNDER + 6, tz + 12.5), new Vec3(tx + 0.5, UNDER + 2, tz + 0.5), "void_tower_low");
            shoot(ctx, server, new Vec3(tx + 14.5, MAIN + 4, tz + 14.5), new Vec3(tx + 0.5, MAIN - 6, tz + 0.5), "void_tower_bridge");
            // the open air between the towers, from a bridge (at one of the floating boxes if there were any)
            server.runOnServer(s -> {
                ServerLevel L = Collective.level(s);
                for (int i = cx0 + 2; i <= cx0 + 5; i++) for (int j = cz0 + 2; j <= cz0 + 5; j++) Collective.ensure(L, i, j);
            });
            if (hang[0] > 0) shoot(ctx, server, new Vec3(hang[1] + 12.5, hang[2] + 2, hang[3] + 12.5), new Vec3(hang[1] + 0.5, hang[2] + 0.5, hang[3] + 0.5), "void_open_air");
            else shoot(ctx, server, new Vec3(px + 0.5, MAIN + 4, pz + 0.5), new Vec3(px + 30.5, MAIN + 8, pz + 30.5), "void_open_air");
            check(hang[0] == 0, hang[0] + " blocks hang in the open air in the void (the first at " + hang[1] + " " + hang[2] + " " + hang[3] + ")");
            System.out.println("[void] all good");
        }
    }

    static void shoot(ClientGameTestContext ctx, TestServerContext server, Vec3 eye, Vec3 at, String name) {
        double dx = at.x - eye.x, dy = at.y - (eye.y + 1.62), dz = at.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y, eye.z, yaw, pitch));
        ctx.waitTicks(60);
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/void")));
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
