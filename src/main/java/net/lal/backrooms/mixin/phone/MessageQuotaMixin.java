package net.lal.backrooms.mixin.phone;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.momo.phone.PhoneBridge;

/** The message allowance: her chat does not use it (the same waved-through requests as the signal check). */
@Mixin(targets = "com.nathan.mobilenetworks.MobileNetworkData$MessageQuota", remap = false)
public abstract class MessageQuotaMixin {
    @Inject(method = "unlimited", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void momo$unlimited(CallbackInfoReturnable<Boolean> cir) {
        if (PhoneBridge.waving()) cir.setReturnValue(true);
    }
}
