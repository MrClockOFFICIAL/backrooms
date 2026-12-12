package net.lal.backrooms.baylin;

import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Baylin: a rare wanderer who trades. Right now he sells one thing: a bottle of almond water for two emeralds, {@link #STOCK} bottles a
 * day (his stock comes back every in-game day). He never fights and cannot be talked into anything else. His voice lines are still to come.
 * Spawning is {@link BaylinDirector}'s business.
 */
public class BaylinEntity extends AbstractVillager {
    /** Bottles he will sell before his stock runs out ([DEFAULT]; the author chose "limited stock" without a number). */
    public static final int STOCK = 4;
    /** Ticks he stays around before he wanders off (when no one is near) ([DEFAULT]). */
    public static final int STAY_TICKS = 20 * 60 * 15;

    private long restockDay = -1;
    private int age3;

    public BaylinEntity(EntityType<? extends BaylinEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return net.minecraft.world.entity.Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.35));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected void updateTrades(ServerLevel level) {
        MerchantOffers offers = getOffers();
        // two emeralds buy a bottle of almond water; STOCK bottles, restocked daily
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 2), new ItemStack(SanityItems.ALMOND_WATER), STOCK, 0, 0f));
        // the Nirvana goods, two of each a day [ANSWER 12 Dec, DEFAULT prices]
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.HEMP_SEEDS, 4), 2, 0, 0f));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 2), new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.WEED), 2, 0, 0f));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.JOINT), 2, 0, 0f));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 4), new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.BARS[random.nextInt(net.lal.backrooms.nirvana.NirvanaItems.BARS.length)]), 2, 0, 0f));
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public boolean canRestock() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading()) return super.mobInteract(player, hand);
        if (!level().isClientSide()) {
            if (getOffers().isEmpty()) return InteractionResult.CONSUME;
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.SUCCESS;
    }

    /** Fresh stock: once per in-game day. */
    public void restock() {
        for (MerchantOffer o : getOffers()) o.resetUses();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel L) {
            long day = L.getGameTime() / 24000L;
            if (restockDay < 0) restockDay = day;
            else if (day != restockDay) { restockDay = day; restock(); }
            if (++age3 > STAY_TICKS && !isTrading() && L.getNearestPlayer(this, 24) == null) discard();
        }
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putLong("RestockDay", restockDay);
        out.putInt("Stay", age3);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        restockDay = in.getLongOr("RestockDay", -1);
        age3 = in.getIntOr("Stay", 0);
    }
}
