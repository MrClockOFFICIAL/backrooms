package net.lal.backrooms.momo.mind;

/**
 * What Momo can choose to do at a moment of decision, on top of her states. Which are open depends on the moment (approached,
 * stared down, mid-hunt, idle, lost them).
 */
public enum Tactic {
    /** Gone (her old answer to everything). */
    VANISH,
    /** Stays exactly where she is, staring, however close you come (for a while); she goes the moment you look away. */
    HOLD,
    /** Comes a few steps closer, slowly, then stops. */
    STEP_TOWARD,
    /** Turns her back on you and stands there. */
    TURN_AWAY,
    /** Walks off into another room without looking back. */
    WALK_OFF,
    /** Watches something else: a wall, a doorway, a computer, another creature, an empty corridor. */
    WATCH_ELSE,
    /** Comes for you. */
    HUNT,
    /** Mid-hunt: keeps going. */
    CONTINUE,
    /** Mid-hunt: stops dead and stands motionless. */
    STAND_STILL,
    /** Mid-hunt: turns round and walks away. */
    TURN_AROUND,
    /** Goes to where she thinks you've gone (from how you got away before). */
    INVESTIGATE,
    /** She can't find someone hiding near: she writes to them, so that their phone rings out. Never chosen by weight; see {@link Tactics#ringOut}. */
    RING_OUT,
    /** Walks straight at a player playing phonk, and stops it. Never chosen by weight; see {@link PhonkRage}. */
    SILENCE_IT
}
