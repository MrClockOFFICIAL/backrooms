package net.lal.backrooms.sanity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Sanity, 0 to 100, kept with each player (saved, and sent to them for the meter on screen).
 * It wears down while you're in the backrooms: slowly in Level 0, faster in its basement and
 * the Fisher Mill, fastest in Momo's den; faster in the dark, with something near you (Momo,
 * more so when she hunts; the Bacteria; the thing from the blob; even a false sighting of her),
 * and while you're sick. Out of the backrooms it comes back. Almond Water restores it.
 *
 * <p>As it drops: below 60 you hear whispers and footsteps that aren't there; below 35 you start
 * seeing her where she isn't; below 20 the dark closes in (Darkness) and the room swims
 * (Nausea); at 0 it hurts you. Your view drifts too, the lower it gets (client side).
 */
public final class Sanity {
    public static final float MAX = 100;
    public static final AttachmentType<Float> SANITY = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "sanity"),
            b -> b.persistent(Codec.FLOAT).initializer(() -> MAX).syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly()));

    public enum Place { NONE, LEVEL0, BASEMENT, POOLROOMS, MILL, DEN, POTHOLES, LEVEL1, COLLECTIVE }

    /** Sanity lost per second in each place (before the dark, threats and sickness). */
    public static final float[] DRAIN = {0, 0.09f, 0.16f, 0.05f, 0.12f, 0.45f, 0.2f, 0.1f, 0.06f};
    public static final float REGEN = 0.5f, DARK = 0.12f, MOMO = 0.5f, MOMO_HUNTING = 1.2f, BACTERIA = 0.6f, LIFEFORM = 0.5f, GHOST = 0.3f, SICK = 0.12f;
    /** How much a bottle of Almond Water gives back. */
    public static final float ALMOND_WATER = 35;

    private static final Map<UUID, int[]> state = new HashMap<>();      // {last band shown, ticks to next hurt}
    private static final String[] BAND_MESSAGES = {"You feel uneasy.", "Your thoughts won't stay still.", "You can't trust what you see.", "You're losing your mind."};
    private static final float[] BANDS = {70, 45, 20, 0.001f};

    private Sanity() {}

    public static void init() {}

    public static float get(Player p) {
        Float v = p.getAttached(SANITY);
        return v == null ? MAX : v;
    }

    public static void set(Player p, float v) {
        p.setAttached(SANITY, Mth.clamp(v, 0, MAX));
    }

    public static void add(Player p, float d) {
        set(p, get(p) + d);
    }

    /** Where in the backrooms someone is, from what they're standing on. */
    public static Place place(net.minecraft.world.level.Level level, Player p) {
        BlockPos at = p.blockPosition();
        if (level.dimension() == net.lal.backrooms.collective.Collective.KEY) return Place.COLLECTIVE;
        for (int dy = 0; dy <= 3; dy++) {
            BlockState s = level.getBlockState(at.below(dy));
            if (s.is(BackroomsMod.LEVEL0_CARPET) || s.is(BackroomsMod.LEVEL0_CARPET_SLAB) || s.is(BackroomsMod.LEVEL0_CARPET_STAIRS)) return Place.LEVEL0;
            if (s.is(BackroomsMod.BASEMENT_FLOOR) || s.is(BackroomsMod.BASEMENT_PUDDLE)) return Place.BASEMENT;
            if (BackroomsMod.POTHOLES_BLOCKS.contains(s.getBlock())) return Place.POTHOLES;
            if (s.is(BackroomsMod.POOL_TILE) || s.is(BackroomsMod.DARK_POOL_TILE) || s.is(BackroomsMod.POOL_TILE_STAIRS) || s.is(BackroomsMod.DARK_POOL_TILE_STAIRS))
                return Place.POOLROOMS;
            if (s.is(BackroomsMod.FISHER_MILL_PLANKS) || s.is(BackroomsMod.FISHER_MILL_CONCRETE) || s.is(BackroomsMod.FISHER_MILL_MUD) || s.is(BackroomsMod.FISHER_MILL_CONCRETE_STAIRS)
                    || s.is(BackroomsMod.FISHER_MILL_STAIRS) || s.is(BackroomsMod.FISHER_MILL_DEBRIS) || s.is(BackroomsMod.MOMO_HOARD)) {
                for (BlockPos q : BlockPos.betweenClosed(at.offset(-5, -1, -5), at.offset(5, 1, 5)))
                    if (level.getBlockState(q).is(BackroomsMod.MOMO_HOARD) || level.getBlockState(q).is(BackroomsMod.MOMO_NEST)) return Place.DEN;
                return Place.MILL;
            }
            if (s.is(net.lal.backrooms.level1.Level1Blocks.CONCRETE) || s.is(net.lal.backrooms.level1.Level1Blocks.FLOOR_LINE)
                    || s.is(net.lal.backrooms.level1.Level1Blocks.PUDDLE) || s.is(net.lal.backrooms.level1.Level1Blocks.CONCRETE_STAIRS)
                    || s.is(net.lal.backrooms.level1.Level1Blocks.CONCRETE_SLAB) || s.is(net.lal.backrooms.level1.Level1Blocks.GILD_FLOOR)
                    || s.is(net.lal.backrooms.level1.Level1Blocks.GILD_FLOOR_PATCH)) return Place.LEVEL1;
            if (dy > 0 && !s.isAir() && s.getFluidState().isEmpty()) break;            // something else underfoot: not here
        }
        return Place.NONE;
    }

    /** Sanity change per second for this player right now (negative: losing it). */
    public static float rate(ServerLevel level, ServerPlayer p, Place place) {
        if (place == Place.NONE) return REGEN;
        float d = DRAIN[place.ordinal()];
        if (level.getMaxLocalRawBrightness(p.blockPosition()) <= 4) d += DARK;
        AABB near = p.getBoundingBox().inflate(32);
        for (var e : level.getEntitiesOfClass(net.lal.backrooms.momo.MomoEntity.class, near, x -> x.isAlive()))
            d += e.isHunting() ? MOMO_HUNTING : MOMO;
        if (!level.getEntitiesOfClass(net.lal.backrooms.bacteria.BacteriaEntity.class, p.getBoundingBox().inflate(24), x -> x.isAlive()).isEmpty()) d += BACTERIA;
        if (!level.getEntitiesOfClass(net.lal.backrooms.fisher_mill.SlimeWalkerEntity.class, p.getBoundingBox().inflate(24), x -> x.isAlive()).isEmpty()) d += LIFEFORM;
        if (!level.getEntitiesOfClass(net.lal.backrooms.momo.MomoApparition.class, p.getBoundingBox().inflate(48), x -> x.isAlive()).isEmpty()) d += GHOST;
        if (!level.getEntitiesOfClass(net.lal.backrooms.level1.WorkerEntity.class, p.getBoundingBox().inflate(16), x -> x.isAlive()).isEmpty()) d += 0.2f;
        if (p.hasEffect(BackroomsMod.FISHER_MILLS_DISEASE)) d += SICK;
        return -d;
    }

    /** Test hook: sanity stands still (for tests of other things, which run long enough for it to bite). */
    public static volatile boolean paused;

    public static void tick(MinecraftServer server) {
        if (paused) return;
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            ServerLevel level = p.level();
            float before = get(p);
            float now = Mth.clamp(before + rate(level, p, place(level, p)), 0, MAX);
            if (now != before) set(p, now);
            effects(level, p, now);
        }
    }

    /** What low sanity does to you, once a second. */
    private static void effects(ServerLevel level, ServerPlayer p, float s) {
        RandomSource r = p.getRandom();
        int[] st = state.computeIfAbsent(p.getUUID(), k -> new int[]{-1, 8});
        int band = -1;
        for (int i = 0; i < BANDS.length; i++) if (s < BANDS[i]) band = i;
        if (band > st[0]) p.sendOverlayMessage(Component.literal(BAND_MESSAGES[band]));
        st[0] = band;
        if (s < 60 && r.nextInt(45) == 0) phantom(p, r.nextBoolean() ? net.lal.backrooms.momo.sound.MomoSounds.WHISPER : net.lal.backrooms.momo.sound.MomoSounds.FOOTSTEP, r);
        if (s < 35 && r.nextInt(120) == 0 && net.lal.backrooms.momo.spawn.MomoSpawner.inBackrooms(level, p))
            net.lal.backrooms.momo.spawn.MomoSpawner.spawnApparition(level, p);
        if (s < 20) {
            if (r.nextInt(40) == 0) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
            if (r.nextInt(90) == 0) p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0, false, false));
        }
        if (s <= 0) {
            if (--st[1] <= 0) {
                st[1] = 8;
                p.hurtServer(level, level.damageSources().magic(), 1);
            }
        } else st[1] = 8;
    }

    /** A sound only this player hears, from somewhere behind them. */
    private static void phantom(ServerPlayer p, SoundEvent e, RandomSource r) {
        Vec3 back = Vec3.directionFromRotation(0, p.getYRot() + 180 + (r.nextFloat() - 0.5f) * 90).scale(5 + r.nextInt(6));
        p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(e), SoundSource.HOSTILE,
                p.getX() + back.x, p.getY() + 1, p.getZ() + back.z, 0.7f, 0.9f + r.nextFloat() * 0.2f, r.nextLong()));
    }

    public static void clear() {
        state.clear();
    }
}
