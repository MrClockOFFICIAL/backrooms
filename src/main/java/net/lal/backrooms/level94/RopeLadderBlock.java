package net.lal.backrooms.level94;

import net.minecraft.world.level.block.state.BlockBehaviour;

/** A rope ladder: hangs from the floating castle's rim all the way down to the ground. Climbable (it's in the climbable tag). */
public class RopeLadderBlock extends DecorBlock.Ghost {
    public RopeLadderBlock(BlockBehaviour.Properties props) {
        super(props, 2, 0, 7, 14, 16, 9);
    }
}
