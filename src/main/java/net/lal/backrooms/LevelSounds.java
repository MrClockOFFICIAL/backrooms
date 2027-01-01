package net.lal.backrooms;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Ambience for each level (synthesised by tools/make_ambience.py and tools/make_mill_audio.py). */
public final class LevelSounds {
    public static final SoundEvent LEVEL0_LOOP = register("ambient.backrooms.level0");
    /** The Collective (tools/make_collective_sounds.py): a dry hum in corridors, a long hollow drone in the great halls, fluorescent buzz; and its distant sounds. */
    public static final SoundEvent COLLECTIVE_HUM = register("ambient.backrooms.collective.hum"), COLLECTIVE_HALL = register("ambient.backrooms.collective.hall"),
            COLLECTIVE_BUZZ = register("ambient.backrooms.collective.buzz"), COLLECTIVE_DRIP = register("ambient.backrooms.collective.drip"),
            COLLECTIVE_IMPACT = register("ambient.backrooms.collective.impact"), COLLECTIVE_BOOM = register("ambient.backrooms.collective.boom"),
            COLLECTIVE_CREAK = register("ambient.backrooms.collective.creak"), COLLECTIVE_VENT = register("ambient.backrooms.collective.vent"),
            COLLECTIVE_BUILD = register("ambient.backrooms.collective.build"), COLLECTIVE_TUNNEL = register("ambient.backrooms.collective.tunnel"),
            COLLECTIVE_WIND = register("ambient.backrooms.collective.wind"), COLLECTIVE_MACHINE = register("ambient.backrooms.collective.machine");
    /** The crying in there: its own seven recordings; the sixth is the faintest. */
    public static final SoundEvent[] COLLECTIVE_CRY = java.util.stream.IntStream.rangeClosed(1, 7).mapToObj(i -> register("ambient.backrooms.collective.cry" + i)).toArray(SoundEvent[]::new);
    /** The Dreamworld (tools/make_dreamworld.py): a soft warm breeze everywhere. */
    public static final SoundEvent DREAM_BREEZE = register("ambient.backrooms.dreamworld.breeze");
    /** Its two songs (tools/make_dream_music.py). */
    public static final SoundEvent[] DREAM_SONGS = {register("music.backrooms.dreamworld.nothing_happened_here"), register("music.backrooms.dreamworld.you_me_and_her")};

