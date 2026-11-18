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
 * Backrooms Generator: place it, then right-click it. It builds a 66x66 section of
 * Level 0 around itself (see {@link BackroomsGenerator}), is used up in the
 * process, and drops the player into the middle of it.
 */
public class GeneratorBlock extends Block {
    public GeneratorBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            BackroomsGenerator.Layout layout = BackroomsGenerator.generate(server, pos, server.getRandom(), false);
            BlockPos spawn = layout.spawn;
            player.teleportTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
            player.sendOverlayMessage(Component.literal("You noclipped out of reality..."));
        }
        return InteractionResult.SUCCESS;
    }
}
