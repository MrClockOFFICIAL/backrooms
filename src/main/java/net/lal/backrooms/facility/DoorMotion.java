package net.lal.backrooms.facility;

/**
 * How a door goes: told to open, what locks it draws back, the seal cracks, and it slides, slow at first and slow at the end; shutting is the same
 * backwards, with a slam. Told to turn round half way, it brakes and goes back from where it is. The server and every client each work it out from
 * the same few numbers, a tick at a time, so only the moments it's told something are ever sent.
 */
public final class DoorMotion {
    /** What just happened: for the sounds, the dust and the lights. */
    public enum Did { NOTHING, UNLOCK, CRACK, SLIDE, STOP_OPEN, SLAM, LOCKED, TURN }

    public boolean want;
    /** 1 when what locks it is drawn right back. */
    public double bolts;
    /** 0 shut, 1 open. */
    public double at, speed;
    /** Ticks still to wait with the seal cracked. */
    public int hold;
    /** Ticks since it last came to a stop. */
    public int since = 1000;

    public static final int CRACK = 3;
    static final double AJAR = .02;

    static int unlock(int total) { return Math.clamp(Math.round(total * .28f), 5, 16); }

    public boolean shut() { return at <= 0 && !want; }
    public boolean still() { return want ? at >= 1 && since > 12 : at <= 0 && bolts <= 0 && since > 12; }
    public boolean moving() { return want ? at < 1 : at > 0 || bolts > 0; }

    public Did step(int total) { return step(total, unlock(total)); }

    public Did step(int total, int u) {
        since = Math.min(1000, since + 1);
        double n = Math.max(4, total - u - CRACK), top = 1 / (n * .7), a = top / (n * .3);
        if (want) {
            if (at <= 0 && bolts < 1) {
                boolean first = bolts <= 0;
                bolts = Math.min(1, bolts + 1.0 / u);
                if (bolts > .9999) { bolts = 1; at = AJAR; speed = 0; hold = CRACK; return Did.CRACK; }
                return first ? Did.UNLOCK : Did.NOTHING;
            }
            bolts = 1;
            if (hold > 0) return --hold == 0 ? Did.SLIDE : Did.NOTHING;
            if (at >= 1) return Did.NOTHING;
            boolean back = speed < 0;
            go(Math.min(top, Math.sqrt(2 * a * Math.max(0, 1 - at)) + a * .1), a);
            if (at >= 1 - 1e-6) { at = 1; speed = 0; since = 0; return Did.STOP_OPEN; }
            return back && speed >= 0 ? Did.TURN : Did.NOTHING;
        }
        hold = 0;
        if (at > 0) {
            boolean back = speed > 0;
            go(-Math.min(top, Math.max(top * .6, Math.sqrt(2 * a * at))), a);                                   // it doesn't slow down much: it slams
            if (at <= 1e-6) { at = 0; speed = 0; since = 0; return Did.SLAM; }
            return back && speed <= 0 ? Did.TURN : Did.NOTHING;
        }
        if (bolts > 0) {
            bolts = Math.max(0, bolts - 1.0 / u);
            if (bolts < 1e-4) { bolts = 0; since = 0; return Did.LOCKED; }
        }
        return Did.NOTHING;
    }

    private void go(double to, double a) {
        speed += Math.clamp(to - speed, -a * 2.2, a * 2.2) * (Math.signum(to) == Math.signum(speed) || speed == 0 ? 1 / 2.2 : 1);      // (brakes harder than it pulls away)
        at = Math.clamp(at + speed, 0, 1);
    }

    /** Where it's drawn: a small bounce as it comes to rest. */
    public double drawn() {
        if (at >= 1 && since < 10) return 1 - .018 * Math.abs(Math.sin(since * .9)) * Math.exp(-since * .45);
        if (at <= 0 && since < 8 && bolts > 0) return .006 * Math.abs(Math.sin(since * 1.1)) * Math.exp(-since * .5);
        return at;
    }

    public void copy(DoorMotion m) { want = m.want; bolts = m.bolts; at = m.at; speed = m.speed; hold = m.hold; since = m.since; }
}
