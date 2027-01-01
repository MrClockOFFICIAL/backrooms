package net.lal.backrooms.panel.map;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import net.lal.backrooms.Locator;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.api.PanelApi;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.LevelResource;

/**
 * What's really there, from chunks that have been made already: the ones in the game are looked at where they are, the others read from the world's files. None is ever
 * loaded or made for it.
 */
public final class Real {
    private Real() {}

    /** Chunks along the edge of one square of it, and blocks. */
    public static final int CHUNKS = 4, SIZE = CHUNKS * 16;

    static void init() {
        PanelApi.later("map.real", Rank.VIEWER, true, "The real blocks of a 64-block square of a level's floor, where there are any: level, floor, i, j. Colours, a column each; with {check}, red wherever it isn't what the plan says.", Real::tile);
        PanelApi.later("map.explored", Rank.VIEWER, true, "Which chunks of a 512-block square of a level have been made: level, i, j. A bit each.", Real::explored);
    }

    private static ServerLevel level(PanelApi.Caller w, CompoundTag a) {
        Locator.Lvl v = Locator.level(a.getStringOr("level", ""));
        ServerLevel L = v == null || v.secret() && !w.rank().secrets() ? null : w.server().getLevel(v.dim());
        if (L == null) throw new PanelApi.Refused("There's no map of that.");
        return L;
    }

    private static CompletableFuture<CompoundTag> tile(PanelApi.Caller w, CompoundTag a) {
        ServerLevel L = level(w, a);
        MapSource s = Maps.of(a.getStringOr("level", ""));
        int k = a.getIntOr("floor", 0), i = a.getIntOr("i", 0), j = a.getIntOr("j", 0);
        if (s == null || k < 0 || k >= s.floors(L).size() || Math.abs((long) i) > 460000 || Math.abs((long) j) > 460000) throw new PanelApi.Refused("There's no map of that.");
        MapSource.Floor f = s.floors(L).get(k);
        java.util.function.Supplier<MapSource.Check> want = a.getBooleanOr("check", false) ? s.check(L, k, i * SIZE, j * SIZE, SIZE, SIZE) : null;
        CompletableFuture<int[]> got = want == null ? read(L, f, i, j, null) : checked(L, f, i, j, want);
        return got.thenApply(c -> {
            CompoundTag d = new CompoundTag();
            if (c == null) return d;
            if (want != null) for (int n = 0; n < c.length; n++) if (c[n] != WRONG) c[n] = 0;
            d.putIntArray("c", c);
            return d;
        });
    }

    /** The world against the plan, once the plan's worked out: {@link #WRONG} where they differ, 1 where they don't, 0 where the plan can't say or nobody has been. */
    public static CompletableFuture<int[]> checked(ServerLevel L, MapSource.Floor f, int i, int j, java.util.function.Supplier<MapSource.Check> want) {
        return CompletableFuture.supplyAsync(want, Maps.pool).thenComposeAsync(c -> read(L, f, i, j, c), L.getServer());
    }

    /** A colour for every column (z first, then x), 0 where nobody has been; null if nobody has been anywhere in it. On the server's thread. */
    public static CompletableFuture<int[]> read(ServerLevel L, MapSource.Floor f, int i, int j, MapSource.Check want) {
        int[] out = new int[SIZE * SIZE];
        boolean[] any = new boolean[1];
        List<CompletableFuture<?>> l = new ArrayList<>();
        for (int a = 0; a < CHUNKS; a++) for (int b = 0; b < CHUNKS; b++) {
            int cx = i * CHUNKS + a, cz = j * CHUNKS + b, ox = a * 16, oz = b * 16;
            LevelChunk here = L.getChunkSource().getChunkNow(cx, cz);
            if (here != null) {
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                look((x, y, z) -> here.getBlockState(p.set(cx * 16 + x, y, cz * 16 + z)), f, L, out, ox, oz, cx * 16, cz * 16, want);
                any[0] = true;
                continue;
            }
            ChunkPos at = new ChunkPos(cx, cz);
            l.add(L.getChunkSource().chunkMap.read(at).thenAcceptAsync(o -> {
                if (o.isEmpty()) return;
                SerializableChunkData d = SerializableChunkData.parse(L, PalettedContainerFactory.create(L.registryAccess()), o.get());
                if (d == null || !d.chunkStatus().isOrAfter(net.minecraft.world.level.chunk.status.ChunkStatus.FULL)) return;
                Map<Integer, LevelChunkSection> s = new HashMap<>();
                for (var q : d.sectionData()) if (q.chunkSection() != null) s.put(q.y(), q.chunkSection());
                look((x, y, z) -> { LevelChunkSection q = s.get(y >> 4); return q == null ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : q.getBlockState(x, y & 15, z); }, f, L, out, ox, oz, cx * 16, cz * 16, want);
                synchronized (any) { any[0] = true; }
            }, Maps.pool));
        }
        return CompletableFuture.allOf(l.toArray(CompletableFuture[]::new)).thenApply(q -> any[0] ? out : null);
    }

