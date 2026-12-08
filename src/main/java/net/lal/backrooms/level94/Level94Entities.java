package net.lal.backrooms.level94;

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

public final class Level94Entities {
    public static final EntityType<AnimationEntity> ANIMATION = register("animation",
            EntityType.Builder.of(AnimationEntity::new, MobCategory.MONSTER).sized(0.8f, 2.0f).eyeHeight(1.75f).clientTrackingRange(10));
    public static final EntityType<RoboManEntity> ROBO_MAN = register("robo_man",
            EntityType.Builder.of(RoboManEntity::new, MobCategory.MONSTER).sized(0.7f, 1.95f).eyeHeight(1.7f).clientTrackingRange(10));
    public static final EntityType<KingEntity> KING = register("animated_king",
            EntityType.Builder.of(KingEntity::new, MobCategory.MONSTER).sized(0.9f, 2.2f).eyeHeight(1.9f).clientTrackingRange(10));
    public static final EntityType<DeathmothEntity> DEATHMOTH = register("deathmoth",
            EntityType.Builder.of(DeathmothEntity::new, MobCategory.MONSTER).sized(1.6f, 1.2f).eyeHeight(0.8f).clientTrackingRange(10));
    public static final Item ANIMATION_SPAWN_EGG = egg();

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    private static Item egg() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "animation_spawn_egg"));
        return Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(ANIMATION)));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(ANIMATION, AnimationEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(KING, AnimationEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(DEATHMOTH, DeathmothEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ROBO_MAN, RoboManEntity.createAttributes());
    }

    private Level94Entities() {}
}
