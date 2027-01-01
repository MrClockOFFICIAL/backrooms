package net.lal.backrooms.momo.mind;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/**
 * The settings for Momo's mind ({@code config/backrooms-momo-mind.json}): how often the deniable things happen, the extremely rare
 * encounters' cooldowns, how long she remembers, how readily her disposition shifts. Times in ticks (20 a second). Missing fields
 * keep their defaults; /momo reload reads it again.
 */
public final class MindConfig {
    /** Which layout this file has, so that old ones can be brought up to date. Not to be changed. */
    public int configVersion = 1;

    // ---- pacing of the small, deniable things (false memories, familiarity, silences, doppelgangers, interference)
    /** Average ticks between them for a player in Level 0 (10 to 15 minutes). */
    public int perceptionIntervalLevel0Min = 12000, perceptionIntervalLevel0Max = 18000;
    /** In the Fisher Mill, hers: more often. */
    public int perceptionIntervalMillMin = 6000, perceptionIntervalMillMax = 10000;
    /** By a running research computer or camera (anywhere): this much of the Level 0 rate. */
    public double rddRateFactor = 0.5;
    /** Overall multipliers (0 turns a kind off). */
    public double hallucinationFrequency = 1.0, multiplayerDeceptionFrequency = 1.0, environmentFrequency = 1.0, interferenceFrequency = 1.0;

    // ---- the ten extremely rare encounters
    /** Ticks a player must have spent in her levels since the last rare encounter before another can happen (about 2 hours). */
    public int rareEncounterGlobalCooldown = 144000;
    /** And each one's own cooldown (about 8 hours of play). */
    public int rareEncounterEachCooldown = 576000;
    /** Chance a perception event is upgraded to a rare encounter, once the cooldowns allow. */
    public double rareEncounterChance = 0.08;

    // ---- her mind
    /** How long what she's learned about a player lasts (half-life, ticks): about 3 hours of play. */
    public int behavioralMemoryHalfLife = 216000;
    /** How readily her disposition shifts during an encounter (0 never, 1 often). */
    public double personalitySwitching = 0.5;
    /** Chance, at each idle decision, that she does something with no apparent purpose. */
    public double purposelessChance = 0.12;
    /** Chance a hunt is abandoned for no reason at each check (every 2 s). */
    public double interruptChance = 0.04;

    private static MindConfig instance;

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("backrooms-momo-mind.json");
    }

    public static MindConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static void set(MindConfig c) {
        instance = c;
    }

    public static void load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path p = path();
        MindConfig c = null;
        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
                c = gson.fromJson(r, MindConfig.class);
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Could not read {}, using defaults: {}", p, e.toString());
            }
        }
        if (c == null) c = new MindConfig();
        instance = c;
        try {
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                gson.toJson(c, w);
            }
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Could not write {}: {}", p, e.toString());
        }
    }
}
