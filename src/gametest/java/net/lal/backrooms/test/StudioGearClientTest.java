package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.studio.Studio;
import net.lal.backrooms.studio.StudioBlocks;
import net.lal.backrooms.studio.StudioProps;
import net.lal.backrooms.studio.StudioRooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;

/** The Studio's objects: every one of them in a test room, photographed (the speakers and the mixers from close by), and their hitboxes against the list the models come from. */
public class StudioGearClientTest implements FabricClientGameTest {
    private static final int OX = 160_000, FY = -200, OZ = 0;

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static void put(ServerLevel L, String name, int x, int y, int z, Direction f) {
        var parts = StudioProps.spec(name).parts();
        for (int k = 0; k < parts.size(); k++) L.setBlock(new BlockPos(OX + x, FY + y, OZ + z).offset(StudioProps.offset(parts.get(k), f)), StudioProps.state(name, f, k), Block.UPDATE_CLIENTS);
    }

    /** Those of 23 December, in a room of their own: things on two of its walls, and the rest in rows. */
    private static void more(ServerLevel L, java.util.List<String> names) {
        new StudioRooms(L).shell(StudioRooms.Kind.SPEAKER, OX + 40, FY, OZ, 40, 40, 11);
        int w = 0, f = 0;
        for (String n : names) {
            String g = StudioProps.spec(n).group();
            if (g.equals("wall")) {
                if (w < 39) put(L, n, 41 + w % 13 * 3, 1 + w / 13 * 3, 39, Direction.NORTH);
                else put(L, n, 79, 1 + (w - 39) / 13 * 3, 37 - (w - 39) % 13 * 3, Direction.WEST);
                w++;
            } else if (g.equals("floor") || g.equals("wall0")) {
                put(L, n, 43 + f % 9 * 4, 1, 16 - f / 9 * 4, Direction.SOUTH);
                f++;
            }
        }
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Studio.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
                mc.options.fov().set(60);
            });
            server.runOnServer(s -> {
                ServerLevel L = Studio.level(s);
                new StudioRooms(L).shell(StudioRooms.Kind.SPEAKER, OX, FY, OZ, 24, 40, 8);
                // the speakers, in a row
                String[] sp1 = {"speaker_pole", "speaker_stack", "speaker_stand", "speaker_column", "speaker_low", "speaker_open", "speaker_monitor", "amp"};
                for (int k = 0; k < sp1.length; k++) put(L, sp1[k], 2 + k * 2, 1, 5, Direction.SOUTH);
                L.setBlock(new BlockPos(OX + 18, FY + 1, OZ + 5), StudioBlocks.SPEAKER.defaultBlockState().setValue(StudioBlocks.Facing.FACING, Direction.SOUTH), 2);
                // the desk, three sections and one alone, and the small mixer
                for (int k = 0; k < 3; k++) L.setBlock(new BlockPos(OX + 6 + k, FY + 1, OZ + 14), StudioBlocks.DESK.defaultBlockState().setValue(StudioBlocks.Facing.FACING, Direction.SOUTH), 3);
                for (int k = 0; k < 3; k++) {
                    BlockPos p = new BlockPos(OX + 6 + k, FY + 1, OZ + 14);
                    L.setBlock(p, ((StudioBlocks.Desk) StudioBlocks.DESK).ended(L, p, L.getBlockState(p)), 3);
                }
                put(L, "mixer", 12, 1, 14, Direction.SOUTH);
                put(L, "mixer", 14, 1, 14, Direction.EAST);
                put(L, "fan_big", 12, 8, 9, Direction.NORTH);
                put(L, "fan", 5, 8, 20, Direction.NORTH);
                put(L, "placard", 12, 8, 20, Direction.NORTH);
                // everything else: floor things in rows, wall things on a wall
                int x = 1, z = 24, wx = 0;
                var all = new java.util.ArrayList<>(StudioProps.names());
                more(L, all.subList(69, all.size()));
                for (String n : all.subList(0, 69)) {
                    var spec = StudioProps.spec(n);
                    if (spec.group().equals("floor") || spec.group().equals("wall0")) {
                        put(L, n, x, 1, z, Direction.NORTH);
                        x += 3;
                        if (x > 21) { x = 1; z += 4; }
                    } else if (spec.group().equals("wall")) {
                        put(L, n, 1 + wx % 11 * 2, 2 + wx / 11, 39, Direction.NORTH);
                        wx++;
                    }
                }
            });
            shot(ctx, sp, server, "gear_01_speakers", 9.5, 1, 12, 180, 6);
            shot(ctx, sp, server, "gear_02_speakers_left", 5.5, 1, 8.6, 150, 8);
            shot(ctx, sp, server, "gear_03_speakers_right", 14.5, 1, 8.2, 195, 22);
            shot(ctx, sp, server, "gear_04_desk", 7.5, 1.3, 16.4, 180, 34);
            shot(ctx, sp, server, "gear_05_desk_side", 10.8, 1.2, 16.6, 140, 30);
            shot(ctx, sp, server, "gear_06_small_mixer", 13, 1, 16.4, 178, 26);
            shot(ctx, sp, server, "gear_07_fans", 9, 1, 14, 200, -38);
            shot(ctx, sp, server, "gear_08_floor", 12, 5, 20.5, 0, 34);
            shot(ctx, sp, server, "gear_09_wall", 11.5, 3, 31, 0, 0);
            shot(ctx, sp, server, "gear_10_column_close", 9, 1, 7.6, 165, 4);
            shot(ctx, sp, server, "gear_11_wall_a", 47, 3.2, 22, 0, -2);
            shot(ctx, sp, server, "gear_12_wall_b", 61, 3.2, 22, 0, -2);
            shot(ctx, sp, server, "gear_13_wall_c", 61, 3.2, 27, -90, -2);
            shot(ctx, sp, server, "gear_14_wall_d", 61, 3.2, 13, -90, -2);
            shot(ctx, sp, server, "gear_15_floor_a", 47, 4.5, 23, 180, 24);
            shot(ctx, sp, server, "gear_16_floor_b", 60, 4.5, 23, 180, 24);
            String msg = server.computeOnServer(s -> {
                ServerLevel L = Studio.level(s);
                int n = 0;
                for (String name : StudioProps.names()) {
                    var spec = StudioProps.spec(name);
                    for (int k = 0; k < spec.parts().size(); k++) for (Direction f : Direction.Plane.HORIZONTAL) {
                        BlockState st = StudioProps.state(name, f, k);
                        var b = st.getShape(L, BlockPos.ZERO, CollisionContext.empty()).bounds();
                        double[] q = spec.parts().get(k).box();
                        boolean turned = f.getAxis() == Direction.Axis.X;
                        double w = (q[3] - q[0]) / 16, h = (q[4] - q[1]) / 16, d = (q[5] - q[2]) / 16;
                        check(Math.abs(b.getXsize() - (turned ? d : w)) < 0.01 && Math.abs(b.getYsize() - h) < 0.01 && Math.abs(b.getZsize() - (turned ? w : d)) < 0.01, name + " part " + k + " facing " + f + ": hitbox " + b);
                        check(spec.solid() != st.getCollisionShape(L, BlockPos.ZERO).isEmpty(), name + ": solid is " + spec.solid() + " but its collision isn't");
                        check(st.getDestroySpeed(L, BlockPos.ZERO) < 0, name + " can be broken");
                        n++;
                    }
                }
                BlockState a = L.getBlockState(new BlockPos(OX + 6, FY + 1, OZ + 14)), m = L.getBlockState(new BlockPos(OX + 7, FY + 1, OZ + 14)), c = L.getBlockState(new BlockPos(OX + 8, FY + 1, OZ + 14));
                check(a.getValue(StudioBlocks.Desk.RIGHT) != a.getValue(StudioBlocks.Desk.LEFT) && c.getValue(StudioBlocks.Desk.RIGHT) != c.getValue(StudioBlocks.Desk.LEFT) && !m.getValue(StudioBlocks.Desk.LEFT) && !m.getValue(StudioBlocks.Desk.RIGHT),
                        "the desk's wooden ends are in the wrong places: " + a + m + c);
                return StudioProps.names().size() + " objects, " + n + " hitboxes checked";
            });
            System.out.println("[studio-gear] " + msg);
        }
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String name, double x, double y, double z, float yaw, float pitch) {
        server.runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(Studio.level(s), OX + x, FY + y, OZ + z, Set.of(), yaw, pitch, false);
        });
        ctx.waitTicks(50);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }
}
