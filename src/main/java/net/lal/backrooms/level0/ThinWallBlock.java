package net.lal.backrooms.level0;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Photo's walls: six pixels thick, down the middle of the block, reaching to whichever sides they go on to. */
public class ThinWallBlock extends Block {
    /** Which sides it reaches: 1 north, 2 east, 4 south, 8 west. */
    public static final IntegerProperty SIDES = IntegerProperty.create("sides", 1, 15);
    /** 1: the lowest block of a wall, with the skirting board. */
    public static final IntegerProperty LOW = IntegerProperty.create("low", 0, 1);
    private static final VoxelShape[] SHAPE = new VoxelShape[16];

    static {
        for (int m = 0; m < 16; m++) {
            VoxelShape s = Block.box(5, 0, 5, 11, 16, 11);
            if ((m & 1) != 0) s = Shapes.or(s, Block.box(5, 0, 0, 11, 16, 5));
            if ((m & 2) != 0) s = Shapes.or(s, Block.box(11, 0, 5, 16, 16, 11));
            if ((m & 4) != 0) s = Shapes.or(s, Block.box(5, 0, 11, 11, 16, 16));
            if ((m & 8) != 0) s = Shapes.or(s, Block.box(0, 0, 5, 5, 16, 11));
            SHAPE[m] = s;
        }
    }

    public ThinWallBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(SIDES, 10).setValue(LOW, 0));
    }

    /** The bit of {@link #SIDES} for a direction. */
    public static int bit(Direction d) {
        return switch (d) { case NORTH -> 1; case EAST -> 2; case SOUTH -> 4; case WEST -> 8; default -> 0; };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIDES, LOW);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(SIDES, ctx.getHorizontalDirection().getAxis() == Direction.Axis.Z ? 10 : 5);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE[state.getValue(SIDES)];
    }
}
