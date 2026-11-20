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
 * way: a new Potholes opens in the Potholes dimension, you drop into the middle of it, and the
 * generator is left as a manhole cover (use it again to go back down). The Potholes has a
 * manhole of its own, by where you arrive, that brings you back here. Ultra rare: no generator
 * makes one; very rarely, one turns up in a supply box.
 */
public class PotholesGeneratorBlock extends Block {
    /** Chunks built round the way in before you arrive (the rest follows you round). */
    public static final int ARRIVAL_RADIUS = 3;

    public PotholesGeneratorBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        ServerLevel potholes = server.getServer().getLevel(PotholesData.DIMENSION);
        PotholesData data = PotholesData.get(server);
        if (potholes == null) {
            player.sendOverlayMessage(Component.literal("Nothing happens. (The Potholes dimension is missing from this world.)"));
            return InteractionResult.SUCCESS;
        }
        if (level.dimension() == PotholesData.DIMENSION) {
            player.sendOverlayMessage(Component.literal("Nothing happens. You're already as far down as this goes."));
            return InteractionResult.SUCCESS;
        }
        int index = data.nextIndex();
        data.add(level.dimension(), pos);
        player.sendOverlayMessage(Component.literal("The asphalt splits. Something enormous and hollow breathes out below..."));
        server.setBlock(pos, BackroomsMod.POTHOLES_MANHOLE.defaultBlockState(), Block.UPDATE_ALL);
        server.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6f, 0.5f);
        enter(potholes, index, player);
        return InteractionResult.SUCCESS;
    }

    /** Builds what's round the way in, if it isn't yet, and puts the player there. */
    public static void enter(ServerLevel potholes, int index, Player player) {
        BlockPos spawn = PotholesGenerator.spawnOf(index);
        PotholesBuilder.buildAround(potholes, index, spawn, ARRIVAL_RADIUS);
        player.teleportTo(potholes, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, java.util.Set.of(), player.getYRot(), 0, false);
    }
}
