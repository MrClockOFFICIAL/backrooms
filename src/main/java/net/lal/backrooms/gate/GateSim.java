package net.lal.backrooms.gate;

import java.util.random.RandomGenerator;

/**
 * How a Reality Displacement Device runs, apart from the world: four needles that drift, the strain they put on the ring when they
 * leave their green bands, and the steps from cold to open to shut (or to a failure). One {@link #second} call per second.
 */
public final class GateSim {
    public enum Phase { OFF, PRIMING, RUNNING, OPENING, OPEN, CLOSING, ALARM, WILD }

    public static final int POWER = 0, FIELD = 1, COOLING = 2, ALIGNMENT = 3, NEEDLES = 4;
    public static final int AMBER = 50, RED = 80, FAIL = 100;

    /** By tier: half the green band, how fast a needle drifts (a second), how far one push goes, how fast strain builds and falls. */
    static final double[] HALF = {8, 9, 10}, DRIFT = {1.5, 1.15, 0.8}, PUSH = {4, 5, 5}, GAIN = {0.30, 0.24, 0.18}, EASE = {2.0, 2.5, 3.5};
    /** Seconds: priming the pump, holding everything in band to open, to shut, to shut a hole that got away, and the alarm. */
    static final int[] PRIME = {6, 5, 4}, HOLD = {8, 7, 6}, SHUT = {4, 3, 2}, SEAL = {24, 20, 16};
    public static final int ALARM_SECONDS = 7;
    /** After it opens the needles barely move for this long: time to step through. */
    static final int[] CALM = {8, 12, 20};
    /** The shut-off timer's settings, in seconds, by tier (0: no timer; it stays open until somebody shuts it, or it fails). */
    public static final int[][] TIMERS = {{15, 20, 30, 0}, {20, 30, 45, 0}, {30, 45, 75, 0}};
    /** The longest of them that's safe with nobody at the computer (measured: under 1 in 200 bursts first). */
    public static final int[] SAFE = {20, 30, 45};

    public final double[] at = new double[NEEDLES], band = {60, 50, 55, 50}, drift = new double[NEEDLES];
    final int[] turn = new int[NEEDLES];
    public Phase phase = Phase.OFF;
    /** The hole is open and nothing is holding it: a failure left it, and it stays through OFF, PRIMING and RUNNING until it's sealed. */
    public boolean wild;
    public double strain;
    /** A coil tower each side: the field's drift is this much of what it was [DEFAULT]. */
    public boolean towers;
    static final double TOWERS = 0.5;
    /** Seconds into the present phase (or, opening and shutting, seconds held in band). */
    public int held;
    public int tier = 1;
    /** Seconds it has been open, and when it shuts by itself (0: never). */
    public int openFor, timer = 15;

    public boolean live() { return phase == Phase.RUNNING || phase == Phase.OPENING || phase == Phase.OPEN || phase == Phase.CLOSING; }

    /** There's a hole in the ring: what the picture, the teleport and the creatures all ask. */
    public boolean hole() { return wild || phase == Phase.OPEN || phase == Phase.CLOSING; }

    public double half() { return HALF[tier - 1]; }

    public boolean inBand(int n) { return Math.abs(at[n] - band[n]) <= half(); }

    public boolean steady() {
        for (int n = 0; n < NEEDLES; n++) if (!inBand(n)) return false;
        return true;
    }

    public int needed() {
        return switch (phase) {
            case PRIMING -> PRIME[tier - 1];
            case OPENING -> HOLD[tier - 1];
            case CLOSING -> wild ? SEAL[tier - 1] : SHUT[tier - 1];
            case ALARM -> ALARM_SECONDS;
            default -> 0;
        };
    }

    void go(Phase p) {
        phase = p;
        held = 0;
    }

    public boolean start(int tier, RandomGenerator r) {
        if (phase != Phase.OFF && phase != Phase.WILD) return false;
        this.tier = tier;
        for (int n = 0; n < NEEDLES; n++) {
            at[n] = 0;
            drift[n] = 0;
            turn[n] = 0;
            band[n] = 35 + r.nextInt(36);                                       // (a new place each time: it can't be learnt by heart)
        }
        at[ALIGNMENT] = r.nextBoolean() ? 8 : 92;
        strain = 0;
        go(Phase.PRIMING);
        return true;
    }

