package net.lal.backrooms.mixin;

import net.lal.backrooms.fun.client.FunClient;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** And with more still, your feet have somewhere to be. (Crouching stops them.) */
@Mixin(KeyboardInput.class)
public abstract class LedFeetMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void backrooms$led(CallbackInfo ci) {
        Vec2 v = FunClient.led(moveVector, keyPresses.shift());
        if (v != null) moveVector = v;
    }
}
