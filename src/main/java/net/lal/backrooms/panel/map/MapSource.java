package net.lal.backrooms.panel.map;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One level's map: asks that level's own planner what is (or would be) somewhere, without building or loading anything. A level that gets a new generator only
 * needs a new one of these ({@link Maps#source}).
 */
public interface MapSource {
    /** @param y0 the floor @param y1 the highest anybody on it can be @param sky open above: its real blocks are looked at from the top, not from head height
     *  @param low the lowest anybody on it can be: in a pit, a pool, or a hole on the way to the floor below
     *  @param at where it is, for the floors that aren't over one another but somewhere else altogether: {x, z}. Null for the rest */
    record Floor(String id, String title, int y0, int y1, boolean sky, int[] at, int low) {
        public Floor(String id, String title, int y0, int y1) { this(id, title, y0, y1, false, null); }
        public Floor(String id, String title, int y0, int y1, boolean sky, int[] at) { this(id, title, y0, y1, sky, at, y0 - 1); }
        /** The same floor with holes in it, down to there. */
        public Floor downTo(int low) { return new Floor(id, title, y0, y1, sky, at, low); }
        public Floor(String id, String title, int y0, int y1, boolean sky) { this(id, title, y0, y1, sky, null); }
    }

    /** A kind of point. {@code icon}: one of the panel's own; {@code near}: only shown when looking closely; {@code secret}: not for viewers. */
    record Kind(String id, String title, String icon, int colour, boolean near, boolean secret) {}

    /** The drawing to be done, on another thread. {@code stamp}: changes whenever the same square would come out different (somebody has built there since). */
    record Job(String stamp, Consumer<Canvas> draw) {}

    List<Floor> floors(ServerLevel L);

    List<Kind> kinds();

    /** How wide a square is, in blocks: from afar (0) and close to (1). */
    int size(int detail);

    /** On the server's thread, and quick: gathers what it needs to know about the world, and gives back the rest of the work. */
    Job ask(ServerLevel L, int floor, int detail, int i, int j);

    /** Blocks by where they are in their chunk (x and z 0 to 15) and how high. */
    interface Blocks { BlockState at(int x, int y, int z); }

    /** One column held against the plan: {@code x, z} in the world, {@code cx, cz} in its chunk. 0: the plan can't say, 1: as planned, 2: not. */
    interface Check { int at(int x, int z, Blocks b, int cx, int cz); }

    /** The plan of a patch, to hold the world against: asked for on the server's thread, worked out on another. Null: this map can't be checked. */
    default Supplier<Check> check(ServerLevel L, int floor, int x0, int z0, int w, int d) { return null; }

    /** What a floor has along a line: one of {@link PlanMap}'s words for each place on it and, where there's sky, how high the ground is. */
    record Slice(byte[] what, short[] top) {}

    /** The plan of every floor along a line of places; asked for on the server's thread, worked out on another. Null: there isn't one. */
    default Supplier<Slice[]> slice(ServerLevel L, int[] x, int[] z) { return null; }

    /** Which of its kinds of point take you from a floor to the next one up or down. Null: none do. */
    default String climbs() { return null; }

    /** How wide the pieces are that a level is built in, for the lines drawn between them. */
    default int piece() { return 64; }

    /** Whether a piece has to be put back to how the ground was before anything was built there, before it's built again. */
    default boolean bare() { return true; }

    /** How far down and up a piece goes that's built over again. */
    default int[] span(ServerLevel L, int floor) { return new int[]{L.getMinY(), L.getMaxY()}; }

    /**
     * Builds the piece a place is in over again, as the plan has it. Gives back a step of the work, to be run once a tick until it says it's done; null if this level
     * can't be built in pieces, or nobody has been there yet.
     */
    default java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) { return null; }

    /** Words for the person looking, if the map needs any ("only what has been explored"). */
    default String note() { return ""; }
}
