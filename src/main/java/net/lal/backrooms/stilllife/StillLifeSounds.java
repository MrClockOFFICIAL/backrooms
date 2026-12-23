package net.lal.backrooms.stilllife;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** What can be heard of a Still Life: its clothes, its shoes and what it is made of (tools/make_still_life_sounds.py; never heard by ear). There is no voice and no breath, ever. */
public final class StillLifeSounds {
    public static final SoundEvent RUSTLE = reg("still_life.rustle"), STEP = reg("still_life.step"), HEAVY = reg("still_life.heavy_step"), ZIP = reg("still_life.zip"), BUCKLE = reg("still_life.buckle"),
            CREAK = reg("still_life.creak"), THUD = reg("still_life.thud"), RUSH = reg("still_life.rush"), CLOTHES = reg("still_life.clothes");

    private static SoundEvent reg(String name) {
        Identifier id = Identifier.fromNamespaceAndPath("backrooms", "ambient.backrooms." + name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private StillLifeSounds() {}
}
