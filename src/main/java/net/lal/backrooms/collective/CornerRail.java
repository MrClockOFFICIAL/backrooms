package net.lal.backrooms.collective;

import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A rail round an outside corner. */
public class CornerRail extends DecorBlock {
    public CornerRail(BlockBehaviour.Properties props) { super(props, 0, 0, 14, 16, 16, 16); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.or(super.getShape(state, level, pos, ctx), super.getShape(state.setValue(FACING, state.getValue(FACING).getClockWise()), level, pos, ctx));
    }
}
