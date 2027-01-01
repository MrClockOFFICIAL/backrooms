package net.lal.backrooms;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * There's no dying your way out: whoever dies anywhere in the backrooms wakes up somewhere in Level 0 (a random part of it, built
 * if need be), whatever their spawn point.
 */
public final class DeathRespawn {
    private DeathRespawn() {}

    /** Test hook: how many have woken up in Level 0 after dying in the backrooms. */
    public static int count;

    public static void init() {
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (alive || !BackroomsDims.isBackrooms(oldPlayer.level())) return;
            LevelLinks.by(newPlayer, LevelLinks.DEATH);
            if (oldPlayer.level().dimension() == net.lal.backrooms.clock.ClockDimension.KEY && net.lal.backrooms.lattice.Lattice.trapped(oldPlayer)
                    && String.valueOf(oldPlayer.getAttached(net.lal.backrooms.clock.ClockDimension.RETURN)).startsWith("backrooms:lattice")) {
                net.lal.backrooms.lattice.Lattice.enter(newPlayer);                       // the Clock Dimension is a side door out of the Lattice's den, not a way home
                return;
            }
            if (oldPlayer.level().dimension() == net.lal.backrooms.lattice.Lattice.KEY && net.lal.backrooms.lattice.Lattice.trapped(oldPlayer)) {
                net.lal.backrooms.lattice.Lattice.enter(newPlayer);                       // there is no waking up elsewhere
                return;
            }
            ServerLevel L0 = Level0Dimension.level(newPlayer.level().getServer());
            if (L0 == null) return;
            BlockPos at = Level0Dimension.randomSpot(L0, newPlayer.getRandom(), 25);
            BackroomsDims.send(newPlayer, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, newPlayer.getRandom().nextFloat() * 360);
            newPlayer.sendSystemMessage(Component.literal("You come to on damp carpet. The lights buzz. You're still here.").withStyle(ChatFormatting.GRAY));
            count++;
        });
    }
}
