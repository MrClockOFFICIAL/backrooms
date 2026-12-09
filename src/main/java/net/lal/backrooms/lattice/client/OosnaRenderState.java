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
    public int seed;
}
