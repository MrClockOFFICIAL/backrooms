package net.lal.backrooms.mixin.phone;

import net.lal.backrooms.momo.phone.client.PhoneFxClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "momo is typing..." in the phone's Messages: in her chat, and on her row in the list. */
@Mixin(targets = "com.nathan.mobilenetworks.client.MessagesScreen", remap = false)
public abstract class MessagesScreenMixin {
    @Inject(method = "thread", at = @At("TAIL"), require = 0, remap = false)
    private void momo$thread(@Coerce Object g, CallbackInfo ci) {
        PhoneFxClient.drawThread(this, g);
    }

    @Inject(method = "chatRow", at = @At("TAIL"), require = 0, remap = false)
    private void momo$row(@Coerce Object g, @Coerce Object summary, int y, int a, int b, CallbackInfo ci) {
        PhoneFxClient.drawRow(this, g, summary, y);
    }
}
