package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The odd door: a mint-green door with a round window, two blocks tall, set against a wall. In
 * Level 0 it opens onto Level 94; in Level 94, the same door stands at the edge of the town square,
 * and leads back out to where you came in.
 */
public class Level94DoorBlock extends DecorBlock {
    public Level94DoorBlock(BlockBehaviour.Properties props) {
        super(props, 0, 0, 13, 16, 16, 16);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) Level94.useDoor(server, sp, pos, state);
        return InteractionResult.SUCCESS;
    }
}
