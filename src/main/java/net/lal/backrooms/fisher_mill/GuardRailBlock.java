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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The yellow pipe guard rail round a stair opening, on posts on the floor, just in from its edge.
 * {@code FACING} points at the opening; the rail stands along that edge, at the same height and on
 * the same line as the handrail coming up the flight, so the two join at the top step.
 */
public class GuardRailBlock extends HorizontalDirectionalBlock {
    /** How it goes on to the left and right, facing the opening: 0 on along, 1 to a corner post where a flight's rail comes in, 2 back on itself, 3 into the rail across it. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty LEFT = net.minecraft.world.level.block.state.properties.IntegerProperty.create("left", 0, 3),
            RIGHT = net.minecraft.world.level.block.state.properties.IntegerProperty.create("right", 0, 3);
    /** A second rail on the right-hand edge as well ({@link #RIGHT} is then that one's far end). */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty CORNER = net.minecraft.world.level.block.state.properties.BooleanProperty.create("corner");

    public GuardRailBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEFT, 0).setValue(RIGHT, 0).setValue(CORNER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEFT, RIGHT, CORNER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape one = MachineBlock.rotated(new double[]{0, 0, 1, 16, 16, 3}, state.getValue(FACING));
        return state.getValue(CORNER) ? net.minecraft.world.phys.shapes.Shapes.or(one, MachineBlock.rotated(new double[]{0, 0, 1, 16, 16, 3}, state.getValue(FACING).getClockWise())) : one;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
    }
}
