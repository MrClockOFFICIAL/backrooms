package net.lal.backrooms.lodger.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class LodgerRenderState extends LivingEntityRenderState {
    /** 0 stalking, 1 creeping overhead, 2 dropped on its feet, 3 climbing away. */
    public int mode;
}
