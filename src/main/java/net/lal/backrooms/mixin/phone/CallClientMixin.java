package net.lal.backrooms.mixin.phone;

import net.lal.backrooms.momo.phone.client.PhoneFxClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With the phone on silent, her call shows but doesn't ring. */
@Mixin(targets = "com.nathan.mobilenetworks.client.CallClient", remap = false)
public abstract class CallClientMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$silent(String sound, boolean loop, CallbackInfo ci) {
        if (PhoneFxClient.silent && PhoneFxClient.herCall) ci.cancel();
    }
}
