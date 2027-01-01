package net.lal.backrooms.studio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    public static final int CELL = StudioBuilder.CELL;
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

    private static final List<Map<Long, StudioRender>> RENDERS = List.of(last(7), last(9), last(7));
    private static ServerLevel of;

    static void clear() {
        RENDERS.forEach(Map::clear);
        of = null;
    }

    private static long key(int rx, int rz) {
        return (long) rx << 32 ^ rz & 0xFFFFFFFFL;
    }

    /** A region, planned and worked out if it is not in memory. */
    public static StudioRender region(ServerLevel L, int level, int rx, int rz) {
        if (of != L) { clear(); of = L; }
        StudioRender q = RENDERS.get(level).get(key(rx, rz));
        if (q == null) RENDERS.get(level).put(key(rx, rz), q = new StudioRender(plan(L, level, rx, rz), StudioConfig.get()));
        return q;
    }

    /** The middle level's. */
    public static StudioRender region(ServerLevel L, int rx, int rz) {
        return region(L, StudioLevels.MIDDLE, rx, rz);
    }

    public static StudioRender at(ServerLevel L, int x, int z) {
        return at(L, StudioLevels.MIDDLE, x, z);
    }

    public static StudioRender at(ServerLevel L, int level, int x, int z) {
        return region(L, level, Math.floorDiv(x, StudioRender.S), Math.floorDiv(z, StudioRender.S));
    }

    /** The one a place is in, on its own level. */
    public static StudioRender at(ServerLevel L, BlockPos p) {
        return at(L, StudioLevels.of(p.getY()), p.getX(), p.getZ());
    }

    /** The room at a place, or null: in a corridor, in ground from before the redesign, or not built. */
    public static StudioRender.Room room(ServerLevel L, BlockPos p) {
        if (!Studio.in(L, p.getY()) || Math.abs(p.getX()) > 100_000) return null;
        int i = Math.floorDiv(p.getX(), CELL), j = Math.floorDiv(p.getZ(), CELL);
        Studio.Data d = Studio.Data.get(L);
        int level = StudioLevels.of(p.getY());
        if (!d.has(level, i, j) || level == StudioLevels.MIDDLE && d.old(i, j)) return null;
        StudioRender.Room q = at(L, p).room(Math.floorMod(p.getX(), StudioRender.S), Math.floorMod(p.getZ(), StudioRender.S));
        return q != null && p.getY() - StudioLevels.floor(level) > StudioRender.HIGH ? null : q;       // (over the rooms: in the Rigging, or on a stair)
    }

    /** Whether a place is in ground from before the redesign. */
    static boolean old(ServerLevel L, BlockPos p) {
        return StudioLevels.of(p.getY()) == StudioLevels.MIDDLE && Studio.Data.get(L).old(Math.floorDiv(p.getX(), CELL), Math.floorDiv(p.getZ(), CELL));
    }

    /** The ordinary and strange rooms by name; the rest are in {@link #find}. */
    public static final java.util.Map<String, StudioMaze.Kind> ROOMS = new java.util.LinkedHashMap<>();
    static {
        ROOMS.put("stair_hall", StudioMaze.Kind.STAIR); ROOMS.put("carpet_room", StudioMaze.Kind.CARPET); ROOMS.put("speaker_room", StudioMaze.Kind.SPEAKER); ROOMS.put("long_hall", StudioMaze.Kind.LONG);
        ROOMS.put("antenna_hall", StudioMaze.Kind.ANTENNA); ROOMS.put("tape_room", StudioMaze.Kind.VHS); ROOMS.put("crossing", StudioMaze.Kind.JUNCTION); ROOMS.put("closet", StudioMaze.Kind.CLOSET);
        ROOMS.put("control_room", StudioMaze.Kind.CONTROL); ROOMS.put("vocal_booth", StudioMaze.Kind.BOOTH); ROOMS.put("green_room", StudioMaze.Kind.GREEN); ROOMS.put("equipment_cage", StudioMaze.Kind.CAGE);
        ROOMS.put("drum_room", StudioMaze.Kind.DRUM); ROOMS.put("piano_room", StudioMaze.Kind.PIANO); ROOMS.put("echo_chamber", StudioMaze.Kind.ECHO); ROOMS.put("tape_archive", StudioMaze.Kind.ARCHIVE);
        ROOMS.put("instrument_store", StudioMaze.Kind.STORE); ROOMS.put("repair_shop", StudioMaze.Kind.REPAIR); ROOMS.put("orchestra_hall", StudioMaze.Kind.ORCHESTRA); ROOMS.put("television_set", StudioMaze.Kind.SET);
        ROOMS.put("theatre", StudioMaze.Kind.THEATRE); ROOMS.put("foley_room", StudioMaze.Kind.FOLEY); ROOMS.put("mastering_suite", StudioMaze.Kind.MASTER); ROOMS.put("tape_duplication", StudioMaze.Kind.DUPE);
        ROOMS.put("radio_booth", StudioMaze.Kind.RADIO); ROOMS.put("lighting_store", StudioMaze.Kind.LAMPS); ROOMS.put("loading_dock", StudioMaze.Kind.DOCK); ROOMS.put("backlot", StudioMaze.Kind.LOT);
        ROOMS.put("ladder_room", StudioMaze.Kind.HATCH); ROOMS.put("air_conditioner_room", StudioMaze.Kind.AIRCON); ROOMS.put("copied_room", StudioMaze.Kind.COPY); ROOMS.put("clock_room", StudioMaze.Kind.CLOCKS);
        ROOMS.put("lone_speaker_room", StudioMaze.Kind.LONE); ROOMS.put("chair_room", StudioMaze.Kind.CHAIRS);
    }

    /** Where the nearest few of a big hall, or of the strange rooms, are or will be: worked out from the plans, built or not. (Ground planned before there were any has none.) */
    public static List<BlockPos> find(ServerLevel L, String thing, BlockPos from) {
        StudioMaze.Kind k = ROOMS.get(thing);
        int only = switch (thing) { case "top_level" -> StudioLevels.TOP; case "middle_level" -> StudioLevels.MIDDLE; case "bottom_level" -> StudioLevels.BOTTOM; default -> -1; };
        if (only >= 0) return List.of(arrival(L, only, Math.floorDiv(from.getX(), CELL), Math.floorDiv(from.getZ(), CELL)));
        boolean rig = thing.equals("rigging");
        int rx = Math.floorDiv(from.getX(), StudioRender.S), rz = Math.floorDiv(from.getZ(), StudioRender.S), most = k == null && !rig || k != null && k.strange() ? 14 : 5, every = StudioConfig.get().strangeRooms;
        int here = Studio.in(L, from.getY()) ? StudioLevels.of(from.getY()) : StudioLevels.MIDDLE;
        List<BlockPos> out = new ArrayList<>();
        for (int n = 0; n <= most && out.isEmpty(); n++) for (int lv = 0; lv < StudioLevels.COUNT; lv++) for (int a = -n; a <= n; a++) for (int b = -n; b <= n; b++) {
            int level = (here + lv) % StudioLevels.COUNT;
            if (Math.max(Math.abs(a), Math.abs(b)) != n || rig && !StudioLevels.rigging(L, level, rx + a, rz + b)) continue;
            if (k != null && k.strange() && StudioMaze.strange(StudioLevels.seed(L, level), rx + a, rz + b, every) != k || k == null && !rig && StudioMaze.strange(StudioLevels.seed(L, level), rx + a, rz + b, every) == null) continue;
            if (k == StudioMaze.Kind.DOCK && !StudioMaze.dock(StudioLevels.seed(L, level), rx + a, rz + b, StudioConfig.get().loadingDocks)) continue;
            if (k == StudioMaze.Kind.LOT && !StudioMaze.lot(StudioLevels.seed(L, level), rx + a, rz + b, StudioConfig.get().backlots)) continue;
            StudioRender R = region(L, level, rx + a, rz + b);
            if (rig) { if (R.rig != null) out.add(world(R, R.rig.stand())); continue; }
            for (StudioRender.Room q : R.rooms) if (k == null ? q.s.kind.strange() : q.s.kind == k) { BlockPos s = R.stand(q); if (s != null) out.add(world(R, s)); }
        }
        return out;
    }

    static String planName(int level, int rx, int rz) {
        return "p|" + rx + "|" + rz + (level == StudioLevels.MIDDLE ? "" : "|" + level);
    }

    private static StudioMaze plan(ServerLevel L, int level, int rx, int rz) { return prepare(L, level, rx, rz, true).get(); }

    /** A region as it is or would be, for whoever only wants to look: nothing is written down. Asked for on the server's thread; the work itself is what comes back. */
    public static java.util.function.Supplier<StudioRender> foresee(ServerLevel L, int level, int rx, int rz) {
        var maze = prepare(L, level, rx, rz, false);
        StudioConfig cfg = StudioConfig.get();
        return () -> new StudioRender(maze.get(), cfg);
    }

    /** Only where its rooms are: far less work than all of it. */
    public static java.util.function.Supplier<StudioMaze> foreseePlan(ServerLevel L, int level, int rx, int rz) { return prepare(L, level, rx, rz, false); }

    /** Changes when a region would come out different: once it's written down, and as its cells are built. */
    public static String stamp(ServerLevel L, int level, int rx, int rz) {
        Studio.Data d = Studio.Data.get(L);
        StringBuilder b = new StringBuilder(d.find(planName(level, rx, rz)) == null ? "?" : "!");
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) b.append(level == StudioLevels.MIDDLE && d.old(rx * 4 + i, rz * 4 + j) ? 'o' : '.');
        return b.toString();
    }

    private static java.util.function.Supplier<StudioMaze> prepare(ServerLevel L, int level, int rx, int rz, boolean write) {
        Studio.Data d = Studio.Data.get(L);
        StudioBuilder B = Studio.builder(L);
        boolean middle = level == StudioLevels.MIDDLE;
        StudioLevels.Links links = StudioLevels.links(L, rx, rz, write);
        String name = planName(level, rx, rz), was = d.find(name);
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
                if (middle && d.old(rx * 4 + i, rz * 4 + j)) continue;
                if (links.stairs(level).contains(i * 4 + j) || stair(L, level, rx * 4 + i, rz * 4 + j)) st.add(i * 4 + j);
                int k = middle ? B.stubKind(rx * 4 + i, rz * 4 + j) : -1;                           // (the ways out, and to the Suburb and the Street, are where they always were)
                if (k >= 0) special[k]++;
            }
            stairs = st.stream().mapToInt(Integer::intValue).toArray();
            if (write) d.write(name, params.save() + ";" + String.join(",", st.stream().map(String::valueOf).toList()) + ";" + special[0] + "," + special[1] + "," + special[2]);
        }
        boolean[][] old = null;
        List<int[]> mouths = new ArrayList<>();
        if (middle) for (int i = -1; i <= 4; i++) for (int j = -1; j <= 4; j++) {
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
        params.level = level;
        params.hatch = links.hatch(level);
        params.rig = params.gen >= 3 && StudioLevels.rigging(L, level, rx, rz);
        params.ladder = level < StudioLevels.TOP ? links.ladder()[level] : -1;
        if (level == StudioLevels.TOP) params.pipes = pipes(L, rx, rz);
        long seed = StudioLevels.seed(L, level);
        int[] cells = stairs, sorts = special;
        boolean[][] ground = old;
        return () -> new StudioMaze(seed, rx, rz, params, cells, ground, mouths, sorts);
    }

    /** The drops from Level 0's deep pits that were dug when the Studio had only one floor, and go on through this one: {node a, node b, w, d}, left solid. */
    private static List<int[]> pipes(ServerLevel L, int rx, int rz) {
        List<int[]> out = new ArrayList<>();
        int x0 = rx * StudioRender.S, z0 = rz * StudioRender.S;
        for (int[] c : StudioLinks.oldPits(L, x0 - 3, z0 - 3, x0 + StudioRender.S + 3, z0 + StudioRender.S + 3)) {
            int a = Math.max(0, c[0] - 3 - x0 >> 2), b = Math.max(0, c[1] - 3 - z0 >> 2), a2 = Math.min(StudioMaze.N - 1, c[0] + 2 - x0 >> 2), b2 = Math.min(StudioMaze.N - 1, c[1] + 2 - z0 >> 2);
            if (a <= a2 && b <= b2) out.add(new int[]{a, b, a2 - a + 1, b2 - b + 1});
        }
        return out;
    }

    /** Whether one of the long stairwells (down to the Basement, or up to Level 0) stands in the middle of a cell, or goes through it. */
    private static boolean stair(ServerLevel L, int level, int i, int j) {
        return level != StudioLevels.TOP && StudioLevels.through(L, i, j, Shaft.SALT_SB) || level != StudioLevels.BOTTOM && StudioLevels.through(L, i, j, Shaft.SALT_LS);
    }

    static void build(ServerLevel L, int level, int i, int j) {
        int FY = StudioLevels.floor(level);
        int rx = Math.floorDiv(i, 4), rz = Math.floorDiv(j, 4), lx = Math.floorMod(i, 4) * CELL, lz = Math.floorMod(j, 4) * CELL, wx = i * CELL, wz = j * CELL;
        StudioRender R = region(L, level, rx, rz);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = 0; x < CELL; x++) for (int z = 0; z < CELL; z++) for (int y = StudioRender.LOW; y <= StudioRender.HIGH; y++) {
            BlockState s = R.get(lx + x, y, lz + z);
            if (y < 0 && s.is(StudioBlocks.WALL)) continue;                                           // (nothing under the floor but where a room goes down into it)
            L.setBlock(m.set(wx + x, FY + y, wz + z), s, FLAGS);
        }
        R.loft(lx, lz, lx + CELL, lz + CELL, (x, y, z, s) -> L.setBlock(m.set(wx + x - lx, FY + y, wz + z - lz), s, FLAGS));
        air(L, i, j, R, lx, lz);
        record(L, R, lx, lz, wx, wz);
        StudioLinks.afterCell(L, level, i, j);
    }

    private static void air(ServerLevel L, int i, int j, StudioRender R, int lx, int lz) {
        var reg = L.registryAccess().lookupOrThrow(Registries.BIOME);
        var bright = reg.get(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "studio")));
        var dim = reg.get(ResourceKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "studio_dark")));
        if (bright.isEmpty() || dim.isEmpty()) return;
        int level = R.maze.params.level, lo = StudioLevels.airFrom(level), hi = StudioLevels.airTo(level);
        var done = new ArrayList<net.minecraft.world.level.chunk.ChunkAccess>();
        for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
            var ch = L.getChunk(i * 2 + a, j * 2 + b);
            net.minecraft.world.level.biome.BiomeResolver air = (qx, qy, qz) -> {   // (these count in fours of blocks)
                int x = qx << 2, y = qy << 2, z = qz << 2;
                if (y < lo || y >= hi) return ch.getNoiseBiome(qx, qy, qz);
                return level == StudioLevels.BOTTOM || level == StudioLevels.MIDDLE && R.darkAt(lx + Math.floorMod(x, CELL), lz + Math.floorMod(z, CELL)) ? dim.get() : bright.get();
            };
            for (int sy = lo >> 4; sy <= (hi - 1) >> 4; sy++)                                        // the Studio's own sections, not all 64 (what ChunkAccess.fillBiomes does)
                ch.getSection(ch.getSectionIndexFromSectionY(sy)).fillBiomesFromNoise(air, ch.getPos().getMinBlockX() >> 2, sy << 2, ch.getPos().getMinBlockZ() >> 2);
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
            BlockPos door = new BlockPos(wx + s.x() - lx, StudioLevels.floor(R.maze.params.level) + 1, wz + s.z() - lz);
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
        return new BlockPos(R.maze.rx * StudioRender.S + p.getX(), StudioLevels.floor(R.maze.params.level) + p.getY(), R.maze.rz * StudioRender.S + p.getZ());
    }

    /** Somewhere to wake up near a cell's middle: in the nearest bright speaker room, on the floor among the cables. */
    static BlockPos arrival(ServerLevel L, int i, int j) {
        return arrival(L, StudioLevels.MIDDLE, i, j);
    }

    public static BlockPos arrival(ServerLevel L, int level, int i, int j) {
        int FY = StudioLevels.floor(level);
        int cx = i * CELL + CELL / 2, cz = j * CELL + CELL / 2;
        BlockPos best = null;
        double bd = 1e18;
        for (int rx = Math.floorDiv(cx - 64, StudioRender.S); rx <= Math.floorDiv(cx + 64, StudioRender.S); rx++) for (int rz = Math.floorDiv(cz - 64, StudioRender.S); rz <= Math.floorDiv(cz + 64, StudioRender.S); rz++) {
            StudioRender R = region(L, level, rx, rz);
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
        Studio.ensureAround(L, level, best.getX(), best.getZ(), 1);
        return best;
    }
}
