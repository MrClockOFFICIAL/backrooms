package net.lal.backrooms.mixin;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the creative tabs be made again when the player's own tapes have changed: the game only does that when a world's rules do. */
@Mixin(CreativeModeTabs.class)
public interface CreativeTabsMixin {
    @Accessor("CACHED_PARAMETERS")
    static void backrooms$setCached(CreativeModeTab.ItemDisplayParameters p) {
        throw new AssertionError();
    }
}
