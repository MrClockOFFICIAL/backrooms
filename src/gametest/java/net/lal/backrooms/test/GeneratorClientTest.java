package net.lal.backrooms.test;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Locale;

import javax.imageio.ImageIO;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsGenerator.Room;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsTiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Exercises the Backrooms Generator: layout sanity over many seeds, then four real
 * sections in one world (fresh, snapped-to-neighbour, extended from inside, and a
 * corner joining two), checking they connect, plus screenshots and a floor plan.
 */
public class GeneratorClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private static final int T = BackroomsGenerator.TILE;
    private static final int FLOOR = -61;                    // superflat grass level

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;   // keep Momo out of this test
        checkLayouts();

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");

            // A: tile (1,0), a fresh section on open ground
            Layout a = rightClick(ctx, sp, server, new BlockPos(300, -60, 100));
            check(a != null && !a.extended && a.tileX == 1 && a.tileZ == 0, "A: wrong tile");
            check(a.origin.getY() == FLOOR, "A: wrong floor " + a.origin.getY());
            check(a.connected.isEmpty(), "A: should have no neighbours");
            server.runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                check(p.blockPosition().distManhattan(a.spawn) <= 1, "A: player not moved in: " + p.blockPosition());
            });

            // B: placed 3 blocks higher just east of A -> tile (2,0), snapped to A's floor, joined to it
            Layout b = rightClick(ctx, sp, server, new BlockPos(420, -57, 100));
            check(b.tileX == 2 && b.tileZ == 0 && !b.extended, "B: wrong tile");
            check(b.origin.getY() == FLOOR, "B: did not snap to A's floor: " + b.origin.getY());
            check(b.connected.equals(java.util.List.of(Direction.WEST)), "B: connected " + b.connected);
            check(b.boundaryOpenings >= 3, "B: only " + b.boundaryOpenings + " openings");

            // C: used from inside B near its south edge -> extends to tile (2,1)
            Layout c = rightClick(ctx, sp, server, new BlockPos(450, -60, 195));
            check(c.extended && c.extendedToward == Direction.SOUTH && c.tileX == 2 && c.tileZ == 1, "C: wrong tile");
            check(c.connected.equals(java.util.List.of(Direction.NORTH)), "C: connected " + c.connected);

            // D: the corner tile (1,1), touching A (north) and C (east); tall hall forced for photos
            server.runCommand("tp @p 300.5 -60 300.5 0 0");
            ctx.waitTicks(20);
            Layout d = server.computeOnServer(s -> BackroomsGenerator.generate(
                    s.overworld(), new BlockPos(300, -60, 300), RandomSource.create(), true));
            check(d.tileX == 1 && d.tileZ == 1 && d.connected.size() == 2, "D: connected " + d.connected);
            System.out.println("[backrooms-test] boundary openings: A|B=" + b.boundaryOpenings
                    + " B|C=" + c.boundaryOpenings + " (A|D + C|D)=" + d.boundaryOpenings);

            int tiles = server.computeOnServer(s -> BackroomsTiles.get(s.overworld()).count());
            check(tiles == 4, "registry has " + tiles + " sections");

            // every layout is different
            Layout[] all = {a, b, c, d};
            for (int i = 0; i < 4; i++)
                for (int j = i + 1; j < 4; j++)
                    check(!Arrays.deepEquals(all[i].airTop, all[j].airTop), "layouts " + i + " and " + j + " identical");

            // walk the real world from A's spawn and make sure every section is reachable
            int[] reached = server.computeOnServer(s -> flood(s, a.spawn));
            System.out.println("[backrooms-test] walkable from A's start: A=" + reached[0] + " B=" + reached[1]
                    + " C=" + reached[2] + " D=" + reached[3] + " columns");
            for (int i = 0; i < 4; i++) check(reached[i] > 5000, "section " + "ABCD".charAt(i) + " not reachable");

            server.computeOnServer(s -> { writeWorldMap(s, Path.of("screenshots", "40_connected_map.png")); return 0; });

            // baseboards on every wall that stands on the floor; outlets now and then, all on a wall
            int[] trim = server.computeOnServer(s -> {
                var level = s.overworld();
                int bare = 0, boards = 0, outlets = 0, loose = 0;
                for (int x = a.origin.getX(); x <= a.origin.getX() + T; x++)
                    for (int z = a.origin.getZ(); z <= a.origin.getZ() + T; z++) {
                        BlockPos q = new BlockPos(x, FLOOR + 1, z);
                        BlockState st = level.getBlockState(q);
                        if (BackroomsMod.BASEBOARDS.contains(st.getBlock())) boards++;
                        else if (BackroomsMod.WALLPAPERS.contains(st.getBlock()) && level.getBlockState(q.below()).is(BackroomsMod.LEVEL0_CARPET)) bare++;
                        else if (st.is(BackroomsMod.WALL_OUTLET)) {
                            outlets++;
                            BlockState wall = level.getBlockState(q.relative(st.getValue(net.lal.backrooms.OutletBlock.FACING).getOpposite()));
                            if (!BackroomsMod.isWallpaper(wall) || !st.canSurvive(level, q)) loose++;
                        }
                    }
                return new int[]{bare, boards, outlets, loose};
            });
            System.out.println("[backrooms-test] section A trim: " + trim[1] + " baseboard blocks, " + trim[0] + " walls without one; "
                    + trim[2] + " outlets (" + trim[3] + " not on a wall)");
            check(trim[0] == 0, trim[0] + " walls on the floor have no baseboard");
            check(trim[1] > 2000, "barely any baseboards");
            check(trim[2] >= 15 && trim[2] <= 400, "outlet count off: " + trim[2]);
            check(trim[3] == 0, trim[3] + " outlets not attached to a wall");

            // crown molding on the top block of every wall that meets the ceiling
            int[] crown = server.computeOnServer(s -> {
                var level = s.overworld();
                int crowns = 0, missing = 0;
                for (int x = a.origin.getX(); x <= a.origin.getX() + T; x++)
                    for (int z = a.origin.getZ(); z <= a.origin.getZ() + T; z++)
                        for (int yy = FLOOR + 2; yy <= FLOOR + 13; yy++) {
                            BlockPos q = new BlockPos(x, yy, z);
                            BlockState st = level.getBlockState(q);
                            if (!BackroomsMod.isWallpaper(st)) continue;
                            BlockState above = level.getBlockState(q.above());
                            boolean ceiling = above.is(BackroomsMod.LEVEL0_CEILING_TILE) || above.is(BackroomsMod.LEVEL0_LIGHT)
                                    || above.is(BackroomsMod.LEVEL0_FLICKERING_LIGHT);
                            if (BackroomsMod.CROWNS.contains(st.getBlock())
                                    || (st.getBlock() instanceof net.lal.backrooms.DoorFrameBlock && st.getValue(net.lal.backrooms.DoorFrameBlock.TRIM) == net.lal.backrooms.DoorFrameBlock.Trim.CROWN)) crowns++;
                            else if (ceiling) missing++;
                        }
                return new int[]{crowns, missing};
            });
            System.out.println("[backrooms-test] section A crown molding: " + crown[0] + " blocks, " + crown[1] + " wall tops without it");
            check(crown[0] > 2000, "barely any crown molding");
            check(crown[1] == 0, crown[1] + " wall tops under the ceiling have no crown molding");

            // doorways: framed, mostly 1 wide and 2-3 high; bigger openings are rare
            int[] doors = server.computeOnServer(s -> {
                var level = s.overworld();
                int heads = 0, jambs = 0, base = 0, tall3 = 0, tall2 = 0;
                for (int x = a.origin.getX(); x <= a.origin.getX() + T; x++)
                    for (int z = a.origin.getZ(); z <= a.origin.getZ() + T; z++)
                        for (int yy = FLOOR + 1; yy <= FLOOR + 5; yy++) {
                            BlockState st = level.getBlockState(new BlockPos(x, yy, z));
                            if (!(st.getBlock() instanceof net.lal.backrooms.DoorFrameBlock)) continue;
                            var part = st.getValue(net.lal.backrooms.DoorFrameBlock.PART);
                            if (part == net.lal.backrooms.DoorFrameBlock.Part.HEAD) {
                                heads++;
                                if (yy == FLOOR + 4) tall3++; else if (yy == FLOOR + 3) tall2++;
                            } else if (part == net.lal.backrooms.DoorFrameBlock.Part.JAMB) {
                                jambs++;
                                if (yy == FLOOR + 1 && st.getValue(net.lal.backrooms.DoorFrameBlock.TRIM) != net.lal.backrooms.DoorFrameBlock.Trim.BASEBOARD) base++;
                            }
                        }
                return new int[]{heads, jambs, base, tall3, tall2};
            });
            System.out.println("[backrooms-test] section A doorways: " + doors[0] + " framed doorway heads (" + doors[3] + " over 3-high doors, "
                    + doors[4] + " over 2-high), " + doors[1] + " jamb blocks");
            check(doors[0] >= 150, "too few framed doorways: " + doors[0]);
            check(doors[3] > doors[4] && doors[4] > 0, "door heights not mostly 3 with some 2");
            check(doors[2] == 0, doors[2] + " jambs at the floor without their baseboard");

            // light switches beside doorways and the odd thermostat, at their own heights, all on walls
            int[] fx = server.computeOnServer(s -> {
                var level = s.overworld();
                int sw = 0, th = 0, loose = 0;
                for (int x = a.origin.getX() - 1; x <= a.origin.getX() + T + 1; x++)
                    for (int z = a.origin.getZ() - 1; z <= a.origin.getZ() + T + 1; z++) {
                        BlockPos q = new BlockPos(x, FLOOR + 2, z);
                        BlockState st = level.getBlockState(q);
                        if (st.is(BackroomsMod.LIGHT_SWITCH)) sw++;
                        else if (st.is(BackroomsMod.THERMOSTAT)) th++;
                        else continue;
                        if (!st.canSurvive(level, q)) loose++;
                    }
                return new int[]{sw, th, loose};
            });
            System.out.println("[backrooms-test] section A fixtures: " + fx[0] + " light switches, " + fx[1] + " thermostats (" + fx[2] + " not on a wall)");
            check(fx[0] >= 20 && fx[0] <= 300, "light switch count off: " + fx[0]);
            check(fx[1] >= 1 && fx[1] <= 40, "thermostat count off: " + fx[1]);
            check(fx[2] == 0, fx[2] + " switches/thermostats not on a wall");

            // flip a real switch: the room goes dark and stays dark, then comes back
            BlockPos lightSwitch = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(a.spawn.offset(-80, 1, -80), a.spawn.offset(80, 1, 80))) {
                    BlockPos at = new BlockPos(q.getX(), FLOOR + 2, q.getZ());
                    if (s.overworld().getBlockState(at).is(BackroomsMod.LIGHT_SWITCH)) {
                        int lights = 0;
                        for (BlockPos l : BlockPos.betweenClosed(at.offset(-7, 0, -7), at.offset(7, 13, 7)))
                            if (net.lal.backrooms.LightPanelBlock.isSwitchable(s.overworld().getBlockState(l))) lights++;
                        if (lights >= 2) return at.immutable();
                    }
                }
                return null;
            });
            check(lightSwitch != null, "no light switch with lights around it");
            java.util.function.Function<net.minecraft.server.MinecraftServer, int[]> litCount = s -> {
                int lit = 0, total = 0;
                for (BlockPos l : BlockPos.betweenClosed(lightSwitch.offset(-7, 0, -7), lightSwitch.offset(7, 13, 7))) {
                    BlockState st = s.overworld().getBlockState(l);
                    if (!net.lal.backrooms.LightPanelBlock.isSwitchable(st)) continue;
                    total++;
                    if (st.getValue(net.lal.backrooms.LightPanelBlock.LIT)) lit++;
                }
                return new int[]{lit, total};
            };
            java.util.function.Consumer<net.minecraft.server.MinecraftServer> flip = s -> {
                var level = s.overworld();
                level.getBlockState(lightSwitch).useWithoutItem(level, s.getPlayerList().getPlayers().getFirst(),
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(lightSwitch), Direction.UP, lightSwitch, false));
            };
            server.runOnServer(flip::accept);
            ctx.waitTicks(200);                                  // long enough for any flicker or restore tick to have fired
            int[] off = server.computeOnServer(litCount::apply);
            server.runOnServer(flip::accept);
            ctx.waitTicks(5);
            int[] on = server.computeOnServer(litCount::apply);
            boolean upAgain = server.computeOnServer(s -> s.overworld().getBlockState(lightSwitch).getValue(net.lal.backrooms.LightSwitchBlock.ON));
            System.out.println("[backrooms-test] light switch: off -> " + off[0] + " of " + off[1] + " lights lit after 10 s; on again -> " + on[0] + " lit");
            check(off[0] == 0, "lights came back on by themselves while switched off: " + off[0]);
            check(on[0] >= off[1] / 2 && upAgain, "switching back on did not restore the lights");

            // ---- photos
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            int fy = FLOOR + 1;
            shoot(ctx, sp, server, "41_section_a_start", a.spawn.getX() + 0.5, fy, a.spawn.getZ() + 0.5, -90, 4);
            // an outlet, close up: stand 2 blocks in front of the nearest one, looking down at it
            BlockPos outlet = server.computeOnServer(s -> {
                BlockPos best = null;
                for (BlockPos q : BlockPos.betweenClosed(a.spawn.offset(-60, 0, -60), a.spawn.offset(60, 0, 60))) {
                    BlockPos at = new BlockPos(q.getX(), FLOOR + 1, q.getZ());
                    if (!s.overworld().getBlockState(at).is(BackroomsMod.WALL_OUTLET)) continue;
                    Direction f = s.overworld().getBlockState(at).getValue(net.lal.backrooms.OutletBlock.FACING);
                    BlockPos stand = at.relative(f, 2);
                    if (!s.overworld().getBlockState(stand).isAir() || !s.overworld().getBlockState(at.relative(f)).isAir()) continue;
                    if (best == null || at.distManhattan(a.spawn) < best.distManhattan(a.spawn)) best = at.immutable();
                }
                return best;
            });
            if (outlet != null) {
                Direction f = server.computeOnServer(s -> s.overworld().getBlockState(outlet).getValue(net.lal.backrooms.OutletBlock.FACING));
                BlockPos stand = outlet.relative(f, 2);
                float yaw = f.getOpposite().toYRot();
                shoot(ctx, sp, server, "48_outlet", stand.getX() + 0.5, fy, stand.getZ() + 0.5, yaw, 38);
                shoot(ctx, sp, server, "49_baseboards", stand.getX() + 0.5, fy, stand.getZ() + 0.5, yaw + 70, 18);
                shoot(ctx, sp, server, "52_crown_molding", stand.getX() + 0.5, fy, stand.getZ() + 0.5, yaw + 70, -28);
            }
            // a framed doorway, straight on, from 3 blocks back
            BlockPos head = server.computeOnServer(s -> {
                BlockPos best = null;
                for (BlockPos q : BlockPos.betweenClosed(a.origin.offset(2, 0, 2), a.origin.offset(T - 2, 0, T - 2))) {
                    BlockPos at = new BlockPos(q.getX(), FLOOR + 4, q.getZ());
                    BlockState st = s.overworld().getBlockState(at);
                    if (!(st.getBlock() instanceof net.lal.backrooms.DoorFrameBlock) || st.getValue(net.lal.backrooms.DoorFrameBlock.PART) != net.lal.backrooms.DoorFrameBlock.Part.HEAD) continue;
                    Direction across = st.getValue(net.lal.backrooms.DoorFrameBlock.FACING).getClockWise();
                    boolean clear = true;
                    for (int k = 1; k <= 3; k++) clear &= s.overworld().getBlockState(at.relative(across, k).below(2)).isAir()
                            && s.overworld().getBlockState(at.relative(across, k).below(3)).isAir();
                    if (!clear) continue;
                    if (best == null || at.distManhattan(a.spawn) < best.distManhattan(a.spawn)) best = at.immutable();
                }
                return best;
            });
            if (head != null) {
                Direction across = server.computeOnServer(s -> s.overworld().getBlockState(head).getValue(net.lal.backrooms.DoorFrameBlock.FACING).getClockWise());
                BlockPos stand = head.relative(across, 3).below(3);
                shoot(ctx, sp, server, "53_doorway", stand.getX() + 0.5, fy, stand.getZ() + 0.5, across.getOpposite().toYRot(), 2);
                BlockPos side = head.relative(across, 2).relative(across.getClockWise(), 2).below(3);
                shoot(ctx, sp, server, "54_doorway_angle", side.getX() + 0.5, fy, side.getZ() + 0.5, across.getOpposite().toYRot() + 40, 2);
            }

            for (net.minecraft.world.level.block.Block fixture : new net.minecraft.world.level.block.Block[]{BackroomsMod.LIGHT_SWITCH, BackroomsMod.THERMOSTAT}) {
                BlockPos fpos = server.computeOnServer(s -> {
                    BlockPos best = null;
                    for (BlockPos q : BlockPos.betweenClosed(a.origin.offset(1, 0, 1), a.origin.offset(T - 1, 0, T - 1))) {
                        BlockPos at = new BlockPos(q.getX(), FLOOR + 2, q.getZ());
                        BlockState st = s.overworld().getBlockState(at);
                        if (!st.is(fixture)) continue;
                        BlockPos stand = at.relative(st.getValue(net.lal.backrooms.WallFixtureBlock.FACING), 2).below();
                        if (!s.overworld().getBlockState(stand).isAir() || !s.overworld().getBlockState(stand.above()).isAir()) continue;
                        if (best == null || at.distManhattan(a.spawn) < best.distManhattan(a.spawn)) best = at.immutable();
                    }
                    return best;
                });
                if (fpos == null) continue;
                Direction f = server.computeOnServer(s -> s.overworld().getBlockState(fpos).getValue(net.lal.backrooms.WallFixtureBlock.FACING));
                BlockPos stand = fpos.relative(f, 2).below();
                shoot(ctx, sp, server, fixture == BackroomsMod.LIGHT_SWITCH ? "50_light_switch" : "51_thermostat",
                        stand.getX() + 0.5, fy, stand.getZ() + 0.5, f.getOpposite().toYRot(), 12);
            }
            BlockPos ab = findOpening(server, T * 2, true, 0, T);
            if (ab != null) {
                shoot(ctx, sp, server, "42_through_a_into_b", ab.getX() - 3.5, fy, ab.getZ() + 0.5, -90, 4);
                shoot(ctx, sp, server, "43_through_b_into_a", ab.getX() + 4.5, fy, ab.getZ() + 0.5, 90, 4);
            }
            BlockPos bc = findOpening(server, T, false, 2 * T, 3 * T);
            if (bc != null) shoot(ctx, sp, server, "44_through_b_into_c", bc.getX() + 0.5, fy, bc.getZ() - 3.5, 0, 4);
            for (Room room : d.rooms)
                if (room.style() == BackroomsGenerator.Style.TALL_HALL) {
                    int x = d.origin.getX() + room.i0() * BackroomsGenerator.PITCH + 1;
                    int z = d.origin.getZ() + room.j0() * BackroomsGenerator.PITCH + 1;
                    shoot(ctx, sp, server, "45_tall_hall", x + 0.5, fy, z + 0.5, -45, -20);
                }
            shoot(ctx, sp, server, "46_section_d_start", d.spawn.getX() + 0.5, fy, d.spawn.getZ() + 0.5, 180, 4);
            for (Room room : d.rooms)
                if (room.i1() > room.i0() && room.j1() > room.j0() && d.height[room.i0()][room.j0()] == BackroomsGenerator.HIGH) {
                    int x = d.origin.getX() + room.i0() * BackroomsGenerator.PITCH + 1;
                    int z = d.origin.getZ() + room.j0() * BackroomsGenerator.PITCH + 1;
                    shoot(ctx, sp, server, "47_high_ceiling_room", x + 0.5, fy, z + 0.5, -45, -12);
                    break;
                }
            ctx.getInput().pressKey(o -> o.keyToggleGui);
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    /** Places a generator at pos and right-clicks it as the player, like a real use. */
    private static Layout rightClick(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, BlockPos pos) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %d.5 %d %d.5", pos.getX(), pos.getY(), pos.getZ() - 2));
        ctx.waitTicks(20);
        server.runCommand("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " backrooms:backrooms_generator");
        ctx.waitTicks(2);
        long t0 = System.nanoTime();
        Layout[] out = new Layout[1];
        server.runOnServer(s -> {
            var level = s.overworld();
            var player = s.getPlayerList().getPlayers().getFirst();
            var state = level.getBlockState(pos);
            check(state.is(BackroomsMod.BACKROOMS_GENERATOR), "generator not placed at " + pos);
            int before = BackroomsTiles.get(level).count();
            state.useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            check(BackroomsTiles.get(level).count() == before + 1, "no section built for " + pos);
            check(!level.getBlockState(pos).is(BackroomsMod.BACKROOMS_GENERATOR), "generator not used up");
            // recover the plan the click produced by re-reading the registry's newest tile
            out[0] = lastLayout(level, pos);
        });
        System.out.println("[backrooms-test] right-click at " + pos.toShortString() + " -> section ("
                + out[0].tileX + "," + out[0].tileZ + ") in " + (System.nanoTime() - t0) / 1_000_000 + " ms");
        ctx.waitTicks(10);
        return out[0];
    }

    /** The generator block discards its Layout, so the test listens for it via a hook. */
    private static Layout lastLayout(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        Layout l = BackroomsGenerator.lastGenerated;
        check(l != null, "no layout recorded");
        return l;
    }

    /** Finds a doorway on a boundary line: x = line (alongZ) or z = line, scanning from..to. */
    private static BlockPos findOpening(TestServerContext server, int line, boolean alongZ, int from, int to) {
        return server.computeOnServer(s -> {
            var level = s.overworld();
            for (int k = from + 3; k < to - 3; k++) {
                BlockPos p = alongZ ? new BlockPos(line, FLOOR + 1, k) : new BlockPos(k, FLOOR + 1, line);
                if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()) return p;
            }
            return null;
        });
    }

    private static void shoot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server,
                              String name, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(20);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix()
                .withDestinationDir(Path.of("screenshots")));
    }

    // ---------------------------------------------------------------- world checks

    private static boolean walkable(net.minecraft.server.level.ServerLevel level, int x, int z) {
        BlockState a = level.getBlockState(new BlockPos(x, FLOOR + 1, z));
        BlockState b = level.getBlockState(new BlockPos(x, FLOOR + 2, z));
        boolean lowStep = a.is(BackroomsMod.LEVEL0_CARPET_SLAB) || a.is(BackroomsMod.LEVEL0_CARPET_STAIRS);
        return (a.isAir() || lowStep) && b.isAir();
    }

    /** Flood fill over walkable columns in the 2x2 block of sections; returns columns reached per section A,B,C,D. */
    private static int[] flood(MinecraftServer s, BlockPos start) {
        var level = s.overworld();
        int x0 = T, z0 = 0, n = 2 * T + 1;
        boolean[][] seen = new boolean[n][n];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{start.getX() - x0, start.getZ() - z0});
        seen[start.getX() - x0][start.getZ() - z0] = true;
        int[] count = new int[4];
        while (!q.isEmpty()) {
            int[] c = q.poll();
            int sec = (c[0] >= T ? 1 : 0) + (c[1] >= T ? 2 : 0);    // A=0 B=1 D=2 C=3
            count[sec == 2 ? 3 : sec == 3 ? 2 : sec]++;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0], z = c[1] + d[1];
                if (x < 0 || z < 0 || x >= n || z >= n || seen[x][z]) continue;
                if (!walkable(level, x0 + x, z0 + z)) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        return count;
    }

    /** Top-down plan of the four sections read back from the world. */
    private static void writeWorldMap(MinecraftServer s, Path out) {
        var level = s.overworld();
        int x0 = T, z0 = 0, n = 2 * T + 1, k = 2;
        BufferedImage img = new BufferedImage(n * k, n * k, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < n; x++)
            for (int z = 0; z < n; z++) {
                int wx = x0 + x, wz = z0 + z;
                BlockState first = level.getBlockState(new BlockPos(wx, FLOOR + 1, wz));
                int rgb;
                if (BackroomsMod.isWallpaper(first)) rgb = 0x6b5a1e;
                else {
                    int air = 0;
                    while (air < 14 && !level.getBlockState(new BlockPos(wx, FLOOR + 1 + air, wz)).is(BackroomsMod.LEVEL0_CEILING_TILE)
                            && !level.getBlockState(new BlockPos(wx, FLOOR + 1 + air, wz)).is(BackroomsMod.LEVEL0_LIGHT)
                            && !level.getBlockState(new BlockPos(wx, FLOOR + 1 + air, wz)).is(BackroomsMod.LEVEL0_FLICKERING_LIGHT)) air++;
                    BlockState top = level.getBlockState(new BlockPos(wx, FLOOR + 1 + air, wz));
                    rgb = air <= 2 ? 0xd99a4e : air >= 10 ? 0x9cc3d9 : 0xe8d9a0;
                    if (!first.isAir()) rgb = 0xb07a50;
                    if (top.is(BackroomsMod.LEVEL0_LIGHT)) rgb = 0xffffff;
                    if (top.is(BackroomsMod.LEVEL0_FLICKERING_LIGHT)) rgb = 0xff6060;
                }
                if (x % T == 0 || z % T == 0) {                // section boundaries: show doorways clearly
                    if (rgb != 0x6b5a1e) rgb = 0x20c040;
                }
                for (int a = 0; a < k; a++) for (int b = 0; b < k; b++) img.setRGB(x * k + a, z * k + b, rgb);
            }
        try {
            Files.createDirectories(out.getParent());
            ImageIO.write(img, "png", out.toFile());
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    // ---------------------------------------------------------------- layout checks

    /** Plan many sections and check every open cell is reachable from the spawn. */
    private static void checkLayouts() {
        int seeds = 150, tall = 0, highRooms = 0;
        int[] styleCount = new int[BackroomsGenerator.Style.values().length];
        int[] paperCells = new int[BackroomsMod.WALLPAPERS.size()];
        java.util.Map<String, Integer> themeCount = new java.util.TreeMap<>();
        for (int seed = 0; seed < seeds; seed++) {
            int c = BackroomsGenerator.CELLS / 2;
            Layout L = BackroomsGenerator.plan(RandomSource.create(seed), false, c, c);
            for (Room room : L.rooms) styleCount[room.style().ordinal()]++;
            long halls = L.rooms.stream().filter(rm -> rm.style() == BackroomsGenerator.Style.TALL_HALL).count();
            check(halls >= 1, "seed " + seed + ": no 12-high hall");
            tall += halls;
            java.util.Set<Integer> papers = new java.util.HashSet<>();
            for (int i = 0; i < BackroomsGenerator.CELLS; i++)
                for (int j = 0; j < BackroomsGenerator.CELLS; j++) {
                    if (L.height[i][j] == BackroomsGenerator.HIGH) highRooms++;
                    paperCells[L.cellPaper[i][j]]++;
                    papers.add(L.cellPaper[i][j]);
                }
            check(papers.size() == 1 && papers.contains(L.theme.paper()), "seed " + seed + ": section not papered in its theme's wallpaper");
            themeCount.merge(L.theme.name(), 1, Integer::sum);
            int pct = reachablePercent(L, c);
            if (pct < 100) throw new AssertionError("seed " + seed + ": only " + pct + "% of cells reachable");
        }
        StringBuilder sb = new StringBuilder();
        for (var st : BackroomsGenerator.Style.values())
            sb.append(st.name().toLowerCase()).append('=').append(styleCount[st.ordinal()]).append(' ');
        StringBuilder pp = new StringBuilder();
        for (int k = 0; k < paperCells.length; k++)
            pp.append(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(BackroomsMod.WALLPAPERS.get(k)).getPath().replace("level0_wallpaper", "paper")).append('=')
                    .append(100 * paperCells[k] / (seeds * BackroomsGenerator.CELLS * BackroomsGenerator.CELLS)).append("% ");
        System.out.println("[backrooms-test] " + seeds + " layouts (201x201): all cells reachable in every one; 12-high halls: "
                + tall + " (every section has at least one); 7-high cells per section: " + highRooms / seeds
                + "; rooms by style: " + sb.toString().trim() + "; sections by theme: " + themeCount);
    }

    /** Walkable = at least 2 air above the floor. Counts cells reached by flood fill from the spawn cell. */
    private static int reachablePercent(Layout L, int spawnCell) {
        int S = BackroomsGenerator.SIZE, P = BackroomsGenerator.PITCH, C = BackroomsGenerator.CELLS;
        boolean[][] seen = new boolean[S][S];
        int s = spawnCell * P + 2;
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{s, s});
        seen[s][s] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0], z = c[1] + d[1];
                if (x < 0 || z < 0 || x >= S || z >= S || seen[x][z] || L.airTop[x][z] < 2) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        int open = 0, reached = 0;
        for (int i = 0; i < C; i++)
            for (int j = 0; j < C; j++) {
                boolean any = false, anyOpen = false;
                for (int a = 1; a <= 4; a++)
                    for (int b = 1; b <= 4; b++) {
                        int x = i * P + a, z = j * P + b;
                        if (L.airTop[x][z] >= 2) anyOpen = true;
                        if (seen[x][z]) any = true;
                    }
                if (!anyOpen) continue;
                final int ci = i, cj = j;
                boolean sealedRoom = L.rooms.stream().anyMatch(rm ->
                        rm.style() == BackroomsGenerator.Style.ROOM_IN_ROOM
                                && ci >= rm.i0() && ci <= rm.i1() && cj >= rm.j0() && cj <= rm.j1());
                if (sealedRoom && !any) continue;
                open++;
                if (any) reached++;
            }
        return 100 * reached / Math.max(1, open);
    }
}
