package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.lal.backrooms.LevelSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Studio's working light switches. A room's lamps are the ones {@link StudioRender} says it has, so nothing has to be remembered: off, they are changed for dead panels,
 * and on, put back. In a carpet room a switch very rarely does something else.
 */
public final class StudioLights {
    private StudioLights() {}

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Back(ServerLevel L, StudioRender R, StudioRender.Room q, long at) {}

    /** Rooms whose lights are about to come back on by themselves. */
    private static final List<Back> BACK = new ArrayList<>();
    /** Test hook: what the next odd switch does (0 nothing, 1 the next room, 2 comes back), and make the next one odd. */
    public static volatile int odd = -1;

    /** A switch is flicked: the room it is in goes dark, or comes back. */
    public static void flick(ServerLevel L, BlockPos pos, BlockState s) {
        StudioRender.Room q = StudioRegions.room(L, pos);
        boolean on = !s.getValue(StudioProps.Switch.ON);
        L.playSound(null, pos, LevelSounds.STUDIO_SWITCH, SoundSource.BLOCKS, 0.6f, on ? 1.05f : 0.97f);
        if (q == null) {                                                                             // one somebody hung up themselves
            L.setBlock(pos, s.setValue(StudioProps.Switch.ON, on), Block.UPDATE_ALL);
            return;
        }
        StudioRender R = StudioRegions.at(L, pos);
        BACK.removeIf(b -> b.q == q);
        int every = StudioConfig.get().oddSwitch;
        if (q.s.kind == StudioMaze.Kind.CARPET && (odd >= 0 || every > 0 && L.getRandom().nextInt(every) == 0)) {
            int what = odd >= 0 ? odd : L.getRandom().nextInt(3);
            odd = -1;
            if (what == 0) {
                L.setBlock(pos, s.setValue(StudioProps.Switch.ON, on), Block.UPDATE_ALL);
                return;
            }
            StudioRender.Room next = what == 1 ? nearest(R, q) : null;
            if (next != null) {
                L.setBlock(pos, s.setValue(StudioProps.Switch.ON, on), Block.UPDATE_ALL);
                set(L, R, next, !lit(L, R, next));
                return;
            }
            if (!on) BACK.add(new Back(L, R, q, L.getGameTime() + 60 + L.getRandom().nextInt(100)));
        }
        set(L, R, q, on);
    }

    static StudioRender.Room nearest(StudioRender R, StudioRender.Room q) {
        StudioRender.Room best = null;
        double bd = 1e9;
        for (StudioRender.Room o : R.rooms) {
            if (o == q || o.s.kind == StudioMaze.Kind.LONG || o.s.kind == StudioMaze.Kind.ANTENNA) continue;
            double dx = Math.max(0, Math.max(o.x0 - q.x0 - q.w, q.x0 - o.x0 - o.w)), dz = Math.max(0, Math.max(o.z0 - q.z0 - q.d, q.z0 - o.z0 - o.d));
            if (Math.hypot(dx, dz) < bd) { bd = Math.hypot(dx, dz); best = o; }
        }
        return best;
    }

    private static boolean lamp(BlockState s) {
        return s.is(StudioBlocks.LIGHT) || s.is(StudioBlocks.LIGHT_DIM) || s.is(Blocks.LIGHT) && s.getValue(LightBlock.LEVEL) > 0;
    }

    private static BlockState off(BlockState lamp) {
        return lamp.is(Blocks.LIGHT) ? Blocks.AIR.defaultBlockState() : StudioBlocks.LIGHT_OFF.defaultBlockState();
    }

    /** Whether a room's lights are on (a room with no lamps of its own counts as lit). */
    public static boolean lit(ServerLevel L, StudioRender R, StudioRender.Room q) {
        for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) for (int y = q.base + q.h + 1; y > q.base; y--) {
            BlockState s = R.get(x, y, z);
            if (lamp(s) && R.room(x, z) == q) return L.getBlockState(StudioRegions.world(R, new BlockPos(x, y, z))).equals(s);
        }
        return R.level != StudioLevels.BOTTOM;                                                        // (down there it means they are all dead)
    }

    /** All of a room's lamps at once, and all its switches with them. */
    public static void set(ServerLevel L, StudioRender R, StudioRender.Room q, boolean on) {
        Studio.Data d = Studio.Data.get(L);
        for (int i = q.x0 >> 5; i <= q.x0 + q.w - 1 >> 5; i++) for (int j = q.z0 >> 5; j <= q.z0 + q.d - 1 >> 5; j++) {       // (a long hall can reach past what is built: or its far lamps would come up lit later)
            int ci = R.maze.rx * 4 + i, cj = R.maze.rz * 4 + j;
            if (!d.has(R.level, ci, cj)) Studio.ensure(L, R.level, ci, cj);
        }
        for (int x = q.x0; x < q.x0 + q.w; x++) for (int z = q.z0; z < q.z0 + q.d; z++) {
            if (R.room(x, z) != q) continue;
            for (int y = q.base + 1; y <= q.base + q.h + 1; y++) {
                BlockState s = R.get(x, y, z);
                if (!lamp(s)) continue;
                BlockPos p = StudioRegions.world(R, new BlockPos(x, y, z));
                BlockState is = L.getBlockState(p), was = on ? off(s) : s;
                if (is.equals(was)) L.setBlock(p, on ? s : off(s), FLAGS);
            }
        }
        for (StudioRender.Put p : R.puts) {
            if (p.room() != q.s.id || !p.name().equals("switch")) continue;
            BlockPos at = StudioRegions.world(R, new BlockPos(p.x(), p.y(), p.z()));
            BlockState s = L.getBlockState(at);
            if (s.is(StudioProps.SWITCH) && s.getValue(StudioProps.Switch.ON) != on) L.setBlock(at, s.setValue(StudioProps.Switch.ON, on), FLAGS);
        }
    }

    static void tick(ServerLevel L) {
        for (Iterator<Back> it = BACK.iterator(); it.hasNext(); ) {
            Back b = it.next();
            if (b.L != L || L.getGameTime() < b.at) continue;
            it.remove();
            set(L, b.R, b.q, true);
        }
    }

    static void clear() {
        BACK.clear();
        odd = -1;
    }
}
