package net.lal.backrooms.scare.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** One thing drawn in a jumpscare: the creature, another of its kind, or a block (a tile, a balloon, a cake). None of them are ever in the world. */
public final class Actor {
    public final Entity entity;
    /** What it is, if it's a block. */
    public final BlockState block;
    /** Where its feet are; which way it faces. */
    public Vec3 at = Vec3.ZERO;
    public float yaw;
    /** Turned as a whole (upside down, on its side) and made bigger or smaller, about the point this many blocks above its feet. */
    public final Quaternionf turn = new Quaternionf();
    public float pivot, size = 1;
    /** The light on it: at least this much, and at most this much. */
    public int key, dim = 15;
    public boolean hidden;
    /** Which one it's in. */
    Scares.Play play;

    /** Never in the world, but renderers want a number: each has its own. */
    private static int numbers;

    private static void number(Entity e) { e.setId(-948_000 - (numbers = (numbers + 1) % 1000)); }

    public Actor(Entity e) { entity = e; block = null; number(e); }

    public Actor(ClientLevel l, BlockState b) {
        entity = new FallingBlockEntity(EntityTypes.FALLING_BLOCK, l);
        block = b;
        number(entity);
    }

    boolean plain() { return size == 1 && turn.w == 1; }
}
