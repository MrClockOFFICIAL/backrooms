package net.lal.backrooms.client;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.EXTEfx;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.MillBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Fisher Mill's echo. Every half second it feels for the walls round your head, and gives what you hear the echo of a room that size: short and dry in an office, long in a
 * hall of columns, longest in a silo, and tall and ringing on the stairs (docs/fisher_mill_research/sound.md, its 1000 Hz column). It uses the sound driver's own reverb, where it has one.
 */
public final class MillEcho {
    private MillEcho() {}

    /** Seconds an echo takes to die away where you are; 0 for none. */
    public static volatile float decay;
    /** Test hook: how many sounds have been given an echo. */
    public static volatile int used;
    private static float set = -1;
    private static int effect, slot;
    private static boolean broken, any;

    /** From the ambience's tick, on the client. */
    static void tick(Minecraft mc, boolean mill) {
        if (mc.level == null || mc.player == null || !mill) { decay = 0; return; }
        if (mc.level.getGameTime() % 10 == 0) decay = measure(mc.level, mc.player.getEyePosition());
    }

    /** The echo at {@code eye}, in seconds: Sabine's rule on a box as big as the room feels, with painted concrete round it, and never outside what was worked out for the real place. */
    public static float measure(Level level, Vec3 eye) {
        double up = open(level, eye, 0, 1, 0, 34), down = open(level, eye, 0, -1, 0, 34), high = up + down;
        double ew = open(level, eye, 1, 0, 0, 24) + open(level, eye, -1, 0, 0, 24), ns = open(level, eye, 0, 0, 1, 24) + open(level, eye, 0, 0, -1, 24);
        double a = open(level, eye, .707, 0, .707, 24) + open(level, eye, -.707, 0, -.707, 24), c = open(level, eye, .707, 0, -.707, 24) + open(level, eye, -.707, 0, .707, 24);
        BlockPos at = BlockPos.containing(eye);
        if (Math.min(ew, ns) < 8) for (BlockPos q : BlockPos.betweenClosed(at.offset(-3, -3, -3), at.offset(3, 2, 3))) if (level.getBlockState(q).getBlock() instanceof StairBlock) return 2.1f;       // a stairwell
        if (high > 11) return 3.4f;                                       // a silo
        double l = Math.max(Math.max(ew, ns), Math.max(a, c)), w = Math.max(1.5, Math.min(ew, ns)), v = l * w * high, s = 2 * (l * w + l * high + w * high);
        // bare painted concrete soaks up .075 of it; desks, machines and sacks twice that; and a small room is plastered. The four sizes in the research come out right with these.
        int things = 0, cells = 0;
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-5, -1, -5), at.offset(5, 1, 5))) {
            BlockState b = level.getBlockState(q);
            if (b.isSolidRender() || b.is(MillBlocks.COLUMN) || b.is(MillBlocks.OCTAGON) || b.is(MillBlocks.ROUND)) continue;         // (the columns are concrete like the walls)
            cells++;
            if (!b.getCollisionShape(level, q).isEmpty()) things++;
        }
        double soak = .075 + Math.min(.08, 1.6 * things / Math.max(1, cells)) + (l < 13 ? .04 : 0);
        return (float) Math.clamp(.161 * v / (soak * s), .6, 3.3);
    }

    /** Whether a solid block is a column standing by itself, which sound goes round, and not a wall: nothing solid three blocks off it any way. */
    private static boolean column(Level level, BlockPos q) {
        for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (level.getBlockState(q.relative(d, 3)).isSolidRender()) return false;
        return true;
    }

    private static double open(Level level, Vec3 from, double dx, double dy, double dz, int far) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (double d = .5; d < far; d += .5) {
            BlockState s = level.getBlockState(q.set(from.x + dx * d, from.y + dy * d, from.z + dz * d));
            if (s.isSolidRender() && !(dy == 0 && column(level, q))) return d;
        }
        return far;
    }

    /** On the sound thread, for a sound that's starting or being turned up or down. Sounds that are in your ears and not in the room (music, the drone) stay dry. */
    public static void on(int source) {
        float d = decay;
        if (broken || d <= 0 && !any) return;
        try {
            boolean wet = d > 0 && AL10.alGetSourcei(source, AL10.AL_SOURCE_RELATIVE) == AL10.AL_FALSE;
            if (wet) {
                if (slot == 0) {
                    effect = EXTEfx.alGenEffects();
                    EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB);
                    slot = EXTEfx.alGenAuxiliaryEffectSlots();
                }
                if (Math.abs(set - d) > .1f) {
                    EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, d);
                    EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_HFRATIO, d < 1 ? .95f : .7f);
                    EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, d < 1 ? .16f : .26f);
                    EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAINHF, .75f);
                    EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_GAIN, d < 1 ? .7f : 1.2f);
                    EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, Math.min(.04f, .008f * d));
                    EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, Math.min(.03f, .006f * d));
                    EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
                    set = d;
                }
                any = true;
                used++;
            }
            AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, wet ? slot : EXTEfx.AL_EFFECTSLOT_NULL, 0, EXTEfx.AL_FILTER_NULL);
            if (AL10.alGetError() != AL10.AL_NO_ERROR) throw new IllegalStateException("the driver refused the echo");
        } catch (Throwable t) {
            broken = true;
            BackroomsMod.LOGGER.info("No reverb for sounds here, so the mill won't echo: {}", t.toString());
        }
    }

    /** The sound engine started again: what it had is gone with it. */
    public static void forget() { effect = slot = 0; set = -1; any = broken = false; }
}
