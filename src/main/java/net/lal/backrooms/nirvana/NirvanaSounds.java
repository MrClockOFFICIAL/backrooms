package net.lal.backrooms.nirvana;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Sounds for the hemp and vape items (synthesised by tools/make_nirvana.py). */
public final class NirvanaSounds {
    public static final SoundEvent BONG = reg("item.backrooms.bong"), SMOKING = reg("item.backrooms.smoking"), SALVE = reg("item.backrooms.salve"),
            VAPE_PULL = reg("item.backrooms.vape_pull"), VAPE_EXHALE = reg("item.backrooms.vape_exhale"), PUFF = reg("block.backrooms.thc_puff");

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private NirvanaSounds() {}
}
