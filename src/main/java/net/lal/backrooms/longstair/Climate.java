package net.lal.backrooms.longstair;

/** How hot or cold it is on a step, what the weather's doing there and when the next gust comes: the same for everyone there, on the server and on every screen. */
public final class Climate {
    private Climate() {}

    public enum Weather { CLEAR, WIND, ICE, CLOUD, ELECTRIC }

    /** Steps in a stretch of weather. */
    public static final int STRETCH = 5000;

    private static double chance(Num n, int salt) { return (n.hash(0x57A1L, salt) >>> 40) / (double) (1 << 24); }

    private static Num cell(Num n, int size) { return n.plus(-Math.floorMod(n.n(), (long) size)); }

    private static double smooth(double t) { t = Math.clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    /** Degrees, for the display. Up it only gets colder. Down, and in the Starting Room, it swings, and there the numbers run far past what it does to you. */
    public static double degrees(Num n, boolean room, long time) {
        double d = n.depth();
        if (!room && n.side() > 0) return 15 - 95 * Math.pow(d, 1.3) - (weather(n) == Weather.ICE ? 18 : 0);
        double base = room ? 15 : 13 - 10 * d;
        // a swing is a stretch of time (and down the stairs, a stretch of steps too): most are nothing; the change takes about ten seconds
        long len = room ? 1800 : (long) (2600 - 1700 * d), k = Math.floorDiv(time, len), in = time - k * len;
        Num at = room ? Num.ZERO : cell(n, 1440);
        double odds = room ? .4 : Math.max(0, d - .15) * .75, now = swing(at, k, odds), was = swing(at, k - 1, odds);
        return base + was + (now - was) * smooth(in / 200.);
    }

    private static double swing(Num at, long k, double odds) {
        double v = chance(at.plus(k * 977), 21), size = chance(at.plus(k * 977), 22);
        if (v >= odds) return 0;
        return v < odds / 2 ? -15 - 40 * size : 40 + 945 * size * size;
    }

    /** What the weather is on that stretch: nothing near the Starting Room, and more of it the further out. */
    public static Weather weather(Num n) {
        double d = n.depth();
        Num c = cell(n, STRETCH);
        if (d < .22 || chance(c, 31) > .15 + .5 * d) return Weather.CLEAR;
        double v = chance(c, 32);
        return v < .35 ? Weather.WIND : v < .6 ? n.side() > 0 ? Weather.ICE : Weather.WIND : v < .82 ? Weather.CLOUD : Weather.ELECTRIC;
    }

    /** A gust is one of these long in ticks: three seconds' warning, then the push. */
    public static final int WARN = 60, PUSH = 24;

    /** Ticks since the gust on this stretch began (0 to {@link #WARN} + {@link #PUSH}), or -1 while there's none. */
    public static int gust(Num n, long time) {
        Weather w = weather(n);
        if (n.depth() < .12) return -1;
        int every = w == Weather.WIND ? 340 : w == Weather.ICE || w == Weather.ELECTRIC ? 700 : 2400;
        Num c = cell(n, 720);
        long k = Math.floorDiv(time, (long) every);
        int from = (int) (chance(c.plus(k * 31), 41) * (every - WARN - PUSH)), t = (int) (time - k * every) - from;
        return t >= 0 && t < WARN + PUSH ? t : -1;
    }

    /** Which way that gust blows, in radians. */
    public static double way(Num n, long time) { return chance(cell(n, 720).plus(Math.floorDiv(time, 340L)), 42) * Math.PI * 2; }

    /** Blocks a tick it gives you, each tick of the push: it can take you a block or two near the Starting Room, and right off the step far out. */
    public static double force(Num n) { return .016 + .04 * n.depth(); }
}
