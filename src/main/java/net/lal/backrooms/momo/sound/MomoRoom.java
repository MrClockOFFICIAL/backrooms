package net.lal.backrooms.momo.sound;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Puts Momo's sounds in the room they are heard in, for each listener separately: how many walls lie between her
 * and you (the sound arrives as its muffled, bass-heavy recording and quieter), and whether she is on tile or metal
 * in a hard room (the ringing recording). Distance is the sound's own attenuation.
 *
 * <p>The muffled and ringing takes are ordinary recordings made by tools/make_momo_voice_sounds.py (a wall's low-pass
 * and a stairwell's reflections applied to each dry take), because Minecraft's sound packets carry only a volume and
 * a pitch. Events without such recordings just get quieter behind walls.
 */
public final class MomoRoom {
    public enum Kind { OPEN, MUFFLED, RING }

    /** Players further than this get nothing (the loudest event carries 56 blocks). */
    public static final double RANGE = 64;

    private MomoRoom() {}

    /** Solid cells the straight line from {@code from} to {@code to} passes through (at most 8). */
    public static int walls(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        double len = d.length();
        if (len < 1) return 0;
        int steps = (int) Math.min(160, Math.ceil(len / 0.5));
        Vec3 step = d.scale(1.0 / steps);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos last = null;
        int n = 0;
        Vec3 p = from;
        for (int i = 1; i < steps; i++) {
            p = p.add(step);
            pos.set(p.x, p.y, p.z);
            if (pos.equals(last)) continue;
            last = pos.immutable();
            BlockState s = level.getBlockState(last);
            if (!s.isAir() && s.canOcclude() && s.isCollisionShapeFullBlock(level, last)) {
                n++;
                if (n >= 8) break;
            }
        }
        return n;
    }

    /** A hard, ringing floor under her (tile, a metal grating) or the poolrooms around her. */
    public static boolean hardRoom(ServerLevel level, Vec3 at) {
        if (level.dimension().identifier().getPath().contains("pool")) return true;
        BlockState s = level.getBlockState(BlockPos.containing(at.x, at.y - 0.3, at.z));
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        return id.contains("tile") || id.contains("grat") || id.contains("iron") || id.contains("metal");
    }

    /** How this listener hears a sound made at {@code at}: through a wall, in a hard room, or plainly. */
    public static Kind kind(ServerLevel level, Vec3 at, ServerPlayer p, int walls) {
        if (walls > 0 || Math.abs(p.getY() - at.y) > 4 && walls(level, at, p.getEyePosition()) > 0) return Kind.MUFFLED;
        return hardRoom(level, at) ? Kind.RING : Kind.OPEN;
    }

    /**
     * Plays {@code base} from {@code at} to every player in range, each as they would hear it. With {@code classic} the old
     * recordings play plainly (they have no wall or room versions), only quieter behind walls.
     */
    public static void play(ServerLevel level, Vec3 at, SoundEvent base, float volume, float pitch, boolean classic) {
        SoundEvent ev = classic ? MomoSounds.classicOf(base) : base;
        String name = classic ? null : MomoSounds.nameOf(base);
        for (ServerPlayer p : level.players()) {
            if (p.distanceToSqr(at) > RANGE * RANGE) continue;
            int w = walls(level, at, p.getEyePosition());
            SoundEvent use = ev;
            float vol = volume * (float) Math.pow(0.6, Math.min(w, 5));
            if (name != null) {
                Kind k = kind(level, at, p, w);
                SoundEvent v = k == Kind.MUFFLED ? MomoSounds.get(name + "_muffled") : k == Kind.RING ? MomoSounds.get(name + "_ring") : null;
                if (v != null) {
                    use = v;
                    if (k == Kind.MUFFLED) vol = volume * (float) Math.pow(0.8, Math.min(w, 5));   // the recording is already muffled
                }
            }
            p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(use), SoundSource.HOSTILE,
                    at.x, at.y, at.z, vol, pitch, level.getRandom().nextLong()));
        }
    }

    /** Test helper: what {@link #play} would send {@code p}: the event it would pick. */
    public static SoundEvent pick(ServerLevel level, Vec3 at, ServerPlayer p, SoundEvent base) {
        String name = MomoSounds.nameOf(base);
        if (name == null) return base;
        int w = walls(level, at, p.getEyePosition());
        Kind k = kind(level, at, p, w);
        SoundEvent v = k == Kind.MUFFLED ? MomoSounds.get(name + "_muffled") : k == Kind.RING ? MomoSounds.get(name + "_ring") : null;
        return v != null ? v : base;
    }
}
