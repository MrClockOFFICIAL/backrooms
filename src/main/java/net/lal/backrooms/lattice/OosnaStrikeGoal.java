package net.lal.backrooms.lattice;

import java.util.EnumSet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * HOOK, off by default (OosnaConfig.oosnaAggressive): a tentacle strike with a short grab-and-pull. Range, damage, cooldown and pull
 * strength all come from the config. Nothing registers this goal unless the author turns aggression on.
 */
public class OosnaStrikeGoal extends Goal {
    private final OosnaEntity oosna;
    private Player target;
    private int cooldown;

    public OosnaStrikeGoal(OosnaEntity oosna) {
        this.oosna = oosna;
        setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        OosnaConfig c = OosnaConfig.get();
        target = oosna.level().getNearestPlayer(oosna, c.strikeRange);
        return c.oosnaAggressive && target != null && !target.isSpectator() && !target.isCreative();
    }

    @Override
    public boolean canContinueToUse() {
        return OosnaConfig.get().oosnaAggressive && target != null && target.isAlive() && oosna.distanceTo(target) <= OosnaConfig.get().strikeRange + 1;
    }

    @Override
    public void tick() {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        OosnaConfig c = OosnaConfig.get();
        if (oosna.level() instanceof ServerLevel L && oosna.distanceTo(target) <= c.strikeRange) {
            target.hurtServer(L, oosna.damageSources().mobAttack(oosna), (float) c.strikeDamage);
            Vec3 pull = oosna.position().subtract(target.position()).normalize().scale(c.pullStrength);   // the grab: dragged back towards him
            target.setDeltaMovement(target.getDeltaMovement().add(pull.x, 0.2, pull.z));
            target.needsSync = true;
            oosna.twitch();
            cooldown = c.strikeCooldown;
        }
    }
}
