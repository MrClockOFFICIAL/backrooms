package net.lal.backrooms.potholes;

import java.util.List;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LevelSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.block.Block;
import net.lal.backrooms.potholes.plan.Lot;

/**
 * The Potholes' dust storm. Every few minutes the wind drops, a roar starts up far off, and the street lamps begin going out,
 * the furthest first: a dust storm is coming. Nothing says so. Half a minute later a wall of dust appears at one edge of the lot and rolls
 * right across it, a few hundred blocks thick, at about 25 blocks a second. Caught out in it, the
 * grit strips you away in about five seconds. The only shelter: down in a deep pothole (at least
 * {@link #DEEP} blocks below the lot), or inside a hollow obelisk.
 */
public final class DustStorm {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dust_storm"));
    /** How far down a pothole you have to be, below where you'd stand on the lot. */
    public static final int DEEP = 4;
    /** How long the warning lasts, how fast the front comes (blocks a tick), how thick the storm is. */
    public static final int WARNING_TICKS = 600, THICKNESS = 420;
    /** How far off it starts, and how far past where it was heading it's over. */
    public static final int UPWIND = 900, PAST = 700;
    public static final float SPEED = 1.25f;
    /** Ticks between storms (from the end of one to the warning of the next). */
    public static final int GAP_MIN = 3600, GAP_MAX = 7200;
    /** Damage every 10 ticks, out in it. */
    public static final float DAMAGE_PER_HALF_SECOND = 2.5f;

    public enum Phase { NONE, WARNING, ROLLING }

    private static Phase phase = Phase.NONE;
    private static long next = -1, phaseStart;
    private static Direction dir = Direction.EAST;
    /** Along the storm's way: the first of each group of people, when it began. */
    private static final List<Double> froms = new java.util.ArrayList<>();
    /** Test hooks. */
    public static volatile boolean disabled;
    public static int stormsStarted;

    /** Where the next will come from: settled as soon as the last is over (the Storm Glass knows). */
    private static Direction nextFrom = Direction.WEST;

    private static void plan(long now, RandomSource r) {
        next = now + GAP_MIN + r.nextInt(GAP_MAX - GAP_MIN);
        nextFrom = Direction.Plane.HORIZONTAL.getRandomDirection(r);
    }

    /** What a Storm Glass shows. */
    static String reading(ServerLevel level) {
        long now = level.getGameTime();
        if (phase == Phase.ROLLING) return "The sand is flat against the " + dir.getOpposite().getName() + " side, and hissing.";
        if (phase == Phase.WARNING) return "The sand has climbed the " + dir.getOpposite().getName() + " side. It's nearly here.";
        if (next < 0) plan(now, level.getRandom());
        long min = Math.max(0, next - now) / 1200;
        return "The sand leans to the " + nextFrom.getName() + (min == 0 ? ". Less than a minute." : min == 1 ? ". A minute, maybe two." : ". About " + min + " minutes.");
    }

    // ---------------------------------------------------------------- the lamps

    /** How far off the dark starts, and how fast it comes: it goes over you some fifteen seconds ahead of the dust. */
    private static final int DARK_FROM = 170;
    private static final float DARK_SPEED = DARK_FROM / 1000f;

