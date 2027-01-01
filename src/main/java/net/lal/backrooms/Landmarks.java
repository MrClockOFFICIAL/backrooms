package net.lal.backrooms;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Where the generators put things that {@code /backrooms locate} should be able to find however far away (and in chunks that are no
 * longer loaded): kind name to "dimension|x|y|z" entries, saved with the world. Kept in the overworld's data.
 */
public class Landmarks extends SavedData {
    private static final Codec<Landmarks> CODEC = Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).xmap(Landmarks::new, l -> l.map);
    public static final SavedDataType<Landmarks> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "landmarks"), Landmarks::new, CODEC, null);
    private final Map<String, List<String>> map;

    public Landmarks() {
        this(new HashMap<>());
    }

    private Landmarks(Map<String, List<String>> m) {
        map = new HashMap<>();
        m.forEach((k, v) -> map.put(k, new ArrayList<>(v)));
    }

    public static Landmarks get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static void add(ServerLevel level, String kind, BlockPos pos) {
        if (pos == null || level.getServer() == null) return;
        Landmarks l = get(level.getServer());
        String e = level.dimension().identifier() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
        List<String> list = l.map.computeIfAbsent(kind, k -> new ArrayList<>());
        if (!list.contains(e)) {
            list.add(e);
            l.setDirty();
        }
    }

    /** Forgets every landmark in a dimension (it's being made over). */
    public static void forget(MinecraftServer server, String dimension) {
        Landmarks l = get(server);
        for (List<String> list : l.map.values()) if (list.removeIf(e -> e.startsWith(dimension + "|"))) l.setDirty();
    }

    /** Dimension and position of every landmark of a kind. */
    public record At(String dimension, BlockPos pos) {}

    public java.util.Set<String> kinds() { return map.keySet(); }

    public List<At> all(String kind) {
        List<At> out = new ArrayList<>();
        for (String e : map.getOrDefault(kind, List.of())) {
            String[] p = e.split("\\|");
            out.add(new At(p[0], new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]))));
        }
        return out;
    }
}
