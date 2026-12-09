package net.lal.backrooms.lattice;

import java.util.EnumSet;

import net.lal.backrooms.momo.MomoEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

/**
 * He runs at Momo (when she is within his notice range doubled) and, only when aggressive, at the nearest player, at 1.85 times his
 * walking speed. Registered only when he is aggressive or released (OosnaEntity.registerGoals): caged, he never moves.
 */
public class OosnaChaseGoal extends Goal {
    public static final double RUN = 1.85;
    private final OosnaEntity oosna;
    private LivingEntity target;

    public OosnaChaseGoal(OosnaEntity oosna) {
        this.oosna = oosna;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private LivingEntity find() {
        OosnaConfig c = OosnaConfig.get();
        double r = c.noticeRange * 2;
        MomoEntity m = null;
        for (MomoEntity e : oosna.level().getEntitiesOfClass(MomoEntity.class, oosna.getBoundingBox().inflate(r)))
            if (e.isAlive() && (m == null || e.distanceToSqr(oosna) < m.distanceToSqr(oosna))) m = e;
        if (m != null) return m;
        if (!c.oosnaAggressive) return null;
        Player p = oosna.level().getNearestPlayer(oosna, c.noticeRange * 2);
        return p != null && p.isAlive() && !p.isSpectator() && !p.isCreative() ? p : null;
    }

    @Override
    public boolean canUse() {
        if (oosna.hold) return false;
        target = find();
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !oosna.hold && target != null && target.isAlive() && oosna.distanceTo(target) < OosnaConfig.get().noticeRange * 2.5;
    }

    @Override
    public void start() {
        oosna.setGait(2);
    }

    @Override
    public void stop() {
        oosna.setGait(0);
        oosna.getNavigation().stop();
        target = null;
    }

    @Override
    public void tick() {
        oosna.getLookControl().setLookAt(target, 40f, 40f);
        if (oosna.distanceTo(target) > 1.8) oosna.getNavigation().moveTo(target, RUN);
        else oosna.getNavigation().stop();
    }
}
