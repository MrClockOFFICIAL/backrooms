package net.lal.backrooms.potholes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.potholes.plan.LMat;
import net.lal.backrooms.potholes.plan.Lot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The road giving way under you. About once an hour of somebody's time out on the lot it's due, and it happens the next time they walk over one
 * of the tunnels: four seconds of creaking while the road cracks, then down into the drains, hurt but alive. Only ground that is still
 * just as the lot was made goes: nothing anybody built, and nothing near a Folded Road Cone.
 */
public final class Collapses {
    /** Seconds on the road between them, on average. */
    public static int EVERY = 3600;
    /** How long it creaks. */
    public static final int CREAK = 80;
    /** How far a Folded Road Cone's word goes. */
    public static final int CONE = 24;
    public static volatile boolean disabled;

    private static final class One {
        final BlockPos at;
        final int r, bottom;
        final long began;
        final List<BlockPos> road = new ArrayList<>();
        One(BlockPos at, int r, int bottom, long began) { this.at = at; this.r = r; this.bottom = bottom; this.began = began; }
    }

    private static final Map<UUID, Boolean> due = new HashMap<>();
    /** Those falling, and until when they're looked after. */
    private static final Map<UUID, Long> falling = new HashMap<>();
    private static final List<One> going = new ArrayList<>();

    private Collapses() {}

    static void clear() { due.clear(); falling.clear(); going.clear(); }

