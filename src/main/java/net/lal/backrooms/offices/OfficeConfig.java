package net.lal.backrooms.offices;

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
 * The Office Floors, adjustable (config/backrooms_offices.json, made if missing). "One in so many": 0 is never. What the ground is like only changes for sections not built yet, so
 * change those before exploring. The author's numbers are the ways up [ANSWER 23 Dec]; the rest are [DEFAULT]. How many Still Lifes there are is in backrooms_still_life.json
 * ("office": one room in so many).
 */
public final class OfficeConfig {
    /** The ways up from Level 0: one section with upper floors in so many has a long stairwell, one a hatch; one section of any sort in so many a lift. */
    public int stairwellUp = 5, hatchUp = 25, liftUp = 60;
    /** One core in so many has the door out, on the top floor. */
    public int roofDoor = 40;
    /** One room with rotten floors in so many has a hole in it. */
    public int holes = 25;
    /** The share of a floor that's dark, and that's decayed, from the lowest floor to the highest. */
    public double[] dark = OfficePlan.DARK.clone(), decayed = OfficePlan.DECAYED.clone();
    /** One area of the right sort in so many. */
    public int theDepartment = 160, theOfficeLeftOn = 220, theWindow = 220, noCarpet = 260, sunkenCarpet = 900, openPlan = 30;
    /** Of a hundred areas big enough, how many are a cafeteria, a call centre, a boiler room and so on; and of a hundred sections without lifts, how many have an atrium, an auditorium or a mezzanine. */
    public int newerAreas = 15, bigSpaces = 16;
    /** One cubicle farm or empty floor in so many: a lawn, water over the carpet, dust sheets, or still 1974; and one long area in so many a corridor that shrinks. */
    public int lawn = 130, flooded = 130, dustSheets = 110, seventies = 110, shrinkingCorridor = 30;
    /** Of a building's three lifts: how many in a hundred move, and how many are jammed open with a ladder in the shaft. The rest never open. */
    public int liftsMove = 45, liftsJammed = 25;
    /** One longer ride in so many stops somewhere nobody asked for. 0: never. */
    public int oddStop = 9;
    /** Minutes between a phone ringing near you, a copier or printer starting by itself, and something far off, on average. 0: never. */
    public double phoneMinutes = 12, printerMinutes = 15, farSoundMinutes = 2.5;
    /** One call picked up in so many is only somebody breathing. */
    public int breathing = 12;
    /** How many drinks are in a water cooler, and how much thirst one takes off (of 100). */
    public int coolerDrinks = 4;
    /** How much thirst one drink from a cooler takes off (of 100). */
    public float coolerThirst = 10;
    /** One drawer, cabinet, tray or printer in so many has a paper in it. */
    public int papers = 9;
    /** One computer with a login screen in so many still works. */
    public int workingComputer = 400;

    private static OfficeConfig instance;

    public static OfficeConfig get() {
        if (instance == null) set(load());
        return instance;
    }

    public static void set(OfficeConfig c) {
        instance = c;
        OfficeLinks.STAIRS_IN = c.stairwellUp;
        OfficeLinks.HATCH_IN = c.hatchUp;
        OfficeLinks.LIFT_IN = c.liftUp;
        OfficePlan.ROOF_DOOR_IN = c.roofDoor;
        OfficePlan.HOLES_IN = c.holes;
        for (int k = 0; k < OfficePlan.DARK.length; k++) {
            if (c.dark != null && k < c.dark.length) OfficePlan.DARK[k] = Math.clamp(c.dark[k], 0, 1);
            if (c.decayed != null && k < c.decayed.length) OfficePlan.DECAYED[k] = Math.clamp(c.decayed[k], 0, 1);
        }
        OfficePlan.RARE_DEPARTMENT = c.theDepartment;
        OfficePlan.RARE_LEFT_ON = c.theOfficeLeftOn;
        OfficePlan.RARE_WINDOW = c.theWindow;
        OfficePlan.RARE_NO_CARPET = c.noCarpet;
        OfficePlan.RARE_SUNKEN = c.sunkenCarpet;
        OfficePlan.RARE_ENDLESS = c.openPlan;
        OfficePlan.NEW_AREAS = c.newerAreas;
        OfficeHalls.IN_HUNDRED = c.bigSpaces;
        OfficePlan.RARE_LAWN = c.lawn;
        OfficePlan.RARE_FLOODED = c.flooded;
        OfficePlan.RARE_SHEETS = c.dustSheets;
        OfficePlan.RARE_SEVENTIES = c.seventies;
        OfficePlan.RARE_SHRINK = c.shrinkingCorridor;
        OfficePlan.LIFTS_MOVE = c.liftsMove;
        OfficePlan.LIFTS_JAMMED = c.liftsJammed;
        OfficePlan.forget();
    }

    private static OfficeConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_offices.json");
        OfficeConfig c = null;
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) { c = g.fromJson(r, OfficeConfig.class); }
            if (c == null) c = new OfficeConfig();
            try (Writer w = Files.newBufferedWriter(p)) { g.toJson(c, w); }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read config/backrooms_offices.json, using the defaults: {}", e.toString());
            if (c == null) c = new OfficeConfig();
        }
        return c;
    }
}
