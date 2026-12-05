package net.lal.backrooms.level1;

/**
 * The kinds of sound the Ouroboros Sector's construction site makes, in the order the library lists them (tools/site_audio/build_library.py;
 * the game reads site_takes.json for each one's loudness and its takes). The server names a kind by its index.
 */
public final class SiteKinds {
    public static final String[] NAMES = {
            "hit_wood", "hit_plate", "hit_beam", "hit_pipe", "hit_sledge", "hit_chisel",
            "pipe_drop", "tool_drop", "chain", "scaffold", "slap", "board_drop",
            "drill_concrete", "drill_wood", "drill_metal", "driver", "circ_saw", "grinder", "hand_saw", "welding", "compressor",
            "generator", "vent", "hum"};
    public static final int HIT_WOOD = 0, HIT_PLATE = 1, HIT_BEAM = 2, HIT_PIPE = 3, HIT_SLEDGE = 4, HIT_CHISEL = 5,
            PIPE_DROP = 6, TOOL_DROP = 7, CHAIN = 8, SCAFFOLD = 9, SLAP = 10, BOARD_DROP = 11,
            DRILL_CONCRETE = 12, DRILL_WOOD = 13, DRILL_METAL = 14, DRIVER = 15, CIRC_SAW = 16, GRINDER = 17, HAND_SAW = 18, WELDING = 19, COMPRESSOR = 20,
            GENERATOR = 21, VENT = 22, HUM = 23;

    /** The station types: what a spot on the site does (each has its own habits; see SiteDirector). */
    public static final int ST_WOOD = 0, ST_CONCRETE = 1, ST_METAL = 2, ST_DRILL = 3, ST_SAW = 4, ST_WELD = 5, ST_PLANT = 6, ST_YARD = 7, ST_HUM = 8, ST_COUNT = 9;

    public static int index(String name) {
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return i;
        return -1;
    }

    private SiteKinds() {}
}
