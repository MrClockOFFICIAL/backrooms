package net.lal.backrooms.panel.map;

import java.util.List;

import net.minecraft.server.level.ServerLevel;

/** For levels whose every chunk comes straight out of the seed: the map asks the chunk's own builder what it would put there, and cuts through it at each floor's height. */
public abstract class SliceMap extends PlanMap {
    /** The world's lowest block, for looking down from above. */
    private volatile int low;
    private volatile List<Floor> all = List.of();

    protected SliceMap(String word) { super(word); }

    /** What a chunk would be made of, by where things are in it. Only looked at until this thread asks for the next. */
    protected abstract Blocks chunk(long seed, int cx, int cz);

    @Override protected int unit() { return 16; }
    @Override public int piece() { return 64; }
    @Override public boolean bare() { return false; }

    /** Four chunks by four, a chunk a tick. */
    @Override
    public java.util.function.BooleanSupplier rebuild(ServerLevel L, int floor, int x, int z) {
        int cx = Math.floorDiv(x, 64) * 4, cz = Math.floorDiv(z, 64) * 4;
        int[] n = {0};
        if (L.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) return null;
        long seed = L.getSeed();
        return () -> {
            int i = cx + n[0] % 4, j = cz + n[0] / 4;
            if (L.getChunkSource().getChunkNow(i, j) != null) {
                Blocks b = chunk(seed, i, j);
                net.minecraft.core.BlockPos.MutableBlockPos p = new net.minecraft.core.BlockPos.MutableBlockPos();
                for (int a = 0; a < 16; a++) for (int c = 0; c < 16; c++) for (int y = L.getMinY(); y <= L.getMaxY(); y++) {
                    var s = b.at(a, y, c);
                    if (L.getBlockState(p.set(i * 16 + a, y, j * 16 + c)) != s) L.setBlock(p, s, net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
                }
            }
            return ++n[0] >= 16;
        };
    }

    /** Some of a level's floors aren't over one another: a chunk needs cutting only at those that go through it. */
    protected boolean on(Floor f, int cx, int cz) { return f.at() == null || Math.abs(cx * 16 - f.at()[0]) < 2048 && Math.abs(cz * 16 - f.at()[1]) < 4096; }

    @Override
    public List<Floor> floors(ServerLevel L) {
        low = L.getMinY();
        return all = super.floors(L);
    }

    @Override
    protected Cut cut(long seed, int floor, int i, int j, Object known) {
        List<Floor> all = this.all;
        Cut mine = null;
        Blocks b = chunk(seed, i, j);
        for (int k = 0; k < all.size(); k++) {
            Floor f = all.get(k);
            if (k != floor && !on(f, i, j)) continue;
            Cut c = new Cut(16, f.sky());
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                if (f.sky()) { c.colour[x * 16 + z] = above(b, x, z, f.y1(), f.y0(), low, c.top, x * 16 + z); c.what[x * 16 + z] = FLOOR; }
                else c.what[x * 16 + z] = sort(b, x, f.y0(), z);
            }
            if (k == floor) mine = c; else keep(seed, k, i, j, c);
        }
        return mine;
    }
}
