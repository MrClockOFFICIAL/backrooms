package net.lal.backrooms.momo.client;

import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the model needs to animate Momo for one frame. */
public class MomoRenderState extends LivingEntityRenderState {
    public MomoState momoState = MomoState.OBSERVING;
    public boolean frozen;
    public int seed;
    /** Her original look (Alpha and Beta 1.0) rather than the new one. */
    public boolean classic;
    /** Dancing to her song: how many beats in (or -1 when she isn't). */
    public float dance = -1;
    /** 1 at the start of an attack swipe, falling to 0. */
    public float attack;
}
