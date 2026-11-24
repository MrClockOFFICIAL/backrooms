package net.lal.backrooms.level1;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Level 1's sounds: the wall fittings', the items', the Smilers', and the sectors' ambience (and Motion's). */
public final class Level1Sounds {
    // the wall fittings
    public static final SoundEvent ALARM = reg("block.backrooms.l1.alarm"), STATIC = reg("block.backrooms.l1.intercom"), KEYPAD = reg("block.backrooms.l1.keypad"),
            RING = reg("block.backrooms.l1.call_box"), BUZZ = reg("block.backrooms.l1.buzz"), SWITCH = reg("block.backrooms.l1.switch");
    // the items
    public static final SoundEvent THERMOMETER = reg("item.backrooms.thermometer"), FOB = reg("item.backrooms.key_fob"), HORN = reg("item.backrooms.car_horn"),
            GLOW_CRACK = reg("item.backrooms.glow_stick"), FAN = reg("item.backrooms.pocket_fan"), FAN_CLICK = reg("item.backrooms.pocket_fan.click");
    // the Smilers
    public static final SoundEvent SMILER_AMBIENT = reg("entity.backrooms.smiler.ambient"), SMILER_CHATTER = reg("entity.backrooms.smiler.chatter"),
            SMILER_SCREAM = reg("entity.backrooms.smiler.scream"), SMILER_VANISH = reg("entity.backrooms.smiler.vanish");
    // ambience
    public static final SoundEvent GILD_LOOP = reg("ambient.backrooms.level1.gild"), GOTHIC_LOOP = reg("ambient.backrooms.level1.gothic"),
            OUROBOROS_LOOP = reg("ambient.backrooms.level1.ouroboros"), FABLED_LOOP = reg("ambient.backrooms.level1.fabled"),
            MOTION_DAY = reg("ambient.backrooms.motion.day"), MOTION_NIGHT = reg("ambient.backrooms.motion.night");

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private Level1Sounds() {}
}
