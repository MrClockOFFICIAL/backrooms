package net.lal.backrooms.mixin.phone;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.lal.backrooms.momo.phone.PhoneOrdering;

/** Nothing can be ordered in the backrooms: the entry points of DoorDash do nothing there (see PhoneOrdering). */
@Mixin(targets = "com.nathan.mobilenetworks.DoorDash", remap = false)
public abstract class DoorDashOrderingMixin {
    @Inject(method = "order", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$order(@Coerce Object p, @Coerce Object a, @Coerce Object b, @Coerce Object c, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "talk", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$talk(@Coerce Object p, @Coerce Object n, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

}
