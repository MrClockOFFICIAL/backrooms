package net.lal.backrooms.bacteria;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * The Bacteria's sounds (synthesised by tools/make_bacteria.py). Every kind has its own,
 * slightly different set (tools/make_bacteria_variant_sounds.py): higher and clickier,
 * deeper and heavier, muffled and breathy, or wet and gurgling.
 */
public final class BacteriaSounds {
    /** One kind's sounds. */
    public record Set(SoundEvent ambient, SoundEvent step, SoundEvent screech, SoundEvent attack, SoundEvent hurt, SoundEvent death) {}

    private static final Set[] SETS = new Set[BacteriaVariant.values().length];
    static {
        for (BacteriaVariant v : BacteriaVariant.values()) {
            String p = v == BacteriaVariant.COMMON ? "entity.bacteria." : "entity.bacteria." + v.id + ".";
            SETS[v.ordinal()] = new Set(register(p + "ambient"), register(p + "step"), register(p + "screech"),
                    register(p + "attack"), register(p + "hurt"), register(p + "death"));
        }
    }

    // the original kind's sounds, under their original names
    public static final SoundEvent AMBIENT = SETS[0].ambient(), STEP = SETS[0].step(), SCREECH = SETS[0].screech(),
            ATTACK = SETS[0].attack(), HURT = SETS[0].hurt(), DEATH = SETS[0].death();

    public static Set of(BacteriaVariant v) {
        return SETS[v.ordinal()];
    }

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private BacteriaSounds() {}
}
