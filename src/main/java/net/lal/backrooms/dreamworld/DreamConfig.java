package net.lal.backrooms.dreamworld;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/**
 * The Dreamworld's numbers (config/backrooms_dreamworld.json): where its return hole is, how many houses there are,
 * how long the long things are, how far round each player it is built. Areas sit {@link DreamLayout#SPACING} apart along x.
 */
public final class DreamConfig {
    /** The terraced hole in the Village Hills that leads back to Motion: where (x, z), how wide, how deep, how many sunk houses on its slopes. */
    public int pitX = 150, pitZ = 110, pitRadius = 34, pitDepth = 56, pitHouses = 5;
    /** Falling this low in the hole sends you back to Motion. */
    public int pitTriggerY = 24;
    /** Village Hills: a house in each square of this size with this chance (houses are far apart). */
    public int houseSpacing = 160;
    public double houseChance = 0.55;
    /** The Sky Platform's walkway: how far from where you arrive to the slit at its end. */
    public int skyLength = 600;
    /** The Cornflower Corridor's length. */
    public int corridorLength = 400;
    /** The Poppy Line: how many carriages. */
    public int carriages = 12;
    /** Wind Farm City: how far apart the turbines stand, and how many glass spheres float over each 160-block square (chance). */
    public int turbineSpacing = 150;
    public double sphereChance = 0.5;
    /** How many cells (of 32) are built round each player. */
    public int buildRadius = 4;
    /** Distant chimes, in ticks between them (per player). */
    public int chimeMin = 900, chimeMax = 2600;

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
