package net.lal.backrooms.scare;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.level94.AnimationEntity;
import net.lal.backrooms.fisher_mill.SlimeBlobEntity;
import net.lal.backrooms.fisher_mill.SlimeWalkerEntity;
import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * When Momo, the Bacteria (any kind), an Animation, the Fisher Mill Lifeform or the blob kills a
 * player, that player's screen gets the jumpscare: the creature lunging up into their face (drawn on
 * the client, see {@code client.DeathJumpscareClient}). Momolings don't do it.
 */
public final class DeathJumpscares {
    private DeathJumpscares() {}

    /** Test hook: the last jumpscare sent. */
    public static volatile JumpscarePayload lastSent;

    public static boolean scares(Entity e) {
        return e instanceof MomoEntity || e instanceof BacteriaEntity || e instanceof AnimationEntity || e instanceof SlimeWalkerEntity || e instanceof SlimeBlobEntity
                || e instanceof net.lal.backrooms.level1.SmilerEntity
                || e instanceof net.lal.backrooms.collective.WallflowerEntity
                || e instanceof net.lal.backrooms.lattice.OosnaEntity
                || e instanceof net.lal.backrooms.lodger.LodgerEntity;
    }

    public static JumpscarePayload payloadFor(Entity killer) {
        int variant = 0;
        if (killer instanceof BacteriaEntity b) variant = b.variant().ordinal();
        else if (killer instanceof AnimationEntity a) variant = a.getVariant();
        return new JumpscarePayload(BuiltInRegistries.ENTITY_TYPE.getKey(killer.getType()).toString(), variant);
    }

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(JumpscarePayload.TYPE, JumpscarePayload.CODEC);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayer p)) return;
            Entity killer = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
            if (killer == null || !scares(killer)) return;
            JumpscarePayload payload = payloadFor(killer);
            lastSent = payload;
            ServerPlayNetworking.send(p, payload);
        });
    }
}
