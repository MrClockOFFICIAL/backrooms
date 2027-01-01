package net.lal.backrooms.fisher_mill;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A straight run of pipe or duct along any axis: rusted pipe (thin) or pale grey duct (thick). */
public class PipeBlock extends RotatedPillarBlock {
    private final VoxelShape x, y, z;

    public PipeBlock(BlockBehaviour.Properties props, double radius) {
        super(props);
        double a = 8 - radius, b = 8 + radius;
        x = Block.box(0, a, a, 16, b, b);
        y = Block.box(a, 0, a, b, 16, b);
        z = Block.box(a, a, 0, b, b, 16);
    }

    /** Too much in the way to walk through: whoever's after you goes round it. */
    @Override
    protected boolean isPathfindable(BlockState s, net.minecraft.world.level.pathfinder.PathComputationType t) { return MillBlocks.passable(s); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(AXIS)) {
            case X -> x;
            case Z -> z;
            default -> y;
        };
    }
}
