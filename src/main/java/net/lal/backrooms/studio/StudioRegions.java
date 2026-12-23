package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.Strata;
import net.lal.backrooms.layers.Shaft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The regions of the redesigned Studio in the world: plans them (once: what a region was planned with is written down), keeps the last few in memory, and copies them in, a cell at a time. */
public final class StudioRegions {
    private StudioRegions() {}

    public static final int CELL = StudioBuilder.CELL, FY = StudioBuilder.FY;
    /** The block that the game does not tell its neighbours about: every state is already right. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static <T> Map<Long, T> last(int n) {
        return new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Long, T> e) {
                return size() > n;
            }
        };
    }

    private static final Map<Long, StudioRender> RENDERS = last(9);
    private static ServerLevel of;

    static void clear() {
        RENDERS.clear();
        of = null;
    }

    private static long key(int rx, int rz) {
        return (long) rx << 32 ^ rz & 0xFFFFFFFFL;
    }

    /** A region, planned and worked out if it is not in memory. */
    public static StudioRender region(ServerLevel L, int rx, int rz) {
        if (of != L) { clear(); of = L; }
        StudioRender q = RENDERS.get(key(rx, rz));
        if (q == null) RENDERS.put(key(rx, rz), q = new StudioRender(plan(L, rx, rz), StudioConfig.get()));
        return q;
    }

    public static StudioRender at(ServerLevel L, int x, int z) {
        return region(L, Math.floorDiv(x, StudioRender.S), Math.floorDiv(z, StudioRender.S));
    }

    /** The room at a place, or null: in a corridor, in ground from before the redesign, or not built. */
    public static StudioRender.Room room(ServerLevel L, BlockPos p) {
        if (!Studio.in(L, p.getY()) || Math.abs(p.getX()) > 100_000) return null;
        int i = Math.floorDiv(p.getX(), CELL), j = Math.floorDiv(p.getZ(), CELL);
        Studio.Data d = Studio.Data.get(L);
        if (!d.has(i, j) || d.old(i, j)) return null;
        return at(L, p.getX(), p.getZ()).room(Math.floorMod(p.getX(), StudioRender.S), Math.floorMod(p.getZ(), StudioRender.S));
    }

    /** Whether a place is in ground from before the redesign. */
    static boolean old(ServerLevel L, BlockPos p) {
        return Studio.Data.get(L).old(Math.floorDiv(p.getX(), CELL), Math.floorDiv(p.getZ(), CELL));
    }

    /** Where the nearest few of a big hall, or of the strange rooms, are or will be: worked out from the plans, built or not. (Ground planned before there were any has none.) */
    public static List<BlockPos> find(ServerLevel L, String thing, BlockPos from) {
        StudioMaze.Kind k = switch (thing) { case "orchestra_hall" -> StudioMaze.Kind.ORCHESTRA; case "television_set" -> StudioMaze.Kind.SET; case "theatre" -> StudioMaze.Kind.THEATRE; default -> null; };
        int rx = Math.floorDiv(from.getX(), StudioRender.S), rz = Math.floorDiv(from.getZ(), StudioRender.S), most = k == null ? 14 : 4, every = StudioConfig.get().strangeRooms;
        List<BlockPos> out = new ArrayList<>();
        for (int n = 0; n <= most && out.isEmpty(); n++) for (int a = -n; a <= n; a++) for (int b = -n; b <= n; b++) {
            if (Math.max(Math.abs(a), Math.abs(b)) != n || k == null && StudioMaze.strange(L.getSeed() ^ 0x57D10L, rx + a, rz + b, every) == null) continue;
            StudioRender R = region(L, rx + a, rz + b);
            for (StudioRender.Room q : R.rooms) if (k == null ? q.s.kind.strange() : q.s.kind == k) { BlockPos s = R.stand(q); if (s != null) out.add(world(R, s)); }
        }
        return out;
    }

