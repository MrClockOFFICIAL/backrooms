package net.lal.backrooms.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For the messages in Level Fun that only one person can see. */
@Mixin(Display.TextDisplay.class)
public interface TextDisplayAccessor {
    @Invoker("setText") void backrooms$text(Component c);

    @Invoker("setBackgroundColor") void backrooms$back(int argb);

    @Invoker("setLineWidth") void backrooms$wide(int w);
}
