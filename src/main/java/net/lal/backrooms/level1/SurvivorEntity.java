package net.lal.backrooms.level1;

import net.lal.backrooms.level1.halls.Bases;
import net.lal.backrooms.level1.halls.Settlements;
import net.lal.backrooms.lights.Lights;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * One of the people who live down here: a Wayfinder, a trader of the Even Trade's, or somebody from the Ward. They keep to their own corner of their settlement (or walk in a
 * patrol), look up when you come near, talk, and never start anything. If you do, those who see it hit back for a minute. They carry a light, and know what it's for.
 */
public class SurvivorEntity extends AbstractVillager {
    public static final int LOOKS = 5, ANGRY = 1200;
    /** What somebody does. */
    public static final int MEMBER = 0, LEADER = 1, GUARD = 2, TRADER = 3, MEDIC = 4, PATROL = 5;
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(SurvivorEntity.class, EntityDataSerializers.INT);

    /** Where they belong, or null. */
    public BlockPos post;
    private int angry, shine;
    /** What's been sold today of each thing, and which day that is. */
    public int[] sold = new int[16];
    public long day = -1;
    /** Whether a patrol is moving them (they don't wander then). */
    public boolean led;

    public SurvivorEntity(EntityType<? extends SurvivorEntity> type, Level level) { super(type, level); }

    public static AttributeSupplier.Builder createAttributes() {
        return net.minecraft.world.entity.Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, .5).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.ATTACK_DAMAGE, 4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(WHO, 0); }

    public void be(int group, int look, int does) { entityData.set(WHO, group | look << 4 | does << 8); }
    public int group() { return entityData.get(WHO) & 15; }
    public int look() { return entityData.get(WHO) >> 4 & 15; }
    public int does() { return entityData.get(WHO) >> 8 & 15; }
    /** Whether they've a lit flashlight up. */
    public boolean shining() { return getMainHandItem().is(Lights.FLASHLIGHT); }
    public boolean angry() { return angry > 0; }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, .75, true));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, .4));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .35, .002f) { @Override public boolean canUse() { return !led && super.canUse(); } });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel L)) return;
        if (post != null && getHomeRadius() < 0) home();
        if (angry > 0 && (--angry == 0 || getTarget() == null || !getTarget().isAlive() || getTarget() instanceof Player p && (p.isCreative() || p.isSpectator()))) { angry = 0; setTarget(null); }
        if (does() == PATROL && !led && tickCount > 40) { discard(); return; }                               // (its patrol is over, or was in another life)
        if (tickCount % 5 == 0 && shine <= 0) {
            var near = L.getEntitiesOfClass(SmilerEntity.class, getBoundingBox().inflate(14, 4, 14), s -> hasLineOfSight(s));
            if (!near.isEmpty()) { shine = 40; ItemStack f = new ItemStack(Lights.FLASHLIGHT); Lights.setOn(f, true); setItemSlot(EquipmentSlot.MAINHAND, f); setDropChance(EquipmentSlot.MAINHAND, 0); playSound(SoundEvents.STONE_BUTTON_CLICK_ON, .6f, 1.6f); }
        }
        if (shine > 0) {
            L.getEntitiesOfClass(SmilerEntity.class, getBoundingBox().inflate(16, 4, 16), s -> hasLineOfSight(s)).stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).ifPresent(s -> {
                getLookControl().setLookAt(s, 40, 40);
                if (shine < 34) s.inBeam();
                if (!s.isRemoved()) shine = Math.max(shine, 10);
            });
            if (--shine == 0) setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        if (tickCount % 100 == 50 && getHealth() < getMaxHealth()) heal(1);
    }

    /** How far from their place each goes. */
    public void home() { setHomeTo(post, switch (does()) { case TRADER -> 1; case GUARD, LEADER -> 3; case MEDIC -> 5; default -> 9; }); }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading() || angry()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND) { getNavigation().stop(); getLookControl().setLookAt(p); Settlements.talk(p, this, "hello"); }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurtServer(ServerLevel L, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(L, source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer p) Settlements.hit(L, this, p, !isAlive());
        return hurt;
    }

    public void anger(LivingEntity at) { if (at instanceof Player p && (p.isCreative() || p.isSpectator())) return; setTradingPlayer(null); angry = ANGRY; setTarget(at); }

    @Override
    protected void updateTrades(ServerLevel level) {}

    @Override
    public void notifyTrade(MerchantOffer offer) {
        int k = getOffers().indexOf(offer);
        super.notifyTrade(offer);
        if (k >= 0 && k < sold.length) sold[k] = offer.getUses();
        if (getTradingPlayer() instanceof ServerPlayer p) Settlements.traded(p, group(), offer);
    }

    /** Opens what they have, as {@link Settlements} says it is for this player. */
    public void trade(ServerPlayer p) {
        long today = level().getGameTime() / 24000;
        if (day != today) { day = today; java.util.Arrays.fill(sold, 0); }
        Settlements.offers(p, this, getOffers());
        setTradingPlayer(p);
        openTradingScreen(p, getDisplayName(), 1);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {}
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }
    @Override
    public boolean showProgressBar() { return false; }
    @Override
    public boolean canRestock() { return false; }
    @Override
    public boolean removeWhenFarAway(double d) { return false; }
    @Override
    public boolean requiresCustomPersistence() { return true; }
    @Override
    protected SoundEvent getAmbientSound() { return null; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PLAYER_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.PLAYER_DEATH; }
    @Override
    public SoundEvent getNotifyTradeSound() { return SoundEvents.BUNDLE_INSERT; }
    @Override
    protected SoundEvent getTradeUpdatedSound(boolean good) { return SoundEvents.BUNDLE_INSERT_FAIL; }

    /** Walks straight at a place a step or two off (a patrol's leader has worked the way out already). */
    public void step(Vec3 to, double speed) { getNavigation().stop(); getMoveControl().setWantedPosition(to.x, to.y, to.z, speed); }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Who", entityData.get(WHO));
        if (post != null) out.putLong("Post", post.asLong());
        out.putLong("Day", day);
        out.putIntArray("Sold", sold);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(WHO, in.getIntOr("Who", 0));
        long p = in.getLongOr("Post", Long.MIN_VALUE);
        if (p != Long.MIN_VALUE) { post = BlockPos.of(p); home(); }
        day = in.getLongOr("Day", -1);
        sold = java.util.Arrays.copyOf(in.getIntArray("Sold").orElse(new int[16]), 16);
    }
}
