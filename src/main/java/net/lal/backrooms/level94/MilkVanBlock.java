package net.lal.backrooms.level94;

import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A milk van, its back full of crates of Almond Milk. Take a bottle (up to {@link #MAX} from each
 * van); the milkman somehow keeps it stocked, a bottle at a time.
 */
public class MilkVanBlock extends DecorBlock {
    public static final int MAX = 4;
    public static final IntegerProperty BOTTLES = IntegerProperty.create("bottles", 0, MAX);

    public MilkVanBlock(BlockBehaviour.Properties props) {
        super(props, 2, 0, 0, 14, 16, 16);
        registerDefaultState(defaultBlockState().setValue(BOTTLES, MAX));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BOTTLES);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(BOTTLES) < MAX;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (r.nextInt(8) == 0) level.setBlock(pos, state.setValue(BOTTLES, state.getValue(BOTTLES) + 1), Block.UPDATE_CLIENTS);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        int n = state.getValue(BOTTLES);
        if (n == 0) {
            player.sendOverlayMessage(Component.literal("The crates are empty. The milkman will be round again."));
            return InteractionResult.SUCCESS;
        }
        level.setBlock(pos, state.setValue(BOTTLES, n - 1), Block.UPDATE_CLIENTS);
        if (!player.getInventory().add(new ItemStack(SanityItems.ALMOND_MILK))) player.spawnAtLocation((ServerLevel) level, new ItemStack(SanityItems.ALMOND_MILK));
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8f, 1.3f);
        level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.5f, 1.6f);
        player.sendOverlayMessage(Component.literal("You take a cold bottle of Almond Milk from the crates."));
        return InteractionResult.SUCCESS;
    }
}
