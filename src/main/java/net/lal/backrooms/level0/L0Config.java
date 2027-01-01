package net.lal.backrooms.level0;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/**
 * Level 0's architecture, adjustable: the weights of each kind of space (config/backrooms_level0.json),
 * and the building's shape. The weights are relative; they don't need to add to 100.
 */
public final class L0Config {
    /** The style a new world's Level 0 gets: "rooms", "open" or "hybrid" [ANSWER 28 Dec: hybrid]. A world keeps its own from then on ({@code /backrooms level0 style}). */
    public String style = "hybrid";
    /** Hybrid: about how much of it is open [ANSWER 28 Dec: half]. */
    public double hybridOpen = 0.5;
    /** The open space: how much of it is dark [ANSWER 28 Dec: about 10%], how much of its floor is a block up or down [ANSWER 28 Dec: about 1 in 4], and one patch in this many is a layout from elsewhere, again [ANSWER 28 Dec: about 15] (0: never). */
    public double openDark = 0.10, openSplit = 0.25;
    /** One patch of the open space in this many is a layout from elsewhere, again (0: never). */
    public int openRepeat = 15;
    /** The open space is emptier [BRIEF 28 Dec]: how much of what's scattered about elsewhere (props, building stuff) it keeps, of its outlets and switches, and of its speakers; and one fixture in this many is at the wrong height [DEFAULT]. */
    public double openProps = 0.12, openFixtures = 0.35, openSpeakers = 0.3;
    /** One fixture in this many in the open space is at the wrong height. */
    public int openWrongHeight = 6;
    /** Hybrid: how close to the open space (blocks) the rooms' other finishes give way to the plain yellow and the furnished and special rooms thin out, and how much of them is left there [DEFAULT]. */
    public int hybridFade = 40;
    /** Hybrid: how much of the furnished and special rooms is left close to the open space (0 to 1). */
    public double hybridKeep = 0.25;
    /** One section's worth of open space in this many has one thing in it, by itself, that shouldn't be there; and about one in this many a wall that runs at a slant [DEFAULT]. */
    public int openLoneThing = 5, openSlant = 4;
    /** A whole look at once: "rooms", "kane" (all open, as empty and as quiet as it gets) or "hybrid". It's set out once, when it's changed; anything altered by hand afterwards stays. */
    public String preset = "";
    /** The look that was set out last. Not to be changed. */
    public String presetDone = "";
    /** Hybrid: how many sections across its areas are, about. */
    public double hybridArea = 3.2;
    /** The open space's changes of scale: one section of it in this many has one [BRIEF 28 Dec]; and one long corridor (two sections long) to this many sections. */
    public double pillarDark = 30, greatPits = 50, crawlRooms = 40, emptyHall = 50, longCorridor = 120;
    /** Traditional yellow offices, large open rooms, corridors, atriums and multi-floor spaces, unusual spaces. */
    public double office = 40, open = 20, corridors = 20, atriums = 4, unusual = 2;
    /** Furnished rooms (a piano room, a dining room, a laundry, a lounge, a conference room, a red-carpet hall): about 1 zone in 20 [ANSWER 11 Dec]; weight 4 (not the 5 first offered) because the planner's steering toward the weights lands a weight of 5 at about 6.6% of zones. */
    public double furnished = 1;
    /** the Level 0 update ceiling heights, as relative shares of zones: 3 (low, cramped), 4 (normal), 5-6 (open rooms), 8-12 (rare big halls). */
    public double ceil3 = 8, ceil4 = 56, ceil56 = 24, ceil812 = 16;
    /** the Level 0 update split levels: the share of zones that sit above or below the main floor (the rest are at the main floor), and how common each step is: raised 1, raised 2, sunken 1, 2, 3 blocks. */
    public double splitShare = 0.30, raise1 = 25, raise2 = 20, sunk1 = 25, sunk2 = 18, sunk3 = 0;
    /** [ANSWER 19 Dec] only about 1 section in 50 has split levels at all; every change of level is 1-2 blocks. */
    public double splitSections = 0.02;
    /** the Level 0 update finishes, as relative shares of zones: classic (the old papers and carpet), pale halls, arcade, manor, waiting rooms, red rooms; and how many classic zones are "worn" (water-stained), 1 in 10. */
    public double finClassic = 95, finPale = 1.8, finArcade = 1.5, finManor = 0.3, finWaiting = 1.2, finRed = 0.2, wornClassic = 0.10;
    /** The file's version: an older file has its atrium weight brought down to the new default (atriums are ten times rarer since Beta 1.0.01). */
    public int version = CURRENT;
    public static final int CURRENT = 7; // 3 = the Level 0 update: ceiling and split-level settings (an older file keeps its own numbers; the new fields take their defaults)
    /** Of the unusual share, how often each kind turns up (relative). The garage street is meant to be about 0.5-1% of all spaces. */
    /** the Level 0 update unusual spaces (V3 only): the pit grid and the long hall. */
    public double pitGrid = 10, longHall = 4;
    /** the Level 0 update unique areas built so far (V3 only), relative weights [DEFAULT]: thresholds, dead lights, break room, lone chair, living corner, low rooms, exhibit corridor. */
    /** the Level 0 update crawlspaces (V3 only) [DEFAULT]: the chance a section has one, and how many ladders it joins. */
    public double crawl = 0.35;
    /** How many ladders a crawlspace joins. */
    public int crawlHatches = 3;
    /** Upper floors: the chance that a new stretch of one has a staircase down to the floor under it, and one up to another floor [DEFAULT]. */
    public double upperStairsDown = 0.25, upperStairsUp = 0.15;
    /** The Photo: one section of Level 0 in this many has it [ANSWER 24 Dec: a very rare landmark; the number is DEFAULT]. */
    public int photoRarity = 300;
    /** The End Is Near: one section in about this many has it (0: none) [ANSWER 24 Dec: 300, not Rec.], and how many blocks there always are between two. */
    public int theEndIsNear = 300, endSpacing = 2000;
    /** ... minutes until closing time, minutes empty until it opens again, and how long you have to be out of it (seconds) before its sign can have changed [DEFAULT but the first]. */
    public double endCountdown = 10, endReset = 5, endSignAway = 60;
    /** ... how often the sign has changed when you come back (0 to 1), and one change in this many is your own name (0: never) [DEFAULT]. */
    public double endSignChange = 0.8;
    /** One change of the sign in this many is your own name (0: never). */
    public int endSignName = 60;
    /** ... seconds between announcements, on average, and one in this many is an odd one [DEFAULT]. */
    public double endAnnounce = 75;
    /** One announcement in this many is an odd one. */
    public int endAnnounceOdd = 12;
    /** ... one stockroom in this many has a real way out [ANSWER 24 Dec], and the share of shops with glass doors [DEFAULT]. */
    public int endExit = 10;
    /** The share of shops with glass doors (0 to 1). */
    public double endGlassDoors = 0.5;
    /** The Exit: how many sections hold one real exit, and one fake [BRIEF: about 1 in 300 and 1 in 30]. */
    public int exitReal = 300, exitFake = 30;
    /** the new areas of 20 Dec (V3 only), relative weights among the unusual zones [DEFAULT, mixed rarity: the halls common, the attic and the mannequins rare]. */
    public double deepFrames = 6, windowWall = 3, store = 2, auditorium = 1.5, attic = 0.8, mannequins = 0.8;
    /** More unusual areas: how often each is picked, next to the others (0: never). */
    public double thresholds = 3, deadLights = 3, breakRoom = 2, loneChair = 3, livingCorner = 3, lowRooms = 2, exhibit = 2, leaning = 2, chamfered = 2, overhang = 2, showroom = 1;
    /** The largest unusual areas: how often each is picked, next to the others (0: never). */
    public double storage = 8, furniturePile = 15, sunkenHoles = 15, colonnade = 15, laboratory = 15, garageStreet = 7;
    /** How much a kind is held back next to a zone of the same kind (1 = not at all, 0 = never side by side). */
    public double repeatDamping = 0.5;
    /** Zones are split from the section until they're this size (blocks, before randomness). */
    public int zoneMin = 26, zoneMax = 84;

