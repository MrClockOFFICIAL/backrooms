package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Furniture left in Level 0 where it doesn't belong (a chair, a desk, a filing cabinet...), in one
 * of four {@link Style}s: standing; clipped halfway through the wall behind it, at a skew; sunk
 * into the carpet; or knocked over. {@code FACING} is the way its front faces (out of the wall, for
 * a clipped one).
 */
public class PropBlock extends HorizontalDirectionalBlock {
    public enum Style implements StringRepresentable {
        STANDING, CLIPPED, SUNK, TOPPLED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Style> STYLE = EnumProperty.create("style", Style.class);
    private final double height;

    /** @param height how tall it stands, in pixels (its knocked-over and sunk shapes follow from it) */
    public PropBlock(BlockBehaviour.Properties props, double height) {
        super(props);
        this.height = Math.min(16, height);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STYLE, Style.STANDING));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STYLE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(STYLE)) {
            case STANDING -> Block.box(2, 0, 2, 14, height, 14);
            case SUNK -> Block.box(2, 0, 2, 14, Math.max(2, height - 7), 14);
            case TOPPLED -> Block.box(1, 0, 1, 15, 8, 15);
            case CLIPPED -> switch (state.getValue(FACING)) {          // the part still sticking out of the wall
                case NORTH -> Block.box(2, 0, 8, 14, height, 16);
                case SOUTH -> Block.box(2, 0, 0, 14, height, 8);
                case EAST -> Block.box(0, 0, 2, 8, height, 14);
                default -> Block.box(8, 0, 2, 16, height, 14);
            };
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(STYLE) == Style.SUNK ? Shapes.empty() : getShape(state, level, pos, ctx);
    }
}
