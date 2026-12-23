package net.lal.backrooms.mixin.phone;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.lal.backrooms.momo.phone.PhoneOrdering;

/** Nothing can be ordered in the backrooms: the entry points of SccShop do nothing there (see PhoneOrdering). */
@Mixin(targets = "com.nathan.mobilenetworks.SccShop", remap = false)
public abstract class ShopOrderingMixin {
    @Inject(method = "open", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$open(@Coerce Object p, @Coerce Object e, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

}
