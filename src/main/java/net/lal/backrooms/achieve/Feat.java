package net.lal.backrooms.achieve;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * One of the mod's own criteria, for its achievements and for anybody's data pack: something happened to a player, what it was ({@code "what"}; left out: any), and how much of
 * it ({@code "at_least"}). They're all listed in {@link Feats}.
 */
public final class Feat extends SimpleCriterionTrigger<Feat.Instance> {
    public record Instance(Optional<Holder<LootItemCondition>> player, Optional<String> what, int atLeast) implements SimpleInstance {
        public static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                LootItemCondition.CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.STRING.optionalFieldOf("what").forGetter(Instance::what),
                Codec.INT.optionalFieldOf("at_least", 0).forGetter(Instance::atLeast)).apply(i, Instance::new));
    }

    @Override
    public Codec<Instance> codec() { return Instance.CODEC; }

    void fire(ServerPlayer p, String what, long much) { trigger(p, i -> much >= i.atLeast && (i.what.isEmpty() || i.what.get().equals(what))); }
}
