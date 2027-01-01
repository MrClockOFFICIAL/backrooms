package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.LevelSounds;
import net.lal.backrooms.studio.StudioMaze.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The Loading Dock's shutters. Most don't move; some go up on bricks; and one in twelve goes up on a bay just like the others, except that whoever turns round in it is in a
 * different Loading Dock, a long way off [ANSWER 23 Dec: "A hidden teleport"]. Nothing says so, and going back in does not take you back.
 */
public final class StudioDock {
    private StudioDock() {}

    /** A bay as it is in the world: the middle of its floor, a step out from the back wall. */
    record There(StudioRender R, StudioRender.Bay bay) {
        BlockPos mid() {
            return StudioRegions.world(R, new BlockPos(bay.x(), 1, bay.z()));
        }
    }

    private static final Map<BlockPos, There> LEADS = new HashMap<>();
    private static final Set<BlockPos> READY = new java.util.HashSet<>();
    /** Who is standing in a bay: it takes nobody twice until they have been out of it. */
    private static final Map<UUID, BlockPos> INSIDE = new HashMap<>();
    /** Test hook. */
    public static volatile int gone;

    static void clear() {
        LEADS.clear();
        READY.clear();
        INSIDE.clear();
    }

    private static There bay(ServerLevel L, BlockPos at, double reach) {
        StudioRender.Room q = StudioRegions.room(L, at);
        StudioRender R = StudioRegions.at(L, at);
        if (R.bays.isEmpty() || q != null && q.s.kind != Kind.DOCK) return null;
        There best = null;
        double bd = reach * reach;
        for (StudioRender.Bay b : R.bays) {
            There t = new There(R, b);
            double d = t.mid().distSqr(new BlockPos(at.getX(), t.mid().getY(), at.getZ()));
            if (d <= bd) { bd = d; best = t; }
        }
        return best;
    }

    /** Somebody tries a shutter. */
    static void use(ServerLevel L, BlockPos first, Direction f) {
        There t = bay(L, first, 3.5);
        if (t == null || t.bay.what() == 0 || !Studio.in(L, first.getY())) {
            L.playSound(null, first.relative(f.getClockWise()).above(), LevelSounds.STUDIO_SHUTTER_STUCK, SoundSource.BLOCKS, 0.9f, 0.95f + L.getRandom().nextFloat() * 0.1f);
            return;
        }
        open(L, t);
        L.playSound(null, first.relative(f.getClockWise()).above(), LevelSounds.STUDIO_SHUTTER, SoundSource.BLOCKS, 1.2f, 1);
        if (t.bay.what() == 2) lead(L, t);
    }

    /** Up: the box over the opening is all that is left of it. */
    static void open(ServerLevel L, There t) {
        Direction f = t.bay.f(), u = f.getClockWise();
        BlockPos first = t.mid().relative(f, 2).relative(u, -1);
        if (!L.getBlockState(first).is(StudioProps.get("shutter"))) return;
        for (int k = 0; k < 9; k++) L.setBlock(first.offset(StudioProps.offset(StudioProps.spec("shutter").parts().get(k), f)), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        for (int k = 0; k < 3; k++) L.setBlock(first.above(2).offset(StudioProps.offset(StudioProps.spec("shutter_up").parts().get(k), f)), StudioProps.state("shutter_up", f, k), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Where a bay comes out: always the same one for it, in another dock of the same level two to six regions off. Null if there is none. */
    static There lead(ServerLevel L, There t) {
        There was = LEADS.get(t.mid());
        if (was != null || LEADS.containsKey(t.mid())) return was;
        int level = t.R.level, rx = t.R.maze.rx, rz = t.R.maze.rz, every = StudioConfig.get().loadingDocks;
        List<int[]> far = new ArrayList<>();
        for (int a = -6; a <= 6; a++) for (int b = -6; b <= 6; b++)
            if (Math.max(Math.abs(a), Math.abs(b)) >= 2 && StudioMaze.dock(StudioLevels.seed(L, level), rx + a, rz + b, every)) far.add(new int[]{rx + a, rz + b});
        java.util.Random r = new java.util.Random(L.getSeed() ^ t.mid().asLong() * 0x9E3779B97F4A7C15L);
        java.util.Collections.shuffle(far, r);
        There to = null;
        for (int[] c : far.subList(0, Math.min(8, far.size()))) {                          // (ground planned before there were docks has none, wherever one might have been)
            StudioRender R = StudioRegions.region(L, level, c[0], c[1]);
            List<StudioRender.Bay> can = R.bays.stream().filter(b -> b.what() != 1).toList();
            if (can.isEmpty()) continue;
            to = new There(R, can.get(r.nextInt(can.size())));
            break;
        }
        LEADS.put(t.mid(), to);
        return to;
    }

    static void tick(ServerLevel L) {
        for (ServerPlayer p : L.players()) {
            if (!Studio.in(L, p.getY()) || Math.abs(p.getX()) > 100_000 || p.isSpectator()) continue;
            BlockPos in = INSIDE.get(p.getUUID());
            if (in == null && p.tickCount % 2 != 0) continue;
            There t = bay(L, p.blockPosition(), 9);
            if (in != null && (t == null || !in.equals(t.mid()) || depth(t, p) > 3)) { INSIDE.remove(p.getUUID()); in = null; }
            if (t == null || t.bay.what() != 2 || L.getBlockState(t.mid().relative(t.bay.f(), 2)).is(StudioProps.get("shutter"))) continue;
            There to = lead(L, t);
            if (to == null) continue;
            if (!READY.contains(to.mid()) || p.tickCount % 40 == 0) {                          // it is made while they are still outside
                if (!Ahead.ready(L, Ahead.Area.around(to.mid().getX(), to.mid().getZ(), 40))) continue;
                Studio.ensureAround(L, t.R.level, to.mid().getX(), to.mid().getZ(), 1);
                open(L, to);
                READY.add(to.mid());
            }
            if (in != null || depth(t, p) > 1.15) continue;
            go(L, p, t, to);
        }
    }

    /** How far out from the middle of a bay's inside somebody is, towards its opening (it opens at 1.5 to 2.5). Big if they are not before it at all. */
    private static double depth(There t, ServerPlayer p) {
        Direction f = t.bay.f(), u = f.getClockWise();
        double x = p.getX() - t.mid().getX() - 0.5, z = p.getZ() - t.mid().getZ() - 0.5, along = x * u.getStepX() + z * u.getStepZ();
        return Math.abs(along) > 1.6 ? 99 : x * f.getStepX() + z * f.getStepZ();
    }

    /** To the same place in the other bay, looking the same way in it, still moving. */
    private static void go(ServerLevel L, ServerPlayer p, There a, There b) {
        Direction f = a.bay.f(), u = f.getClockWise(), g = b.bay.f(), v = g.getClockWise();
        double x = p.getX() - a.mid().getX() - 0.5, z = p.getZ() - a.mid().getZ() - 0.5, out = x * f.getStepX() + z * f.getStepZ(), along = x * u.getStepX() + z * u.getStepZ();
        INSIDE.put(p.getUUID(), b.mid());
        gone++;
        p.teleportTo(L, b.mid().getX() + 0.5 + g.getStepX() * out + v.getStepX() * along, b.mid().getY() + p.getY() - a.mid().getY(), b.mid().getZ() + 0.5 + g.getStepZ() * out + v.getStepZ() * along,    // [links: stays in the level]
                EnumSet.of(Relative.DELTA_X, Relative.DELTA_Y, Relative.DELTA_Z, Relative.ROTATE_DELTA), p.getYRot() + g.toYRot() - f.toYRot(), p.getXRot(), false);
    }
}
