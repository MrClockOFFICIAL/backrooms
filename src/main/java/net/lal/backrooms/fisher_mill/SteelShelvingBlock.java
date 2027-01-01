package net.lal.backrooms.fisher_mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Steel Shelving: an open grey steel shelving unit two blocks wide and two tall, in four parts.
 * {@code FACING} points out of the wall it stands against; {@link #PART} 0 is the bottom block
 * on your left as you face it, 1 bottom right, 2 top left, 3 top right; {@link #LOAD} 0 empty,
 * 1 half full, 2 crammed. Placed by hand, it puts up the whole unit if there's room.
 */
public class SteelShelvingBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
    public static final IntegerProperty LOAD = IntegerProperty.create("load", 0, 2);

    public SteelShelvingBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(LOAD, 2));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, LOAD);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return MachineBlock.rotated(new double[]{0, 0, 2, 16, 16, 15}, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    /** Where a part goes, from the bottom-left block of a unit facing {@code facing}. */
    public static BlockPos partPos(BlockPos bottomLeft, Direction facing, int part) {
        return bottomLeft.relative(facing.getCounterClockWise(), part % 2).above(part / 2);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {
        if (level.isClientSide() || state.getValue(PART) != 0) return;
        Direction f = state.getValue(FACING);
        for (int p = 1; p < 4; p++) if (!level.getBlockState(partPos(pos, f, p)).canBeReplaced()) return;
        for (int p = 1; p < 4; p++) level.setBlock(partPos(pos, f, p), state.setValue(PART, p), Block.UPDATE_ALL);
    }

    /** Too much in the way to walk through: whoever's after you goes round it. */
    @Override
    protected boolean isPathfindable(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.pathfinder.PathComputationType t) {
        return MillBlocks.passable(s);
    }
}
