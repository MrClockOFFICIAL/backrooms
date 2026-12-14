package net.lal.backrooms.bacteria;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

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
        // stage 1: the old recordings stand in until the new voice takes are generated
        use(BacteriaVoice.Cue.FAR_HOWL, AMBIENT, 60, 110);
        use(BacteriaVoice.Cue.GROWL, AMBIENT, 40, 24);
        use(BacteriaVoice.Cue.CUT_HOWL, AMBIENT, 30, 48);
        use(BacteriaVoice.Cue.SNIFF, STEP, 10, 10);
        use(BacteriaVoice.Cue.INTAKE, STEP, 10, 12);
        use(BacteriaVoice.Cue.CLICKS, STEP, 10, 16);
        use(BacteriaVoice.Cue.HUNT_HOWL_1, SCREECH, 50, 64);
        use(BacteriaVoice.Cue.HUNT_HOWL_2, SCREECH, 50, 80);
        use(BacteriaVoice.Cue.HUNT_HOWL_3, SCREECH, 50, 96);
        use(BacteriaVoice.Cue.BREATH, STEP, 20, 12);
        use(BacteriaVoice.Cue.SEARCH_CALL, AMBIENT, 50, 64);
        use(BacteriaVoice.Cue.SEARCH_GROWL, AMBIENT, 40, 20);
        use(BacteriaVoice.Cue.ATTACK, ATTACK, 15, 24);
        use(BacteriaVoice.Cue.HURT, HURT, 15, 32);
        use(BacteriaVoice.Cue.DEATH, DEATH, 40, 48);
        use(BacteriaVoice.Cue.MIMIC_CRY, HURT, 20, 40);
        use(BacteriaVoice.Cue.CRAWL, STEP, 10, 24);
        use(BacteriaVoice.Cue.CREAK, STEP, 10, 24);
        use(BacteriaVoice.Cue.TILE_SCRAPE, STEP, 10, 24);
        use(BacteriaVoice.Cue.PANEL_KNOCK, STEP, 10, 24);
        use(BacteriaVoice.Cue.KNOCK, STEP, 10, 24);
    }

    private static void use(BacteriaVoice.Cue cue, SoundEvent e, int ticks, double reach) {
        TAKES.computeIfAbsent(cue, c -> new ArrayList<>()).add(new Take(e, TAKES.getOrDefault(cue, List.of()).size(), ticks, reach));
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
