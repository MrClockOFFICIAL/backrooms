package net.lal.backrooms.level1.halls;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.level1.Level1;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Puts the Corridors into the world: a cell when somebody comes near doors that lead to it, and the ones round about once they're in there. */
public final class PassageBuilder {
    /** How near a way in has to be before what's behind it is built. */
    private static final int NEAR = 28;
    private final HallBuilder halls;
    private final ServerLevel level;
    private final long seed;
    private final Map<Long, Passages> cells = new LinkedHashMap<>(16, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Passages> e) { return size() > 24; }
    };
    private final ArrayDeque<Runnable> work = new ArrayDeque<>();
    private long doing = Long.MIN_VALUE;

    PassageBuilder(HallBuilder halls, ServerLevel level, long seed) { this.halls = halls; this.level = level; this.seed = seed; }

    private static long key(int i, int j) { return (long) i << 32 | j & 0xffffffffL; }

    public Passages cell(int i, int j) { return cells.computeIfAbsent(key(i, j), k -> new Passages(seed, i, j, ways(halls.region(i, j), i, j))); }

    /** A region's ways in that are in one of its cells. */
    public static List<Ways.Way> ways(Region g, int i, int j) { return g.ways.stream().filter(w -> Math.floorDiv(w.x(), Halls.CELL) == i && Math.floorDiv(w.z(), Halls.CELL) == j).toList(); }

    private void begin(int i, int j) {
        Passages p = cell(i, j);
        doing = key(i, j);
        for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) {
            int xa = p.x0 + a * 16, za = p.z0 + b * 16;
            work.add(() -> {
                BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
                for (int y = Passages.LOW; y < Passages.LOW + Passages.HIGH; y++) for (int z = za; z < za + 16; z++) for (int x = xa; x < xa + 16; x++) {
                    BlockState s = p.get(x, y, z);
                    if (s != null && !s.isAir()) level.setBlock(q.set(x, y, z), s, Block.UPDATE_CLIENTS);
                }
            });
        }
        work.add(() -> { Level1.Data.get(level).addPassage(i, j); doing = Long.MIN_VALUE; });
    }

    /** Has a cell there now, whatever it takes. */
    public void now(int i, int j) {
        if (Level1.Data.get(level).hasPassage(i, j)) return;
        if (doing != key(i, j)) { while (!work.isEmpty()) work.poll().run(); begin(i, j); }
        while (!work.isEmpty()) work.poll().run();
    }

    public void tick() {
        if (work.isEmpty() && level.getGameTime() % 5 == 0) next();
        long until = System.nanoTime() + 4_000_000L;
        while (!work.isEmpty() && System.nanoTime() < until) work.poll().run();
    }

    private void next() {
        Level1.Data d = Level1.Data.get(level);
        for (ServerPlayer p : level.players()) {
            int ci = Math.floorDiv(p.getBlockX(), Halls.CELL), cj = Math.floorDiv(p.getBlockZ(), Halls.CELL);
            for (int q = 0; q < 9; q++) {
                int i = ci + (q == 0 ? 0 : (q - 1 + (q > 4 ? 1 : 0)) % 3 - 1), j = cj + (q == 0 ? 0 : (q - 1 + (q > 4 ? 1 : 0)) / 3 - 1);
                if (d.hasPassage(i, j) || halls.ready(i, j) == null || !Ahead.ready(level, Ahead.Area.cell(i, j, Halls.CELL))) continue;
                if (!Passages.in(p.getY()) && ways(halls.ready(i, j), i, j).stream().noneMatch(w -> w.front().distSqr(p.blockPosition()) < NEAR * NEAR)) continue;
                begin(i, j);
                return;
            }
        }
    }

    /** The nearest thing of a kind in the Corridors to a cell: one of their pictures or rooms, and where it's seen from. */
    public Region.Shot picture(String name, int ci, int cj) {
        for (int q = 0; q <= 14; q++) for (int i = ci - q; i <= ci + q; i++) for (int j = cj - q; j <= cj + q; j++)
            if (Math.max(Math.abs(i - ci), Math.abs(j - cj)) == q) for (Region.Shot s : cell(i, j).shots) if (s.of().equals(name)) return s;
        return null;
    }
}
