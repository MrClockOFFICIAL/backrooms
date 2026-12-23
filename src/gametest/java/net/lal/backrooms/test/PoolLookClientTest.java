package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.ArchBlock;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pools.PoolStyle;
import net.lal.backrooms.pools.Poolrooms;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Stage 3 of the Deep Poolrooms redesign: the new tile, true-curve and sloped pieces, fake skylights, light patches, a beam and the rippling tile, in a test
 * room built far from anything (screenshots in screenshots/pr/). Also checks the hitboxes: a column is a round post, a ramp rises as it should.
 */
public class PoolLookClientTest implements FabricClientGameTest {
    private static final int OX = 6400, OY = 200, OZ = 6400;      // the room's corner: x 0..47, z 0..25, y -1 (floor) .. 8 (ceiling)

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        net.lal.backrooms.pools.PoolConfig.get().layout = "v1";
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("effect give @p water_breathing 99999 0 true");
            Poolrooms.pauseBuilding = true;
            String msg = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Poolrooms.KEY);
                build(L);
                return hitboxes();
            });
            System.out.println("[look] " + msg);
            shot(ctx, sp, server, "look_swatches_a", 8, 1.6, 7, 90, 0);
            shot(ctx, sp, server, "look_swatches_b", 8, 1.6, 19, 90, 0);
            shot(ctx, sp, server, "look_shapes", 20, 1.6, 22, 180, 8);
            shot(ctx, sp, server, "look_shapes_b", 40, 3.5, 22, 195, 14);
            shot(ctx, sp, server, "look_lights", 4, 2.0, 10, 270, 4);
            shot(ctx, sp, server, "look_lights_b", 44, 1.7, 3, 90, -4);
            shot(ctx, sp, server, "look_caustics", 12, 1.7, 14, 0, 6);
            shot(ctx, sp, server, "look_patch", 16, 1.7, 9, 180, 38);
            shot(ctx, sp, server, "look_sky_up", 16, 1.7, 7, 180, -62);
            shot(ctx, sp, server, "look_columns", 15, 1.6, 17, 180, 4);
            shot(ctx, sp, server, "look_ring", 28, 1.6, 16, 180, 10);
            server.runCommand("attribute @p minecraft:gravity base set 0");
            shot(ctx, sp, server, "look_sky_close", 8, 6.3, 5, 180, -75);
            shot(ctx, sp, server, "look_sky_close_b", 32, 6.3, 5, 180, -75);
            shot(ctx, sp, server, "look_sky_wall", 22, 3.7, 6, 180, 0);
            server.runCommand("attribute @p minecraft:gravity base set 0.08");
            shot(ctx, sp, server, "look_ring_in", 28, 1.6, 12, 180, 4);
        }
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, String name, double x, double y, double z, float yaw, float pitch) {
        server.runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            ServerLevel L = s.getLevel(Poolrooms.KEY);
            p.teleportTo(L, OX + x + 0.5, OY + y, OZ + z + 0.5, Set.of(), yaw, pitch, false);
        });
        ctx.waitTicks(50);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/pr")));
    }

    private static void put(ServerLevel L, int x, int y, int z, Block b) {
        L.setBlock(new BlockPos(OX + x, OY + y, OZ + z), b.defaultBlockState(), 2);
    }

    private static void put(ServerLevel L, int x, int y, int z, BlockState s) {
        L.setBlock(new BlockPos(OX + x, OY + y, OZ + z), s, 2);
    }

    private static void build(ServerLevel L) {
        Block T = PoolStyle.TILE;
        for (int x = -1; x <= 48; x++)
            for (int z = -1; z <= 26; z++)
                for (int y = -3; y <= 9; y++) {
                    boolean wall = x < 0 || x > 47 || z < 0 || z > 25 || y < 0 || y > 7;
                    put(L, x, y, z, wall ? (y >= 8 ? PoolStyle.LARGE : T) : Blocks.AIR);
                }
        // the west wall: the tile family, two rows of swatches (2 wide, 3 tall)
        Block[] sw = {PoolStyle.TILE, PoolStyle.STAINED, PoolStyle.CRACKED, PoolStyle.LARGE, PoolStyle.POOL_FLOOR, PoolStyle.COPING,
                PoolStyle.CREAM, PoolStyle.MINT, PoolStyle.GREY, PoolStyle.GREEN, PoolStyle.RIPPLE};
        for (int i = 0; i < sw.length; i++)
            for (int dz = 0; dz < 2; dz++)
                for (int y = 0; y < 3; y++) put(L, 0, y, 1 + i * 2 + dz, sw[i]);
        // columns: slender, round, fat (4 high each)
        for (int i = 0; i < 3; i++)
            for (int y = 0; y < 8; y++) put(L, 12 + i * 3, y, 12, PoolStyle.plan(PoolStyle.Plan.values()[i]));
        // a round tower from four convex pieces (2 x 2), a ring of concave ones (a round room cut into a block of tile)
        Direction[] disc = {Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.NORTH};
        for (int i = 0; i < 4; i++)
            for (int y = 0; y < 5; y++)
                put(L, 22 + i % 2, y, 11 + i / 2, PoolStyle.plan(PoolStyle.Plan.CURVE_OUT).defaultBlockState().setValue(PoolStyle.PlanBlock.FACING, disc[i]));
        for (int x = 26; x <= 29; x++)
            for (int z = 9; z <= 12; z++)
                for (int y = 0; y < 5; y++) {
                    boolean inner = x >= 27 && x <= 28 && z >= 10 && z <= 11;
                    if (z == 12 && (x == 27 || x == 28)) put(L, x, y, z, Blocks.AIR);                // the way in
                    else if (!inner) put(L, x, y, z, T);
                    else {
                        Direction f = x == 27 ? (z == 10 ? Direction.NORTH : Direction.WEST) : (z == 10 ? Direction.EAST : Direction.SOUTH);
                        put(L, x, y, z, PoolStyle.plan(PoolStyle.Plan.CURVE_IN).defaultBlockState().setValue(PoolStyle.PlanBlock.FACING, f));
                    }
                }
        // a low platform with rounded corners (slab edges)
        for (int x = 33; x <= 36; x++)
            for (int z = 10; z <= 13; z++) {
                boolean cx = x == 33 || x == 36, cz = z == 10 || z == 13;
                if (cx && cz) {
                    Direction f = x == 33 ? (z == 10 ? Direction.SOUTH : Direction.EAST) : (z == 10 ? Direction.WEST : Direction.NORTH);
                    put(L, x, 0, z, PoolStyle.plan(PoolStyle.Plan.SLAB_OUT).defaultBlockState().setValue(PoolStyle.PlanBlock.FACING, f));
                } else put(L, x, 0, z, PoolStyle.slab(PoolStyle.COPING).defaultBlockState());
            }
        // ramps and wedges
        String[] names = {"ramp", "ramp", "wedge", "wedge", "ramp_ceiling", "wedge_ceiling"};
        for (int i = 0; i < names.length; i++) {
            boolean ceil = names[i].endsWith("ceiling");
            put(L, 38 + i * 2, ceil ? 7 : 0, 17, PoolStyle.SLOPES.get(names[i]).defaultBlockState().setValue(PoolStyle.SlopeBlock.FACING, Direction.EAST));
        }
        // skylights in the ceiling (and one in the north wall), the patch each throws, a beam, and a sunken pool with the rippling tile above it
        Block[] sky = PoolStyle.SKY.toArray(new Block[0]);
        int[][] at = {{8, 5}, {16, 5}, {24, 5}, {32, 5}, {40, 5}};
        for (int i = 0; i < 5; i++) {
            put(L, at[i][0], 8, at[i][1], sky[i].defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN));
            if (i < 4) put(L, at[i][0], 0, at[i][1] + (i == 3 ? 3 : 1), PoolStyle.PATCHES.get(i).defaultBlockState().setValue(PoolStyle.FACE, Direction.UP));
        }
        for (int y = 0; y < 8; y++) put(L, 24, y, 5, PoolStyle.BEAM);
        put(L, 20, 4, -1, sky[0].defaultBlockState().setValue(PoolStyle.FACE, Direction.SOUTH));
        put(L, 22, 4, -1, sky[4].defaultBlockState().setValue(PoolStyle.FACE, Direction.SOUTH));
        put(L, 24, 4, -1, sky[3].defaultBlockState().setValue(PoolStyle.FACE, Direction.SOUTH));
        for (int x = 2; x <= 9; x++)
            for (int z = 20; z <= 24; z++) {
                put(L, x, -1, z, PoolStyle.POOL_FLOOR);
                put(L, x, -2, z, PoolStyle.POOL_FLOOR);
                for (int y = 0; y <= 0; y++) put(L, x, y, z, Blocks.AIR);
            }
        for (int x = 2; x <= 9; x++)
            for (int z = 20; z <= 24; z++) L.setBlock(new BlockPos(OX + x, OY - 1, OZ + z), Blocks.WATER.defaultBlockState(), 2);
        for (int x = 2; x <= 9; x++)
            for (int y = 0; y <= 3; y++) put(L, x, y, 25, PoolStyle.RIPPLE);
        // a grid of ceiling lights so the room reads
        for (int x = 4; x <= 44; x += 8)
            for (int z : new int[]{13, 21}) put(L, x, 8, z, sky[(x / 8 + z) % 2 == 0 ? 0 : 2].defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN));
        // hidden light under each ceiling skylight, so the glow reaches the floor (the generator will use its own invisible glow block)
        for (int x = 4; x <= 44; x += 4)
            for (int z : new int[]{5, 13, 21}) {
                put(L, x, 6, z, Blocks.LIGHT);
                put(L, x, 2, z, Blocks.LIGHT);
            }
        put(L, 5, 8, 22, PoolStyle.SKY.get(0).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN));
    }

    private static String hitboxes() {
        BlockState col = PoolStyle.plan(PoolStyle.Plan.COLUMN).defaultBlockState();
        var v = col.getShape(null, BlockPos.ZERO, CollisionContext.empty());
        // a column of apothem 5 px: its centre is solid and the corner of the block is not
        check(v.max(net.minecraft.core.Direction.Axis.X) < 0.82 && v.min(net.minecraft.core.Direction.Axis.X) > 0.18, "the column's hitbox is not a post: " + v);
        check(!v.isEmpty() && Shapes.joinIsNotEmpty(v, Shapes.box(0.45, 0.1, 0.45, 0.55, 0.9, 0.55), net.minecraft.world.phys.shapes.BooleanOp.AND), "the column is not solid in the middle");
        check(!Shapes.joinIsNotEmpty(v, Shapes.box(0, 0, 0, 0.1, 1, 0.1), net.minecraft.world.phys.shapes.BooleanOp.AND), "the column fills its corner");
        BlockState ramp = PoolStyle.SLOPES.get("ramp").defaultBlockState().setValue(PoolStyle.SlopeBlock.FACING, Direction.EAST);
        var r = ramp.getShape(null, BlockPos.ZERO, CollisionContext.empty());
        check(Shapes.joinIsNotEmpty(r, Shapes.box(0.9, 0.0, 0.2, 0.95, 0.9, 0.8), net.minecraft.world.phys.shapes.BooleanOp.AND), "the ramp is not tall at its high end");
        check(!Shapes.joinIsNotEmpty(r, Shapes.box(0.0, 0.2, 0.2, 0.1, 0.9, 0.8), net.minecraft.world.phys.shapes.BooleanOp.AND), "the ramp is tall at its low end");
        BlockState south = ramp.setValue(PoolStyle.SlopeBlock.FACING, Direction.SOUTH);
        var rs = south.getShape(null, BlockPos.ZERO, CollisionContext.empty());
        check(Shapes.joinIsNotEmpty(rs, Shapes.box(0.2, 0.0, 0.9, 0.8, 0.9, 0.95), net.minecraft.world.phys.shapes.BooleanOp.AND), "the ramp facing south is not high on its south side");
        check(BackroomsMod.arch(PoolStyle.TILE, ArchBlock.Shape.CORNER) != null, "no arch pieces in the new tile");
        check(PoolStyle.stairs(PoolStyle.TILE) != null && PoolStyle.slab(PoolStyle.GREEN) instanceof SlabBlock, "no stairs or slabs");
        return "hitboxes ok; " + PoolStyle.ALL.size() + " new blocks";
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
