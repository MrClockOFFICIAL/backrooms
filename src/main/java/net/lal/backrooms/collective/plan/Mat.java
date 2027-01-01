package net.lal.backrooms.collective.plan;

/** What the plan can put somewhere (turned into real blocks by the builder). A code is a material and a byte about it: usually a direction. */
public enum Mat {
    NONE(false), CONCRETE(true), BOARD(true), STAINED(true), CRACKED(true), DAMP(true), DARK(true), FLOOR(true), SLABS(true),
    /** Direction: the way it climbs. */
    STAIRS(true),
    TILE(true), CHECKER(true), PLASTER(true), PLASTER_DARK(true), YELLOW(true), CEILING_TILE(true), WINDOW(true), SKYLIGHT(true), COFFER(true),
    LEDGE(true), GRATING(true), PARAPET(true),
    /** Direction, for everything on a wall or at an edge: the side it's on. */
    RAILING(true), FIN(true), PIPES(false), CABLES(false), BULKHEAD(false), EMERGENCY(false), PANEL(true), VENT(false), RADIATOR(true), STEEL_DOOR(true), STEEL_DOOR_TOP(true), DARK_DOOR(true),
    /** Bit 0: failing. */
    BULB(false), FLUORESCENT(true),
    /** Bit 0: failing; bit 1: along z. */
    STRIP(false), DUCT(true),
    BARRIER(true), BENCH(true), DEBRIS(false), PUDDLE(false), DRAIN(false), WATER(false),
    /** Two bits of direction, and above them which one. */
    PHOTO(false), NOTE(false), SIGN(false), CHALK(false),
    /** Which third of it, from the ground. */
    PLANT(false),
    /** The steel door out, and the block that puts you back at the foot of the stair that has no top. */
    EXIT(true), EXIT_TOP(true), LOOP(false),
    /** Climbed; the direction is the wall it's on. And what's at the top of the long one. */
    LADDER(false), WAY_UP(false),
    COT(true), LANTERN(true), MAP(true), STASH(true),
    /** The four newer areas' own surfaces; a flat's window, dark or lit. */
    PRESSED(true), DASH(true), STEEL(true), SLATS(true), RUNNER(true), PANE(true), PANE_LIT(true),
    /** What the rooms that were copied are really lined with. */
    PAPER_HOME(true), CARPET_HOME(true), PAPER_OFFICE(true), CARPET_OFFICE(true), CEILING_HOME(true),
    /** Any piece of furniture or machinery: see Things. */
    THING(true),
    /** Daylight from nowhere you can see: the number is how bright. */
    GLOW(false),
    /** The door of the first room (bit 2: its upper half), and the little one of it that stands on its floor. */
    FIRST_DOOR(false), LITTLE_ROOM(true);

    public final boolean solid;

    Mat(boolean solid) { this.solid = solid; }

    static final Mat[] ALL = values();

    public short code() { return (short) (ordinal() << 8); }

    public short code(int data) { return (short) (ordinal() << 8 | data); }

    public static Mat of(int code) { return code >= Things.FIRST ? THING : ALL[code >> 8]; }

    public static int data(int code) { return code & 255; }
}
