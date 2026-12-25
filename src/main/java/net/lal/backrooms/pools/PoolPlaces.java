package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Every floor, area, room and way between floors of the poolrooms, as words for {@code /backrooms locate poolrooms}: worked out from the
 * plans, built or not. The older things (plant rooms, walkways...) are {@link DeckFloors#THINGS}.
 */
public final class PoolPlaces {
    private PoolPlaces() {}

    private static final int R = PoolBuilder.REGION;
    /** A word: a floor, a feature of the stack, a kind of room in the maze, or a family (as {@link DeckLayout#zone}). */
    private static final Map<String, Object> WORDS = new LinkedHashMap<>();

    static {
        WORDS.put("roof_pools", Floors.Kind.ROOF);
        WORDS.put("upper_pools", Floors.Kind.UPPER);
        WORDS.put("main_pools", Floors.Kind.MAIN);
        WORDS.put("lower_pools", Floors.Kind.LOWER);
        WORDS.put("undercroft_floor", Floors.Kind.UNDERCROFT);
        WORDS.put("deep_floor", Floors.Kind.DEEP);
        for (Ways w : Ways.values()) if (w.title != null) WORDS.put(word(w.title), w);
        WORDS.put("stairwell", Ways.STAIRS);
        for (PoolMaze.Kind k : PoolMaze.Kind.values()) if (k.title != null) WORDS.put(word(k.title), k);
        WORDS.put("showers", PoolMaze.Kind.SHOWERS);
        WORDS.put("locker_rows", PoolMaze.Kind.LOCKERS);
        WORDS.put("changing_cubicles", PoolMaze.Kind.CUBICLES);
        WORDS.put("pump_room", PoolMaze.Kind.PUMPS);
        WORDS.put("plunge_closet", PoolMaze.Kind.PLUNGE);
        for (int z = 0; z < DeckLayout.ZONE_TITLES.length; z++) if (z != DeckLayout.DARK) WORDS.putIfAbsent(word(DeckLayout.ZONE_TITLES[z]), z);     // (the dim halls are never rolled now)
        for (int g = 0; g < GreatHalls.TITLES.length; g++) WORDS.putIfAbsent(word(GreatHalls.TITLES[g]), DeckLayout.GREAT + g);
    }

    private static String word(String title) {
        return title.replaceFirst("^(the|a|an) ", "").toLowerCase(java.util.Locale.ROOT).replace("'", "").replace(' ', '_');
    }

    public static List<String> words() {
        return List.copyOf(WORDS.keySet());
    }

    /** What the six floors never have: the corridor families are only ever a whole region of the one-floor pools, and the old lower floors are only under those. */
    private static final Set<String> ONE_FLOOR = Set.of("light_corridors", "narrow_pool_corridors", "tiled_corridors", "plant_rooms", "service_tunnels", "undercroft", "dark_deep", "deep_basin");

    /** The words to suggest, for the pools a new world has. (The others can still be typed, for ground from before.) */
    public static List<String> suggested() {
        List<String> out = new ArrayList<>(WORDS.keySet());
        out.addAll(DeckFloors.THINGS);
        if (PoolConfig.floorLayout()) out.removeAll(ONE_FLOOR);
        return out;
    }

    /** The families that are nothing without their size: always a whole open region of their own kind. */
    private static boolean whole(int zone) {
        return switch (zone) {
            case DeckLayout.LAP, DeckLayout.DRAINED, DeckLayout.LANE, DeckLayout.CHILDREN, DeckLayout.WAVE, DeckLayout.INFINITY, DeckLayout.CHANNELS -> true;
            default -> false;
        };
    }

    /** The nearest few of it, or nothing if none is planned anywhere near. */
    public static List<BlockPos> find(ServerLevel L, String word, BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        Object want = WORDS.get(word);
        if (want == null) return out;
        boolean stacked = PoolConfig.floorLayout();
        Stack s = stacked ? Poolrooms.stack(L) : null;
        if (want instanceof Floors.Kind k) {
            if (s != null) for (int f = 0; f < s.count; f++) if (s.kinds[f] == k) want = f;
            if (want instanceof Floors.Kind) return out;
        }
        int rx = Math.floorDiv(from.getX(), R), rz = Math.floorDiv(from.getZ(), R);
        long until = System.nanoTime() + 2_000_000_000L;
        for (int q = 0; q <= 60 && out.isEmpty() && System.nanoTime() < until; q++)
            for (int i = rx - q; i <= rx + q; i++)
                for (int j = rz - q; j <= rz + q; j++) {
                    if (Math.max(Math.abs(i - rx), Math.abs(j - rz)) != q || !out.isEmpty() && q > 1 || System.nanoTime() > until) continue;
                    boolean whole = s != null;
                    for (int c = 0; c < 4 && whole; c++) whole = Poolrooms.Data.get(L).version(i * 2 + (c & 1), j * 2 + (c >> 1)) == 4;
                    if (want instanceof Ways w) {
                        if (whole) for (Stack.Feature f : s.of(i, j)) if (f.type == w || w == Ways.STAIRS && f.type == Ways.SPIRAL) out.add(new BlockPos(f.x0 + f.wide / 2, f.lo, f.z0 + f.deep / 2));
                    } else if (WORDS.get(word) instanceof Floors.Kind) {
                        if (whole) rooms(s.floor((Integer) want), i, j, null, s.walk((Integer) want), out);
                    } else if (whole) {
                        for (int f = 0; f < s.count; f++) rooms(s.floor(f), i, j, want, s.walk(f), out);
                    } else rooms(Poolrooms.builder(L), i, j, want, DeckLayout.D, out);
                }
        out.sort(Comparator.comparingDouble(p -> p.distSqr(from)));
        return out.size() > 12 ? new ArrayList<>(out.subList(0, 12)) : out;
    }

    /** The rooms of a region of one floor that are what is asked for (null: any). */
    private static void rooms(PoolBuilder b, int rx, int rz, Object want, int y, List<BlockPos> out) {
        if (b.stack != null && want instanceof Integer z && whole(z) && DeckLayout.rolled(b, rx, rz) != z) return;
        if (!b.mazeRegion(rx, rz)) {
            if (b.stack != null && b.stack.within(rx * R + R / 2, y, rz * R + R / 2) != null) return;
            if (want == null || want instanceof Integer z && DeckLayout.zone(b, rx, rz) == z) out.add(new BlockPos(rx * R + R / 2, y, rz * R + R / 2));
            return;
        }
        if (want instanceof PoolMaze.Kind k && k.unique() && !MazeRooms.mayHave(b, rx, rz, k)) return;
        MazeRooms m = b.maze(rx, rz);
        for (PoolMaze.Space q : m.maze.spaces) {
            boolean is = want == null ? q.kind.family() : want instanceof PoolMaze.Kind k ? q.kind == k : m.windows[q.id] != null && m.windows[q.id].zone() == (Integer) want;
            if (!is) continue;
            int x = rx * R + q.a * 4 + 1 + q.wide() / 2, z = rz * R + q.b * 4 + 1 + q.deep() / 2;
            if (b.stack != null && b.stack.within(x, y, z) != null) continue;
            out.add(new BlockPos(x, q.kind.below() && b.stack == null ? y - 28 : y, z));
        }
    }
}