    private static StudioMaze plan(ServerLevel L, int rx, int rz) {
        Studio.Data d = Studio.Data.get(L);
        StudioBuilder B = Studio.builder(L);
        String name = "p|" + rx + "|" + rz, was = d.find(name);
        StudioMaze.Params params;
        int[] stairs, special = new int[3];
        if (was != null) {
            String[] q = was.split(";", -1);
            params = StudioMaze.Params.load(q[0]);
            stairs = q[1].isEmpty() ? new int[0] : java.util.Arrays.stream(q[1].split(",")).mapToInt(Integer::parseInt).toArray();
            special = java.util.Arrays.stream(q[2].split(",")).mapToInt(Integer::parseInt).toArray();
        } else {
            params = StudioConfig.get().params();
            List<Integer> st = new ArrayList<>();
            for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
                if (d.old(rx * 4 + i, rz * 4 + j)) continue;
                if (stair(L, rx * 4 + i, rz * 4 + j)) st.add(i * 4 + j);
                int k = B.stubKind(rx * 4 + i, rz * 4 + j);
                if (k >= 0) special[k]++;
            }
            stairs = st.stream().mapToInt(Integer::intValue).toArray();
            d.write(name, params.save() + ";" + String.join(",", st.stream().map(String::valueOf).toList()) + ";" + special[0] + "," + special[1] + "," + special[2]);
        }
        boolean[][] old = null;
        List<int[]> mouths = new ArrayList<>();
        for (int i = -1; i <= 4; i++) for (int j = -1; j <= 4; j++) {
            int ci = rx * 4 + i, cj = rz * 4 + j;
            if (!d.old(ci, cj)) continue;
            if (old == null) old = new boolean[6][6];
            old[i + 1][j + 1] = true;
        }
        if (old != null) for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {                    // where the old corridors come out at a new cell
            if (old[i + 1][j + 1]) continue;
            int a = i * 8, c = j * 8, ci = rx * 4 + i, cj = rz * 4 + j;
            if (old[i][j + 1]) mouths.add(new int[]{a, c + 3, 0});
            if (old[i + 2][j + 1]) mouths.add(new int[]{a + 7, c + 3, 1});
            if (old[i + 1][j] && B.southPattern(ci, cj - 1)) mouths.add(new int[]{a + 3, c, 2});
            if (old[i + 1][j + 2] && B.southPattern(ci, cj)) mouths.add(new int[]{a + 3, c + 7, 3});
        }
        return new StudioMaze(L.getSeed() ^ 0x57D10L, rx, rz, params, stairs, old, mouths, special);
    }

    /** Whether a stairwell (down to the Basement, or up to Level 0) stands in the middle of a cell. */
    private static boolean stair(ServerLevel L, int i, int j) {
        int cx = i * CELL + CELL / 2, cz = j * CELL + CELL / 2;
        int tx = Math.floorDiv(cx, BackroomsGenerator.TILE), tz = Math.floorDiv(cz, BackroomsGenerator.TILE);
        int[] c = Shaft.cellCenter(L.getSeed(), tx, tz, Shaft.SALT_SB);
        if (c[0] == cx && c[1] == cz) return true;
        c = Shaft.cellCenter(L.getSeed(), tx, tz, Shaft.SALT_LS);
        return c[0] == cx && c[1] == cz && StudioLinks.hasLevel0Stair(L.getSeed(), tx, tz);
    }

    static void build(ServerLevel L, int i, int j) {
        int rx = Math.floorDiv(i, 4), rz = Math.floorDiv(j, 4), lx = Math.floorMod(i, 4) * CELL, lz = Math.floorMod(j, 4) * CELL, wx = i * CELL, wz = j * CELL;
        StudioRender R = region(L, rx, rz);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = 0; x < CELL; x++) for (int z = 0; z < CELL; z++) for (int y = StudioRender.LOW; y <= StudioRender.HIGH; y++) {
            BlockState s = R.get(lx + x, y, lz + z);
            if (y < 0 && s.is(StudioBlocks.WALL)) continue;                                           // (nothing under the floor but where a room goes down into it)
            L.setBlock(m.set(wx + x, FY + y, wz + z), s, FLAGS);
        }
        air(L, i, j, R, lx, lz);
        record(L, R, lx, lz, wx, wz);
        StudioLinks.afterCell(L, i, j);
    }

    private static void air(ServerLevel L, int i, int j, StudioRender R, int lx, int lz) {
        var reg = L.registryAccess().lookupOrThrow(Registries.BIOME);
        var bright = reg.get(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "studio")));
        var dim = reg.get(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "studio_dark")));
        if (bright.isEmpty() || dim.isEmpty()) return;
        int lo = Strata.BASEMENT_TOP, hi = Strata.STUDIO_TOP;
        var done = new ArrayList<net.minecraft.world.level.chunk.ChunkAccess>();
        for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
            var ch = L.getChunk(i * 2 + a, j * 2 + b);
            net.minecraft.world.level.biome.BiomeResolver air = (x, y, z) -> {
                if (y < lo || y >= hi) return ch.getBiome(x, y, z);
                return R.darkAt(lx + Math.floorMod(x, CELL), lz + Math.floorMod(z, CELL)) ? dim.get() : bright.get();
            };
            for (int sy = lo >> 4; sy <= (hi - 1) >> 4; sy++)                                        // the Studio's own sections, not all 64 (what ChunkAccess.fillBiomes does)
                ch.getSection(ch.getSectionIndexFromSectionY(sy)).fillBiome(air, ch.getPos().getMinBlockX(), sy << 4, ch.getPos().getMinBlockZ());
            ch.markUnsaved();
            done.add(ch);
        }
        L.getChunkSource().chunkMap.resendBiomesForChunks(done);
    }

    /** What stands in a cell, written down where something else looks for it. */
    private static void record(ServerLevel L, StudioRender R, int lx, int lz, int wx, int wz) {
        StudioBuilder B = Studio.builder(L);
        B.cells++;
        for (StudioRender.Special s : R.specials) {
            if (s.x() < lx || s.x() >= lx + CELL || s.z() < lz || s.z() >= lz + CELL) continue;
            BlockPos door = new BlockPos(wx + s.x() - lx, FY + 1, wz + s.z() - lz);
            if (s.kind() == 0) { B.stageDoors++; B.stageDoorSpots.add(door); continue; }
            Studio.Data.get(L).addDoor(door, s.kind());
            if (s.kind() == 1) { B.suburbDoors++; B.suburbDoorSpots.add(door); } else { B.streetDoors++; B.streetDoorSpots.add(door); }
        }
        for (StudioRender.Room q : R.rooms) {
            if (q.x0 < lx || q.x0 >= lx + CELL || q.z0 < lz || q.z0 >= lz + CELL) continue;           // (counted with the cell its corner is in)
            B.rooms++;
            B.speakers += q.speakers.size();
            for (String f : q.features) switch (f) {
                case "mirror" -> B.mirrors++;
                case "wrecked" -> B.wrecked++;
                case "niche" -> B.niches++;
                case "stage" -> { B.platforms++; B.platformSpots.add(world(R, q.featureAt)); }
                case "well" -> { B.pits++; B.pitSpots.add(world(R, q.featureAt)); }
                case "gallery" -> { B.mezzanines++; B.mezzSpots.add(world(R, q.featureAt)); }
                default -> {}
            }
        }
        for (StudioRender.Put p : R.puts) {
            if (p.x() < lx || p.x() >= lx + CELL || p.z() < lz || p.z() >= lz + CELL) continue;
            switch (p.name()) {
                case "cabinet" -> B.cabinets++;
                case "desk" -> B.desks++;
                case "fan", "fan_big" -> B.fans++;
                case "rack", "rack_full" -> B.towers++;
                default -> {}
            }
        }
    }

    public static BlockPos world(StudioRender R, BlockPos p) {
        return new BlockPos(R.maze.rx * StudioRender.S + p.getX(), FY + p.getY(), R.maze.rz * StudioRender.S + p.getZ());
    }

    /** Somewhere to wake up near a cell's middle: in the nearest bright speaker room, on the floor among the cables. */
    static BlockPos arrival(ServerLevel L, int i, int j) {
        int cx = i * CELL + CELL / 2, cz = j * CELL + CELL / 2;
        BlockPos best = null;
        double bd = 1e18;
        for (int rx = Math.floorDiv(cx - 64, StudioRender.S); rx <= Math.floorDiv(cx + 64, StudioRender.S); rx++) for (int rz = Math.floorDiv(cz - 64, StudioRender.S); rz <= Math.floorDiv(cz + 64, StudioRender.S); rz++) {
            StudioRender R = region(L, rx, rz);
            for (StudioRender.Room q : R.rooms) {
                boolean good = q.s.kind == StudioMaze.Kind.SPEAKER;
                BlockPos s = good || q.s.kind == StudioMaze.Kind.CARPET ? R.stand(q) : null;
                if (s == null) continue;
                BlockPos w = world(R, s);
                double d = w.distSqr(new BlockPos(cx, FY, cz)) + (good ? 0 : 1e9);
                if (d < bd) { bd = d; best = w; }
            }
        }
        if (best == null) return new BlockPos(cx, FY + 1, cz);
        Studio.ensureAround(L, best.getX(), best.getZ(), 1);
        return best;
    }
}
