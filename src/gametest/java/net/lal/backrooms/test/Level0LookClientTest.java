package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.DoorFrameBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Level 0's redone walls: the old paper, the real crown molding (it stands out, meets in the corners, goes round pillars and stops at ends), and the fittings on them. */
public class Level0LookClientTest implements FabricClientGameTest {
    static final int Y = -60, C = 4;                                                 // the carpet, and how high the walls are

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            var server = sp.getServer();
            sp.getConnection().waitForChunksRender();
            server.runCommand("time set 18000");
            server.runCommand("gamemode creative @a");
            server.runOnServer(s -> {
                ServerLevel L = s.overworld();
                room(L, 0, 0, 13, 11, 0);
                for (int k = 0; k < 2; k++) for (int dz = 0; dz < 2; dz++) wall(L, 5 + k, 5 + dz, 0);                // a pillar
                for (int z = 1; z < 4; z++) wall(L, 9, z, 0);                                                        // and a wall that stops
                door(L, 0, 6, 0);
                for (int x = -1; x < 14; x++) for (int dy = 0; dy < C; dy++) L.setBlock(new BlockPos(x, Y + dy, -1), BackroomsMod.LEVEL0_WALLPAPER.defaultBlockState(), 2);   // solid behind the north wall
                for (int i = 1; i < BackroomsMod.WALLPAPERS.size(); i++) room(L, 20 + (i - 1) % 5 * 8, (i - 1) / 5 * 8, 7, 7, i);
            });
            ctx.waitTicks(20);
            sp.getConnection().waitForChunksRender();
            measure(ctx);
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            shot(ctx, sp, 11.4, 9.6, 128, 2, "walls_room");
            shot(ctx, sp, 3.2, 3.2, 135, -42, "walls_corner");
            shot(ctx, sp, 3.0, 8.4, -135, -22, "walls_pillar");
            shot(ctx, sp, 7.7, 4.6, -145, -30, "walls_end");
            shot(ctx, sp, 4.2, 7.8, 100, -4, "walls_door");
            shot(ctx, sp, 11.6, 5.0, -90, 4, "walls_close");
            for (int i = 1; i < BackroomsMod.WALLPAPERS.size(); i++) {
                int x = 20 + (i - 1) % 5 * 8, z = (i - 1) / 5 * 8;
                shot(ctx, sp, x + 1.8, z + 1.8, -45, -4, "paper_" + (i < 10 ? "0" : "") + i);
            }
            things(ctx, sp);
            home(ctx, sp);
            real(ctx, sp);
            System.out.println("[look0] done");
        } finally {
            net.lal.backrooms.sanity.Sanity.paused = false;
        }
    }

    static void room(ServerLevel L, int x0, int z0, int w, int d, int paper) {
        for (int x = x0; x < x0 + w; x++)
            for (int z = z0; z < z0 + d; z++) {
                L.setBlock(new BlockPos(x, Y - 1, z), BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 2);
                boolean edge = x == x0 || z == z0 || x == x0 + w - 1 || z == z0 + d - 1;
                for (int dy = 0; dy < C; dy++) L.setBlock(new BlockPos(x, Y + dy, z), Blocks.AIR.defaultBlockState(), 2);
                if (edge) wall(L, x, z, paper);
                L.setBlock(new BlockPos(x, Y + C, z), (Math.floorMod(x - x0, 4) == 2 && Math.floorMod(z - z0, 3) == 2 ? BackroomsMod.LEVEL0_LIGHT : BackroomsMod.LEVEL0_CEILING_TILE).defaultBlockState(), 2);
            }
    }

    static void wall(ServerLevel L, int x, int z, int paper) {
        for (int dy = 0; dy < C; dy++)
            L.setBlock(new BlockPos(x, Y + dy, z), (dy == 0 ? BackroomsMod.BASEBOARDS : dy == C - 1 ? BackroomsMod.CROWNS : BackroomsMod.WALLPAPERS).get(paper).defaultBlockState(), 2);
    }

    /** A doorway three high in a wall that runs along z. */
    static void door(ServerLevel L, int x, int z, int paper) {
        DoorFrameBlock f = (DoorFrameBlock) BackroomsMod.DOOR_FRAMES.get(paper);
        for (int dy = 0; dy < C; dy++) {
            boolean head = dy == C - 1;
            L.setBlock(new BlockPos(x, Y + dy, z), head ? f.frame(DoorFrameBlock.Part.HEAD, Direction.SOUTH, dy + 1, C) : Blocks.AIR.defaultBlockState(), 2);
            L.setBlock(new BlockPos(x, Y + dy, z - 1), f.frame(head ? DoorFrameBlock.Part.CORNER : DoorFrameBlock.Part.JAMB, Direction.SOUTH, dy + 1, C), 2);
            L.setBlock(new BlockPos(x, Y + dy, z + 1), f.frame(head ? DoorFrameBlock.Part.CORNER : DoorFrameBlock.Part.JAMB, Direction.NORTH, dy + 1, C), 2);
        }
    }

    /** The box round everything drawn outside the block's own cube, in sixteenths: {least x, least z, most x, most z, lowest y, how many}. */
    private static float[] outside(ClientGameTestContext ctx, BlockPos at) {
        return ctx.computeOnClient(mc -> {
            BlockState s = mc.level.getBlockState(at);
            var mesh = Renderer.get().mutableMesh();
            mc.getModelManager().getBlockStateModelSet().get(s).emitQuads(mesh.emitter(), mc.level, at, s, RandomSource.create(1), d -> d != null && mc.level.getBlockState(at.relative(d)).isSolidRender());
            float[] b = {99, 99, -99, -99, 99, 0};
            mesh.forEach(q -> {
                boolean out = false;
                for (int v = 0; v < 4; v++) out |= q.x(v) < -.03f || q.x(v) > 1.03f || q.z(v) < -.03f || q.z(v) > 1.03f;
                if (!out) return;
                b[5]++;
                for (int v = 0; v < 4; v++) {
                    b[0] = Math.min(b[0], q.x(v) * 16); b[1] = Math.min(b[1], q.z(v) * 16);
                    b[2] = Math.max(b[2], q.x(v) * 16); b[3] = Math.max(b[3], q.z(v) * 16);
                    b[4] = Math.min(b[4], q.y(v) * 16);
                }
            });
            return b;
        });
    }

    private static void measure(ClientGameTestContext ctx) {
        int top = Y + C - 1;
        // a plain stretch of the north wall: it stands out 2.7 to the south, runs the whole block and no further, and only along the top
        is("a stretch of wall", outside(ctx, new BlockPos(4, top, 0)), 0, 16, 16, 18.7f);
        // beside the corner: cut back by its own depth where it meets the other wall's
        float[] a = outside(ctx, new BlockPos(1, top, 0));
        is("the wall beside a corner", a, 0, 16, 16, 18.7f);
        // a pillar's corner block: round both sides of it
        is("a pillar's corner", outside(ctx, new BlockPos(5, top, 5)), -2.7f, -2.7f, 16, 16);
        // paper lower down has none, but for a curled edge
        float[] p = outside(ctx, new BlockPos(4, Y + 1, 0));
        if (p[5] > 0 && p[3] > 17.5f) throw new AssertionError("something sticks out of plain paper: " + java.util.Arrays.toString(p));
        // The Photo's cream paper has none at all
        float[] cream = outside(ctx, new BlockPos(20 + 14 % 5 * 8 + 3, top, 14 / 5 * 8));
        if (cream[5] > 0) throw new AssertionError("the cream paper has a molding: " + java.util.Arrays.toString(cream));
        // over the doorway: on both faces of the wall, not into the opening
        is("over a doorway", outside(ctx, new BlockPos(0, top, 6)), -2.7f, 0, 18.7f, 16);
        System.out.println("[look0] the molding stands out 2.7, meets in corners, goes round pillars and over doorways");
    }

    private static void is(String what, float[] b, float x0, float z0, float x1, float z1) {
        float[] want = {x0, z0, x1, z1};
        for (int i = 0; i < 4; i++) if (Math.abs(b[i] - want[i]) > .06f) throw new AssertionError(what + ": " + java.util.Arrays.toString(b) + " instead of " + java.util.Arrays.toString(want));
    }

    /** Every fitting, appliance and piece of furniture that was built again, in rooms of its own. */
    private static void things(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        String[] wall = {"wall_outlet", "wall_outlet[loose=true,shake=1]", "light_switch", "light_switch[powered=false]", "thermostat", "thermostat[momo=true]", "intercom_speaker", "home_wall_tv", "home_radiator", "home_water_cooler", "home_washing_machine"};
        String[] stand = {"level0_chair", "level0_office_chair", "level0_folding_table", "level0_office_desk", "level0_filing_cabinet", "level0_floor_lamp"}, pose = {"standing", "clipped", "sunk", "toppled"};
        var server = sp.getServer();
        server.runOnServer(s -> {
            ServerLevel L = s.overworld();
            room(L, 0, 40, 27, 9, 0);
            room(L, 0, 60, 21, 15, 0);
            room(L, 0, 80, 23, 9, 0);
            for (int i = 0; i < 12; i++)                                                              // the ceiling lights: four looks, lit, dead and switched off
                L.setBlock(new BlockPos(2 + i / 3 * 3, Y + C, 82 + i % 3 * 2), BackroomsMod.LEVEL0_LIGHT.defaultBlockState().setValue(net.lal.backrooms.LightPanelBlock.STYLE, i / 3)
                    .setValue(net.lal.backrooms.LightPanelBlock.LIT, i % 3 != 1), 2);
        });
        for (int i = 0; i < wall.length; i++) {
            String id = wall[i];
            boolean on = id.contains("[");
            server.runCommand("setblock " + (2 + i * 2 + (i > 7 ? 1 : 0)) + " " + (i < 8 ? Y + 1 : Y) + " 47 backrooms:" + (on ? id.replace("]", ",facing=north]") : id + "[facing=north]"));
        }
        for (int i = 0; i < stand.length; i++)
            for (int k = 0; k < 4; k++) server.runCommand("setblock " + (2 + i * 3) + " " + Y + " " + (72 - k * 3) + " backrooms:" + stand[i] + "[facing=north,style=" + pose[k] + "]");
        for (int k = 0; k < 5; k++) server.runCommand("setblock " + (15 + k) + " " + (Y + C - 1) + " 84 backrooms:level0_hanging_tube[tilt=" + k + "]");
        ctx.waitTicks(20);
        for (int i = 0; i < wall.length; i++) shot(ctx, sp, 2.5 + i * 2 + (i > 7 ? 1 : 0) + .4, i < 7 ? 46.6 : 45.4, 12, i < 7 ? 10 : i == 7 ? 2 : 32, "fit_" + (i < 10 ? "0" : "") + i);
        ctx.waitTicks(45);                                                                           // beside the cooler, the radiator, the television and the washing machine
        int heard = ctx.computeOnClient(mc -> net.lal.backrooms.client.Level0Machines.heard());
        if (heard < 3) throw new AssertionError("only " + heard + " machines are heard beside the cooler, the radiator and the television");
        ctx.runOnClient(mc -> {
            for (var e : new net.minecraft.sounds.SoundEvent[]{LevelSounds.LEVEL0_LOOP, LevelSounds.LEVEL0_WEIRD, LevelSounds.CEILING_SHIFT, LevelSounds.FLICKER, LevelSounds.LIGHT_STUTTER, LevelSounds.LIGHT_SWITCH, LevelSounds.THERMOSTAT,
                    LevelSounds.OUTLET_RATTLE, LevelSounds.OUTLET_BURST, LevelSounds.CARPET_STEP, LevelSounds.COOLER, LevelSounds.COOLER_GLUG, LevelSounds.TV, LevelSounds.WASHER, LevelSounds.RADIATOR, LevelSounds.RADIATOR_KNOCK}) {
                var set = mc.getSoundManager().getSoundEvent(e.location());
                if (set == null || set.getWeight() == 0) throw new AssertionError("no sound behind " + e.location());
            }
        });
        sp.getServer().runOnServer(s -> {
            if (BackroomsMod.LEVEL0_CARPET.defaultBlockState().getSoundType().getStepSound() != LevelSounds.CARPET_STEP) throw new AssertionError("the carpet isn't damp");
        });
        for (int i = 0; i < stand.length; i++) shot(ctx, sp, 2.5 + i * 3 + .9, 70.9, 32, 32, "furn_" + i);
        shot(ctx, sp, 10.5, 61.5, 0, 24, "furn_all");
        shot(ctx, sp, 4.2, 88 - 5.6, -20, -55, "lights_a");
        shot(ctx, sp, 11.2, 88 - 5.6, 30, -55, "lights_b");
        shot(ctx, sp, 17.5, 81.6, 0, -26, "lights_tubes");
    }

    /** The furnished rooms' pieces, every one of them close up, then set out the way the rooms set them out. */
    private static void home(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        String[] one = {"piano", "piano_stool", "dining_chair", "navy_chair", "coffee_table", "wicker_basket", "barrel", "safe", "tyre", "wagon_wheel", "planks", "waiting_chair", "bentwood_chair", "octagonal_table", "cabinet_desk", "wardrobe",
            "folding_chair", "monitor_rack", "mannequin", "mannequin_seated", "mannequin_lying", "bench", "red_armchair", "floor_decal", "easel[art=1]", "easel[art=5]", "bookshelf", "fireplace"};
        var server = sp.getServer();
        server.runOnServer(s -> {
            ServerLevel L = s.overworld();
            for (int r = 0; r < 2; r++) room(L, 0, 100 + r * 10, 45, 9, 0);
            room(L, 0, 120, 45, 13, 0);
        });
        java.util.function.BiConsumer<String, int[]> set = (id, at) -> server.runCommand("setblock " + at[0] + " " + (Y + at[1]) + " " + at[2] + " backrooms:home_" + (id.contains("[") ? id : id.contains("leaded") || id.contains("carpet") ? id : id + "[facing=north]"));
        for (int i = 0; i < one.length; i++) set.accept(one[i].replace("]", ",facing=north]"), new int[]{2 + i % 14 * 3, 0, 107 + i / 14 * 10});
        // the lounge: a sofa of three with its armchairs, a rug, a table on it, pictures, books, a fire
        for (int x = 3; x <= 7; x++) set.accept(x == 3 || x == 7 ? "red_armchair" : "red_sofa", new int[]{x, 0, 131});
        for (int x = 3; x < 8; x++) for (int z = 127; z < 130; z++) if (x != 5 || z != 128) set.accept("rug", new int[]{x, 0, z});
        set.accept("coffee_table", new int[]{5, 0, 128});
        for (int k = 0; k < 6; k++) set.accept("painting[art=" + k + ",facing=north]", new int[]{3 + k * 2, 2, 131});
        for (int x = 9; x < 12; x++) for (int y = 0; y < 2; y++) set.accept("bookshelf", new int[]{x, y, 131});
        // the dining room: a long table with chairs either side, a chandelier over it
        for (int x = 18; x < 22; x++) for (int z = 126; z < 128; z++) set.accept("dining_table", new int[]{x, 0, z});
        for (int x = 18; x < 22; x++) { set.accept("dining_chair", new int[]{x, 0, 128}); set.accept("dining_chair[facing=south]", new int[]{x, 0, 125}); }
        set.accept("chandelier", new int[]{20, 3, 127});
        set.accept("piano", new int[]{17, 0, 131}); set.accept("piano_stool", new int[]{17, 0, 130}); set.accept("fireplace", new int[]{20, 0, 131}); set.accept("wardrobe", new int[]{23, 0, 131});
        // three doorways and the leaded window, in a wall across the room
        String[] kinds = {"carved", "patchwork", "mint"};
        server.runOnServer(s -> { for (int x = 26; x < 44; x++) wall(s.overworld(), x, 129, 0); });
        for (int k = 0; k < 3; k++) for (int p = 0; p < 3; p++) set.accept("frame_" + kinds[k] + "[part=" + p + ",facing=north]", new int[]{28 + k * 4, p, 129});
        for (int x = 40; x < 42; x++) for (int y = 0; y < 2; y++) set.accept("leaded_window", new int[]{x, y + 1, 129});
        for (int x = 26; x < 44; x++) for (int z = 124; z < 129; z++) server.runCommand("setblock " + x + " " + (Y - 1) + " " + z + " backrooms:home_red_carpet");
        ctx.waitTicks(20);
        for (int i = 0; i < one.length; i++) shot(ctx, sp, 2.5 + i % 14 * 3 + 1.0, 105.4 + i / 14 * 10, 32, 24, "home_" + (i < 10 ? "0" : "") + i);
        shot(ctx, sp, 9.4, 125.2, 32, 12, "home_lounge");
        shot(ctx, sp, 9.5, 129.4, 25, 2, "home_books");
        shot(ctx, sp, 23.8, 123.4, 38, 12, "home_dining");
        shot(ctx, sp, 20.5, 129.0, 0, 6, "home_fire");
        shot(ctx, sp, 21.8, 124.0, 30, -22, "home_chandelier");
        shot(ctx, sp, 28.5, 125.6, 0, -2, "home_door_carved");
        shot(ctx, sp, 34.5, 125.2, 0, 0, "home_doors");
        shot(ctx, sp, 41.0, 126.6, 0, 6, "home_window");
    }

    /** Level 0 itself, as it is built: a few of its own rooms, looking down the longest way. */
    private static void real(ClientGameTestContext ctx, TestSingleplayerContext sp) {
        sp.getServer().runCommand("time set 6000");
        int n = 0;
        for (int k = 0; k < 6; k++) {
            int tile = net.lal.backrooms.BackroomsGenerator.TILE, tx = 60 + k * 9, tz = 40, bx = tx * tile, bz = tz * tile;
            double[] at = sp.getServer().computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++)
                    net.lal.backrooms.BackroomsGenerator.generateFloor(L, tx + i, tz + j, 0, 64, null, RandomSource.create(500 + tx * 4 + i * 2 + j));
                double[] best = null;
                int far = 0;
                for (int x = bx; x < bx + 2 * tile; x += 3)
                    for (int z = bz; z < bz + 2 * tile; z += 3)
                        for (int y = 62; y < 67; y++) {
                            BlockPos p = new BlockPos(x, y, z);
                            if (!L.getBlockState(p).is(BackroomsMod.LEVEL0_CARPET) || !L.getBlockState(p.above()).isAir() || !L.getBlockState(p.above(2)).isAir()) continue;
                            for (Direction d : Direction.Plane.HORIZONTAL) {
                                int m = 0;
                                while (m < 24 && L.getBlockState(p.above(2).relative(d, m + 1)).isAir()) m++;
                                if (m > far) { far = m; best = new double[]{x + .5, y + 1, z + .5, d.toYRot()}; }
                            }
                            break;
                        }
                return best;
            });
            if (at == null) continue;
            sp.getServer().runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().getFirst();
                p.teleportTo(s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0), at[0], at[1], at[2], Set.of(), (float) at[3] + 18, 2, false);
            });
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(20);
            if (k == 0) cost(ctx);
            ctx.takeScreenshot(TestScreenshotOptions.of("level0_" + k).withSize(1400, 860).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
            n++;
        }
        if (n == 0) throw new AssertionError("no carpet found anywhere in Level 0");
    }

    /** How long the game takes to draw the walls round the player up, against the same walls bare. */
    private static void cost(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            var L = mc.level;
            var out = net.fabricmc.fabric.api.client.renderer.v1.Renderer.get().mutableMesh();
            BlockPos at = mc.player.blockPosition();
            var walls = new java.util.ArrayList<BlockPos>();
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-32, -2, -32), at.offset(32, 6, 32)))
                if (BackroomsMod.WALLPAPERS.contains(L.getBlockState(p).getBlock()) || BackroomsMod.CROWNS.contains(L.getBlockState(p).getBlock()) || BackroomsMod.BASEBOARDS.contains(L.getBlockState(p).getBlock())) walls.add(p.immutable());
            var r = RandomSource.create(1);
            long t = 0;
            for (int go = 0; go < 6; go++) {
                t = System.nanoTime();
                for (BlockPos p : walls) {
                    var s = L.getBlockState(p);
                    mc.getModelManager().getBlockStateModelSet().get(s).emitQuads(out.emitter(), L, p, s, r, d -> d != null && L.getBlockState(p.relative(d)).isSolidRender());
                }
                t = System.nanoTime() - t;
                out.clear();
            }
            double us = t / 1000. / Math.max(1, walls.size());
            System.out.println("[look0] " + walls.size() + " wall blocks, " + String.format("%.1f", us) + " microseconds each, " + String.format("%.1f", t / 1e6) + " ms for all");
            if (us > 60) throw new AssertionError("the walls take " + us + " microseconds a block to draw up");
        });
    }

    static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, double x, double z, float yaw, float pitch, String name) {
        sp.getServer().runOnServer(s -> {
            var p = s.getPlayerList().getPlayers().getFirst();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(s.overworld(), x, Y, z, Set.of(), yaw, pitch, false);
        });
        ctx.waitTicks(6);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1400, 860).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
    }
}
