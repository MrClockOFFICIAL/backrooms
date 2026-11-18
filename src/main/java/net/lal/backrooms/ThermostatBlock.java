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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An old beige digital thermostat. Press it and it tells you the temperature. It is
 * always about 72°F in here. Almost always.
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

    public ThermostatBlock(BlockBehaviour.Properties props) {
        super(props, 5.5, 6, 10.5, 10, 1);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            RandomSource r = server.getRandom();
            String msg = r.nextInt(14) == 0 ? ODD[r.nextInt(ODD.length)]
                    : "The thermostat reads " + (71 + r.nextInt(3)) + "°F. Set to 72°F. The fan hums.";
            player.sendOverlayMessage(Component.literal(msg));
            server.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.3f, 1.8f);
        }
        return InteractionResult.SUCCESS;
    }
}
