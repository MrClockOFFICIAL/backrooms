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
    /** The number of a space's loop. */
    static int space(String name) {
        return PoolBuilder.AREA_NAMES.length + SPACES.indexOf(name);
    }

    /** Whether a loop is one of the maze's. */
    public static boolean inMaze(int area) {
        return area >= PoolBuilder.AREA_NAMES.length;
    }

    public static final SoundEvent FAR_PUMP = reg("ambient.backrooms.pools.far_pump"), FAR_WATER = reg("ambient.backrooms.pools.far_water");
    /** The objects' [22 Dec]. */
    public static final SoundEvent CLOCK = reg("block.backrooms.po.clock"), RADIO_STATIC = reg("block.backrooms.po.radio_static"), RADIO_MUSIC = reg("block.backrooms.po.radio_music"),
            PHONE_TONE = reg("block.backrooms.po.phone_tone"), PHONE_VOICE = reg("block.backrooms.po.phone_voice"), TAP = reg("block.backrooms.po.tap"), ROPE = reg("block.backrooms.po.rope");
    public static final SoundEvent WHISTLE = reg("item.backrooms.whistle"), SQUEAK = reg("item.backrooms.ring"), NOODLE = reg("item.backrooms.noodle"),
            FIZZ = reg("item.backrooms.chlorine"), GOGGLES = reg("item.backrooms.goggles");
    /** Each area's ambience, by area number (see {@link PoolBuilder#AREA_NAMES}). */
    /** The maze's own spaces [22 Dec]: their loops come after the areas'. */
    public static final java.util.List<String> SPACES = java.util.List.of("tight", "culvert", "showers", "pumps", "steam", "pump_heart", "cistern", "overflow", "mirror", "tubes", "quiet", "chapel", "gallery", "dry", "nursery", "hush");
    public static final int QUIET = space("quiet");
    public static final SoundEvent[] AREA = new SoundEvent[PoolBuilder.AREA_NAMES.length + SPACES.size()];

    static {
        for (int i = 0; i < AREA.length; i++) AREA[i] = reg("ambient.backrooms.pools." + (i < PoolBuilder.AREA_NAMES.length ? PoolBuilder.AREA_NAMES[i] : SPACES.get(i - PoolBuilder.AREA_NAMES.length)));
    }

    private static SoundEvent reg(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private PoolSounds() {}
}