    public static void tick(MinecraftServer server) {
        ServerLevel L = server.getLevel(PotholesData.DIMENSION);
        if (L == null || L.players().isEmpty()) return;
        long now = L.getGameTime();
        RandomSource r = L.getRandom();
        for (One o : List.copyOf(going)) step(L, o, now, r);
        falling.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || now > e.getValue()) return true;
            p.fallDistance = Math.min(p.fallDistance, Math.min(12, Math.max(3, p.getHealth())));      // (it hurts, but it isn't the end of you)
            return false;
        });
        if (disabled || now % 20 != 0 || DustStorm.phase() != DustStorm.Phase.NONE) return;
        for (ServerPlayer p : L.players()) {
            if (p.isCreative() || p.isSpectator() || Math.abs(p.getY() - Potholes.FLOOR) > 3) continue;
            if (r.nextInt(Math.max(1, EVERY)) == 0) due.put(p.getUUID(), true);
            if (due.containsKey(p.getUUID()) && p.onGround() && start(L, p.blockPosition())) due.remove(p.getUUID());
        }
    }

    /** Starts one under a spot, if the ground there can go: a tunnel under it, and everything between just as it was made. */
    public static boolean start(ServerLevel L, BlockPos near) {
        Lot lot = Potholes.lot(L);
        BlockPos at = new BlockPos(near.getX(), Lot.ROAD, near.getZ());
        if (!lot.overTunnel(at.getX(), at.getZ()) || PotholesData.get(L).coned(L, at, CONE)) return false;
        for (One o : going) if (o.at.closerThan(at, 24)) return false;
        int R = 4 + L.getRandom().nextInt(2);
        if (!L.hasChunksAt(at.offset(-R - 2, 0, -R - 2), at.offset(R + 2, 0, R + 2))) return false;
        Lot.Piece p = lot.piece(at.getX() - R - 1, at.getZ() - R - 1, 2 * R + 3, 2 * R + 3);
        int bottom = -1;
        for (int y = Lot.ROAD - 8; y > Lot.DRAIN && bottom < 0; y--) if (!p.mat(at.getX(), y, at.getZ()).solid) bottom = y;
        if (bottom < 0) return false;
        One o = new One(at, R, bottom, L.getGameTime());
        for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
            int x = at.getX() + dx, z = at.getZ() + dz;
            for (int y = bottom + 1; y <= Lot.ROAD + 3; y++) {
                if (!inside(o, lot, dx, dz, y)) continue;
                LMat m = p.mat(x, y, z);
                BlockPos q = new BlockPos(x, y, z);
                boolean ground = m == LMat.EARTH || m.ordinal() >= LMat.ASPHALT.ordinal() && m.ordinal() <= LMat.RUBBLE.ordinal() || m == LMat.AIR || m == LMat.GLOW || m == LMat.DRAIN_WALL || m == LMat.CAVE;
                BlockState is = L.getBlockState(q);
                if (!ground || is != LotGen.state(p.get(x, y, z)) && !is.isAir()) return false;
            }
            if (Math.hypot(dx, dz) <= R) for (int y = Lot.ROAD; y > Lot.ROAD - 8; y--) if (p.mat(x, y, z).solid) { o.road.add(new BlockPos(x, y, z)); break; }
        }
        going.add(o);
        L.playSound(null, at, LevelSounds.POTHOLES_CREAK, SoundSource.BLOCKS, 1.6f, 1);
        return true;
    }

    /** A ragged funnel, narrower as it goes down. */
    private static boolean inside(One o, Lot lot, int dx, int dz, int y) {
        double k = (double) (y - o.bottom) / (Lot.ROAD - o.bottom);
        return Math.hypot(dx, dz) <= 1.6 + (o.r - 1.6) * Math.min(1, .35 + .65 * k * k) + .8 * (L(o.at.getX() + dx, y / 2, o.at.getZ() + dz) - .5);
    }

    private static double L(int x, int y, int z) { return RandomSource.create(BlockPos.asLong(x, y, z) * 31 + 7).nextDouble(); }

    private static void step(ServerLevel L, One o, long now, RandomSource r) {
        long t = now - o.began;
        if (t < CREAK) {
            if (t % 4 == 0) for (int n = 0; n < 2 + t / 10; n++) {
                BlockPos q = o.road.get(r.nextInt(o.road.size()));
                BlockState s = L.getBlockState(q);
                L.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), q.getX() + r.nextDouble(), q.getY() + 1.05, q.getZ() + r.nextDouble(), 4, .2, 0, .2, .02);
                Block b = s.getBlock();
                if (t > 16 && (b == LotGen.state(LMat.ASPHALT.code()).getBlock() || b == LotGen.state(LMat.WORN.code()).getBlock() || b == LotGen.state(LMat.PATCHED.code()).getBlock() || b == LotGen.state(LMat.LINE.code()).getBlock()))
                    L.setBlock(q, LotGen.state((t > 48 ? LMat.GATOR : LMat.CRACKED).code()), Block.UPDATE_CLIENTS);
                else if (t > 48 && b == LotGen.state(LMat.CRACKED.code()).getBlock()) L.setBlock(q, LotGen.state(LMat.GATOR.code()), Block.UPDATE_CLIENTS);
            }
            if (t == 44) L.playSound(null, o.at, LevelSounds.POTHOLES_CREAK, SoundSource.BLOCKS, 2, .8f);
            return;
        }
        going.remove(o);
        L.playSound(null, o.at, LevelSounds.POTHOLES_COLLAPSE, SoundSource.BLOCKS, 4, .9f + r.nextFloat() * .15f);
        for (ServerPlayer p : L.players()) if (Math.hypot(p.getX() - o.at.getX() - .5, p.getZ() - o.at.getZ() - .5) < o.r + 3 && p.getY() > o.bottom) falling.put(p.getUUID(), now + 200);
        int thrown = 0;
        for (int y = Lot.ROAD; y > o.bottom; y--) for (int dx = -o.r; dx <= o.r; dx++) for (int dz = -o.r; dz <= o.r; dz++) {
            if (!inside(o, null, dx, dz, y)) continue;
            BlockPos q = o.at.offset(dx, y - Lot.ROAD, dz);
            BlockState s = L.getBlockState(q);
            if (s.isAir()) continue;
            L.setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (y > Lot.ROAD - 3 && thrown < 26 && r.nextInt(3) == 0 && s.isSolidRender()) {
                FallingBlockEntity f = FallingBlockEntity.fall(L, q, s);
                f.disableDrop();
                thrown++;
            }
        }
        L.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, o.at.getX() + .5, Lot.ROAD, o.at.getZ() + .5, 60, o.r * .5, 1, o.r * .5, .02);
        // what came down: a heap of it, that can be walked over
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int high = (int) Math.round(2.4 - Math.hypot(dx, dz) * .8 + r.nextDouble());
            if (high <= 0) continue;
            BlockPos q = new BlockPos(o.at.getX() + dx, o.bottom, o.at.getZ() + dz);
            while (q.getY() > Lot.DRAIN - 3 && L.getBlockState(q).getCollisionShape(L, q).isEmpty()) q = q.below();
            for (int k = 1; k <= high; k++) if (L.getBlockState(q.above(k)).getCollisionShape(L, q.above(k)).isEmpty())
                L.setBlock(q.above(k), LotGen.state((r.nextInt(3) == 0 ? LMat.GRAVEL : LMat.RUBBLE).code()), Block.UPDATE_CLIENTS);
        }
    }
}
