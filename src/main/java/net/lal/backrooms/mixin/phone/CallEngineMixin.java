package net.lal.backrooms.mixin.phone;

import java.util.UUID;

import net.lal.backrooms.momo.phone.PhoneCalls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Answering or declining a call: if it is hers it ends there, and the phone's own calls never hear of it. */
@Mixin(targets = "com.nathan.mobilenetworks.calls.CallEngine", remap = false)
public abstract class CallEngineMixin {
    @Inject(method = {"answer", "reject"}, at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void momo$touched(UUID player, UUID call, long now, CallbackInfo ci) {
        if (PhoneCalls.touched(player, call)) ci.cancel();
    }
}
