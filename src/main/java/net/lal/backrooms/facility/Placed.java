package net.lal.backrooms.facility;

import java.util.List;

import com.mojang.serialization.Codec;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Where people have put up blocks of the kinds the Parking Lot's workers take out of walls, so that they leave those alone. */
public final class Placed extends SavedData {
    private static final Codec<Placed> CODEC = Codec.LONG.listOf().xmap(Placed::new, p -> List.copyOf(p.at));
    public static final SavedDataType<Placed> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "placed"), () -> new Placed(List.of()), CODEC, null);
    private final LongOpenHashSet at;

    private Placed(List<Long> l) { at = new LongOpenHashSet(l); }

    public static Placed get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }

    public void add(BlockPos p) { if (at.add(p.asLong())) setDirty(); }

    public void remove(BlockPos p) { if (at.remove(p.asLong())) setDirty(); }

    public boolean has(BlockPos p) { return at.contains(p.asLong()); }
}
