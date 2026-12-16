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
    /**
     * Which version of the defaults this file was written with. A file from an older
     * version is replaced with the current defaults on load (old files lack the field
     * and read as 0).
     */
    public int configVersion = 0;
    public static final int CURRENT_VERSION = 6;

    /** Her look: "random" (each Momo one or the other, half and half), "new" (the bird-human hybrid of Beta 1.0.01) or "classic" (Alpha and Beta 1.0). */
    public String look = "random";

    /**
     * Her sounds: "match" (the default: a classic-look Momo uses the old sounds, a new-look one the new voice),
     * "new" (always the new set) or "classic" (always the old set: drone, reversed vanish, stinger sweep).
     */
    public String sounds = "match";

    public int spawnCheckIntervalTicks = 600;
    /** Chance per roll that something happens (a real encounter or a false sighting). */
    public double spawnChance = 0.4;
    /** Of those, the share that are only a distant apparition. */
    public double apparitionChance = 0.25;
    /** Minimum time between real encounters for one player. */
    public int encounterCooldownTicks = 3000;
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
    public double vanishWhenApproachedWithin = 8;

    // ---- behaviour
    /** Base chance a stalk turns into a hunt (scaled by the encounter stage, see below). */
    public double huntProbability = 0.35;
    /** After a hunt breaks off, the chance she comes back hunting from somewhere else. */
    public double resumeHuntChance = 0.25;
    /** Chance per tick that a hunt simply stops (about once every 25 s on average). */
    public double huntRandomBreakOffChancePerTick = 0.0006;
    /** A hunt ends if she has had no sight of the player, and is over 16 blocks away, for this long. */
    public int huntLoseTrackTicks = 220;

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
        s.add(new Stage("1st encounter: she only watches from a distance, and leaves", 30, 44, 0.0, 0.0, 0.0, 0.0));
        s.add(new Stage("2nd: she watches, and may follow you for a while; never hunts", 26, 40, 0.15, 0.0, 0.35, 0.0));
        s.add(new Stage("3rd: watches or follows; never hunts", 22, 36, 0.25, 0.0, 0.45, 0.0));
        s.add(new Stage("4th: watches or follows; never hunts", 20, 34, 0.3, 0.0, 0.5, 0.0));
        s.add(new Stage("5th: watches or follows; never hunts", 18, 32, 0.35, 0.0, 0.55, 0.0));
        s.add(new Stage("6th: from now on she may hunt, now and then", 16, 30, 0.35, 0.08, 0.6, 0.6));
        s.add(new Stage("7th+: hunts happen, but most encounters are still watching or following", 14, 28, 0.35, 0.15, 0.65, 0.9));
        return s;
    }

    /** Whether this Momo wears her original look (the "look" setting; "random" is half and half by her id). */
    public static boolean classicLook(java.util.UUID id) {
        return switch (get().look) {
            case "classic" -> true;
            case "new" -> false;
            default -> (id.getLeastSignificantBits() & 1) == 0;
        };
    }

    /** Whether this Momo uses the classic sounds, by the "sounds" setting. */
    public static boolean classicSounds(java.util.UUID id) {
        return switch (get().sounds == null ? "match" : get().sounds) {
            case "classic" -> true;
            case "new" -> false;
            default -> classicLook(id);
        };
    }

    /** For sounds with no Momo behind them (her young, the jumpscare): classic only if the setting forces it. */
    public static boolean classicSoundsForced() {
        return "classic".equals(get().sounds);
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
        if (loaded != null && loaded.configVersion < CURRENT_VERSION) {
            BackroomsMod.LOGGER.info("{} was written for older Momo defaults; replacing it with the current ones", file.getFileName());
            loaded = null;
        }
        if (loaded == null) {
            loaded = new MomoConfig();
            loaded.configVersion = CURRENT_VERSION;
        }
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
