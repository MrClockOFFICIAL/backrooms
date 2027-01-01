package net.lal.backrooms.level0;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** What a floor's plan depended on besides the seed, written down as it's built (where somebody arrived, what was over its edges, where stairs had to go), so that it can be planned again just the same. */
public final class L0Notes extends SavedData {
    /** {@code up}, {@code down}, {@code well}: staircases {x, z, direction}, or null. */
    public record Note(int spawnX, int spawnZ, int[] over, int old, int[] up, int[] down, int[] well, List<int[]> claims) {
        List<Integer> flat() {
            List<Integer> l = new ArrayList<>(List.of(spawnX, spawnZ, over[0], over[1], over[2], over[3], old));
            for (int[] s : new int[][]{up, down, well}) for (int i = 0; i < 3; i++) l.add(s == null ? -1 : s[i]);
            for (int[] c : claims) for (int v : c) l.add(v);
            return l;
        }

        static Note read(List<Integer> l) {
            int[][] s = new int[3][];
            for (int i = 0; i < 3; i++) if (l.get(7 + 3 * i) >= 0) s[i] = new int[]{l.get(7 + 3 * i), l.get(8 + 3 * i), l.get(9 + 3 * i)};
            List<int[]> c = new ArrayList<>();
            for (int i = 16; i + 3 < l.size(); i += 4) c.add(new int[]{l.get(i), l.get(i + 1), l.get(i + 2), l.get(i + 3)});
            return new Note(l.get(0), l.get(1), new int[]{l.get(2), l.get(3), l.get(4), l.get(5)}, l.get(6), s[0], s[1], s[2], c);
        }
    }

    private static final Codec<L0Notes> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT.listOf()).xmap(L0Notes::new, n -> n.map);
    public static final SavedDataType<L0Notes> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "l0_notes"), () -> new L0Notes(Map.of()), CODEC, null);
    private final Map<String, List<Integer>> map;

    private L0Notes(Map<String, List<Integer>> m) { map = new HashMap<>(m); }

    public static L0Notes get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

    public void put(int tx, int tz, int y, Note n) { map.put(tx + "," + tz + "@" + y, n.flat()); setDirty(); }

    public Note at(int tx, int tz, int y) {
        List<Integer> l = map.get(tx + "," + tz + "@" + y);
        return l == null || l.size() < 16 ? null : Note.read(l);
    }
}
