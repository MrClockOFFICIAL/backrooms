package net.lal.backrooms.momo.ai;

import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.server.level.ServerPlayer;

/** One state's behaviour. {@link #tick} returns the state to be in next (itself to stay). */
public interface MomoBehavior {
    default void start(MomoEntity momo, ServerPlayer target) {}

    MomoState tick(MomoEntity momo, ServerPlayer target);

    default void stop(MomoEntity momo) {}
}
