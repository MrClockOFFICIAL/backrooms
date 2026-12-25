package net.lal.backrooms.pools.client;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pools.PoolBlocks;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * The colour of pool water: bright turquoise over white tile (as in the photos), deep dark blue over
 * the dark blue tile of the dark pools; anywhere else, the ordinary water colour. Worked out per block
 * of water from what it lies on (the first solid block under it).
 */
public final class PoolWater {
    public static final int TURQUOISE = 0x3ED6C8, DARK_BLUE = 0x173A8E;
    private static final BlockTintSource VANILLA = BlockTintSources.water();

    private PoolWater() {}

    /** What colour water here should be, or -1 for the ordinary colour. */
    public static int tint(BlockAndTintGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos p = pos.mutable();
        for (int d = 1; d <= 14; d++) {
            p.setY(pos.getY() - d);
            BlockState s = level.getBlockState(p);
            if (!s.getFluidState().isEmpty() || s.isAir()) continue;
            Block b = s.getBlock();
            if (b == BackroomsMod.DARK_POOL_TILE || b == BackroomsMod.DARK_POOL_TILE_STAIRS || b == BackroomsMod.DARK_POOL_TILE_SLAB || b == BackroomsMod.DARK_POOL_LAMP
                    || b == PoolBlocks.BLUE_GLOW || b == PoolBlocks.TILE_BLUE || b == PoolBlocks.GROTTO) return DARK_BLUE;
            if (b == BackroomsMod.POOL_TILE || b == BackroomsMod.POOL_TILE_STAIRS || b == BackroomsMod.POOL_TILE_SLAB || b == BackroomsMod.POOL_FLOOR_LIGHT
                    || b == BackroomsMod.POOL_WALL_LIGHT || b == BackroomsMod.POOL_DRAIN || b == BackroomsMod.POOL_LIGHT || b == PoolBlocks.DRAIN || b == PoolBlocks.DEEP_DRAIN
                    || b == PoolBlocks.JET || b == PoolBlocks.TILE_CREAM || b == PoolBlocks.TILE_MINT || b == PoolBlocks.CHECKER || b == PoolBlocks.TILE_GLOW
                    || b == PoolBlocks.BALCONY || PoolBlocks.SLIDES.contains(b)) return TURQUOISE;
            return -1;
        }
        return -1;
    }

    public static void init() {
        BlockTintSource tint = new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return VANILLA.color(state);
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                int c = tint(level, pos);
                return c >= 0 ? 0xFF000000 | c : VANILLA.colorInWorld(state, level, pos);
            }

            @Override
            public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return VANILLA.colorAsTerrainParticle(state, level, pos);
            }
        };
        FluidModel.Unbaked water = new FluidModel.Unbaked(new Material(Identifier.withDefaultNamespace("block/water_still")),
                new Material(Identifier.withDefaultNamespace("block/water_flow")), new Material(Identifier.withDefaultNamespace("block/water_overlay")), tint);
        FluidRenderingRegistry.register(Fluids.WATER, Fluids.FLOWING_WATER, water);
    }
}
