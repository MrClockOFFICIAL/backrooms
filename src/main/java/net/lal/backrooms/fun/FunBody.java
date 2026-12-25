package net.lal.backrooms.fun;

import java.util.List;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/**
 * What the party does to you. Rave Fuel: a rush, then a crash; the more you've had, the shorter the one and the longer the other, and they notice you from further off while it's in you. A stained cake: for a
 * minute they take you for one of them; then they don't. The smoke: blurred after 5 seconds with your head in it, slow to turn after 12, and after 30 your feet start for the nearest party without you.
 */
public final class FunBody {
    private FunBody() {}

    /** How much you've had, 0 to 1: it's gone in 25 minutes. */
    public static final AttachmentType<Float> FUEL = AttachmentRegistry.create(id("rave_fuel"), b -> b.persistent(Codec.FLOAT).syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly()));
    /** Ticks left: {rush, crash, heavy crash, taken for one of them}. */
    public static final AttachmentType<List<Integer>> LEFT = AttachmentRegistry.create(id("rave_left"), b -> b.persistent(Codec.INT.listOf()));
    /** What your own screen has to know: phase (0 nothing, 1 rush, 2 crash, 3 heavy crash), + 4 taken for one of them. */
    public static final AttachmentType<Integer> PHASE = AttachmentRegistry.create(id("rave_phase"), b -> b.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));
    /** Seconds with your head in the smoke. */
    public static final AttachmentType<Float> SMOKE = AttachmentRegistry.create(id("smoke"), b -> b.syncWith(ByteBufCodecs.FLOAT, AttachmentSyncPredicate.targetOnly()));
    /** Which way your feet are going by themselves, in degrees; 999 they aren't. */
    public static final AttachmentType<Integer> LED = AttachmentRegistry.create(id("smoke_led"), b -> b.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

    static volatile double RUSH = 1, CRASH = 1, TOLERANCE = .2, THICK = 1;
    public static final float BLUR = 5, SLOW = 12, WALK = 30;
    public static volatile double EMPTIES_IN = 25;

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n); }

    static void init() {}

    public static float fuel(Player p) { return p.getAttachedOrElse(FUEL, 0f); }
    public static float smoke(Player p) { return p.getAttachedOrElse(SMOKE, 0f); }
    public static int phase(Player p) { return p.getAttachedOrElse(PHASE, 0) & 3; }
    public static boolean disguised(Player p) { return p instanceof ServerPlayer ? left(p)[3] > 0 : (p.getAttachedOrElse(PHASE, 0) & 4) != 0; }

    public static int[] left(Player p) { List<Integer> l = p.getAttachedOrElse(LEFT, List.of(0, 0, 0, 0)); return new int[]{l.get(0), l.get(1), l.get(2), l.get(3)}; }

    private static void left(Player p, int[] l) {
        if (l[0] + l[1] + l[2] + l[3] == 0) p.removeAttached(LEFT); else p.setAttached(LEFT, List.of(l[0], l[1], l[2], l[3]));
        int now = (l[0] > 0 ? 1 : l[2] > 0 ? 3 : l[1] > 0 ? 2 : 0) | (l[3] > 0 ? 4 : 0);
        if (p.getAttachedOrElse(PHASE, 0) != now) p.setAttached(PHASE, now);
    }

    /** How much further off they notice you: half as far again with fuel in you, twice as far in the smoke. */
    public static double found(Player p) { int[] l = left(p); return (l[0] + l[1] + l[2] > 0 || fuel(p) > .02f ? 1.5 : 1) * (smoke(p) > .5f ? 2 : 1); }

    /** Something with Rave Fuel in it. {@code strength}: 1 a whole can. */
    public static void take(ServerPlayer p, float strength) {
        float t = fuel(p);
        int[] l = left(p);
        l[0] = Math.max(l[0], (int) (20 * strength * RUSH * Mth.lerp(t, 60, 20)));
        l[1] = Math.max(l[1], (int) (20 * strength * CRASH * Mth.lerp(t, 40, 100)));
        p.setAttached(FUEL, (float) Math.min(1, t + TOLERANCE * strength));
        left(p, l);
        for (var e : List.of(MobEffects.SLOWNESS, MobEffects.NAUSEA, MobEffects.WEAKNESS)) p.removeEffect(e);
        Sanity.add(p, 14 * strength);
        p.level().playSound(null, p.blockPosition(), FunSounds.RUSH, net.minecraft.sounds.SoundSource.PLAYERS, .5f, 1);
    }

    public static void stained(ServerPlayer p) {
        int[] l = left(p);
        l[3] = 1200;
        left(p, l);
    }

    static void tick(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            boolean in = Fun.in(p.level());
            float t = fuel(p);
            if (t > 0 && p.tickCount % 20 == 0) { t = (float) Math.max(0, t - 1 / (60 * EMPTIES_IN)); if (t == 0) p.removeAttached(FUEL); else p.setAttached(FUEL, t); }
            if (p.hasAttached(LEFT)) body(p);
            smoke(p, in);
        }
    }

    private static void body(ServerPlayer p) {
        int[] l = left(p);
        int was = phase(p);
        if (l[3] > 0 && --l[3] == 0) {                                                             // they've seen what you are
            Sanity.add(p, -45);
            l[0] = 0;
            l[2] = 20 * 60;
            if (Fun.in(p.level())) PartygoerEntity.call((ServerLevel) p.level(), p.position(), 64, p);
        }
        if (l[0] > 0) {
            l[0]--;
            if (p.tickCount % 20 == 0) { p.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, true, false)); p.addEffect(new MobEffectInstance(MobEffects.HASTE, 40, 0, true, false)); if (p.tickCount % 60 == 0 && p.getFoodData().getSaturationLevel() < 4) p.getFoodData().setSaturation(4); }
        } else if (l[2] > 0 || l[1] > 0) {
            boolean heavy = l[2] > 0;
            if (heavy) l[2]--; else l[1]--;
            if (was == 1 || was == 0) p.level().playSound(null, p.blockPosition(), FunSounds.CRASH, net.minecraft.sounds.SoundSource.PLAYERS, .6f, heavy ? .8f : 1);
            if (p.tickCount % 20 == 0) {
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, heavy ? 1 : 0, true, false));
                if (heavy) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, true, false));
                if (heavy || l[1] % 400 < 100) p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 70, 0, true, false));
                Sanity.add(p, heavy ? -.6f : -.35f);
            }
        }
        left(p, l);
    }

    private static void smoke(ServerPlayer p, boolean in) {
        float s = smoke(p);
        if (!in && s == 0) return;
        if (p.tickCount % 4 != 0) return;
        boolean deep = in && !p.isSpectator() && FunSmoke.in(p.level(), p.getX(), p.getEyeY(), p.getZ()) && !FunItems.masked(p);
        float n = deep ? (float) Math.min(60, s + .2 * THICK) : Math.max(0, s - .6f);
        if (n != s) { if (n == 0) p.removeAttached(SMOKE); else p.setAttached(SMOKE, n); }
        if (deep && p.tickCount % 20 == 0) Sanity.add(p, -.5f);
        int led = 999;
        if (n >= WALK && deep) {
            if (p.tickCount % 12 == 0 || p.getAttachedOrElse(LED, 999) == 999) {
                led = FunSmoke.toParty((ServerLevel) p.level(), p);
                if (s < WALK) FunMemory.worked(p, FunMemory.SMOKE);
            } else led = p.getAttachedOrElse(LED, 999);
        }
        if (p.getAttachedOrElse(LED, 999) != led) p.setAttached(LED, led);
    }
}
