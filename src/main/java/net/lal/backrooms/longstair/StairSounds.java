package net.lal.backrooms.longstair;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.SoundType;

/** What the endless staircase sounds like (tools/make_stair64_sounds.py): one bare concrete shaft, so everything in it goes on for seconds. */
public final class StairSounds {
    private StairSounds() {}

    public static final List<String> ALL = new ArrayList<>();
    public static final SoundEvent STEP = reg("stair.step"), FROST = reg("stair.frost"), GUST = reg("stair.gust"), GRIND = reg("stair.grind"), SETTLE = reg("stair.settle"), THUNDER = reg("stair.thunder"), CRACK = reg("stair.crack"),
            CHARGE = reg("stair.charge"), ICE = reg("stair.ice"), PILLAR = reg("stair.pillar"), CHIME = reg("stair.chime"), FAR_CHIME = reg("stair.far_chime"), LIFT_DOOR = reg("stair.lift_door"), COUNT = reg("stair.count"),
            BUTTON = reg("stair.button"), DOOR_CREAK = reg("stair.door_creak"), DOOR_BREATH = reg("stair.door_breath"), DOOR_LATCH = reg("stair.door_latch"), DOOR_SHUT = reg("stair.door_shut"), LAST_DOOR = reg("stair.last_door"),
            MANY = reg("stair.many"), BIRD = reg("stair.bird"), PACK = reg("stair.pack"), TORN = reg("stair.torn");
    public static final SoundEvent BREEZE = reg("ambient.backrooms.stair.breeze"), MOAN = reg("ambient.backrooms.stair.moan"), HOWL = reg("ambient.backrooms.stair.howl"), MIST = reg("ambient.backrooms.stair.mist"),
            HALL = reg("ambient.backrooms.stair.hall"), HOT = reg("ambient.backrooms.stair.hot"), SNOW = reg("ambient.backrooms.stair.snow"), RAIN = reg("ambient.backrooms.stair.rain"), LIFT = reg("ambient.backrooms.stair.lift");
    /** Concrete with a whole shaft round it. */
    public static final SoundType CONCRETE = new SoundType(1, 1, SoundEvents.STONE_BREAK, STEP, SoundEvents.STONE_PLACE, SoundEvents.STONE_HIT, SoundEvents.STONE_FALL);

    private static SoundEvent reg(String n) {
        ALL.add(n);
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
