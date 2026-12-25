package net.lal.backrooms.longstair;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Level 9223372036854775807, adjustable (config/backrooms_level_64bit.json, made if missing). "One in so many": 0 is never. All of it [DEFAULT], from the plan of 25 Dec. */
public final class StairConfig {
    /** One shop called The End Is Near in so many has the shelf that leads here (1: every one). Only shops nobody has been near yet. */
    public int shelf = 1;
    /** How strongly the cold and the heat, the gusts and the mist act on you: 1 as they were meant, 0 not at all. */
    public double temperature = 1, gusts = 1, mist = 1;
    /** Whether lightning strikes. */
    public boolean lightning = true;
    /** One lift in the Starting Room to a square of this many blocks (40 to 80). Only changes where nobody has been. */
    public int liftEvery = 60;
    /** One lift in so many is dead: no light, its doors open on an empty shaft. */
    public int deadLifts = 5;
    /** One landing on the stairs in so many has a lift. */
    public int landingLifts = 40;
    /** One ride from a landing in so many goes back to the Starting Room, unless you're further out than anybody comes back from. */
    public int liftsHome = 4;
    /** How often a ride is a near one (thousands to millions of steps), a far one (billions to trillions) and an enormous one, by weight. */
    public double nearRides = 80, farRides = 17, enormousRides = 3;
    /** Seconds a ride takes: the shortest, and the longest. */
    public double rideShortest = 9, rideLongest = 22;

    /** About how many seconds pass between steps moving in sight of somebody. 0: they lie still. */
    public int stepMoves = 14;
    /** One step in so many is gone, further than 10,000 steps out. */
    public int crumbled = 2000;
    /** One landing in so many has a door on it, by the Starting Room; four times as rare at the far ends. */
    public int doors = 10;
    /** One quarter turn in so many has something somebody left on a step, by the Starting Room; four times as many at the far ends. */
    public int remains = 48;
    /** One landing in so many has what's left of a camp on it; twice as many at the far ends. */
    public int camps = 6;
    /** This many steps out, up or down, the Starting Room is gone for you until you leave the level. */
    public double noReturn = 1e15;
    /** The door at the top goes to Level 0 one time in so many (0: never), otherwise out of the backrooms. */
    public int topToLevel0 = 5;
    /** One fall down the middle in so many ends in a place made out of your own world, and not in Level 0 at once. 0: never. */
    public int ownWorld = 50;

    private static StairConfig instance;

    public static StairConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    /** Test hook. */
    public static void set(StairConfig c) { instance = c; }

    private static StairConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
        Path f = FabricLoader.getInstance().getConfigDir().resolve("backrooms_level_64bit.json");
        StairConfig c = new StairConfig();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                StairConfig read = g.fromJson(r, StairConfig.class);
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

    private StairConfig sane() {
        liftEvery = Math.clamp(liftEvery, 24, 1000);
        temperature = Math.clamp(temperature, 0, 3); gusts = Math.clamp(gusts, 0, 3); mist = Math.clamp(mist, 0, 1);
        if (!(noReturn >= 100_000)) noReturn = 1e15;
        rideShortest = Math.clamp(rideShortest, 4, 120);
        rideLongest = Math.clamp(rideLongest, rideShortest, 300);
        if (!(nearRides >= 0 && farRides >= 0 && enormousRides >= 0 && nearRides + farRides + enormousRides > 0)) { nearRides = 80; farRides = 17; enormousRides = 3; }
        return this;
    }
}
