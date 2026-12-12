package net.lal.backrooms.collective;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class CollectiveEntities {
    public static final EntityType<WallflowerEntity> WALLFLOWER = register("wallflower",
            EntityType.Builder.of(WallflowerEntity::new, MobCategory.MONSTER).sized(0.6f, 2.7f).eyeHeight(2.4f).clientTrackingRange(10));

    private static <T extends net.minecraft.world.entity.Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    public static void init() {
        WallflowerSounds.WAKE.location();
        FabricDefaultAttributeRegistry.register(WALLFLOWER, WallflowerEntity.createAttributes());
    }

    private CollectiveEntities() {}
}
