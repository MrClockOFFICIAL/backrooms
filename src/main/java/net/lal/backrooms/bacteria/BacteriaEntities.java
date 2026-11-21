package net.lal.backrooms.bacteria;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Registers The Bacteria and its spawn egg. */
public final class BacteriaEntities {
    public static final EntityType<BacteriaEntity> BACTERIA;
    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria"));
        BACTERIA = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.of(BacteriaEntity::new, MobCategory.MONSTER)
                        .sized(0.9f, 2.9f).eyeHeight(2.6f)          // model is a full 3 blocks; this fits 1-wide, 3-high doors
                        .clientTrackingRange(10)
                        .noSave()
                        .build(key));
    }

    public static final Item BACTERIA_SPAWN_EGG;
    static {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "bacteria_spawn_egg"));
        BACTERIA_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(BACTERIA)));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(BACTERIA, BacteriaEntity.createAttributes());
    }

    private BacteriaEntities() {}
}
