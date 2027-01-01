package net.lal.backrooms.level1.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class SmilerRenderState extends LivingEntityRenderState {
    public boolean chasing;
    public int seed;
    /** How far its mouth is open (0 shut, 1 as it rushes). */
    public float open;
}
