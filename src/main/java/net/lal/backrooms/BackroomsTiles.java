package net.lal.backrooms;

import java.util.HashMap;
import java.util.Map;

import com.mojang.serialization.Codec;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Which Backrooms sections exist in a dimension, saved with the world. Sections sit
 * on a fixed world grid ({@link BackroomsGenerator#TILE} blocks apart), keyed by
 * grid coordinates, and remember their floor height so new sections next to them
 * can line up and connect.
 */
public class BackroomsTiles extends SavedData {
    private static final Codec<BackroomsTiles> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT)
            .xmap(BackroomsTiles::new, t -> t.floors);

    public static final SavedDataType<BackroomsTiles> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "tiles"), BackroomsTiles::new, CODEC, null);

    private final Map<String, Integer> floors;

    public BackroomsTiles() {
        this(new HashMap<>());
    }

    private BackroomsTiles(Map<String, Integer> floors) {
        this.floors = new HashMap<>(floors);
    }

    public static BackroomsTiles get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    private static String key(int tx, int tz) {
        return tx + "," + tz;
    }

    public boolean has(int tx, int tz) {
        return floors.containsKey(key(tx, tz));
    }

    /** Floor Y of a section, or null if there is none. */
    public Integer floorY(int tx, int tz) {
        return floors.get(key(tx, tz));
    }

    public void add(int tx, int tz, int floorY) {
        floors.put(key(tx, tz), floorY);
        setDirty();
    }

    public int count() {
        return floors.size();
    }
}
