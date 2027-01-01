package net.lal.backrooms.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.lal.backrooms.lights.client.BeamLights;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whoever holds a light is lit by it: their own hands, and them as others see them. */
@Mixin(EntityRenderer.class)
public abstract class HolderLightMixin {
    @ModifyReturnValue(method = "getPackedLightCoords", at = @At("RETURN"))
    private int backrooms$lit(int light, Entity e, float partial) {
        int own = BeamLights.onHolder(e);
        return own <= LightCoordsUtil.block(light) ? light : LightCoordsUtil.pack(own, LightCoordsUtil.sky(light));
    }
}
