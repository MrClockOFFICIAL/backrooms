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
 * can line up and connect. A grid square can also have extra floors above or below
 * its main one (reached by a staircase), stored as {@code "tx,tz@y"}.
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

    private static String layerKey(int tx, int tz, int y) {
        return tx + "," + tz + "@" + y;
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

    /** An extra floor above or below a section's main one. */
    public void addLayer(int tx, int tz, int floorY) {
        floors.put(layerKey(tx, tz, floorY), floorY);
        setDirty();
    }

    /** Every floor in this grid square: the main one and any extra ones. */
    public java.util.List<Integer> floors(int tx, int tz) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        Integer main = floorY(tx, tz);
        if (main != null) out.add(main);
        String prefix = key(tx, tz) + "@";
        for (var e : floors.entrySet()) if (e.getKey().startsWith(prefix) && !e.getKey().contains("#")) out.add(e.getValue());
        return out;
    }

    /** The floor whose rooms contain height {@code y} (floor to a 12-high ceiling), or null. */
    public Integer floorAt(int tx, int tz, double y) {
        for (int f : floors(tx, tz))
            if (y >= f && y <= f + BackroomsGenerator.TALL + 2) return f;
        return null;
    }

    /** Main sections only (the extra floors aren't counted). */
    public int count() {
        return (int) floors.keySet().stream().filter(k -> !k.contains("@") && !k.contains("#")).count();
    }

    /** Built by the new generator (Beta 1.0): twelve floors, each built when someone comes near it. */
    public boolean isV2(int tx, int tz) {
        return floors.containsKey(key(tx, tz) + "#v2");
    }

    /** Built by the the Level 0 update generator: one main floor with split levels, plus partial upper and lower floors (no tower). */
    public boolean isV3(int tx, int tz) {
        return floors.containsKey(key(tx, tz) + "#v3");
    }

    public void markV3(int tx, int tz) {
        floors.put(key(tx, tz) + "#v3", 1);
        setDirty();
    }

    /** Which style of Level 0 a floor was built in, by the generator that plans before it builds (28 Dec); null: by an older one, or not built. Such sections are V3 too. */
    public net.lal.backrooms.level0.L0Style planned(int tx, int tz, int y) {
        Integer s = floors.get(layerKey(tx, tz, y) + "#v4");
        return s == null ? null : net.lal.backrooms.level0.L0Style.values()[Math.max(0, Math.min(2, s))];
    }

    public void markPlanned(int tx, int tz, int y, net.lal.backrooms.level0.L0Style style) {
        floors.put(layerKey(tx, tz, y) + "#v4", style.ordinal());
        setDirty();
    }

    /**
     * The style of new sections in this world. A world that had Level 0 in it before there were styles goes on in Rooms [ANSWER 28 Dec]; a new one gets the
     * config's (Hybrid, unless changed), and keeps it.
     */
    public net.lal.backrooms.level0.L0Style style() {
        if (net.lal.backrooms.level0.L0Style.force != null) return net.lal.backrooms.level0.L0Style.force;
        Integer s = floors.get("#style");
        if (s == null) {
            net.lal.backrooms.level0.L0Style v = count() > 0 ? net.lal.backrooms.level0.L0Style.ROOMS : net.lal.backrooms.level0.L0Style.named(net.lal.backrooms.level0.L0Config.get().style);
            setStyle(v);
            return v;
        }
        return net.lal.backrooms.level0.L0Style.values()[Math.max(0, Math.min(2, s))];
    }

    public void setStyle(net.lal.backrooms.level0.L0Style style) {
        floors.put("#style", style.ordinal());
        setDirty();
    }

    /** Built by either new generator (V2 tower or V3). */
    public boolean isNew(int tx, int tz) {
        return isV2(tx, tz) || isV3(tx, tz);
    }

    public void markV2(int tx, int tz) {
        floors.put(key(tx, tz) + "#v2", 1);
        setDirty();
    }

    /** Whether the floor at this height of the section has been built. */
    public boolean hasFloor(int tx, int tz, int y) {
        return floors.containsKey(layerKey(tx, tz, y)) || !isNew(tx, tz) && Integer.valueOf(y).equals(floorY(tx, tz));
    }

    /** Forgets that a floor of a section has been built (the section itself is still known, and what it's called), so that it can be built again. */
    public void forgetFloor(int tx, int tz, int y) {
        floors.remove(layerKey(tx, tz, y));
        setDirty();
    }

    public void addFloor(int tx, int tz, int y) {
        floors.put(layerKey(tx, tz, y), y);
        setDirty();
    }
}
