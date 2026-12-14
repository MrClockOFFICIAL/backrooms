package net.lal.backrooms.bacteria.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class BacteriaRenderState extends LivingEntityRenderState {
    public boolean hunting;
    /** 1 at the start of an attack, falling to 0. */
    public float attack;
    /** Smoothed 0..1 amounts the model blends between: crawling, listening, noticing, an unnatural pause, searching, investigating, a howl, and a lean to one side (-1..1). */
    public float crawl, listen, notice, pause, search, investigate, howl, lean;
}
