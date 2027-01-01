package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.RemoveStatusEffectsConsumeEffect;

/** Things you find in the Fisher Mill's rusted chests. */
public final class FisherMillItems {
    /** Stale, hard as a brick, but it fills you up. */
    public static final Item OLD_BREAD = register("old_bread", new Item.Properties().food(new FoodProperties(5, 0.4f, false)));
    /** A dented tin, still sealed. Better than it has any right to be. */
    public static final Item CANNED_PEACHES = register("canned_peaches", new Item.Properties().food(new FoodProperties(7, 0.7f, false)));
    /** A brown glass bottle of something bitter. Cures Fisher Mill's Disease. */
    public static final Item OLD_MEDICINE = register("old_medicine", new Item.Properties().stacksTo(8).usingConvertsTo(Items.GLASS_BOTTLE)
            .component(net.minecraft.core.component.DataComponents.CONSUMABLE, Consumable.builder().consumeSeconds(1.6f).animation(ItemUseAnimation.DRINK)
                    .sound(MillSounds.holder(MillSounds.MEDICINE)).hasConsumeParticles(false)
                    .onConsume(new RemoveStatusEffectsConsumeEffect(BackroomsMod.FISHER_MILLS_DISEASE)).build()));
    /** A canvas dust respirator. Worn on your head, it keeps the asbestos out, until it wears through. */
    public static final Item RESPIRATOR = register("respirator", new Item.Properties().stacksTo(1).durability(240).equippable(EquipmentSlot.HEAD));

    /** From Momo's den. */
    public static final Item MOMOS_BELL = register("momos_bell", new Item.Properties().stacksTo(1).durability(3), DenItems.Bell::new);
    public static final Item WALL_CHALK = register("wall_chalk", new Item.Properties().stacksTo(1).durability(48), DenItems.Chalk::new);
    public static final Item LOST_COMPASS = register("lost_compass", new Item.Properties().stacksTo(1), DenItems.Compass::new);

    /** The seven brass tags, 8 to 14, and what they're for (see {@link MillSearch}, {@link MillWhistle}). */
    public static final java.util.List<Item> TAGS = java.util.stream.IntStream.rangeClosed(MillPower.FIRST, MillPower.LAST).mapToObj(n -> register("mill_tag_" + n, new Item.Properties().stacksTo(1))).toList();
    public static final Item MILL_WHISTLE = register("mill_whistle", new Item.Properties().stacksTo(1), MillWhistle::new);

    private static Item register(String name, Item.Properties props) {
        return register(name, props, Item::new);
    }

    private static Item register(String name, Item.Properties props, java.util.function.Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
    }

    public static void init() {}

    private FisherMillItems() {}
}
