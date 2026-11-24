package net.lal.backrooms.level1;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;

/**
 * What Level 1 gives you, besides a headache:
 * <ul>
 * <li><b>Scrap Alloy</b>: panels pried off the dead cars, of some odd grey metal, light and very hard;</li>
 * <li><b>Alloy Pipe</b>: a length of it, to hit things with;</li>
 * <li><b>Crowbar</b>: pries the padlocks off the maintenance lockers (and more scrap off a car);</li>
 * <li><b>Puddle Water</b>: a bottle of what's on the garage floor. Quenches your thirst, and gives you Hydrolitis.</li>
 * </ul>
 */
public final class Level1Items {
    private Level1Items() {}

    /** Hydrolitis, from the puddles: queasy, poisoned, and your thoughts slip (sanity drains while you have it). */
    public static class Hydrolitis extends MobEffect {
        public Hydrolitis() {
            super(MobEffectCategory.HARMFUL, 0x7A8C6E);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % 100 == 0;
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity e, int amplifier) {
            if (e instanceof Player p) Sanity.add(p, -2);
            return true;
        }
    }

    public static final Holder<MobEffect> HYDROLITIS = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "hydrolitis"), new Hydrolitis());

    public static final Item SCRAP_ALLOY = register("scrap_alloy", new Item.Properties().stacksTo(64), Item::new);
    public static final Item ALLOY_PIPE = register("alloy_pipe", new Item.Properties().stacksTo(1).sword(ToolMaterial.IRON, 3f, -2.6f), Item::new);
    public static final Item CROWBAR = register("crowbar", new Item.Properties().stacksTo(1).sword(ToolMaterial.IRON, 2f, -2.8f).durability(40), Item::new);
    public static final Item PUDDLE_WATER = register("puddle_water", new Item.Properties().stacksTo(16).usingConvertsTo(Items.GLASS_BOTTLE)
            .component(net.minecraft.core.component.DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.4f).animation(ItemUseAnimation.DRINK)
                    .sound(SoundEvents.GENERIC_DRINK).hasConsumeParticles(false).build()), PuddleWater::new);
    public static final List<Item> ALL = List.of(SCRAP_ALLOY, ALLOY_PIPE, CROWBAR, PUDDLE_WATER);

    public static class PuddleWater extends Item {
        public PuddleWater(Item.Properties p) {
            super(p);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            if (!level.isClientSide() && entity instanceof Player p) {
                Thirst.add(p, Thirst.PUDDLE);
                Sanity.add(p, -10);
                p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 240, 0));
                p.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
                p.addEffect(new MobEffectInstance(HYDROLITIS, 1200, 0));
                p.sendOverlayMessage(Component.literal("Warm, gritty, tastes of rust and something worse. Your stomach turns. Hydrolitis."));
            }
            return super.finishUsingItem(stack, level, entity);
        }
    }

    private static Item register(String name, Item.Properties props, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
    }

    public static void init() {}
}
