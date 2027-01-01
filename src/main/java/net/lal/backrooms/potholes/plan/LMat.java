package net.lal.backrooms.potholes.plan;

/** What the plan of the lot is made of. The game turns each into a block ({@code LotGen}); a code is {@code ordinal << 8 | data}. */
public enum LMat {
    AIR(false), EARTH, ASPHALT, CRACKED, GATOR, PATCHED, WORN, LINE, SLAB, SLAB_CRACKED, SLAB_STAINED, GRAVEL, SUBBASE, RUBBLE, PILLAR, ROOF, OBELISK, LAMP,
    WATER(false), WET_ROAD, DRAIN_WALL, DRAIN_FLOOR, CAVE, OLD_ROAD, OLD_LINE, OLD_WALL, LADDER(false), COVER, WAY_OUT(false), POST(false), POST_LAMP(false), OLD_POST(false), OLD_LAMP(false),
    /** Light with nothing to see, of the level in its data. */
    GLOW(false), SHAFT(false), SHAFT_WALL, SHAFT_BULB(false), BRICK, BOARD,
    /** Part of one of the {@link Lot.Thing}s; what exactly is up to the game. */
    THING;

    public static final LMat[] ALL = values();
    /** Whether it stops you. */
    public final boolean solid;

    LMat() { this(true); }
    LMat(boolean solid) { this.solid = solid; }

    public short code() { return code(0); }
    public short code(int data) { return (short) (ordinal() << 8 | data & 255); }
    public static LMat of(int code) { return ALL[code >> 8]; }
}
