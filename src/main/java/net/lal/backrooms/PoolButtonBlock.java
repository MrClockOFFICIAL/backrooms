package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A stainless push button on the wall by a pool, the kind that starts the jets. It
 * presses in with a clunk and springs back. Nothing ever happens.
 */
public class PoolButtonBlock extends WallFixtureBlock {
    public static final BooleanProperty PRESSED = BlockStateProperties.POWERED;
    private static final String[] ODD = {
            "Somewhere far off, a pump starts. Then stops.",
            "The water goes very still.",
            "You hear the jets start in a pool you can't see.",
            "The button stays pressed a moment too long."};

    public PoolButtonBlock(BlockBehaviour.Properties props) {
        super(props, 6.5, 4, 9.5, 7, 1.0);
        registerDefaultState(defaultBlockState().setValue(PRESSED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PRESSED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(PRESSED)) return InteractionResult.CONSUME;
        if (level instanceof ServerLevel server) {
            RandomSource r = server.getRandom();
            server.setBlock(pos, state.setValue(PRESSED, true), Block.UPDATE_ALL);
            server.scheduleTick(pos, this, r.nextInt(25) == 0 ? 40 : 12);
            server.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.5f, 0.75f);
            player.sendOverlayMessage(Component.literal(r.nextInt(15) == 0 ? ODD[r.nextInt(ODD.length)] : "Nothing happens."));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(PRESSED)) return;
        level.setBlock(pos, state.setValue(PRESSED, false), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.4f, 0.8f);
    }
}
