package net.lal.backrooms.longstair;

/**
 * A step's number. The number itself is a {@code long}, as the level's name says; going past either end of it wraps round, as Java's do, and {@code lap}
 * counts how often that has happened (0 on the real staircase, -1 once you have gone down past {@link Long#MIN_VALUE}), so that a wrapped number is never
 * mistaken for the real one.
 */
public record Num(int lap, long n) implements Comparable<Num> {
    public static final Num ZERO = new Num(0, 0);
    /** The last step: 2,000 short of the end of a long. */
    public static final Num TOP = new Num(0, Long.MAX_VALUE - 2000);

    public Num plus(long d) {
        long r = n + d;
        int l = lap;
        if (((n ^ r) & (d ^ r)) < 0) l += d > 0 ? 1 : -1;                              // (over the end)
        return new Num(l, r);
    }

    /** Steps from {@code o} up to this one; {@link Long#MAX_VALUE} or {@link Long#MIN_VALUE} if that's more than a long can say. */
    public long minus(Num o) {
        long r = n - o.n;
        boolean over = ((n ^ o.n) & (n ^ r)) < 0;
        int laps = lap - o.lap + (over ? n > o.n ? 1 : -1 : 0);
        return laps == 0 ? r : laps > 0 ? Long.MAX_VALUE : Long.MIN_VALUE;
    }

    /** Which of a turn's 72 steps it is. (2^64 is 16 more than a multiple of 72: the pattern has to carry on over the end.) */
    public int inTurn() { return (int) Math.floorMod(Math.floorMod(n, 72L) + 16L * Math.floorMod(lap, 9), 72L); }

    public boolean real() { return lap == 0; }

    /** How many digits' worth of steps from the Starting Room, 0 to 1 (1: the end of a long, and everything past it). */
    public double depth() { return lap != 0 ? 1 : Math.min(1, Math.log10(1 + Math.abs((double) n)) / 18.96488973); }

    /** Up is 1, down is -1: which way from the Starting Room, whatever the number says. */
    public int side() { return lap != 0 ? Integer.signum(lap) : Long.signum(n); }

    /** A number that is the same for everyone at this step, every time. */
    public long hash(long seed, int salt) {
        long h = seed ^ salt * 0x9E3779B97F4A7C15L;
        h = (h ^ n) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 31 ^ lap) * 0x94D049BB133111EBL;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        return h ^ h >>> 32;
    }

    public String text() { return String.format(java.util.Locale.ROOT, "%,d", n); }

    @Override
    public int compareTo(Num o) { return lap != o.lap ? Integer.compare(lap, o.lap) : Long.compare(n, o.n); }
}
