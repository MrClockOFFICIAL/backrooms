package net.lal.backrooms.pools;

import java.util.HashMap;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Two rare things that fill a whole floor of the poolrooms [BRIEF 23 Dec, ANSWER 24 Dec]: a thick white fog, about once an hour somebody spends there, and, about once in four, a leak of
 * chlorine: a thinner fog, yellow and green, that hurts to breathe. A hiss and a little of the colour come ten seconds before. The way out is another floor.
 */
public final class PoolFog {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "chlorine"));

    public enum Kind { THICK, CHLORINE }

    private record Now(Kind kind, long from, long until) {}

    private static final Map<Integer, Now> FOGS = new HashMap<>();
    /** For tests: none starts by itself. */
    public static volatile boolean paused;

    private PoolFog() {}

    /** Which floor somebody is on, as fog has it: the stack's floors, the old five levels, and the old main floor are apart from each other. */
    private static int floor(ServerLevel L, ServerPlayer p) {
        int i = PoolBuilder.cellOf(p.getX()), j = PoolBuilder.cellOf(p.getZ());
        if (Poolrooms.isStack(L, i, j)) return Floors.at(Poolrooms.stack(L).count, p.getY());
        return Poolrooms.isDeck(L, i, j) ? 200 : 100 + PoolBuilder.levelOf(p.getY());
    }

    static void tick(ServerLevel L, long now) {
        if (now % 20 != 0) return;
        PoolConfig.Fog c = PoolConfig.get().fog;
        FOGS.values().removeIf(f -> now >= f.until);
        Map<Integer, Boolean> asked = new HashMap<>();
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            int floor = floor(L, p);
            if (!paused && !FOGS.containsKey(floor) && asked.put(floor, true) == null) {
                double u = L.getRandom().nextDouble(), gas = each(c.hoursPerChlorine), thick = each(c.hoursPerThick);
                if (u < gas) start(L, floor, Kind.CHLORINE, now);
                else if (u < gas + thick) start(L, floor, Kind.THICK, now);
            }
            Now f = FOGS.get(floor);
            if (f != null && f.kind == Kind.CHLORINE && now >= f.from) breathe(L, p, now, c);
        }
    }

    /** The chance in a second of something that comes once in so many hours; 0 hours: never. */
    private static double each(double hours) {
        return hours <= 0 ? 0 : 1 / (hours * 3600);
    }

    private static void start(ServerLevel L, int floor, Kind k, long now) {
        PoolConfig.Fog c = PoolConfig.get().fog;
        long from = now + Math.max(0, c.warningSeconds) * 20L;
        FOGS.put(floor, new Now(k, from, from + Math.max(1, k == Kind.THICK ? c.thickSeconds : c.chlorineSeconds) * 20L));
        for (ServerPlayer p : L.players()) if (floor(L, p) == floor) hear(p, PoolSounds.HISS, k == Kind.THICK ? 0.6f : 1, k == Kind.THICK ? 0.8f : 1);
    }

    private static void breathe(ServerLevel L, ServerPlayer p, long now, PoolConfig.Fog c) {
        if (p.isCreative() || !p.isAlive()) return;
        RandomSource r = p.getRandom();
        if (now % 40 == 0) {
            var mask = p.getItemBySlot(EquipmentSlot.HEAD);
            boolean on = mask.is(FisherMillItems.RESPIRATOR);
            if (on) mask.hurtAndBreak(1, p, EquipmentSlot.HEAD);                               // (it keeps out dust: only half of this)
            float hurt = c.damage * (on ? Math.clamp(c.respirator, 0f, 1f) : 1);
            if (hurt > 0) p.hurtServer(L, new DamageSource(L.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE)), hurt);
        }
        if (r.nextInt(4) == 0) L.playSound(null, p.blockPosition(), PoolSounds.COUGH, SoundSource.PLAYERS, 0.8f, 0.9f + r.nextFloat() * 0.2f);
    }

    /** For their ears only. */
    private static void hear(ServerPlayer p, SoundEvent s, float volume, float pitch) {
        Holder<SoundEvent> h = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s);
        p.connection.send(new ClientboundSoundPacket(h, SoundSource.AMBIENT, p.getX(), p.getEyeY() + 2, p.getZ(), volume, pitch, p.getRandom().nextLong()));
    }

    /** What the client is told: 0 nothing, 1 the thick fog is coming, 2 it is here, 3 and 4 the same for the chlorine. */
    static int at(ServerLevel L, ServerPlayer p) {
        Now f = FOGS.get(floor(L, p));
        return f == null ? 0 : f.kind.ordinal() * 2 + (L.getServer().getTickCount() < f.from ? 1 : 2);
    }

    /** For the command and tests: one now, on the floor somebody is on. {@code warned} false: with no warning. */
    public static void start(ServerLevel L, ServerPlayer p, Kind k, boolean warned) {
        long now = L.getServer().getTickCount();
        start(L, floor(L, p), k, warned ? now : now - PoolConfig.get().fog.warningSeconds * 20L);
    }

    public static boolean stop(ServerLevel L, ServerPlayer p) {
        return FOGS.remove(floor(L, p)) != null;
    }

    /** Ends every one of a kind, on whatever floor. */
    public static void stop(ServerLevel L, Kind k) { FOGS.values().removeIf(f -> f.kind == k); }

    /** Ticks until the last of a kind is over; 0 if there's none. */
    public static long left(ServerLevel L, Kind k) {
        long now = L.getServer().getTickCount(), most = 0;
        for (Now f : FOGS.values()) if (f.kind == k) most = Math.max(most, f.until - now);
        return most;
    }

    static void clear() {
        FOGS.clear();
    }
}
