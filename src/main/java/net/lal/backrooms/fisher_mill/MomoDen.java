package net.lal.backrooms.fisher_mill;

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

/**
 * What happens when someone robs Momo's den, or strikes one of her pictures: her young turn on them at once (at the den); she
 * comes later, when she chooses: any time from five seconds to three minutes. She always comes to hunt.
 */
public final class MomoDen {
    /** Ticks between opening the chest and Momo coming. */
    public static final int GRACE = 100;

    private record Pending(ServerLevel level, UUID player, BlockPos chest, long due) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    private MomoDen() {}

    public static void disturbed(ServerLevel level, ServerPlayer player, BlockPos chest) {
        net.lal.backrooms.momo.mind.Bonds.event(player, "den_robbed", 1, 1200);
        for (MomolingEntity m : level.getEntitiesOfClass(MomolingEntity.class, new AABB(chest).inflate(40)))
            m.anger(player);                                                          // her young: at once
        provoke(level, player, chest);
    }

    /** Shortest and longest wait (ticks) before she comes: 5 seconds to 3 minutes. */
    public static final int MIN_WAIT = 100, MAX_WAIT = 3600;

    /** She'll come for this player, at a moment of her choosing (unless she's already coming). */
    public static boolean provoke(ServerLevel level, ServerPlayer player, BlockPos where) {
        for (Pending p : PENDING) if (p.player.equals(player.getUUID())) return false;
        long wait = MIN_WAIT + level.getRandom().nextInt(MAX_WAIT - MIN_WAIT + 1);
        PENDING.add(new Pending(level, player.getUUID(), where, level.getGameTime() + wait));
        return true;
    }

    /** When she's coming for this player (game time), or -1. Test hook. */
    public static long dueFor(java.util.UUID player) {
        for (Pending p : PENDING) if (p.player.equals(player)) return p.due;
        return -1;
    }

    /** Test hook: whoever she's coming for, she comes now (next tick). */
    public static void hurry(long now) {
        PENDING.replaceAll(p -> new Pending(p.level(), p.player(), p.chest(), now));
    }

    /** Someone struck one of her pictures: it cries out, and she will come. */
    public static void struck(ServerLevel level, BlockPos picture, ServerPlayer player) {
        net.lal.backrooms.momo.sound.Crying.atPicture(level, picture, player);
        net.lal.backrooms.momo.mind.Bonds.event(player, "picture_struck", 1, 200);
        provoke(level, player, picture);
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
        // robbing her den always starts a hunt, however few times she's met you
        MomoState how = MomoState.HUNTING;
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
