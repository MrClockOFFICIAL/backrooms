package net.lal.backrooms.clock.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ClockManRenderState extends LivingEntityRenderState {
    public int kind, hat, mode, wear, tint = -1;
    public float seed, lean;
    public boolean kneel;
}
