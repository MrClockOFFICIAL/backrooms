package net.lal.backrooms.baylin;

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

public final class BaylinEntities {
    public static final EntityType<BaylinEntity> BAYLIN;
    public static final Item BAYLIN_SPAWN_EGG;
    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "baylin"));
        BAYLIN = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.of(BaylinEntity::new, MobCategory.MISC).sized(0.6f, 1.95f).eyeHeight(1.7f).clientTrackingRange(10).build(key));
        ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "baylin_spawn_egg"));
        BAYLIN_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, ik, new SpawnEggItem(new Item.Properties().setId(ik).spawnEgg(BAYLIN)));
    }

    public static void init() {
        BaylinSounds.init();
        FabricDefaultAttributeRegistry.register(BAYLIN, BaylinEntity.createAttributes());
    }

    private BaylinEntities() {}
}
