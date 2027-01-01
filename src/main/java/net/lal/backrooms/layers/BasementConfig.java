package net.lal.backrooms.layers;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** The Basement, adjustable (config/backrooms_basement.json). The district shares are relative; they don't need to add to 100. All defaults are [DEFAULT], not the author's numbers. */
public final class BasementConfig {
    /** Relative shares of 24-block districts: plain concrete, panelled rooms, the Vaults (brick and piers), unfinished (bare poured concrete). */
    public double plain = 30, panelled = 25, vaults = 20, unfinished = 25;
    /** The chance a ceiling cell holds a pull-chain lamp (they start dark). */
    public double lampChance = 1 / 70.0;
    /** The chance a Basement section has a patch of rotten floor that drops you into Water Damage. */
    public double rottenPatch = 0.5;
    /** The chance a Basement section's way up leads straight to Level 0 instead of the Abandoned Studio. */
    public double toLevel0 = 1 / 12.0;

    /** How many workshops (a bench, a grindstone, an anvil, barrels) and storage closets (barrels, shelving, a supply box) are set against the walls of each section, at most. */
    public int workshops = 3, closets = 3;

    /** The figure at the end of a long hall: the chance each second that one appears for a player in the Basement (1 in 2700 is about once in 45 minutes) [DEFAULT]. */
    public double figureChance = 1 / 2700.0;
    /** How close you may walk before it is gone, in blocks, and how long it stays if you don't, in seconds. */
    public double figureVanishRange = 14;
    /** Seconds the figure stays if nobody comes near it. */
    public int figureSeconds = 90;

    /** The chance a Basement section has a one-way iron door in one of its walls [DEFAULT]. */
    public double ironDoor = 0.2;

    /** The chance a section has a fake stair (a few steps that end at a blank wall) [DEFAULT]. */
    public double fakeStairs = 0.3;
    /** How long a way up that skips the Studio and goes straight to Level 0 is, in steps (a normal flight is 10); it falls back to 10 where no stretch is that long [DEFAULT]. */
    public int skipSteps = 60;

    /** Service passages per section: 1 wide, 2 high, pipes overhead, cut through the walls between two open places up to passageLen blocks apart [ANSWER 16 Dec: narrow pipe corridors]. */
    public int passages = 4, passageLen = 32;

    /** The chance a Water Damage section has a sodden bedroom [DEFAULT]. */
    public double bedrooms = 0.25;

    private static BasementConfig INSTANCE;

    public static BasementConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    private static BasementConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_basement.json");
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                BasementConfig c = g.fromJson(r, BasementConfig.class);
                if (c != null) return c;
            }
            BasementConfig c = new BasementConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                g.toJson(c, w);
            }
            return c;
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
            return new BasementConfig();
        }
    }
}
