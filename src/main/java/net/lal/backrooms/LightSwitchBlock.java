package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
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
 * A light switch beside a doorway. Only about one in ten of the ones you find is wired to
 * anything ({@link #WIRED}): flip one of those and every ceiling light in the room (within
 * {@link #RADIUS} blocks) goes dark, and stays dark until it is flipped back on (then they
 * come back, the flickering ones flickering again). The rest click and flip and do
 * nothing. Ones you place yourself are always wired.
 */
public class LightSwitchBlock extends WallFixtureBlock {
    public static final BooleanProperty ON = BlockStateProperties.POWERED;
    public static final BooleanProperty WIRED = BooleanProperty.create("wired");
    public static final int RADIUS = 7;
    /** Share of the switches the generator places that actually work. */
    public static final float WIRED_CHANCE = 0.1f;

    public LightSwitchBlock(BlockBehaviour.Properties props) {
        super(props, 6.75, 3, 9.25, 7, 1.2);
        registerDefaultState(defaultBlockState().setValue(ON, true).setValue(WIRED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON, WIRED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            boolean on = !state.getValue(ON);
            server.setBlock(pos, state.setValue(ON, on), Block.UPDATE_ALL);
            server.playSound(null, pos, LevelSounds.LIGHT_SWITCH, SoundSource.BLOCKS, 0.7f, on ? 1.05f : 0.93f);
            if (state.getValue(WIRED) && switchRoom(server, pos, on) > 0 && !on && net.lal.backrooms.Strata.of(server, pos.getY()) == net.lal.backrooms.Strata.LEVEL0) net.lal.backrooms.achieve.Feats.dark(player, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Turns the ceiling lights around {@code pos} on or off; returns how many changed. */
    public static int switchRoom(ServerLevel level, BlockPos pos, boolean on) {
        if (net.lal.backrooms.home.Home.in(level)) return net.lal.backrooms.home.HomeThings.switched(level, pos, on);     // (a room's switch works that room)
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-RADIUS, 0, -RADIUS), pos.offset(RADIUS, net.lal.backrooms.offices.Offices.in(level, pos.getY()) ? 4 : 13, RADIUS)))
            if (LightPanelBlock.setSwitched(level, p.immutable(), on)) n++;
        return n;
    }
}
