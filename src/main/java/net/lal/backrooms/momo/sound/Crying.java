package net.lal.backrooms.momo.sound;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Someone crying, far off: in the Collective now and then, and at one of Momo's pictures when it's struck. One of six
 * recordings (or, now and then, her old wail), never the same one twice running for the same player; from somewhere out of
 * sight behind walls, at a varied volume and the slightest change of pitch; and sometimes faintly from a second place too, so
 * it's hard to tell where it's coming from.
 */
public final class Crying {
    private Crying() {}

    /** How often each is picked (the recordings in MomoSounds.CRYING order, then the old wail). The faintest, most often. */
    static final int[] WEIGHT = {3, 3, 3, 3, 2, 4, 2};
    private static final Map<UUID, Integer> LAST = new HashMap<>();
    /** Test hooks: what was played last, and whether it came from out of sight. */
    public static SoundEvent lastPlayed;
    public static boolean lastHidden;

    /** Which to play for this player: weighted, and never the one they heard last. {@code near}: not the faintest one. */
    static int pick(RandomSource r, UUID player, boolean near) {
        int last = LAST.getOrDefault(player, -1), total = 0;
        for (int i = 0; i < WEIGHT.length; i++) if (i != last && !(near && i == 5)) total += WEIGHT[i];
        int k = r.nextInt(total);
        for (int i = 0; i < WEIGHT.length; i++) {
            if (i == last || near && i == 5) continue;
            if ((k -= WEIGHT[i]) < 0) { LAST.put(player, i); return i; }
        }
        return 0;
    }

    static SoundEvent sound(int i) {
        return i < MomoSounds.CRYING.length ? MomoSounds.CRYING[i] : MomoSounds.CRY;
    }

    /** Somewhere far off in the dark: only this player hears it. */
    public static void farOff(ServerLevel L, ServerPlayer p) {
        RandomSource r = L.getRandom();
        boolean there = L.dimension() == net.lal.backrooms.collective.Collective.KEY;
        int i = pick(r, p.getUUID(), false);
        SoundEvent s = there ? net.lal.backrooms.LevelSounds.COLLECTIVE_CRY[i] : sound(i);
        Vec3 at = hidden(L, p, 25, 70);
        lastHidden = at != null;
        if (at == null) {
            double a = r.nextDouble() * Math.PI * 2, d = 30 + r.nextDouble() * 30;
            at = new Vec3(p.getX() + Math.cos(a) * d, p.getY() + r.nextInt(9) - 4, p.getZ() + Math.sin(a) * d);
        }
        boolean wail = !there && i == MomoSounds.CRYING.length;
        float vol = wail ? 3.0f + r.nextFloat() : 2.2f + r.nextFloat() * 1.6f, pitch = wail ? 0.75f + r.nextFloat() * 0.2f : 0.98f + r.nextFloat() * 0.04f;
        send(p, s, at, vol, pitch, r.nextLong());
        if (!wail && r.nextInt(4) == 0) {                                     // and faintly from somewhere else as well: where is it?
            Vec3 echo = hidden(L, p, 20, 50);
            if (echo != null) send(p, s, echo, vol * 0.35f, pitch, r.nextLong());
        }
        lastPlayed = s;
    }

    /** At one of her pictures, struck: closer, louder, from the picture itself. */
    public static void atPicture(ServerLevel L, BlockPos picture, ServerPlayer p) {
        RandomSource r = L.getRandom();
        int i = pick(r, p.getUUID(), true);
        boolean wail = i == MomoSounds.CRYING.length;
        L.playSound(null, picture, sound(i), SoundSource.HOSTILE, wail ? 1.6f : 2.4f, wail ? 0.9f + r.nextFloat() * 0.2f : 0.98f + r.nextFloat() * 0.04f);
        lastPlayed = sound(i);
    }

    static void send(ServerPlayer p, SoundEvent s, Vec3 at, float vol, float pitch, long seed) {
        p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s), SoundSource.AMBIENT, at.x, at.y, at.z, vol, pitch, seed));
    }

    /** A spot this far from the player that they can't see: behind walls, round a corner. Null if none turned up. */
    static Vec3 hidden(ServerLevel L, ServerPlayer p, double min, double max) {
        RandomSource r = L.getRandom();
        Vec3 eye = p.getEyePosition();
        for (int t = 0; t < 16; t++) {
            double a = r.nextDouble() * Math.PI * 2, d = min + r.nextDouble() * (max - min);
            Vec3 at = new Vec3(p.getX() + Math.cos(a) * d, p.getEyeY() + r.nextInt(7) - 3, p.getZ() + Math.sin(a) * d);
            if (!L.isLoaded(BlockPos.containing(at))) continue;
            if (L.clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) return at;
        }
        return null;
    }
}
