package net.lal.backrooms.momo.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SlimeWalkerRenderState extends LivingEntityRenderState {
    /** 0 to 1 through a swipe. */
    public float attack;
    /** 0 standing tall, 0.5 stooping, 1 crouched right down. */
    public float crouch;
}
