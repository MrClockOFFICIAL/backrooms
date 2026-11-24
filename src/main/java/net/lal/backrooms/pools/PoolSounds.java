package net.lal.backrooms.pools;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The poolrooms' sounds: the fittings', the items', getting about, and each area's ambience. */
public final class PoolSounds {
    public static final SoundEvent SHOWER = reg("block.backrooms.pr.shower"), DRYER = reg("block.backrooms.pr.dryer"), CHIME = reg("block.backrooms.pr.chime"),
            PUMP = reg("block.backrooms.pr.pump"), SLIDE = reg("block.backrooms.pr.slide"), DRAIN = reg("block.backrooms.pr.drain");
    public static final SoundEvent WHISTLE = reg("item.backrooms.whistle"), SQUEAK = reg("item.backrooms.ring"), NOODLE = reg("item.backrooms.noodle"),
            FIZZ = reg("item.backrooms.chlorine"), GOGGLES = reg("item.backrooms.goggles");
    /** Each area's ambience, by area number (see {@link PoolBuilder#AREA_NAMES}). */
    public static final SoundEvent[] AREA = new SoundEvent[PoolBuilder.AREA_NAMES.length];

    static {
        for (int i = 0; i < AREA.length; i++) AREA[i] = reg("ambient.backrooms.pools." + PoolBuilder.AREA_NAMES[i]);
    }

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private PoolSounds() {}
}
