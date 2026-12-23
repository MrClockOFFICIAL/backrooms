package net.lal.backrooms.mixin.phone;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.momo.phone.PhoneBridge;

/** Mobile Networks' Messages entry point (by name: it is not on our compile path). Lets reading Messages and answering her through where she can be texted. */
@Mixin(targets = "com.nathan.mobilenetworks.MessagesNetwork", remap = false)
public abstract class MessagesNetworkMixin {
    @Inject(method = "request", at = @At("HEAD"), require = 0, remap = false)
    private static void momo$begin(@Coerce Object payload, @Coerce Object ctx, CallbackInfo ci) {
        PhoneBridge.begin(payload, ctx);
    }

    @Inject(method = "request", at = @At("RETURN"), require = 0, remap = false)
    private static void momo$end(@Coerce Object payload, @Coerce Object ctx, CallbackInfo ci) {
        PhoneBridge.end();
    }

    /** "Needs the phone and data coverage": waved through for the requests {@link PhoneBridge} approves. */
    @Inject(method = "online", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$online(@Coerce Object player, CallbackInfoReturnable<Boolean> cir) {
        if (PhoneBridge.waving()) cir.setReturnValue(true);
    }
}
