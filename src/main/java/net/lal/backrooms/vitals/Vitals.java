package net.lal.backrooms.vitals;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;

/**
 * Thirst and stamina, in every level of the backrooms (the Parking Lot had thirst alone until 8 Dec; its own heat and fog rules are still in
 * {@code level1/Thirst}). Thirst falls at a rate for each level ({@link VitalsConfig}); stamina (0-100) is spent by sprinting, jumping and swimming
 * and comes back when you stop, at half speed while you are thirsty. At 0 you cannot sprint until it is back over 20. Both are shown as bars
 * ({@code vitals/client/VitalsHud}); creative and spectator players are left alone; outside the backrooms stamina is simply full.
 */
public final class Vitals {
    public static final float MAX = 100;
    /** Stamina as the client sees it (whole points; the exact value is kept on the server). */
    public static final AttachmentType<Float> STAMINA = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "stamina"),
            b -> b.initializer(() -> MAX).syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly()));
    /** Whether the server holds you too tired to sprint (so the client agrees, whatever it saw of the number). */
    public static final AttachmentType<Boolean> EXHAUSTED = AttachmentRegistry.create(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "exhausted"),
            b -> b.initializer(() -> false).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));
    /** Test hook: stamina stands still. */
    public static volatile boolean paused;
    /** Test hook: counts as sprinting (the client decides the real flag). */
    public static volatile boolean testSprint;

    private static final Map<UUID, float[]> state = new HashMap<>();      // {exact stamina, exhausted (0/1), was on ground (0/1)}

    private Vitals() {}

    public static void init() {
        net.lal.backrooms.level1.Thirst.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Vitals::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> state.clear());
    }

    public static float stamina(net.minecraft.world.entity.player.Player p) {
        Float v = p.getAttached(STAMINA);
        return v == null ? MAX : v;
    }

    public static void setStamina(ServerPlayer p, float v) {
        v = Math.clamp(v, 0, MAX);
        float[] st = state.computeIfAbsent(p.getUUID(), k -> new float[]{MAX, 0, 1});
        st[0] = v;
        st[1] = stillExhausted(st[1] > 0, v) ? 1 : 0;
        p.setAttached(STAMINA, (float) Math.round(v));
        p.setAttached(EXHAUSTED, st[1] > 0);
    }

    public static boolean exhausted(net.minecraft.world.entity.player.Player p) {
        Boolean v = p.getAttached(EXHAUSTED);
        return v != null && v;
    }

    /** Whether someone who is, or was, at 0 is still too tired to sprint (the same rule runs on the client from the synced value). */
    public static boolean stillExhausted(boolean was, float stamina) {
        if (stamina <= VitalsConfig.get().walkOnlyAt) return true;
        return was && stamina < VitalsConfig.get().exhaustedUntil;
    }

    /** Seconds for one point of thirst in this dimension; 0 outside the levels that use the general rate. */
    public static double secondsPerPoint(ResourceKey<Level> dim) {
        VitalsConfig k = VitalsConfig.get();
        if (dim == BackroomsDims.LEVEL0) return k.level0;
        if (dim == net.lal.backrooms.pools.Poolrooms.KEY) return k.poolrooms;
        if (dim == BackroomsDims.FISHER_MILL) return k.mill;
        if (dim == net.lal.backrooms.potholes.PotholesData.DIMENSION) return k.potholes;
        if (dim == net.lal.backrooms.level94.Level94.KEY) return k.motion;
        if (dim == net.lal.backrooms.collective.Collective.KEY) return k.collective;
        if (dim == net.lal.backrooms.dreamworld.Dreamworld.KEY) return k.dreamworld;
        if (dim == net.lal.backrooms.lattice.Lattice.KEY) return k.lattice;
        if (dim == net.lal.backrooms.longstair.LongStair.KEY) return k.level64bit;
        if (dim == net.lal.backrooms.pipes.PipeDreams.KEY) return k.pipeDreams;
        return 0;
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            float[] st = state.computeIfAbsent(p.getUUID(), k -> new float[]{MAX, 0, 1});
            boolean here = BackroomsDims.isBackrooms(p.level());
            boolean free = paused || p.isCreative() || p.isSpectator() || !p.isAlive();
            if (!here || free) {
                st[0] = Math.min(MAX, st[0] + 2);
                st[1] = 0;
                st[2] = p.onGround() ? 1 : 0;
                publish(p, st);
                continue;
            }
            VitalsConfig k = VitalsConfig.get();
            float had = st[0];
            boolean spent = false;
            if (p.isSprinting() || testSprint) { st[0] -= k.sprintCost / 20; spent = true; }
            boolean ground = p.onGround();
            if (st[2] == 1 && !ground && p.getDeltaMovement().y > 0.1) { st[0] -= k.jumpCost; spent = true; }
            st[2] = ground ? 1 : 0;
            if (p.isInWater() && p.getDeltaMovement().horizontalDistanceSqr() > 0.0004) { st[0] -= k.swimCost / 20; spent = true; }
            if (!spent) {
                float thirst = net.lal.backrooms.level1.Thirst.get(p);
                st[0] += (float) (k.recovery / 20 * (thirst < k.thirstySlowBelow ? 0.5 : 1));
            }
            if (st[0] < had) st[0] = had - (had - st[0]) * (float) (1 - .85 * net.lal.backrooms.longstair.Perils.mist(p));       // (the endless staircase's mist: climbing is no effort in it)
            st[0] = Math.clamp(st[0], 0, MAX);
            st[1] = stillExhausted(st[1] == 1, st[0]) ? 1 : 0;
            if (st[1] == 1) {
                p.setSprinting(false);
                if (p.isInWater()) p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 1, false, false));
            }
            publish(p, st);
        }
    }

    private static void publish(ServerPlayer p, float[] st) {
        float shown = Math.round(st[0]);
        Float old = p.getAttached(STAMINA);
        if (old == null || old != shown) p.setAttached(STAMINA, shown);
        Boolean ex = p.getAttached(EXHAUSTED);
        if ((ex != null && ex) != (st[1] == 1)) p.setAttached(EXHAUSTED, st[1] == 1);
    }

    /** Test hook: set the exact stamina. */
    public static void set(ServerPlayer p, float v) {
        float[] st = state.computeIfAbsent(p.getUUID(), k -> new float[]{MAX, 0, 1});
        st[0] = Math.clamp(v, 0, MAX);
        st[1] = stillExhausted(false, st[0]) ? 1 : 0;
        publish(p, st);
    }
}
