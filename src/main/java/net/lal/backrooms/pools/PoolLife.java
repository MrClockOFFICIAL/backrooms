package net.lal.backrooms.pools;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What the areas of the six floors do to whoever is in them: the Ice Bath's cold, the whirlpools' bubbles, the spray under falling water, breath you can see. Particles and nothing else: no water moves. */
final class PoolLife {
    private PoolLife() {}

    /** How long the Ice Bath's water takes to start hurting, and how often it does then, in ticks [DEFAULT]. */
    static final int COLD = 800, BITE = 80;
    /** How cold each player is, in ticks spent in the Ice Bath's water. */
    private static final Map<UUID, Integer> CHILL = new HashMap<>();

    static void tick(ServerLevel L, long now) {
        Stack stack = Poolrooms.stack(L);
        if (stack == null) return;
        for (ServerPlayer p : L.players()) {
            boolean some = now % 5 == p.getId() % 5;
            int cold = CHILL.getOrDefault(p.getUUID(), 0);
            if (!some && cold == 0) continue;
            Stack.Feature f = p.isSpectator() ? null : stack.within(p.getBlockX(), p.getBlockY(), p.getBlockZ());
            chill(L, p, f != null && f.type == Ways.ICE_BATH && p.isInWater() && p.canFreeze() && !p.isCreative(), cold);
            if (some && f != null) scene(L, p, f.type, now);
        }
        if (now % 1200 == 0) CHILL.keySet().removeIf(id -> L.getPlayerByUUID(id) == null);
    }

    /** Called every tick for someone who is cold, every fifth for anyone else. */
    private static void chill(ServerLevel L, ServerPlayer p, boolean in, int was) {
        int c = in ? Math.min(was + (was == 0 ? 5 : 1), COLD + BITE) : Math.max(0, was - 4);
        if (c == 0) {
            if (was > 0) CHILL.remove(p.getUUID());
            return;
        }
        if (in && c >= COLD + BITE) {
            p.hurtServer(L, L.damageSources().freeze(), 1);
            c = COLD;
        }
        CHILL.put(p.getUUID(), c);
        int full = p.getTicksRequiredToFreeze();
        p.setTicksFrozen(Math.min(full - 1, full * c / COLD) + 2);                 // (one short of frozen: the game's own cold bites twice as fast)
    }

    static int chilled(ServerPlayer p) {
        return CHILL.getOrDefault(p.getUUID(), 0);
    }

    private static void scene(ServerLevel L, ServerPlayer p, Ways w, long now) {
        RandomSource r = p.getRandom();
        switch (w) {
            case ICE_BATH -> {
                if (now % 40 >= 5) return;
                Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(0.5));
                L.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y - 0.15, at.z, 2, 0.05, 0.03, 0.05, 0.005);
            }
            case SPA -> surface(L, p, r, 30, ParticleTypes.BUBBLE_POP, 3);
            case HAMMAM, GREENHOUSE -> surface(L, p, r, 8, ParticleTypes.CLOUD, 1);
            case WATER_WALL, WATERFALL, CASCADE, FLUMES, WATER_TOWER -> spray(L, p, r);
            default -> {}
        }
    }

    /** At a few places on the water near the player. */
    private static void surface(ServerLevel L, ServerPlayer p, RandomSource r, int tries, ParticleOptions what, int n) {
        for (int t = 0; t < tries; t++) {
            BlockPos q = p.blockPosition().offset(r.nextInt(17) - 8, r.nextInt(5) - 3, r.nextInt(17) - 8);
            if (!L.isLoaded(q) || L.getFluidState(q).isEmpty() || !L.getBlockState(q.above()).isAir()) continue;
            L.sendParticles(what, q.getX() + r.nextDouble(), q.getY() + 0.95, q.getZ() + r.nextDouble(), n, 0.3, 0.02, 0.3, 0.01);
        }
    }

    /** Where falling water lands. */
    private static void spray(ServerLevel L, ServerPlayer p, RandomSource r) {
        for (int t = 0; t < 60; t++) {
            BlockPos q = p.blockPosition().offset(r.nextInt(25) - 12, r.nextInt(13) - 8, r.nextInt(25) - 12);
            if (!L.isLoaded(q)) continue;
            BlockState s = L.getBlockState(q);
            if (!(s.getBlock() instanceof FloorBlocks.Fall) || L.getBlockState(q.below()).getBlock() instanceof FloorBlocks.Fall) continue;
            L.sendParticles(ParticleTypes.SPLASH, q.getX() + 0.5, q.getY() + 0.3, q.getZ() + 0.5, 6, 0.5, 0.1, 0.5, 0.1);
            if (r.nextInt(3) == 0) L.sendParticles(ParticleTypes.CLOUD, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 1, 0.6, 0.3, 0.6, 0.01);
        }
    }
}
