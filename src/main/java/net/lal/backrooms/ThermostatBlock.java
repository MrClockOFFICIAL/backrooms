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
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * An old beige digital thermostat. Press it and it tells you the temperature. It is
 * always about 72°F in here. Almost always. While Momo is near and only watching or
 * following, the thermostats around her and around the person she is after show
 * {@code MOMO} instead ({@link #MOMO}), and go back to 72° a couple of seconds after
 * she leaves or turns hostile.
 */
public class ThermostatBlock extends WallFixtureBlock {
    private static final String[] ODD = {
            "The display reads --°F.",
            "The display reads 72°F. You don't remember pressing anything.",
            "The display reads 72°F. It is set to 72°F. It has always been set to 72°F.",
            "The display reads 0°F, then 72°F.",
            "The display flickers. HELLO.",
            "The buttons do nothing.",
            "The display reads 98.6°F."};

    public static final BooleanProperty MOMO = BooleanProperty.create("momo");

    public ThermostatBlock(BlockBehaviour.Properties props) {
        super(props, 5.3, 5.8, 10.7, 10.2, 1.4);
        registerDefaultState(defaultBlockState().setValue(MOMO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MOMO);
    }

    /** Stays on MOMO while she is still close by and only watching or following; then back to 72°. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(MOMO)) return;
        boolean still = !level.getEntitiesOfClass(net.lal.backrooms.momo.MomoEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(32), m -> m.isAlive() && watching(m)).isEmpty();
        if (still) level.scheduleTick(pos, this, 40);
        else level.setBlock(pos, state.setValue(MOMO, false), Block.UPDATE_ALL);
    }

    private static boolean watching(net.lal.backrooms.momo.MomoEntity m) {
        var st = m.brainState();
        return st == net.lal.backrooms.momo.ai.MomoState.OBSERVING || st == net.lal.backrooms.momo.ai.MomoState.STALKING;
    }

    /** Every thermostat within {@code radius} (around head height) shows MOMO for the next few seconds. */
    public static int showMomoAround(ServerLevel level, BlockPos centre, int radius) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(centre.offset(-radius, -1, -radius), centre.offset(radius, 2, radius))) {
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof ThermostatBlock)) continue;
            if (!s.getValue(MOMO)) {
                level.setBlock(p, s.setValue(MOMO, true), Block.UPDATE_ALL);
                level.scheduleTick(p.immutable(), s.getBlock(), 40);
            }
            n++;
        }
        return n;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            RandomSource r = server.getRandom();
            String msg = state.getValue(MOMO) ? "The display reads: MOMO" : r.nextInt(14) == 0 ? ODD[r.nextInt(ODD.length)]
                    : "The thermostat reads " + (71 + r.nextInt(3)) + "°F. Set to 72°F. The fan hums.";
            player.sendOverlayMessage(Component.literal(msg));
            server.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.3f, 1.8f);
        }
        return InteractionResult.SUCCESS;
    }
}
