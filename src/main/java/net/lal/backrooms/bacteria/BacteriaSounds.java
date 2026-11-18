package net.lal.backrooms.bacteria;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The Bacteria's sounds (synthesised by tools/make_bacteria_sounds.py). */
public final class BacteriaSounds {
    public static final SoundEvent AMBIENT = register("entity.bacteria.ambient");   // wet clicking and creaking
    public static final SoundEvent STEP = register("entity.bacteria.step");         // a stilt-leg landing
    public static final SoundEvent SCREECH = register("entity.bacteria.screech");   // it has found you
    public static final SoundEvent ATTACK = register("entity.bacteria.attack");
    public static final SoundEvent HURT = register("entity.bacteria.hurt");
    public static final SoundEvent DEATH = register("entity.bacteria.death");

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private BacteriaSounds() {}
}
