package net.lal.backrooms;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Ambience for each level (synthesised by tools/make_ambience.py). */
public final class LevelSounds {
    public static final SoundEvent LEVEL0_LOOP = register("ambient.backrooms.level0");
    public static final SoundEvent LEVEL0_WEIRD = register("ambient.backrooms.level0.weird");
    public static final SoundEvent POOLROOMS_LOOP = register("ambient.backrooms.poolrooms");
    public static final SoundEvent POOLROOMS_DRIP = register("ambient.backrooms.poolrooms.drip");

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private LevelSounds() {}
}
