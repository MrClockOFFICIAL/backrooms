package net.lal.backrooms.scare;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** The jumpscares (config/backrooms_jumpscares.json), each player's own: how hard, how loud, how long, and whether at all. As it comes, everything is at full strength. */
public final class ScareConfig {
    /** Off: no jumpscares of any kind. You just die, and nothing is there when your mind goes. */
    public boolean enabled = true;
    /** 0 to 1: how hard it pulls the camera about, shakes it, tips it over and smears the picture. */
    public double intensity = 1;
    /** For anyone flashing is bad for: lights that go out stay out, no white, no colours coming apart. */
    public boolean reduceFlashes = false;
    /** 0 to 1: the loudest any of its sounds may be. */
    public double maxVolume = 1;
    /** What a failing mind sees: "on", "glimpses" (she's there, or behind you; she never takes the camera) or "off". */
    public String lowSanityScares = "on";
    /** 0 to 1: how many of those are the whole thing. (Never two in a row.) */
    public double fullLungeChance = .10;
    /** Half as long (0.5) to twice as long (2). */
    public double length = 1;

    private static volatile ScareConfig INSTANCE;

    public float strength() { return (float) Math.clamp(intensity, 0, 1); }
    public float loudest() { return (float) Math.clamp(maxVolume, 0, 1); }
    public float longer() { return (float) Math.clamp(length, .5, 2); }
    public boolean unreal() { return enabled && !"off".equalsIgnoreCase(lowSanityScares); }
    public boolean lunges() { return "on".equalsIgnoreCase(lowSanityScares); }

    public static ScareConfig get() {
        if (INSTANCE == null) INSTANCE = load(FabricLoader.getInstance().getConfigDir().resolve("backrooms_jumpscares.json"));
        return INSTANCE;
    }

    public static void set(ScareConfig c) { INSTANCE = c; }

    public static ScareConfig load(Path p) {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                ScareConfig c = g.fromJson(r, ScareConfig.class);
                if (c != null) return c;
            }
            ScareConfig c = new ScareConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) { g.toJson(c, w); }
            return c;
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
            return new ScareConfig();
        }
    }
}
