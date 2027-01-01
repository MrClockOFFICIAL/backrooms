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
    /** Kinds of area, by weight. */
    public double corridors = 20, dark = 12, hall = 12, ward = 10, institution = 14, cistern = 9, voidArea = 6, plaza = 11, copies = 11, housing = 9, machines = 9, archive = 9;
    /** The share of areas that are unsafe: failing lights, wet tunnels. */
    public double unsafeShare = 0.33;
    /** The share of areas (of the kinds that can) with a well through all three layers. */
    public double wellShare = 0.33;
    /** How often a wall spot gets a survey note (of those that could). */
    public double noteChance = 0.35;
    /** Her photograph hangs in one stretch of tunnel in so many, and one stretch of the main level in so many. */
    public double photoUnder = 5, photoMain = 12;

    /** The share of areas that are something to talk about (round plazas, a hall of doors; an endless hall is rarer still). */
    public double landmarks = 0.06;
    /** The share of areas with a way out, with a stair that has no top, and with the surveyors' camp. */
    public double exitChance = 0.5, loopChance = 0.2, campChance = 0.3;

    /** How many times an hour (of someone being in there) the level builds something where nobody's looking. 0 for never. */
    public double buildsPerHour = 1;

    double[] areas() {
        return new double[]{corridors, dark, hall, ward, institution, cistern, voidArea, plaza, copies, housing, machines, archive};
    }

    private static CollectiveConfig INSTANCE;

    public static CollectiveConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static void set(CollectiveConfig c) {
        INSTANCE = c;
        CollectiveGen.forget();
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
