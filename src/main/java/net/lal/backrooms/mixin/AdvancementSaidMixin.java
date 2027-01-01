package net.lal.backrooms.mixin;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** One of this mod's hidden achievements is told to everyone by its title only: pointing at it in chat mustn't say what it was for. */
@Mixin(AdvancementType.class)
public abstract class AdvancementSaidMixin {
    @Shadow @Final private String name;

    @Inject(method = "createAnnouncement", at = @At("HEAD"), cancellable = true)
    private void backrooms$titleOnly(AdvancementHolder a, ServerPlayer p, CallbackInfoReturnable<MutableComponent> to) {
        DisplayInfo d = a.value().display().orElse(null);
        if (d == null || !d.hidden() || !a.id().getNamespace().equals(BackroomsMod.MOD_ID)) return;
        to.setReturnValue(Component.translatable("chat.type.advancement." + name, p.getDisplayName(), ComponentUtils.wrapInSquareBrackets(d.title()).withStyle(d.type().getChatColor())));
    }
}
