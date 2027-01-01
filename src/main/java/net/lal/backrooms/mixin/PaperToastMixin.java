package net.lal.backrooms.mixin;

import net.lal.backrooms.achieve.client.PaperToast;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** This mod's achievements come up on paper; everyone else's are left as they are. */
@Mixin(AdvancementToast.class)
public abstract class PaperToastMixin {
    @Shadow @Final private AdvancementHolder advancement;
    @Shadow @Final private ItemStack iconItem;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void backrooms$paper(GuiGraphicsExtractor g, Font font, long age, CallbackInfo ci) {
        if (!PaperToast.ours(advancement)) return;
        PaperToast.draw(g, font, age, advancement, iconItem);
        ci.cancel();
    }

    @Inject(method = "getSoundEvent", at = @At("HEAD"), cancellable = true)
    private void backrooms$rustle(CallbackInfoReturnable<SoundEvent> to) { if (PaperToast.ours(advancement)) to.setReturnValue(PaperToast.UNFOLD); }
}
