package net.lal.backrooms.studio;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/**
 * The Abandoned Studio, adjustable (config/backrooms_studio.json, made if missing). The layout's numbers only touch ground that is not begun yet: a 128 x 128 region keeps
 * the ones it was planned with. The ranges come from the author's brief; the exact numbers in them are [DEFAULT].
 */
public final class StudioConfig {
    /** The most exits an ordinary room has (long halls, antenna halls and stair halls may have 4, and the lookalike junction rooms 4 to 6). */
    public int maxExits = 3;
    /** The share of passages that go nowhere, and the share of links that are extra ways round. */
    public double deadEnds = 0.25, loops = 0.15;
    /** How far you can see in a straight line, in blocks, outside the long halls. */
    public int sightline = 24;

    /** How common each kind of room is, against each other. */
    public double carpetRooms = 32, speakerRooms = 25, smallRooms = 30, longHalls = 4, antennaHalls = 5, vhsRooms = 1, junctionRooms = 3;
    /** Drum rooms, piano rooms, echo chambers, tape archives, equipment stores and workshops, together; and orchestra halls, television sets and theatres, together. */
    public double workingRooms = 16, bigHalls = 5;
    /** One 128 x 128 region in this many has a room there is hardly another of. 0: none do. */
    public int strangeRooms = 20;

    /** The three levels. One region in this many has a Loading Dock, one a Backlot, and one the Rigging over its rooms (each counted by itself on each level). 0: none do. */
    public int loadingDocks = 4, backlots = 4, rigging = 3;
    /** One of a Loading Dock's shutters in this many does not lead behind it. */
    public int oddShutter = 12;
    /** The bottom level: how many of its lamps are dead, of 1. */
    public double deadLamps = 0.65;
    /** How many Still Lifes there are, against the middle level: the top level, and the bottom one. */
    public double topStillLifes = 0.5, bottomStillLifes = 2;
    /** One visit to the Rigging in this many, somebody down there is looking up. 0: never. */
    public int lookingUp = 10;

    /** How much hangs on the walls: 1 as made, 0 nothing, 2 twice as much. */
    public double wallDecor = 1;
    /** One poster in this many is the smiling sun. */
    public int sunPoster = 60;
    /** And one in this many is the gold oval one. 0: none are. */
    public int ovalPoster = 300;
    /** One ON AIR light in this many is lit, with nobody inside. */
    public int onAirLit = 40;

    /** Light switches: one flick in this many, in a carpet room, does something else. 0: never. */
    public int oddSwitch = 25;
    /** The chance, each second you look at a mirror wall, that somebody is in it. */
    public double mirrorFigure = 1 / 2400.0;

    /** One in this many places a tape could lie (a desk, a shelf, a case, a control room's or a booth's floor) has one; carpet rooms are eight times rarer. */
    public int tapeOdds = 14;
    /** Of the tapes found there: how likely your own files (config/backrooms_studio_tapes) are, against the mod's songs at 1. With no files, 0. */
    public double localTapeWeight = 1;

    /** The tape look in the rare rooms with a ring of speakers. Off: those rooms look like the others. */
    public boolean vhsEffect = true;

    /** Whether the figure that stands still is ever there, and the one that crouches. */
    public boolean stillFigure = true, crouchingFigure = true;
    /** One carpet room visit in this many, and at most once in this many minutes for each player; one visit to a ring of speakers in this many. */
    public int stillFigureOdds = 300, stillFigureMinutes = 60, crouchingFigureOdds = 8;

    /** The song: about how many hours of somebody being in the Studio there are between one time and the next (0: never), how many come while it plays (0: none), and how fast they
     * are (blocks a second; a sprinting player does 5.6) and what they do to you. */
    public double songHours = 5;
    /** How many Still Lifes come while the song plays (0: none). */
    public int songStillLifes = 12;
    /** How fast those are (blocks a second; a sprinting player does 5.6), and what one hit does. */
    public double songSpeed = 5.2, songDamage = 5;

    private static StudioConfig instance;

    public static StudioConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    /** Test hook, and for a reload. */
    public static void set(StudioConfig c) {
        instance = c;
    }

    StudioMaze.Params params() {
        StudioMaze.Params p = new StudioMaze.Params();
        p.maxExits = Math.clamp(maxExits, 1, 4);
        p.deadEnds = Math.clamp(deadEnds, 0, 0.6);
        p.loops = Math.clamp(loops, 0, 0.5);
        p.sight = Math.clamp(sightline, 12, 64);
        p.decor = Math.clamp(wallDecor, 0, 3);
        double[] w = {carpetRooms, speakerRooms, smallRooms, longHalls, antennaHalls, vhsRooms, junctionRooms, workingRooms, bigHalls};
        for (int k = 0; k < w.length; k++) p.weights[k] = Math.max(0, w[k]);
        p.strangeEvery = Math.max(0, strangeRooms);
        p.dockEvery = Math.max(0, loadingDocks);
        p.lotEvery = Math.max(0, backlots);
        return p;
    }

    private static StudioConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_studio.json");
        StudioConfig c = null;
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) { c = g.fromJson(r, StudioConfig.class); }
            if (c == null) c = new StudioConfig();
            try (Writer w = Files.newBufferedWriter(p)) { g.toJson(c, w); }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read config/backrooms_studio.json, using the defaults: {}", e.toString());
            if (c == null) c = new StudioConfig();
        }
        return c;
    }
}
