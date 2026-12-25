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
    /** Turned off at a light switch: stays dark until switched back on. */
    public static final BooleanProperty SWITCHED_OFF = BooleanProperty.create("switched_off");

    /** The look of the panel (the Level 0 update): 0 the old flat panel, 1 a square four-tube panel, 2 a round downlight, 3 a long slit, 4 and 5 a bare strip (along x, along z). */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty STYLE = net.minecraft.world.level.block.state.properties.IntegerProperty.create("style", 0, 5);

    public LightPanelBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(SWITCHED_OFF, false).setValue(STYLE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, SWITCHED_OFF, STYLE);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) && !state.getValue(SWITCHED_OFF)) level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
    }

    /** Whether this is a ceiling light a switch controls (steady or flickering). */
    public static boolean isSwitchable(BlockState state) {
        return state.getBlock() instanceof LightPanelBlock || state.getBlock() instanceof FlickeringLightBlock;
    }

    /** A light switch turns this light on or off; returns false if it isn't a light or is already that way. */
    public static boolean setSwitched(ServerLevel level, BlockPos pos, boolean on) {
        BlockState state = level.getBlockState(pos);
        if (!isSwitchable(state) || state.getValue(SWITCHED_OFF) == !on) return false;
        if (on) {
            level.setBlock(pos, state.setValue(SWITCHED_OFF, false).setValue(LIT, true), Block.UPDATE_ALL);
            if (state.getBlock() instanceof FlickeringLightBlock)                 // restart its flicker
                level.scheduleTick(pos, state.getBlock(), 20 + level.getRandom().nextInt(40));
        } else {
            level.setBlock(pos, state.setValue(SWITCHED_OFF, true).setValue(LIT, false), Block.UPDATE_ALL);
        }
        return true;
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
