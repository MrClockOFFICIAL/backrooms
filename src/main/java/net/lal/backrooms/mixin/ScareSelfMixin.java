package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The puff of white your body goes up in would be right in the lens. */
@Mixin(LivingEntity.class)
public class ScareSelfMixin {
    @Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true)
    private void backrooms$noPuff(CallbackInfo ci) { if ((Object) this instanceof LocalPlayer && Scares.active()) ci.cancel(); }
}
