package net.lal.backrooms.level94.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class AnimationRenderState extends LivingEntityRenderState {
    public int variant, seed;
    /** 0 to 1: ducked under something, running at you, staring. */
    public float duck, rush, stare;
    /** 1 in the death jumpscare: both arms coming round at you from the sides. */
    public float grab;
    public boolean frozen;
}
