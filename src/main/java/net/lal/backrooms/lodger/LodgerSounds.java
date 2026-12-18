package net.lal.backrooms.lodger;

import net.lal.backrooms.LevelSounds;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The Lodger's sounds (tools/make_lodger_sounds.py; never heard by ear). Several takes of each, picked at random by sounds.json. */
public final class LodgerSounds {
    public static final SoundEvent CLICK = reg("lodger.click"), CREAK = reg("lodger.creak"), TAP = reg("lodger.tap"), DUST = reg("lodger.dust"),
            BREATH = reg("lodger.breath"), JAW = reg("lodger.jaw"), THUD = reg("lodger.thud"), DEBRIS = reg("lodger.debris"), GASP = reg("lodger.gasp"),
            SCRAMBLE = reg("lodger.scramble"), CLACK = reg("lodger.clack"), FLEE = reg("lodger.flee"), HISS = reg("lodger.hiss"), SHRIEK = reg("lodger.shriek"),
            PRESS = reg("lodger.press"), SCRAPE = reg("lodger.scrape");   // a fingertip landing on the tile at each stride; a hand dragged [ANSWER 16 Dec]

    private static SoundEvent reg(String name) {
        Identifier id = Identifier.fromNamespaceAndPath("backrooms", "ambient.backrooms." + name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private LodgerSounds() {}
}
