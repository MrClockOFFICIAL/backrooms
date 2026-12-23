package net.lal.backrooms.momo;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.lattice.OosnaEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.monster.Enemy;

/**
 * What Momo does besides hunting players [ANSWERS 9 Dec]: she is aggressive towards every passive mob (animals, villagers and the
 * rest of the peaceful kind; never the mod's own creatures) and kills them on sight; and she and Oosna are aggressive towards each
 * other and fight when both are near (Oosna's half is in OosnaEntity). Called from her server tick, after her state brain has acted.
 */
public final class MomoRivalry {
    private MomoRivalry() {}

    /** How far she notices prey, how close she strikes, and the ticks between blows. */
    public static final double SIGHT = 24, REACH = 2.3, OOSNA_SIGHT = 40;
    public static final int COOLDOWN = 16;

    /** A mob she hunts: anything passive, except the mod's own creatures. */
    public static boolean isPrey(Entity e) {
        if (!(e instanceof Mob m) || !m.isAlive() || m instanceof Enemy || m instanceof AbstractMomo) return false;
        if (BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace().equals(BackroomsMod.MOD_ID)) return false;
        MobCategory c = m.getType().getCategory();
        return c == MobCategory.CREATURE || c == MobCategory.AMBIENT || c == MobCategory.WATER_CREATURE || c == MobCategory.WATER_AMBIENT
                || c == MobCategory.UNDERGROUND_WATER_CREATURE || c == MobCategory.AXOLOTLS || m instanceof AbstractVillager;
    }

    public static void tick(MomoEntity momo, ServerLevel L) {
        if (momo.rivalCooldown > 0) momo.rivalCooldown--;
        if (momo.tickCount % 4 != 0) return;
        // Oosna first: if he is anywhere near she goes for him
        OosnaEntity oosna = null;
        for (OosnaEntity o : L.getEntitiesOfClass(OosnaEntity.class, momo.getBoundingBox().inflate(OOSNA_SIGHT)))
            if (o.isAlive() && (oosna == null || o.distanceToSqr(momo) < oosna.distanceToSqr(momo))) oosna = o;
        Mob prey = oosna;
        if (prey == null) {
            double best = Double.MAX_VALUE;
            for (Mob m : L.getEntitiesOfClass(Mob.class, momo.getBoundingBox().inflate(SIGHT), MomoRivalry::isPrey)) {
                double d = m.distanceToSqr(momo);
                if (d < best && (d < 64 || momo.hasLineOfSight(m))) { best = d; prey = m; }
            }
        }
        if (prey == null) return;
        boolean chasingPlayer = momo.brainState() == net.lal.backrooms.momo.ai.MomoState.HUNTING && momo.targetPlayer() != null;
        double d = momo.distanceTo(prey);
        if (!chasingPlayer || prey == oosna) {                               // (a hunt of a player is not interrupted for an animal, but is for him)
            momo.getLookControl().setLookAt(prey, 40f, 40f);
            if (d <= REACH || momo.getNavigation().moveTo(prey, 1.25)) momo.preyUntil = momo.tickCount + 8;
        }
        if (d <= REACH + (prey == oosna ? 3.5 : 0) && momo.rivalCooldown <= 0) {                       // (through the bars she reaches a little further)
            momo.broadcastAttack();
            prey.hurtServer(L, momo.damageSources().mobAttack(momo), prey == oosna ? (float) momo.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) : 1000f);
            momo.rivalCooldown = COOLDOWN;
        }
    }
}
