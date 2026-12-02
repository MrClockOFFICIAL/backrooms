package net.lal.backrooms.momo.sound;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Momo's sound events. The sounds themselves are original recordings synthesised by
 * tools/make_momo_sounds.py into assets/backrooms/sounds/momo/, several variants each,
 * wired up in assets/backrooms/sounds.json.
 */
public final class MomoSounds {
    public static final SoundEvent AMBIENT = register("entity.momo.ambient");      // distorted drone near her
    public static final SoundEvent WHISPER = register("entity.momo.whisper");      // close, breathy
    public static final SoundEvent LAUGH = register("entity.momo.laugh");          // slow, low, broken
    public static final SoundEvent FOOTSTEP = register("entity.momo.footstep");    // steps on carpet
    public static final SoundEvent VANISH = register("entity.momo.vanish");        // she is gone
    public static final SoundEvent STINGER = register("entity.momo.stinger");      // a hunt begins
    public static final SoundEvent ATTACK = register("entity.momo.attack");
    public static final SoundEvent HURT = register("entity.momo.hurt");
    public static final SoundEvent HEARTBEAT = register("entity.momo.heartbeat");  // she is very close
    public static final SoundEvent LIGHT_BUZZ = register("entity.momo.light_buzz"); // a light dies around her
    public static final SoundEvent CRY = register("entity.momo.cry");              // a wail: far off in the Collective, or at her picture
    public static final SoundEvent SCREAM = register("entity.momo.scream");        // while she hunts you
    public static final SoundEvent ATTACK_SCREAM = register("entity.momo.attack_scream"); // as she lunges
    public static final SoundEvent STALK = register("entity.momo.stalk");
    /** Her young: little squeaks, a hurt squeal, and an angry chittering when the den's been robbed. */
    public static final SoundEvent MOMOLING_SQUEAK = register("entity.momoling.squeak");
    public static final SoundEvent MOMOLING_HURT = register("entity.momoling.hurt");
    public static final SoundEvent MOMOLING_ANGRY = register("entity.momoling.angry");          // quiet: breathing, clicking, while she watches or follows

    /** Crying, far off (tools/make_distant_crying.py): six recordings, the last so faint it's almost the room tone. */
    public static final SoundEvent[] CRYING = {register("ambient.backrooms.crying.distant_sobbing"), register("ambient.backrooms.crying.crying_between_breaths"),
            register("ambient.backrooms.crying.broken_whimpering"), register("ambient.backrooms.crying.stifled_crying"),
            register("ambient.backrooms.crying.crying_dying_down"), register("ambient.backrooms.crying.barely_there")};

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void init() {}

    private MomoSounds() {}
}
