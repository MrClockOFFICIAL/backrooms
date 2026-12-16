package net.lal.backrooms.bacteria;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;

/**
 * The Bacteria's sounds. Each cue ({@link BacteriaVoice.Cue}) has several takes, each its own
 * sound event so the server can choose one and never repeat it back to back.
 */
public final class BacteriaSounds {
    /** One recorded take: its event, how long it lasts, how far it carries without walls. */
    public record Take(SoundEvent event, int index, int ticks, double reach) {}

    private static final Map<BacteriaVoice.Cue, List<Take>> TAKES = new EnumMap<>(BacteriaVoice.Cue.class);

    // the six original events (kept registered: old worlds' sounds.json entries, the jumpscare)
    public static final SoundEvent AMBIENT = register("entity.bacteria.ambient"), STEP = register("entity.bacteria.step"),
            SCREECH = register("entity.bacteria.screech"), ATTACK = register("entity.bacteria.attack"),
            HURT = register("entity.bacteria.hurt"), DEATH = register("entity.bacteria.death");

    static {
        // every take is its own event, listed in bacteria_voice.json by tools/make_bacteria_sounds.py
        try (var in = BacteriaSounds.class.getResourceAsStream("/assets/" + BackroomsMod.MOD_ID + "/bacteria_voice.json")) {
            if (in == null) throw new IllegalStateException("bacteria_voice.json is missing");
            JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (BacteriaVoice.Cue cue : BacteriaVoice.Cue.values()) {
                JsonObject c = all.getAsJsonObject(cue.name().toLowerCase(java.util.Locale.ROOT));
                if (c == null) continue;
                double reach = c.get("reach").getAsDouble();
                List<Take> list = TAKES.computeIfAbsent(cue, k -> new ArrayList<>());
                for (var el : c.getAsJsonArray("takes")) {
                    JsonObject t = el.getAsJsonObject();
                    String key = t.get("event").getAsString();
                    int ticks = (int) Math.ceil(t.get("seconds").getAsDouble() * 20);
                    list.add(new Take(register(key), list.size(), ticks, reach));
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static List<Take> takes(BacteriaVoice.Cue cue) {
        return TAKES.getOrDefault(cue, List.of());
    }

    /** A take of this cue other than {@code avoid} (its index), or null if there are none. */
    public static Take pick(BacteriaVoice.Cue cue, RandomSource r, int avoid) {
        List<Take> t = takes(cue);
        if (t.isEmpty()) return null;
        if (t.size() == 1) return t.get(0);
        Take k;
        do k = t.get(r.nextInt(t.size())); while (k.index() == avoid);
        return k;
    }

    static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private BacteriaSounds() {}
}
