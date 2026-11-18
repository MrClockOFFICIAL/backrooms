package net.lal.backrooms.momo.ai;

/** Momo's behavioural states. The ordinal is synced to clients to drive animation. */
public enum MomoState {
    /** Stands still at a distance (often the far end of a hallway) and watches. */
    OBSERVING,
    /** Follows the player's general location from out of sight, freezing when looked at. */
    STALKING,
    /** Actively chases and attacks. */
    HUNTING,
    /** A brief pause, then she is simply gone. */
    VANISHING;

    public static MomoState byId(int id) {
        MomoState[] v = values();
        return v[Math.max(0, Math.min(id, v.length - 1))];
    }
}
