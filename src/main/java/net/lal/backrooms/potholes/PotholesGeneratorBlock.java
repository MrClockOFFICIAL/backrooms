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
 * The Potholes Generator: right-click it and the ground gives way. You drop onto the lot at a place no other generator leads to, and the
 * generator is left as a manhole cover (use it again to go back down, and so can anybody else). A manhole by where you arrive brings you back
 * here. Ultra rare: no generator makes one; very rarely, one turns up in a supply box.
 */
public class PotholesGeneratorBlock extends Block {
    public static final net.lal.backrooms.LevelLinks.Link WAY = net.lal.backrooms.LevelLinks.way("potholes_generator", "overworld", "potholes", "A Potholes Generator; back up by the manhole it leaves", "one that's been placed", true);
    public static final net.lal.backrooms.LevelLinks.Link GRATE = net.lal.backrooms.LevelLinks.way("sewer_grate", "fisher_mill", "potholes", "The sewer grate in the flooded basement; back up by a manhole", "one in each mill", true);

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
        net.lal.backrooms.LevelLinks.by(player, WAY);
        enter(potholes, index, player);
        return InteractionResult.SUCCESS;
    }

    /** Puts the player where that way in comes out. */
    public static void enter(ServerLevel potholes, int index, Player player) {
        BlockPos spawn = Potholes.spawnOf(potholes, index);
        net.lal.backrooms.BackroomsDims.send(player, potholes, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, player.getYRot());
    }
}
