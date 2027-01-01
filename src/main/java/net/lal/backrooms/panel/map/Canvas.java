package net.lal.backrooms.panel.map;

import java.util.Arrays;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** One square of a map, as shapes: coloured rectangles, points and names. Shapes are in blocks from its corner; points and names are where they are in the world. */
public final class Canvas {
    /** The corner, and how wide a square it is. */
    public final int x0, z0, size;
    private int[] shapes = new int[768];
    private int n;
    private final ListTag points = new ListTag(), labels = new ListTag();

    public Canvas(int x0, int z0, int size) { this.x0 = x0; this.z0 = z0; this.size = size; }

    /** A rectangle, in blocks from the corner; what's outside the square is cut off. */
    public void fill(int x, int z, int w, int d, int argb) {
        if (x < 0) { w += x; x = 0; }
        if (z < 0) { d += z; z = 0; }
        w = Math.min(w, size - x);
        d = Math.min(d, size - z);
        if (w <= 0 || d <= 0 || argb >>> 24 == 0) return;
        if (n + 3 > shapes.length) shapes = Arrays.copyOf(shapes, shapes.length * 2);
        shapes[n++] = x << 16 | z;
        shapes[n++] = w << 16 | d;
        shapes[n++] = argb;
    }

    /** The same by its place in the world, both corners in it. */
    public void box(int ax, int az, int bx, int bz, int argb) { fill(ax - x0, az - z0, bx - ax + 1, bz - az + 1, argb); }

    /** Only its edge, {@code t} thick. */
    public void frame(int ax, int az, int bx, int bz, int t, int argb) {
        box(ax, az, bx, az + t - 1, argb);
        box(ax, bz - t + 1, bx, bz, argb);
        box(ax, az + t, ax + t - 1, bz - t, argb);
        box(bx - t + 1, az + t, bx, bz - t, argb);
    }

    public interface Colour { int at(int x, int z); }

    /** A colour for every column of a patch ({@code x, z} from the corner of this square), put together into as few rectangles as will do. 0: nothing there. */
    public void grid(int x, int z, int w, int d, Colour c) {
        int[][] g = new int[w][d];
        for (int i = 0; i < w; i++) for (int j = 0; j < d; j++) g[i][j] = c.at(x + i, z + j);
        for (int j = 0; j < d; j++) for (int i = 0; i < w; i++) {
            int k = g[i][j];
            if (k == 0) continue;
            int a = 1, b = 1;
            while (i + a < w && g[i + a][j] == k) a++;
            grow:
            for (; j + b < d; b++) for (int q = 0; q < a; q++) if (g[i + q][j + b] != k) break grow;
            for (int q = 0; q < a; q++) for (int r = 0; r < b; r++) g[i + q][j + r] = 0;
            fill(x + i, z + j, a, b, k);
        }
    }

    /** Somewhere worth a mark. {@code kind}: one of the source's {@link MapSource#kinds}. Left out if it isn't in this square. */
    public void point(String kind, String title, double x, double y, double z) { point(kind, title, x, y, z, false, null); }

    /** @param secret not for viewers. @param instead what viewers are told it is, if they're to see it at all */
    public void point(String kind, String title, double x, double y, double z, boolean secret, String instead) {
        if (x < x0 || z < z0 || x >= x0 + size || z >= z0 + size) return;
        CompoundTag t = new CompoundTag();
        t.putString("k", kind);
        t.putString("t", title);
        t.putDouble("x", x);
        t.putDouble("y", y);
        t.putDouble("z", z);
        if (secret) t.putBoolean("s", true);
        if (instead != null) t.putString("v", instead);
        points.add(t);
    }

    /** A name, its middle there, for a place about {@code wide} blocks across: only shown when there's room for it. */
    public void label(String text, double x, double z, int wide) {
        if (x < x0 || z < z0 || x >= x0 + size || z >= z0 + size) return;
        CompoundTag t = new CompoundTag();
        t.putString("t", text);
        t.putDouble("x", x);
        t.putDouble("z", z);
        t.putInt("w", wide);
        labels.add(t);
    }

    public CompoundTag done() {
        CompoundTag d = new CompoundTag();
        d.putIntArray("s", Arrays.copyOf(shapes, n));
        if (!points.isEmpty()) d.put("p", points);
        if (!labels.isEmpty()) d.put("l", labels);
        return d;
    }

    /** One tone lighter (above 1) or darker. */
    public static int shade(int argb, double by) {
        int r = (int) Math.clamp((argb >> 16 & 255) * by, 0, 255), g = (int) Math.clamp((argb >> 8 & 255) * by, 0, 255), b = (int) Math.clamp((argb & 255) * by, 0, 255);
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }
}
