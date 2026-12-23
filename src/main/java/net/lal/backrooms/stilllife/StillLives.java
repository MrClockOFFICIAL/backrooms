package net.lal.backrooms.stilllife;

import com.mojang.serialization.Codec;
import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.Equippable;

/** What there is to register: the creature, and the clothes it leaves. */
public final class StillLives {
    private StillLives() {}

    private static Identifier id(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n); }

    public static final EntityType<StillLifeEntity> TYPE;
    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id("still_life"));
        TYPE = Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(StillLifeEntity::new, MobCategory.MONSTER).sized(0.6f, 1.9f).eyeHeight(1.65f).clientTrackingRange(10).build(key));
    }

    /** Whose clothes these were. */
    public static final DataComponentType<String> WORN_SKIN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("still_life_skin"),
            DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** Worn over the chest, it looks like what they wore. It protects you from nothing. */
    public static final Item CLOTHES;
    static {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("still_life_clothes"));
        CLOTHES = Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).stacksTo(1)
                .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).setDamageOnHurt(false).build())));
    }

    public static ItemStack clothes(String skin) {
        ItemStack s = new ItemStack(CLOTHES);
        s.set(WORN_SKIN, skin);
        s.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.backrooms.still_life_clothes.desc", StillSkins.title(skin)).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC))));
        return s;
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(TYPE, StillLifeEntity.createAttributes());
        StillLifeConfig.load();
        StillNet.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(StillLifeDirector::record);
        StillLifeCommands.init();
    }
}
