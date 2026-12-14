package net.lal.backrooms;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A bare tube hanging on two chains in the top air cell under a ceiling (the Level 0 update). {@code TILT} picks the model: 0 level, 1 and 2 slightly crooked, 3 and 4 very crooked. */
public class HangingTubeBlock extends Block {
    public static final IntegerProperty TILT = IntegerProperty.create("tilt", 0, 4);

    public HangingTubeBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(TILT, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TILT);
    }
}
