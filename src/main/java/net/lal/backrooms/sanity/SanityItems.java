package net.lal.backrooms.sanity;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.Level;

/** What you find in Level 0's stockrooms. */
public final class SanityItems {
    /** Almond Water: a plastic bottle of something milky and faintly sweet. Steadies your mind (+35 sanity). */
    public static final Item ALMOND_WATER = register("almond_water", new Item.Properties().stacksTo(16).food(new FoodProperties(2, 0.3f, true))
            .usingConvertsTo(Items.GLASS_BOTTLE)
            .component(net.minecraft.core.component.DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.4f).animation(ItemUseAnimation.DRINK)
                    .sound(SoundEvents.GENERIC_DRINK).hasConsumeParticles(false).build()), AlmondWater::new);
    /** A sleeve of plain crackers, still crisp somehow. */
    public static final Item CRACKERS = register("crackers", new Item.Properties().food(new FoodProperties(4, 0.4f, false)), Item::new);

    public static class AlmondWater extends Item {
        public AlmondWater(Item.Properties props) {
            super(props);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            if (!level.isClientSide() && entity instanceof Player p) {
                Sanity.add(p, Sanity.ALMOND_WATER);
                p.sendOverlayMessage(Component.literal("Sweet, a little milky. Your thoughts settle."));
            }
            return super.finishUsingItem(stack, level, entity);
        }
    }

    private static Item register(String name, Item.Properties props, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
    }

    public static void init() {}

    private SanityItems() {}
}
