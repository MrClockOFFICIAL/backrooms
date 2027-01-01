package net.lal.backrooms.mixin;

import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While you're held by something that isn't there, you don't walk on blind. */
@Mixin(KeyboardInput.class)
public class ScareInputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void backrooms$held(CallbackInfo ci) {
        if (!Scares.unreal()) return;
        keyPresses = Input.EMPTY;
        moveVector = Vec2.ZERO;
    }
}
