package net.lal.backrooms.level94;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Animated King, who sits in front of his throne in the castle: a pale, kindly cartoon in a gold
 * crown who is delighted to have a guest. He never moves and never fights, and nothing hurts him. He
 * is glad to teach anyone his little game; the game is the trial (see {@link Level94Trial}).
 */
public class KingEntity extends AnimationEntity {
    private static final String[] GREETINGS = {
            "\"A guest! A real one! Oh, how lovely. Do come closer.\"",
            "\"Wanderers always end up here, sooner or later. Stay a while.\"",
            "\"Everyone is welcome. Everyone stays. Won't you play with me?\""};

    public KingEntity(EntityType<? extends KingEntity> type, Level level) {
        super(type, level);
        setVariant(3);
        setNoAi(true);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
    }

    @Override
    public void fadeAway() {
        // the dawn doesn't touch him
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;                                                          // nothing hurts him
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        if (Level94Trial.inTrial(sp)) return InteractionResult.SUCCESS;
        sp.sendSystemMessage(Component.literal("The Animated King: " + GREETINGS[random.nextInt(GREETINGS.length)]));
        sp.sendSystemMessage(Component.literal("The Animated King: \"A little game. Three rooms. Win, and I'll let you out. It's ever so simple.\""));
        Level94Trial.begin(sp);
        return InteractionResult.SUCCESS;
    }
}
