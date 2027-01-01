package net.lal.backrooms.collective.client;

import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class WallflowerRenderState extends LivingEntityRenderState {
    /** 0 hidden (never drawn: the world holds its block), 1 crouched (a block on legs), 2 awake (the tall figure with its block unfolded on its back). */
    public int form = 2;
    public final MovingBlockRenderState block = new MovingBlockRenderState();
    public boolean hasBlock;
    /** 0 folded up as it was in the wall, 1 standing. */
    public float unfold = 1;
    /** The figure takes the colour of the block it copies (ARGB). */
    public int tint = 0xFFFFFFFF;
    /** 0..1 from the creature's id: its own cadence, lean and drift. */
    public float seed;
}
