package net.lal.backrooms.fisher_mill;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Fisher Mill's Disease, from breathing the asbestos: 1 HP (half a heart) every 10 seconds. */
public class FisherMillsDisease extends MobEffect {
    public static final int INTERVAL = 200;

    public FisherMillsDisease() {
        super(MobEffectCategory.HARMFUL, 0xD9D4C7);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % INTERVAL == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.hurtServer(level, level.damageSources().magic(), 1.0f);
        return true;
    }
}
