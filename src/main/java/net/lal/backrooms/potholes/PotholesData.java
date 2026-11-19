package net.lal.backrooms.potholes;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every Potholes built in a world, saved with it: its number (which fixes where it is), where
 * its spawn is, and the manhole it was entered by (where the Potholes Generator was used).
 * Stored flat as {index, entry x, y, z, spawn x, y, z} per Potholes.
 */
public class PotholesData extends SavedData {
    private static final Codec<PotholesData> CODEC = Codec.INT.listOf().xmap(PotholesData::new, d -> d.flat);
    public static final SavedDataType<PotholesData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "potholes"), PotholesData::new, CODEC, null);

    private final List<Integer> flat;

    public PotholesData() {
        this(new ArrayList<>());
    }

    private PotholesData(List<Integer> flat) {
        this.flat = new ArrayList<>(flat);
    }

    public static PotholesData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public int count() {
        return flat.size() / 7;
    }

    public int nextIndex() {
        return count();
    }

    public void add(int index, BlockPos entry, BlockPos spawn) {
        flat.addAll(List.of(index, entry.getX(), entry.getY(), entry.getZ(), spawn.getX(), spawn.getY(), spawn.getZ()));
        setDirty();
    }

    /** The Potholes whose walls contain this spot, or -1. */
    public int containing(BlockPos pos) {
        for (int i = 0; i < count(); i++) {
            BlockPos o = PotholesGenerator.originOf(flat.get(i * 7));
            if (pos.getX() >= o.getX() && pos.getZ() >= o.getZ() && pos.getX() < o.getX() + PotholesGenerator.SIZE
                    && pos.getZ() < o.getZ() + PotholesGenerator.SIZE && pos.getY() > o.getY() - PotholesGenerator.UNDER
                    && pos.getY() <= o.getY() + PotholesGenerator.HEADROOM + 2) return i;
        }
        return -1;
    }

    /** The Potholes entered by the manhole at this spot, or -1. */
    public int enteredAt(BlockPos pos) {
        for (int i = 0; i < count(); i++)
            if (flat.get(i * 7 + 1) == pos.getX() && flat.get(i * 7 + 2) == pos.getY() && flat.get(i * 7 + 3) == pos.getZ()) return i;
        return -1;
    }

    public BlockPos entry(int i) {
        return new BlockPos(flat.get(i * 7 + 1), flat.get(i * 7 + 2), flat.get(i * 7 + 3));
    }

    public BlockPos spawn(int i) {
        return new BlockPos(flat.get(i * 7 + 4), flat.get(i * 7 + 5), flat.get(i * 7 + 6));
    }

    /** Whether this spot is inside any Potholes. */
    public static boolean in(ServerLevel level, BlockPos pos) {
        return get(level).containing(pos) >= 0;
    }
}