    /** The Lattice (tools/make_lattice.py): a slow hollow wind everywhere, and the black block's low hum. */
    public static final SoundEvent LATTICE_WIND = register("ambient.backrooms.lattice.wind"), LATTICE_HUM = register("ambient.backrooms.lattice.hum");
    /** the Level 0 update (tools/make_beta12_sounds.py; none of it has been heard by ear): the Abandoned Studio, Water Damage, the Red Street, the Exit's wind and the ceilings. */
    public static final SoundEvent STUDIO_LOOP = register("ambient.backrooms.studio"), STREET_LOOP = register("ambient.backrooms.street"),
            STUDIO_KICK = register("ambient.backrooms.studio.kick"), STUDIO_HUM = register("ambient.backrooms.studio.hum"), STUDIO_TONE = register("ambient.backrooms.studio.tone"),
            STUDIO_CLICK = register("ambient.backrooms.studio.click"), STUDIO_SONG = register("ambient.backrooms.studio.song"),
            STUDIO_COUNT = register("ambient.backrooms.studio.count"), STUDIO_FEEDBACK = register("ambient.backrooms.studio.feedback"),
            STUDIO_CARPET = register("ambient.backrooms.studio.carpet"), STUDIO_LONG = register("ambient.backrooms.studio.long"), STUDIO_ANTENNA = register("ambient.backrooms.studio.antenna"),
            STUDIO_HISS = register("ambient.backrooms.studio.hiss"), STUDIO_BOOTH = register("ambient.backrooms.studio.booth"), STUDIO_GLASS = register("ambient.backrooms.studio.glass"),
            STUDIO_PANELS = register("ambient.backrooms.studio.panels"), STUDIO_COLD = register("ambient.backrooms.studio.cold"), STUDIO_AIRCON = register("music.backrooms.studio.air_conditioning"), STUDIO_STEP = register("ambient.backrooms.studio.step"), STUDIO_STEP_LATE = register("ambient.backrooms.studio.step_late"),
            STUDIO_STRING = register("ambient.backrooms.studio.string"), STUDIO_THUMP = register("ambient.backrooms.studio.thump"), STUDIO_SWITCH = register("block.backrooms.studio_switch"),
            STUDIO_LAMP = register("block.backrooms.studio_lamp"), STUDIO_SHUTTER = register("block.backrooms.studio_shutter"), STUDIO_SHUTTER_STUCK = register("block.backrooms.studio_shutter_stuck"),
            STUDIO_RIG = register("ambient.backrooms.studio.rig"), STUDIO_DEEP = register("ambient.backrooms.studio.deep"), STUDIO_DECKS = register("ambient.backrooms.studio.decks"),
            STUDIO_RIG_CREAK = register("ambient.backrooms.studio.rig_creak"),
            WATER_DRIP = register("ambient.backrooms.water.drip"), WATER_GROAN = register("ambient.backrooms.water.groan"),
            WATER_TRICKLE = register("ambient.backrooms.water.trickle"), WATER_FALL = register("ambient.backrooms.water.fall"), WATER_INTERCOM = register("ambient.backrooms.water.intercom"),
            EXIT_WIND = register("ambient.backrooms.exit.wind"), CEILING_SHIFT = register("ambient.backrooms.level0.ceiling");
    /** The Basement (tools/acoustics/make_basement_sounds.py, through the room-acoustics toolkit; none of it heard by ear). */
    public static final SoundEvent BASEMENT_LOOP = register("ambient.backrooms.basement"), BASEMENT_KNOCK = register("ambient.backrooms.basement.knock"),
            BASEMENT_DRIP = register("ambient.backrooms.basement.drip"), BASEMENT_THUD = register("ambient.backrooms.basement.thud"),
            BASEMENT_VENT = register("ambient.backrooms.basement.vent"), PULL_CHAIN = register("block.backrooms.pull_chain");
    public static final SoundEvent[] WATER_LOOP = {register("ambient.backrooms.water1"), register("ambient.backrooms.water2"),
            register("ambient.backrooms.water3"), register("ambient.backrooms.water4")};
    public static final SoundEvent LEVEL0_WEIRD = register("ambient.backrooms.level0.weird");
    public static final SoundEvent FLICKER = register("block.backrooms.flickering_wallpaper");
    /** Level 0's lights, fittings and running machines (tools/make_level0_audio.py). */
    public static final SoundEvent LIGHT_STUTTER = register("block.backrooms.level0.flicker"), LIGHT_SWITCH = register("block.backrooms.level0.switch"), THERMOSTAT = register("block.backrooms.level0.thermostat"),
            OUTLET_RATTLE = register("block.backrooms.level0.outlet_rattle"), OUTLET_BURST = register("block.backrooms.level0.outlet_burst"), CARPET_STEP = register("block.backrooms.level0.carpet_step"), SQUELCH = register("block.backrooms.level0.squelch"),
            COOLER = register("block.backrooms.level0.cooler"), COOLER_GLUG = register("block.backrooms.level0.cooler_glug"), TV = register("block.backrooms.level0.tv"),
            WASHER = register("block.backrooms.level0.washer"), RADIATOR = register("block.backrooms.level0.radiator"), RADIATOR_KNOCK = register("block.backrooms.level0.radiator_knock"),
            TAKE_CAN = register("block.backrooms.level0.take_can"), TAKE_BOTTLE = register("block.backrooms.level0.take_bottle"), TAKE_BOX = register("block.backrooms.level0.take_box"), BOX_OPEN = register("block.backrooms.level0.box_open");
    /** Level 0's carpet: old, and never quite dry. */
    public static final net.minecraft.world.level.block.SoundType DAMP_CARPET = new net.minecraft.world.level.block.SoundType(1, 1, net.minecraft.sounds.SoundEvents.WOOL_BREAK, CARPET_STEP,
            net.minecraft.sounds.SoundEvents.WOOL_PLACE, net.minecraft.sounds.SoundEvents.WOOL_HIT, net.minecraft.sounds.SoundEvents.WOOL_FALL);
    public static final SoundEvent POOLROOMS_LOOP = register("ambient.backrooms.poolrooms");
    public static final SoundEvent POOLROOMS_DRIP = register("ambient.backrooms.poolrooms.drip");
    /** The Fisher Mill: a near-silent loop of wind and room tone, creaks, things falling, and rarely something worse. */
    public static final SoundEvent FISHER_MILL_LOOP = register("ambient.backrooms.mill");
    /** The mill's machines, when its power is on (tools/make_mill13_sounds.py): starting, going, stopping. */
    public static final SoundEvent MILL_START = register("ambient.backrooms.mill.start"), MILL_RUNNING = register("ambient.backrooms.mill.running"), MILL_STOP = register("ambient.backrooms.mill.stop"), MILL_ENGINE = register("ambient.backrooms.mill.engine"),
            MILL_CHUTE = register("ambient.backrooms.mill.chute"), MILL_SPEAKER = register("ambient.backrooms.mill.speaker"), MILL_RINGING = register("ambient.backrooms.mill.ringing");
    /** The search: a brass tag landing, the wall of the silo going down, and the mill's whistle. */
    public static final SoundEvent MILL_TAG = register("ambient.backrooms.mill.tag"), MILL_WALL = register("ambient.backrooms.mill.wall"), MILL_WHISTLE = register("item.backrooms.mill_whistle");
    public static final SoundEvent FISHER_MILL_CREAK = register("ambient.backrooms.mill.creak");
    public static final SoundEvent FISHER_MILL_BANG = register("ambient.backrooms.mill.bang");
    public static final SoundEvent FISHER_MILL_CREEPY = register("ambient.backrooms.mill.creepy");
    /** Pigeons in the beams, water, a loose sheet rattling, a gust over the silos (tools/make_mill_audio.py). */
    public static final SoundEvent MILL_PIGEON = register("ambient.backrooms.mill.pigeon"), MILL_DRIP = register("ambient.backrooms.mill.drip"),
            MILL_SHEET = register("ambient.backrooms.mill.sheet"), MILL_GUST = register("ambient.backrooms.mill.gust");
    /** Momo's den: its own close, airless loop, and its own one-off sounds. */
    public static final SoundEvent DEN_LOOP = register("ambient.backrooms.den");
    public static final SoundEvent DEN_RUSTLE = register("ambient.backrooms.den.rustle");
    public static final SoundEvent DEN_DRIP = register("ambient.backrooms.den.drip");
    public static final SoundEvent DEN_CREAK = register("ambient.backrooms.den.creak");
    public static final SoundEvent DEN_MUSICBOX = register("ambient.backrooms.den.musicbox");
    public static final SoundEvent DEN_HUM = register("ambient.backrooms.den.hum");
    public static final SoundEvent DEN_BREATH = register("ambient.backrooms.den.breath");
    /** Momo settling into her nest, clucking to her young, picking at her own bare skin (tools/make_momo_voice_sounds.py). */
    public static final SoundEvent DEN_NEST = register("ambient.backrooms.den.nest");
    public static final SoundEvent DEN_CLUCK = register("ambient.backrooms.den.cluck");
    public static final SoundEvent DEN_PREEN = register("ambient.backrooms.den.preen");

