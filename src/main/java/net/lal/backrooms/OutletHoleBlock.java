package net.lal.backrooms;

import net.lal.backrooms.fisher_mill.CrawlHoleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The baseboard where a loose outlet burst off: a ragged little hole with a tangle of old wiring,
 * in the wall's own wallpaper and baseboard ({@code PAPER}, as for crawl holes). {@code FACING}
 * is the side it opens onto.
 */
public class OutletHoleBlock extends HorizontalDirectionalBlock {
    public static final IntegerProperty PAPER = CrawlHoleBlock.PAPER;

    public OutletHoleBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(PAPER, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PAPER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) player.sendOverlayMessage(Component.literal("Frayed wires, and a dark gap behind the wall. Something small lived in there."));
        return InteractionResult.SUCCESS;
    }
}
