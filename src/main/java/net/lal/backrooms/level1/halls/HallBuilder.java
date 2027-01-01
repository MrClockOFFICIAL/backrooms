package net.lal.backrooms.level1.halls;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.Level1Builder;
import net.lal.backrooms.pipes.PipeArea;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Puts the Halls into the world, a cell at a time: {@link Region}s are worked out beforehand on other threads, and then only have to be set down. */
public final class HallBuilder {
    private static final int KEEP = 12, FLAGS = Block.UPDATE_CLIENTS;
    private final Level1Builder b;
    private final ServerLevel level;
    private final Map<Long, CompletableFuture<Region>> regions = new LinkedHashMap<>(16, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, CompletableFuture<Region>> e) { return size() > KEEP; }
    };

    public final PassageBuilder passages;
    public final Bases bases;

    public HallBuilder(Level1Builder b) { this.b = b; level = b.level(); passages = new PassageBuilder(this, level, b.seed()); bases = new Bases(b, (i, j) -> old(i, j) ? 1 : 0); }

    /** The way into the Corridors a place is part of (in either of the two places it's in), or null. */
    public Ways.Way way(BlockPos p) {
        Region g = ready(Math.floorDiv(p.getX(), Halls.CELL), Math.floorDiv(p.getZ(), Halls.CELL));
        if (g != null) for (Ways.Way w : g.ways) if (w.has(p.getX(), p.getZ())) { int up = p.getY() - (Passages.in(p.getY()) ? Passages.y(w.storey()) : w.hall()); if (up >= 0 && up < 3) return w; }
        return null;
    }


    /** Whoever works the plans out. Not the game's own workers: while there's a lot to draw they can all be busy at it, and the server would stand waiting for them. */
    static final java.util.concurrent.Executor WORK = java.util.concurrent.Executors.newFixedThreadPool(Math.clamp(Runtime.getRuntime().availableProcessors() - 1, 2, 4), r -> {
        java.lang.Thread t = new java.lang.Thread(r, "Parking Lot plans");
        t.setDaemon(true);
        t.setPriority(java.lang.Thread.NORM_PRIORITY - 1);
        return t;
    });

    private static long key(int ri, int rj) { return (long) ri << 32 | rj & 0xffffffffL; }

    /** Whether a cell was built before there were any Halls. */
    private boolean old(int i, int j) { Level1.Data d = Level1.Data.get(level); return d.hasCell(i, j) && !d.isHall(i, j); }

    /** All a region is worked out from. On the server's thread. */
    public Region.Spec spec(int ri, int rj) {
        int x = ri * Halls.SIZE, z = rj * Halls.SIZE;
        List<Boolean> old = new ArrayList<>();
        for (int j = -1; j <= 3; j++) for (int i = -1; i <= 3; i++) old.add(old(ri * 3 + i, rj * 3 + j));
        List<Halls.Sector> cells = new ArrayList<>();
        for (int q = 0; q < 9; q++) { int a = x + q % 3 * Halls.CELL, c = z + q / 3 * Halls.CELL; cells.add(b.gild(x, z) ? Halls.Sector.GILD : b.gothic(x, z) ? Halls.Sector.GOTHIC : b.garden(a, c) ? Halls.Sector.GARDEN : b.ouroboros(a, c) ? Halls.Sector.OUROBOROS : b.fabled(a, c) ? Halls.Sector.FABLED : Halls.Sector.AQUILA); }
        var t = b.pipes(ri, rj) ? PipeArea.spot(level.getSeed(), ri, rj) : null;
        return new Region.Spec(b.seed(), ri, rj, b.gild(x, z) ? Halls.Sector.GILD : b.gothic(x, z) ? Halls.Sector.GOTHIC : Halls.Sector.AQUILA, old,
                t == null ? List.of() : List.of(t.x0() - 2 + t.dx(), t.z0() - 2 + t.dz(), t.x1() + 2 + t.dx(), t.z1() + 2 + t.dz(), t.floor()), b.gild(x - 1, z), b.gild(x, z - 1), cells, bases.near(ri, rj));
    }

    private CompletableFuture<Region> ask(int ri, int rj) {
        return regions.computeIfAbsent(key(ri, rj), k -> {
            var s = spec(ri, rj);
            return CompletableFuture.supplyAsync(() -> {
                Region g = new Region(s);                                                                      // (it closes and joins up what it can itself)
                Check seen = new Check(g);
                if (!seen.wrong.isEmpty()) net.lal.backrooms.BackroomsMod.LOGGER.warn("The Parking Lot, region {}, {}: {}", s.ri(), s.rj(), seen.wrong);
                return g;
            }, WORK);
        });
    }

    /** The region a cell is in, if it has been worked out; if not, that's begun. */
    public Region ready(int i, int j) { var f = ask(Math.floorDiv(i, 3), Math.floorDiv(j, 3)); return f.isDone() ? f.join() : null; }
    /** The same, waiting for it. */
    CompletableFuture<Region> plan(int ri, int rj) { return ask(ri, rj); }
    public Region region(int i, int j) { return ask(Math.floorDiv(i, 3), Math.floorDiv(j, 3)).join(); }

    /** The jobs that set a cell down, none of them long. */
    public void jobs(int i, int j, java.util.function.Consumer<Runnable> add) {
        Region g = region(i, j);
        int x0 = i * Halls.CELL, z0 = j * Halls.CELL;
        for (int cx = 0; cx < 3; cx++) for (int cz = 0; cz < 3; cz++) for (int f = 0; f <= Halls.FLOORS; f++) {
            int xa = x0 + cx * 16, za = z0 + cz * 16, ya = Halls.Y0 + f * Halls.STOREY, yb = Math.min(ya + Halls.STOREY, Halls.Y0 + Halls.HIGH);
            add.accept(() -> {
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                for (int y = ya; y < yb; y++) for (int z = za; z < za + 16; z++) for (int x = xa; x < xa + 16; x++) {
                    BlockState s = g.get(x, y, z);
                    if (!s.isAir()) level.setBlock(p.set(x, y, z), s, FLAGS);
                }
            });
        }
        for (Region.Late l : g.late) if (Math.floorDiv(l.at().getX(), Halls.CELL) == i && Math.floorDiv(l.at().getZ(), Halls.CELL) == j) add.accept(() -> b.car(l.at(), l.facing(), l.kind()));
        for (int side = 0; side < 4; side++) {
            Direction d = Direction.from2DDataValue(side);
            if (old(i + d.getStepX(), j + d.getStepZ())) add.accept(() -> meet(i, j, d));
        }
        add.accept(() -> b.marks(g, i, j));
    }

    private boolean clear(int x, int y, int z) { return Halls.tall(level.getBlockState(new BlockPos(x, y, z))) <= .5 && Halls.tall(level.getBlockState(new BlockPos(x, y + 1, z))) == 0 && Halls.tall(level.getBlockState(new BlockPos(x, y + 2, z))) == 0
            && Halls.tall(level.getBlockState(new BlockPos(x, y - 1, z))) >= 1; }

    /** Ways through to ground that was there before: up to three a side on each of the old floors, where both sides are clear. */
    private void meet(int i, int j, Direction d) {
        int x0 = i * Halls.CELL, z0 = j * Halls.CELL, e = Halls.CELL - 1;
        boolean alongZ = d.getAxis() == Direction.Axis.X;
        int at = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? e : 0;
        for (int f = 0; f < Level1Builder.FLOORS; f++) {
            int y = Halls.floorY(f), n = 0;
            for (int q = 2; q < e - 3 && n < 3; q++) {
                boolean ok = true;
                for (int k = 0; k < 3 && ok; k++) {
                    int x = alongZ ? x0 + at : x0 + q + k, z = alongZ ? z0 + q + k : z0 + at;
                    ok = Halls.isWall(level.getBlockState(new BlockPos(x, y, z)));
                    for (int far = 1; far <= 2 && ok; far++) ok = clear(x + far * d.getStepX(), y, z + far * d.getStepZ()) && clear(x - far * d.getStepX(), y, z - far * d.getStepZ());
                }
                if (!ok) continue;
                for (int k = 0; k < 3; k++) for (int up = 0; up < 3; up++) level.setBlock(new BlockPos(alongZ ? x0 + at : x0 + q + k, y + up, alongZ ? z0 + q + k : z0 + at), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), FLAGS);
                n++;
                q += 14;
            }
        }
    }

    /** In front of the doors into the Corridors in the nearest region that has any (or none, if there's none for a long way). */
    public List<BlockPos> doors(BlockPos at) {
        int ri = Math.floorDiv(at.getX(), Halls.SIZE), rj = Math.floorDiv(at.getZ(), Halls.SIZE);
        List<BlockPos> out = new ArrayList<>();
        for (int q = 0; q <= 4 && out.isEmpty(); q++) for (int i = ri - q; i <= ri + q; i++) for (int j = rj - q; j <= rj + q; j++)
            if (Math.max(Math.abs(i - ri), Math.abs(j - rj)) == q) for (Ways.Way w : region(i * 3, j * 3).ways) out.add(w.front());
        return out;
    }

    /** In front of the lifts of the nearest region that has any, on the floor nearest to a place that they stop at. */
    public List<BlockPos> lifts(BlockPos at) {
        int ri = Math.floorDiv(at.getX(), Halls.SIZE), rj = Math.floorDiv(at.getZ(), Halls.SIZE), f = Math.clamp(Halls.floorOf(at.getY() + .5), Halls.LOW, Halls.TOP);
        List<BlockPos> out = new ArrayList<>();
        for (int q = 0; q <= 4 && out.isEmpty(); q++) for (int i = ri - q; i <= ri + q; i++) for (int j = rj - q; j <= rj + q; j++) if (Math.max(Math.abs(i - ri), Math.abs(j - rj)) == q) {
            var m = region(i * 3, j * 3).marks;
            for (BlockPos p : m.getOrDefault("lift", List.of())) out.add(new BlockPos(p.getX(), Halls.floorY(f), p.getZ() + 4));
            for (BlockPos p : m.getOrDefault("tall lift", List.of())) out.add(new BlockPos(p.getX(), Halls.floorY(f - Math.floorMod(f - Halls.LOW, 2)), p.getZ() + 4));
        }
        return out;
    }

    /** Every cloth tied up by a settlement not too far from a place. */
    public List<BlockPos> cloths(BlockPos at) {
        List<BlockPos> out = new ArrayList<>();
        for (int g = 0; g < 3; g++) {
            Bases.Base a = bases.nearest(g, at.getX(), at.getZ());
            if (a != null && a.far(at.getX(), at.getZ()) < 3000) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) out.addAll(region((a.ri() + i) * 3, (a.rj() + j) * 3).marks.getOrDefault("cloth " + g, List.of()));
        }
        return out;
    }

    /** Goes over every region so near a place, off to one side; then says how many cells there were, and what's wrong with them. */
    public CompletableFuture<List<String>> validate(BlockPos at, int blocks) {
        int ri = Math.floorDiv(at.getX(), Halls.SIZE), rj = Math.floorDiv(at.getZ(), Halls.SIZE), r = Math.ceilDiv(blocks, Halls.SIZE);
        List<CompletableFuture<List<String>>> all = new ArrayList<>();
        for (int i = ri - r; i <= ri + r; i++) for (int j = rj - r; j <= rj + r; j++) all.add(ask(i, j).thenApplyAsync(g -> new Check(g).wrong, WORK));
        return CompletableFuture.allOf(all.toArray(CompletableFuture[]::new)).thenApply(v -> {
            List<String> out = new ArrayList<>();
            out.add(all.size() * 9 + " cells looked over, on " + Halls.FLOORS + " floors");
            for (var f : all) out.addAll(f.join());
            return out;
        });
    }

    /** The nearest place made after a picture (01 to 12, nav) to a region: where it's seen from, or null if there's none for a long way. */
    public Region.Shot picture(String name, int ri, int rj) {
        for (int q = 0; q <= 12; q++) for (int i = ri - q; i <= ri + q; i++) for (int j = rj - q; j <= rj + q; j++) {
            if (Math.max(Math.abs(i - ri), Math.abs(j - rj)) != q || !(Pieces.OF.containsKey(name) ? has(i, j, Pieces.OF.get(name)) : Pieces.may(b.seed(), i, j, name))) continue;
            for (Region.Shot s : region(i * 3, j * 3).shots) if (s.of().equals(name)) return s;
        }
        return null;
    }

    /** Whether a region is one of a sector's, or has a cell of it. */
    private boolean has(int ri, int rj, Halls.Sector of) {
        for (int q = 0; q < 9; q++) {
            int x = (ri * 3 + q % 3) * Halls.CELL, z = (rj * 3 + q / 3) * Halls.CELL;
            if (switch (of) { case GILD -> b.gild(x, z); case GOTHIC -> b.gothic(x, z); case OUROBOROS -> b.ouroboros(x, z); case FABLED -> b.fabled(x, z); case GARDEN -> b.garden(x, z); default -> false; }) return true;
        }
        return false;
    }

    /** Whether this is one of the Halls' lights. */
    public static boolean isLamp(BlockState s) { return s.is(HallBlocks.UPRIGHT_TUBE) || s.is(HallBlocks.BATTEN) || s.is(HallBlocks.PANEL) || s.is(net.lal.backrooms.level1.Level1Blocks.STRING_LIGHT) || s.is(HallBlocks.BULKHEAD); }

    /** A settlement's own lights: they run off its generator, and nothing that happens to the others happens to them. */
    private static boolean kept(Region g, BlockPos p) { for (Bases.Base a : g.spec.near()) if (a.has(p.getX(), p.getY(), p.getZ(), 1)) return true; return false; }

    /** The lights that should be on within so many blocks (each way) of a place, on all floors. */
    public List<BlockPos> lamps(BlockPos at, int r) {
        List<BlockPos> out = new ArrayList<>();
        int C = Halls.CELL;
        for (int ri = Math.floorDiv(at.getX() - r, C * 3); ri <= Math.floorDiv(at.getX() + r, C * 3); ri++) for (int rj = Math.floorDiv(at.getZ() - r, C * 3); rj <= Math.floorDiv(at.getZ() + r, C * 3); rj++) {
            Region g = ready(ri * 3, rj * 3);
            if (g != null) for (BlockPos p : g.lamps) if (Math.abs(p.getX() - at.getX()) <= r && Math.abs(p.getZ() - at.getZ()) <= r && !kept(g, p)) out.add(p);
        }
        return out;
    }

    /** The way in to the nearest stairwell, on a floor. */
    public BlockPos stairs(BlockPos near, int f) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        int ci = Level1Builder.cellOf(near.getX()), cj = Level1Builder.cellOf(near.getZ());
        List<BlockPos> l = region(ci, cj).marks.getOrDefault("stairs", List.of());
        for (BlockPos p : l) if (p.getY() == Halls.floorY(f) && p.distSqr(near) < bd) { bd = p.distSqr(near); best = p; }
        return best;
    }
}
