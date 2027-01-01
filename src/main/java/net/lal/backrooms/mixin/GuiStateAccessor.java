package net.lal.backrooms.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** For the admin panel's map, which puts down thousands of rectangles as one thing. */
@Mixin(GuiGraphicsExtractor.class)
public interface GuiStateAccessor {
    @Accessor("guiRenderState") GuiRenderState backrooms$state();
}
