package net.lal.backrooms.mill;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of the mill's abandoned machinery: roller mills, blowers, sifters, gearboxes,
 * tanks, hoppers, electrical panels, purifiers, motors and more, plus the racks, shelves,
 * crates and benches of the storage rooms. All rusted solid. Try to use one and it clunks and
 * does nothing. {@code FACING} is the way its front faces.
 */
public class MachineBlock extends HorizontalDirectionalBlock {
    public enum Kind {
        ROLLER_MILL(new double[][]{{1, 0, 1, 15, 14, 15}}),
        BLOWER(new double[][]{{1, 0, 2, 15, 13, 14}}),
        SIFTER(new double[][]{{0, 0, 1, 16, 16, 15}}),
        GEARBOX(new double[][]{{1, 0, 2, 16, 12, 14}}),
        TANK(new double[][]{{3, 0, 3, 13, 16, 13}}),
        HOPPER(new double[][]{{2, 5, 2, 14, 16, 14}, {6, 0, 6, 10, 5, 10}}),
        PANEL(new double[][]{{3, 2, 12, 13, 14, 16}}),
        PURIFIER(new double[][]{{0, 0, 2, 16, 12, 14}}),
        BAG_PACKER(new double[][]{{2, 0, 2, 14, 16, 14}}),
        MOTOR(new double[][]{{2, 0, 3, 16, 9, 13}}),
        ELEVATOR(new double[][]{{3, 0, 3.5, 13, 16, 12}}),
        DUST_COLLECTOR(new double[][]{{3, 0, 3, 13, 16, 13}}),
        SCALE(new double[][]{{1, 0, 1, 15, 2, 15}, {11, 2, 11, 15, 16, 15}}),
        BELT_WHEEL(new double[][]{{1, 0, 4, 15, 16, 12}}),
        // storage and tools
        PIPE_RACK(true, new double[][]{{0, 0, 2, 16, 16, 14}}),
        TOOL_RACK(true, new double[][]{{0, 1, 14, 16, 15, 16}}),
        WORKBENCH(true, new double[][]{{0, 0, 0, 16, 14, 16}}),
        SHELF(true, new double[][]{{0, 0, 2, 16, 16, 14}}),
        CRATE(true, new double[][]{{1, 0, 1, 15, 14, 15}}),
        DRUM(true, new double[][]{{2.5, 0, 2.5, 13.5, 15, 13.5}}),
        SACKS(true, new double[][]{{0, 0, 0, 16, 8, 16}});

        final double[][] boxes;     // facing north
        public final boolean storage;

        Kind(double[][] boxes) {
            this(false, boxes);
        }

        Kind(boolean storage, double[][] boxes) {
            this.storage = storage;
            this.boxes = boxes;
        }
    }

    private static final String[] NOTHING = {"It's rusted solid. It doesn't work.", "Something inside it clunks. Nothing happens.",
            "The switch won't move.", "Flour dust sifts out of it. That's all.", "It hasn't run since 1949."};
    private static final String[] JUNK = {"Nothing in it but dust.", "Everything on it has rusted together.", "It won't budge.",
            "Old flour and mouse droppings.", "The tools are rusted to the hooks."};

    public final Kind kind;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public MachineBlock(BlockBehaviour.Properties props, Kind kind) {
        super(props);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape v = Shapes.empty();
            for (double[] b : kind.boxes) v = Shapes.or(v, rotated(b, d));
            shapes.put(d, v.optimize());
        }
    }

    /** A box given for a north-facing block, turned to face {@code d}. */
    static VoxelShape rotated(double[] b, Direction d) {
        double x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];
        return switch (d) {
            case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> Block.box(x0, y0, z0, x1, y1, z1);
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.get(state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            RandomSource r = server.getRandom();
            server.playSound(null, pos, kind.storage ? SoundEvents.WOOD_HIT : SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 0.8f, 0.5f + r.nextFloat() * 0.2f);
            String[] lines = kind.storage ? JUNK : NOTHING;
            player.sendOverlayMessage(Component.literal(lines[r.nextInt(lines.length)]));
        }
        return InteractionResult.SUCCESS;
    }
}
