package net.lal.backrooms.clock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Small wrongnesses in an ordinary town [ANSWER 9 Dec]: every house light on at once, streetlights burning by day, bells ringing far off,
 * houses that have changed since you last looked, and roads that lead somewhere unexpected. Rare: at most one every five minutes per player.
 */
public final class ClockAnomalies {
    public static final int LIGHTS = 0, LAMPS = 1, BELLS = 2, HOUSES = 3, ROADS = 4;
    public static final int COOLDOWN = 6000, CHANCE = 10;
    private static final Map<UUID, Long> next = new HashMap<>();
    private static final Map<UUID, int[]> lastCell = new HashMap<>();
    private record Glow(BlockPos pos, long until) {}
    private static final List<Glow> glows = new ArrayList<>();
    /** 1: the next check always fires this anomaly (tests); -1 none. */
    public static volatile int forced = -1;

    private ClockAnomalies() {}

    public static void tick(ServerLevel L) {
        long now = L.getGameTime();
        if (!glows.isEmpty()) glows.removeIf(g -> { if (now < g.until) return false; if (L.getBlockState(g.pos).is(Blocks.LIGHT)) L.setBlock(g.pos, Blocks.AIR.defaultBlockState(), 3); return true; });
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            roads(L, p, now);
            if (now % 200 != 11) continue;
            if (forced < 0 && (now < next.getOrDefault(p.getUUID(), 0L) || L.getRandom().nextInt(CHANCE) != 0)) continue;
            int type = forced >= 0 ? forced : L.getRandom().nextInt(4);                    // roads happen on their own, when you cross a block
            forced = -1;
            next.put(p.getUUID(), now + COOLDOWN);
            fire(L, p, type, now);
        }
    }

    public static void fire(ServerLevel L, ServerPlayer p, int type, long now) {
        SuburbData d = SuburbData.get(L);
        switch (type) {
            case LIGHTS -> {                                                                   // every house within 70 blocks, lit at once
                for (var h : d.near("home", p.blockPosition(), 70)) {
                    BlockPos at = h.pos().above(2);
                    if (L.getBlockState(at).isAir()) { L.setBlock(at, Blocks.LIGHT.defaultBlockState(), 3); glows.add(new Glow(at, now + 1200)); }
                }
            }
            case LAMPS -> ClockNight.anomalyLampsUntil = now + 2400;
            case BELLS -> {
                Random r = new Random(now);
                for (int k = 0; k < 5; k++) {
                    double a = r.nextDouble() * Math.PI * 2, dist = 70 + r.nextInt(50);
                    ClockAudio.schedule(now + 30 + k * 70L, p.blockPosition().offset((int) (Math.cos(a) * dist), 0, (int) (Math.sin(a) * dist)), ClockAudio.BELL_FAR, 4f);
                }
            }
            case HOUSES -> {                                                                   // doors of houses out of sight change colour
                Block[] doors = {Blocks.DARK_OAK_DOOR, Blocks.BIRCH_DOOR, Blocks.CRIMSON_DOOR, Blocks.JUNGLE_DOOR, Blocks.ACACIA_DOOR};
                Random r = new Random(now);
                for (var h : d.near("home", p.blockPosition(), 220)) {
                    if (h.pos().distSqr(p.blockPosition()) < 90 * 90 || r.nextInt(3) != 0) continue;
                    swapDoor(L, h.pos(), doors[r.nextInt(doors.length)]);
                }
            }
            default -> {}
        }
    }

    private static void swapDoor(ServerLevel L, BlockPos home, Block to) {
        if (!L.hasChunkAt(home)) return;
        for (BlockPos q : BlockPos.betweenClosed(home.offset(-5, -1, -5), home.offset(5, 2, 5))) {
            BlockState s = L.getBlockState(q);
            if (!(s.getBlock() instanceof DoorBlock) || s.is(Blocks.IRON_DOOR)) continue;
            BlockState n = to.defaultBlockState();
            for (var prop : s.getProperties()) if (n.hasProperty(prop)) n = copy(n, s, prop);
            L.setBlock(q.immutable(), n, 3);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState copy(BlockState to, BlockState from, net.minecraft.world.level.block.state.properties.Property p) {
        return to.setValue(p, from.getValue(p));
    }

    /** Roads that lead somewhere unexpected: crossing into a new block of the town, now and then, you come out of it in a different one. */
    private static void roads(ServerLevel L, ServerPlayer p, long now) {
        int ci = Suburb.cellOf(p.getX()), cj = Suburb.cellOf(p.getZ());
        int[] last = lastCell.put(p.getUUID(), new int[]{ci, cj});
        if (last == null || (last[0] == ci && last[1] == cj) || p.getY() < Suburb.GROUND - 2) return;
        boolean force = forced == ROADS;
        if (!force && (now < next.getOrDefault(p.getUUID(), 0L) || L.getRandom().nextInt(30) != 0)) return;
        SuburbData d = SuburbData.get(L);
        int[][] offs = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}};
        int[] o = offs[L.getRandom().nextInt(offs.length)];
        int ni = ci + o[0], nj = cj + o[1];
        if (!d.has(ni, nj) || (Suburb.kind(L.getSeed(), ni, nj) == 4 || Suburb.kind(L.getSeed(), ni, nj) == 5)) return;
        forced = -1;
        next.put(p.getUUID(), now + COOLDOWN);
        p.teleportTo(L, p.getX() + o[0] * Suburb.CELL, p.getY(), p.getZ() + o[1] * Suburb.CELL, java.util.Set.of(), p.getYRot(), p.getXRot(), false);
        lastCell.put(p.getUUID(), new int[]{ni, nj});
    }
}
