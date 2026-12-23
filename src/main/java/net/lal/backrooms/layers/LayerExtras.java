package net.lal.backrooms.layers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.level1.Level1Items;
import net.lal.backrooms.Strata;
import net.minecraft.core.BlockPos;
import net.lal.backrooms.Strata;
import net.minecraft.core.particles.ParticleTypes;
import net.lal.backrooms.Strata;
import net.minecraft.server.level.ServerLevel;
import net.lal.backrooms.Strata;
import net.minecraft.server.level.ServerPlayer;
import net.lal.backrooms.Strata;
import net.minecraft.sounds.SoundSource;
import net.lal.backrooms.Strata;
import net.minecraft.world.effect.MobEffectInstance;

/** Water Damage's per-player extras: ceiling drips (a sound and a falling drop, a few to a room) and Hydrolitis from wading [ANSWER 16 Dec: same as Level 1: deep water for a while]. */
final class LayerExtras {
    private LayerExtras() {}

    /** Ticks each player has spent in water; 400 (20 s) of it gives Hydrolitis, and it drains twice as fast out of the water. */
    static final Map<UUID, Integer> WADING = new HashMap<>();
    static final int WADE_TICKS = 400;

    static void tickWater(ServerLevel L, ServerPlayer p) {
        int w = WADING.getOrDefault(p.getUUID(), 0);
        if (p.isInWater() && p.getFluidHeight(net.minecraft.tags.FluidTags.WATER) > 0.5) {
            if (++w >= WADE_TICKS) {
                w = 0;
                p.addEffect(new MobEffectInstance(Level1Items.HYDROLITIS, 1200, 0));
                p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Warm, gritty, tastes of rust and something worse. Your stomach turns. Hydrolitis."));
            }
        } else w = Math.max(0, w - 2);
        if (w == 0) WADING.remove(p.getUUID()); else WADING.put(p.getUUID(), w);
        if (p.tickCount % 30 == 0 && L.getRandom().nextInt(3) != 0) drip(L, p);
    }

    /** One drip somewhere within 9 blocks, from the first ceiling block above a random spot. */
    static void drip(ServerLevel L, ServerPlayer p) {
        var r = L.getRandom();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int tries = 0; tries < 6; tries++) {
            int x = p.getBlockX() + r.nextInt(19) - 9, z = p.getBlockZ() + r.nextInt(19) - 9, y0 = Strata.floorOf(Strata.at(p.getY())) + 1;
            if (!L.getBlockState(m.set(x, y0, z)).isAir()) continue;
            int y = y0;
            while (y < y0 + 8 && L.getBlockState(m.set(x, y + 1, z)).isAir()) y++;
            if (y >= y0 + 8) continue;
            L.sendParticles(ParticleTypes.FALLING_WATER, x + 0.5, y + 0.9, z + 0.5, 1, 0, 0, 0, 0);
            L.playSound(null, x + 0.5, y, z + 0.5, LevelSounds.BASEMENT_DRIP, SoundSource.AMBIENT, 0.5f, 0.9f + r.nextFloat() * 0.2f);
            return;
        }
    }
}
