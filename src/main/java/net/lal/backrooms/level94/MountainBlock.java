package net.lal.backrooms.level94;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The transparent mountain the castle stands on. Stage 0 is invisible (but solid); the nearer you are, the more it shows,
 * up to stage 3, which is glass. {@link MountainFade} sets the stages.
 */
public class MountainBlock extends TransparentBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);

    public MountainBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STAGE);
    }
}
