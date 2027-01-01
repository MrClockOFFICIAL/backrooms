package net.lal.backrooms.lodger;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/**
 * Every number of the Lodger, in {@code config/backrooms_lodger.json}. Seconds unless the name says otherwise. All of these are
 * [DEFAULT]s (the author's brief gave the first group; the rest are Claude's), written back with the defaults filled in on load.
 */
public final class LodgerConfig {
    /** Whether there is one at all. */
    public boolean enabled = true;
    /** Minutes between appearances for one player (a fresh roll each time), and before the first. */
    public double minMinutes = 8, maxMinutes = 15, firstMinMinutes = 5, firstMaxMinutes = 10;
    /** After being driven off (light or hurt) it stays away this long, in minutes. */
    public double awayMinMinutes = 20, awayMaxMinutes = 30;
    /** How far from you it shadows you along the ceiling. */
    public double followDistance = 7;
    /** Stay within this many blocks of one spot for {@link #lingerSeconds} and it creeps overhead. */
    public double lingerRadius = 3, lingerSeconds = 8;
    /** The last warning, directly overhead, before it drops. */
    public double warnSeconds = 1.5;
    /** What it does when it drops on somebody, in hit points. */
    public float dropDamage = 10;
    /** Seconds you are slowed after it. */
    public double slownessSeconds = 4;
    /** Stepping this far from under it during the warning makes it miss; after a miss it lies on the floor this long. */
    public double dodgeDistance = 2, floorSeconds = 3;
    /** A lit flashlight held on it this long drives it off. */
    public double flashlightSeconds = 3;
    /** It will not drop from a ceiling more than this many blocks above you. */
    public double maxDropCeiling = 6;
    /** While you look straight at it, it freezes (and your sanity drains); stare longer than this and it comes anyway. */
    public double stareLimitSeconds = 20, stareSanityPerSecond = 1.2;
    /** If you do not linger it gives up after this long, in minutes. */
    public double giveUpMinutes = 5;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static LodgerConfig instance;

    public static LodgerConfig get() {
        if (instance == null) load();
        return instance;
    }

    /** Test hook. */
    public static void set(LodgerConfig c) {
        instance = c;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("backrooms_lodger.json");
    }

    public static synchronized void load() {
        Path file = path();
        LodgerConfig loaded = null;
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                loaded = GSON.fromJson(r, LodgerConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}, using defaults: {}", file, e.toString());
            }
        }
        if (loaded == null) loaded = new LodgerConfig();
        instance = loaded;
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(loaded, w);
            }
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("Could not write {}: {}", file, e.toString());
        }
    }

    public int ticks(double seconds) {
        return (int) Math.round(seconds * 20);
    }

    private LodgerConfig() {}
}
