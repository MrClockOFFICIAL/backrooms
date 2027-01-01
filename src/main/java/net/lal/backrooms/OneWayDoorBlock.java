package net.lal.backrooms;

import net.lal.backrooms.studio.Studio;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Basement's iron door [ANSWER 16 Dec: "a door that is always one-way"]: it opens easily, and behind it is a stair up to the Abandoned Studio.
 * Once it has been used it closes and locks behind whoever went through: the door is walled over (the first of them to use it is the last). Never opens from the other side
 * (there is no door on the other side).
 */
public class OneWayDoorBlock extends DoorBlock {
    public OneWayDoorBlock(BlockBehaviour.Properties p) {
        super(BlockSetType.IRON, p);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel L) || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        BlockPos low = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        L.playSound(null, low, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1f, 0.9f);
        net.minecraft.core.Direction inward = state.getValue(FACING).getOpposite();          // the door faces the room; the stair is behind it
        p.teleportTo(L, low.getX() + 0.5 + inward.getStepX() * 1.2, low.getY() + 0.5, low.getZ() + 0.5 + inward.getStepZ() * 1.2, java.util.Set.of(), inward.toYRot(), 0, false);    // [links: stays in the level]
        p.sendOverlayMessage(Component.literal("The door shuts behind you. Stairs, going up."));
        // it shuts behind you, and is a wall again
        BlockState wall = BackroomsMod.BASEMENT_WALL.defaultBlockState();
        L.setBlock(low, wall, 3);
        L.setBlock(low.above(), wall, 3);
        L.playSound(null, low, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1f, 0.7f);
        return InteractionResult.SUCCESS;
    }
}
