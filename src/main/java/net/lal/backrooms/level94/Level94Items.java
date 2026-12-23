package net.lal.backrooms.level94;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Things to find in Level 94's houses, cellars and castle, mostly for getting through the night:
 * <ul>
 * <li><b>Tin Whistle</b>: one shrill blast and every Animation within 24 blocks freezes on its frame for 6 seconds (30 s to get your breath back);</li>
 * <li><b>Film Splicer</b>: use it on an Animation to cut it out of the film for good (3 cuts);</li>
 * <li><b>Clay Mallet</b>: a big soft-headed cartoon mallet; hits hard, and an Animation it hits goes flying;</li>
 * <li><b>Picnic Basket</b>: a whole picnic: very filling, and +15 sanity;</li>
 * <li><b>Pocket Sunbeam</b>: a jar of bottled daylight; open it and every Animation within 16 blocks is gone, as at sunrise (used up).</li>
 * </ul>
 */
public final class Level94Items {
    public static final Item TIN_WHISTLE = register("tin_whistle", new Item.Properties().stacksTo(1), Whistle::new);
    public static final Item FILM_SPLICER = register("film_splicer", new Item.Properties().stacksTo(1).durability(3), Splicer::new);
    public static final Item CLAY_MALLET = register("clay_mallet", new Item.Properties().stacksTo(1).sword(ToolMaterial.STONE, 4f, -3.0f), Mallet::new);
    public static final Item PICNIC_BASKET = register("picnic_basket", new Item.Properties().stacksTo(8).food(new FoodProperties(10, 1.0f, false)), Basket::new);
    public static final Item POCKET_SUNBEAM = register("pocket_sunbeam", new Item.Properties().stacksTo(4), Sunbeam::new);
    public static final List<Item> ALL = List.of(TIN_WHISTLE, FILM_SPLICER, CLAY_MALLET, PICNIC_BASKET, POCKET_SUNBEAM);

    private static Item register(String name, Item.Properties props, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
    }

    public static void init() {}

    private static List<AnimationEntity> near(Level level, Player p, double r) {
        return level.getEntitiesOfClass(AnimationEntity.class, new AABB(p.blockPosition()).inflate(r));
    }

    public static class Whistle extends Item {
        public Whistle(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                List<AnimationEntity> them = near(level, player, 24);
                for (AnimationEntity a : them) a.freeze(120);
                server.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 2.0f, 2.0f);
                server.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 1.0f, 1.8f);
                player.sendOverlayMessage(Component.literal(them.isEmpty() ? "A shrill blast, into the quiet." : "A shrill blast: " + them.size() + (them.size() == 1 ? " of them stops" : " of them stop") + " dead, stuck on a frame."));
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) net.lal.backrooms.momo.mind.Bonds.event(sp, "blew_whistle");
                player.getCooldowns().addCooldown(player.getItemInHand(hand), 600);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class Splicer extends Item {
        public Splicer(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
            if (!(target instanceof AnimationEntity a)) return InteractionResult.PASS;
            if (player.level() instanceof ServerLevel server) {
                server.playSound(null, a.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.2f, 0.8f);
                a.fadeAway();
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                player.sendOverlayMessage(Component.literal("Snip. It's cut out of the reel, frame and all."));
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class Mallet extends Item {
        public Mallet(Item.Properties p) {
            super(p);
        }

        @Override
        public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            super.hurtEnemy(stack, target, attacker);
            if (target instanceof AnimationEntity) {
                double dx = target.getX() - attacker.getX(), dz = target.getZ() - attacker.getZ(), d = Math.max(0.1, Math.hypot(dx, dz));
                target.push(dx / d * 1.6, 0.5, dz / d * 1.6);                     // sent flying, cartoon-style
                target.level().playSound(null, target.blockPosition(), Level94Sounds.HONK, SoundSource.PLAYERS, 1.0f, 0.6f);
            }
        }
    }

    public static class Basket extends Item {
        public Basket(Item.Properties p) {
            super(p);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            if (!level.isClientSide() && entity instanceof Player p) {
                Sanity.add(p, 15);
                p.sendOverlayMessage(Component.literal("Sandwiches, a pie, lemonade. A picnic on a checked cloth, in a world that isn't real."));
            }
            return super.finishUsingItem(stack, level, entity);
        }
    }

    public static class Sunbeam extends Item {
        public Sunbeam(Item.Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel server) {
                List<AnimationEntity> them = near(level, player, 16);
                for (AnimationEntity a : them) a.fadeAway();
                server.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 80, 3, 2, 3, 0.15);
                server.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 1.4f);
                player.sendOverlayMessage(Component.literal("Daylight bursts out of the jar. " + (them.isEmpty() ? "Nothing was there to see it." : "They're gone, like at sunrise.")));
                if (!player.isCreative()) player.getItemInHand(hand).shrink(1);
            }
            return InteractionResult.SUCCESS;
        }
    }

    private Level94Items() {}
}
