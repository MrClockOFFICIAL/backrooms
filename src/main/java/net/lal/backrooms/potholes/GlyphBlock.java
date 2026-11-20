package net.lal.backrooms.potholes;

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

/** A glyph cut into an obelisk's inner wall, faintly glowing. Eight shapes; none of them in any language. */
public class GlyphBlock extends HorizontalDirectionalBlock {
    public static final int KINDS = 8;
    public static final IntegerProperty GLYPH = IntegerProperty.create("glyph", 0, KINDS - 1);

    public GlyphBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GLYPH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, GLYPH);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(1, 1, 0, 15, 15, 0.5);
            case WEST -> Block.box(15.5, 1, 1, 16, 15, 15);
            case EAST -> Block.box(0, 1, 1, 0.5, 15, 15);
            default -> Block.box(1, 1, 15.5, 15, 15, 16);
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getClickedFace().getAxis().isHorizontal() ? ctx.getClickedFace() : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, f).setValue(GLYPH, ctx.getLevel().getRandom().nextInt(KINDS));
    }
}
