package net.lal.backrooms.momo.sound;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Momo's sound events. The sounds themselves are original recordings synthesised by
 * tools/make_momo_sounds.py into assets/backrooms/sounds/momo/, several variants each,
 * wired up in assets/backrooms/sounds.json.
 */
public final class MomoSounds {
    public static final SoundEvent AMBIENT = register("entity.momo.ambient");      // distorted drone near her
    public static final SoundEvent WHISPER = register("entity.momo.whisper");      // close, breathy
    public static final SoundEvent LAUGH = register("entity.momo.laugh");          // slow, low, broken
    public static final SoundEvent FOOTSTEP = register("entity.momo.footstep");    // steps on carpet
    public static final SoundEvent VANISH = register("entity.momo.vanish");        // she is gone
    public static final SoundEvent STINGER = register("entity.momo.stinger");      // a hunt begins
    public static final SoundEvent ATTACK = register("entity.momo.attack");
    public static final SoundEvent HURT = register("entity.momo.hurt");
    public static final SoundEvent HEARTBEAT = register("entity.momo.heartbeat");  // she is very close
    public static final SoundEvent LIGHT_BUZZ = register("entity.momo.light_buzz"); // a light dies around her
    public static final SoundEvent CRY = register("entity.momo.cry");              // a wail: far off in the Collective, or at her picture
    public static final SoundEvent SCREAM = register("entity.momo.scream");        // while she hunts you
    public static final SoundEvent ATTACK_SCREAM = register("entity.momo.attack_scream"); // as she lunges
    public static final SoundEvent STALK = register("entity.momo.stalk");
    /** Her young: little squeaks, a hurt squeal, and an angry chittering when the den's been robbed. */
    public static final SoundEvent MOMOLING_SQUEAK = register("entity.momoling.squeak");
    public static final SoundEvent MOMOLING_HURT = register("entity.momoling.hurt");
    public static final SoundEvent MOMOLING_ANGRY = register("entity.momoling.angry");          // quiet: breathing, clicking, while she watches or follows

    /** Crying, far off (tools/make_distant_crying.py): six recordings, the last so faint it's almost the room tone. */
    public static final SoundEvent[] CRYING = {register("ambient.backrooms.crying.distant_sobbing"), register("ambient.backrooms.crying.crying_between_breaths"),
            register("ambient.backrooms.crying.broken_whimpering"), register("ambient.backrooms.crying.stifled_crying"),
            register("ambient.backrooms.crying.crying_dying_down"), register("ambient.backrooms.crying.barely_there")};

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

        // ---- the rebuilt set: every other event is listed in assets/backrooms/momo_sound_events.json (written by
    // tools/make_momo_voice_sounds.py together with sounds.json), registered here and looked up by short name.
    private static final java.util.Map<String, SoundEvent> BY_NAME = new java.util.LinkedHashMap<>();
    private static final java.util.Map<SoundEvent, SoundEvent> CLASSIC = new java.util.HashMap<>();

    /** "entity.momo.breath_nasal" is "breath_nasal"; "entity.momoling.squeak" is "momoling_squeak". */
    private static String shortName(String path) {
        if (path.startsWith("entity.momoling.")) return "momoling_" + path.substring("entity.momoling.".length());
        return path.substring("entity.momo.".length());
    }

    public static void init() {
        try (java.io.InputStream in = MomoSounds.class.getResourceAsStream("/assets/backrooms/momo_sound_events.json")) {
            if (in == null) throw new java.io.IOException("momo_sound_events.json missing");
            com.google.gson.JsonObject o = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : o.getAsJsonArray("events")) bind(e.getAsString(), false);
            for (var e : o.getAsJsonArray("classic")) bind(e.getAsString(), true);
        } catch (Exception e) {
            BackroomsMod.LOGGER.error("Could not load Momo's sound list: {}", e.toString());
        }
    }

    private static void bind(String path, boolean classic) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        SoundEvent ev = BuiltInRegistries.SOUND_EVENT.containsKey(id) ? BuiltInRegistries.SOUND_EVENT.getValue(id) : register(path);
        if (classic) {
            SoundEvent base = BY_NAME.get(shortName(path.replace(".classic", "")));
            if (base != null) CLASSIC.put(base, ev);
        } else {
            BY_NAME.put(shortName(path), ev);
        }
    }

    /** An event by short name ("breath_nasal", "scream_muffled", "step_tile_run"), or null. */
    public static SoundEvent get(String name) {
        return BY_NAME.get(name);
    }

    public static java.util.Set<String> names() {
        return BY_NAME.keySet();
    }

    /** The old recording of an event (the classic set), or the event itself if it has none. */
    public static SoundEvent classicOf(SoundEvent e) {
        return CLASSIC.getOrDefault(e, e);
    }

    public static boolean hasClassic(SoundEvent e) {
        return CLASSIC.containsKey(e);
    }

    /** Short name of an event, or null if it isn't one of hers. */
    public static String nameOf(SoundEvent e) {
        for (var en : BY_NAME.entrySet()) if (en.getValue() == e) return en.getKey();
        return null;
    }

    private MomoSounds() {}
}
