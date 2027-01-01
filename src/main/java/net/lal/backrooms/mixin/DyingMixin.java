package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.DeathJumpscares;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player killed by one of the backrooms' creatures hears of the creature before the death itself. */
@Mixin(ServerPlayer.class)
public class DyingMixin {
    @Inject(method = "die", at = @At("HEAD"))
    private void backrooms$jumpscare(DamageSource source, CallbackInfo ci) { DeathJumpscares.dying((ServerPlayer) (Object) this, source); }
}
