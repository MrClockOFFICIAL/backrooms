package net.lal.backrooms.level94;

import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * A full-size milk van (2 x 6), its back full of crates of Almond Milk. Take a bottle (up to
 * {@link #MAX} from each van; the count is kept on its front-left block); the milkman somehow
 * keeps it stocked, a bottle at a time.
 */
public class MilkVanBlock extends VehicleBlock {
    public static final int MAX = 4;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 11);
    public static final IntegerProperty BOTTLES = IntegerProperty.create("bottles", 0, MAX);

    public MilkVanBlock(BlockBehaviour.Properties props) {
        super(props, 2, 6);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0).setValue(BOTTLES, MAX));
    }

    @Override
    protected IntegerProperty part() {
        return PART;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, BOTTLES);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(PART) == 0 && state.getValue(BOTTLES) < MAX;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource r) {
        if (r.nextInt(8) == 0) level.setBlock(pos, state.setValue(BOTTLES, state.getValue(BOTTLES) + 1), Block.UPDATE_CLIENTS);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockPos o = origin(pos, state);
        BlockState main = level.getBlockState(o);
        if (!main.is(this)) return InteractionResult.SUCCESS;
        int n = main.getValue(BOTTLES);
        if (n == 0) {
            player.sendOverlayMessage(Component.literal("The crates are empty. The milkman will be round again."));
            return InteractionResult.SUCCESS;
        }
        level.setBlock(o, main.setValue(BOTTLES, n - 1), Block.UPDATE_CLIENTS);
        if (!player.getInventory().add(new ItemStack(SanityItems.ALMOND_MILK))) player.spawnAtLocation((ServerLevel) level, new ItemStack(SanityItems.ALMOND_MILK));
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8f, 1.3f);
        level.playSound(null, pos, net.lal.backrooms.Snd.GLASS_HIT, SoundSource.BLOCKS, 0.5f, 1.6f);
        player.sendOverlayMessage(Component.literal("You take a cold bottle of Almond Milk from the crates."));
        return InteractionResult.SUCCESS;
    }
}
