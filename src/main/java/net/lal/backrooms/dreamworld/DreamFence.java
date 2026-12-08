package net.lal.backrooms.dreamworld;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** A dreamwood fence: joins other dreamwood fences and anything solid. */
public class DreamFence extends FenceBlock {
    public DreamFence(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    public boolean connectsTo(BlockState state, boolean sturdy, Direction dir) {
        return state.getBlock() instanceof DreamFence || sturdy;
    }
}
