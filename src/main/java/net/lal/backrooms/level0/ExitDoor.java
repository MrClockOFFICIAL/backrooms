package net.lal.backrooms.level0;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Exit's door (tools/make_level0_exit.py), flush in a wall: three blocks, {@code PART} 0 the lower door, 1 the upper door, 2 the green EXIT
 * sign over it. {@code REAL} is the one door in about three hundred sections that leads out; the others look exactly the same.
 * Opening either half is what does it (see {@link ExitDoors}).
 */
public class ExitDoor extends HorizontalDirectionalBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
    public static final BooleanProperty REAL = BooleanProperty.create("real");
    /** Swung open: the doorway is a glowing white nothing (no collision); walking into it does the door's work. */
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public ExitDoor(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(REAL, false).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, REAL, OPEN);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(PART) == 2 || state.getValue(OPEN)) return InteractionResult.PASS;     // the sign is only a sign
        if (level instanceof net.minecraft.server.level.ServerLevel sl) ExitDoors.swing(sl, pos.below(state.getValue(PART)));
        return InteractionResult.SUCCESS;
    }

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return state.getValue(OPEN) && state.getValue(PART) < 2 ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getCollisionShape(state, level, pos, ctx);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity e,
            net.minecraft.world.entity.InsideBlockEffectApplier fx, boolean precise) {
        if (state.getValue(OPEN) && state.getValue(PART) < 2 && e instanceof ServerPlayer sp && level instanceof net.minecraft.server.level.ServerLevel sl)
            ExitDoors.open(sl, pos, state, sp);
    }
}
