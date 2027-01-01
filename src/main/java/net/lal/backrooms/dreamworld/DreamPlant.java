package net.lal.backrooms.dreamworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small plant that stands on anything with a firm top: grass, flowers, the sapling. */
public class DreamPlant extends VegetationBlock {
    private final VoxelShape shape;

    public DreamPlant(BlockBehaviour.Properties props) {
        this(props, 12);
    }

    public DreamPlant(BlockBehaviour.Properties props, double height) {
        super(props);
        shape = net.minecraft.world.level.block.Block.box(2, 0, 2, 14, height, 14);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shape.move(state.getOffset(pos));
    }
}
