package net.lal.backrooms.lodger.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class LodgerRenderState extends LivingEntityRenderState {
    /** {@link net.lal.backrooms.lodger.LodgerEntity} states: 0 stalking, 1 creeping, 2 warning, 3 falling, 4 on the floor, 5 climbing, 6 fleeing. */
    public int mode;
    /** Ticks in the current state. */
    public int stateAge;
    /** Distance crawled, in blocks (drives the gait), and a smoothed speed in blocks per tick. */
    public float crawl, speed;
    /** True for a few ticks after being hurt. */
    public boolean flinch;
}
