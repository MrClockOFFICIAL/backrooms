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

    /** Bump when the prices or the pool change, so old Baylins rebuild their offers. */
    private static final int OFFERS_VERSION = 2;
    private int offersVersion;
    private boolean greeted, traded;

    /** Almond water is always on offer; two of the four hemp goods rotate in each in-game day [DEFAULT]. Prices raised 12 Dec [ANSWER]. */
    private void rebuildOffers() {
        MerchantOffers offers = getOffers();
        offers.clear();
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 2), new ItemStack(SanityItems.ALMOND_WATER), STOCK, 0, 0f));
        java.util.List<MerchantOffer> pool = new java.util.ArrayList<>();
        pool.add(new MerchantOffer(new ItemCost(Items.EMERALD, 2), new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.HEMP_SEEDS, 4), 2, 0, 0f));
        pool.add(new MerchantOffer(new ItemCost(Items.EMERALD, 4), new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.WEED), 2, 0, 0f));
        pool.add(new MerchantOffer(new ItemCost(Items.EMERALD, 3), new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.JOINT), 2, 0, 0f));
        pool.add(new MerchantOffer(new ItemCost(Items.EMERALD, 8), new ItemStack(net.lal.backrooms.nirvana.NirvanaItems.BARS[random.nextInt(net.lal.backrooms.nirvana.NirvanaItems.BARS.length)]), 2, 0, 0f));
        java.util.Collections.shuffle(pool, new java.util.Random(random.nextLong()));
        offers.add(pool.get(0));
        offers.add(pool.get(1));
        offersVersion = OFFERS_VERSION;
    }

    @Override
    protected void updateTrades(ServerLevel level) {
        rebuildOffers();
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        super.notifyTrade(offer);
        traded = true;
        if (getTradingPlayer() instanceof net.minecraft.server.level.ServerPlayer p && net.lal.backrooms.achieve.Feats.counts(p) && offer.getCostA().is(Items.EMERALD))
            net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.TRADED, p, "baylin", net.lal.backrooms.achieve.Tally.of(p).add("baylin.emeralds", offer.getCostA().getCount()));
    }

    @Override
    public void setTradingPlayer(Player player) {
        boolean closing = player == null && getTradingPlayer() != null;
        super.setTradingPlayer(player);
        if (closing && traded) {
            traded = false;
            playVoice(BaylinSounds.TRADE_DONE);
        }
    }

    public void playVoice(SoundEvent e) {
        if (!level().isClientSide()) level().playSound(null, getX(), getY(), getZ(), e, net.minecraft.sounds.SoundSource.NEUTRAL, 1f, 1f);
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
            if (offersVersion < OFFERS_VERSION) rebuildOffers();
            setTradingPlayer(player);
            playVoice(BaylinSounds.MENU);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.SUCCESS;
    }

    /** Fresh stock: once per in-game day. */
    public void restock() {
        rebuildOffers();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel L) {
            long day = L.getGameTime() / 24000L;
            if (restockDay < 0) restockDay = day;
            else if (day != restockDay) { restockDay = day; restock(); }
            if (tickCount % 20 == 0) for (var p : L.players()) if (distanceToSqr(p) < 100 && hasLineOfSight(p)) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "baylin");
            if (!greeted && tickCount % 10 == 0 && L.getNearestPlayer(this, 10) != null) { greeted = true; playVoice(BaylinSounds.GREETING); }
            if (++age3 > STAY_TICKS && !isTrading() && L.getNearestPlayer(this, 24) == null) { playVoice(BaylinSounds.LEAVE); discard(); }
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
        out.putInt("OffersVersion", offersVersion);
        out.putBoolean("Greeted", greeted);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        restockDay = in.getLongOr("RestockDay", -1);
        age3 = in.getIntOr("Stay", 0);
        offersVersion = in.getIntOr("OffersVersion", 0);
        greeted = in.getBooleanOr("Greeted", false);
    }
}
