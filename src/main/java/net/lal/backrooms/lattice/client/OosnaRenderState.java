package net.lal.backrooms.lattice.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the model needs to pose Oosna for one frame. */
public class OosnaRenderState extends LivingEntityRenderState {
    /** 0 to 1: the belly's glow, and how far the tentacles have drifted towards the player he watches. */
    public float glow, reach;
    /** Where that player is, as a yaw (radians) relative to the way his body faces, and how far above him (radians of pitch). */
    public float relYaw, relPitch;
    /** 1 falling to 0: a tentacle twitch, and a flinch. */
    public float twitch, flinch;
    public boolean watching;
    /** 0 still, 1 walking, 2 running; and the stride's phase and strength (from his real movement, or forced while a gait is set and he is not moving: tests). */
    public int gait;
    /** 0 to 1: tentacles drawn into his back; and whether (and by which tentacle, 0 or 1) he holds something. */
    public float retract;
    public int grabSide = -1;
    public float stridePos, strideSpeed;
    public int seed;
    /** The tentacle in flight or holding: which one (0 his right, 1 left), and its shoulder and tip as offsets from his feet in world axes (blocks). */
    public boolean lash;
    public int lashSide;
    public double shX, shY, shZ, tipX, tipY, tipZ;
}
