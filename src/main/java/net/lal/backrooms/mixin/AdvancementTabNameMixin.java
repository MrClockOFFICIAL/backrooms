package net.lal.backrooms.mixin;

import net.lal.backrooms.achieve.client.PaperToast;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The mod's tab is called The Backrooms (the game would call it after its first achievement, Wrong Turn). */
@Mixin(AdvancementTab.class)
public abstract class AdvancementTabNameMixin {
    @Shadow public abstract AdvancementHolder getRootAdvancement();

    @Inject(method = "getTitle", at = @At("HEAD"), cancellable = true)
    private void backrooms$name(CallbackInfoReturnable<Component> to) { if (PaperToast.ours(getRootAdvancement())) to.setReturnValue(Component.translatable("advancements.backrooms.tab")); }
}
