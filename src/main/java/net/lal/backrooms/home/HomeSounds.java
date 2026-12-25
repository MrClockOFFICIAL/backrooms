package net.lal.backrooms.home;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Liminal Home's sounds (tools/make_home_sounds.py). */
public final class HomeSounds {
    private HomeSounds() {}

    public static final SoundEvent GLOW_DOOR = reg("glow_door"), LAMP = reg("lamp"), TV = reg("tv"), TAP = reg("tap"), DOORBELL = reg("doorbell"), WASHER = reg("washer"), FLUSH = reg("flush"), FRIDGE = reg("fridge"),
            DRAWER = reg("drawer"), BUSY = reg("busy"), PHONE = reg("phone"), ARE_YOU_HOME = reg("are_you_home"), CREAK = reg("creak"), SETTLE = reg("settle"), CLOCK = reg("clock"), FURNACE = reg("furnace"),
            FAR_TV = reg("far_tv"), FAR_STEPS = reg("far_steps"), FAR_DOOR = reg("far_door"), FAR_DISHES = reg("far_dishes"), BIRDS = reg("birds");
    public static final SoundEvent HOUSE = loop("house"), BASEMENT = loop("basement"), FRIDGE_HUM = loop("fridge_hum"), FAN = loop("fan"), GLOW = loop("glow"), STREET = loop("street"), VOID = loop("void");

    private static SoundEvent reg(String n) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "home." + n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private static SoundEvent loop(String n) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "ambient.backrooms.home." + n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}
}
