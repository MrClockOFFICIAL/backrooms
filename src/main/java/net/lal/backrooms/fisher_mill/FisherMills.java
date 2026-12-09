package net.lal.backrooms.fisher_mill;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every Fisher Mill in a dimension, saved with the world: where its two crawl holes are
 * (the one in the wall outside, the one inside the mill) and the box the mill fills.
 */
public class FisherMills extends SavedData {
    private static final Codec<FisherMills> CODEC = Codec.INT.listOf().listOf().xmap(FisherMills::new, m -> m.mills);
    public static final SavedDataType<FisherMills> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "fisher_mills"), FisherMills::new, CODEC, null);

    /** Each: outX, outY, outZ, outFacing, inX, inY, inZ, inFacing, x0, y0, z0, x1, y1, z1. */
    private final List<List<Integer>> mills;

    public FisherMills() {
        this(new ArrayList<>());
    }

    private FisherMills(List<List<Integer>> mills) {
        this.mills = new ArrayList<>(mills);
    }

    public static FisherMills get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public void add(BlockPos out, Direction outFacing, BlockPos in, Direction inFacing, BlockPos min, BlockPos max) {
        mills.add(List.of(out.getX(), out.getY(), out.getZ(), outFacing.ordinal(), in.getX(), in.getY(), in.getZ(), inFacing.ordinal(),
                min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ()));
        setDirty();
    }

    /** Where a crawl hole leads: the spot in front of the hole at the other end, and which way to face. Null if it's no mill's. */
    public Exit exitFor(BlockPos hole) {
        for (List<Integer> m : mills) {
            BlockPos out = new BlockPos(m.get(0), m.get(1), m.get(2)), in = new BlockPos(m.get(4), m.get(5), m.get(6));
            if (hole.equals(out)) return new Exit(in, Direction.values()[m.get(7)]);
            if (hole.equals(in)) return new Exit(out, Direction.values()[m.get(3)]);
        }
        return null;
    }

    public record Exit(BlockPos hole, Direction facing) {
        /** Where you come out: on your feet, just in front of the hole. */
        public BlockPos arrival() {
            return hole.relative(facing);
        }
    }

    public boolean inside(Entity e) {
        return inside(e.getX(), e.getY(), e.getZ());
    }

    public boolean inside(double x, double y, double z) {
        for (List<Integer> m : mills)
            if (x >= m.get(8) && x <= m.get(11) + 1 && y >= m.get(9) && y <= m.get(12) + 1
                    && z >= m.get(10) && z <= m.get(13) + 1) return true;
        return false;
    }

    /** In one of a mill's two basements (the two floors under its ground floor). */
    public boolean inBasement(double x, double y, double z) {
        for (List<Integer> m : mills)
            if (x >= m.get(8) && x <= m.get(11) + 1 && y >= m.get(9) && y < m.get(9) + 2 * FisherMillGenerator.FH
                    && z >= m.get(10) && z <= m.get(13) + 1) return true;
        return false;
    }

    public static boolean inBasement(ServerLevel level, Entity e) {
        return get(level).inBasement(e.getX(), e.getY(), e.getZ());
    }

    public static boolean inMill(ServerLevel level, Entity e) {
        return get(level).inside(e);
    }

    /** Every mill's lowest corner (its den is worked out from it: {@link FisherMillGenerator#denDoorFrom}). */
    public List<BlockPos> mins() {
        List<BlockPos> out = new ArrayList<>();
        for (List<Integer> m : mills) out.add(new BlockPos(m.get(8), m.get(9), m.get(10)));
        return out;
    }

    /** The nearest crawl hole (in or out of any mill) to {@code at}, or null if there are none. */
    public BlockPos nearestHole(BlockPos at) {
        BlockPos best = null;
        for (List<Integer> m : mills)
            for (int i : new int[]{0, 4}) {
                BlockPos h = new BlockPos(m.get(i), m.get(i + 1), m.get(i + 2));
                if (best == null || h.distSqr(at) < best.distSqr(at)) best = h;
            }
        return best;
    }

    public int count() {
        return mills.size();
    }
}
