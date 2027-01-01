package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.PoolroomsGenerator;
import net.lal.backrooms.PoolroomsGenerator.Plan;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.bacteria.BacteriaEntities;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.bacteria.BacteriaSpawner;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Poolrooms Generator (real right-click on a backrooms floor: hole, spiral stair,
 * pools of several depths, dark poolrooms, lamps, everything reachable) and The Bacteria
 * (spawns hidden in Level 0 only, never in the poolrooms; reaches and hurts the player).
 */
public class PoolroomsClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 80;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.mind.Deception.legacy = true;          // her old, predictable answers: these check her basics
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.BackroomsGenerator.legacyPlanner = true;   // these check the alpha Level 0 layout
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Basement.never = true;                 // poolrooms go where a basement would
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty normal");

            // a backrooms section to put it in
            // high enough above the bottom of the world for the poolrooms underneath
            BlockPos gen = new BlockPos(300, 0, 100);
            tp(ctx, server, 300.5, 0, 102.5, 180, 0);
            net.lal.backrooms.Level0Basement.never = true;                  // nothing under the section (the pool needs the room)
            BackroomsGenerator.noStairs = true;
            BackroomsGenerator.Layout L = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(), false));
            net.lal.backrooms.Level0Basement.never = false;
            BackroomsGenerator.noStairs = false;
            int floor = L.origin.getY();

            // too close to the bottom of the world it refuses
            BackroomsGenerator.Layout low = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), new BlockPos(700, -60, 100), RandomSource.create(), false));
            check(!server.computeOnServer(s -> PoolroomsGenerator.roomBelow(s.overworld(), low.origin.getY())), "no room check");
            check(server.computeOnServer(s -> PoolroomsGenerator.generate(s.overworld(), low.spawn, RandomSource.create())) == null,
                    "built poolrooms through the bottom of the world");

            // no pool of the white level opens into a cavern of the dark one, whatever the layout
            int leaky = 0, blocks = 0, kept = 0;
            for (int k = 0; k < 300; k++) {
                Plan p = PoolroomsGenerator.plan(RandomSource.create(1000 + k), 64, true);
                int n = PoolroomsGenerator.leaks(p);
                if (p.kept > 0) kept++;
                if (n > 0) leaky++;
                blocks += n;
            }
            System.out.println("[pool-test] pools open to the dark level: " + leaky + " of 300 layouts, " + blocks + " columns; " + kept + " layouts had a pool floor kept above a cavern");
            check(leaky == 0, "pools leak into the dark level in " + leaky + " of 300 layouts");

            // off the backrooms floor it refuses
            Plan none = server.computeOnServer(s -> PoolroomsGenerator.generate(s.overworld(), new BlockPos(900, -60, 900), RandomSource.create()));
            check(none == null, "built poolrooms outside the backrooms");

            // the real thing: place it on the backrooms floor and right-click it
            BlockPos at = L.spawn;
            server.runCommand("setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " backrooms:poolrooms_generator");
            ctx.waitTicks(2);
            long t0 = System.nanoTime();
            server.runOnServer(s -> {
                var level = s.overworld();
                var st = level.getBlockState(at);
                check(st.is(BackroomsMod.POOLROOMS_GENERATOR), "generator not placed");
                st.useWithoutItem(level, player(s), new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            });
            long ms = (System.nanoTime() - t0) / 1_000_000;
            ctx.waitTicks(20);
            int pw = floor - PoolroomsGenerator.DROP;
            lightReport(ctx, server, "20 ticks after building");

            int[] counts = server.computeOnServer(s -> survey(lvl(s), at, pw, floor));
            System.out.printf(Locale.ROOT, "[pool-test] built in %d ms: stairs=%d hole=%s column=%s water=%d darkTile=%d lamps=%d panels=%d deepest=%d%n",
                    ms, counts[0], counts[1] == 1, counts[2] == 1, counts[3], counts[4], counts[5], counts[6], counts[7]);
            check(counts[0] >= 20, "spiral staircase missing");
            check(counts[1] == 1, "no hole in the backrooms floor");
            check(counts[2] == 1, "no column");
            check(counts[3] > 2000, "barely any water");
            check(counts[4] > 50, "no dark poolrooms");
            PoolroomsGenerator.Plan plan = PoolroomsGenerator.lastPlan;
            System.out.printf(Locale.ROOT, "[pool-test] features: %d lap pools, %d cascades, %d moats, %d canals, %d waterfalls; dark level %s: %d caverns, %d stairwells down, %d drains pouring into it%n",
                    plan.lapPools, plan.cascades, plan.moats, plan.canals, plan.waterfalls, plan.darkLevel, plan.darkZones, plan.stairwells, plan.drains);
            check(plan.canals >= 1 && plan.waterfalls >= 1, "missing canals or waterfalls");
            check(plan.cascades + plan.lapPools + plan.moats >= 2, "too few big water features");
            check(plan.darkLevel && plan.darkZones >= 1 && plan.stairwells >= 1, "no dark lower level with a way down");
            int dw = plan.darkWalkway;
            // the dark poolrooms are only down there: no dark tile in the white level's walls
            ctx.waitTicks(80);                                    // let the waterfalls run
            int[] water = server.computeOnServer(s -> {
                int loose = 0, darkFloor = 0, darkUp = 0, falling = 0;
                for (int x = -PoolroomsGenerator.HALF + 1; x < PoolroomsGenerator.HALF; x++)
                    for (int z = -PoolroomsGenerator.HALF + 1; z < PoolroomsGenerator.HALF; z++) {
                        for (int y : new int[]{pw + 1, pw + 2, dw + 1, dw + 2}) {
                            BlockPos q = new BlockPos(at.getX() + x, y, at.getZ() + z);
                            var st = lvl(s).getBlockState(q);
                            if (!st.getFluidState().is(net.minecraft.tags.FluidTags.WATER)) continue;
                            var below = lvl(s).getBlockState(q.below());
                            if (below.isSolidRender()) {                  // water standing on a floor
                                loose++;
                                if (loose <= 3) {
                                    int lx = x + PoolroomsGenerator.HALF, lz = z + PoolroomsGenerator.HALF;
                                    StringBuilder near = new StringBuilder();
                                    for (int[] ft : PoolroomsGenerator.lastPlan.features)
                                        if (Math.abs(ft[1] - lx) + Math.abs(ft[2] - lz) < 16) near.append(" kind").append(ft[0]).append('@').append(ft[1]).append(',').append(ft[2]);
                                    System.out.printf(Locale.ROOT, "[pool-test] water on a floor at local %d,%d (y %d); features near:%s%n", lx, lz, y, near);
                                }
                            }
                            if (!st.getFluidState().isSource()) falling++;
                        }
                        BlockPos df = new BlockPos(at.getX() + x, dw, at.getZ() + z);
                        if (lvl(s).getBlockState(df).is(BackroomsMod.DARK_POOL_TILE) && lvl(s).getBlockState(df.above()).isAir()
                                && lvl(s).getBlockState(df.above(2)).isAir()) darkFloor++;
                        for (int y = pw + 1; y <= pw + 4; y++)
                            if (lvl(s).getBlockState(new BlockPos(at.getX() + x, y, at.getZ() + z)).is(BackroomsMod.DARK_POOL_TILE)) darkUp++;
                    }
                return new int[]{loose, darkFloor, darkUp, falling};
            });
            System.out.printf(Locale.ROOT, "[pool-test] water: %d blocks standing on a floor (cascade lips allow %d), %d flowing; dark level floor %d columns; dark tile in the white level's walls: %d%n",
                    water[0], 2 * plan.cascades, water[3], water[1], water[2]);
            check(water[0] <= 2 * plan.cascades, "water is loose on the floor: " + water[0]);
            check(water[1] > 150, "the dark level is barely there: " + water[1]);
            check(water[2] == 0, "dark tile showing in the white poolrooms");
            check(counts[5] + counts[6] > 20, "too few lights");
            check(counts[7] >= 3, "no deep pools");
            int arches = server.computeOnServer(s -> {
                int n = 0;
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-PoolroomsGenerator.HALF, -PoolroomsGenerator.DROP - 2, -PoolroomsGenerator.HALF),
                        at.offset(PoolroomsGenerator.HALF, 0, PoolroomsGenerator.HALF)))
                    if (BackroomsMod.isArch(lvl(s).getBlockState(q))) n++;
                return n;
            });
            System.out.printf(Locale.ROOT, "[pool-test] round-arch pieces: %d%n", arches);
            check(arches >= 6, "barely any round arches in the poolrooms: " + arches);
            // the poolrooms' own fittings
            java.util.List<BlockPos> buttons = new java.util.ArrayList<>();
            int[] fit = server.computeOnServer(s -> {
                int bt = 0, th = 0, dr = 0;
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-PoolroomsGenerator.HALF, -PoolroomsGenerator.DROP - 10, -PoolroomsGenerator.HALF),
                        at.offset(PoolroomsGenerator.HALF, -2, PoolroomsGenerator.HALF))) {
                    var st = lvl(s).getBlockState(q);
                    if (st.is(BackroomsMod.POOL_BUTTON)) { bt++; if (buttons.size() < 20) buttons.add(q.immutable()); }
                    else if (st.is(BackroomsMod.POOL_THERMOSTAT)) th++;
                    else if (st.is(BackroomsMod.POOL_DRAIN)) dr++;
                }
                return new int[]{bt, th, dr};
            });
            System.out.printf(Locale.ROOT, "[pool-test] fittings: %d jet buttons, %d pool thermostats, %d drains%n", fit[0], fit[1], fit[2]);
            int[] lights = server.computeOnServer(s -> {
                int strip = 0, floorL = 0, under = 0, globe = 0, panel = 0;
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-PoolroomsGenerator.HALF, -PoolroomsGenerator.DROP - 2, -PoolroomsGenerator.HALF),
                        at.offset(PoolroomsGenerator.HALF, -2, PoolroomsGenerator.HALF))) {
                    var st = lvl(s).getBlockState(q);
                    if (st.is(BackroomsMod.POOL_STRIP_LIGHT)) strip++;
                    else if (st.is(BackroomsMod.POOL_FLOOR_LIGHT)) floorL++;
                    else if (st.is(BackroomsMod.POOL_WALL_LIGHT)) under++;
                    else if (st.is(BackroomsMod.POOL_LAMP)) globe++;
                    else if (st.is(BackroomsMod.POOL_LIGHT)) panel++;
                }
                return new int[]{strip, floorL, under, globe, panel};
            });
            System.out.printf(Locale.ROOT, "[pool-test] lights: %d ceiling strips, %d floor lights, %d underwater lights, %d hanging globes, %d flush panels%n",
                    lights[0], lights[1], lights[2], lights[3], lights[4]);
            check(lights[0] > 20 && lights[1] > 10 && lights[2] > 3 && lights[3] > 5 && lights[4] > 20, "missing a kind of poolrooms light");
            check(fit[0] >= 3, "too few pool buttons: " + fit[0]);
            check(fit[2] >= 1, "no pool drains");
            BlockPos btn = buttons.getFirst();
            server.runOnServer(s -> lvl(s).getBlockState(btn).useWithoutItem(lvl(s), player(s),
                    new BlockHitResult(Vec3.atCenterOf(btn), Direction.UP, btn, false)));
            boolean down = server.computeOnServer(s -> lvl(s).getBlockState(btn).getValue(net.lal.backrooms.PoolButtonBlock.PRESSED));
            ctx.waitTicks(50);
            boolean up = !server.computeOnServer(s -> lvl(s).getBlockState(btn).getValue(net.lal.backrooms.PoolButtonBlock.PRESSED));
            check(down && up, "the pool button didn't press in and spring back");
            System.out.println("[pool-test] pool button: pressed in, sprang back, nothing happened");
            int[] reach = server.computeOnServer(s -> reach(lvl(s), at, pw));
            System.out.printf(Locale.ROOT, "[pool-test] from the foot of the stairs, %d of %d open columns are reachable (%d%%)%n",
                    reach[0], reach[1], 100 * reach[0] / Math.max(1, reach[1]));
            check(reach[0] * 100 >= reach[1] * 90, "much of the poolrooms is cut off");

            // ---- spawning: Level 0 only, never the poolrooms
            server.runCommand("gamemode survival @a");
            tp(ctx, server, at.getX() + 8.5, pw + 1, at.getZ() + 0.5, 90, 0);
            boolean poolIsBackrooms = server.computeOnServer(s -> MomoSpawner.inBackrooms(lvl(s), player(s)));
            ctx.waitTicks(30);
            var ambPool = ctx.computeOnClient(mc -> net.lal.backrooms.client.LevelAmbience.current());
            tp(ctx, server, at.getX() + 0.5, floor + 1, at.getZ() + 12.5, 0, 0);
            boolean floorIsBackrooms = server.computeOnServer(s -> MomoSpawner.inBackrooms(lvl(s), player(s)));
            ctx.waitTicks(30);
            var ambFloor = ctx.computeOnClient(mc -> net.lal.backrooms.client.LevelAmbience.current());
            System.out.println("[pool-test] ambience: in the poolrooms -> " + ambPool + ", on the Level 0 floor -> " + ambFloor);
            check(ambPool == net.lal.backrooms.client.LevelAmbience.Place.POOLROOMS
                    && ambFloor == net.lal.backrooms.client.LevelAmbience.Place.LEVEL0, "ambience picked the wrong level");
            check(!poolIsBackrooms && floorIsBackrooms, "level detection wrong: pool=" + poolIsBackrooms + " backrooms=" + floorIsBackrooms);
            System.out.println("[pool-test] spawn check: Level 0 floor counts, poolrooms do not (Momo and The Bacteria use the same check)");

            // ---- photos of the poolrooms
            hud(ctx, false);
            server.runCommand("gamemode creative @a");
            ctx.waitTicks(600);   // let the light engine catch up with ~1000 new light sources
            int[][] lit = lightReport(ctx, server, "after 600 ticks");
            // what you see must match the server, and the white halls must be lit where you stand
            check(lit[2][0] > 1000 && Math.abs(lit[2][3] - lit[0][3]) <= 5, "the client's light doesn't match the server's: " + lit[2][3] + " vs " + lit[0][3]);
            check(lit[0][3] >= 90 && lit[0][1] * 20 < lit[0][0], "the white poolrooms are too dark: average " + lit[0][3] / 10.0 + ", " + lit[0][1] + " spots at 4 or less");
            check(lit[1][3] >= 15 && lit[1][3] <= 75, "the dark poolrooms should be dim, not black or bright: average " + lit[1][3] / 10.0);
            look(ctx, server, at.getX() + 6.5, floor + 1, at.getZ() + 0.5, Vec3.atCenterOf(at).add(0, -6, 0));
            snap(ctx, sp, "pool_hole_from_backrooms");
            look(ctx, server, at.getX() + 8.5, pw + 1, at.getZ() + 0.5, Vec3.atCenterOf(at).add(0, 5, 0));
            snap(ctx, sp, "pool_spiral_from_below");
            for (int k = 0; k < 3; k++) {
                final long seed = 5 + 7L * k;
                int[] spot = server.computeOnServer(s -> openSpot(lvl(s), at, pw, 20, RandomSource.create(seed), false));
                if (spot == null) break;
                look(ctx, server, spot[0] + 0.5, spot[1], spot[2] + 0.5, new Vec3(spot[0] + 10 * Math.cos(k * 2.1), spot[1] + 2, spot[2] + 10 * Math.sin(k * 2.1)));
                snap(ctx, sp, "pool_hall_" + (k + 1));
            }
            // a round arch, from 4 blocks in front of it
            BlockPos archPos = server.computeOnServer(s -> {
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-40, -PoolroomsGenerator.DROP, -40), at.offset(40, -4, 40))) {
                    var st = lvl(s).getBlockState(q);
                    if (st.getBlock() instanceof net.lal.backrooms.ArchBlock ab && ab.shape == net.lal.backrooms.ArchBlock.Shape.CORNER) {
                        Direction f = st.getValue(net.lal.backrooms.ArchBlock.FACING);
                        BlockPos front = q.relative(f.getClockWise(), 4).below(3);
                        if (lvl(s).getBlockState(front).isAir() && lvl(s).getBlockState(front.above()).isAir() && !lvl(s).getBlockState(front.below()).isAir())
                            return q.immutable();
                    }
                }
                return null;
            });
            if (archPos != null) {
                Direction f = server.computeOnServer(s -> lvl(s).getBlockState(archPos).getValue(net.lal.backrooms.ArchBlock.FACING));
                BlockPos front = archPos.relative(f.getClockWise(), 4).below(3);
                look(ctx, server, front.getX() + 0.5, front.getY(), front.getZ() + 0.5, Vec3.atCenterOf(archPos).add(0, -1, 0));
                ctx.waitTicks(5);
                snap(ctx, sp, "pool_arch");
            }
            {
                BlockPos btn2 = buttons.getFirst();
                Direction f = server.computeOnServer(s -> lvl(s).getBlockState(btn2).getValue(net.lal.backrooms.WallFixtureBlock.FACING));
                BlockPos stand = btn2.below().relative(f, 2);
                look(ctx, server, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, Vec3.atCenterOf(btn2));
                ctx.waitTicks(5);
                snap(ctx, sp, "pool_button");
            }
            // one look at each kind of water feature, from a dry spot nearby
            String[] names = {"waterfall", "cascade", "moat", "lap_pool", "canal", "drain", "stairwell", "pillar_pool", "spiral_foot"};
            java.util.Set<Integer> shot = new java.util.HashSet<>();
            for (int[] f : plan.features) {
                if (!shot.add(f[0])) continue;
                int fx = plan.x0 + f[1], fz = plan.z0 + f[2];
                double ty = f[0] == PoolroomsGenerator.F_WATERFALL ? pw + 3 : f[0] == PoolroomsGenerator.F_STAIRWELL ? pw - 2 : pw + 0.5;
                Vec3 target = new Vec3(fx + 0.5, ty, fz + 0.5);
                int[] spot = server.computeOnServer(s -> {
                    int[] best = null;
                    for (int r = 9; r >= 4 && best == null; r--)        // as far back as still gives a clear view
                        for (int k = 0; k < 24 && best == null; k++) {
                            int x = fx + (int) Math.round(r * Math.cos(k * Math.PI / 12)), z = fz + (int) Math.round(r * Math.sin(k * Math.PI / 12));
                            BlockPos q = new BlockPos(x, pw + 1, z);
                            if (!passable(lvl(s), q) || !passable(lvl(s), q.above()) || !lvl(s).getBlockState(q.below()).isSolidRender()
                                    || lvl(s).getBlockState(q).getFluidState().is(net.minecraft.tags.FluidTags.WATER)) continue;
                            Vec3 eye = new Vec3(x + 0.5, pw + 2.62, z + 0.5);
                            var hit = lvl(s).clip(new net.minecraft.world.level.ClipContext(eye, target, net.minecraft.world.level.ClipContext.Block.VISUAL,
                                    net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
                            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getLocation().distanceTo(target) < 1.5) best = new int[]{x, z};
                        }
                    return best;
                });
                if (spot == null) continue;
                look(ctx, server, spot[0] + 0.5, pw + 1, spot[1] + 0.5, target);
                ctx.waitTicks(10);
                snap(ctx, sp, "pool_" + names[f[0]]);
            }
            int[] darkSpot = server.computeOnServer(s -> openSpot(lvl(s), at, dw, 0, RandomSource.create(3), true));
            if (darkSpot != null) {
                look(ctx, server, darkSpot[0] + 0.5, darkSpot[1], darkSpot[2] + 0.5, new Vec3(darkSpot[0] + 8, darkSpot[1] + 1, darkSpot[2] + 3));
                snap(ctx, sp, "dark_poolrooms");
            }

            // ---- The Bacteria: portrait, then a real hunt in Level 0
            // find a straight, clear 7-block line on the Level 0 floor: the Bacteria at one end, the camera at the other
            int[] line = server.computeOnServer(s -> clearLine(lvl(s), at, floor));
            check(line != null, "no clear sightline for the Bacteria portrait");
            int bx = line[0], bz = line[1], dx = line[2], dz = line[3];
            double cx = bx + 0.5 + dx * 7, cz = bz + 0.5 + dz * 7;
            tp(ctx, server, cx, floor + 1, cz, 0, 0);
            BacteriaEntity still = server.computeOnServer(s -> {
                BacteriaEntity b = BacteriaEntities.BACTERIA.create(lvl(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                b.snapTo(bx + 0.5, floor + 1, bz + 0.5, 0, 0);
                b.setNoAi(true);
                lvl(s).addFreshEntity(b);
                return b;
            });
            check(Math.abs(still.getBbHeight() - 2.9f) < 0.01, "wrong height");
            look(ctx, server, cx, floor + 1, cz, still.position().add(0, 1.8, 0));
            ctx.waitTicks(10);
            snap(ctx, sp, "bacteria_portrait");
            check(Math.abs(server.computeOnServer(s -> still.getMaxHealth()) - BacteriaConfig.get().maxHealth) < 0.01, "wrong health");
            double ax = bx + 0.5 + dx * 4, az = bz + 0.5 + dz * 4;
            look(ctx, server, ax, floor + 1, az, still.position().add(0, 1.6, 0));
            ctx.waitTicks(5);
            snap(ctx, sp, "bacteria_angle");
            server.runOnServer(s -> still.discard());
            hud(ctx, true);

            server.runCommand("gamemode survival @a");
            server.runOnServer(s -> player(s).setHealth(20));
            // ---- line-up: all five kinds side by side in daylight, facing the camera, then close-ups
            {
                int px = at.getX(), py = floor + 40, pz = at.getZ();   // open sky above the test area (loaded chunks)
                Vec3 back = server.computeOnServer(s -> player(s).position());
                server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d backrooms:level0_carpet", px - 16, py, pz - 8, px + 16, py, pz + 16));
                server.runCommand("time set noon");
                hud(ctx, false);
                server.runCommand("gamemode creative @a");
                tp(ctx, server, px + 0.5, py + 1, pz + 13.5, 180, 0);
                ctx.waitTicks(40);
                java.util.List<BacteriaEntity> lineup = new java.util.ArrayList<>();
                for (int i = 0; i < 1; i++) {
                    final int k = i;
                    lineup.add(server.computeOnServer(s -> {
                        BacteriaEntity e = BacteriaEntities.BACTERIA.create(lvl(s), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                        e.snapTo(px + 0.5, py + 1, pz + 0.5, 0, 0);   // yaw 0 faces +z, the camera
                        e.setYHeadRot(0);
                        e.setYBodyRot(0);
                        e.setNoAi(true);
                        lvl(s).addFreshEntity(e);
                        return e;
                    }));
                }
                look(ctx, server, px + 0.5, py + 1, pz + 13.5, new Vec3(px + 0.5, py + 1.6, pz + 0.5));
                ctx.waitTicks(20);
                snap(ctx, sp, "bacteria_lineup");
                for (int i = 0; i < lineup.size(); i++) {
                    BacteriaEntity e = lineup.get(i);
                    Vec3 c = e.position();
                    look(ctx, server, c.x + 2.2, py + 1, c.z + 4.2, c.add(0, 1.5, 0));
                    ctx.waitTicks(6);
                    snap(ctx, sp, "bacteria_model");
                }
                server.runOnServer(s -> lineup.forEach(BacteriaEntity::discard));
                tp(ctx, server, back.x, back.y, back.z, 0, 0);
                ctx.waitTicks(20);
                hud(ctx, true);
                server.runCommand("gamemode survival @a");
            }

            // every kind must run the player down on foot: no teleporting, only walking
            {
                server.runOnServer(s -> { player(s).setHealth(20); player(s).removeAllEffects(); });
                // this is about the walking: it starts out of sight, and would give the chase up after 6 seconds of that and have to find the player again by
                // searching, which is down to luck (the giving up has its own check below)
                var bcfg = net.lal.backrooms.bacteria.BacteriaConfig.get();
                int lose = bcfg.loseTrackTicks;
                bcfg.loseTrackTicks = 1600;
                BacteriaEntity b = server.computeOnServer(s -> BacteriaSpawner.spawnFor(lvl(s), player(s), true));
                check(b != null, "The Bacteria (" + "hunt" + ") found no place to spawn");
                double d0 = server.computeOnServer(s -> b.distanceTo(player(s)));
                int ticks = 0;
                double closest = d0, maxStep = 0;
                Vec3 prev = b.position();
                while (ticks < 1600 && server.computeOnServer(s -> player(s).getHealth()) >= 20f && b.isAlive()) {
                    ctx.waitTick();
                    ticks++;
                    Vec3 now = server.computeOnServer(s -> b.position());
                    maxStep = Math.max(maxStep, now.distanceTo(prev));
                    prev = now;
                    closest = Math.min(closest, server.computeOnServer(s -> (double) b.distanceTo(player(s))));
                }
                float hp = server.computeOnServer(s -> player(s).getHealth());
                System.out.printf(Locale.ROOT, "[pool-test] The Bacteria (%s): spawned %.1f blocks away out of sight, walked to and hit the player after %d ticks"
                        + " (health 20 -> %.1f, closest %.1f, largest move in one tick %.2f)%n", "hunt", d0, ticks, hp, closest, maxStep);
                check(maxStep < 1.5, "it jumped " + maxStep + " blocks in one tick (teleported?)");
                if (hp >= 20f) server.runOnServer(s -> {
                    System.out.println("[pool-test] stuck at " + b.position() + ", player at " + player(s).position()
                            + ", mood " + b.mood() + ", chases lost " + b.chasesLost + ", path " + b.getNavigation().getPath() + ", box " + b.getBoundingBox());
                    BlockPos bp = b.blockPosition();
                    for (int qy = 0; qy <= 3; qy++) {                       // what's around it, row by row
                        StringBuilder sb = new StringBuilder("[pool-test] around y+" + qy + ":");
                        for (int qz = -2; qz <= 2; qz++) {
                            sb.append(" |");
                            for (int qx = -2; qx <= 2; qx++) {
                                var st = lvl(s).getBlockState(bp.offset(qx, qy, qz));
                                sb.append(st.isAir() ? '.' : st.getCollisionShape(lvl(s), bp).isEmpty() ? ',' : st.isSolidRender() ? '#' : '+');
                            }
                        }
                        System.out.println(sb);
                    }
                });
                check(hp < 20f, "The Bacteria (" + "hunt" + ") never reached the player");
                check(b.chasesLost == 0, "it lost the chase " + b.chasesLost + " times");
                bcfg.loseTrackTicks = lose;
                server.runOnServer(s -> b.discard());
            }

            // ...but you can get away: once it has you in sight, break its line of sight (here: drop down into
            // the poolrooms) and keep away, and it gives up the chase and doesn't pick it back up
            {
                server.runOnServer(s -> { player(s).setHealth(20); player(s).removeAllEffects(); });
                BacteriaEntity b = null;
                int seen = 0;
                for (int attempt = 0; attempt < 3 && seen == 0; attempt++) {         // (some spawn spots never get a line of sight)
                    if (b != null) { BacteriaEntity old = b; server.runOnServer(s -> old.discard()); }
                    BacteriaEntity nb = server.computeOnServer(s -> BacteriaSpawner.spawnFor(lvl(s), player(s), true));
                    check(nb != null, "The Bacteria found no place to spawn for the escape");
                    b = nb;
                    for (int t = 1; t < 1200 && seen == 0; t++) {
                        ctx.waitTick();
                        if (server.computeOnServer(s -> nb.chasing() && nb.getSensing().hasLineOfSight(player(s)) && nb.distanceTo(player(s)) < 14)) seen = t;
                    }
                }
                check(seen > 0, "it never caught sight of the player");
                final BacteriaEntity bEsc = b;
                int[] away = server.computeOnServer(s -> openSpot(lvl(s), at, pw, 20, RandomSource.create(11), false));
                check(away != null, "nowhere to run to");
                net.lal.backrooms.sanity.Sanity.paused = true;                  // (sanity isn't what this is about)
                server.runCommand("effect give @p water_breathing 600 0 true");      // (the escape spot can be in the pool: no drowning)
                tp(ctx, server, away[0] + 0.5, away[1], away[2] + 0.5, 0, 0);
                ctx.waitTicks(10);
                float hpAway = server.computeOnServer(s -> player(s).getHealth());
                int lostAfter = -1;
                for (int t = 0; t < 600 && lostAfter < 0; t++) {
                    ctx.waitTick();
                    if (!server.computeOnServer(s -> bEsc.chasing()) && bEsc.chasesLost > 0) lostAfter = t;
                }
                double gap = server.computeOnServer(s -> (double) bEsc.distanceTo(player(s)));
                if (lostAfter < 0) server.runOnServer(s -> System.out.println("[pool-test] escape failed: sees " + bEsc.getSensing().hasLineOfSight(player(s))
                        + ", gap " + bEsc.distanceTo(player(s)) + ", target " + bEsc.getTarget() + ", alive " + bEsc.isAlive() + " at " + bEsc.position() + ", player at " + player(s).position()));
                check(lostAfter > 40, "it gave up too soon (or never): " + lostAfter);
                boolean again = false;
                for (int t = 0; t < 300; t++) {
                    ctx.waitTick();
                    again |= server.computeOnServer(s -> bEsc.isAlive() && bEsc.chasing());
                }
                System.out.printf(Locale.ROOT, "[pool-test] escape: out of its sight %.1f blocks away, The Bacteria gave the chase up after %d ticks (%.1f s), and didn't take it up again: %s%n",
                        gap, lostAfter, lostAfter / 20.0, !again);
                check(!again, "it picked the chase back up without seeing the player");
                server.runOnServer(s -> System.out.println("[pool-test] after the escape: health " + player(s).getHealth() + ", last hurt by " + player(s).getLastDamageSource()
                        + " (" + (player(s).getLastDamageSource() == null ? "" : player(s).getLastDamageSource().getMsgId()) + "), in water " + player(s).isInWater() + " air " + player(s).getAirSupply()));
                check(server.computeOnServer(s -> player(s).getHealth()) >= hpAway, "it hurt the player after losing them");
                net.lal.backrooms.sanity.Sanity.paused = false;
                server.runOnServer(s -> bEsc.discard());
            }
        }
    }

    /** {stairs, hole?, column?, water blocks, dark tile, lamps, panels, deepest pool} around the generator. */
    private static int[] survey(ServerLevel level, BlockPos c, int pw, int floor) {
        int[] r = new int[8];
        // the hole: most of the ring around the column at floor level is open (air, or the top steps)
        int open = 0;
        for (int x = -4; x <= 4; x++)
            for (int z = -4; z <= 4; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d < 2 || d > 4.3) continue;
                var st = level.getBlockState(new BlockPos(c.getX() + x, floor, c.getZ() + z));
                if (st.isAir() || st.is(BackroomsMod.POOL_TILE_STAIRS)) open++;
            }
        r[1] = open >= 25 ? 1 : 0;
        r[2] = level.getBlockState(new BlockPos(c.getX(), pw + 4, c.getZ())).is(BackroomsMod.POOL_TILE) ? 1 : 0;
        int h = PoolroomsGenerator.HALF;
        for (int x = -h; x <= h; x++)
            for (int z = -h; z <= h; z++) {
                int depth = 0;
                for (int y = pw - PoolroomsGenerator.DARK_DROP - 10; y <= floor; y++) {
                    var s = level.getBlockState(new BlockPos(c.getX() + x, y, c.getZ() + z));
                    if (s.is(BackroomsMod.POOL_TILE_STAIRS)) r[0]++;
                    else if (s.is(Blocks.WATER)) { r[3]++; if (y <= pw) depth++; }
                    else if (s.is(BackroomsMod.DARK_POOL_TILE)) r[4]++;
                    else if (s.is(BackroomsMod.POOL_LAMP) || s.is(BackroomsMod.DARK_POOL_LAMP)) r[5]++;
                    else if (s.is(BackroomsMod.POOL_LIGHT)) r[6]++;
                }
                r[7] = Math.max(r[7], depth);
            }
        return r;
    }

    private static boolean passable(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
    }

    /** Flood fill at walkway level (water counts as passable: you can swim) from the foot of the stairs. */
    private static int[] reach(ServerLevel level, BlockPos c, int pw) {
        int h = PoolroomsGenerator.HALF, n = 2 * h + 1;
        boolean[][] open = new boolean[n][n], seen = new boolean[n][n];
        int total = 0;
        for (int x = 1; x < n - 1; x++)
            for (int z = 1; z < n - 1; z++) {
                BlockPos p = new BlockPos(c.getX() - h + x, pw + 1, c.getZ() - h + z);
                open[x][z] = passable(level, p) && passable(level, p.above());
                if (open[x][z]) total++;
            }
        ArrayDeque<int[]> q = new ArrayDeque<>();
        int sx = h + 6, sz = h;
        seen[sx][sz] = true;
        q.add(new int[]{sx, sz});
        int got = 0;
        while (!q.isEmpty()) {
            int[] p = q.poll();
            got++;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p[0] + d[0], z = p[1] + d[1];
                if (x < 0 || z < 0 || x >= n || z >= n || seen[x][z] || !open[x][z]) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        return new int[]{got, total};
    }

    /** An open spot at walkway level, at least minDist from the stairs (in dark poolrooms if asked). */
    private static int[] openSpot(ServerLevel level, BlockPos c, int pw, int minDist, RandomSource r, boolean dark) {
        int h = PoolroomsGenerator.HALF - 4;
        for (int tries = 0; tries < 4000; tries++) {
            int x = c.getX() + r.nextInt(2 * h) - h, z = c.getZ() + r.nextInt(2 * h) - h;
            if (Math.hypot(x - c.getX(), z - c.getZ()) < Math.max(minDist, 14)) continue;
            BlockPos p = new BlockPos(x, pw + 1, z);
            if (!passable(level, p) || !passable(level, p.above()) || !passable(level, p.above(2))) continue;
            if (dark != level.getBlockState(new BlockPos(x, pw, z)).is(BackroomsMod.DARK_POOL_TILE)
                    && dark != level.getBlockState(p.below(3)).is(BackroomsMod.DARK_POOL_TILE)) continue;
            if (level.getBlockState(p).is(Blocks.WATER) && level.getBlockState(p.above()).is(Blocks.WATER)) continue;
            return new int[]{x, pw + 1, z};
        }
        return null;
    }

    /** A floor spot near {@code at} with 8 blocks of clear, 4-high space in one direction: {x, z, dx, dz}. */
    private static int[] clearLine(ServerLevel level, BlockPos at, int floor) {
        for (int r = 12; r < 60; r++)
            for (int i = -r; i <= r; i++)
                for (int[] c : new int[][]{{at.getX() + i, at.getZ() - r}, {at.getX() + i, at.getZ() + r}, {at.getX() - r, at.getZ() + i}, {at.getX() + r, at.getZ() + i}})
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        boolean ok = true;
                        for (int k = 0; k <= 8 && ok; k++) {
                            ok = level.getBlockState(new BlockPos(c[0] + d.getStepX() * k, floor, c[1] + d.getStepZ() * k)).is(BackroomsMod.LEVEL0_CARPET);
                            for (int y = 1; y <= 4 && ok; y++)
                                ok = level.getBlockState(new BlockPos(c[0] + d.getStepX() * k, floor + y, c[1] + d.getStepZ() * k)).isAir();
                        }
                        if (ok) return new int[]{c[0], c[1], d.getStepX(), d.getStepZ()};
                    }
        return null;
    }

    /** Shows or hides the HUD (F1) directly, so screenshots don't depend on how a toggle left it. */
    private static void hud(ClientGameTestContext ctx, boolean shown) {
        ctx.runOnClient(mc -> {
            if (mc.gui.hud.isHidden() == shown) mc.gui.hud.toggle();
        });
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    /**
     * Block light where you stand in the poolrooms (one block above each dry floor column, white
     * level and dark level apart), on the server and as the client sees it: {columns, at 4 or
     * less, 5..8, average x10} for each.
     */
    static int[] lightSurvey(Plan P, java.util.function.ToIntFunction<BlockPos> light, java.util.function.Predicate<BlockPos> loaded, boolean darkLevel) {
        int n = 0, black = 0, dim = 0;
        long sum = 0;
        for (int x = 1; x < PoolroomsGenerator.SIZE - 1; x++)
            for (int z = 1; z < PoolroomsGenerator.SIZE - 1; z++) {
                int f = darkLevel ? P.dFloor[x][z] : P.floorTop[x][z], a = darkLevel ? P.dAir[x][z] : P.airTop[x][z];
                int w = darkLevel ? P.dWater[x][z] : P.water[x][z];
                if (a < f + 2 || w > f) continue;
                BlockPos q = P.world(x, f + 1, z);
                if (!loaded.test(q)) continue;
                int l = light.applyAsInt(q);
                n++; sum += l;
                if (l <= 4) black++; else if (l <= 8) dim++;
            }
        return new int[]{n, black, dim, n == 0 ? 0 : (int) (sum * 10 / n)};
    }

    static int[][] lightReport(ClientGameTestContext ctx, TestServerContext server, String when) {
        Plan P = PoolroomsGenerator.lastPlan;
        int[][] out = new int[4][];
        out[0] = server.computeOnServer(s -> lightSurvey(P, q -> lvl(s).getBrightness(net.minecraft.world.level.LightLayer.BLOCK, q), q -> true, false));
        out[1] = server.computeOnServer(s -> lightSurvey(P, q -> lvl(s).getBrightness(net.minecraft.world.level.LightLayer.BLOCK, q), q -> true, true));
        out[2] = ctx.computeOnClient(mc -> lightSurvey(P, q -> mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, q),
                q -> mc.level.getChunkSource().hasChunk(q.getX() >> 4, q.getZ() >> 4), false));
        out[3] = ctx.computeOnClient(mc -> lightSurvey(P, q -> mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, q),
                q -> mc.level.getChunkSource().hasChunk(q.getX() >> 4, q.getZ() >> 4), true));
        String[] what = {"server white", "server dark", "client white", "client dark"};
        for (int i = 0; i < 4; i++)
            System.out.printf(Locale.ROOT, "[pool-light] %s, %s: %d spots, %d at light <=4, %d at 5..8, average %.1f%n",
                    when, what[i], out[i][0], out[i][1], out[i][2], out[i][3] / 10.0);
        return out;
    }

    private static ServerLevel lvl(MinecraftServer s) {
        return s.overworld();
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        tp(ctx, server, x, y, z, (float) Math.toDegrees(Math.atan2(-dx, dz)),
                (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(15);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
