package net.lal.backrooms.fisher_mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A block's worth of a graffiti piece: a layer of spray paint a hair in front of the wall
 * behind it, so it goes over brick, concrete or sheet metal alike. {@code FACING} points out
 * of the wall; {@link #TILE} is which part of which piece (see {@link GraffitiPieces}). You
 * walk through it.
 */
public class GraffitiDecalBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty TILE = IntegerProperty.create("tile", 0, GraffitiPieces.TILES - 1);
    /** Where in its blocks the piece sits (see {@link GraffitiPieces#OFFSETS}), so pieces don't line up with the block grid. */
    public static final IntegerProperty OFFSET = IntegerProperty.create("offset", 0, GraffitiPieces.OFFSETS.length - 1);

    public GraffitiDecalBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TILE, 0).setValue(OFFSET, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TILE, OFFSET);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return MachineBlock.rotated(new double[]{0, 0, 15, 16, 16, 16}, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }
}
