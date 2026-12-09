package net.lal.backrooms.clock;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Which suburb cells have been built (so they are built once, and old worlds keep working). */
public class SuburbData extends SavedData {
    private static final Codec<SuburbData> CODEC = Codec.LONG.listOf().xmap(SuburbData::new, d -> List.copyOf(d.done));
    public static final SavedDataType<SuburbData> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "suburb_cells"), SuburbData::new, CODEC, null);
    private final Set<Long> done = new HashSet<>();

    public SuburbData() {}

    private SuburbData(List<Long> l) {
        done.addAll(l);
    }

    public static SuburbData get(ServerLevel L) {
        return L.getDataStorage().computeIfAbsent(TYPE);
    }

    public static long key(int i, int j) {
        return ((long) i << 32) ^ (j & 0xffffffffL);
    }

    public boolean has(int i, int j) {
        return done.contains(key(i, j));
    }

    public void add(int i, int j) {
        if (done.add(key(i, j))) setDirty();
    }
}
