package net.lal.backrooms.potholes;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every way into the Potholes used in a world, saved with it (in the overworld's data): its number (which fixes where it comes out,
 * {@link Potholes#spawnOf}), and the dimension and spot it was entered from.
 */
public class PotholesData extends SavedData {
    /** The Potholes dimension (one per world; each Potholes has its own square of it). */
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "potholes"));

    private static final Codec<PotholesData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("entries").forGetter(d -> d.entries),
            Codec.STRING.listOf().optionalFieldOf("notes", List.of()).forGetter(d -> new ArrayList<>(d.notes))
    ).apply(i, PotholesData::new));
    public static final SavedDataType<PotholesData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "potholes"), PotholesData::new, CODEC, null);

    /** "dimension|x|y|z" per Potholes, in index order: where it was entered from. */
    private final List<String> entries;
    /** That the redone lot replaced an old one, and who has been moved since. */
    private final Set<String> notes;

    public PotholesData() {
        this(new ArrayList<>(), new ArrayList<>());
    }

    private PotholesData(List<String> entries, List<String> notes) {
        this.entries = new ArrayList<>(entries);
        this.notes = new HashSet<>(notes);
    }

    public static PotholesData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static PotholesData get(ServerLevel level) {
        return get(level.getServer());
    }

    public int count() {
        return entries.size();
    }

    public int nextIndex() {
        return count();
    }

    public void add(ResourceKey<Level> from, BlockPos entry) {
        entries.add(from.identifier() + "|" + entry.getX() + "|" + entry.getY() + "|" + entry.getZ());
        setDirty();
    }

    Set<String> notes() { return notes; }

    /** A Folded Road Cone was set down here. */
    void cone(BlockPos at) { if (notes.add("cone|" + at.asLong())) setDirty(); }

    /** Whether one of them is standing within {@code r} blocks (those picked up since are forgotten). */
    boolean coned(ServerLevel L, BlockPos at, int r) {
        boolean[] yes = {false};
        if (notes.removeIf(n -> {
            if (!n.startsWith("cone|")) return false;
            BlockPos c = BlockPos.of(Long.parseLong(n.substring(5)));
            if (Math.hypot(c.getX() - at.getX(), c.getZ() - at.getZ()) > r) return false;
            if (!L.getBlockState(c).is(LotBlocks.SET_CONE)) return true;
            yes[0] = true;
            return false;
        })) setDirty();
        return yes[0];
    }

    /** The way in whose manhole back up is at this spot in the Potholes, or -1. */
    public int leaving(ServerLevel level, BlockPos pos) {
        if (level.dimension() == DIMENSION) for (int i = 0; i < count(); i++) if (Potholes.exitOf(level, i).equals(pos)) return i;
        return -1;
    }

    /** The Potholes entered by the manhole at this spot, or -1. */
    public int enteredAt(Level level, BlockPos pos) {
        String key = level.dimension().identifier() + "|" + pos.getX() + "|" + pos.getY() + "|" + pos.getZ();
        return entries.indexOf(key);
    }

    public ResourceKey<Level> entryDimension(int i) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.parse(entries.get(i).split("\\|")[0]));
    }

    public BlockPos entry(int i) {
        String[] p = entries.get(i).split("\\|");
        return new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
    }
}
