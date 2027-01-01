package net.lal.backrooms.momo.client;

import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the model needs to animate Momo for one frame. */
public class MomoRenderState extends LivingEntityRenderState {
    public MomoState momoState = MomoState.OBSERVING;
    public boolean frozen;
    public int seed;
    /** Which of her looks this one wears. */
    public net.lal.backrooms.momo.config.MomoConfig.Look look = net.lal.backrooms.momo.config.MomoConfig.Look.REAL;
    /** Dancing to her song: how many beats in (or -1 when she isn't). */
    public float dance = -1;
    /** In a jumpscare, her pose for this moment ({@link MomoRig#scare}); otherwise null. */
    public float[] scare;
    /** 1 at the start of an attack swipe, falling to 0. */
    public float attack;
}
