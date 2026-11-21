package net.lal.backrooms.level94;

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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A shaped piece of Level 94's set dressing (a car, a sign, an armchair...) that faces a way. Its shape is one box, turned with it. */
public class DecorBlock extends HorizontalDirectionalBlock {
    private final VoxelShape north, south, east, west;

    /** The box (pixels), as it is facing north; clamped to the block. */
    public DecorBlock(BlockBehaviour.Properties props, double x0, double y0, double z0, double x1, double y1, double z1) {
        super(props);
        y1 = Math.min(16, y1);
        z0 = Math.max(0, z0);
        z1 = Math.min(16, z1);
        x0 = Math.max(0, x0);
        x1 = Math.min(16, x1);
        north = Block.box(x0, y0, z0, x1, y1, z1);
        south = Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
        east = Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
        west = Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> south;
            case EAST -> east;
            case WEST -> west;
            default -> north;
        };
    }

    /** For things you walk past without bumping (a lamp, say), an empty collision. */
    public static class Ghost extends DecorBlock {
        public Ghost(BlockBehaviour.Properties props, double x0, double y0, double z0, double x1, double y1, double z1) {
            super(props, x0, y0, z0, x1, y1, z1);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return Shapes.empty();
        }
    }
}
