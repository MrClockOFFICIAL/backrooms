package net.lal.backrooms.mixin;

import net.lal.backrooms.clock.client.TownMachines;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In the clock town's thirteenth hour the sky has no colour ({@link TownMachines#attribute}). */
@Mixin(EnvironmentAttributeProbe.class)
public abstract class TownSkyMixin {
    @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
    private <V> void backrooms$grey(EnvironmentAttribute<V> a, float pt, CallbackInfoReturnable<V> cir) {
        V v = cir.getReturnValue(), n = TownMachines.attribute(a, v);
        if (n != v) cir.setReturnValue(n);
    }
}
