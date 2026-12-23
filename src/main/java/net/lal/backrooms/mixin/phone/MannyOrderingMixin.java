package net.lal.backrooms.mixin.phone;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.lal.backrooms.momo.phone.PhoneOrdering;

/** Nothing can be ordered in the backrooms: the entry points of MannyDeals do nothing there (see PhoneOrdering). */
@Mixin(targets = "com.nathan.mobilenetworks.MannyDeals", remap = false)
public abstract class MannyOrderingMixin {
    @Inject(method = "send", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$send(@Coerce Object p, @Coerce Object a, @Coerce Object b, String c, String d, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "summon", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$summon(@Coerce Object p, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "openTrade", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$openTrade(@Coerce Object p, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "trade", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$trade(@Coerce Object p, @Coerce Object a, @Coerce Object b, @Coerce Object c, @Coerce Object d, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "talk", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$talk(@Coerce Object p, @Coerce Object n, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

    @Inject(method = "arrive", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void momo$arrive(@Coerce Object p, @Coerce Object d, long t, CallbackInfo ci) {
        if (PhoneOrdering.blocks(p)) ci.cancel();
    }

}
