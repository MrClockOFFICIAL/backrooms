package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.lal.backrooms.facility.Asked;
import net.lal.backrooms.facility.Tough;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A creature kept in a containment cell doesn't just stop being there, either. A creature that would jump into a sealed room out of nowhere stays where it was. */
@Mixin(Entity.class)
public abstract class AppearMixin implements Asked {
    @Shadow private Vec3 position;
    @Shadow public int tickCount;
    @Shadow public abstract Level level();
    @Unique private boolean backrooms$asked;

    @Override public void backrooms$ask() { backrooms$asked = true; }
    @Override public boolean backrooms$asked() { return backrooms$asked; }

    @Inject(method = "discard()V", at = @At("HEAD"), cancellable = true)
    private void backrooms$leave(CallbackInfo ci) {
        if (level() != null && !level().isClientSide() && !net.lal.backrooms.facility.CellEntity.mayGo((Entity) (Object) this)) ci.cancel();
    }

    @Inject(method = "setPosRaw(DDD)V", at = @At("HEAD"), cancellable = true)
    private void backrooms$jump(double x, double y, double z, CallbackInfo ci) {
        if (tickCount == 0 || position == null || position.distanceToSqr(x, y, z) < Tough.JUMP * Tough.JUMP || level() == null || level().isClientSide()) return;
        if (!Tough.mayJump((Entity) (Object) this, level(), x, y, z)) ci.cancel();
    }
}
