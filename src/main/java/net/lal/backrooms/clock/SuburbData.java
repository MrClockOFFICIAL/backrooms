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
    private static final Codec<SuburbData> CODEC = Codec.STRING.listOf().xmap(SuburbData::new, d -> d.encode());
    public static final SavedDataType<SuburbData> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "suburb_cells"), SuburbData::new, CODEC, null);
    private final Set<Long> done = new HashSet<>();
    /** Places residents use: kind ("home", "shop", "police", "base", "gate", "park") with the block in front of the door. */
    public record Point(String kind, net.minecraft.core.BlockPos pos) {}
    private final java.util.List<Point> points = new java.util.ArrayList<>();

    public SuburbData() {}

    private SuburbData(List<String> l) {
        for (String e : l) {
            String[] a = e.split("\\|");
            if (a[0].equals("m")) claimed.add(Long.parseLong(a[1]));
            else if (a[0].equals("c")) done.add(key(Integer.parseInt(a[1]), Integer.parseInt(a[2])));
            else points.add(new Point(a[0], new net.minecraft.core.BlockPos(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]))));
        }
    }

    private List<String> encode() {
        List<String> out = new java.util.ArrayList<>();
        for (long k : claimed) out.add("m|" + k);
        for (long k : done) out.add("c|" + (int) (k >> 32) + "|" + (int) k);
        for (Point p : points) out.add(p.kind + "|" + p.pos.getX() + "|" + p.pos.getY() + "|" + p.pos.getZ());
        return out;
    }

    private final Set<Long> claimed = new HashSet<>();

    public boolean claimed(net.minecraft.core.BlockPos p) {
        return claimed.contains(p.asLong());
    }

    public void claim(net.minecraft.core.BlockPos p) {
        if (claimed.add(p.asLong())) setDirty();
    }

    public void addPoint(String kind, net.minecraft.core.BlockPos pos) {
        points.add(new Point(kind, pos));
        setDirty();
    }

    /** Whether a position is inside the walls of any recorded house; null when no house box is recorded nearby (old worlds). */
    public Boolean insideHouse(net.minecraft.core.BlockPos q, int searchR) {
        boolean any = false;
        for (Point p : points) {
            if (!p.kind.startsWith("hbox:") || Math.abs(p.pos.getX() - q.getX()) > searchR || Math.abs(p.pos.getZ() - q.getZ()) > searchR) continue;
            String[] a = p.kind.split(":");
            any = true;
            if (q.getX() >= p.pos.getX() && q.getX() <= Integer.parseInt(a[1]) && q.getY() >= p.pos.getY() - 1 && q.getY() <= Integer.parseInt(a[2]) && q.getZ() >= p.pos.getZ() && q.getZ() <= Integer.parseInt(a[3])) return true;
        }
        return any ? false : null;
    }

    /** Points of a kind within {@code r} blocks (horizontally) of a position. */
    public List<Point> near(String kind, net.minecraft.core.BlockPos at, int r) {
        List<Point> out = new java.util.ArrayList<>();
        for (Point p : points) if (p.kind.equals(kind) && Math.abs(p.pos.getX() - at.getX()) <= r && Math.abs(p.pos.getZ() - at.getZ()) <= r) out.add(p);
        return out;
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
