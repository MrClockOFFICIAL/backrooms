package net.lal.backrooms.mixin;

import net.lal.backrooms.fun.client.FunClient;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With enough of the Afterparty's smoke in you, turning round takes longer. */
@Mixin(MouseHandler.class)
public abstract class SlowTurnMixin {
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"))
    private void backrooms$slow(double seconds, CallbackInfo ci) {
        double k = FunClient.turning();
        if (k < 1) { accumulatedDX *= k; accumulatedDY *= k; }
    }
}
