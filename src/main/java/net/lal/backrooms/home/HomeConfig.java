package net.lal.backrooms.home;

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
 * Liminal Home, adjustable (config/backrooms_liminal_home.json, made if missing). "One in so many": 0 is never. What the house is like only changes for sections not built yet. The author's
 * numbers are the doors on the Office Floors, the Front Door and how sanity goes [ANSWER 23 Dec]; the rest are [DEFAULT].
 */
public final class HomeConfig {
    /** One of the right sort of office area in so many has a glowing door in it; every sunken carpet room has one. It gets likelier by so much of itself with each floor up. */
    public int glowingDoorIn = 60;
    /** How much likelier a glowing door gets with each floor up (.1: a tenth). */
    public double glowingDoorPerFloor = .1;
    /** One section floor in so many has a glowing door back to the offices, and the Front Door. */
    public int wayBack = 40, frontDoor = 400;
    /** Great rooms, sections with a second one in the bigger rooms, stairwells that go all the way, black rooms and indoor streets: one in so many. */
    public int greatRoom = 7, secondRoom = 3, endlessStairwell = 22, voidDoorway = 70, indoorStreet = 3, streetOfHouses = 2;
    /** Minutes you're all right for, and how much sanity goes a second after that (of 100). */
    public double calmMinutes = 10, drain = .035;
    /** Minutes between the doorbell, the kitchen phone ringing, the washer starting by itself, and something elsewhere in the house, on average. 0: never. */
    public double doorbellMinutes = 14, phoneMinutes = 16, washerMinutes = 20, farSoundMinutes = 2.2;
    /** One call picked up in so many is somebody asking. */
    public int areYouHome = 14;
    /** One drawer, cupboard or fridge in so many has a paper in it. */
    public int papers = 9;
    /** How much thirst a drink from a tap takes off (of 100). */
    public float tapThirst = 4;
    /** How many times a full fridge has something in it, and a tap runs (0: for ever). */
    public int fridgeUses = 3, tapUses = 0;
    /** How many floors there are over the ground floor (up to 4) and under it (up to 8) [ANSWER 23 Dec: all of them]. */
    public int floorsUp = 4, floorsDown = 8;
    /** How many more of the lights are out for each floor down (0 to 0.1), and how fast the ceiling fans turn. */
    public double basementDarkness = .055, fanSpeed = 1;
    /** One room in so many is a strange one (too low, or too many of one thing), and one section in so many a strange place (0: none). Only where nobody had been before they were made. */
    public int strangeRoom = 51, strangePlace = 50;
    /** How often each sort of room comes up, against how often it did: 2 is twice as often, 0 never. */
    public java.util.Map<String, Double> rooms = rooms();

    private static java.util.Map<String, Double> rooms() {
        java.util.Map<String, Double> m = new java.util.LinkedHashMap<>();
        for (String s : "living kitchen dining bed bath basement laundry sunroom theatre attic garage nook normal renovation odd".split(" ")) m.put(s, 1.0);
        return m;
    }

    private static HomeConfig instance;

    public static HomeConfig get() {
        if (instance == null) set(load());
        return instance;
    }

    public static void set(HomeConfig c) {
        instance = c;
        HomePlan.WAY_BACK_IN = c.wayBack;
        HomePlan.FRONT_IN = c.frontDoor;
        HomePlan.GREAT_IN = c.greatRoom;
        HomePlan.SECOND_IN = c.secondRoom;
        HomePlan.TOWER_IN = c.endlessStairwell;
        HomePlan.BLACK_IN = c.voidDoorway;
        HomePlan.STREET_IN = c.indoorStreet;
        HomePlan.SUBURB_IN = c.streetOfHouses;
        HomePlan.STRANGE_ROOM = c.strangeRoom;
        HomePlan.STRANGE_PLACE = c.strangePlace;
        HomePlan.HIGH = HomePlan.GROUND + Math.clamp(c.floorsUp, 0, HomePlan.FLOORS - 1 - HomePlan.GROUND);
        HomePlan.LOW = HomePlan.GROUND - Math.clamp(c.floorsDown, 0, HomePlan.GROUND);
        HomePlan.DARKER = Math.clamp(c.basementDarkness, 0, .1);
        for (HomePlan.Kind k : HomePlan.Kind.values()) {
            Double w = c.rooms == null ? null : c.rooms.get(k.name().toLowerCase(java.util.Locale.ROOT));
            HomePlan.WEIGHT[k.ordinal()] = w == null ? 1 : Math.clamp(w, 0, 100);
        }
        HomePlan.forget();
    }

    private static HomeConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_liminal_home.json");
        HomeConfig c = null;
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) { c = g.fromJson(r, HomeConfig.class); }
            if (c == null) c = new HomeConfig();
            try (Writer w = Files.newBufferedWriter(p)) { g.toJson(c, w); }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read config/backrooms_liminal_home.json, using the defaults: {}", e.toString());
            if (c == null) c = new HomeConfig();
        }
        return c;
    }
}
