package net.lal.backrooms.level1;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/** Level 1's creatures: the Ouroboros Sector's workers, the people of the settlements, and the Smilers in the dark. */
public final class Level1Entities {
    public static final EntityType<WorkerEntity> WORKER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            ResourceKey.create(Registries.ENTITY_TYPE, id("ouroboros_worker")),
            EntityType.Builder.of(WorkerEntity::new, MobCategory.MISC).sized(0.6f, 1.95f).eyeHeight(1.7f).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id("ouroboros_worker"))));
    public static final Item WORKER_SPAWN_EGG = egg("ouroboros_worker_spawn_egg", WORKER);
    public static final EntityType<SmilerEntity> SMILER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            ResourceKey.create(Registries.ENTITY_TYPE, id("smiler")),
            EntityType.Builder.of(SmilerEntity::new, MobCategory.MONSTER).sized(0.9f, 2.2f).eyeHeight(1.8f).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id("smiler"))));
    public static final Item SMILER_SPAWN_EGG = egg("smiler_spawn_egg", SMILER);
    public static final EntityType<SurvivorEntity> SURVIVOR = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            ResourceKey.create(Registries.ENTITY_TYPE, id("survivor")),
            EntityType.Builder.of(SurvivorEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id("survivor"))));
    public static final Item SURVIVOR_SPAWN_EGG = egg("survivor_spawn_egg", SURVIVOR);
    /** (What the workers hammer, cut, weld and drop is the construction site's own sound: SiteAudio.) */
    public static final SoundEvent STEP = sound("entity.backrooms.worker.step");

    private static Identifier id(String n) {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n);
    }

    private static Item egg(String name, EntityType<?> type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(type)));
    }

    private static SoundEvent sound(String path) {
        Identifier i = id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, i, SoundEvent.createVariableRangeEvent(i));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(WORKER, WorkerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SURVIVOR, SurvivorEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SMILER, SmilerEntity.createAttributes());
    }

    private Level1Entities() {}
}
