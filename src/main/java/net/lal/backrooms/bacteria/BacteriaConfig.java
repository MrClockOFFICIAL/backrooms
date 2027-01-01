package net.lal.backrooms.bacteria;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Settings for The Bacteria, in {@code config/backrooms-bacteria.json} (written with defaults on first run). */
public final class BacteriaConfig {
    /** Which layout this file has, so that old ones can be brought up to date. Not to be changed. */
    public int configVersion = 0;
    public static final int CURRENT_VERSION = 6;

    // ---- spawning (Level 0 only; it walks in from out of sight, or out of a nest)
    /** Ticks between spawn rolls per player in the backrooms. */
    public int spawnCheckIntervalTicks = 400;
    /** Chance per roll (Momo's is 0.08, of which a quarter are only false sightings). */
    public double spawnChance = 0.045;
    /** Minimum time between Bacteria for one player. */
    public int cooldownTicks = 7600;
    /** The most of them near one player at once. */
    public int maxActive = 1;
    /** The nearest it can appear to a player, in blocks. */
    public double minSpawnDistance = 40;
    /** The furthest it can appear from a player, in blocks. */
    public double maxSpawnDistance = 64;

    // ---- the body (the one kind: the old common stats)
    /** Hit points (a player has 20). */
    public double maxHealth = 120;
    /** How fast it walks (a player is 0.1, a zombie .23). */
    public double movementSpeed = 0.27;
    /** What one blow does, in hit points. */
    public double attackDamage = 10;
    /** How far it tracks its prey. */
    public double followRange = 48;
    /** Crawling through a 2-high gap is this fraction of its walking speed. */
    public double crawlSpeedFactor = 0.4;

    // ---- hearing
    /** Multiplies every noise's reach. */
    public double hearingScale = 1.0;
    /** Each wall or floor between a noise and it cuts the reach to this fraction (up to {@link #maxWallsCounted}). */
    public double wallMuffle = 0.5;
    /** Walls and floors past this many no longer make a noise fainter to it. */
    public int maxWallsCounted = 3;
    /** Suspicion runs 0 to 100: it freezes and listens at the first, goes to look at the second. */
    public double suspicionListen = 22;
    /** Suspicion (0 to 100) at which it goes to look. */
    public double suspicionInvestigate = 42;
    /** Sound alone starts a hunt only this high, and only close by. */
    public double suspicionHunt = 95;
    /** Suspicion lost each second when there is nothing more to hear or see. */
    public double suspicionDecayPerSecond = 4;

    // ---- sight
    /** How far it can see, in blocks. */
    public double sightRange = 48;
    /** Taking you in: at the best, this many seconds in view; at the worst (far, still, crouching, dark), this many. */
    public double noticeMinSeconds = 0.5;
    /** The longest it takes to be sure of you: far away, still, crouching, in the dark. */
    public double noticeMaxSeconds = 3.0;

    // ---- states
    /** Seconds it stands and listens, at least and at most. */
    public int listenMinSeconds = 2, listenMaxSeconds = 8;
    /** Seconds it stands about between two walks, at least and at most. */
    public int idleMinSeconds = 10, idleMaxSeconds = 90;
    /** Seconds it searches where it lost you, at least and at most. */
    public int searchMinSeconds = 30, searchMaxSeconds = 90;
    /** Out of sight and scent this long in a hunt, it starts searching. */
    public int loseTrackTicks = 120;
    /** Its nose: this long after it last saw you it still knows where you are. */
    public int scentTicks = 60;
    /** Out of sight and further than this, it stops hunting at once. */
    public double giveUpDistance = 36;
    /** It leaves after this long with nothing to do, or once no player has been within this range for 30 s. */
    public int leaveAfterSeconds = 420;
    /** It leaves once no player has been within this many blocks for half a minute. */
    public double leaveRange = 96;
    /** Average ticks between light disturbances around it. */
    public int lightFlickerIntervalTicks = 50;

    // ---- behaviours (chance per minute while a player is within 70 blocks, and the cooldown after one)
    /** How often a minute it watches from round a corner, and from a distance, when it could. */
    public double cornerWatchPerMinute = 0.25, observePerMinute = 0.2;
    /** Seconds before it can watch from a corner again, or from a distance. */
    public int cornerWatchCooldownSeconds = 240, observeCooldownSeconds = 300;
    /** After noticing you it sometimes turns and leaves (and comes back later). */
    public double falseRetreatChance = 0.2;
    /** Whether it imitates sounds you know. */
    public boolean mimicry = true;
    /** How often it does when it could (0 to 1). */
    public double mimicChance = 0.35;
    /** Whether black mould grows where it has been and round its nests. */
    public boolean mould = true;
    /** The most patches of mould there can be. */
    public int mouldMaxPatches = 24;
    /** Whether it makes nests, and sometimes comes out of one. */
    public boolean nests = true;
    /** Chance a spawn comes out of a nest, when there is one. */
    public double nestSpawnChance = 0.5;

    // ---- sound
    /** How far a howl carries, in blocks (heard through walls, muffled). */
    public double howlReach = 110;
    /** Seconds between two howls from far away, at least and at most. */
    public int farHowlMinSeconds = 40, farHowlMaxSeconds = 120;
    /** Playback variation: at most this pitch change (fraction) and this many dB of volume. */
    public double pitchRange = 0.03, volumeDb = 2.0;

    private static BacteriaConfig instance = new BacteriaConfig();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static BacteriaConfig get() {
        return instance;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("backrooms-bacteria.json");
    }

    public static void load() {
        Path file = path();
        BacteriaConfig loaded = null;
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                loaded = GSON.fromJson(r, BacteriaConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}, using defaults: {}", file, e.toString());
            }
        }
        if (loaded == null || loaded.configVersion < CURRENT_VERSION) {
            loaded = new BacteriaConfig();
            loaded.configVersion = CURRENT_VERSION;
        }
        instance = loaded;
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(loaded, w);
            }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Could not write {}: {}", file, e.toString());
        }
    }

    private BacteriaConfig() {}
}
