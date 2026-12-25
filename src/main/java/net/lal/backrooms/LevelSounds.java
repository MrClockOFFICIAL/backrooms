package net.lal.backrooms;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Ambience for each level (synthesised by tools/make_ambience.py and tools/make_fisher_mill_sounds.py). */
public final class LevelSounds {
    public static final SoundEvent LEVEL0_LOOP = register("ambient.backrooms.level0");
    /** The Collective (tools/make_collective_sounds.py): a dry hum in corridors, a long hollow drone in the great halls, fluorescent buzz; and its distant sounds. */
    public static final SoundEvent COLLECTIVE_HUM = register("ambient.backrooms.collective.hum"), COLLECTIVE_HALL = register("ambient.backrooms.collective.hall"),
            COLLECTIVE_BUZZ = register("ambient.backrooms.collective.buzz"), COLLECTIVE_DRIP = register("ambient.backrooms.collective.drip"),
            COLLECTIVE_IMPACT = register("ambient.backrooms.collective.impact"), COLLECTIVE_BOOM = register("ambient.backrooms.collective.boom"),
            COLLECTIVE_CREAK = register("ambient.backrooms.collective.creak"), COLLECTIVE_VENT = register("ambient.backrooms.collective.vent");
    /** The Dreamworld (tools/make_dreamworld.py): a soft warm breeze everywhere. */
    public static final SoundEvent DREAM_BREEZE = register("ambient.backrooms.dreamworld.breeze");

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
    public static final SoundEvent POOLROOMS_LOOP = register("ambient.backrooms.poolrooms");
    public static final SoundEvent POOLROOMS_DRIP = register("ambient.backrooms.poolrooms.drip");
    /** The Fisher Mill: a near-silent loop of wind and room tone, creaks, things falling, and rarely something worse. */
    public static final SoundEvent FISHER_MILL_LOOP = register("ambient.backrooms.mill");
    public static final SoundEvent FISHER_MILL_CREAK = register("ambient.backrooms.mill.creak");
    public static final SoundEvent FISHER_MILL_BANG = register("ambient.backrooms.mill.bang");
    public static final SoundEvent FISHER_MILL_CREEPY = register("ambient.backrooms.mill.creepy");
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
