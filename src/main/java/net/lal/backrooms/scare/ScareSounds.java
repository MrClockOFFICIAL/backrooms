package net.lal.backrooms.scare;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The jumpscares' own sounds (tools/make_scare_sounds.py; never heard by ear). The rest are the creatures'. */
public final class ScareSounds {
    /** Your ears, afterwards. */
    public static final SoundEvent RINGING = reg("ringing");
    /** The King's; Robo-Man's; the moth's. */
    public static final SoundEvent PROJECTOR = reg("projector"), KING = reg("king"), SERVO = reg("servo"), BEEP = reg("beep"), CLANG = reg("clang"), WINGS = reg("wings"), CHOKE = reg("choke");

    private static SoundEvent reg(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "scare." + name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private ScareSounds() {}
}
