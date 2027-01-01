package net.lal.backrooms.scare;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.collective.WallflowerEntity;
import net.lal.backrooms.fisher_mill.SlimeBlobEntity;
import net.lal.backrooms.fisher_mill.SlimeWalkerEntity;
import net.lal.backrooms.fun.PartygoerEntity;
import net.lal.backrooms.lattice.OosnaEntity;
import net.lal.backrooms.level1.SmilerEntity;
import net.lal.backrooms.level94.AnimationEntity;
import net.lal.backrooms.level94.DeathmothEntity;
import net.lal.backrooms.level94.KingEntity;
import net.lal.backrooms.level94.RoboManEntity;
import net.lal.backrooms.lodger.LodgerEntity;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.fisher_mill.MomolingEntity;
import net.lal.backrooms.potholes.DustStorm;
import net.lal.backrooms.stilllife.StillLifeEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * When one of the backrooms' creatures kills a player, that player sees it happen: a scene of the creature's own (played on the client, see
 * {@code scare.client.Scares}). So does the dust storm, which is nobody. Not Greeters (they don't kill), Ouroboros workers or the clock guys.
 */
public final class DeathJumpscares {
    private DeathJumpscares() {}

    /** Test hook: the last jumpscare sent. */
    public static volatile JumpscarePayload lastSent;

    /** What the dust storm is called here: there's no such creature. */
    public static final String STORM = BackroomsMod.MOD_ID + ":dust_storm";

    /** Everything that kills with a scene, by name. */
    public static final Map<String, Predicate<Entity>> KILLERS = new LinkedHashMap<>();

    static {
        KILLERS.put("momo", e -> e instanceof MomoEntity);
        KILLERS.put("momoling", e -> e instanceof MomolingEntity);
        KILLERS.put("bacteria", e -> e instanceof BacteriaEntity);
        KILLERS.put("animation", e -> e instanceof AnimationEntity && !(e instanceof KingEntity));
        KILLERS.put("king", e -> e instanceof KingEntity);
        KILLERS.put("robo_man", e -> e instanceof RoboManEntity);
        KILLERS.put("deathmoth", e -> e instanceof DeathmothEntity);
        KILLERS.put("lifeform", e -> e instanceof SlimeWalkerEntity);
        KILLERS.put("smiler", e -> e instanceof SmilerEntity);
        KILLERS.put("wallflower", e -> e instanceof WallflowerEntity);
        KILLERS.put("oosna", e -> e instanceof OosnaEntity);
        KILLERS.put("lodger", e -> e instanceof LodgerEntity);
        KILLERS.put("still_life", e -> e instanceof StillLifeEntity);
        KILLERS.put("partygoer", e -> e instanceof PartygoerEntity g && g.kind() != PartygoerEntity.GREETER);
        KILLERS.put("hourless", e -> e instanceof net.lal.backrooms.clock.ClockManEntity c && c.hourless());
        KILLERS.put("dust_storm", e -> false);                                       // (nobody: see {@link #dying})
    }

    /** (The blob has one too, though it only ever slows you.) */
    public static boolean scares(Entity e) { return e instanceof SlimeBlobEntity || KILLERS.values().stream().anyMatch(k -> k.test(e)); }

    public static JumpscarePayload payloadFor(Entity killer) {
        int variant = 0, seed = 0;
        String look = "";
        if (killer instanceof AnimationEntity a) variant = a.getVariant();
        if (killer instanceof PartygoerEntity g) { variant = g.kind(); seed = g.seed(); }
        if (killer instanceof net.lal.backrooms.clock.ClockManEntity) variant = 3;
        if (killer instanceof StillLifeEntity l) { look = l.skin(); seed = l.seed(); }
        if (killer instanceof MomolingEntity m) seed = (int) Math.round(m.getScale() * 150);          // (how tall, in hundredths of a block)
        return new JumpscarePayload(BuiltInRegistries.ENTITY_TYPE.getKey(killer.getType()).toString(), variant, killer.getId(), killer.getUUID(), killer.getX(), killer.getY(), killer.getZ(), look, seed);
    }

    /** The storm, from the side it blows from. */
    private static JumpscarePayload storm(ServerPlayer p) {
        Vec3 from = p.position().subtract(DustStorm.blowing().scale(4));
        return new JumpscarePayload(STORM, 0, -1, new UUID(0, 0), from.x, from.y, from.z, "", 0);
    }

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(JumpscarePayload.TYPE, JumpscarePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(KillSeenPayload.TYPE, KillSeenPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SawPayload.TYPE, SawPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SawPayload.TYPE, (o, c) -> {
            ServerPlayer p = c.player();
            if (net.lal.backrooms.BackroomsDims.isBackrooms(p.level()) && net.lal.backrooms.sanity.Sanity.get(p) < 50) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.JUMPSCARED, p, "low_sanity");
        });
        ScareSounds.init();
    }

    /** A player is about to die (a totem hasn't saved them): told before the game tells them so, or their death screen would show for a moment first. */
    public static void dying(ServerPlayer p, DamageSource source) {
        Entity killer = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        boolean storm = killer == null && source.is(DustStorm.DAMAGE);
        if (!storm && (killer == null || !scares(killer))) return;
        JumpscarePayload payload = storm ? storm(p) : payloadFor(killer);
        if (!storm) {
            KillSeenPayload seen = new KillSeenPayload(payload, p.getX(), p.getEyeY(), p.getZ(), p.getYRot(), p.getXRot(), p.getEyeHeight());
            for (ServerPlayer q : PlayerLookup.tracking(p)) if (q != p && ServerPlayNetworking.canSend(q, KillSeenPayload.TYPE)) ServerPlayNetworking.send(q, seen);
        }
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.JUMPSCARED, p, "death");
        for (var k : KILLERS.entrySet()) if (storm ? k.getKey().equals("dust_storm") : k.getValue().test(killer)) net.lal.backrooms.achieve.Sets.found(p, "killers", k.getKey());
        if (!ServerPlayNetworking.canSend(p, JumpscarePayload.TYPE)) return;
        lastSent = payload;
        ServerPlayNetworking.send(p, payload);
    }
}
