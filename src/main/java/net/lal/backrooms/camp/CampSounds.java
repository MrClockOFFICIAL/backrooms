package net.lal.backrooms.camp;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The camps' sounds (tools/make_camp_sounds.py). */
public final class CampSounds {
    public static final SoundEvent TWANG = reg("block.backrooms.camp.tripwire"), CANS = reg("block.backrooms.camp.cans"),
            STASH_OPEN = reg("block.backrooms.camp.stash_open"), STASH_CLOSE = reg("block.backrooms.camp.stash_close"),
            RUSTLE = reg("block.backrooms.camp.sleeping_bag"), STOVE = reg("block.backrooms.camp.stove"),
            FLARE_STRIKE = reg("item.backrooms.road_flare"), FLARE_HISS = reg("block.backrooms.camp.flare"),
            SLINGSHOT = reg("item.backrooms.slingshot"), PING = reg("entity.backrooms.ball_bearing.hit"),
            BOMB = reg("entity.backrooms.bottle_bomb.burst"), TAPE = reg("item.backrooms.duct_tape"),
            WAKE = reg("block.backrooms.camp.wake"), NAILS = reg("block.backrooms.camp.spike_board");

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private CampSounds() {}
}
