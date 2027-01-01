package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** How Momo follows someone down a silo's ladder, and comes back up it: pathfinding can't, so she goes hand over hand. */
public final class MillClimb {
    private MillClimb() {}

    /** Blocks a tick, a little slower than a player. */
    public static double SPEED = 0.11;
    /** Test hook: ticks spent on a ladder. */
    public static int climbed;

    /** Called before she thinks; true while she's busy with the ladder. */
    public static boolean tick(MomoEntity momo, ServerLevel level) {
        if (level.dimension() != net.lal.backrooms.BackroomsDims.FISHER_MILL || momo.brainState() != MomoState.HUNTING) return false;
        ServerPlayer p = momo.targetPlayer();
        BlockPos mill = FisherMills.get(level).origin(momo.blockPosition());
        if (p == null || mill == null || p.level() != level) return false;
        int hers = silo(mill, momo.getX(), momo.getY() + 0.1, momo.getZ()), his = silo(mill, p.getX(), p.getY() + 0.1, p.getZ());
        if (hers < 0 && his < 0 || hers >= 0 && hers == his && Math.abs(p.getY() - momo.getY()) < 1.5) return false;
        int k = hers >= 0 ? hers : his;
        Vec3 foot = new Vec3(mill.getX() + MillLayout.SILO_X[k] + 0.5, 0, mill.getZ() + MillLayout.SILO_Z - 3 + 0.5);
        double top = mill.getY() + MillLayout.GALLERY_Y + 1, bottom = mill.getY() + MillLayout.GRAIN_TOP + 1, y = momo.getY();
        double to = his == k ? Math.clamp(p.getY(), bottom, top) : top;
        boolean on = Math.hypot(momo.getX() - foot.x, momo.getZ() - foot.z) < 0.35;
        if (!on) {
            if (y > bottom + 1.5 && y < top - 1.5) return false;                                   // falling
            if (Math.hypot(momo.getX() - foot.x, momo.getZ() - foot.z) < 1.8 && Math.abs(y - (hers >= 0 ? bottom : top)) < 1.3) {
                momo.getNavigation().stop();
                momo.setPos(foot.x, y, foot.z);                                                       // takes hold of it
            } else if (hers >= 0 || y > top - 1.5 && y < top + 3 && momo.getZ() < mill.getZ() + MillLayout.BRIDGE_Z0) {
                if (momo.tickCount % 5 == 0) momo.getNavigation().moveTo(foot.x, hers >= 0 ? bottom : top, foot.z + 1, 1.35);
            } else return false;                                                                      // still on her way to the gallery
            return true;
        }
        momo.getNavigation().stop();
        momo.setDeltaMovement(Vec3.ZERO);
        momo.fallDistance = 0;
        momo.setYRot(180);
        momo.setYBodyRot(180);
        climbed++;
        double next = y + Math.clamp(to - y, -SPEED, SPEED);
        if (Math.abs(to - y) <= SPEED) {
            momo.setPos(foot.x, to, foot.z + (to >= top - 0.01 || to <= bottom + 0.01 ? 1.2 : 0));     // steps off it
            return true;
        }
        momo.setPos(foot.x, next, foot.z);
        return true;
    }

    private static int silo(BlockPos mill, double x, double y, double z) {
        return MillLayout.silo((int) Math.floor(x) - mill.getX(), (int) Math.floor(y) - mill.getY(), (int) Math.floor(z) - mill.getZ());
    }
}
