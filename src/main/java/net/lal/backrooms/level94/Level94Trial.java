package net.lal.backrooms.level94;

import static net.lal.backrooms.level94.Level94Blocks.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.BackroomsDims;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Animated King's trial: three nightmare rooms under the castle, played one after another.
 * <ol>
 * <li><b>The wrong way.</b> A long corridor. Walking forward only puts you back where you started;
 * the way out is behind you. Six loops and the King loses patience.</li>
 * <li><b>The copy.</b> A bright, tiled room where a cartoon figure mirrors every move you make, through
 * the room's centre. Cross the middle and you meet it. Keep to the edge.</li>
 * <li><b>The dark.</b> Pitch black, a field of pillars, a countdown of thirty seconds, and one candle at
 * the far end.</li>
 * </ol>
 * Fail any of them and the King's grin fills the screen and you die. Pass all three and there is a burst
 * of light, and you are somewhere else: the town, or another of the main levels.
 */
public final class Level94Trial {
    public static final net.lal.backrooms.LevelLinks.Link LOT = net.lal.backrooms.LevelLinks.way("king_parking_lot", "motion", "parking_lot", "The Animated King lets you go", "1 time in 4", false);
    public static final net.lal.backrooms.LevelLinks.Link POOLS = net.lal.backrooms.LevelLinks.way("king_poolrooms", "motion", "poolrooms", "The Animated King lets you go", "1 time in 4", false);
    public static final net.lal.backrooms.LevelLinks.Link HOME = net.lal.backrooms.LevelLinks.way("king_level0", "motion", "level0", "The Animated King lets you go", "1 time in 4", false);

    private static final int Y0 = 8, SIZE = 17, LOOPS = 6, DARK_SECONDS = 30, COPY_SECONDS = 150;
    private static final Map<UUID, State> STATE = new HashMap<>();
    private static final Map<UUID, AnimationEntity> COPIES = new HashMap<>();

    private static final class State {
        int room, loops, left;
        long ticks;
    }

    private Level94Trial() {}

    public static boolean inTrial(ServerPlayer p) {
        return STATE.containsKey(p.getUUID());
    }

    /** Where the rooms are: well west of the castle's middle, deep underground. */
    public static int[] origin(ServerLevel L) {
        return new int[]{MotionPlan.CASTLE_X - 70, MotionPlan.CASTLE_Z - 8};
    }

    public static int roomX(ServerLevel L, int room) {
        return origin(L)[0] + room * 24;
    }

    // ------------------------------------------------------------------ running it

    public static void begin(ServerPlayer p) {
        ServerLevel L = (ServerLevel) p.level();
        build(L);
        STATE.put(p.getUUID(), new State());
        enterRoom(L, p, 0);
    }

    public static void reset() {
        STATE.clear();
        COPIES.clear();
    }

    public static void forget(ServerPlayer p) {
        STATE.remove(p.getUUID());
    }

