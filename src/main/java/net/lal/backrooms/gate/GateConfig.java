package net.lal.backrooms.gate;

import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;
import net.lal.backrooms.BackroomsMod;

/** config/backrooms_gate.json. */
public final class GateConfig {
    /** Whether a machine that bursts may break blocks round it (it always hurts, and always burns itself out). */
    public boolean burstBreaksBlocks = true;
    /** How far a burst reaches, in blocks. */
    public int burstRadius = 8;
    /** Something comes out of a hole nobody is holding about this often (seconds, least and most), up to this many alive at once. */
    public int creatureEveryMin = 25, creatureEveryMax = 60, creaturesAtOnce = 3;
    /** One in this many of them is Momo (0: never). */
    public int momoOneIn = 40;
    /** How often (in 100) a hole to Level 0 opens somewhere else entirely, by tier. */
    public int[] misfirePercent = {5, 1, 0};
    /** Research needed for the second and third tiers, and what a trip, a level you hadn't been to and a new kind of sample are worth. */
    public int[] research = {100, 300};
    /** Research from a trip, from a level you hadn't been to, and from a new kind of sample. */
    public int tripPoints = 10, newLevelPoints = 30, samplePoints = 10;

    private static GateConfig it;

    public static GateConfig get() {
        if (it != null) return it;
        Path p = FabricLoader.getInstance().getConfigDir().resolve("backrooms_gate.json");
        var g = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(p)) it = g.fromJson(Files.readString(p), GateConfig.class);
            if (it == null || it.research == null || it.research.length != 2 || it.misfirePercent == null || it.misfirePercent.length != 3) it = new GateConfig();
            Files.createDirectories(p.getParent());
            Files.writeString(p, g.toJson(it));
        } catch (Exception e) {
            BackroomsMod.LOGGER.warn("Couldn't read {}; using the defaults", p, e);
            it = new GateConfig();
        }
        return it;
    }
}
