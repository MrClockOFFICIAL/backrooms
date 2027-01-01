package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.momo.AbstractMomo;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.sound.MomoSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A momoling: one of Momo's young, a quarter of a block to a full block tall. Harmless,
 * squeaking, pottering about the den, until someone robs it: then they go for you too,
 * slowly, a nip at a time (1 HP).
 */
public class MomolingEntity extends AbstractMomo {
    private boolean angry;

    public MomolingEntity(EntityType<? extends MomolingEntity> type, Level level) {
        super(type, level);
        setFrozen(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.16)                     // much slower than her
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, (p, lvl) -> angry));
    }

    /** Somebody robbed the den. */
    public void anger(Player who) {
        if (angry) return;
        angry = true;
        setTarget(who);
        syncState(MomoState.HUNTING);
        net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, who, "momoling_angry");
        playSound(voice(MomoSounds.MOMOLING_ANGRY), 0.8f, getVoicePitch());
    }

    /** Momo's bell: they settle down again. */
    public void calm() {
        angry = false;
        setTarget(null);
    }

    public boolean isAngry() {
        return angry;
    }

    /** A quarter of a block to half a block tall, never more [ANSWER 16 Dec] (she is 1.5). */
    public static final double MAX_HEIGHT = 0.5;

    public void setHeightBlocks(double blocks) {
        getAttribute(Attributes.SCALE).setBaseValue(Math.min(blocks, MAX_HEIGHT) / 1.5);
        refreshDimensions();
    }

    @Override
    public float getVoicePitch() {
        double scale = getAttributeValue(Attributes.SCALE);              // the littlest squeak highest
        return (float) (1.0 + (0.67 - scale) * 0.9 + (random.nextFloat() - 0.5) * 0.35);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (angry) return voice(MomoSounds.MOMOLING_ANGRY);
        // chicks cheep, beg, and scrabble about
        int k = random.nextInt(8);
        SoundEvent e = k < 5 ? MomoSounds.MOMOLING_SQUEAK : MomoSounds.get(k < 7 ? "momoling_beg" : "momoling_scrabble");
        return voice(e == null ? MomoSounds.MOMOLING_SQUEAK : e);
    }

    /** The new chick voice, or the old squeaks if the config forces the classic sounds. */
    private static SoundEvent voice(SoundEvent e) {
        return net.lal.backrooms.momo.config.MomoConfig.classicSoundsForced() ? MomoSounds.classicOf(e) : e;
    }

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (!angry && level() instanceof net.minecraft.server.level.ServerLevel sl)       // she may copy this squeak later
            net.lal.backrooms.momo.sound.MimicLog.heardNear(sl, position(), net.lal.backrooms.momo.sound.MimicLog.Kind.SQUEAK, 14);
    }

    @Override
    public int getAmbientSoundInterval() {
        return angry ? 50 : 140;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return voice(MomoSounds.MOMOLING_HURT);
    }

    @Override
    protected SoundEvent getDeathSound() {
        return voice(MomoSounds.MOMOLING_HURT);
    }

    @Override
    protected float getSoundVolume() {
        return 0.6f;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        syncState(angry ? MomoState.HUNTING : MomoState.STALKING);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putBoolean("Angry", angry);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        angry = in.getBooleanOr("Angry", false);
    }
}
