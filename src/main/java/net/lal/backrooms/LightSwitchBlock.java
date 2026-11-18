package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A light switch beside a doorway. Flip it and every ceiling light in the room (within
 * {@link #RADIUS} blocks) goes dark, and stays dark until it is flipped back on: then they
 * come back, the flickering ones flickering again. Anything else in the room can still
 * knock out the lights that are on.
 */
public class LightSwitchBlock extends WallFixtureBlock {
    public static final BooleanProperty ON = BlockStateProperties.POWERED;
    public static final int RADIUS = 7;

    public LightSwitchBlock(BlockBehaviour.Properties props) {
        super(props, 6.75, 3, 9.25, 7, 0.5);
        registerDefaultState(defaultBlockState().setValue(ON, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            boolean on = !state.getValue(ON);
            server.setBlock(pos, state.setValue(ON, on), Block.UPDATE_ALL);
            server.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, on ? 1.4f : 1.2f);
            switchRoom(server, pos, on);
        }
        return InteractionResult.SUCCESS;
    }

    /** Turns the ceiling lights around {@code pos} on or off; returns how many changed. */
    public static int switchRoom(ServerLevel level, BlockPos pos, boolean on) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-RADIUS, 0, -RADIUS), pos.offset(RADIUS, 13, RADIUS)))
            if (LightPanelBlock.setSwitched(level, p.immutable(), on)) n++;
        return n;
    }
}
