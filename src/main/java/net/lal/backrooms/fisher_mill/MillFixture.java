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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What was left in the mill when everybody went: the pipes and cables under the ceilings, the blowers' silencers, red steps on castors, a fire door
 * hanging by one roller, pails, heaps of paper. In {@link #KIND}, in the order tools/make_mill_objects.py has them.
 */
public class MillFixture extends HorizontalDirectionalBlock {
    public static final int CONDUIT = 0, JUNCTION = 1, COIL = 2, RED_MAIN = 3, SILENCER = 4, STEPS = 7, ELBOW = 8, FIRE_DOOR = 9, DRAG = 10, DRAG_START = 11, PAILS = 12, HEAP = 13, RIBBON = 14, SEAT = 15, GRAIN_HEAP = 16, CONDUIT_END = 17, RED_MAIN_END = 19;
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 20);

    private static double[] box(int kind) {
        return switch (kind) {
            case CONDUIT, JUNCTION, COIL, CONDUIT_END, CONDUIT_END + 1 -> new double[]{1, 11, 0, 15, 16, 16};
            case RED_MAIN, RED_MAIN_END, RED_MAIN_END + 1 -> new double[]{5.5, 9, 0, 10.5, 16, 16};
            case SILENCER, SILENCER + 1, SILENCER + 2 -> new double[]{1.8, 0, 4.6, 8.2, 16, 11};
            case STEPS -> new double[]{2, 0, 1.5, 14, 14, 14};
            case ELBOW -> new double[]{3.6, 0, 4.4, 16, 14, 11.6};
            case FIRE_DOOR -> new double[]{0, 0, 11.5, 16, 16, 16};
            case PAILS -> new double[]{1, 0, 1, 15, 6, 15};
            case SEAT -> new double[]{1.5, 0, 3.5, 14.5, 10, 13.5};
            case GRAIN_HEAP -> new double[]{0, 0, 0, 16, 8, 16};
            default -> new double[]{0, 0, 0, 16, 1, 16};
        };
    }

    public MillFixture(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KIND, STEPS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, KIND);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return MachineBlock.rotated(box(s.getValue(KIND)), s.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        int k = s.getValue(KIND);
        return k >= SILENCER && k <= FIRE_DOOR || k == SEAT ? getShape(s, level, pos, c) : Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    /** Too much in the way to walk through: whoever's after you goes round it. */
    @Override
    protected boolean isPathfindable(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.pathfinder.PathComputationType t) {
        return MillBlocks.passable(s);
    }
}
