package net.lal.backrooms.lattice.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What {@link OosnaRig} needs to pose Oosna for one frame. */
public class OosnaRenderState extends LivingEntityRenderState {
    /** 0 to 1: how far the tentacles have leaned towards whoever he watches. */
    public float reach;
    /** Where they are, as a yaw (radians, clockwise from the way his body faces), and how far above him (radians of pitch). */
    public float relYaw, relPitch;
    /** 1 falling to 0: a tentacle twitch, and a flinch. */
    public float twitch, flinch;
    public boolean watching;
    /** 0 to 1 each: how much he is walking, running, crawling, climbing; and how many strides he has gone. */
    public float walk, run, crawl, climb, stride;
    /** 0 to 1: tentacles drawn into his back. */
    public float retract;
    public int seed;
    /** Only in the picture of him that kills you: his tentacles come round the sides of it; 0 to 1, from shut over his face to open. Below 0: not that. */
    public float scare = -1;
    /** The tentacle in flight or holding: how much it is, how much it's round what it caught (which is {@code girth} sixteenths from its middle to its side), which one (0 his right, 1 left), and its shoulder and tip as offsets from his feet in world axes (blocks). */
    public float lash, hold, girth;
    public int lashSide;
    public double shX, shY, shZ, tipX, tipY, tipZ;
}