    public static final int WRONG = 0xE0E5484D;

    private static void look(MapSource.Blocks b, MapSource.Floor f, ServerLevel L, int[] out, int ox, int oz, int wx, int wz, MapSource.Check want) {
        int lo = Math.max(L.getMinY(), f.y0() - 3);
        // some levels are solid until somebody comes near and their rooms are cut out of it: ground still as it was made isn't anything yet
        List<BlockState> raw = L.getChunkSource().getGenerator() instanceof net.minecraft.world.level.levelgen.FlatLevelSource q ? q.settings().getLayers() : List.of();
        int from = f.y0() - L.getMinY(), to = Math.min(raw.size(), f.y1() + 1 - L.getMinY());
        if (from < 0 || from >= to || raw.get(from) == null || raw.get(from).isAir()) to = from;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int c = 0, n = from;
            while (n < to && b.at(x, n + L.getMinY(), z) == raw.get(n)) n++;
            if (n > from && n == to) continue;
            if (want != null) {
                int q = want.at(wx + x, wz + z, b, x, z);
                if (q == 2) {                                                  // (nothing at all, from under the floor to the ceiling, isn't wrong: it isn't built yet)
                    q = 0;
                    for (int y = lo; y <= f.y1() && q == 0; y++) if (!b.at(x, y, z).isAir()) q = 2;
                }
                out[(oz + z) * SIZE + ox + x] = q == 2 ? WRONG : q;
                continue;
            }
            {
                boolean head = !f.sky() && solid(b.at(x, f.y0() + 2, z)) && solid(b.at(x, f.y0() + 1, z));
                for (int y = f.sky() ? f.y1() : f.y0() + 2; y >= (f.sky() ? L.getMinY() : lo); y--) {
                    BlockState s = b.at(x, y, z);
                    if (s.isAir()) continue;
                    MapColor m = s.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                    if (m == MapColor.NONE) continue;
                    c = Canvas.shade(0xFF000000 | m.col, head ? 1.05 : f.sky() ? .72 : .5 + .1 * (y - f.y0()));
                    break;
                }
                if (c == 0) c = 0xFF08090C;
            }
            out[(oz + z) * SIZE + ox + x] = c;
        }
    }

    static boolean solid(BlockState s) { return s.isSolid() && s.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); }

    // ------------------------------------------------------------------ where anybody has been

    private static CompletableFuture<CompoundTag> explored(PanelApi.Caller w, CompoundTag a) {
        ServerLevel L = level(w, a);
        int i = a.getIntOr("i", 0), j = a.getIntOr("j", 0);
        return made(L, i, j).thenApply(b -> { CompoundTag d = new CompoundTag(); d.putIntArray("b", b); return d; });
    }

    /** The chunks of a region file, 32 rows of 32 bits: from the list at the front of the file (which says which there are), and those in the game now. */
    public static CompletableFuture<int[]> made(ServerLevel L, int i, int j) {
        int[] rows = new int[32];
        for (int z = 0; z < 32; z++) for (int x = 0; x < 32; x++) if (L.getChunkSource().getChunkNow(i * 32 + x, j * 32 + z) != null) rows[z] |= 1 << x;
        Path at = DimensionType.getStorageFolder(L.dimension(), L.getServer().getWorldPath(LevelResource.ROOT)).resolve("region").resolve("r." + i + "." + j + ".mca");
        return CompletableFuture.supplyAsync(() -> {
            if (Files.isRegularFile(at)) try (RandomAccessFile f = new RandomAccessFile(at.toFile(), "r")) {
                if (f.length() >= 4096) for (int n = 0; n < 1024; n++) if (f.readInt() != 0) rows[n >> 5] |= 1 << (n & 31);
            } catch (IOException e) { /* (it's being written) */ }
            return rows;
        }, Maps.pool);
    }
}
