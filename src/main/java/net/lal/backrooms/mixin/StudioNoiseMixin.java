package net.lal.backrooms.mixin;

import net.lal.backrooms.studio.StudioNoise;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Studio's foley rooms and radio booths hear what is played in them. */
@Mixin(ServerLevel.class)
public class StudioNoiseMixin {
    @Inject(method = "playSeededSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V", at = @At("TAIL"))
    private void backrooms$heard(Entity from, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed, CallbackInfo ci) {
        StudioNoise.heard((ServerLevel) (Object) this, from, x, y, z, sound, source, volume, pitch);
    }
}
