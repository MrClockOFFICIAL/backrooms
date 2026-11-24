package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The welcome billboard by Motion's arrival plaza: a board 4 blocks wide and 2 tall, its face toward
 * {@code FACING}. Part {@code row * 4 + col}: row 0 on top, col 0 at the reader's left.
 */
public class BillboardBlock extends DecorBlock {
    public static final int W = 4, H = 2;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, W * H - 1);

    public BillboardBlock(BlockBehaviour.Properties props) {
        super(props, 0, 0, 7, 16, 16, 9);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    /** Puts up the whole board: {@code topLeft} is the reader's top-left block. */
    public static void place(Level level, BlockPos topLeft, Direction facing, Block block, int flags) {
        Direction right = facing.getCounterClockWise();                    // the reader faces the board, so their right is the board's left
        for (int row = 0; row < H; row++)
            for (int col = 0; col < W; col++)
                level.setBlock(topLeft.relative(right, col).below(row),
                        block.defaultBlockState().setValue(FACING, facing).setValue(PART, row * W + col), flags);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return super.getShape(state, level, pos, ctx);
    }
}
