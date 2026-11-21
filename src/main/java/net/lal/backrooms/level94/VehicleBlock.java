package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A full-size vehicle, standing across several blocks: {@code width} wide and {@code length} long,
 * each block one {@code part} of it (part = j * width + i, i across, j from the front back), all
 * facing the same way ({@code FACING} is the way its nose points). Part 0 is the front-left block.
 */
public abstract class VehicleBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);
    public final int width, length;

    protected VehicleBlock(BlockBehaviour.Properties props, int width, int length) {
        super(props);
        this.width = width;
        this.length = length;
    }

    protected abstract IntegerProperty part();

    public int partOf(BlockState s) {
        return s.getValue(part());
    }

    /** Where part 0 is, given any part. */
    public BlockPos origin(BlockPos pos, BlockState s) {
        int p = partOf(s), i = p % width, j = p / width;
        Direction f = s.getValue(FACING), right = f.getClockWise(), back = f.getOpposite();
        return pos.relative(right, -i).relative(back, -j);
    }

    /** All its blocks, from part 0 at {@code origin}. */
    public static void place(Level level, BlockPos origin, Direction facing, VehicleBlock b, int flags) {
        Direction right = facing.getClockWise(), back = facing.getOpposite();
        for (int j = 0; j < b.length; j++)
            for (int i = 0; i < b.width; i++)
                level.setBlock(origin.relative(right, i).relative(back, j),
                        b.defaultBlockState().setValue(FACING, facing).setValue(b.part(), j * b.width + i), flags);
    }

    /** Whether there's room for it, all of it, from {@code origin}. */
    public static boolean fits(Level level, BlockPos origin, Direction facing, VehicleBlock b) {
        Direction right = facing.getClockWise(), back = facing.getOpposite();
        for (int j = 0; j < b.length; j++)
            for (int i = 0; i < b.width; i++) {
                BlockPos q = origin.relative(right, i).relative(back, j);
                if (!level.getBlockState(q).isAir() || !level.getBlockState(q.above()).isAir()) return false;
            }
        return true;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getHorizontalDirection();
        return fits(ctx.getLevel(), ctx.getClickedPos(), f, this) ? defaultBlockState().setValue(FACING, f) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide()) place(level, pos, state.getValue(FACING), this, Block.UPDATE_ALL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** A 1930s sedan: 2 x 5. */
    public static class Car extends VehicleBlock {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 9);

        public Car(BlockBehaviour.Properties props) {
            super(props, 2, 5);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
        }

        @Override
        protected IntegerProperty part() {
            return PART;
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, PART);
        }
    }

    /** The Fisher Mill's rusted forklift: 2 x 3 (forks, mast, cab). Dead: it goes nowhere. */
    public static class Forklift extends VehicleBlock {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);

        public Forklift(BlockBehaviour.Properties props) {
            super(props, 2, 3);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
        }

        @Override
        protected IntegerProperty part() {
            return PART;
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, PART);
        }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
                                                                       net.minecraft.world.phys.BlockHitResult hit) {
            if (!level.isClientSide())
                player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(level.getRandom().nextBoolean()
                        ? "The tyres are flat and the controls are rusted solid." : "No key. It's not going anywhere."));
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
    }
}
