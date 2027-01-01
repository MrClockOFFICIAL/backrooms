package net.lal.backrooms.mixin;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.achieve.AchievementsConfig;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The server's config can keep this mod's achievements out of chat. */
@Mixin(PlayerAdvancements.class)
public abstract class AdvancementQuietMixin {
    @Redirect(method = "lambda$award$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/DisplayInfo;announceToChat()Z"))
    private boolean backrooms$quiet(DisplayInfo d, AdvancementHolder a, DisplayInfo same) {
        return d.announceToChat() && (AchievementsConfig.get().chatAnnounce || !a.id().getNamespace().equals(BackroomsMod.MOD_ID));
    }
}
