package net.lal.backrooms.baylin;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Baylin's voice lines (the author's own recordings; see tools/convert_baylin_voice.py). */
public final class BaylinSounds {
    public static final SoundEvent GREETING = reg("greeting"), MENU = reg("menu"), TRADE_DONE = reg("trade_done"), LEAVE = reg("leave");

    private static SoundEvent reg(String n) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "entity.baylin." + n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private BaylinSounds() {}
}
