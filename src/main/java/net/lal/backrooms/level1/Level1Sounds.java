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
            FABLED_LOOP = reg("ambient.backrooms.level1.fabled"),
            MOTION_DAY = reg("ambient.backrooms.motion.day"), MOTION_NIGHT = reg("ambient.backrooms.motion.night");

    // since 1.3: each part of the Halls' own air, and what's heard in them now and then (tools/acoustics/make_lot_sounds.py)
    public static final SoundEvent AQUILA = reg("ambient.backrooms.lot.aquila"), GILD = reg("ambient.backrooms.lot.gild"), GOTHIC = reg("ambient.backrooms.lot.gothic"),
            FABLED = reg("ambient.backrooms.lot.fabled"), GARDEN = reg("ambient.backrooms.lot.garden"), CORRIDORS = reg("ambient.backrooms.lot.corridors"),
            CAMP = reg("ambient.backrooms.lot.camp");
    public static final SoundEvent CRATE_PRY = reg("ambient.backrooms.lot.crate_pry"), CRATE_OPEN = reg("ambient.backrooms.lot.crate_open"), CRATE_STRAW = reg("ambient.backrooms.lot.crate_straw"),
            CRATE_GLASS = reg("ambient.backrooms.lot.crate_glass"), CRATE_ROBOT = reg("ambient.backrooms.lot.crate_robot"), FLICKER = reg("ambient.backrooms.lot.flicker"),
            BIRD = reg("ambient.backrooms.lot.bird"), LEAVES = reg("ambient.backrooms.lot.leaves"), REVERSING = reg("ambient.backrooms.lot.reversing"),
            RAFTER = reg("ambient.backrooms.lot.rafter"), BOARD = reg("ambient.backrooms.lot.board"), PUDDLE = reg("ambient.backrooms.lot.puddle"),
            VAULT_DRIP = reg("ambient.backrooms.lot.vault_drip"), SPLASH = reg("ambient.backrooms.lot.splash"), CLOSE = reg("ambient.backrooms.lot.close"),
            WIDE = reg("ambient.backrooms.lot.wide"), MUSIC_BOX = reg("ambient.backrooms.lot.music_box"), FAR_DOOR = reg("ambient.backrooms.lot.far_door"),
            MURMUR = reg("ambient.backrooms.lot.murmur"), RADIO = reg("ambient.backrooms.lot.radio"), TAP = reg("ambient.backrooms.lot.tap");

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private Level1Sounds() {}
}
