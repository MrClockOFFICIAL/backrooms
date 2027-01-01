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
 * A length of yellow-painted pipe handrail running up a flight of stairs, on a post at the
 * edge of the step. {@code FACING} is the way the stairs go up; {@link #RIGHT}: the post is on
 * the right-hand edge going up (else the left). You walk past it.
 */
public class StairRailBlock extends HorizontalDirectionalBlock {
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty RIGHT =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("right");
    /** The top piece of the flight: the rail stops at this post, where it meets the guard rail. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty TOP =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("top");

    /** How its ends go on. {@link #LOW}: 0 on down the flight, 1 or 2 down a corner post to a rail one or two blocks lower, 3 back on itself. {@link #HIGH}: 0 on up, 1 level to a corner post, 2 up one, 3 stops at its post, 4 level round the corner to the next flight. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty LOW = net.minecraft.world.level.block.state.properties.IntegerProperty.create("low", 0, 3),
            HIGH = net.minecraft.world.level.block.state.properties.IntegerProperty.create("high", 0, 4);

    public StairRailBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RIGHT, false).setValue(TOP, false).setValue(LOW, 0).setValue(HIGH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, RIGHT, TOP, LOW, HIGH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        double x0 = state.getValue(RIGHT) ? 13 : 1;
        return MachineBlock.rotated(new double[]{x0, 0, 7, x0 + 2, 16, 9}, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
    }
}
