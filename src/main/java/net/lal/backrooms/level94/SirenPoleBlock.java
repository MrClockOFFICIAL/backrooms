package net.lal.backrooms.level94;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.sounds.SoundSource;

/** A wooden pole with horn speakers at the top. By day the town's tune plays out of them now and then (see {@link Level94}); knock on one and it honks. */
public class SirenPoleBlock extends DecorBlock {
    public SirenPoleBlock(BlockBehaviour.Properties props) {
        super(props, 6, 0, 6, 10, 16, 10);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) level.playSound(null, pos.above(2), Level94Sounds.HONK, SoundSource.BLOCKS, 1.5f, 0.9f + level.getRandom().nextFloat() * 0.3f);
        return InteractionResult.SUCCESS;
    }
}
