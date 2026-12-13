package net.lal.backrooms.nirvana;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Peace (a slow, blissful haze) and Buzz (quick feet and hands, then a head rush). */
public final class NirvanaEffects {
    public static final Holder<MobEffect> PEACE = reg("peace", new Fx(MobEffectCategory.NEUTRAL, 0x9fd48c)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("effect.peace"), -0.1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** The high: what the hits add up to. Its amplifier is how far gone you are (0 to 3, from your tolerance); the work is in {@link Weed}. */
    public static final Holder<MobEffect> HIGH = reg("high", new Fx(MobEffectCategory.NEUTRAL, 0xb6c060));
    public static final Holder<MobEffect> BUZZ = reg("buzz", new Fx(MobEffectCategory.BENEFICIAL, 0xd9e8f5)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("effect.buzz.speed"), 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_SPEED, id("effect.buzz.hands"), 0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    private static class Fx extends MobEffect {
        Fx(MobEffectCategory c, int color) {
            super(c, color);
        }
    }

    private static Identifier id(String p) {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, p);
    }

    private static Holder<MobEffect> reg(String name, MobEffect e) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id(name), e);
    }

    public static void init() {}

    private NirvanaEffects() {}
}
