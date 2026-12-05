package net.lal.backrooms.level1;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** The Ouroboros Sector's sound (config/backrooms_site_audio.json): how loud, how busy, how far it carries and how many sounds at once. */
public final class SiteAudioConfig {
    /** Off, and the sector goes back to a bare room tone. */
    public boolean enabled = true;
    /** Everything the site makes, 0 to 1.5 (on top of the game's own Ambient/Environment slider). */
    public double volume = 1.0;
    /** How busy the site is: 0.25 (the odd job) to 2 (everyone at it). */
    public double activity = 1.0;
    /** The most sounds playing at once (a long machine uses two). */
    public int maxVoices = 28;
    /** How far a sound carries, in blocks. */
    public double range = 96;
    /** How much walls and floors muffle things, 0 (not at all) to 1.5. */
    public double muffling = 1.0;
    /** What the workers themselves make (their hammering, their machines, what they drop). */
    public boolean workerSounds = true;

    private static SiteAudioConfig INSTANCE;

    public static SiteAudioConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    public static void set(SiteAudioConfig c) {
        INSTANCE = c;
    }

    private static SiteAudioConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_site_audio.json");
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                SiteAudioConfig c = g.fromJson(r, SiteAudioConfig.class);
                if (c != null) return c;
            }
            SiteAudioConfig c = new SiteAudioConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                g.toJson(c, w);
            }
            return c;
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
            return new SiteAudioConfig();
        }
    }

}
