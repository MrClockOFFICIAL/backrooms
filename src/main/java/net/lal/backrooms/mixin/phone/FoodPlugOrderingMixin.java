package net.lal.backrooms.mixin.phone;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.lal.backrooms.momo.phone.PhoneOrdering;

/** Nothing can be ordered in the backrooms: the entry points of FoodPlug do nothing there (see PhoneOrdering). */
@Mixin(targets = "com.nathan.mobilenetworks.FoodPlug", remap = false)
public abstract class FoodPlugOrderingMixin {
    @Inject(method = "send", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$send(@Coerce Object p, @Coerce Object a, @Coerce Object b, String c, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "doordash", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$doordash(@Coerce Object p, int i, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "talk", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$talk(@Coerce Object p, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "arrive", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$arrive(@Coerce Object p, @Coerce Object d, long t, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

}
