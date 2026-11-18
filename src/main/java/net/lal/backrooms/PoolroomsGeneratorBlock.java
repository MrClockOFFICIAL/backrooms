package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Poolrooms Generator: place it on the floor of a backrooms section and right-click it. A
 * round hole opens around it and a spiral staircase winds down to new poolrooms below
 * (see {@link PoolroomsGenerator}). It is used up.
 */
public class PoolroomsGeneratorBlock extends Block {
    public PoolroomsGeneratorBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            Integer floor = PoolroomsGenerator.backroomsFloorUnder(server, pos);
            String msg;
            if (floor == null) msg = "This only works on the floor of the backrooms.";
            else if (!PoolroomsGenerator.roomBelow(server, floor))
                msg = "There's no room below: the poolrooms need about 24 blocks under this floor (build the backrooms higher).";
            else if (PoolroomsGenerator.floorBelow(server, pos, floor))
                msg = "There's another floor of the backrooms right underneath. The poolrooms won't fit.";
            else {
                PoolroomsGenerator.generate(server, pos, server.getRandom());
                msg = "The floor gives way. Somewhere below, water laps against tile...";
            }
            player.sendOverlayMessage(Component.literal(msg));
        }
        return InteractionResult.SUCCESS;
    }
}
