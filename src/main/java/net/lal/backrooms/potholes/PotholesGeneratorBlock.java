package net.lal.backrooms.potholes;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The Potholes Generator: the only way into the Potholes. Right-click it and the ground gives
 * way: a whole new Potholes is built far off, you drop into it, and the generator is left as a
 * manhole cover (use it again to go back down). The Potholes has a manhole of its own, by where
 * you arrive, that brings you back here. Ultra rare: no generator makes one; very rarely, one
 * turns up in a supply box.
 */
public class PotholesGeneratorBlock extends Block {
    public PotholesGeneratorBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        PotholesData data = PotholesData.get(server);
        if (data.containing(pos) >= 0) {
            player.sendOverlayMessage(Component.literal("Nothing happens. You're already as far down as this goes."));
            return InteractionResult.SUCCESS;
        }
        int index = data.nextIndex();
        player.sendOverlayMessage(Component.literal("The asphalt splits. Something enormous and hollow breathes out below..."));
        PotholesGenerator.Plan plan = PotholesGenerator.generate(server, index, server.getRandom());
        data.add(index, pos, plan.spawn);
        server.setBlock(pos, BackroomsMod.POTHOLES_MANHOLE.defaultBlockState(), Block.UPDATE_ALL);
        server.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6f, 0.5f);
        player.teleportTo(plan.spawn.getX() + 0.5, plan.spawn.getY(), plan.spawn.getZ() + 0.5);
        return InteractionResult.SUCCESS;
    }
}
