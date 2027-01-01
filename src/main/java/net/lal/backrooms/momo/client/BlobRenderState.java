package net.lal.backrooms.momo.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class BlobRenderState extends LivingEntityRenderState {
    /** 0 to 1: how grown the blob is. */
    public float grown = 1;
    /** 0 to 1: how far it has split open and sunk, after it's burst. */
    public float split;
}
