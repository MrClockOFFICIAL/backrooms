package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.Level0Basement;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.level0.WaterBlocks;
import net.lal.backrooms.level0.WaterDamage;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Level 0.11 "Water Damage": a section with a forced Water Damage floor; every stage is found and photographed. */
public class WaterDamageClientTest implements FabricClientGameTest {
    private static final int W = 1600, H = 900;
    private int shot = 1300;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("difficulty peaceful");
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p resistance 99999 4 true");
            server.runCommand("effect give @p night_vision 99999 0 true");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            BlockPos gen = new BlockPos(30 * BackroomsGenerator.TILE + 100, 1, 30 * BackroomsGenerator.TILE + 100);
            server.runCommand(String.format(Locale.ROOT, "tp @p %d 3 %d", gen.getX(), gen.getZ()));
            ctx.waitTicks(5);
            Level0Basement.force = true;
            Level0Basement.forceWater = true;
            WaterDamage.forceRotten = true;
            Layout L;
            try {
                L = server.computeOnServer(s -> BackroomsGenerator.generate(s.overworld(), gen, RandomSource.create(5), false));
            } finally {
                Level0Basement.force = false;
                Level0Basement.forceWater = false;
                WaterDamage.forceRotten = false;
            }
            check(L.basement != null, "no lower floor was built");
            check(L.basement.water(), "the lower floor isn't Water Damage");
            ctx.waitTicks(10);
            Layout P = L.basement.plan();
            int B = L.basement.floorY();
            System.out.printf(Locale.ROOT, "[water] floor at y %d, %d lights, %d boxes%n", B, L.basement.lights(), L.basement.boxes());
            Block[] floors = {null, WaterBlocks.FLOOR_TERRACOTTA, WaterBlocks.FLOOR_CONCRETE, WaterBlocks.FLOOR_MOSSY, WaterBlocks.FLOOR_WET};
            String[] names = {"", "stage1_damp", "stage2_stripped", "stage3_rotten", "stage4_flooded"};
            for (int stage = 1; stage <= 4; stage++) {
                final int st = stage;
                // an open column with a long clear line next to it, on this stage's floor
                int[] spot = server.computeOnServer(s -> findSpot(s.overworld(), P, B, floors[st]));
                if (spot == null) { System.out.println("[water] no spot found for " + names[st]); check(st != 2 && st != 4, "no " + names[st] + " in the floor"); continue; }
                double yaw = spot[2] * 90.0;
                Vec3 at = new Vec3(P.origin.getX() + spot[0] + 0.5 + dx(spot[2]) * 8, B + 1.8, P.origin.getZ() + spot[1] + 0.5 + dz(spot[2]) * 8);
                look(ctx, server, P.origin.getX() + spot[0] + 0.5, B + 1, P.origin.getZ() + spot[1] + 0.5, at);
                snap(ctx, sp, "water_" + names[st]);
                // the ambience works out Water Damage and its stage from the finishes (stage 4's flooded core, stage 2's stripped walls, ...)
                var here = ctx.computeOnClient(mc -> mc.player.blockPosition());
                int got = ctx.computeOnClient(mc -> net.lal.backrooms.client.LevelAmbience.waterStageAt(mc.level, mc.player.blockPosition()));
                System.out.println("[water] ambience stage at " + names[st] + ": " + got);
                check(got > 0, "the ambience should know it's Water Damage at " + names[st]);
            }
            // the loose sheets: there are some on the floor, and one reads as a Water Damage paper
            int sheets = server.computeOnServer(s -> {
                int n = 0;
                BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
                for (int x = 0; x < BackroomsGenerator.SIZE; x++)
                    for (int z = 0; z < BackroomsGenerator.SIZE; z++)
                        if (s.overworld().getBlockState(q.set(P.origin.getX() + x, B + 1, P.origin.getZ() + z)).is(WaterBlocks.PAPER)) n++;
                return n;
            });
            System.out.println("[water] loose sheets on the floor: " + sheets);
            check(sheets > 0, "no loose sheets on the floor");
            java.util.List<net.minecraft.world.item.ItemStack> got = new java.util.ArrayList<>();
            net.lal.backrooms.rdd.Lore.pick(net.lal.backrooms.rdd.Lore.WATER, net.minecraft.util.RandomSource.create(3), got);
            check(!got.isEmpty(), "the Water Damage papers should give a paper");
            System.out.println("[water] a Water Damage paper: " + got.get(0));
            // a painted arrow, from three blocks out, and a piece of the furniture left behind
            int[] arrow = server.computeOnServer(s -> findBlock(s.overworld(), P, B + 2, WaterBlocks.ARROW));
            check(arrow != null, "no painted arrows on the floor");
            net.minecraft.core.Direction out = net.minecraft.core.Direction.from3DDataValue(arrow[2]);
            double ax = P.origin.getX() + arrow[0] + 0.5, az = P.origin.getZ() + arrow[1] + 0.5;
            look(ctx, server, ax + out.getStepX() * 3, B + 1, az + out.getStepZ() * 3, new Vec3(ax, B + 2.5, az));
            snap(ctx, sp, "water_arrow");
            // the arrows change behind your back: face each way in turn; with arrows within 24 blocks, one of them turns round
            boolean turned = server.computeOnServer(s -> {
                var pl = s.getPlayerList().getPlayers().get(0);
                for (float yaw : new float[]{0, 90, 180, 270}) {
                    pl.setYRot(yaw);
                    if (WaterDamage.turnArrowBehind(s.overworld(), pl)) return true;
                }
                return false;
            });
            System.out.println("[water] an arrow turned behind the player: " + turned + " (" + WaterDamage.arrowsChanged + ")");
            check(turned, "no arrow turned round behind the player");
            System.out.println("[water] bedrooms " + WaterDamage.bedrooms + ", coolers " + WaterDamage.coolers + ", rubble " + WaterDamage.rubble + ", intercoms " + WaterDamage.speakers);
            check(WaterDamage.rubble > 0, "no rubble was placed");
            // the rotten floor patch: on the main level, over a stage 3 room; step on it and it gives way and you fall to the room
            int[] rot = server.computeOnServer(s -> {
                BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
                for (int x = 0; x < BackroomsGenerator.SIZE; x++)
                    for (int z = 0; z < BackroomsGenerator.SIZE; z++)
                        if (s.overworld().getBlockState(q.set(L.origin.getX() + x, L.origin.getY(), L.origin.getZ() + z)).is(WaterBlocks.FLOOR_ROTTEN)) return new int[]{L.origin.getX() + x, L.origin.getY(), L.origin.getZ() + z};
                return null;
            });
            check(rot != null, "no rotten floor patch on the main level");
            look(ctx, server, rot[0] + 0.5, rot[1] + 1, rot[2] - 5.5, new Vec3(rot[0] + 0.5, rot[1] + 0.3, rot[2] + 0.5));
            snap(ctx, sp, "water_rotten_patch");
            server.runOnServer(s -> {
                var pl = s.getPlayerList().getPlayers().get(0);
                pl.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                pl.removeAllEffects();
                pl.teleportTo(s.overworld(), rot[0] + 0.5, rot[1] + 1, rot[2] + 0.5, java.util.Set.of(), 0, 0, false);
            });
            ctx.waitTicks(60);
            String under = server.computeOnServer(s -> {
                var pl = s.getPlayerList().getPlayers().get(0);
                return pl.position() + " " + s.overworld().getBlockState(new BlockPos(rot[0], rot[1], rot[2])) + ", under him " + s.overworld().getBlockState(pl.getOnPos()) + ", on ground " + pl.onGround() + ", " + pl.gameMode() + ", sneaking " + pl.isShiftKeyDown();
            });
            System.out.println("[water] three seconds on it, standing: " + under);
            if (server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(rot[0], rot[1], rot[2])).is(WaterBlocks.FLOOR_ROTTEN))) {   // (put there, he may never have taken a step)
                ctx.getInput().holdKeyFor(o -> o.keyUp, 3);
                ctx.waitTicks(60);
            }
            double fellTo = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getY());
            System.out.println("[water] after stepping on the rotten patch the player is at y " + fellTo + " (the floor was at " + rot[1] + ")");
            check(fellTo < rot[1] - 3, "the rotten patch didn't drop the player");
            snap(ctx, sp, "water_rotten_fallen");
            int[] prop = server.computeOnServer(s -> findBlock(s.overworld(), P, B + 1, null));
            if (prop != null) {
                net.minecraft.core.Direction o2 = net.minecraft.core.Direction.from3DDataValue(prop[2]);
                double px = P.origin.getX() + prop[0] + 0.5, pz = P.origin.getZ() + prop[1] + 0.5;
                look(ctx, server, px + o2.getStepX() * 3, B + 1, pz + o2.getStepZ() * 3, new Vec3(px, B + 1.3, pz));
                snap(ctx, sp, "water_prop");
            } else System.out.println("[water] no furniture found");
        }
    }

    /** {x, z, direction index} of the first of that block at that height whose neighbour (the way it faces) is open. */
    private static int[] findBlock(ServerLevel lv, Layout P, int y, Block want) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 3; x < BackroomsGenerator.SIZE - 3; x++)
            for (int z = 3; z < BackroomsGenerator.SIZE - 3; z++) {
                var st = lv.getBlockState(p.set(P.origin.getX() + x, y, P.origin.getZ() + z));
                boolean match = want == null ? st.getBlock() instanceof net.lal.backrooms.level94.DecorBlock : st.is(want);
                if (!match) continue;
                var f = st.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
                boolean clear = true;
                for (int k = 1; k <= 3 && clear; k++) clear = P.airTop[x + f.getStepX() * k][z + f.getStepZ() * k] >= 3;
                if (clear) return new int[]{x, z, f.get3DDataValue()};
            }
        return null;
    }

    private static int dx(int d) { return d == 1 ? -1 : d == 3 ? 1 : 0; }   // 0 south (+z), 1 west, 2 north, 3 east
    private static int dz(int d) { return d == 0 ? 1 : d == 2 ? -1 : 0; }

    /** {x, z, direction} of an open column on that floor, with six open columns in a row ahead of it. */
    private static int[] findSpot(ServerLevel lv, Layout P, int B, Block floor) {
        int S = BackroomsGenerator.SIZE;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 3; x < S - 10; x += 2)
            for (int z = 3; z < S - 10; z += 2) {
                if (!lv.getBlockState(p.set(P.origin.getX() + x, B, P.origin.getZ() + z)).is(floor) || P.airTop[x][z] < 4) continue;
                for (int d = 0; d < 4; d++) {
                    boolean ok = true;
                    for (int k = 1; k <= 7 && ok; k++) ok = P.airTop[x + dx(d) * k][z + dz(d) * k] >= 4 && (floor == WaterBlocks.FLOOR_TERRACOTTA || lv.getBlockState(p.set(P.origin.getX() + x + dx(d) * k, B, P.origin.getZ() + z + dz(d) * k)).is(floor));
                    if (ok) return new int[]{x, z, d};
                }
            }
        return null;
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 at) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z,
                (float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)))));
        ctx.waitTicks(3);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(20);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(200);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(W, H)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
