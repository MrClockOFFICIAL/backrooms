package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.panel.Creatures;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** Kinds of creature an admin has turned off for this world don't come into it. (What's saved in it already does.) */
@Mixin(ServerLevel.class)
public abstract class MaySpawnMixin {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void backrooms$may(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (!Creatures.may((ServerLevel) (Object) this, e)
                || e instanceof net.lal.backrooms.facility.Asked a && !a.backrooms$asked() && !net.lal.backrooms.facility.Tough.mayAppear(e, (ServerLevel) (Object) this, e.getX(), e.getY(), e.getZ())) cir.setReturnValue(false);
    }
}
