package net.lal.backrooms.rdd;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Every number the Reality Displacement Device runs on, per tier (index 0 rudimentary, 1 intermediate, 2 advanced): config/backrooms_rdd.json. */
public final class RddConfig {
    /** Seconds from switching on to the rift being open, and how long it stays open. */
    public int[] activationSeconds = {45, 30, 15};
    public int[] riftSeconds = {90, 180, 600};
    /** The chance an activation goes wrong somewhere (the advanced machine never malfunctions). */
    public double[] malfunctionChance = {0.25, 0.08, 0};
    /** Generators: power made per tick while burning, and how much they hold. */
    public int[] generatorOutput = {25, 45, 90};
    public int[] generatorBuffer = {30000, 80000, 250000};
    /** Power the machine draws per tick in each stage (initialisation, synchronisation, instability, formation, holding the rift), times its tier's efficiency. */
    public int[] stageDraw = {8, 14, 18, 24, 6};
    public double[] efficiency = {1.4, 1.0, 0.7};
    /** Heat gained per second while running (0-100); at 100 it shuts itself down. It cools at coolPerSecond. */
    public double[] heatPerSecond = {0.9, 0.5, 0.15};
    public double coolPerSecond = 1.2;
    /** Fuel (power units per item). */
    public int coal = 1600, coalBlock = 16000, lava = 20000, almondWater = 8000;
    /** Rudimentary parts wear out: the chance per activation that one of them wears a step (three steps and it burns out). */
    public double wearChance = 0.35;
    /** How long the research computer takes to analyse a schematic (seconds). */
    public int researchSeconds = 10;
    /**
     * Where a rift from the overworld leads, by weight, per tier. Only "level0" is open to the device so far; other levels can be
     * added here once they're allowed (unknown ones fall back to Level 0).
     */
    public List<Map<String, Double>> destinations = List.of(new LinkedHashMap<>(Map.of("level0", 95.0, "collective", 5.0)),
            new LinkedHashMap<>(Map.of("level0", 99.0, "collective", 1.0)), new LinkedHashMap<>(Map.of("level0", 100.0)));

    private static RddConfig INSTANCE;

    public static RddConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static void set(RddConfig c) {
        INSTANCE = c;
    }

    private static RddConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_rdd.json");
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                RddConfig c = g.fromJson(r, RddConfig.class);
                if (c != null) return c;
            }
            RddConfig c = new RddConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                g.toJson(c, w);
            }
            return c;
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
            return new RddConfig();
        }
    }
}
