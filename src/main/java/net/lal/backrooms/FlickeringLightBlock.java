package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A Level 0 fluorescent panel with a failing ballast: lit most of the time, then
 * every so often it cuts out for a few ticks, often stuttering several times in a
 * row before settling. Runs on scheduled ticks, so it needs no redstone.
 */
public class FlickeringLightBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public FlickeringLightBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(LightPanelBlock.SWITCHED_OFF, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, LightPanelBlock.SWITCHED_OFF, LightPanelBlock.STYLE);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, 20 + level.getRandom().nextInt(60));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LightPanelBlock.SWITCHED_OFF)) return;    // switched off: no flicker until switched on
        int next;
        if (net.lal.backrooms.panel.PanelConfig.steady()) {
            if (!state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, 100);
            return;
        }
        if (state.getValue(LIT)) {
            if (random.nextInt(3) == 0) {
                level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
                next = 2 + random.nextInt(7);           // off for a blink
            } else {
                next = 10 + random.nextInt(50);         // steady for a while
            }
        } else {
            level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
            if (random.nextInt(3) == 0) level.playSound(null, pos, LevelSounds.LIGHT_STUTTER, net.minecraft.sounds.SoundSource.BLOCKS, 0.35f + random.nextFloat() * 0.25f, 0.9f + random.nextFloat() * 0.2f);   // now and then you hear it catch
            // 60%: stutter again almost immediately, otherwise stay on
            next = random.nextInt(100) < 60 ? 2 + random.nextInt(5) : 20 + random.nextInt(80);
        }
        level.scheduleTick(pos, this, next);
    }
}
