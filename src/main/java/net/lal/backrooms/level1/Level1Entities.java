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

/** Level 1's creatures: so far, the Ouroboros Sector's workers. */
public final class Level1Entities {
    public static final EntityType<WorkerEntity> WORKER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
            ResourceKey.create(Registries.ENTITY_TYPE, id("ouroboros_worker")),
            EntityType.Builder.of(WorkerEntity::new, MobCategory.MISC).sized(0.6f, 1.95f).eyeHeight(1.7f).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, id("ouroboros_worker"))));
    public static final Item WORKER_SPAWN_EGG = egg();
    public static final SoundEvent HAMMER = sound("entity.backrooms.worker.hammer"), SAW = sound("entity.backrooms.worker.saw"),
            WELD = sound("entity.backrooms.worker.weld"), DROP = sound("entity.backrooms.worker.drop"), STEP = sound("entity.backrooms.worker.step");

    private static Identifier id(String n) {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n);
    }

    private static Item egg() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id("ouroboros_worker_spawn_egg"));
        return Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(WORKER)));
    }

    private static SoundEvent sound(String path) {
        Identifier i = id(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, i, SoundEvent.createVariableRangeEvent(i));
    }

    public static void init() {
        FabricDefaultAttributeRegistry.register(WORKER, WorkerEntity.createAttributes());
    }

    private Level1Entities() {}
}
