package net.lal.backrooms;

import net.minecraft.world.level.block.state.BlockBehaviour;

/** A wall outlet: a small, slightly yellowed duplex plate fixed low on a wall, just above the baseboard. */
public class OutletBlock extends WallFixtureBlock {
    public OutletBlock(BlockBehaviour.Properties props) {
        super(props, 6.5, 3.5, 9.5, 8.5, 0.9);
    }
}
