package net.lal.backrooms.stilllife;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Every number of the Still Lifes, in {@code config/backrooms_still_life.json}. Distances in blocks, times in seconds, unless the name says otherwise. */
public final class StillLifeConfig {
    /** Whether there are any at all. */
    public boolean enabled = true;

    /** One in this many Level 0 sections, Studio rooms, Studio carpet rooms and Studio tape rooms has one. {@code office} waits for the office floors. */
    public static final class Spawn {
        /** One Level 0 section, Studio room and office area in this many has one (0: none). */
        public int level0 = 150, studio = 40, office = 40;
        /** One Studio carpet room in this many has one (0: none). */
        @SerializedName("studio_carpet") public int studioCarpet = 100;
        /** In a tape room the harmless figure is one in 8; a Rusher in black is there instead this rarely. */
        @SerializedName("studio_vhs") public int studioVhs = 80;
    }
    /** Where they are, and how often. */
    public Spawn spawn = new Spawn();
    /** None in the first minutes of a world. */
    public double firstMinutes = 5;
    /** The most near one player at once: of all kinds, and Rushers. */
    public int maxNear = 2, maxRushersNear = 1;
    /** How many blocks away still counts as near. */
    public double nearRange = 48;

    public static final class Types {
        /** How often each kind is picked, next to the others. */
        public double poser = 30, follower = 35, mimic = 20, rusher = 15;
    }
    /** The shares of the four kinds (they need not add up to 100). */
    public Types types = new Types();

    /** How wrong they are: 1 as designed, less is milder, more is worse (0.2 to 1.5). */
    public double extremeness = 1;
    /** The colour of the putty: above 0 a little warmer than the skin, below 0 a little greyer (-0.2 to 0.2). */
    public double puttyShift = 0.03;

    /** Hit points of each kind (a player has 20). */
    public double poserHealth = 14, followerHealth = 14, mimicHealth = 16, rusherHealth = 24;
    /** Their skin is easy to breach: what hurts them hurts this much more. */
    public double damageTaken = 1.5;
    /** What one hit from a Mimic and a Rusher does, in hit points. */
    public double mimicDamage = 5, rusherDamage = 7;

    /** How far away they notice you, and how far you have to get before each kind gives up, in blocks. */
    public double noticeRange = 16, followerGiveUp = 48, rusherGiveUp = 48, mimicGiveUp = 24;
    /** A Follower stays between so many blocks behind you, and walks this fast (blocks a second). */
    public double followNear = 4, followFar = 10, followSpeed = 2.4;
    /** A Rusher goes once you are this near, in blocks (each has its own distance between the two); how fast (blocks a second), for how many seconds, and how long it rests after. */
    public double rushMin = 10, rushMax = 16, rushSpeed = 9, rushSeconds = 4, rushRestMin = 5, rushRestMax = 12;
    /** A Rusher also goes when you have been near it in plain view for this long, or turn your back on it. */
    public double rushLinger = 14;
    /** How close a Mimic has to be to touch you, in blocks, and seconds before it moves. */
    public double mimicTouch = 2, mimicDelay = 2.5;
    /** Seconds a Poser has to be out of sight before it can stand differently. */
    public double poserUnwatched = 6;

    /** Sanity lost to a face close by, and to a Rusher; how many times as much if it looks like a friend; how close a face counts, in blocks; seconds between two losses. */
    public double faceSanity = 1.5, rushSanity = 6, friendSanity = 2, faceRange = 6, faceEvery = 6;

    /** How often a skin from your own folder is worn, next to each of the ones that come with the mod. */
    @SerializedName("local_skin_weight") public double localSkinWeight = 1;
    /** Whether some of them wear the skins of people who are playing. */
    public boolean impostors = true;
    /** Of the Still Lifes that appear while somebody else is online. {@code self_chance}: of those that appear when you are alone. */
    @SerializedName("impostor_chance") public double impostorChance = 0.05;
    /** Of those that appear when you are alone, the share that wears your own skin (0 to 1). */
    @SerializedName("self_chance") public double selfChance = 0.01;
    /** Whether a dead one leaves its clothes. */
    public boolean dropClothes = true;
    /** The least time a dead one stands there before it can be gone. */
    public double statueSeconds = 20;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static StillLifeConfig instance;

    public static StillLifeConfig get() {
        if (instance == null) load();
        return instance;
    }

    /** Test hook. */
    public static void set(StillLifeConfig c) { instance = c; }

    public static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_still_life.json"); }

    public static void load() {
        Path file = path();
        StillLifeConfig c = null;
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                c = GSON.fromJson(r, StillLifeConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}: {}. Using the defaults, and leaving the file alone.", file, e.toString());
                instance = new StillLifeConfig();
                return;
            }
        }
        if (c == null) c = new StillLifeConfig();
        if (c.spawn == null) c.spawn = new Spawn();
        if (c.types == null) c.types = new Types();
        instance = c;
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) { GSON.toJson(c, w); }
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("Could not write {}: {}", file, e.toString());
        }
    }
}
