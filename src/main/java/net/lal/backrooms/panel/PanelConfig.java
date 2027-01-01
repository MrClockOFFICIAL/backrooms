package net.lal.backrooms.panel;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Settings for the admin panel, in {@code config/backrooms_panel.json} (written with defaults on first run). */
public final class PanelConfig {
    /** The operator level (1 to 4) each rank needs. */
    public int viewerLevel = 1, moderatorLevel = 2, adminLevel = 3;
    /** Whether viewers may see secret levels, and which exits are real. */
    public boolean viewersSeeSecrets = false;
    /** Days an entry stays in the log of what admins did (0: for ever). */
    public int logDays = 30;
    /** Requests a second one person may make, and pieces of map a second. */
    public int requestsPerSecond = 20, tilesPerSecond = 60;
    /** How far out, in blocks, the map can be asked for. */
    public int mapReach = 29_000_000;
    /** Megabytes of map kept on disk for each world. */
    public int mapCacheMegabytes = 64;
    /** Times a second the markers on the map are sent. */
    public int markersPerSecond = 4;

    /** Whether lamps that flicker burn steadily instead, for filming (blackouts still happen). */
    public boolean steadyLight = false;

    private static PanelConfig instance;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static synchronized PanelConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static boolean steady() { return get().steadyLight; }

    public static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_panel.json"); }

    public static synchronized void load() {
        PanelConfig c = null;
        Path p = path();
        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
                c = GSON.fromJson(r, PanelConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}: {}", p, e.toString());
                instance = new PanelConfig();                                                 // leave a broken file for its owner to mend
                return;
            }
        }
        instance = c == null ? new PanelConfig() : c;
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