    /** Before a storm the street lamps go out, the furthest first, one after another toward you; when it's gone by they come back on, here and there. */
    private static void lamps(ServerLevel level, long now, RandomSource r) {
        if (now % (phase == Phase.NONE ? 20 : 4) != 0) return;
        Lot lot = Potholes.lot(level);
        for (ServerPlayer p : level.players()) {
            int x = p.getBlockX(), z = p.getBlockZ();
            double here = along(p), dark = phase == Phase.NONE ? -1e9 : here - DARK_FROM + DARK_SPEED * (now - phaseStart), gone = phase == Phase.ROLLING ? front(now, here) - THICKNESS : -1e9;
            for (Lot.Lamp l : lot.lamps(x - 170, z - 170, x + 170, z + 170)) {
                if (l.dead()) continue;
                BlockPos head = new BlockPos(l.x(), Lot.ROAD + Lot.TALL, l.z());
                if (!level.isLoaded(head)) continue;
                double a = along(head);
                boolean on = a > dark || a < gone;
                net.minecraft.world.level.block.state.BlockState s = level.getBlockState(head);
                if (!s.is(LotBlocks.POST_LAMP) || s.getValue(LotBlocks.LIT) == on || on && r.nextInt(6) != 0 || !on && r.nextInt(3) != 0) continue;
                level.setBlock(head, s.setValue(LotBlocks.LIT, on), Block.UPDATE_CLIENTS);
                for (int[] g : l.pool()) {
                    BlockPos glow = new BlockPos(g[0], Lot.ROAD + 2, g[1]);
                    if (on && level.getBlockState(glow).isAir()) level.setBlock(glow, LotGen.state(net.lal.backrooms.potholes.plan.LMat.GLOW.code(g[2])), Block.UPDATE_CLIENTS);
                    else if (!on && level.getBlockState(glow).is(net.minecraft.world.level.block.Blocks.LIGHT)) level.setBlock(glow, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                level.playSound(null, head, on ? LevelSounds.POTHOLES_LAMP_ON : LevelSounds.POTHOLES_LAMP_OUT, SoundSource.BLOCKS, on ? 1f : 3f, .9f + r.nextFloat() * .2f);
            }
        }
    }

    /** The wall of dust, as a thing in the world (see {@link DustWallEntity}). */
    public static final net.minecraft.world.entity.EntityType<DustWallEntity> WALL = net.minecraft.core.Registry.register(
            net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,
            ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dust_wall")),
            net.minecraft.world.entity.EntityType.Builder.<DustWallEntity>of(DustWallEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1, 1).noSave().noSummon().clientTrackingRange(10).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "dust_wall"))));
    private static final java.util.Map<java.util.UUID, DustWallEntity> walls = new java.util.HashMap<>();

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(StormPayload.TYPE, StormPayload.CODEC);
    }

    /** Which way it blows. */
    public static net.minecraft.world.phys.Vec3 blowing() { return new net.minecraft.world.phys.Vec3(dir.getStepX(), 0, dir.getStepZ()); }

    /** Keeps each player's wall of dust where the storm's front is, level with them sideways. */
    private static void moveWalls(ServerLevel level, long now) {
        for (ServerPlayer p : level.players()) {
            float dist = (float) along(p) - front(now, along(p));
            if (dist > 900 || dist < -60) {
                DustWallEntity w = walls.remove(p.getUUID());
                if (w != null) w.discard();
                continue;
            }
            DustWallEntity w = walls.get(p.getUUID());
            if (w == null || w.isRemoved() || w.level() != level) {
                w = WALL.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
                if (w == null) continue;
                w.owner = p.getUUID();
                walls.put(p.getUUID(), w);
                place(w, p, dist);
                level.addFreshEntity(w);
            } else place(w, p, dist);
            w.touched = level.getGameTime();
        }
    }

    private static void place(DustWallEntity w, ServerPlayer p, float dist) {
        float k = (float) Math.max(-DustWallEntity.NEAR, Math.min(DustWallEntity.NEAR, dist));
        double x = p.getX() - dir.getStepX() * k, z = p.getZ() - dir.getStepZ() * k;
        w.setPos(x, Potholes.FLOOR, z);
        w.setYRot(dir.toYRot());
        w.set(dist - k, dir.get2DDataValue());
    }

    /** Along the storm's way, to the fraction of a block. */
    static double along(ServerPlayer p) { return p.getX() * dir.getStepX() + p.getZ() * dir.getStepZ(); }

    public static Phase phase() {
        return phase;
    }

    /** Starts the warning now (operators' /backrooms storm, and tests). */
    public static void start(ServerLevel level, Direction from) {
        phase = Phase.WARNING;
        phaseStart = level.getGameTime();
        dir = from.getOpposite();
        gather(level);
        stormsStarted++;
        for (ServerPlayer p : level.players()) {
            level.playSound(null, p.blockPosition().relative(from, 20), LevelSounds.STORM_WARNING, SoundSource.AMBIENT, 3.0f, 0.9f);
        }
    }

    /** Test hook: the storm rolling, its front this far short of {@code at} (coming from {@code from}). */
    public static void placeFront(ServerLevel level, BlockPos at, Direction from, float distance) {
        dir = from.getOpposite();
        phase = Phase.ROLLING;
        froms.clear();
        froms.add((double) along(at));
        phaseStart = level.getGameTime() - WARNING_TICKS - (long) ((UPWIND - distance) / SPEED);
    }

    /** Ends any storm now. */
    public static void stop(ServerLevel level) {
        phase = Phase.NONE;
        walls.values().forEach(DustWallEntity::discard);
        walls.clear();
        next = level.getGameTime() + GAP_MIN;
        for (ServerPlayer p : level.players()) ServerPlayNetworking.send(p, new StormPayload(0, 999, 0, 0, false));
    }

    /** Where the front is, along the storm's way, for somebody who's {@code along} it: it starts {@link #UPWIND} short of each group of people. */
    static float front(long now, double along) {
        if (froms.isEmpty()) froms.add(along);
        double from = froms.get(0);
        for (double f : froms) if (Math.abs(f - along) < Math.abs(from - along)) from = f;
        return (float) (from - UPWIND + SPEED * (now - phaseStart - WARNING_TICKS));
    }

    /** Notes where everybody is: one storm for those within 600 blocks of each other, along its way. */
    private static void gather(ServerLevel level) {
        froms.clear();
        List<Double> all = new java.util.ArrayList<>(level.players().stream().map(DustStorm::along).sorted().toList());
        for (double a : all) if (froms.isEmpty() || a - froms.get(froms.size() - 1) > 600) froms.add(a);
    }

    /** How far along the storm's way a spot is. */
    static float along(BlockPos p) { return p.getX() * dir.getStepX() + p.getZ() * dir.getStepZ(); }

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.getLevel(PotholesData.DIMENSION);
        if (level == null || level.players().isEmpty()) return;
        long now = level.getGameTime();
        RandomSource r = level.getRandom();
        lamps(level, now, r);
        if (phase == Phase.NONE) {
            if (disabled) return;
            if (next < 0) plan(now, r);
            if (now >= next) start(level, nextFrom);
            return;
        }
        if (phase == Phase.WARNING && now - phaseStart >= WARNING_TICKS) phase = Phase.ROLLING;
        if (phase == Phase.ROLLING) moveWalls(level, now);
        if (phase == Phase.ROLLING && SPEED * (now - phaseStart - WARNING_TICKS) > UPWIND + PAST + THICKNESS) {
            phase = Phase.NONE;
            plan(now, r);
            net.lal.backrooms.achieve.Through.over("dust_storm", level);
            for (ServerPlayer p : level.players()) ServerPlayNetworking.send(p, new StormPayload(0, 999, 0, 0, false));
            return;
        }
        if (now % 10 != 0) return;
        DamageSource dust = new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE));
        for (ServerPlayer p : level.players()) {
            float a = along(p.blockPosition());
            float dist = phase == Phase.ROLLING ? a - front(now, a) : 999;
            boolean inside = phase == Phase.ROLLING && dist <= 0 && dist > -THICKNESS;
            if (inside) net.lal.backrooms.achieve.Through.joined("dust_storm", p);
            else if (dist <= -THICKNESS) net.lal.backrooms.achieve.Through.over("dust_storm", p);
            boolean safe = sheltered(level, p.blockPosition());
            ServerPlayNetworking.send(p, new StormPayload(phase.ordinal(), inside ? Math.max(-THICKNESS, dist) : dist, dir.getStepX(), dir.getStepZ(), safe));
            if (inside && !safe && !p.isCreative() && !p.isSpectator()) {
                p.hurtServer(level, dust, DAMAGE_PER_HALF_SECOND);              // (in the bypasses_cooldown tag: the grit does not let up)
            }
        }
    }

    /** Down in a deep pothole, or inside a hollow obelisk. */
    public static boolean sheltered(ServerLevel level, BlockPos at) {
        if (at.getY() <= Potholes.FLOOR - DEEP) return true;
        for (Lot.Obelisk o : Potholes.lot(level).obelisks(at.getX(), at.getZ(), at.getX(), at.getZ()))
            if (o.hollow() && at.getY() < Potholes.FLOOR + o.h() && at.getX() > o.x0() && at.getX() < o.x0() + o.w() - 1 && at.getZ() > o.z0() && at.getZ() < o.z0() + o.d() - 1) return true;
        return false;
    }

    public static void clear() {
        walls.clear();
        phase = Phase.NONE;
        next = -1;
        Collapses.clear();
    }
}
