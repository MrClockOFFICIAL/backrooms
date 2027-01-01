package net.lal.backrooms.fisher_mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.lal.backrooms.BackroomsMod;

/**
 * A ragged hole knocked through the bottom of a wall, just big enough to crawl into.
 * {@code FACING} is the side the hole opens onto. Use it to crawl through: a moment of
 * darkness, the scrape of the wall on your back, and you come out the other side.
 */
public class CrawlHoleBlock extends HorizontalDirectionalBlock {
    /** Which of Level 0's wallpapers is round the hole (as in {@link BackroomsMod#WALLPAPERS}), so it matches the wall it's in. */
    public static final IntegerProperty PAPER = IntegerProperty.create("paper", 0, 15);

    /** The mill's own side of it, in the new mills' white block; the old mills' (0) is in brick. */
    public static final int WHITE = 1;

    public CrawlHoleBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PAPER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PAPER);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction toward = ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, toward).setValue(PAPER, paperOf(ctx.getLevel(), ctx.getClickedPos(), toward));
    }

    /**
     * The wallpaper of the wall at {@code pos}: what's there now (a wall, its baseboard, a door frame),
     * or failing that what's beside it along the wall, or above it.
     */
    public static int paperOf(net.minecraft.world.level.Level level, BlockPos pos, Direction toward) {
        Direction side = toward.getClockWise();
        for (BlockPos q : new BlockPos[]{pos, pos.relative(side), pos.relative(side.getOpposite()), pos.above(), pos.relative(side, 2), pos.relative(side.getOpposite(), 2)}) {
            Block b = level.getBlockState(q).getBlock();
            int i = BackroomsMod.WALLPAPERS.indexOf(b);
            if (i < 0) i = BackroomsMod.BASEBOARDS.indexOf(b);
            if (i < 0) i = BackroomsMod.CROWNS.indexOf(b);
            if (i < 0) i = BackroomsMod.DOOR_FRAMES.indexOf(b);
            if (i >= 0 && i <= 13) return i;
        }
        return 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
            if (FisherMillPortal.crawl(server, sp, pos)) return InteractionResult.SUCCESS;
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
        level.playSound(null, from, MillSounds.CRAWL, SoundSource.PLAYERS, 1.0f, 1.05f);
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2, false, false));
        BlockPos at = exit.arrival();
        float yaw = exit.facing().toYRot();
        player.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), yaw, 0, false);    // [links: stays in the level]
        level.playSound(null, at, MillSounds.CRAWL, SoundSource.PLAYERS, 1.0f, 0.95f);
        player.sendOverlayMessage(Component.literal("You crawl through the hole in the wall..."));
    }
}
