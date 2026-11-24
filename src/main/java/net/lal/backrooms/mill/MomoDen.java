package net.lal.backrooms.mill;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What happens when someone robs Momo's den: five seconds, and then she comes, and so do her young. */
public final class MomoDen {
    /** Ticks between opening the chest and Momo coming. */
    public static final int GRACE = 100;

    private record Pending(ServerLevel level, UUID player, BlockPos chest, long due) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    private MomoDen() {}

    public static void disturbed(ServerLevel level, ServerPlayer player, BlockPos chest) {
        PENDING.add(new Pending(level, player.getUUID(), chest, level.getGameTime() + GRACE));
    }

    public static void tick(ServerLevel level) {
        long now = level.getGameTime();
        for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            if (p.level != level || p.due > now) continue;
            it.remove();
            if (!(level.getPlayerByUUID(p.player) instanceof ServerPlayer player) || !player.isAlive()) continue;
            wake(level, player, p.chest);
        }
    }

    /** She comes for them (screaming), and her momolings turn on them too. */
    public static void wake(ServerLevel level, ServerPlayer player, BlockPos chest) {
        // in her first five encounters with someone she only stalks, even here
        MomoState how = net.lal.backrooms.momo.encounter.EncounterProgression.mayHunt(
                net.lal.backrooms.momo.encounter.EncounterTracker.get(level).get(player.getUUID())) ? MomoState.HUNTING : MomoState.STALKING;
        MomoEntity momo = MomoSpawner.spawnMomo(level, player, how, true);
        if (momo == null) {                                        // nowhere hidden: she comes out of the dark at the den
            momo = MomoEntities.MOMO.create(level, EntitySpawnReason.EVENT);
            if (momo != null) {
                Vec3 at = Vec3.atBottomCenterOf(chest).add(0, 1, 0);
                momo.snapTo(at.x, at.y, at.z, 0, 0);
                level.addFreshEntity(momo);
                momo.begin(player, how);
            }
        }
        for (MomolingEntity m : level.getEntitiesOfClass(MomolingEntity.class, new AABB(chest).inflate(40)))
            m.anger(player);
        player.sendOverlayMessage(Component.literal("She knows."));
    }

    public static void clear() {
        PENDING.clear();
    }
}
