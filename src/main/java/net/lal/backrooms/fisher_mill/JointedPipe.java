package net.lal.backrooms.fisher_mill;

import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pipe that can also bend and branch. With none of {@link #TO} set it's a straight run along its axis, as it always was; otherwise it goes
 * from its middle to each side that is set, with a fitting there. {@link MillPipes} sets them once a mill is built, so that no pipe just stops.
 */
public class JointedPipe extends PipeBlock {
    public static final Map<Direction, BooleanProperty> TO = net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION;
    private final VoxelShape[] shapes = new VoxelShape[64];

    public JointedPipe(BlockBehaviour.Properties props, double radius) {
        super(props, radius);
        BlockState s = defaultBlockState();
        for (BooleanProperty b : TO.values()) s = s.setValue(b, false);
        registerDefaultState(s);
        double a = 8 - radius, b = 8 + radius;
        for (int k = 1; k < 64; k++) {
            VoxelShape v = Block.box(a, a, a, b, b, b);
            for (Direction d : Direction.values())
                if ((k >> d.ordinal() & 1) != 0)
                    v = Shapes.or(v, Block.box(d == Direction.WEST ? 0 : a, d == Direction.DOWN ? 0 : a, d == Direction.NORTH ? 0 : a,
                            d == Direction.EAST ? 16 : b, d == Direction.UP ? 16 : b, d == Direction.SOUTH ? 16 : b));
            shapes[k] = v;
        }
    }

    /** Too much in the way to walk through: whoever's after you goes round it. */
    @Override
    protected boolean isPathfindable(BlockState s, net.minecraft.world.level.pathfinder.PathComputationType t) { return MillBlocks.passable(s); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        TO.values().forEach(builder::add);
    }

    /** Whether the pipe goes to its cell's edge on this side. */
    public static boolean goes(BlockState s, Direction d) {
        boolean any = false;
        for (BooleanProperty b : TO.values()) any |= s.getValue(b);
        return any ? s.getValue(TO.get(d)) : s.getValue(AXIS) == d.getAxis();
    }

    /** The same pipe going to just these sides. */
    static BlockState going(BlockState s, Set<Direction> sides) {
        for (Direction d : Direction.values()) s = s.setValue(TO.get(d), sides.contains(d));
        return s;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        int k = 0;
        for (Direction d : Direction.values()) if (state.getValue(TO.get(d))) k |= 1 << d.ordinal();
        return k == 0 ? super.getShape(state, level, pos, ctx) : shapes[k];
    }
}
