package net.lal.backrooms.clock;

/** Draws the plan of a town without the game: {@code java ... TownPlanMap <seed> <out.ppm>}. For looking at while building; ships nothing. */
final class TownPlanMap {
    private static final int[] COL = {0x96b060, 0xa8b888, 0x4a4a4e, 0xded6be, 0xbab8b0, 0xa09e96, 0xcec0a4, 0x5c8caa, 0x94b06e, 0xaa926c, 0, 0x3c3c3c, 0xffd060, 0x967438, 0xb8b4a6};

    public static void main(String[] a) throws Exception {
        long t = System.nanoTime();
        TownPlan p = TownPlan.of(Long.parseLong(a[0]));
        System.out.println("ms " + (System.nanoTime() - t) / 1000000 + " lots " + p.lots.size() + " lamps " + p.lamps.size() + " things " + p.things.size());
        int H = TownPlan.half(), n = 2 * H;
        byte[] o = new byte[n * n * 3];
        for (int x = -H; x < H; x++) for (int z = -H; z < H; z++) {
            byte g = p.ground(x, z);
            int c = COL[g];
            if (g == TownPlan.HOUSE) c = java.awt.Color.HSBtoRGB(p.lot(x, z).type().ordinal() * .137f % 1, .55f, .85f);
            int i = ((z + H) * n + x + H) * 3;
            o[i] = (byte) (c >> 16); o[i + 1] = (byte) (c >> 8); o[i + 2] = (byte) c;
        }
        for (TownPlan.Lot l : p.lots) { int i = ((l.doorZ() + H) * n + l.doorX() + H) * 3; o[i] = o[i + 1] = o[i + 2] = 0; }
        for (TownPlan.Thing q : p.things) if (q.kind() < 5) for (int e = -1; e <= 1; e++) for (int f = -1; f <= 1; f++) { int i = ((q.z() + f + H) * n + q.x() + e + H) * 3; o[i] = 40; o[i + 1] = 90; o[i + 2] = 40; }
        for (TownPlan.Lamp q : p.lamps) { int i = ((q.z() + H) * n + q.x() + H) * 3; o[i] = (byte) 255; o[i + 1] = (byte) 255; o[i + 2] = 0; }
        try (var f = new java.io.FileOutputStream(a[1])) { f.write(("P6 " + n + " " + n + " 255\n").getBytes()); f.write(o); }
        var m = new java.util.TreeMap<String, Integer>();
        for (TownPlan.Lot l : p.lots) m.merge(l.hour() + " " + l.type(), 1, Integer::sum);
        System.out.println(m);
        var seen = p.flood();
        int bad = 0, dead = 0;
        for (TownPlan.Lot l : p.lots) if (!p.reached(seen, l.doorX(), l.doorZ())) { bad++; if (bad < 5) System.out.println("no way to " + l); }
        System.out.println("doors with no way to them " + bad);
    }
}
