package net.lal.backrooms.mixin;

import net.lal.backrooms.facility.Wear;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What went off leaves its mark on the reinforced blocks round it. */
@Mixin(ServerExplosion.class)
abstract class ScorchMixin {
    @Inject(method = "explode", at = @At("TAIL"))
    private void backrooms$scorch(CallbackInfoReturnable<Integer> cir) {
        ServerExplosion e = (ServerExplosion) (Object) this;
        if (e.radius() >= 2) Wear.blast(e.level(), e.center(), e.radius() * 1.4f);
    }
}
