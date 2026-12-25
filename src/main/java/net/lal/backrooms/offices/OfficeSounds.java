package net.lal.backrooms.offices;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The Office Floors' sounds (tools/make_office_sounds.py). */
public final class OfficeSounds {
    private OfficeSounds() {}

    public static final SoundEvent LIFT_RUN = reg("lift_run"), LIFT_DOOR = reg("lift_door"), LIFT_BELL = reg("lift_bell"), PHONE_RING = reg("phone_ring"), PHONE_DIAL = reg("phone_dial"), PHONE_HOLD = reg("phone_hold"),
            PHONE_BREATH = reg("phone_breath"), PHONE_DOWN = reg("phone_down"), COPIER = reg("copier"), PRINTER = reg("printer"), COOLER = reg("cooler"), VENDING = reg("vending"), TILE = reg("tile"),
            FLOOR_GIVES = reg("floor_gives"), KEYS = reg("keys");
    public static final SoundEvent HUM = loop("hum"), DARK = loop("dark"), STAIRWELL = loop("stairwell"), MACHINES = loop("machines");

    private static SoundEvent reg(String n) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "office." + n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static SoundEvent loop(String n) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "ambient.backrooms.offices." + n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}
}
