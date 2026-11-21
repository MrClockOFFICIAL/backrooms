package net.lal.backrooms.momo.effects;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.config.MomoConfig;
import net.lal.backrooms.momo.sound.MomoSoundDirector;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What Momo does to the room around her: ceiling lights near her stutter and cut out
 * for a moment (they always come back on by themselves, see
 * {@link LightPanelBlock#disturb}), and during a hunt the player may get a few
 * seconds of Darkness. No blocks are broken or permanently changed.
 *
 * <p>The light scan is cached per entity and only refreshed when she has moved a few
 * blocks, so the regular cost is a handful of block lookups.
 */
public final class MomoEnvironment {
    private MomoEnvironment() {}

    public static void tick(MomoEntity momo, ServerPlayer target) {
        ServerLevel level = (ServerLevel) momo.level();
        RandomSource r = momo.getRandom();
        MomoConfig cfg = MomoConfig.get();
        if (target == null || momo.distanceTo(target) > 48) return;
        // while she only watches or follows, the thermostats around her (and around you) say her name
        if (momo.tickCount % 20 == 0 && (momo.brainState() == net.lal.backrooms.momo.ai.MomoState.OBSERVING
                || momo.brainState() == net.lal.backrooms.momo.ai.MomoState.STALKING)) {
            net.lal.backrooms.ThermostatBlock.showMomoAround(level, momo.blockPosition(), 12);
            net.lal.backrooms.ThermostatBlock.showMomoAround(level, target.blockPosition(), 16);
        }
        if (--momo.lightTimer > 0) return;
        int interval = Math.max(10, cfg.lightFlickerIntervalTicks);
        momo.lightTimer = (momo.isHunting() ? interval / 3 : interval / 2) + r.nextInt(interval);

        List<BlockPos> lights = nearbyLights(momo, level, momo.isHunting() ? 10 : 6);
        if (lights.isEmpty()) return;
        int outs = momo.isHunting() ? 2 + r.nextInt(4) : 1 + r.nextInt(2);
        boolean buzzed = false;
        for (int i = 0; i < outs; i++) {
            BlockPos p = lights.get(r.nextInt(lights.size()));
            if (LightPanelBlock.disturb(level, p, 3 + r.nextInt(momo.isHunting() ? 30 : 14)) && !buzzed) {
                MomoSoundDirector.play(level, Vec3.atCenterOf(p), MomoSounds.LIGHT_BUZZ, 0.5f, 0.9f + 0.2f * r.nextFloat());
                buzzed = true;
            }
        }
        if (momo.isHunting() && momo.distanceTo(target) < 16 && r.nextDouble() < cfg.darknessChance
                && !target.hasEffect(MobEffects.DARKNESS))
            target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50 + r.nextInt(40)));
    }

    /** Lights the generator can place: steady and flickering panels in the ceiling above her. */
    private static List<BlockPos> nearbyLights(MomoEntity momo, ServerLevel level, int radius) {
        BlockPos at = momo.blockPosition();
        if (momo.lightCacheCentre != null && momo.lightCacheCentre.distManhattan(at) < 4 && momo.lightCacheRadius == radius)
            return momo.lightCache;
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++)
            for (int dz = -radius; dz <= radius; dz++)
                for (int dy = 2; dy <= 13; dy++) {
                    p.set(at.getX() + dx, at.getY() + dy, at.getZ() + dz);
                    BlockState s = level.getBlockState(p);
                    if (s.getBlock() instanceof LightPanelBlock || s.getBlock() instanceof FlickeringLightBlock) {
                        found.add(p.immutable());
                        break;                      // one light per column
                    }
                    if (!s.isAir()) break;          // hit the ceiling or a wall
                }
        momo.lightCache = found;
        momo.lightCacheCentre = at;
        momo.lightCacheRadius = radius;
        return found;
    }

    /** A hunt begins: the lights around her die at once. */
    public static void huntBurst(MomoEntity momo) {
        ServerLevel level = (ServerLevel) momo.level();
        RandomSource r = momo.getRandom();
        boolean any = false;
        for (BlockPos p : nearbyLights(momo, level, 9))
            if (!any || r.nextInt(3) > 0) {     // at least one always goes: the warning that a hunt has begun
                any |= LightPanelBlock.disturb(level, p, 10 + r.nextInt(30));
            }
    }
}
