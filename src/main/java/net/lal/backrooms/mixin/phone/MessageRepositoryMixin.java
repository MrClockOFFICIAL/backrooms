package net.lal.backrooms.mixin.phone;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.lal.backrooms.momo.phone.PhoneBridge;

/** Where a player's answer to her is stored: refused as "Not delivered" in the overworld before any RDD has opened in the world. */
@Mixin(targets = "com.nathan.mobilenetworks.messages.MessageRepository", remap = false)
public abstract class MessageRepositoryMixin {
    @Inject(method = "reply", at = @At("HEAD"), require = 0, remap = false)
    private void momo$reply(String player, String chat, String text, CallbackInfoReturnable<Object> cir) {
        PhoneBridge.checkReply(player, chat);
    }
}
