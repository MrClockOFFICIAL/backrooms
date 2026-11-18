package net.lal.backrooms.mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A ragged hole knocked through the bottom of a wall, just big enough to crawl into.
 * {@code FACING} is the side the hole opens onto. Use it to crawl through: a moment of
 * darkness, the scrape of the wall on your back, and you come out the other side.
 */
public class CrawlHoleBlock extends HorizontalDirectionalBlock {
    public CrawlHoleBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
            FisherMills.Exit exit = FisherMills.get(server).exitFor(pos);
            if (exit == null) {
                sp.sendOverlayMessage(Component.literal("Just a hole in the wall. It doesn't go anywhere."));
                return InteractionResult.SUCCESS;
            }
            crawl(server, sp, pos, exit);
        }
        return InteractionResult.SUCCESS;
    }

    public static void crawl(ServerLevel level, ServerPlayer player, BlockPos from, FisherMills.Exit exit) {
        level.playSound(null, from, SoundEvents.GRAVEL_STEP, SoundSource.PLAYERS, 1.0f, 0.7f);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2, false, false));
        BlockPos at = exit.arrival();
        float yaw = exit.facing().toYRot();
        player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), yaw, 0, false);
        level.playSound(null, at, SoundEvents.GRAVEL_STEP, SoundSource.PLAYERS, 1.0f, 0.6f);
        player.sendOverlayMessage(Component.literal("You crawl through the hole in the wall..."));
    }
}
