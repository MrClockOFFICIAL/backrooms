package net.lal.backrooms.level94;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Level 94's sounds: the siren poles' happy tune, the dusk siren, and the Animations. */
public final class Level94Sounds {
    /** A jaunty 1930s tune, played from the siren poles now and then by day. */
    public static final SoundEvent SIREN_TUNE = register("level94.siren_tune");
    /** At nightfall the music stops: one long falling wail, then nothing. */
    public static final SoundEvent DUSK_SIREN = register("level94.dusk_siren");
    public static final SoundEvent HONK = register("level94.honk");
    public static final SoundEvent ANIMATION_GIGGLE = register("entity.animation.giggle");
    public static final SoundEvent ANIMATION_SHRIEK = register("entity.animation.shriek");
    public static final SoundEvent ANIMATION_STEP = register("entity.animation.step");
    public static final SoundEvent ANIMATION_HURT = register("entity.animation.hurt");

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private Level94Sounds() {}
}
