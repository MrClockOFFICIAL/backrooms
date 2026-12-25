package net.lal.backrooms.longstair;

/** The mist between the steps: how thick it is at a step, the same for everyone there at the same moment. It drifts slowly up the shaft. */
public final class Mist {
    private Mist() {}

    /** Steps from one bank's middle to where the next could be: three turns. */
    private static final int BANK = 216;
    private static final long SEED = 0x4D495354L;

    /** 0 (clear) to 1 (you can't see the step after next). Mostly it's thin: about one stretch in six has a bank in it. */
    public static double at(Num step, long time) {
        Num n = step.plus(-(time / 10));                                                 // (a block a second)
        int k = (int) Math.floorMod(n.n(), (long) BANK);
        Num cell = n.plus(-k);
        double t = k / (double) BANK;
        t = t * t * (3 - 2 * t);
        double m = bank(cell) * (1 - t) + bank(cell.plus(BANK)) * t;
        return Climate.weather(step) == Climate.Weather.CLOUD ? Math.max(m, .8) : m;                 // (a cloud, for thousands of steps)
    }

    private static double bank(Num cell) {
        double v = (cell.hash(SEED, 5) >>> 40) / (double) (1 << 24);
        return v > .84 ? .75 + (v - .84) * 1.5 : v * v * .32;
    }
}
