package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The steady Level 0 light. Always lit, except that something can knock it out for a
 * moment ({@link #disturb}); it then switches itself back on via a scheduled tick, so
 * a disturbance can never leave a light dead, even if the chunk unloads mid-flicker.
 */
public class LightPanelBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public LightPanelBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
    }

    /** Turns a lit panel (steady or flickering) off for {@code ticks}; returns false if there was none. */
    public static boolean disturb(ServerLevel level, BlockPos pos, int ticks) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LightPanelBlock) && !(state.getBlock() instanceof FlickeringLightBlock)) return false;
        if (!state.getValue(LIT)) return false;
        level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), ticks);
        return true;
    }
}
