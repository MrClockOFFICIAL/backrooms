package net.lal.backrooms.level1.halls;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** The Parking Lot, adjustable (config/backrooms_level1.json, made if missing). [DEFAULT] where no answer of the author's is named. */
public final class HallsConfig {
    /** Seconds between two tries at a crate near somebody, and in the Gild Sector. 0: no crates come. */
    public int crateSeconds = 90, crateSecondsGild = 45;
    /** How far off they come, how many there may be near one player, and how long one is left unseen (seconds, nobody within {@code crateKeep} blocks) before it's gone. */
    public int crateNearest = 8, crateFarthest = 24, crateMost = 3, crateUnseen = 60, crateKeep = 16;
    /** The chance of one after a flicker. */
    public double crateAfterFlicker = .25;
    /** Out of 100: what's useful, and what's harmful (the rest is junk), by sector. */
    public int[] aquilaCrates = {50, 12}, gildCrates = {60, 10}, gothicCrates = {50, 15}, otherCrates = {40, 15};
    /** One crate in so many holds explosives. 0: none. */
    public int explosives = 200;

    /** Seconds between two flickers near somebody: at least, and at most (0: none). */
    public int flickerLeast = 120, flickerMost = 240;
    /** The chance of a Smiler in the dark one leaves. */
    public double flickerSmiler = 1 / 12.;

    /** Whether distances lie. Minutes between two tries at it, at least and at most, for somebody walking. [ANSWER 28 Dec: every few minutes] */
    public boolean trick = true;
    /** Minutes between two tries at the distance trick for somebody walking, at least and at most. */
    public double trickLeast = 2, trickMost = 5;
    /** After so many hours in the Halls it's half as often (going down evenly till then), and it never gets rarer than this share of what it was. */
    public double trickHalfHours = 5, trickNever = .25;
    /** For somebody who's been here that long: one move in so many is twice as far. */
    public int trickDouble = 15;

    /** How many minutes in the Garden till there's no more of you (0: never), and how many out of it till that has all gone again. */
    public double gardenMinutes = 60, gardenFadeMinutes = 5;

    /** How many stairwells have a lift beside them (where there's room: it comes to about one cell in six). */
    public double lifts = .24;
    /**
     * How much of the Halls is what: one region (nine cells) in so many is Gild, and Gothic; and of the other cells, this much is Ouroboros, Fabled and Garden.
     * To be changed before a world is made: in one that's there already, the new ground won't match the old.
     */
    public int gildOneIn = 5, gothicOneIn = 5;
    /** The share of the ground that is Ouroboros, Fabled or the Garden (0 to 1). To be changed before a world is made. */
    public double ouroborosCells = .045, fabledCells = .014, gardenCells = .032;

    /** Whether anybody lives here; how many blocks from the way in the first explorers' settlement is, at least and at most (every other's at least as far). [ANSWER 28 Dec: 1,000 to 1,500] */
    public boolean settlements = true;
    /** How many blocks from the way in the first explorers' settlement is, at least and at most. */
    public int firstBaseLeast = 1000, firstBaseMost = 1500;
    /** One settlement of each group in every square of so many blocks (this, too, before a world is made). */
    public int baseEvery = 5040;
    /** Within so many blocks of an explorers' settlement patrols are about: one comes by about so often, in minutes (0: never). */
    public int patrolReach = 700;
    /** Minutes between two patrols, about (0: never). */
    public double patrolMinutes = 12;
    /** How many are in a patrol, at least and at most. */
    public int patrolLeast = 4, patrolMost = 5;
    /** How much faster than usual a group comes to like you, or to stop. */
    public double standingGains = 1, standingLosses = 1;
    /** How many blocks of thread there are in a ball of yarn. */
    public int yarn = 300;

    private static HallsConfig instance;

    public static HallsConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    /** Test hook. */
    public static void set(HallsConfig c) { instance = c; }

    private static HallsConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
        Path f = FabricLoader.getInstance().getConfigDir().resolve("backrooms_level1.json");
        HallsConfig c = new HallsConfig();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                HallsConfig read = g.fromJson(r, HallsConfig.class);
                if (read != null) c = read;
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", f, e);
                return c.sane();
            }
        }
        c.sane();
        try (Writer w = Files.newBufferedWriter(f)) { g.toJson(c, w); } catch (Exception e) { BackroomsMod.LOGGER.warn("Couldn't write {}", f, e); }
        return c;
    }

    private HallsConfig sane() {
        HallsConfig d = new HallsConfig();
        crateSeconds = Math.clamp(crateSeconds, 0, 86400); crateSecondsGild = Math.clamp(crateSecondsGild, 0, 86400);
        crateNearest = Math.clamp(crateNearest, 4, 40); crateFarthest = Math.clamp(crateFarthest, crateNearest + 2, 48); crateMost = Math.clamp(crateMost, 0, 20);
        crateUnseen = Math.clamp(crateUnseen, 5, 86400); crateKeep = Math.clamp(crateKeep, 4, 64); crateAfterFlicker = Math.clamp(crateAfterFlicker, 0, 1); explosives = Math.max(explosives, 0);
        flickerMost = Math.clamp(flickerMost, 0, 86400); flickerLeast = Math.clamp(flickerLeast, 0, flickerMost); if (flickerMost > 0 && flickerMost < 20) flickerMost = 20; flickerSmiler = Math.clamp(flickerSmiler, 0, 1);
        trickLeast = Math.clamp(trickLeast, 0, 10_000); trickMost = Math.clamp(trickMost, trickLeast, 10_000); trickHalfHours = Math.clamp(trickHalfHours, .01, 10_000); trickNever = Math.clamp(trickNever, 0, 1); trickDouble = Math.max(trickDouble, 0); firstBaseLeast = Math.clamp(firstBaseLeast, 300, 20_000); firstBaseMost = Math.clamp(firstBaseMost, firstBaseLeast + 300, 30_000); patrolReach = Math.clamp(patrolReach, 0, 5000); patrolMinutes = Math.clamp(patrolMinutes, 0, 100_000); gardenMinutes = Math.clamp(gardenMinutes, 0, 100_000); gardenFadeMinutes = Math.clamp(gardenFadeMinutes, 0, 100_000);
        lifts = Math.clamp(lifts, 0, 1); gildOneIn = Math.max(gildOneIn, 1); gothicOneIn = Math.max(gothicOneIn, 1);
        ouroborosCells = Math.clamp(ouroborosCells, 0, 1); fabledCells = Math.clamp(fabledCells, 0, 1); gardenCells = Math.clamp(gardenCells, 0, 1);
        baseEvery = Math.clamp(baseEvery, 1440, 1_000_000); patrolLeast = Math.clamp(patrolLeast, 1, 12); patrolMost = Math.clamp(patrolMost, patrolLeast, 12);
        standingGains = Math.clamp(standingGains, 0, 100); standingLosses = Math.clamp(standingLosses, 0, 100); yarn = Math.clamp(yarn, 10, 30_000);
        aquilaCrates = odds(aquilaCrates, d.aquilaCrates); gildCrates = odds(gildCrates, d.gildCrates); gothicCrates = odds(gothicCrates, d.gothicCrates); otherCrates = odds(otherCrates, d.otherCrates);
        return this;
    }

    private static int[] odds(int[] o, int[] usual) { return o != null && o.length == 2 && o[0] >= 0 && o[1] >= 0 && o[0] + o[1] <= 100 ? o : usual; }
}