    /** Floors stacked in each section, and the height of one (floor to floor). */
    public static final int FLOORS = 12, PITCH = 8;

    private static L0Config INSTANCE;

    public static L0Config get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    private static L0Config load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_level0.json");
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                L0Config c = g.fromJson(r, L0Config.class);
                if (c != null && c.usePreset()) try (Writer w = Files.newBufferedWriter(p)) {
                    g.toJson(c, w);
                }
                if (c != null && c.version >= CURRENT) return c;
                if (c != null) {
                    if (c.version < 4) {            // 16 Dec: stockrooms rarer, more tall multi-storey halls
                        c.storage = Math.min(c.storage, new L0Config().storage);
                        c.atriums = Math.max(c.atriums, new L0Config().atriums);
                        c.ceil812 = Math.max(c.ceil812, new L0Config().ceil812);
                    } else c.atriums = Math.min(c.atriums, new L0Config().atriums);
                    if (c.version < 5) {            // 16 Dec [ANSWER 16 Dec]: the classic yellow halls about 95 in 100; unusual spaces, furnished rooms and split levels rarer; red and manor rarest
                        L0Config d = new L0Config();
                        c.finClassic = d.finClassic; c.finPale = d.finPale; c.finArcade = d.finArcade; c.finManor = d.finManor; c.finWaiting = d.finWaiting; c.finRed = d.finRed;
                        c.unusual = Math.min(c.unusual, d.unusual);
                        c.furnished = Math.min(c.furnished, d.furnished);
                        c.splitShare = Math.min(c.splitShare, d.splitShare);
                    }
                    if (c.version < 6) {            // 19 Dec [ANSWER 19 Dec]: split levels only in about 1 section in 50, steps of 1-2 blocks
                        L0Config d = new L0Config();
                        c.splitShare = d.splitShare; c.splitSections = d.splitSections; c.sunk3 = 0;
                    }
                    if (c.version < 7) {            // 28 Dec [ANSWER 28 Dec: "Keep all, but rarer"]: the special rooms about half as common
                        L0Config d = new L0Config();
                        c.unusual = Math.min(c.unusual, d.unusual);
                        c.furnished = Math.min(c.furnished, d.furnished);
                    }
                    c.version = CURRENT;
                    try (Writer w = Files.newBufferedWriter(p)) {
                        g.toJson(c, w);
                    }
                    return c;
                }
            }
            L0Config c = new L0Config();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                g.toJson(c, w);
            }
            return c;
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
            return new L0Config();
        }
    }

    /** Puts every weight back to the shipped defaults and writes the file (the shapes of spaces, ceilings, finishes: all of it). [ANSWER 16 Dec] */
    public static void resetToDefaults() {
        INSTANCE = new L0Config();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_level0.json");
        try (Writer w = Files.newBufferedWriter(p)) {
            new GsonBuilder().setPrettyPrinting().create().toJson(INSTANCE, w);
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't write {}", p, e);
        }
    }

    /** Sets out a preset if it hasn't been yet. True if anything changed. */
    public boolean usePreset() {
        if (preset == null || preset.isBlank() || preset.equals(presetDone)) return false;
        L0Config d = new L0Config();
        openProps = d.openProps; openFixtures = d.openFixtures; openSpeakers = d.openSpeakers; openLoneThing = d.openLoneThing; openDark = d.openDark;
        switch (preset.toLowerCase(java.util.Locale.ROOT)) {
            case "rooms" -> style = "rooms";
            case "hybrid" -> style = "hybrid";
            case "kane" -> { style = "open"; openProps = 0.04; openFixtures = 0.25; openSpeakers = 0; openLoneThing = 8; }
            default -> { BackroomsMod.LOGGER.warn("backrooms_level0.json: there's no preset called {} (rooms, kane or hybrid)", preset); return false; }
        }
        presetDone = preset;
        return true;
    }

    public static void set(L0Config c) {
        INSTANCE = c;
    }
}
