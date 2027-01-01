package net.lal.backrooms.achieve;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** The achievements (config/backrooms_achievements.json). */
public final class AchievementsConfig {
    /** Each player's own: this mod's achievements come up on a sheet of paper that unfolds. Off: the game's own box. */
    public boolean paperToast = true;
    /** The server's: whether they're told to everyone in chat (as well as the game's own rule for it). */
    public boolean chatAnnounce = true;

    private static volatile AchievementsConfig INSTANCE;

    public static AchievementsConfig get() {
        if (INSTANCE == null) INSTANCE = load(FabricLoader.getInstance().getConfigDir().resolve("backrooms_achievements.json"));
        return INSTANCE;
    }

    public static AchievementsConfig load(Path p) {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                AchievementsConfig c = g.fromJson(r, AchievementsConfig.class);
                if (c != null) return c;
            }
            AchievementsConfig c = new AchievementsConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) { g.toJson(c, w); }
            return c;
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
            return new AchievementsConfig();
        }
    }
}
