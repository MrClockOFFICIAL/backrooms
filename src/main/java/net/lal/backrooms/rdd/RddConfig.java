package net.lal.backrooms.rdd;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** What's left of the first device's numbers (config/backrooms_rdd.json): its generators and the research computer. The machine's own are in backrooms_gate.json. */
public final class RddConfig {
    /** Generators (the clock town's bunker still runs on one): power made per tick while burning, how much they hold, and power per item of fuel. */
    public int[] generatorOutput = {25, 45, 90};
    /** How much power each of the three generators holds. */
    public int[] generatorBuffer = {30000, 80000, 250000};
    /** Power from one coal, block of coal, bucket of lava and bottle of almond water. */
    public int coal = 1600, coalBlock = 16000, lava = 20000, almondWater = 8000;
    /** How long the research computer takes to analyse a schematic (seconds). */
    public int researchSeconds = 10;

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
