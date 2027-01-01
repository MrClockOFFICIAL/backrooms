package net.lal.backrooms.clock;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Settings for the clock town, in {@code config/backrooms_clock.json} (written with defaults on first run). */
public final class ClockConfig {
    /** Real minutes in one of the town's days. */
    public double dayMinutes = 60;
    /** How fast the tower's hands and the town's day go: 2 is twice the speed. */
    public double handSpeed = 1;
    /** One night in so many has a thirteenth hour (0: none), never the first; and how many real minutes it lasts. */
    public int thirteenthOneNightIn = 20;
    /** Real minutes a thirteenth hour lasts. */
    public double thirteenthMinutes = 4;
    /** Residents walking about near one player at most, and how many of the beds have somebody in them (0 to 1). */
    public int residentsNearPlayer = 40;
    /** How many of the beds have somebody in them (0 to 1). */
    public double population = .65;
    /** Standing with the town, -100 to 100: what is gained and lost. */
    public int standingFavour = 8, standingGreeting = 1, standingRude = -3, standingTheft = -10, standingHurt = -25, standingKill = -60;
    /** Ticks you stay wanted, and are held in a cell; the chance a policeman's shot with the taser misses. */
    public int wantedTicks = 2400, cellTicks = 900;
    /** The chance a policeman's shot with the taser misses (0 to 1). */
    public double soldierMiss = .3;
    /** What a policeman's shot does, in hit points. */
    public float soldierDamage = 4;
    /** Hurt done by the Works' machinery; and how much faster it runs in the thirteenth hour. */
    public float worksDamage = 12;
    /** What a steam valve in the tunnels does to somebody standing in it. */
    public float steamDamage = 1;
    /** How many times as fast the town's hands and the Works turn in a thirteenth hour. */
    public double worksRush = 2.5;

    private static ClockConfig instance;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static synchronized ClockConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("backrooms_clock.json"); }

    public static synchronized void load() {
        ClockConfig c = null;
        Path p = path();
        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
                c = GSON.fromJson(r, ClockConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}: {}", p, e.toString());
                instance = new ClockConfig();                                                 // leave a broken file for its owner to mend
                return;
            }
        }
        if (c == null) c = new ClockConfig();
        c.dayMinutes = Math.max(1, Math.min(1440, c.dayMinutes));
        c.handSpeed = Math.max(.05, Math.min(20, c.handSpeed));
        c.population = Math.max(0, Math.min(1, c.population));
        c.residentsNearPlayer = Math.max(0, Math.min(150, c.residentsNearPlayer));
        instance = c;
        try (Writer w = Files.newBufferedWriter(p)) {
            GSON.toJson(c, w);
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Could not write {}: {}", p, e.toString());
        }
    }
}
