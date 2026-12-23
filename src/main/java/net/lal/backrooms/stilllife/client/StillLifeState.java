package net.lal.backrooms.stilllife.client;

import net.lal.backrooms.stilllife.StillTraits;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

public class StillLifeState extends HumanoidRenderState {
    public StillTraits traits;
    public Identifier texture;
    public boolean slim, dead, waving;
    /** What it is doing, how it stands, and for how long (ticks, with the part of one). */
    public int act, stance;
    public float actAge, tilt, time;
    /** 0..1: how far a slow grab has come. */
    public float reach;
}
