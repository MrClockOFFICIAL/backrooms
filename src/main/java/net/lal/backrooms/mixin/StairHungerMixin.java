package net.lal.backrooms.mixin;

import net.lal.backrooms.longstair.Perils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** In the endless staircase's mist you hardly get hungry. */
@Mixin(Player.class)
public class StairHungerMixin {
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float backrooms$mist(float by) { return (Object) this instanceof ServerPlayer p ? by * (float) (1 - .85 * Perils.mist(p)) : by; }
}
