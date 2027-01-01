package net.lal.backrooms.facility;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Settings for the reinforced blocks, in {@code config/backrooms_reinforced.json} (written with defaults on first run). */
public final class ReinforcedConfig {
    /** How fast they're mined, times what's usual. */
    public double miningSpeed = 1;
    /** Whether a room closed in by anomalous-proof blocks keeps creatures from appearing in it. */
    public boolean sealedRooms = true;
    /** Whether a block shows cracks for a moment when a creature fails to break it. */
    public boolean failedCracks = true;

    private static ReinforcedConfig instance;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static synchronized ReinforcedConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_reinforced.json"); }

    public static synchronized void load() {
        ReinforcedConfig c = null;
        if (Files.exists(path())) {
            try (Reader r = Files.newBufferedReader(path())) {
                c = GSON.fromJson(r, ReinforcedConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}: {}", path(), e.toString());
                instance = new ReinforcedConfig();                                            // leave a broken file for its owner to mend
                return;
            }
        }
        instance = c == null ? new ReinforcedConfig() : c;
        save();
    }

    public static synchronized void save() {
        try (Writer w = Files.newBufferedWriter(path())) {
            GSON.toJson(get(), w);
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Could not write {}: {}", path(), e.toString());
        }
    }
}
