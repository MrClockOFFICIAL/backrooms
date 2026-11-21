package net.lal.backrooms.bacteria.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class BacteriaRenderState extends LivingEntityRenderState {
    public boolean hunting;
    public net.lal.backrooms.bacteria.BacteriaVariant variant = net.lal.backrooms.bacteria.BacteriaVariant.COMMON;
    /** 1 at the start of an attack, falling to 0. */
    public float attack;
}
