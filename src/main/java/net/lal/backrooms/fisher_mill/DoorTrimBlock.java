package net.lal.backrooms.fisher_mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Painted steel trim in a doorway: pipe-sized posts up the sides ({@link #POST_A} on the
 * west or north side, {@link #POST_B} east or south) and a header bar across the top
 * ({@link #TOP}). {@code AXIS} is the way you walk through. You walk through it.
 */
public class DoorTrimBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty POST_A = BooleanProperty.create("post_a"), POST_B = BooleanProperty.create("post_b"),
            TOP = BooleanProperty.create("top");

    public DoorTrimBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(POST_A, true).setValue(POST_B, true).setValue(TOP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, POST_A, POST_B, TOP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        boolean z = state.getValue(AXIS) == Direction.Axis.Z;
        VoxelShape v = Shapes.empty();
        if (state.getValue(POST_A)) v = Shapes.or(v, z ? Block.box(0, 0, 6, 2, 16, 10) : Block.box(6, 0, 0, 10, 16, 2));
        if (state.getValue(POST_B)) v = Shapes.or(v, z ? Block.box(14, 0, 6, 16, 16, 10) : Block.box(6, 0, 14, 10, 16, 16));
        if (state.getValue(TOP)) v = Shapes.or(v, z ? Block.box(0, 14, 6, 16, 16, 10) : Block.box(6, 14, 0, 10, 16, 16));
        return v.isEmpty() ? Block.box(6, 0, 6, 10, 2, 10) : v;
    }
}
