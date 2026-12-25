package net.lal.backrooms.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.lal.backrooms.fun.FunBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.core.BlockPos;

/** With your head in a ball pit, the balls against your face are dim but not black. */
@Mixin(ScreenEffectRenderer.class)
public class BallsOverlayMixin {
    @ModifyVariable(method = "submitBlockSprite", at = @At("HEAD"), argsOnly = true)
    private static int backrooms$balls(int colour) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.level.getBlockState(BlockPos.containing(mc.player.getEyePosition())).is(FunBlocks.BALLS)) return colour;
        return mc.player.getEyeY() > net.lal.backrooms.fun.Fun.FLOOR - 4 ? 0xFF7E7E7E : 0xFF4A4A4A;
    }
}
