package net.lal.backrooms.mixin;

import net.lal.backrooms.fisher_mill.MillWhistle;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whatever has been called by the mill's whistle only walks there: none of its goals, and nothing of its own mind, until it's done. */
@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void backrooms$whistle(CallbackInfo ci) {
        Mob m = (Mob) (Object) this;
        if (!MillWhistle.tick(m)) return;
        ci.cancel();
        if (!m.isAlive()) return;
        m.getNavigation().tick();
        m.getMoveControl().tick();
        m.getLookControl().tick();
        m.getJumpControl().tick();
    }
}
