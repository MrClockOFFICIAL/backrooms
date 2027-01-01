package net.lal.backrooms.facility;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** One industrial door: a style in a size. Everything about where its leaves are is worked out here, the same for the server, the client and the tests. Lengths are in blocks. */
public record DoorKind(Style style, int w, int h) {
    /** {@code z0} to {@code z1}: how thick its leaves are, front to back through the frame. {@code words}: what's stencilled on a new one. */
    public enum Style {
        FACILITY(5, 11, "SEALED AREA", "SECTOR 4"), BOLTED(3, 13, "", ""), CHEVRON(4, 12, "", ""), BULKHEAD(2.5, 13.5, "BULKHEAD", "KEEP CLEAR"), BLAST(4, 12, "", ""), VAULT(3, 13, "", "");

        public final double z0, z1;
        public final String[] words;

        Style(double z0, double z1, String... words) { this.z0 = z0 / 16; this.z1 = z1 / 16; this.words = words; }

        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final List<DoorKind> ALL = new ArrayList<>();
    static {
        add(Style.FACILITY, "1x2 2x2 3x3");
        add(Style.BOLTED, "1x2 2x2 3x2 3x3 4x3 4x4");
        add(Style.CHEVRON, "1x2 2x2 3x3 4x3");
        add(Style.BULKHEAD, "2x2 3x3 4x3 4x4");
        add(Style.BLAST, "1x2 2x2 3x3");
        add(Style.VAULT, "3x3 4x4");
    }

    private static void add(Style s, String sizes) { for (String z : sizes.split(" ")) ALL.add(new DoorKind(s, z.charAt(0) - '0', z.charAt(2) - '0')); }

    public static DoorKind of(String id) {
        for (DoorKind k : ALL) if (k.id().equals(id)) return k;
        return ALL.get(4);
    }

    public String size() { return w + "x" + h; }

    public String id() { return style.id() + "_" + size(); }

    /** Whether it can be made to go up into the ceiling instead (chosen before it's first opened). */
    public boolean canLift() { return (style == Style.BOLTED || style == Style.FACILITY) && w == h && w >= 3; }

    public boolean big() { return w >= 4; }

    /** A part of the door that moves as one: what it covers when it's shut, and how far it goes. */
    public record Leaf(List<double[]> rects, double dx, double dy) {}

    private static final int ROWS = 4;

    /** Where the two halves of a chevron meet at this height, as far from the middle as this (to the right). */
    public double zigzag(double y) { return style != Style.CHEVRON || w == 1 ? 0 : Math.clamp((.36 - Math.abs(y / h - .5)) / .24, 0, 1) * w * .2; }

    public List<Leaf> leaves(boolean lift) {
        List<Leaf> l = new ArrayList<>();
        if (style == Style.VAULT) {
            List<double[]> r = new ArrayList<>();
            for (int i = 0; i < h * ROWS; i++) { double c = round(i); r.add(new double[]{w / 2.0 - c, i / (double) ROWS, w / 2.0 + c, (i + 1) / (double) ROWS}); }
            l.add(new Leaf(r, w, 0));
        } else if (lift && canLift()) l.add(new Leaf(List.<double[]>of(new double[]{0, 0, w, h}), 0, h));
        else if (w == 1) l.add(new Leaf(List.<double[]>of(new double[]{0, 0, w, h}), w, 0));
        else if (style == Style.CHEVRON) {
            List<double[]> a = new ArrayList<>(), b = new ArrayList<>();
            for (int i = 0; i < h * ROWS; i++) {
                double y0 = i / (double) ROWS, y1 = (i + 1) / (double) ROWS, m = w / 2.0 + zigzag((y0 + y1) / 2);
                a.add(new double[]{0, y0, m, y1});
                b.add(new double[]{m, y0, w, y1});
            }
            double far = w * .7;
            l.add(new Leaf(a, -far, 0));
            l.add(new Leaf(b, far, 0));
        } else {
            l.add(new Leaf(List.<double[]>of(new double[]{0, 0, w / 2.0, h}), -w / 2.0, 0));
            l.add(new Leaf(List.<double[]>of(new double[]{w / 2.0, 0, w, h}), w / 2.0, 0));
        }
        return l;
    }

    /** Half as wide as the round door is in one row of quarter blocks. */
    private double round(int row) {
        double y = Math.abs((row + .5) / ROWS - h / 2.0), r = w / 2.0;
        return Math.sqrt(Math.max(0, r * r - y * y));
    }

    /** What of the opening the frame itself fills (round a round door). */
    public List<double[]> fixed() {
        List<double[]> l = new ArrayList<>();
        if (style == Style.VAULT) for (int i = 0; i < h * ROWS; i++) {
            double c = round(i), y0 = i / (double) ROWS, y1 = y0 + 1.0 / ROWS;
            if (i == 0) c = w / 2.0;                                                                      // (nobody has to jump over the bottom of the ring)
            if (w / 2.0 - c < .06) continue;
            l.add(new double[]{0, y0, w / 2.0 - c, y1});
            l.add(new double[]{w / 2.0 + c, y0, w, y1});
        }
        return l;
    }

    /** What the leaves cover of the opening when they're {@code open} of the way (0 shut, 1 open): {x0, y0, x1, y1}. */
    public List<double[]> covered(boolean lift, double open) {
        List<double[]> out = new ArrayList<>();
        for (Leaf f : leaves(lift)) for (double[] r : f.rects) {
            double x0 = Math.max(0, r[0] + f.dx * open), x1 = Math.min(w, r[2] + f.dx * open), y0 = Math.max(0, r[1] + f.dy * open), y1 = Math.min(h, r[3] + f.dy * open);
            if (x1 - x0 > .004 && y1 - y0 > .004) out.add(new double[]{x0, y0, x1, y1});
        }
        return out;
    }
}
