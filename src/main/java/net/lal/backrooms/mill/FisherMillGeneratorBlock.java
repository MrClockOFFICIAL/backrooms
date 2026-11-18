package net.lal.backrooms.mill;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * The Fisher Mill Generator: build it into a wall at floor level and right-click it. It
 * caves in to a crawl hole, and somewhere on the other side of the wall is the Fisher Mill.
 */
public class FisherMillGeneratorBlock extends Block {
    public FisherMillGeneratorBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            Direction toward = Direction.fromYRot(player.getYRot()).getOpposite();    // the hole opens toward you
            FisherMillGenerator.Mill mill = FisherMillGenerator.generate(server, pos, toward, server.getRandom());
            if (mill == null) {
                player.sendOverlayMessage(Component.literal("There's no room for it here (it needs about 30 blocks of height)."));
                return InteractionResult.SUCCESS;
            }
            server.setBlock(pos, BackroomsMod.CRAWL_HOLE.defaultBlockState().setValue(CrawlHoleBlock.FACING, toward), Block.UPDATE_ALL);
            player.sendOverlayMessage(Component.literal("The wall crumbles into a low, dark hole. It smells of old flour."));
        }
        return InteractionResult.SUCCESS;
    }
}
