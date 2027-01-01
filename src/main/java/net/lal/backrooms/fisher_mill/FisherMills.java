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

    /** Each: outX, outY, outZ, outFacing, inX, inY, inZ, inFacing, x0, y0, z0, x1, y1, z1; then, since Beta 1.3, the layout's number and the basement's height.
     * One with only the first fourteen is an old mill: ten floors of 7, two basements under them. */
    private final List<List<Integer>> mills;
    /** The layout new mills are built to. Old records keep their own numbers: 1, never written down. */
    public static final int LAYOUT = 3;
    private static final int OLD_FH = 7;

    private static int layout(List<Integer> m) {
        return m.size() > 14 ? m.get(14) : 1;
    }

    /** The lowest block of a mill: since layout 3 the giant rooms go down past the basement's floor. */
    private static int low(List<Integer> m) {
        return m.get(9) - (layout(m) > 2 ? MillPlant.PIT : 0);
    }

    /** How far a mill's ground floor is above its lowest corner. */
    private static int under(List<Integer> m) {
        return m.size() > 15 ? m.get(15) : 2 * OLD_FH;
    }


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
                min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ(), LAYOUT, MillLayout.BASEMENT));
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
            if (x >= m.get(8) && x <= m.get(11) + 1 && y >= low(m) && y <= m.get(12) + 1
                    && z >= m.get(10) && z <= m.get(13) + 1) return true;
        return false;
    }

    /** In a mill's basement (either of the two an old mill has). */
    public boolean inBasement(double x, double y, double z) {
        for (List<Integer> m : mills)
            if (x >= m.get(8) && x <= m.get(11) + 1 && y >= low(m) && y < m.get(9) + under(m)
                    && z >= m.get(10) && z <= m.get(13) + 1) return true;
        return false;
    }

    public static boolean inBasement(ServerLevel level, Entity e) {
        return get(level).inBasement(e.getX(), e.getY(), e.getZ());
    }

    public static boolean inMill(ServerLevel level, Entity e) {
        return get(level).inside(e);
    }

    /** Where the door of Momo's den is, in every mill (in an old one the muddy basement is the upper of two). */
    public List<BlockPos> denDoors() {
        List<BlockPos> out = new ArrayList<>();
        for (List<Integer> m : mills) out.add(FisherMillGenerator.denDoor(m.get(8), m.get(9) + under(m) - OLD_FH, m.get(10)));
        return out;
    }

    /** Whether something with its feet here would be somewhere you can really be: not on a roof, nor in the sealed parts (an old mill has none). */
    public boolean inRoom(BlockPos p) {
        for (List<Integer> m : mills)
            if (p.getX() >= m.get(8) && p.getX() <= m.get(11) && p.getY() >= low(m) && p.getY() <= m.get(12) && p.getZ() >= m.get(10) && p.getZ() <= m.get(13))
                return layout(m) == 1 || MillLayout.real(p.getX() - m.get(8), p.getY() - m.get(9) - under(m), p.getZ() - m.get(10));
        return false;
    }

    /** Where the ground floor's lowest corner is, of every mill built to the new layout. */
    public List<BlockPos> origins() {
        List<BlockPos> out = new ArrayList<>();
        for (List<Integer> m : mills) if (layout(m) > 1) out.add(new BlockPos(m.get(8), m.get(9) + under(m), m.get(10)));
        return out;
    }

    /** Where the ground floor's lowest corner is, of the mill {@code p} is in; null if it's in none, or in one from before Beta 1.3. */
    public BlockPos origin(BlockPos p) {
        for (List<Integer> m : mills)
            if (layout(m) > 1 && p.getX() >= m.get(8) && p.getX() <= m.get(11) && p.getY() >= low(m) && p.getY() <= m.get(12) && p.getZ() >= m.get(10) && p.getZ() <= m.get(13))
                return new BlockPos(m.get(8), m.get(9) + under(m), m.get(10));
        return null;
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
