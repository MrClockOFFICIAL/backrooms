package net.lal.backrooms.pipes;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Pipe Dreams, adjustable (config/backrooms_pipe_dreams.json, made if missing). [DEFAULT] where no answer of the author's is named. */
public final class PipeConfig {
    /** One region of the Parking Lot in so many is a Pipe Area. [ANSWER 25 Dec] 0: none. */
    public int pipeArea = 12;
    /** How much of the maze is the dig, and the flooded garage: this share of the stretches. */
    public double dig = .05, garage = .05;
    /** The share of the stretches with a way down to the next depth. */
    public double waysDown = .45;

    /** The share of the longer tunnels with a room off them. */
    public double rooms = .3;
    /** Whether the cracked joints blow steam, and the share of the bare pipes' tunnels where they're hot. */
    public boolean steam = true;
    /** The share of the bare pipes' tunnels where they're hot (0 to 1). */
    public double hotPipes = .25;
    /** About how many minutes of being here between two burst pipes, and between two power cuts. 0: never. */
    public double burstMinutes = 90, powerCutMinutes = 45;
    /** One stretch in so many has a way to the Fisher Mill. [ANSWER 25 Dec] 0: none. */
    public int fisherMill = 100;
    /** Momo's chance and waits here, against Level 0's (about every 15 minutes there). [ANSWER 25 Dec: the same] 0: never. */
    public double momo = 1;
    /** Smilers: the chance of one each two seconds in the dark, and in a power cut. */
    public double smilers = .02, smilersInCut = .06;

    private static PipeConfig instance;

    public static PipeConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    /** Test hook. */
    public static void set(PipeConfig c) { instance = c; }

    private static PipeConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
        Path f = FabricLoader.getInstance().getConfigDir().resolve("backrooms_pipe_dreams.json");
        PipeConfig c = new PipeConfig();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                PipeConfig read = g.fromJson(r, PipeConfig.class);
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

    private PipeConfig sane() {
        pipeArea = Math.clamp(pipeArea, 0, 100_000);
        dig = Math.clamp(dig, 0, .5); garage = Math.clamp(garage, 0, .5); waysDown = Math.clamp(waysDown, .05, 1); rooms = Math.clamp(rooms, 0, 1); hotPipes = Math.clamp(hotPipes, 0, 1); fisherMill = Math.clamp(fisherMill, 0, 100_000); momo = Math.clamp(momo, 0, 20);
        return this;
    }
}
