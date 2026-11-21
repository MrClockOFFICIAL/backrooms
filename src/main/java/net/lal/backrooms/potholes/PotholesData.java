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
 * Every Potholes built in a world, saved with it (in the overworld's data): its number (which
 * fixes where in the Potholes dimension it is), the dimension and spot it was entered from (where
 * the Potholes Generator was used), and which of its chunks have been built so far.
 */
public class PotholesData extends SavedData {
    /** The Potholes dimension (one per world; each Potholes has its own square of it). */
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "potholes"));

    private static final Codec<PotholesData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("entries").forGetter(d -> d.entries),
            Codec.LONG.listOf().fieldOf("built").forGetter(d -> new ArrayList<>(d.built))
    ).apply(i, PotholesData::new));
    public static final SavedDataType<PotholesData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "potholes"), PotholesData::new, CODEC, null);

    /** "dimension|x|y|z" per Potholes, in index order: where it was entered from. */
    private final List<String> entries;
    private final Set<Long> built;

    public PotholesData() {
        this(new ArrayList<>(), new ArrayList<>());
    }

    private PotholesData(List<String> entries, List<Long> built) {
        this.entries = new ArrayList<>(entries);
        this.built = new HashSet<>(built);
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

    /** The Potholes this spot is in, or -1 (only in the Potholes dimension, only inside one's walls). */
    public int containing(Level level, BlockPos pos) {
        if (level.dimension() != DIMENSION) return -1;
        int i = Math.floorDiv(pos.getX(), PotholesGenerator.SPACING);
        if (i < 0 || i >= count()) return -1;
        BlockPos o = PotholesGenerator.originOf(i);
        if (pos.getX() - o.getX() >= PotholesGenerator.SIZE || pos.getZ() < o.getZ() || pos.getZ() >= o.getZ() + PotholesGenerator.SIZE) return -1;
        if (pos.getY() <= o.getY() - PotholesGenerator.UNDER || pos.getY() > o.getY() + PotholesGenerator.HEADROOM + 2) return -1;
        return i;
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

    public BlockPos spawn(int i) {
        return PotholesGenerator.spawnOf(i);
    }

    public boolean isBuilt(int chunkX, int chunkZ) {
        return built.contains(((long) chunkX << 32) | (chunkZ & 0xffffffffL));
    }

    public void markBuilt(int chunkX, int chunkZ) {
        built.add(((long) chunkX << 32) | (chunkZ & 0xffffffffL));
        setDirty();
    }

    public int builtCount() {
        return built.size();
    }
}
