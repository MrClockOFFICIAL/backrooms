package net.lal.backrooms.momo.phone;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.server.level.ServerPlayer;

/**
 * Nothing can be ordered in the backrooms: Mobile Networks' dealer, food plug, DoorDash and shop entry points are cancelled (by small mixins) when the player is in a
 * backrooms level, so nothing is taken, reserved or queued and nobody is sent. In the overworld all of it works as usual.
 */
public final class PhoneOrdering {
    private PhoneOrdering() {}

    /** Counts what was blocked this session (for tests and /momo phone status). */
    public static volatile int blocked;

    public static boolean blocks(Object player) {
        if (!(player instanceof ServerPlayer p) || !MomoConfig.get().phone.blockOrdering) return false;
        if (!BackroomsDims.isBackrooms(p.level())) return false;
        blocked++;
        try {
            PhoneTriggers.afterOrderAttempt(p);
        } catch (Throwable ignored) {
        }
        return true;
    }

    /** Backstop: no phone-mod character (Manny, drivers, bankers) may join a backrooms level, whatever brought it there. */
    public static void guardEntities() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.getClass().getName().startsWith("com.nathan.mobilenetworks.") && MomoConfig.get().phone.blockOrdering && BackroomsDims.isBackrooms(level)) {
                entity.discard();
                blocked++;
            }
        });
    }
}
