package net.lal.backrooms.bacteria;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What the Bacteria can hear. Anything that makes a noise calls {@link #emit}; each noise is
 * kept for a few seconds in a small per-level buffer, and every Bacteria near enough reads the
 * new ones now and then ({@link #hear}). The cost is a distance check per Bacteria per noise,
 * and a short line of block lookups for the walls: no per-tick work per noise.
 *
 * <p>Loudness is the reach in blocks (a sprinting player is 16, a walking one 8, a sneaking one
 * almost nothing). Each wall or floor in the way halves the reach and makes the position it
 * guesses less certain.
 */
public final class BacteriaNoise {
    /** Where a noise came from (for the debug view and the tests). */
    public enum Kind { WALK, SPRINT, JUMP, LAND, DOOR, BREAK, PLACE, USE, MUSIC, EAT, HURT, WORLD, HOWL, MIMIC }

    public record Event(long tick, int seq, Vec3 pos, float loudness, Kind kind, UUID who) {}

    /** What a Bacteria makes of an event: the reach left after walls, and how sure it is of the place. */
    public record Heard(Event event, double distance, double reach, int walls, double clarity, Vec3 guess) {}

    private static final int KEEP_TICKS = 200, MAX_EVENTS = 128;
    private static final Map<ServerLevel, ArrayDeque<Event>> EVENTS = new java.util.WeakHashMap<>();
    private static int seq;

    private BacteriaNoise() {}

    public static void emit(ServerLevel level, Vec3 pos, double loudness, Kind kind, UUID who) {
        if (loudness <= 0.5) return;
        ArrayDeque<Event> q = EVENTS.computeIfAbsent(level, l -> new ArrayDeque<>());
        long now = level.getGameTime();
        while (!q.isEmpty() && (now - q.peekFirst().tick > KEEP_TICKS || q.size() >= MAX_EVENTS)) q.pollFirst();
        q.addLast(new Event(now, ++seq, pos, (float) loudness, kind, who));
    }

    public static int latestSeq() {
        return seq;
    }

    /** Events newer than {@code afterSeq}, oldest first (a short list). */
    public static List<Event> since(ServerLevel level, int afterSeq) {
        ArrayDeque<Event> q = EVENTS.get(level);
        List<Event> out = new ArrayList<>(2);
        if (q == null) return out;
        for (Event e : q) if (e.seq > afterSeq) out.add(e);
        return out;
    }

    public static List<Event> recent(ServerLevel level) {
        ArrayDeque<Event> q = EVENTS.get(level);
        return q == null ? List.of() : new ArrayList<>(q);
    }

    public static void clear() {
        EVENTS.clear();
        LAST_POS.clear();
        seq = 0;
    }

    /** How a listener at {@code ear} takes an event: null if it is out of earshot. */
    public static Heard hear(ServerLevel level, Event e, Vec3 ear, net.minecraft.util.RandomSource r) {
        BacteriaConfig cfg = BacteriaConfig.get();
        double dist = e.pos.distanceTo(ear);
        double reach = e.loudness * cfg.hearingScale;
        if (dist > reach) return null;                                     // out of range before the walls
        int walls = walls(level, e.pos, ear, cfg.maxWallsCounted);
        reach *= Math.pow(cfg.wallMuffle, walls);
        if (walls > 0) reach *= net.lal.backrooms.facility.Tough.quiet(level, e.pos, ear);                 // (lead-lined panels: nothing at all)
        if (dist > reach) return null;
        double clarity = Math.max(0, 1 - dist / Math.max(0.1, reach)) * (walls == 0 ? 1.0 : 0.6);
        // the further and the more muffled, the worse its guess at where
        double err = (1 - clarity) * 5 + walls * 2.5;
        Vec3 guess = e.pos.add((r.nextDouble() - 0.5) * 2 * err, 0, (r.nextDouble() - 0.5) * 2 * err);
        return new Heard(e, dist, reach, walls, clarity, guess);
    }

    /** Solid blocks between two points (each wall counted once, however thick). */
    static int walls(ServerLevel level, Vec3 a, Vec3 b, int max) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        int steps = (int) Math.min(48, Math.ceil(len));
        int walls = 0;
        boolean inside = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 1; i < steps; i++) {
            Vec3 q = a.add(d.scale(i / (double) steps));
            p.set(Math.floor(q.x), Math.floor(q.y) + 1, Math.floor(q.z));
            boolean solid = !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
            if (solid && !inside) { if (++walls >= max) return max; }
            inside = solid;
        }
        return walls;
    }

    // ------------------------------------------------------------------ sources: the players

    private static final Map<UUID, double[]> LAST_POS = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_LEVEL_TICK.register(BacteriaNoise::tickPlayers);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && !sp.isSpectator()) {
                BlockState s = level.getBlockState(hit.getBlockPos());
                var b = s.getBlock();
                if (b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock)
                    emit(sl, Vec3.atCenterOf(hit.getBlockPos()), 12, Kind.DOOR, sp.getUUID());
                else if (player.getItemInHand(hand).getItem() instanceof BlockItem && !sp.isShiftKeyDown())
                    emit(sl, Vec3.atCenterOf(hit.getBlockPos().relative(hit.getDirection())), 10, Kind.PLACE, sp.getUUID());
                else if (!player.getItemInHand(hand).isEmpty() && !(player.getItemInHand(hand).getItem() instanceof BlockItem))
                    emit(sl, sp.position(), 6, Kind.USE, sp.getUUID());
            }
            return InteractionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp && !sp.isSpectator() && !player.getItemInHand(hand).isEmpty())
                emit(sl, sp.position(), 6, Kind.USE, sp.getUUID());
            return net.minecraft.world.InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (level instanceof ServerLevel sl && !player.isSpectator()) emit(sl, Vec3.atCenterOf(pos), 16, Kind.BREAK, player.getUUID());
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof ServerPlayer sp && !blocked && taken > 0 && sp.level() instanceof ServerLevel sl)
                emit(sl, sp.position(), 12, Kind.HURT, sp.getUUID());
        });
    }

    /** Footsteps, jumps and landings, from how the player moves (the server has no step event for them). */
    private static void tickPlayers(ServerLevel level) {
        long now = level.getGameTime();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            double[] last = LAST_POS.computeIfAbsent(p.getUUID(), k -> new double[]{p.getX(), p.getY(), p.getZ(), 0, 0});
            double dx = p.getX() - last[0], dz = p.getZ() - last[2], dy = p.getY() - last[1];
            double h = Math.sqrt(dx * dx + dz * dz);
            boolean ground = p.onGround();
            boolean wasGround = last[4] > 0.5;
            last[0] = p.getX(); last[1] = p.getY(); last[2] = p.getZ(); last[4] = ground ? 1 : 0;
            if (wasGround && !ground && dy > 0.2) emit(level, p.position(), 10, Kind.JUMP, p.getUUID());
            else if (!wasGround && ground && p.fallDistance <= 0.01 && last[3] < now - 3) emit(level, p.position(), p.getDeltaMovement().y < -0.5 ? 12 : 10, Kind.LAND, p.getUUID());
            if (ground && h > 0.05 && now % 8 == 0) {                         // a step about every 8 ticks while moving
                double loud;
                Kind kind = Kind.WALK;
                if (p.isShiftKeyDown()) loud = 0.5 + h * 2;                    // sneaking: almost nothing
                else if (p.isSprinting()) { loud = 16; kind = Kind.SPRINT; }
                else loud = 8;
                BlockState under = level.getBlockState(p.blockPosition().below());
                String floor = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(under.getBlock()).getPath();
                if (floor.contains("carpet") || floor.contains("wool") || floor.contains("moss")) loud *= 0.6;          // carpet is quiet
                else if (floor.contains("tile") || floor.contains("concrete") || floor.contains("stone") || floor.contains("metal") || floor.contains("plank")) loud *= 1.25;   // hard floors are loud
                if (p.isInWater()) loud = Math.max(loud, 10) * 1.3;                // wading is loud
                if (loud > 0.5) emit(level, p.position(), loud, kind, p.getUUID());
            } else if (!ground && p.isInWater() && h > 0.05 && now % 8 == 0) emit(level, p.position(), 12, Kind.WALK, p.getUUID());
            if (p.isUsingItem() && p.getUseItem().has(net.minecraft.core.component.DataComponents.FOOD) && now % 10 == 0)
                emit(level, p.position(), 4, Kind.EAT, p.getUUID());
        }
    }
}
