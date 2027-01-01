package net.lal.backrooms.fun;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Level Fun, adjustable (config/backrooms_level_fun.json, made if missing). "One in so many": 0 is never. What the ground is like only changes where nobody has been. All of it [DEFAULT], from the plan of 24 Dec. */
public final class FunConfig {
    /** One quarter of an area (32 x 32 blocks) in so many has a real way out, and how many times as many have a false one. */
    public int exit = 150, fakeExits = 12;
    /** One quarter of an area in so many has somebody's camp. */
    public int camp = 250;
    /** One area (64 x 64) in so many has each of these. */
    public int playRoom = 5, longHall = 3, lonelyParty = 2, musicRoom = 5, blacklightRoom = 5, darkParty = 4, kitchen = 12, sealedRoom = 3;
    /** One of the deepest ball pits in so many lets you out into another level. */
    public int pitOut = 3;
    /** One party table in so many has something to read on it. */
    public int papers = 9;
    /** One area in so many has smoke in it, from the second step on. */
    public int smoke = 4;
    /** One of the Partypooper's camps in so many is empty. */
    public int emptyCamps = 6;
    /** Of the messages that turn up behind you, one in so many has your name in it (0: never). */
    public int named = 60;
    /** The most Partygoers near somebody, by how far in they are; and the chance of one more every two seconds. */
    public int[] partygoers = {1, 2, 3, 4, 5};
    /** The chance of one more Partygoer every two seconds, by how far in they are (five steps). */
    public double[] comes = {.02, .05, .07, .09, .12};
    /** The ways in nobody tells you about, one in so many of each (0: never): Motion's pits, Level 0's crawl holes, the poolrooms' slides, the Studio's dressing rooms, the offices' stairwells. */
    public int motionPits = 8, crawlHoles = 60, poolSlides = 80, dressingRooms = 150, stairwells = 150;
    /** Hours somebody spends deep in, on average, before the Party starts (0: never). */
    public double partyHours = 6;
    /** Minutes till all the Rave Fuel is out of you. */
    public double fuelMinutes = 25;
    /** How much longer (2: twice as long) the good and the bad of a can last; and how much of the tolerance bar one fills. */
    public double rush = 1, crash = 1, tolerance = .2;
    /** How fast the smoke gets to you (0: it doesn't). */
    public double smokeStrength = 1;
    /** How far from an Entrance Room, in blocks, the 2nd, 3rd, 4th and 5th steps start: fewer lights, more mess, more of them. */
    public int[] steps = {96, 224, 416, 700};
    /** Seconds the Entrance Room's doors have to be held without a ticket. */
    public double holdSeconds = 10;

    private static FunConfig instance;

    public static FunConfig get() {
        if (instance == null) set(load());
        return instance;
    }

    public static void set(FunConfig c) {
        instance = c;
        FunPlan.EXIT_IN = c.exit;
        FunPlan.FAKES = c.fakeExits;
        FunPlan.CAMP_IN = c.camp;
        FunPlan.PLAY_IN = c.playRoom;
        FunPlan.LONG_IN = c.longHall;
        FunPlan.LONELY_IN = c.lonelyParty;
        FunPlan.MUSIC_IN = c.musicRoom;
        FunPlan.BLACKLIGHT_IN = c.blacklightRoom;
        FunPlan.DARK_IN = c.darkParty;
        FunPlan.KITCHEN_IN = c.kitchen;
        FunPlan.SEALED_IN = c.sealedRoom;
        FunPits.OUT_IN = c.pitOut;
        FunDoors.HOLD = (int) Math.max(1, c.holdSeconds * 20);
        FunSmoke.IN = c.smoke;
        FunDirector.EMPTY_IN = Math.max(1, c.emptyCamps);
        FunThings.NAMED_IN = c.named;
        FunWays.MOTION_IN = c.motionPits;
        FunWays.CRAWL_IN = c.crawlHoles;
        FunWays.SLIDE_IN = c.poolSlides;
        FunWays.STUDIO_IN = c.dressingRooms;
        FunWays.OFFICE_IN = c.stairwells;
        FunParty.HOURS = c.partyHours;
        if (c.partygoers != null && c.partygoers.length == 5) FunDirector.MOST = c.partygoers;
        if (c.comes != null && c.comes.length == 5) FunDirector.COME = c.comes;
        FunBody.RUSH = Math.max(0, c.rush);
        FunBody.CRASH = Math.max(0, c.crash);
        FunBody.TOLERANCE = Math.max(0, c.tolerance);
        FunBody.THICK = Math.max(0, c.smokeStrength);
        if (c.steps != null && c.steps.length == 4) System.arraycopy(c.steps, 0, FunPlan.STEPS, 0, 4);
        FunBody.EMPTIES_IN = Math.max(.1, c.fuelMinutes);
        c.papers = Math.max(1, c.papers);
        FunPlan.forget();
    }

    private static FunConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_level_fun.json");
        FunConfig c = null;
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) { c = g.fromJson(r, FunConfig.class); }
            if (c == null) c = new FunConfig();
            try (Writer w = Files.newBufferedWriter(p)) { g.toJson(c, w); }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read config/backrooms_level_fun.json, using the defaults: {}", e.toString());
            if (c == null) c = new FunConfig();
        }
        return c;
    }
}
