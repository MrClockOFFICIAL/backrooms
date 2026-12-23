package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.pools.DeckFloors;
import net.lal.backrooms.pools.PoolBuilder;
import net.lal.backrooms.pools.PoolConfig;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Photographs what is between the poolrooms' floors (screenshots/pr/floors_*.png), and checks a stain can turn up (with its rate turned right up) on a floor of a dim area. */
public class PoolFloorsPhotoClientTest implements FabricClientGameTest {
    private record View(String name, double x, double y, double z, float yaw, float pitch) {}

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        PoolConfig.get().layout = "v2";
        double rate = PoolConfig.get().stainRate;
        PoolConfig.get().stainRate = 1;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode spectator @a");
            Poolrooms.pauseBuilding = true;
            List<View> views = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                PoolBuilder b = Poolrooms.builder(L);
                List<View> v = new ArrayList<>();
                DeckFloors.Plan[] got = new DeckFloors.Plan[12];
                int[][] at = new int[12][];
                for (int d = 0; d < 40; d++)
                    for (int i = -d; i <= d; i++)
                        for (int j = -d; j <= d; j++) {
                            if (Math.max(Math.abs(i), Math.abs(j)) != d) continue;
                            var p = DeckFloors.plan(b, i, j);
                            boolean[] is = {false, p.lower == 1, p.lower == 2, p.lower == 3, p.lower == 4, p.basin && p.zone == 0, p.glass, p.upper() && p.zone == 0, p.slide >= 0 && p.zone != 0, p.spiral != null, p.manhole, p.zone == 6};
                            for (int k = 1; k < 12; k++) if (got[k] == null && is[k]) { got[k] = p; at[k] = new int[]{i, j}; }
                        }
                for (int k = 1; k < 12; k++) {
                    if (got[k] == null) continue;
                    var p = got[k];
                    int ox = at[k][0] * 128, oz = at[k][1] * 128;
                    for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) Poolrooms.ensure(L, at[k][0] * 2 + i, at[k][1] * 2 + j, 0);
                    switch (k) {
                        case 1, 2, 3, 4 -> {
                            String n = DeckFloors.LOWER_NAMES[k];
                            v.add(new View(n + "_a", p.well[0] - 1.5, 139, p.well[1] - 1.5, p.well[1] - oz < 64 ? -45 : -135, 5));
                            v.add(new View(n + "_b", p.ladder[0] + 2.5, 139, p.ladder[1] + 0.5, p.ladder[0] - ox < 64 ? -90 : 90, 5));
                            if (k == 1) {                                                         // a balance tank, if this plant room region has one
                                BlockPos t = null;
                                for (int x = ox + 18; x < ox + 110 && t == null; x++) for (int z = oz + 18; z < oz + 110 && t == null; z++) {
                                    var c = b.column(PoolBuilder.LOWER, x, z);
                                    if (c.kind == PoolBuilder.Col.OPEN && c.floor == 140 && Math.floorMod(x, 16) == 9 && Math.floorMod(z, 16) == 9) t = new BlockPos(x, 139, z);
                                }
                                if (t != null) v.add(new View("plant_tank", t.getX() - 5.5, 141.3, t.getZ() - 5.5, -45, 5));
                            }
                            if (k == 1) v.add(new View("well_top", p.well[0] + 3.5, 160, p.well[1] - 1.5, 0, 55));
                            if (p.fall != null) v.add(new View(n + "_fall", p.fall[0] + 0.5, 139, p.fall[1] - 2.5, 0, 0));
                        }
                        case 5 -> {
                            v.add(new View("basin_rim", p.hole[0] - 10.5, 160, p.hole[1], -90, 25));
                            v.add(new View("basin_down", p.hole[0], 156, p.hole[1], -90, 80));
                            v.add(new View("basin_deep", p.hole[0], 130, p.hole[1], -90, -20));
                        }
                        case 6 -> {
                            v.add(new View("glass_rim", p.hole[0] - 10.5, 160, p.hole[1], -90, 25));
                            v.add(new View("glass_down", p.hole[0], 160, p.hole[1], -90, 75));
                        }
                        case 7 -> {
                            int side = Integer.numberOfTrailingZeros(p.sides);
                            double x = ox + (side == 0 ? 4 : side == 1 ? 124 : 40), z = oz + (side == 0 || side == 1 ? 40 : 4);
                            v.add(new View("walkway", x, 166, z, side == 0 ? -60 : side == 1 ? 60 : 30, 15));
                            var f = DeckFloors.find(b, "walkway", ox + 64, oz + 64).getFirst();
                            v.add(new View("walkway_stair", f.getX() + (side == 0 ? 4 : side == 1 ? -4 : -3), 160, f.getZ() + (side < 2 ? -3 : 4), side == 0 ? 25 : side == 1 ? -25 : -65, -5));
                        }
                        case 8 -> {
                            BlockPos q = b.slideSpots.getLast();
                            int s8 = p.slide, dx = s8 == 0 ? 1 : s8 == 1 ? -1 : 0, dz = s8 == 2 ? 1 : s8 == 3 ? -1 : 0;
                            float yaw = s8 == 0 ? 90 : s8 == 1 ? -90 : s8 == 2 ? 180 : 0;
                            v.add(new View("slide_foot", q.getX() + 0.5 + dx * 13 + dz * 3, 160, q.getZ() + 0.5 + dz * 13 + dx * 3, yaw, -5));
                            v.add(new View("slide_top", q.getX() + 0.5 - dx, 166, q.getZ() + 0.5 - dz, yaw + 180, 35));
                        }
                        case 9 -> {
                            v.add(new View("round_terrace", p.spiral[0] - 9, 164, p.spiral[1] - 9, -45, 0));
                            v.add(new View("round_terrace_top", p.spiral[0] - 2.5, 167, p.spiral[1] + 3.5, 90, 20));
                        }
                        case 10 -> {
                            int[] q = p.exit();
                            v.add(new View("manhole", q[0] + 2.5, p.upper() ? 166 : 160, q[1] + (p.upper() ? 0.5 : 3.5), p.upper() ? 90 : 160, -35));
                        }
                        default -> {
                            for (int x = 8; x < 120; x++) {                                     // the mint rooms: down the row
                                var c = b.column(PoolBuilder.MAIN, ox + x, oz + 13);
                                var c2 = b.column(PoolBuilder.MAIN, ox + x + 30, oz + 13);
                                if (c.kind == PoolBuilder.Col.OPEN && c2.kind == PoolBuilder.Col.OPEN && c.water != Integer.MIN_VALUE) {
                                    v.add(new View("mint", ox + x + 0.5, c.floor + 1, oz + 14, -90, 0));
                                    break;
                                }
                            }
                        }
                    }
                }
                System.out.println("[photo] stains: " + b.stains);
                if (!b.stains.isEmpty()) {
                    BlockPos q = b.stains.getFirst();
                    v.add(new View("stain", q.getX() + 0.5, q.getY() + 1, q.getZ() - 2.5, 0, 35));
                }
                return v;
            });
            server.runCommand("effect give @a water_breathing 9999 0 true");
            for (View w : views) {
                server.runOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    p.teleportTo(s.getLevel(Poolrooms.KEY), w.x, w.y, w.z, Set.of(), w.yaw, w.pitch, false);
                });
                ctx.waitTicks(50);
                sp.getConnection().waitForChunksRender();
                ctx.takeScreenshot(TestScreenshotOptions.of("floors_" + w.name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
            }
            // the commands: go to each thing, and say where that is
            for (String t : DeckFloors.THINGS) {
                server.runCommand("execute as @p at @s run backrooms go poolrooms " + t);
                Trip.arrive(ctx, server);
                ctx.waitTicks(5);
                server.runCommand("execute as @p at @s run backrooms locate poolrooms " + t);
                String r = server.computeOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                    var want = DeckFloors.find(Poolrooms.builder(s.getLevel(Poolrooms.KEY)), t, p.getBlockX(), p.getBlockZ());
                    boolean near = want.stream().anyMatch(q -> q.distToCenterSqr(p.position()) < 9), clear = p.level().getBlockState(p.blockPosition()).getCollisionShape(p.level(), p.blockPosition()).isEmpty();
                    System.out.println("[photo] go " + t + ": " + p.blockPosition() + ", in " + Poolrooms.areaOf((ServerLevel) p.level(), p));
                    return near && clear ? "" : "go poolrooms " + t + " left you at " + p.position() + " (near " + near + ", clear " + clear + ")";
                });
                if (!r.isEmpty()) throw new AssertionError(r);
            }
            if (views.stream().noneMatch(w -> w.name.equals("stain"))) throw new AssertionError("no stain turned up with its rate at 1");
        } finally {
            PoolConfig.get().stainRate = rate;
        }
    }
}
