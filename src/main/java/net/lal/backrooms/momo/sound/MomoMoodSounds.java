package net.lal.backrooms.momo.sound;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.mind.Personality.Disposition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * What she sounds like in each mood, so a careful listener can tell what she is doing. Every mood has its own palette of
 * events (short names from MomoSounds) and its own pace; calm sounds are only heard close (a few blocks) and are
 * <em>quietest when she is nearest</em>.
 *
 * <pre>
 * WATCHFUL      breathing, and nothing else
 * CURIOUS       clucks, head-tilt creaks, a questioning rising click
 * PATIENT       very slow breaths, skin creaking as she settles and goes still
 * DETACHED      almost silence; now and then a low, tuneless hum
 * INVESTIGATIVE short sniffing inhales, claws testing the floor
 * DECEPTIVE     mimicry (see MimicLog): sounds she has heard near you, almost right
 * AGGRESSIVE    hissing through her teeth, snapping, her stub wings beating against her sides
 * </pre>
 */
public final class MomoMoodSounds {
    /** One thing she may do: the event, how likely, and how far it carries from her. */
    public record Entry(String event, int weight, double reach, float volume) {}

    /** The palette and the pace (ticks between sounds, min..max) of a mood. */
    public record Palette(List<Entry> entries, int minGap, int maxGap, int silentOneIn) {}

    public static final Map<Disposition, Palette> PALETTES = new EnumMap<>(Disposition.class);

    static {
        PALETTES.put(Disposition.WATCHFUL, new Palette(List.of(
                new Entry("breath_nasal", 3, 6, 0.9f), new Entry("breath_mouth", 2, 6, 0.9f)), 70, 150, 0));
        PALETTES.put(Disposition.CURIOUS, new Palette(List.of(
                new Entry("cluck", 3, 8, 0.8f), new Entry("tilt_click", 2, 8, 0.8f), new Entry("neck_creak", 2, 7, 0.8f),
                new Entry("neck_pop", 1, 7, 0.8f)), 60, 130, 0));
        PALETTES.put(Disposition.PATIENT, new Palette(List.of(
                new Entry("breath_slow", 3, 7, 0.8f), new Entry("skin_settle", 3, 7, 0.8f), new Entry("skin_creak", 1, 7, 0.8f),
                new Entry("swallow", 1, 6, 0.8f)), 120, 240, 0));
        PALETTES.put(Disposition.DETACHED, new Palette(List.of(
                new Entry("hum", 1, 14, 0.8f)), 300, 600, 2));
        PALETTES.put(Disposition.INVESTIGATIVE, new Palette(List.of(
                new Entry("sniff", 3, 8, 0.8f), new Entry("claw_test", 2, 8, 0.8f), new Entry("breath_nasal", 1, 6, 0.8f)), 50, 110, 0));
        PALETTES.put(Disposition.DECEPTIVE, new Palette(List.of(
                new Entry("*mimic*", 6, 40, 1.0f), new Entry("breath_nasal", 1, 6, 0.8f)), 140, 300, 0));
        PALETTES.put(Disposition.AGGRESSIVE, new Palette(List.of(
                new Entry("hiss", 2, 14, 1.0f), new Entry("hiss_snap", 2, 14, 1.0f), new Entry("wing_beat", 2, 14, 1.0f),
                new Entry("teeth_click", 1, 10, 0.9f)), 40, 90, 0));
    }

    private MomoMoodSounds() {}

    /** One weighted draw from a mood's palette (null for a silent moment). */
    public static Entry pick(Disposition d, RandomSource r) {
        Palette p = PALETTES.get(d);
        if (p == null) return null;
        if (p.silentOneIn > 0 && r.nextInt(p.silentOneIn) != 0) return null;
        int total = 0;
        for (Entry e : p.entries) total += e.weight;
        int k = r.nextInt(total);
        for (Entry e : p.entries) {
            k -= e.weight;
            if (k < 0) return e;
        }
        return p.entries.get(0);
    }

    /** Called every tick while she is watching or following someone; plays at most one sound when her timer runs out. */
    public static void tick(MomoEntity momo, ServerPlayer target, double dist, RandomSource r) {
        if (--momo.moodSoundTimer > 0) return;
        Disposition d = momo.personality().now;
        Palette p = PALETTES.get(d);
        if (p == null) {
            momo.moodSoundTimer = 100;
            return;
        }
        int gap = p.minGap + r.nextInt(Math.max(1, p.maxGap - p.minGap));
        if (d == Disposition.DECEPTIVE) {
            // she copies most for players who have met her many times (and so have learned her other tricks) [DEFAULT scaling]
            int met = net.lal.backrooms.momo.encounter.EncounterTracker.get((ServerLevel) momo.level()).get(target.getUUID()).encounters();
            gap = (int) (gap / (1.0 + 0.12 * Math.min(met, 10)));
        }
        momo.moodSoundTimer = gap;
        Entry e = pick(d, r);
        if (e == null || dist > e.reach) return;
        ServerLevel level = (ServerLevel) momo.level();
        if (e.event.equals("*mimic*")) {
            mimic(momo, target, r);
            return;
        }
        // quietest when nearest: from 0.35 right beside you up to full at the edge of its reach
        float near = (float) Math.clamp(dist / e.reach, 0, 1);
        float vol = e.volume * (0.35f + 0.65f * near);
        MomoSoundDirector.playNamed(momo, level, momo.getEyePosition(), e.event, vol);
    }

    /** She copies something this player has lately heard near them. Plays from where she stands. */
    public static boolean mimic(MomoEntity momo, ServerPlayer target, RandomSource r) {
        MimicLog.Heard h = MimicLog.pick(target, r);
        if (h == null) return false;
        Vec3 at = momo.getEyePosition();
        MomoSoundDirector.playNamed(momo, (ServerLevel) momo.level(), at, h.eventName(), 0.9f);
        return true;
    }
}
