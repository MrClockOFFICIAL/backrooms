package net.lal.backrooms.lattice;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Oosna and his den (config/backrooms_oosna.json). Aggression and release are off: he is a neutral presence in a cage. The hooks for
 * both are in place so they can be switched on later (OosnaEntity.registerGoals, OosnaStrikeGoal).
 */
public final class OosnaConfig {
    /** How far from the world's origin the den is, in blocks (the Lattice is endless; the spot is picked from the world seed). */
    public int denMinDistance = 2000, denMaxDistance = 2600;
    /** How close a player must be for him to notice them, and how close the glow and the lights respond. */
    public double noticeRange = 12;
    /** Off: he never attacks. On: tentacle strike and grab-and-pull (see OosnaStrikeGoal). */
    public boolean oosnaAggressive = false;
    /** Off: he cannot leave his cage. On: he may walk out (the cage's own door still has to be opened). */
    public boolean oosnaReleased = false;
    /** Hit points healed per second when hurt, and whether he is healed back at all (he never dies either way). */
    public boolean healBack = true;
    /** Hit points he heals each second. */
    public double healPerSecond = 4;
    /** Strike (only when aggressive): reach in blocks, damage, cooldown in ticks, and how hard he pulls. */
    public double strikeRange = 6, strikeDamage = 4;
    /** Ticks between two strikes (20 are a second). */
    public int strikeCooldown = 60;
    /** How hard he pulls. */
    public double pullStrength = 0.6;

    /** The rivalry with Momo [ANSWER 9 Dec: they are aggressive towards each other and will fight, only when both are near]: how far he lashes at her, damage and cooldown in ticks. */
    public double rivalRange = 7, rivalDamage = 6;
    /** Ticks between two lashes at Momo (20 are a second). */
    public int rivalCooldown = 40;

    private static OosnaConfig INSTANCE;

    public static OosnaConfig get() {
        if (INSTANCE == null) INSTANCE = load();
        return INSTANCE;
    }

    private static OosnaConfig load() {
        Gson g = new GsonBuilder().setPrettyPrinting().create();
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_oosna.json");
        try {
            if (Files.exists(p)) try (Reader r = Files.newBufferedReader(p)) {
                OosnaConfig c = g.fromJson(r, OosnaConfig.class);
                if (c != null) return c;
            }
            OosnaConfig c = new OosnaConfig();
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(p)) {
                g.toJson(c, w);
            }
            return c;
        } catch (Exception e) {
            return new OosnaConfig();
        }
    }

    private OosnaConfig() {}
}
