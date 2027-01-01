package net.lal.backrooms.lights;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** Lights you carry, adjustable (config/backrooms_lights.json, made if missing). Everything here is about how they look on this computer. [DEFAULT] */
public final class LightsConfig {
    /** How carried light is drawn. "auto": real beams, or unseen light blocks if another mod draws the world its own way (Sodium, Iris). "beams" or "blocks": always that. */
    public String draw = "auto";
    /** How bright real beams are (1: as made). */
    public double brightness = 1;
    /** For this many seconds at the end of a battery the light grows dimmer and yellower. [ANSWER 31 Dec: the last 2 minutes, no flicker] 0: full until it's flat. */
    public int fadeSeconds = 120;

    private static LightsConfig instance;

    public static LightsConfig get() {
        if (instance == null) instance = load();
        return instance;
    }

    /** Test hook. */
    public static void set(LightsConfig c) { instance = c; }

    private static LightsConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
        Path f = FabricLoader.getInstance().getConfigDir().resolve("backrooms_lights.json");
        LightsConfig c = new LightsConfig();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                LightsConfig read = g.fromJson(r, LightsConfig.class);
                if (read != null) c = read;
            } catch (Exception e) {
                BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", f, e);
                return new LightsConfig();
            }
        }
        if (!"beams".equals(c.draw) && !"blocks".equals(c.draw)) c.draw = "auto";
        c.brightness = Math.clamp(c.brightness, 0.1, 3);
        c.fadeSeconds = Math.clamp(c.fadeSeconds, 0, Lights.BATTERY_SECONDS);
        try (Writer w = Files.newBufferedWriter(f)) { g.toJson(c, w); } catch (Exception e) { BackroomsMod.LOGGER.warn("Couldn't write {}", f, e); }
        return c;
    }
}
