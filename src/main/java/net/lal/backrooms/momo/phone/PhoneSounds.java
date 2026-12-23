package net.lal.backrooms.momo.phone;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The sounds a phone makes out loud (tools/make_momo_phone_sounds.py), and a gift being picked up. Always registered, so the registry is the same with and without the phone mod. */
public final class PhoneSounds {
    private PhoneSounds() {}

    public static final SoundEvent BUZZ = register("momo.phone.buzz"), RING = register("momo.phone.ring"), TAKE = register("momo.gift.take");

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}
}
