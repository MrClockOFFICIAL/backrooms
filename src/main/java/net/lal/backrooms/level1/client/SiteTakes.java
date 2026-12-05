package net.lal.backrooms.level1.client;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * The construction-sound library (assets/backrooms/site_takes.json, written by tools/site_audio/build_library.py): for each kind of sound
 * its class (hit, once, session, bed), its relative loudness and how long each of its takes is; and for each distance variant how much
 * quieter than the close one it was baked.
 */
public final class SiteTakes {
    public static final String[] VARIANTS = {"nt", "nh", "mt", "mh", "f", "m"};

    public record Kind(String name, String cls, float gain, double[] seconds) {
        public int takes() {
            return seconds.length;
        }

        public boolean isLong() {
            return cls.equals("session") || cls.equals("bed");
        }
    }

    private static Map<String, Kind> kinds;
    private static final Map<String, Double> baked = new HashMap<>();
    private static final Map<String, SoundEvent> events = new HashMap<>();

    private SiteTakes() {}

    public static synchronized void reset() {
        kinds = null;
        events.clear();
    }

    private static synchronized void ensure() {
        if (kinds != null) return;
        Map<String, Kind> k = new HashMap<>();
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "site_takes.json"));
            try (Reader r = new InputStreamReader(res.orElseThrow().open(), StandardCharsets.UTF_8)) {
                JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                for (var e : o.getAsJsonObject("baked_db").entrySet()) baked.put(e.getKey(), e.getValue().getAsDouble());
                for (var e : o.getAsJsonObject("kinds").entrySet()) {
                    JsonObject v = e.getValue().getAsJsonObject();
                    var t = v.getAsJsonArray("takes");
                    double[] sec = new double[t.size()];
                    for (int i = 0; i < sec.length; i++) sec[i] = t.get(i).getAsDouble();
                    k.put(e.getKey(), new Kind(e.getKey(), v.get("cls").getAsString(), v.get("gain").getAsFloat(), sec));
                }
            }
        } catch (Exception ex) {
            BackroomsMod.LOGGER.warn("Couldn't read the construction-sound library; the site stays quiet", ex);
        }
        kinds = k;
    }

    public static Kind kind(String name) {
        ensure();
        return kinds.get(name);
    }

    public static boolean loaded() {
        ensure();
        return !kinds.isEmpty();
    }

    /** How much quieter than the close take this variant was baked (negative dB). */
    public static double bakedDb(String variant) {
        ensure();
        return baked.getOrDefault(variant, 0.0);
    }

    /** The sound event of one take at one distance variant (every one is in sounds.json). */
    public static synchronized SoundEvent event(String kind, int take, String variant) {
        String key = String.format(Locale.ROOT, "site.%s.%02d.%s", kind, take, variant);
        return events.computeIfAbsent(key, s -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, s)));
    }
}
