package net.lal.backrooms.dreamworld;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/** The Dreamworld's numbers (config/backrooms_dreamworld.json). Changes show on ground nobody has been near yet. */
public final class DreamConfig {
    /** The great crater in the Village Hills that leads back to Motion: its middle, in each region of hills, and how wide. */
    public int craterX = 180, craterZ = 96, craterRadius = 172;
    /** Falling this low in its shaft sends you back to Motion. */
    public int craterTriggerY = 20;
    /** Village Hills: a house in each square of this size, with this chance. */
    public int houseEvery = 58;
    /** Village Hills: how many of the places for a house have one (0 to 1). */
    public double houseOdds = 0.72;
    /** The Sky Platform's walkway: how far from where you arrive to the slit at its end. */
    public int skyLength = 600;
    /** The Cornflower Corridor's length. */
    public int corridorLength = 400;
    /** The Poppy Line: how many carriages. */
    public int trainCarriages = 28;
    /** Wind Farm City: how far apart the turbines stand, how many of the places for one have one, and the same for the floating spheres. */
    public int turbineEvery = 74;
    /** Wind Farm City: how many of the places for a turbine have one (0 to 1). */
    public double turbineOdds = 0.8;
    /** Wind Farm City: how far apart the places for floating spheres are, in blocks. */
    public int sphereEvery = 64;
    /** Wind Farm City: how many of the places for a sphere have one (0 to 1). */
    public double sphereOdds = 0.4;
    /** About one chunk in this many has a sheet of paper lying in it. */
    public int paperOdds = 40;
    /** Whether its two songs play, and how many minutes of only the breeze there are between them. [ANSWER 31 Dec: 5 to 10] */
    public boolean music = true;
    /** Minutes of only the breeze between two songs, at least and at most. */
    public double musicMinMinutes = 5, musicMaxMinutes = 10;

    private static DreamConfig INSTANCE;

    public static DreamConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static void set(DreamConfig c) {
        INSTANCE = c;
    }

    private static DreamConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_dreamworld.json");
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                DreamConfig c = g.fromJson(r, DreamConfig.class);
                if (c != null) return c;
            }
            DreamConfig c = new DreamConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                g.toJson(c, w);
            }
            return c;
        } catch (Exception e) {
            return new DreamConfig();
        }
    }
}