    /** One push of a needle, up or down. */
    public boolean push(int n, int way) {
        if (!live() || n < 0 || n >= NEEDLES) return false;
        at[n] = clamp(at[n] + Math.signum(way) * PUSH[tier - 1]);
        return true;
    }

    public boolean open() {
        if (phase != Phase.RUNNING || wild) return false;
        go(Phase.OPENING);
        return true;
    }

    public boolean close() {
        if (phase != Phase.OPEN && !(phase == Phase.RUNNING && wild)) return false;
        go(Phase.CLOSING);
        return true;
    }

    /** The switch. With a hole open and held, pulling it is a failure: nothing is left to hold it. */
    public void off() {
        if (phase == Phase.OPEN || phase == Phase.CLOSING && !wild) go(Phase.ALARM);
        else if (phase != Phase.ALARM) go(wild ? Phase.WILD : Phase.OFF);
    }

    /** One second. Returns true the moment it bursts. */
    public boolean second(RandomGenerator r, boolean fuel, boolean water) {
        switch (phase) {
            case OFF, WILD -> { strain = Math.max(0, strain - EASE[tier - 1]); return false; }
            case PRIMING -> {
                if (!water) { held = 0; return false; }
                if (++held >= needed()) go(Phase.RUNNING);
                return false;
            }
            case ALARM -> {
                strain = FAIL;
                if (++held < ALARM_SECONDS) return false;
                wild = true;
                go(Phase.WILD);
                return true;
            }
            default -> {}
        }
        if (phase == Phase.OPEN) {
            openFor++;
            if (timer > 0 && openFor >= timer) {                                  // the timer: a clean shut, whether or not anybody's there
                go(Phase.OFF);
                return false;
            }
        }
        double d = DRIFT[tier - 1] * (phase == Phase.RUNNING ? 0.6 : phase == Phase.OPEN && openFor <= CALM[tier - 1] ? 0.15 : 1);
        for (int n = 0; n < NEEDLES; n++) {
            if (--turn[n] <= 0) {
                turn[n] = 5 + r.nextInt(8);
                drift[n] = (r.nextBoolean() ? 1 : -1) * d * (0.5 + 0.5 * r.nextDouble());
            }
            at[n] = clamp(at[n] + drift[n] * (n == FIELD && towers ? TOWERS : 1));
        }
        if (at[POWER] > 5) at[COOLING] = clamp(at[COOLING] - 0.25 * d * at[POWER] / 60);       // (what the power heats, the water has to carry off)
        if (!fuel) at[POWER] = clamp(at[POWER] - 9);
        if (!water) at[COOLING] = clamp(at[COOLING] - 7);
        if (phase == Phase.RUNNING) {                                            // warming up: too much is what hurts it, not too little yet
            double over = 0;
            for (int n = 0; n < ALIGNMENT; n++) over += Math.max(0, at[n] - band[n] - half() - 6);
            strain = clamp(over > 0 ? strain + Math.min(5, over * GAIN[tier - 1]) : strain - EASE[tier - 1]);
        } else {
            double out = 0;
            for (int n = 0; n < NEEDLES; n++) out += Math.min(25, Math.max(0, Math.abs(at[n] - band[n]) - half()));
            strain = clamp(out > 0 ? strain + Math.min(7, 0.6 + out * GAIN[tier - 1]) : strain - EASE[tier - 1]);
            if (phase != Phase.OPEN) {
                if (steady()) held++;
                if (held >= needed()) {
                    if (phase == Phase.OPENING) {
                        go(Phase.OPEN);
                        openFor = 0;
                    }
                    else {
                        wild = false;
                        go(Phase.RUNNING);
                    }
                }
            }
        }
        if (strain >= FAIL) {
            if (hole() || phase == Phase.OPENING) go(Phase.ALARM);
            else go(wild ? Phase.WILD : Phase.OFF);                              // (nothing was open: it trips, and that's all)
        }
        return false;
    }

    static double clamp(double v) { return Math.max(0, Math.min(100, v)); }
}
