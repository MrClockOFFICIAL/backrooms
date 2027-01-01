package net.lal.backrooms.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** A renderer's own size for its creature: to find where a part of it really is. */
@Mixin(LivingEntityRenderer.class)
public interface ScaleInvoker {
    @Invoker("scale") void backrooms$scale(LivingEntityRenderState s, PoseStack p);
}