    /** The Potholes: wind over a huge empty lot under a roof, the sodium lamps' buzz; gusts, far-off clangs, a lamp sputtering, distant rumbles. */
    public static final SoundEvent POTHOLES_LOOP = register("ambient.backrooms.potholes");
    public static final SoundEvent POTHOLES_GUST = register("ambient.backrooms.potholes.gust");
    public static final SoundEvent POTHOLES_CLANG = register("ambient.backrooms.potholes.clang");
    public static final SoundEvent POTHOLES_BUZZ = register("ambient.backrooms.potholes.buzz");
    public static final SoundEvent POTHOLES_RUMBLE = register("ambient.backrooms.potholes.rumble");
    /** The dust storm: the warning (a long low roar from far away), and the storm itself (a roaring, hissing wind, looping). */
    public static final SoundEvent STORM_WARNING = register("ambient.backrooms.potholes.storm_warning");
    public static final SoundEvent STORM_LOOP = register("ambient.backrooms.potholes.storm");
    /** The redone Potholes (tools/make_potholes_sounds2.py): a street lamp going out, and coming back; the road creaking, and giving way; the drains. */
    public static final SoundEvent POTHOLES_LAMP_OUT = register("ambient.backrooms.potholes.lamp_out");
    public static final SoundEvent POTHOLES_LAMP_ON = register("ambient.backrooms.potholes.lamp_on");
    public static final SoundEvent POTHOLES_CREAK = register("ambient.backrooms.potholes.creak");
    public static final SoundEvent POTHOLES_COLLAPSE = register("ambient.backrooms.potholes.collapse");
    public static final SoundEvent POTHOLES_BELOW = register("ambient.backrooms.potholes.below");
    public static final SoundEvent POTHOLES_DRIP = register("ambient.backrooms.potholes.drip");
    public static final SoundEvent POTHOLES_SETTLE = register("ambient.backrooms.potholes.settle");

    /** Level 1: the tubes' buzz and the ducts' drone; drips, a leaking pipe, the ducts groaning; the blackout and the power coming back. */
    public static final SoundEvent LEVEL1_LOOP = register("ambient.backrooms.level1");
    public static final SoundEvent LEVEL1_DRIP = register("ambient.backrooms.level1.drip");
    public static final SoundEvent LEVEL1_LEAK = register("ambient.backrooms.level1.leak");
    public static final SoundEvent LEVEL1_GROAN = register("ambient.backrooms.level1.groan");
    public static final SoundEvent LEVEL1_POWER_DOWN = register("ambient.backrooms.level1.power_down");
    public static final SoundEvent LEVEL1_POWER_UP = register("ambient.backrooms.level1.power_up");

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private LevelSounds() {}
}
