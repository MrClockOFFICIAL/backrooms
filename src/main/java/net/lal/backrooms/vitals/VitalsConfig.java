package net.lal.backrooms.vitals;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Thirst and stamina everywhere in the backrooms (config/backrooms_vitals.json). Thirst: seconds per point lost in each level (the Parking Lot's
 * own 12 s, with its fog and heat, stays in {@code level1/Thirst}); stamina: what each thing costs and how fast it comes back.
 * All numbers approved by the author on 8 Dec (the per-level rates and the stamina numbers).
 */
public final class VitalsConfig {
    /** Seconds per point of thirst, per level. */
    public double level0 = 24, poolrooms = 36, mill = 20, potholes = 10, motion = 30, collective = 24, dreamworld = 60, lattice = 24, level64bit = 30, pipeDreams = 18;
    /** Bumped when the stamina defaults change, so an older file is replaced (13 Dec: costs cut to a third, and walking-only at 25). */
    public int configVersion = 2;
    /**
     * Stamina (out of 100): sprinting per second, a jump, swimming per second, recovery per second; {@code walkOnlyAt}: at or under this you can only
     * walk (no sprinting); {@code exhaustedUntil}: the level it must recover to before you can sprint again. [ANSWER 13 Dec: "go down a lot slower",
     * "once it hits 25% you can only walk"; the third and the 35 are [DEFAULT].]
     */
    public double sprintCost = 4, jumpCost = 2.5, swimCost = 2, recovery = 15, walkOnlyAt = 25, exhaustedUntil = 35;
    /** Below this thirst, stamina recovers at half speed. */
    public double thirstySlowBelow = 25;

    private static VitalsConfig INSTANCE;

    public static VitalsConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    private static VitalsConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_vitals.json");
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                VitalsConfig c = g.fromJson(r, VitalsConfig.class);
                if (c != null && c.configVersion >= 2) return c;      // (an older file has the old, faster costs: it is replaced)
            }
            VitalsConfig c = new VitalsConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                g.toJson(c, w);
            }
            return c;
        } catch (Exception e) {
            return new VitalsConfig();
        }
    }
}
