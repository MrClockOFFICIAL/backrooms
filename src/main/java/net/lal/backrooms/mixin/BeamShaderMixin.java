package net.lal.backrooms.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.lal.backrooms.lights.client.BeamShaders;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds carried light to the game's world shaders as they load. */
@Mixin(ShaderManager.class)
public abstract class BeamShaderMixin {
    @Inject(method = "loadConfigs", at = @At("HEAD"))
    private static void backrooms$check(ResourceManager files, CallbackInfoReturnable<?> ci) {
        BeamShaders.check(files);
    }

    @ModifyExpressionValue(method = {"loadShader", "loadInclude"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
    private static String backrooms$edit(String text, @Local(argsOnly = true) Identifier file) {
        return BeamShaders.edit(file, text);
    }
}
