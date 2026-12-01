package net.lal.backrooms.collective;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** The Collective's numbers (config/backrooms_collective.json): how often each kind of sector turns up, and its rarities. */
public final class CollectiveConfig {
    /** Sector styles, by weight: bulb corridors, dark passages, institutional wing, wards, pillar hall, cistern, mine, void, plaza. */
    public double bulbs = 20, dark = 12, institution = 14, ward = 10, pillarHall = 12, cistern = 8, mine = 8, voidSector = 5, plaza = 9;
    /** The chance a sector is a landmark (of the kinds its style allows). */
    public double landmarkChance = 0.06;
    /** The share of sectors that are unsafe: drops, flooded tunnels, failing lights. */
    public double unsafeShare = 0.35;
    /** Per cell: a stairwell up and out to Level 0; the endless stair; a stairwell down to the tunnels; the surveyors' camp. */
    public double exitChance = 0.025, loopChance = 0.006, downChance = 0.2, campChance = 0.012;
    /** How often a wall spot gets a survey note (of those that could). */
    public double noteChance = 0.35;
    /** The pillar halls' height. */
    public int hallHeight = 16;
    /** How far round each player cells are built (cells of 32). */
    public int buildRadius = 3;

    double[] weights() {
        return new double[]{bulbs, dark, institution, ward, pillarHall, cistern, mine, voidSector, plaza};
    }

    private static CollectiveConfig INSTANCE;

    public static CollectiveConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static void set(CollectiveConfig c) {
        INSTANCE = c;
    }

    private static CollectiveConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_collective.json");
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                CollectiveConfig c = g.fromJson(r, CollectiveConfig.class);
                if (c != null) return c;
            }
            CollectiveConfig c = new CollectiveConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                g.toJson(c, w);
            }
            return c;
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
            return new CollectiveConfig();
        }
    }
}
