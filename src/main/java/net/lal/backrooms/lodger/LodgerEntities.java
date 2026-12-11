package net.lal.backrooms.lodger;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class LodgerEntities {
    public static final EntityType<LodgerEntity> LODGER;
    static {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "lodger"));
        LODGER = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                EntityType.Builder.of(LodgerEntity::new, MobCategory.MONSTER).sized(0.6f, 2.0f).eyeHeight(1.7f).clientTrackingRange(10).build(key));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(LODGER, LodgerEntity.createAttributes());
    }

    private LodgerEntities() {}
}
