package net.lal.backrooms.facility;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Settings for the industrial doors, in {@code config/backrooms_doors.json} (written with defaults on first run). */
public final class DoorConfig {
    /** Seconds from being told to open to standing open, by size. */
    public Map<String, Double> openSeconds = new LinkedHashMap<>(Map.of("1x2", 1.0, "2x2", 1.4, "3x2", 1.6, "3x3", 2.0, "4x3", 2.6, "4x4", 3.2));
    /** Whether a closing door goes on through whoever is in the way, and hurts them. */
    public boolean crush = false;
    /** Half hearts of damage a tenth of a second under a closing door, if they crush. */
    public double crushDamage = 4;
    /** Whether the picture shakes, very slightly, when a big door slams close by. */
    public boolean screenShake = true;
    /** Whether the biggest doors sound a warning while they move. */
    public boolean bigDoorAlarm = true;
    /** How long they take to mine (obsidian is 50). */
    public double hardness = 100;
    /** Whether somebody can break a door they've put up in the backrooms. */
    public boolean breakableInBackrooms = true;
    /** How loud each size is (1 is usual). */
    public Map<String, Double> volume = new LinkedHashMap<>(Map.of("1x2", 1.0, "2x2", 1.0, "3x2", 1.0, "3x3", 1.0, "4x3", 1.0, "4x4", 1.0));
    /** Whether a new panel joins itself to the nearest door. */
    public boolean panelLinks = true;
    /** How far away that door can be, in blocks. */
    public int panelRange = 4;
    /** How far a keypad looks for its door. */
    public int keypadRange = 3;
    /** The fewest signs a code can have. */
    public int keypadMinLength = 4;
    /** The most signs a code can have. */
    public int keypadMaxLength = 8;
    /** Whether a code may have letters in it. */
    public boolean keypadLetters = false;
    /** Seconds a door stays open after the right code. */
    public double keypadOpenSeconds = 5;
    /** Wrong tries in a row before a keypad locks itself. */
    public int keypadTries = 3;
    /** Seconds until a keypad that has locked itself answers again. */
    public double keypadLockoutSeconds = 30;
    /** Whether only its owner or an operator can break a keypad and its door. */
    public boolean keypadProtects = true;
    /** Whether redstone opens a door past its keypad, until its owner says otherwise. */
    public boolean redstoneOverride = true;

    private static DoorConfig instance;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static synchronized DoorConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_doors.json"); }

    public double volume(DoorKind k) { return Math.clamp(volume.getOrDefault(k.size(), 1.0), 0, 2); }

    /** Ticks from being told to open to standing open. */
    public int ticks(DoorKind k) {
        Double s = openSeconds == null ? null : openSeconds.get(k.size());
        return (int) Math.round(Math.clamp(s == null ? 1.5 : s, .5, 30) * 20);
    }

    public static synchronized void load() {
        DoorConfig c = null;
        if (Files.exists(path())) {
            try (Reader r = Files.newBufferedReader(path())) {
                c = GSON.fromJson(r, DoorConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}: {}", path(), e.toString());
                instance = new DoorConfig();                                                  // leave a broken file for its owner to mend
                return;
            }
        }
        instance = c == null ? new DoorConfig() : c;
        DoorConfig d = new DoorConfig();
        if (instance.openSeconds == null) instance.openSeconds = d.openSeconds; else d.openSeconds.forEach(instance.openSeconds::putIfAbsent);
        if (instance.volume == null) instance.volume = d.volume; else d.volume.forEach(instance.volume::putIfAbsent);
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
