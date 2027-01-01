package net.lal.backrooms.facility;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Settings for what goes with the doors: airlocks, lockdowns, cards, cameras, shutters, ducts, lights, frames, cells and wear, in {@code config/backrooms_facility.json} (written with defaults on first run). */
public final class FacilityConfig {
    /** Seconds an airlock takes between one door sealing and the other opening. */
    public double airlockSeconds = 3;
    /** How loud a lockdown's alarm is. */
    public double alarmVolume = 1;
    /** How far off a lockdown's alarm is heard, in blocks. */
    public int alarmRange = 64;
    /** Seconds a lockdown's alarm goes on (0: until it's lifted). */
    public int alarmSeconds = 60;
    /** How many levels of keycard there are. */
    public int cardLevels = 5;
    /** Degrees a second a camera pans. */
    public double cameraPan = 9;
    /** How many points wide a camera's picture is. */
    public int cameraWidth = 160;
    /** How many points high a camera's picture is. */
    public int cameraHeight = 120;
    /** Pictures a second from a camera. */
    public double cameraFrames = 5;
    /** How many cameras can be live at once for one player. */
    public int cameraFeeds = 4;
    /** Blocks a second a shutter rolls. */
    public double shutterSpeed = 1.2;
    /** How far off crawling in a duct is heard by what listens. */
    public int ductNoise = 20;
    /** Minutes one full battery block keeps its lights burning. */
    public double batteryMinutes = 120;
    /** The widest a frame for a door of your own can be. */
    public int frameWidth = 16;
    /** The highest a frame for a door of your own can be. */
    public int frameHeight = 12;
    /** Blocks a second a big frame's panels move. */
    public double frameSpeed = 1;
    /** Whether doors and steel show dents, claw marks and scorching. */
    public boolean wear = true;
    /** Whether a sealed containment cell keeps a creature in. */
    public boolean cellsHold = true;

    private static FacilityConfig instance;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static synchronized FacilityConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_facility.json"); }

    public static synchronized void load() {
        FacilityConfig c = null;
        if (Files.exists(path())) {
            try (Reader r = Files.newBufferedReader(path())) {
                c = GSON.fromJson(r, FacilityConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}: {}", path(), e.toString());
                instance = new FacilityConfig();                                            // leave a broken file for its owner to mend
                return;
            }
        }
        instance = c == null ? new FacilityConfig() : c;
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
