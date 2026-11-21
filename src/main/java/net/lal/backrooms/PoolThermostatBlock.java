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
import net.minecraft.world.phys.BlockHitResult;

/** The poolrooms' water thermostat: a white-and-teal waterproof unit. The water is always 82°F. Nearly always. */
public class PoolThermostatBlock extends WallFixtureBlock {
    private static final String[] ODD = {
            "Water temperature: --°F.",
            "Water temperature: 82°F. Set to 82°F. The pump hums somewhere below you.",
            "The display shows a single slow wave, over and over.",
            "Water temperature: 98.6°F.",
            "Water temperature: 82°F. Chlorine: none. Bather load: 1.",
            "The buttons are wet. The display is blank."};

    public PoolThermostatBlock(BlockBehaviour.Properties props) {
        super(props, 5.3, 5.8, 10.7, 10.2, 1.4);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            RandomSource r = server.getRandom();
            String msg = r.nextInt(12) == 0 ? ODD[r.nextInt(ODD.length)] : "Water temperature: " + (81 + r.nextInt(3)) + "°F. Set to 82°F.";
            player.sendOverlayMessage(Component.literal(msg));
            server.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.3f, 1.9f);
        }
        return InteractionResult.SUCCESS;
    }
}
