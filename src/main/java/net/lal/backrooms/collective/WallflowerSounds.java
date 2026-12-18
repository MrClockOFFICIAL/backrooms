package net.lal.backrooms.collective;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The Wallflower's sounds (synthesised by tools/make_wallflower_sounds.py). */
public final class WallflowerSounds {
    public static final SoundEvent WAKE = reg("wake"), STEP = reg("step"), TELL = reg("tell"), STRIKE = reg("strike"), STRIDE = reg("stride"), RATTLE = reg("rattle");   // the footfall and the rib rattle that go with each move [ANSWER 16 Dec]

    private static SoundEvent reg(String n) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "entity.backrooms.wallflower." + n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    private WallflowerSounds() {}
}
