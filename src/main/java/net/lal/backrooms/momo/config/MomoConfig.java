package net.lal.backrooms.momo.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/**
 * Momo's settings, read from {@code config/backrooms-momo.json} at startup. The file is
 * written with defaults on first run; missing fields fall back to the defaults, so
 * older files keep working. Times are in ticks (20 per second).
 */
public final class MomoConfig {
    // ---- spawning
    /** Ticks between spawn rolls for each player inside the backrooms. */
    public int spawnCheckIntervalTicks = 600;
    /** Chance per roll that something happens (a real encounter or a false sighting). */
    public double spawnChance = 0.03;
    /** Of those, the share that are only a distant apparition. */
    public double apparitionChance = 0.3;
    /** Minimum time between real encounters for one player. */
    public int encounterCooldownTicks = 9000;
    /** Minimum time between false sightings for one player. */
    public int apparitionCooldownTicks = 2400;
    public int maxActiveMomo = 1;
    /** She never spawns closer than this to a player. */
    public double minSpawnDistance = 18;
    /** Rolls only happen if at least this many connected sections surround the player (1 = just their own). */
    public int minConnectedSections = 1;

    // ---- the entity
    public double maxHealth = 150;
    public double movementSpeed = 0.32;
    public double attackDamage = 8;
    /** How far she notices and tracks players. */
    public double detectionRange = 45;
    /** Beyond this from her target she gives up and vanishes. */
    public double stalkingRange = 60;
    /** Approach an observing Momo closer than this and she vanishes. */
    public double vanishWhenApproachedWithin = 10;

    // ---- behaviour
    /** Base chance a stalk turns into a hunt (scaled by the encounter stage, see below). */
    public double huntProbability = 0.25;
    /** After a hunt breaks off, the chance she comes back hunting from somewhere else. */
    public double resumeHuntChance = 0.4;
    /** Chance per tick that a hunt simply stops (about once every 25 s on average). */
    public double huntRandomBreakOffChancePerTick = 0.002;
    /** A hunt ends if she has had no sight of the player, and is over 16 blocks away, for this long. */
    public int huntLoseTrackTicks = 160;

    // ---- environment
    /** Average ticks between distorted ambient sounds while she is near a player. */
    public int ambientSoundIntervalTicks = 90;
    /** Average ticks between bursts of footsteps from an adjacent corridor. */
    public int footstepIntervalTicks = 160;
    /** Average ticks between light disturbances around her. */
    public int lightFlickerIntervalTicks = 70;
    /** Chance per light disturbance during a hunt that nearby players get brief Darkness. */
    public double darknessChance = 0.3;

    /**
     * Encounter progression. A player's Nth real encounter uses stage min(N, last).
     * Chances are rolled when she spawns (opening) and while she stalks (hunt).
     */
    public List<Stage> stages = defaultStages();

    public static final class Stage {
        public String note = "";
        /** Distance band for observation sightings. */
        public double observeMinDistance, observeMaxDistance;
        /** Chance the encounter opens with stalking instead of observation. */
        public double openWithStalkChance;
        /** Chance the encounter opens with a hunt. */
        public double openWithHuntChance;
        /** Chance an observation turns into stalking instead of her vanishing. */
        public double observeThenStalkChance;
        /** Multiplier on huntProbability while stalking (0 = never hunts). */
        public double huntMultiplier;

        Stage() {}

        Stage(String note, double min, double max, double stalk, double hunt, double thenStalk, double huntMul) {
            this.note = note;
            observeMinDistance = min;
            observeMaxDistance = max;
            openWithStalkChance = stalk;
            openWithHuntChance = hunt;
            observeThenStalkChance = thenStalk;
            huntMultiplier = huntMul;
        }
    }

    private static List<Stage> defaultStages() {
        List<Stage> s = new ArrayList<>();
        s.add(new Stage("1st encounter: distant observation only", 32, 45, 0.0, 0.0, 0.0, 0.0));
        s.add(new Stage("2nd: closer appearances, may follow", 20, 32, 0.1, 0.0, 0.3, 0.0));
        s.add(new Stage("3rd: stalking becomes likely", 16, 28, 0.4, 0.0, 0.6, 0.0));
        s.add(new Stage("4th+: hunting becomes possible", 14, 26, 0.55, 0.08, 0.7, 1.0));
        return s;
    }

    public Stage stage(int encounters) {
        return stages.get(Math.max(0, Math.min(encounters, stages.size() - 1)));
    }

    // ------------------------------------------------------------------ loading

    private static MomoConfig instance = new MomoConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static MomoConfig get() {
        return instance;
    }

    /** Test/command hook: replace the live settings. */
    public static void set(MomoConfig config) {
        instance = config;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("backrooms-momo.json");
    }

    public static void load() {
        Path file = path();
        MomoConfig loaded = null;
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                loaded = GSON.fromJson(r, MomoConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}, using defaults: {}", file, e.toString());
            }
        }
        if (loaded == null) loaded = new MomoConfig();
        if (loaded.stages == null || loaded.stages.isEmpty()) loaded.stages = defaultStages();
        instance = loaded;
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(loaded, w);   // writes defaults / fills in new fields
            }
        } catch (IOException e) {
            BackroomsMod.LOGGER.warn("Could not write {}: {}", file, e.toString());
        }
    }
}
