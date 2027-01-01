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
        net.lal.backrooms.BackroomsGenerator.legacyPlanner = true;   // these check the alpha Level 0 layout
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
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
            server.runCommand("execute in backrooms:level0 run setblock 300 -61 300 barrier keep");
            server.runCommand("execute in backrooms:level0 run tp @p 300.5 -60 300.5 0 0");
            ctx.waitTicks(20);
            Layout d = server.computeOnServer(s -> BackroomsGenerator.generate(
                    L0(s), new BlockPos(300, -60, 300), RandomSource.create(), true));
            check(d.tileX == 1 && d.tileZ == 1 && d.connected.size() == 2, "D: connected " + d.connected);
            System.out.println("[backrooms-test] boundary openings: A|B=" + b.boundaryOpenings
                    + " B|C=" + c.boundaryOpenings + " (A|D + C|D)=" + d.boundaryOpenings);

            int tiles = server.computeOnServer(s -> BackroomsTiles.get(L0(s)).count());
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
                var level = L0(s);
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
            java.util.Map<String, String> bareTops = new java.util.concurrent.ConcurrentHashMap<>();
            int[] crown = server.computeOnServer(s -> {
                var level = L0(s);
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
                            if (BackroomsMod.isWallpaper(level.getBlockState(q.above(2)))) ceiling = false;      // (a lamp set in a wall, as over the pools)
                            if (BackroomsMod.CROWNS.contains(st.getBlock())
                                    || (st.getBlock() instanceof net.lal.backrooms.DoorFrameBlock && st.getValue(net.lal.backrooms.DoorFrameBlock.TRIM) == net.lal.backrooms.DoorFrameBlock.Trim.CROWN)) crowns++;
                            else if (ceiling) { missing++; bareTops.merge(st.getBlock() + " with " + level.getBlockState(q.below()).getBlock() + " under it", q.toShortString(), (u, v) -> u.length() < 60 ? u + "; " + v : u); }
                        }
                return new int[]{crowns, missing};
            });
            System.out.println("[backrooms-test] section A crown molding: " + crown[0] + " blocks, " + crown[1] + " wall tops without it");
            check(crown[0] > 2000, "barely any crown molding");
            check(crown[1] == 0, crown[1] + " wall tops under the ceiling have no crown molding: " + bareTops);

            // doorways: framed, mostly 1 wide and 2-3 high; bigger openings are rare
            int[] doors = server.computeOnServer(s -> {
                var level = L0(s);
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

            // round arches: some hallway doorways and the rare wide openings
            int arches = server.computeOnServer(s -> {
                int n = 0;
                for (Layout lay : new Layout[]{a, b, c, d})
                    for (int[] e : lay.arches)
                        if (BackroomsMod.isArch(L0(s).getBlockState(lay.origin.offset(e[0], e[1], e[2])))) n++;
                return n;
            });
            System.out.println("[backrooms-test] round-arch pieces built in the four sections: " + arches);
            check(arches >= 2, "no round arches built");

            // light switches beside doorways and the odd thermostat, at their own heights, all on walls
            int[] fx = server.computeOnServer(s -> {
                var level = L0(s);
                int sw = 0, th = 0, loose = 0, wired = 0;
                for (int x = a.origin.getX() - 1; x <= a.origin.getX() + T + 1; x++)
                    for (int z = a.origin.getZ() - 1; z <= a.origin.getZ() + T + 1; z++) {
                        BlockPos q = new BlockPos(x, FLOOR + 2, z);
                        BlockState st = level.getBlockState(q);
                        if (st.is(BackroomsMod.LIGHT_SWITCH)) { sw++; if (st.getValue(net.lal.backrooms.LightSwitchBlock.WIRED)) wired++; }
                        else if (st.is(BackroomsMod.THERMOSTAT)) th++;
                        else continue;
                        if (!st.canSurvive(level, q)) loose++;
                    }
                return new int[]{sw, th, loose, wired};
            });
            System.out.println("[backrooms-test] section A fixtures: " + fx[0] + " light switches, " + fx[1] + " thermostats (" + fx[2] + " not on a wall)");
            check(fx[0] >= 20 && fx[0] <= 380 /* 262 to 302 seen, by the layout */, "light switch count off: " + fx[0]);
            check(fx[1] >= 1 && fx[1] <= 40, "thermostat count off: " + fx[1]);
            check(fx[2] == 0, fx[2] + " switches/thermostats not on a wall");
            System.out.println("[backrooms-test] light switches wired to the lights: " + fx[3] + " of " + fx[0]);
            check(fx[3] > 0 && fx[3] * 100 <= fx[0] * 25, "wrong share of working switches: " + fx[3] + " of " + fx[0]);

            // flip a real switch: the room goes dark and stays dark, then comes back
            BlockPos lightSwitch = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(a.spawn.offset(-80, 1, -80), a.spawn.offset(80, 1, 80))) {
                    BlockPos at = new BlockPos(q.getX(), FLOOR + 2, q.getZ());
                    if (L0(s).getBlockState(at).is(BackroomsMod.LIGHT_SWITCH)) {
                        int lights = 0;
                        for (BlockPos l : BlockPos.betweenClosed(at.offset(-7, 0, -7), at.offset(7, 13, 7)))
                            if (net.lal.backrooms.LightPanelBlock.isSwitchable(L0(s).getBlockState(l))) lights++;
                        if (lights >= 2) return at.immutable();
                    }
                }
                return null;
            });
            check(lightSwitch != null, "no light switch with lights around it");
            java.util.function.Function<net.minecraft.server.MinecraftServer, int[]> litCount = s -> {
                int lit = 0, total = 0;
                for (BlockPos l : BlockPos.betweenClosed(lightSwitch.offset(-7, 0, -7), lightSwitch.offset(7, 13, 7))) {
                    BlockState st = L0(s).getBlockState(l);
                    if (!net.lal.backrooms.LightPanelBlock.isSwitchable(st)) continue;
                    total++;
                    if (st.getValue(net.lal.backrooms.LightPanelBlock.LIT)) lit++;
                }
                return new int[]{lit, total};
            };
            java.util.function.Consumer<net.minecraft.server.MinecraftServer> flip = s -> {
                var level = L0(s);
                level.getBlockState(lightSwitch).useWithoutItem(level, s.getPlayerList().getPlayers().getFirst(),
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(lightSwitch), Direction.UP, lightSwitch, false));
            };
            int[] before = server.computeOnServer(litCount::apply);
            // first as a dud: it flips, the lights don't care
            server.runOnServer(s -> L0(s).setBlock(lightSwitch, L0(s).getBlockState(lightSwitch)
                    .setValue(net.lal.backrooms.LightSwitchBlock.WIRED, false).setValue(net.lal.backrooms.LightSwitchBlock.ON, true), 3));
            server.runOnServer(flip::accept);
            ctx.waitTicks(5);
            int[] dud = server.computeOnServer(litCount::apply);
            boolean dudFlipped = !server.computeOnServer(s -> L0(s).getBlockState(lightSwitch).getValue(net.lal.backrooms.LightSwitchBlock.ON));
            System.out.println("[backrooms-test] unwired switch: flipped " + dudFlipped + ", lights lit " + before[0] + " -> " + dud[0]);
            check(dudFlipped && dud[0] >= before[0] - 1, "an unwired switch changed the lights");
            // then wired
            server.runOnServer(s -> L0(s).setBlock(lightSwitch, L0(s).getBlockState(lightSwitch)
                    .setValue(net.lal.backrooms.LightSwitchBlock.WIRED, true).setValue(net.lal.backrooms.LightSwitchBlock.ON, true), 3));
            server.runOnServer(flip::accept);
            ctx.waitTicks(200);                                  // long enough for any flicker or restore tick to have fired
            int[] off = server.computeOnServer(litCount::apply);
            server.runOnServer(flip::accept);
            ctx.waitTicks(5);
            int[] on = server.computeOnServer(litCount::apply);
            boolean upAgain = server.computeOnServer(s -> L0(s).getBlockState(lightSwitch).getValue(net.lal.backrooms.LightSwitchBlock.ON));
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
                    if (!L0(s).getBlockState(at).is(BackroomsMod.WALL_OUTLET)) continue;
                    Direction f = L0(s).getBlockState(at).getValue(net.lal.backrooms.OutletBlock.FACING);
                    BlockPos stand = at.relative(f, 2);
                    if (!L0(s).getBlockState(stand).isAir() || !L0(s).getBlockState(at.relative(f)).isAir()) continue;
                    if (best == null || at.distManhattan(a.spawn) < best.distManhattan(a.spawn)) best = at.immutable();
                }
                return best;
            });
            if (outlet != null) {
                Direction f = server.computeOnServer(s -> L0(s).getBlockState(outlet).getValue(net.lal.backrooms.OutletBlock.FACING));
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
                    BlockState st = L0(s).getBlockState(at);
                    if (!(st.getBlock() instanceof net.lal.backrooms.DoorFrameBlock) || st.getValue(net.lal.backrooms.DoorFrameBlock.PART) != net.lal.backrooms.DoorFrameBlock.Part.HEAD) continue;
                    Direction across = st.getValue(net.lal.backrooms.DoorFrameBlock.FACING).getClockWise();
                    boolean clear = true;
                    for (int k = 1; k <= 3; k++) clear &= L0(s).getBlockState(at.relative(across, k).below(2)).isAir()
                            && L0(s).getBlockState(at.relative(across, k).below(3)).isAir();
                    if (!clear) continue;
                    if (best == null || at.distManhattan(a.spawn) < best.distManhattan(a.spawn)) best = at.immutable();
                }
                return best;
            });
            if (head != null) {
                Direction across = server.computeOnServer(s -> L0(s).getBlockState(head).getValue(net.lal.backrooms.DoorFrameBlock.FACING).getClockWise());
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
                        BlockState st = L0(s).getBlockState(at);
                        if (!st.is(fixture)) continue;
                        BlockPos stand = at.relative(st.getValue(net.lal.backrooms.WallFixtureBlock.FACING), 2).below();
                        if (!L0(s).getBlockState(stand).isAir() || !L0(s).getBlockState(stand.above()).isAir()) continue;
                        if (best == null || at.distManhattan(a.spawn) < best.distManhattan(a.spawn)) best = at.immutable();
                    }
                    return best;
                });
                if (fpos == null) continue;
                Direction f = server.computeOnServer(s -> L0(s).getBlockState(fpos).getValue(net.lal.backrooms.WallFixtureBlock.FACING));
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
            shoot(ctx, sp, server, "46_section_d_start", d.spawn.getX() + 0.5, fy, d.spawn.getZ() + 0.5, 180, 4);
            // one view into each kind of district, from inside its corner looking across it
            java.util.Set<BackroomsGenerator.Kind> shot = java.util.EnumSet.noneOf(BackroomsGenerator.Kind.class);
            int n = 60;
            for (Layout lay : new Layout[]{d, a, b, c})
                for (var dist : lay.districts) {
                    if (shot.contains(dist.kind())) continue;
                    int[] spot = null;
                    for (int q = 1; q < 6 && spot == null; q++)
                        for (int x = dist.x0(); x <= dist.x0() + q && spot == null; x++)
                            for (int z = dist.z0(); z <= dist.z0() + q && spot == null; z++)
                                if (lay.airTop[x][z] >= 2 && lay.airTop[x][z] == lay.ceil[x][z]) spot = new int[]{x, z};
                    if (spot == null) continue;
                    shot.add(dist.kind());
                    float pitch = dist.height() >= BackroomsGenerator.HIGH ? -18 : 6;
                    shoot(ctx, sp, server, (n++) + "_district_" + dist.kind().name().toLowerCase(),
                            lay.origin.getX() + spot[0] + 0.5, fy, lay.origin.getZ() + spot[1] + 0.5, -45, pitch);
                }
            // ---- the arch set: a demo wall in daylight, chevron paper on the left and pool tile on the right
            {
                int ax = a.origin.getX() + 60, ay = FLOOR + 60, az = a.origin.getZ() + 60;
                server.runOnServer(s -> {
                    var level = L0(s);
                    for (int k = 0; k < 2; k++) {
                        var mat = k == 0 ? BackroomsMod.LEVEL0_WALLPAPER : BackroomsMod.POOL_TILE;
                        int x0 = ax + k * 17;
                        for (int x = x0 - 1; x < x0 + 17; x++)                      // floor in front, to stand on
                            for (int z = az - 3; z <= az + 16; z++)
                                level.setBlock(new BlockPos(x, ay - 1, z), BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 3);
                        for (int x = x0; x < x0 + 16; x++) {
                            for (int y = ay; y < ay + 5; y++) level.setBlock(new BlockPos(x, y, az), mat.defaultBlockState(), 3);
                        }
                        java.util.function.BiConsumer<int[], net.minecraft.world.level.block.state.BlockState> put = (q, st) -> level.setBlock(new BlockPos(q[0], q[1], az), st, 3);
                        java.util.function.BiFunction<net.lal.backrooms.ArchBlock.Shape, Direction, net.minecraft.world.level.block.state.BlockState> piece =
                                (sh, f) -> BackroomsMod.arch(mat, sh).defaultBlockState().setValue(net.lal.backrooms.ArchBlock.FACING, f);
                        var air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
                        // 1 wide, 2 high, round top
                        put.accept(new int[]{x0 + 2, ay}, air); put.accept(new int[]{x0 + 2, ay + 1}, air);
                        put.accept(new int[]{x0 + 2, ay + 2}, piece.apply(net.lal.backrooms.ArchBlock.Shape.ROUND, Direction.EAST));
                        // 2 wide, 3 high
                        for (int y = 0; y < 3; y++) { put.accept(new int[]{x0 + 5, ay + y}, air); put.accept(new int[]{x0 + 6, ay + y}, air); }
                        put.accept(new int[]{x0 + 5, ay + 3}, piece.apply(net.lal.backrooms.ArchBlock.Shape.CORNER, Direction.EAST));
                        put.accept(new int[]{x0 + 6, ay + 3}, piece.apply(net.lal.backrooms.ArchBlock.Shape.CORNER, Direction.WEST));
                        // 4 wide
                        for (int y = 0; y < 2; y++) { put.accept(new int[]{x0 + 9, ay + y}, air); put.accept(new int[]{x0 + 12, ay + y}, air); }
                        for (int y = 0; y < 3; y++) { put.accept(new int[]{x0 + 10, ay + y}, air); put.accept(new int[]{x0 + 11, ay + y}, air); }
                        put.accept(new int[]{x0 + 9, ay + 2}, piece.apply(net.lal.backrooms.ArchBlock.Shape.BASE, Direction.EAST));
                        put.accept(new int[]{x0 + 9, ay + 3}, piece.apply(net.lal.backrooms.ArchBlock.Shape.HAUNCH, Direction.EAST));
                        put.accept(new int[]{x0 + 10, ay + 3}, piece.apply(net.lal.backrooms.ArchBlock.Shape.TOP, Direction.EAST));
                        put.accept(new int[]{x0 + 11, ay + 3}, piece.apply(net.lal.backrooms.ArchBlock.Shape.TOP, Direction.WEST));
                        put.accept(new int[]{x0 + 12, ay + 2}, piece.apply(net.lal.backrooms.ArchBlock.Shape.BASE, Direction.WEST));
                        put.accept(new int[]{x0 + 12, ay + 3}, piece.apply(net.lal.backrooms.ArchBlock.Shape.HAUNCH, Direction.WEST));
                    }
                    // a hitbox check: the middle of a 1-wide round arch is open, its corners are solid
                    var st = level.getBlockState(new BlockPos(ax + 2, ay + 2, az));
                    var shape = st.getShape(level, new BlockPos(ax + 2, ay + 2, az));
                    check(!shape.bounds().contains(0.5, 0.05, 0.5) || shape.toAabbs().stream().noneMatch(bb -> bb.contains(0.5, 0.05, 0.5)), "round arch is solid in the middle");
                    check(shape.toAabbs().stream().anyMatch(bb -> bb.contains(0.05, 0.95, 0.5)), "round arch is hollow at the top corner");
                });
                // the fittings, mounted on the solid end of each demo wall (facing the camera side, +z)
                server.runOnServer(s -> {
                    var level = L0(s);
                    java.util.function.BiConsumer<BlockPos, net.minecraft.world.level.block.state.BlockState> put = (q, st) -> level.setBlock(q, st, 3);
                    Direction out = Direction.SOUTH;
                    put.accept(new BlockPos(ax + 14, ay, az + 1), BackroomsMod.WALL_OUTLET.defaultBlockState().setValue(net.lal.backrooms.WallFixtureBlock.FACING, out));
                    put.accept(new BlockPos(ax + 13, ay + 1, az + 1), BackroomsMod.LIGHT_SWITCH.defaultBlockState().setValue(net.lal.backrooms.WallFixtureBlock.FACING, out));
                    put.accept(new BlockPos(ax + 14, ay + 1, az + 1), BackroomsMod.THERMOSTAT.defaultBlockState().setValue(net.lal.backrooms.WallFixtureBlock.FACING, out));
                    put.accept(new BlockPos(ax + 15, ay + 1, az + 1), BackroomsMod.THERMOSTAT.defaultBlockState().setValue(net.lal.backrooms.WallFixtureBlock.FACING, out)
                            .setValue(net.lal.backrooms.ThermostatBlock.MOMO, true));
                    put.accept(new BlockPos(ax + 17 + 13, ay + 1, az + 1), BackroomsMod.POOL_BUTTON.defaultBlockState().setValue(net.lal.backrooms.WallFixtureBlock.FACING, out));
                    put.accept(new BlockPos(ax + 17 + 14, ay + 1, az + 1), BackroomsMod.POOL_THERMOSTAT.defaultBlockState().setValue(net.lal.backrooms.WallFixtureBlock.FACING, out));
                    put.accept(new BlockPos(ax + 17 + 14, ay - 1, az + 2), BackroomsMod.POOL_DRAIN.defaultBlockState());
                });
                server.runCommand("time set noon");
                server.runCommand("gamemode creative @a");
                shootAt(ctx, sp, server, "58b_fixtures_level0", ax + 12.6, ay, az + 2.7, new net.minecraft.world.phys.Vec3(ax + 14.4, ay + 1.25, az + 1));
                shootAt(ctx, sp, server, "58c_fixtures_level0_low", ax + 13.2, ay, az + 2.2, new net.minecraft.world.phys.Vec3(ax + 14.5, ay + 0.4, az + 1));
                shootAt(ctx, sp, server, "58d_fixtures_pool", ax + 17 + 12.4, ay, az + 2.8, new net.minecraft.world.phys.Vec3(ax + 17 + 14.0, ay + 0.9, az + 1.4));
                shoot(ctx, sp, server, "58_arch_set", ax + 16.5, ay, az + 14.5, 180, -4);
                shoot(ctx, sp, server, "59_arch_set_close", ax + 11.0, ay, az + 5.5, 180, -10);
                server.runCommand("gamemode survival @a");
            }

            // ---- the pitfalls: a section built high up (so there is room to fall), forced to have them
            BackroomsGenerator.forcePitfalls = true;
            Layout pf;
            try {
                pf = server.computeOnServer(s -> BackroomsGenerator.generate(L0(s), new BlockPos(2100, 60, 2100), RandomSource.create(), false));
            } finally {
                BackroomsGenerator.forcePitfalls = false;
            }
            int[] pitInfo = server.computeOnServer(s -> {
                var level = L0(s);
                int holes = 0, bad = 0, py = pf.origin.getY();
                for (int x = 0; x < BackroomsGenerator.SIZE; x++)
                    for (int z = 0; z < BackroomsGenerator.SIZE; z++) {
                        if (!pf.pit[x][z]) continue;
                        holes++;
                        BlockPos top = pf.origin.offset(x, 0, z);
                        boolean ok = level.getBlockState(top).isAir()
                                && level.getBlockState(top.below(BackroomsGenerator.PIT_DEPTH)).isAir()
                                && level.getBlockState(top.below(BackroomsGenerator.PIT_DEPTH + 1)).is(BackroomsMod.PITFALL_WALL);
                        // every hole has floor (or another hole) all round it at the top
                        for (Direction dir : Direction.Plane.HORIZONTAL) {
                            BlockPos nb = top.relative(dir);
                            int nx = x + dir.getStepX(), nz = z + dir.getStepZ();
                            boolean neighbourPit = nx >= 0 && nz >= 0 && nx < BackroomsGenerator.SIZE && nz < BackroomsGenerator.SIZE && pf.pit[nx][nz];
                            ok &= neighbourPit || level.getBlockState(nb).is(BackroomsMod.LEVEL0_CARPET);
                        }
                        if (!ok) bad++;
                    }
                return new int[]{holes, bad, py};
            });
            System.out.println("[backrooms-test] pitfalls: " + pitInfo[0] + " holes, each a " + BackroomsGenerator.PIT_DEPTH
                    + "-block drop onto concrete with floor all round (" + pitInfo[1] + " not)");
            check(pitInfo[0] >= 10, "the forced Pitfalls district has only " + pitInfo[0] + " holes");
            check(pitInfo[1] == 0, pitInfo[1] + " pitfalls are not proper holes");
            BlockPos hole = server.computeOnServer(s -> {
                for (int x = 2; x < BackroomsGenerator.SIZE - 2; x++)
                    for (int z = 2; z < BackroomsGenerator.SIZE - 2; z++)
                        if (pf.pit[x][z] && pf.airTop[x - 2][z] >= 3 && !pf.pit[x - 2][z] && !pf.pit[x - 1][z] && pf.airTop[x - 1][z] >= 3)
                            return pf.origin.offset(x, 0, z);
                return null;
            });
            if (hole != null) {
                server.runCommand("gamemode creative @a");
                shoot(ctx, sp, server, "55_pitfalls", hole.getX() - 2 + 0.5, pitInfo[2] + 1, hole.getZ() + 0.5, -90, 50);
                shoot(ctx, sp, server, "56_pitfalls_corridor", hole.getX() - 2 + 0.5, pitInfo[2] + 1, hole.getZ() + 0.5, -90, 18);
                server.runCommand("gamemode survival @a");
            }
            // ---- another floor: a section forced to have a staircase, built where there's room both ways
            BackroomsGenerator.forceStairs = true;
            Layout st;
            try {
                st = server.computeOnServer(s -> BackroomsGenerator.generate(L0(s), new BlockPos(2500, 40, 2500), RandomSource.create(), false));
            } finally {
                BackroomsGenerator.forceStairs = false;
            }
            check(st.staircase != null && st.otherFloor != null, "no staircase was built");
            int[] sc = st.staircase;
            Direction sdir = Direction.values()[sc[2]], sside = sdir.getClockWise();
            int lowY = sc[3];
            Layout lowL = lowY == st.origin.getY() ? st : st.otherFloor;
            java.util.function.BiFunction<Integer, Integer, BlockPos> scol = (k, q) -> lowL.origin.offset(sc[0] + sdir.getStepX() * k + sside.getStepX() * q, 0, sc[1] + sdir.getStepZ() * k + sside.getStepZ() * q).atY(0);
            int[] stairInfo = server.computeOnServer(s -> {
                var level = L0(s);
                int steps = 0, clear = 0;
                for (int k = 1; k <= BackroomsGenerator.STAIR_LEN; k++)
                    for (int q = 0; q <= 1; q++) {
                        BlockPos p = scol.apply(k, q).atY(lowY + BackroomsGenerator.stairH(k));
                        if (level.getBlockState(p).is(BackroomsMod.LEVEL0_CARPET_STAIRS)) steps++;
                        if (level.getBlockState(p.above()).isAir() && level.getBlockState(p.above(2)).isAir()) clear++;
                    }
                BlockPos exit = scol.apply(BackroomsGenerator.STAIR_LEN + 1, 0).atY(lowY + BackroomsGenerator.FLOOR_GAP);
                boolean out = level.getBlockState(exit).is(BackroomsMod.LEVEL0_CARPET) && level.getBlockState(exit.above()).isAir()
                        && level.getBlockState(exit.above(2)).isAir();
                BlockPos foot = scol.apply(-1, 0).atY(lowY);
                boolean in = level.getBlockState(foot).is(BackroomsMod.LEVEL0_CARPET) && level.getBlockState(foot.above()).isAir();
                int floors = net.lal.backrooms.BackroomsTiles.get(level).floors(st.tileX, st.tileZ).size();
                return new int[]{steps, clear, out ? 1 : 0, in ? 1 : 0, floors};
            });
            System.out.println("[backrooms-test] staircase " + (lowY == st.origin.getY() ? "up" : "down") + ": " + stairInfo[0] + " steps (" + stairInfo[1]
                    + " with headroom), foot on carpet " + (stairInfo[3] == 1) + ", comes out on the other floor's carpet " + (stairInfo[2] == 1)
                    + "; floors in this square: " + stairInfo[4]);
            check(stairInfo[0] == 2 * BackroomsGenerator.FLOOR_GAP && stairInfo[1] == 2 * BackroomsGenerator.STAIR_LEN, "the staircase is broken");
            check(stairInfo[2] == 1 && stairInfo[3] == 1, "the staircase doesn't start and end on a floor");
            check(stairInfo[4] >= 2 + (st.basement != null ? 1 : 0), "the other floor isn't registered");
            int fyLow = lowY + 1;
            BlockPos foot = scol.apply(-2, 0);
            BlockPos topLook = scol.apply(9, 0);
            shootAt(ctx, sp, server, "60_staircase_up", foot.getX() + 1.0, fyLow, foot.getZ() + 0.5 + (sside.getStepZ() * 0.5),
                    new net.minecraft.world.phys.Vec3(topLook.getX() + 1.0, lowY + 9.5, topLook.getZ() + 0.5));
            BlockPos land = scol.apply(BackroomsGenerator.STAIR_LEN + 2, 0), downLook = scol.apply(10, 0);
            shootAt(ctx, sp, server, "61_staircase_down", land.getX() + 0.5, lowY + BackroomsGenerator.FLOOR_GAP + 1, land.getZ() + 0.5,
                    new net.minecraft.world.phys.Vec3(downLook.getX() + 0.5, lowY + 9, downLook.getZ() + 0.5));
            ctx.getInput().pressKey(o -> o.keyToggleGui);
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    /** Places a generator at pos and right-clicks it as the player, like a real use. */
    private static Layout rightClick(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, BlockPos pos) {
        // Level 0's dimension is empty air until it's built: something to stand on meanwhile (the build overwrites it)
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run setblock %d %d %d barrier keep", pos.getX(), pos.getY() - 1, pos.getZ() - 2));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run tp @p %d.5 %d %d.5", pos.getX(), pos.getY(), pos.getZ() - 2));
        ctx.waitTicks(20);
        server.runCommand("execute in backrooms:level0 run setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " backrooms:backrooms_generator");
        ctx.waitTicks(2);
        long t0 = System.nanoTime();
        Layout[] out = new Layout[1];
        server.runOnServer(s -> {
            var level = L0(s);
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
            var level = L0(s);
            for (int k = from + 3; k < to - 3; k++) {
                BlockPos p = alongZ ? new BlockPos(line, FLOOR + 1, k) : new BlockPos(k, FLOOR + 1, line);
                if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()) return p;
            }
            return null;
        });
    }

    private static void shoot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server,
                              String name, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(20);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix()
                .withDestinationDir(Path.of("screenshots")));
    }

    /** A photo from (x, y, z) (feet) looking straight at {@code target}. */
    private static void shootAt(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String name,
                                double x, double y, double z, net.minecraft.world.phys.Vec3 target) {
        double dx = target.x - x, dy = target.y - (y + 1.62), dz = target.z - z;
        shoot(ctx, sp, server, name, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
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
        var level = L0(s);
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
        var level = L0(s);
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

    /** Plan many sections and check every open column is reachable from the spawn. */
    private static void checkLayouts() {
        int seeds = 150, tall = 0, high = 0, hallways = 0, pitSections = 0, pits = 0, mixedPaper = 0, corridors = 0;
        int[] kindCount = new int[BackroomsGenerator.Kind.values().length];
        java.util.Map<String, Integer> themeCount = new java.util.TreeMap<>();
        for (int seed = 0; seed < seeds; seed++) {
            int c = BackroomsGenerator.CELLS / 2;
            Layout L = BackroomsGenerator.plan(RandomSource.create(seed), false, c, c);
            for (var d : L.districts) {
                kindCount[d.kind().ordinal()]++;
                if (d.height() == BackroomsGenerator.HIGH) high++;
            }
            long halls = L.districts.stream().filter(d -> d.kind() == BackroomsGenerator.Kind.TALL_HALL).count();
            check(halls >= 1, "seed " + seed + ": no 12-high hall");
            tall += halls;
            hallways += L.hallways.size();
            boolean anyPit = false;
            for (boolean[] row : L.pit) for (boolean v : row) if (v) { pits++; anyPit = true; }
            if (anyPit) pitSections++;
            java.util.Set<Integer> papers = new java.util.HashSet<>();
            for (var d : L.districts) papers.add(d.paper());
            if (papers.size() > 1) mixedPaper++;
            long halls2 = L.districts.stream().filter(d -> d.kind() == BackroomsGenerator.Kind.HALLWAY).count();
            check(halls2 >= 3, "seed " + seed + ": only " + halls2 + " hallways");
            corridors += halls2;
            themeCount.merge(L.theme.name(), 1, Integer::sum);
            int pct = reachablePercent(L, c * BackroomsGenerator.PITCH + 2);
            if (pct < 100) throw new AssertionError("seed " + seed + ": only " + pct + "% of open floor reachable");
            if (seed < 3) writePlan(L, Path.of("screenshots", "38_plan_seed" + seed + ".png"));
        }
        StringBuilder sb = new StringBuilder();
        for (var k : BackroomsGenerator.Kind.values())
            sb.append(k.name().toLowerCase()).append('=').append(kindCount[k.ordinal()]).append(' ');
        check(pitSections >= 3 && pitSections <= 25, "pitfalls not rare-but-present: " + pitSections + " of " + seeds);
        check(mixedPaper >= seeds / 5, "themes don't vary within sections: only " + mixedPaper + " mixed");
        System.out.println("[backrooms-test] " + seeds + " layouts (201x201): all open floor reachable in every one; 12-high halls: "
                + tall + " (every section has at least one); 7-high districts: " + high + "; long hallways: " + hallways
                + "; hallways (corridor districts): " + corridors + "; sections with more than one wallpaper: " + mixedPaper
                + "; sections with pitfalls: " + pitSections + " (" + pits + " holes in all)"
                + "; districts by kind: " + sb.toString().trim() + "; sections by theme: " + themeCount);
    }

    /** Walkable = at least 2 air above the floor. Percent of walkable columns reached by flood fill from the spawn. */
    private static int reachablePercent(Layout L, int s) {
        int S = BackroomsGenerator.SIZE;
        boolean[][] seen = new boolean[S][S];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{s, s});
        seen[s][s] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0], z = c[1] + d[1];
                if (x < 0 || z < 0 || x >= S || z >= S || seen[x][z] || L.airTop[x][z] < 2 || L.pit[x][z]) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        int open = 0, reached = 0;
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++)
                if (L.airTop[x][z] >= 2 && !L.pit[x][z]) { open++; if (seen[x][z]) reached++; }
        if (reached < open)
            for (int x = 0; x < S; x++)
                for (int z = 0; z < S; z++)
                    if (L.airTop[x][z] >= 2 && !seen[x][z]) {
                        StringBuilder sb = new StringBuilder("[backrooms-test] unreached column " + x + "," + z + ":");
                        for (int dz = -2; dz <= 2; dz++) {
                            sb.append("\n   ");
                            for (int dx = -2; dx <= 2; dx++) {
                                int xx = x + dx, zz = z + dz;
                                sb.append(xx < 0 || zz < 0 || xx >= S || zz >= S ? "  .  " : String.format(" %2d/%-2d", L.airTop[xx][zz], L.ceil[xx][zz]));
                            }
                        }
                        for (var d : L.districts) if (d.contains(x, z)) sb.append("\n   in ").append(d);
                        System.out.println(sb);
                        x = S;
                        break;
                    }
        return (int) (100L * reached / Math.max(1, open));
    }

    /** A top-down picture of a planned section: walls dark, floor by district kind, doorways orange, lights white. */
    private static void writePlan(Layout L, Path file) {
        int S = BackroomsGenerator.SIZE, k = 3;
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(S * k, S * k, java.awt.image.BufferedImage.TYPE_INT_RGB);
        int[] tint = {0xd9c56a, 0xcdbf7c, 0xd7c98e, 0xc9b968, 0xe2d48c, 0xc4b46a, 0xe8da9a, 0xa9c4d8, 0xf0e2a0, 0x8f8360, 0xb8d0a0, 0xd8b0c8, 0xc0e0f0, 0xe0a070};
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int rgb;
                if (L.airTop[x][z] == 0) rgb = 0x3b3326;
                else if (L.airTop[x][z] < L.ceil[x][z]) rgb = 0xe08a2c;
                else {
                    rgb = 0xd9c56a;
                    for (var d : L.districts) if (d.contains(x, z)) { rgb = tint[d.kind().ordinal()]; if (d.height() == BackroomsGenerator.LOW) rgb = 0x9a8a4a; }
                }
                if (L.light[x][z] > 0) rgb = 0xffffff;
                if (L.pit[x][z]) rgb = 0x000000;
                for (int a = 0; a < k; a++) for (int b = 0; b < k; b++) img.setRGB(x * k + a, z * k + b, rgb);
            }
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            javax.imageio.ImageIO.write(img, "png", file.toFile());
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static net.minecraft.server.level.ServerLevel L0(net.minecraft.server.MinecraftServer s) {
        return s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
    }
}