    private static void enterRoom(ServerLevel L, ServerPlayer p, int room) {
        State s = STATE.get(p.getUUID());
        s.room = room;
        s.ticks = 0;
        s.loops = 0;
        int x = roomX(L, room), z = origin(L)[1];
        p.removeEffect(MobEffects.DARKNESS);
        switch (room) {
            case 0 -> {
                tp(p, x + 8.5, z + 30.5, 180f);
                p.sendOverlayMessage(Component.literal("A long, long corridor. Somewhere at the end, a door."));
            }
            case 1 -> {
                tp(p, x + 2.5, z + 1.5, -45f);
                p.sendOverlayMessage(Component.literal("The door is on the far side. Someone is waiting there."));
            }
            default -> {
                tp(p, x + 1.5, z + 1.5, -45f);
                s.left = DARK_SECONDS;
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DARK_SECONDS * 20 + 40, 0, false, false));
            }
        }
    }

    private static void tp(ServerPlayer p, double x, double zy, float yaw) {
        // (x, z-as-y) is a trap for the unwary: callers pass the z in the second slot
        ServerLevel L = (ServerLevel) p.level();
        p.teleportTo(L, x, Y0 + 1, zy, java.util.Set.of(), yaw, 0f, true);
        p.fallDistance = 0;
    }

    public static void tick(ServerLevel L) {
        if (STATE.isEmpty()) return;
        for (ServerPlayer p : new java.util.ArrayList<>(L.players())) {
            State s = STATE.get(p.getUUID());
            if (s == null) continue;
            if (!p.isAlive() || p.isSpectator()) {
                STATE.remove(p.getUUID());
                continue;
            }
            s.ticks++;
            int ox = roomX(L, s.room), oz = origin(L)[1];
            double rx = p.getX() - ox, rz = p.getZ() - oz;
            switch (s.room) {
                case 0 -> {
                    if (rz < 3) {                                            // the far end: back to the start, never any nearer
                        s.loops++;
                        if (s.loops >= LOOPS) { fail(L, p); continue; }
                        p.teleportTo(L, p.getX(), Y0 + 1, oz + 30.5, java.util.Set.of(), p.getYRot(), p.getXRot(), true);
                        L.playSound(null, p.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 1.4f, 0.6f);
                    } else if (rz > 41) {                                     // behind the start: the way out
                        pass(L, p, 1);
                    }
                }
                case 1 -> {
                    var copy = copyOf(L, p);
                    double u = rx, v = rz;
                    Vec3 at = new Vec3(ox + SIZE - u, Y0 + 1, oz + SIZE - v);
                    copy.teleportTo(at.x, at.y, at.z);
                    copy.setYRot(p.getYRot() + 180);
                    copy.setYHeadRot(p.getYRot() + 180);
                    copy.tickCount = 0;
                    if (copy.distanceTo(p) < 1.7) { copy.discard(); fail(L, p); continue; }
                    if (Math.hypot(rx - 14.5, rz - 14.5) < 1.6) { copy.discard(); pass(L, p, 2); }
                    else if (s.ticks > COPY_SECONDS * 20) { copy.discard(); fail(L, p); }
                }
                default -> {
                    if (s.ticks % 20 == 0) {
                        s.left--;
                        p.sendOverlayMessage(Component.literal(String.valueOf(Math.max(0, s.left))));
                        L.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0f, 0.5f + (DARK_SECONDS - s.left) * 0.03f);
                    }
                    if (Math.hypot(rx - 15.5, rz - 15.5) < 1.6) pass(L, p, 3);
                    else if (s.left < 0) fail(L, p);
                }
            }
        }
    }

    private static AnimationEntity copyOf(ServerLevel L, ServerPlayer p) {
        AnimationEntity old = COPIES.get(p.getUUID());
        if (old != null && !old.isRemoved()) return old;
        AnimationEntity e = Level94Entities.ANIMATION.create(L, EntitySpawnReason.TRIGGERED);
        e.setNoAi(true);
        e.setVariant(p.getUUID().hashCode());
        e.setPersistenceRequired();
        COPIES.put(p.getUUID(), e);
        e.setPos(p.getX(), p.getY(), p.getZ());
        L.addFreshEntity(e);
        return e;
    }

    private static void pass(ServerLevel L, ServerPlayer p, int next) {
        if (next < 3) {
            p.sendOverlayMessage(Component.literal(next == 1 ? "The corridor lets go of you." : "The copy stays where it is, watching."));
            enterRoom(L, p, next);
            return;
        }
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "trial_passed");
        STATE.remove(p.getUUID());
        AnimationEntity c0 = COPIES.remove(p.getUUID());
        if (c0 != null) c0.discard();
        p.removeEffect(MobEffects.DARKNESS);
        L.sendParticles(net.minecraft.core.particles.ColorParticleOption.create(ParticleTypes.FLASH, -1), p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
        L.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 60, 0.5, 0.8, 0.5, 0.2);
        L.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 2.0f, 1.4f);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        p.sendSystemMessage(Component.literal("The Animated King: \"Oh. Oh, well done. Off you go, then.\""));
        send(L, p);
    }

    /** Out: the town, or one of the other main levels. */
    private static void send(ServerLevel L, ServerPlayer p) {
        switch (L.getRandom().nextInt(4)) {
            case 1 -> { net.lal.backrooms.LevelLinks.by(p, LOT); if (net.lal.backrooms.level1.Level1.enter(p)) return; }
            case 2 -> { net.lal.backrooms.LevelLinks.by(p, POOLS); if (net.lal.backrooms.pools.Poolrooms.enter(p)) return; }
            case 3 -> { net.lal.backrooms.LevelLinks.by(p, HOME); Level94.leave(p); return; }
            default -> { }
        }
        BlockPos at = MotionPlan.SPAWN;
        BackroomsDims.send(p, L, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
    }

    /** The King's grin fills the screen. */
    private static void fail(ServerLevel L, ServerPlayer p) {
        STATE.remove(p.getUUID());
        p.removeEffect(MobEffects.DARKNESS);
        AnimationEntity c = COPIES.remove(p.getUUID());
        if (c != null) c.discard();
        KingEntity k = Level94Entities.KING.create(L, EntitySpawnReason.TRIGGERED);
        if (k == null) { p.kill(L); return; }
        k.setPos(p.getX(), p.getY(), p.getZ());
        L.addFreshEntity(k);
        p.hurtServer(L, L.damageSources().mobAttack(k), 1000f);
        k.discard();
    }

    // ------------------------------------------------------------------ the rooms

    private static boolean built(ServerLevel L) {
        int[] o = origin(L);
        L.getChunk(o[0] >> 4, o[1] >> 4);
        return L.getBlockState(new BlockPos(o[0], Y0 - 1, o[1])).is(TRIAL_WALL);
    }

    private static void put(ServerLevel L, int x, int y, int z, BlockState s) {
        L.setBlock(new BlockPos(x, y, z), s, 2);
    }

    private static void box(ServerLevel L, int x0, int y0, int z0, int x1, int y1, int z1, Block shell, Block fill) {
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++) {
                    boolean edge = x == x0 || x == x1 || y == y0 || y == y1 || z == z0 || z == z1;
                    put(L, x, y, z, (edge ? shell : fill).defaultBlockState());
                }
    }

    static void build(ServerLevel L) {
        if (built(L)) return;
        int[] o = origin(L);
        for (int cx = (o[0] >> 4) - 1; cx <= (o[0] + 24 * 2 + SIZE >> 4) + 1; cx++)
            for (int cz = (o[1] >> 4) - 1; cz <= (o[1] + 48 >> 4) + 1; cz++) L.getChunk(cx, cz);
        Block wall = TRIAL_WALL;
        // 1: the corridor, three wide, forty long, with a dark nook behind the start
        int x = roomX(L, 0), z = o[1];
        box(L, x + 7, Y0 - 1, z - 1, x + 9, Y0 + 4, z + 43, wall, Blocks.AIR);
        for (int zz = 0; zz <= 42; zz++) {
            for (int xx = 7; xx <= 9; xx++) put(L, x + xx, Y0 - 1, z + zz, ((xx + zz) & 1) == 0 ? TILE_BLUE.defaultBlockState() : TILE_YELLOW.defaultBlockState());
            if (zz % 9 == 4) put(L, x + 8, Y0 + 3, z + zz, CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, net.minecraft.core.Direction.NORTH));
        }
        put(L, x + 7, Y0 - 1, z - 1, wall.defaultBlockState());
        // 2: a bright square room, a checkered floor, a lamp in each corner and the middle
        x = roomX(L, 1);
        box(L, x - 1, Y0 - 1, z - 1, x + SIZE, Y0 + 5, z + SIZE, wall, Blocks.AIR);
        for (int xx = 0; xx < SIZE; xx++)
            for (int zz = 0; zz < SIZE; zz++) put(L, x + xx, Y0 - 1, z + zz, ((xx + zz) & 1) == 0 ? TRIAL_WHITE.defaultBlockState() : TRIAL_BLACK.defaultBlockState());
        for (int[] l : new int[][]{{2, 2}, {14, 2}, {2, 14}, {14, 14}, {8, 8}}) put(L, x + l[0], Y0 + 4, z + l[1], CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, net.minecraft.core.Direction.NORTH));
        put(L, x + 14, Y0 - 1, z + 14, TILE_YELLOW.defaultBlockState());     // the door's mat
        // 3: a dark room, a field of pillars, one candle far away
        x = roomX(L, 2);
        box(L, x - 1, Y0 - 1, z - 1, x + SIZE, Y0 + 5, z + SIZE, wall, Blocks.AIR);
        for (int xx = 0; xx < SIZE; xx++)
            for (int zz = 0; zz < SIZE; zz++) put(L, x + xx, Y0 - 1, z + zz, TRIAL_FLOOR.defaultBlockState());
        for (int xx = 3; xx < SIZE - 1; xx += 3)
            for (int zz = 3; zz < SIZE - 1; zz += 3) {
                if (Math.abs(xx - 15) <= 1 && Math.abs(zz - 15) <= 1) continue;
                for (int yy = 0; yy <= 4; yy++) put(L, x + xx + (zz / 3 % 2), Y0 + yy, z + zz, TRIAL_PILLAR.defaultBlockState());
            }
        put(L, x + 15, Y0, z + 15, CANDELABRA.defaultBlockState().setValue(DecorBlock.FACING, net.minecraft.core.Direction.SOUTH));
        // the marker that says it's built
        put(L, o[0], Y0 - 1, o[1], wall.defaultBlockState());
    }
}
