package net.lal.backrooms;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Vanilla block sounds that no longer exist as SoundEvents constants in 26.4, looked up by their vanilla id. */
public final class Snd {
    private Snd() {}

    private static SoundEvent v(String path) {
        return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(path));
    }

    public static final SoundEvent STONE_STEP = v("block.stone.step");
    public static final SoundEvent WOOD_HIT = v("block.wood.hit");
    public static final SoundEvent WOOD_BREAK = v("block.wood.break");
    public static final SoundEvent CHAIN_HIT = v("block.chain.hit");
    public static final SoundEvent CHAIN_PLACE = v("block.chain.place");
    public static final SoundEvent SAND_STEP = v("block.sand.step");
    public static final SoundEvent GRAVEL_STEP = v("block.gravel.step");
    public static final SoundEvent GLASS_HIT = v("block.glass.hit");
    public static final SoundEvent WOOL_BREAK = v("block.wool.break");
    public static final SoundEvent ANVIL_PLACE = v("block.anvil.place");
}
